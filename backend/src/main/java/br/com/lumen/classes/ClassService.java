package br.com.lumen.classes;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.shared.RateLimiter;
import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;

/**
 * Turmas: o professor cria e divulga o código; o aluno entra com ele. Professor vê e gerencia só as suas;
 * admin, todas. Turma que o usuário não pode ver responde 404.
 */
@Service
public class ClassService {

    // sem 0/O, 1/I/L: o código é ditado em sala
    static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    static final int CODE_LENGTH = 6;

    public record ClassView(UUID id, String name, String teacherName, String code, long members, boolean canManage) {}

    public record Member(UUID id, String name, String email, Instant joinedAt) {}

    private final JdbcTemplate jdbc;
    private final RateLimiter rateLimiter;
    private final SecureRandom random = new SecureRandom();

    ClassService(JdbcTemplate jdbc, RateLimiter rateLimiter) {
        this.jdbc = jdbc;
        this.rateLimiter = rateLimiter;
    }

    /** Professor/admin: as que gerencia. Aluno: as que participa (sem o código). */
    @Transactional(readOnly = true)
    public List<ClassView> list() {
        CurrentUser u = CurrentUser.get();
        String where = switch (u.role()) {
            case ADMIN -> "true";
            case TEACHER -> "c.teacher_id = ?";
            case STUDENT -> "exists (select 1 from class_member x where x.class_id = c.id and x.student_id = ?)";
        };
        String sql = """
                select c.id, c.name, t.name, c.code, (select count(*) from class_member m where m.class_id = c.id)
                from class_group c join app_user t on t.id = c.teacher_id where %s order by c.name
                """.formatted(where);
        Object[] args = u.role() == Role.ADMIN ? new Object[0] : new Object[] {u.id()};
        boolean staff = u.role() != Role.STUDENT;
        return jdbc.query(sql, (rs, i) -> new ClassView(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                staff ? rs.getString(4) : null, rs.getLong(5), staff), args);
    }

    @Transactional
    public ClassView create(String name) {
        CurrentUser u = CurrentUser.get();
        if (!u.isStaff()) {
            throw BusinessException.forbidden("Só professores e administradores criam turmas.");
        }
        UUID id = UUID.randomUUID();
        String code = newCode();
        // 31^6 ≈ 887 milhões de códigos: colisão é rara; se ocorrer, a UNIQUE vira 409 e o professor tenta de novo
        jdbc.update("insert into class_group (id, teacher_id, name, code) values (?, ?, ?, ?)", id, u.id(), name.trim(), code);
        return new ClassView(id, name.trim(), u.name(), code, 0, true);
    }

    @Transactional
    public void delete(UUID id) {
        requireManaged(id);
        jdbc.update("delete from class_group where id = ?", id);
    }

    @Transactional(readOnly = true)
    public List<Member> members(UUID id) {
        requireManaged(id);
        return jdbc.query("""
                select u.id, u.name, u.email, m.joined_at from class_member m join app_user u on u.id = m.student_id
                where m.class_id = ? order by u.name
                """, (rs, i) -> new Member(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                rs.getTimestamp(4).toInstant()), id);
    }

    /** O dono/admin tira um aluno; o próprio aluno sai. */
    @Transactional
    public void removeMember(UUID id, UUID studentId) {
        CurrentUser u = CurrentUser.get();
        if (!studentId.equals(u.id())) {
            requireManaged(id);
        }
        jdbc.update("delete from class_member where class_id = ? and student_id = ?", id, studentId);
    }

    /** Limitado a 10 tentativas por aluno a cada 15 min: adivinhar código (31^6) fica inviável. */
    @Transactional
    public ClassView join(String rawCode) {
        CurrentUser u = CurrentUser.get();
        if (u.role() != Role.STUDENT) {
            throw BusinessException.forbidden("Só alunos entram em turmas.");
        }
        rateLimiter.hit("join:" + u.id(), 10, Duration.ofMinutes(15),
                "Muitas tentativas de código. Aguarde 15 minutos e confira o código com o professor.");
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        UUID id = jdbc.query("select id from class_group where code = ?", rs -> rs.next() ? rs.getObject(1, UUID.class) : null,
                code);
        if (id == null) {
            throw BusinessException.notFound("Nenhuma turma com esse código. Confira com o professor.");
        }
        jdbc.update("insert into class_member (class_id, student_id) values (?, ?) on conflict do nothing", id, u.id());
        return list().stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
    }

    /** Pode ver o ranking da turma: quem participa, o professor dono ou admin. Senão 404. */
    public void requireVisible(UUID id) {
        CurrentUser u = CurrentUser.get();
        Boolean ok = jdbc.queryForObject("""
                select exists (select 1 from class_group c where c.id = ? and (? or c.teacher_id = ?
                       or exists (select 1 from class_member m where m.class_id = c.id and m.student_id = ?)))
                """, Boolean.class, id, u.isAdmin(), u.id(), u.id());
        if (!Boolean.TRUE.equals(ok)) {
            throw BusinessException.notFound("Turma não encontrada.");
        }
    }

    /** Turma que o usuário gerencia (dono ou admin): 404 se não pode nem ver, 403 se só participa. */
    public void requireManaged(UUID id) {
        requireVisible(id);
        CurrentUser u = CurrentUser.get();
        Boolean owner = jdbc.queryForObject("select teacher_id = ? from class_group where id = ?", Boolean.class, u.id(), id);
        if (!u.isAdmin() && !Boolean.TRUE.equals(owner)) {
            throw BusinessException.forbidden("Só o professor da turma ou um administrador pode fazer isso.");
        }
    }

    String newCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
