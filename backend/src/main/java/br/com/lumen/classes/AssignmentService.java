package br.com.lumen.classes;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.content.domain.Lesson;
import br.com.lumen.content.service.ContentService;
import br.com.lumen.shared.Clock;
import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;

/**
 * Tarefas: o professor passa uma aula para a turma com prazo. Feita = melhor tentativa do aluno na aula com
 * pelo menos {@link Lesson#PASS_PERCENT}% (o mesmo critério de "aula concluída").
 */
@Service
public class AssignmentService {

    public enum Status { DONE, PENDING, LATE }

    /** Visão do professor: quantos fizeram e quem falta. */
    public record ClassAssignment(UUID id, UUID lessonId, String lessonTitle, LocalDate dueOn, long done, long members,
            List<String> pending) {}

    /** Visão do aluno. */
    public record MyAssignment(UUID id, UUID lessonId, String lessonTitle, String subjectName, String subjectColor,
            String className, LocalDate dueOn, Status status) {}

    private final JdbcTemplate jdbc;
    private final ClassService classes;
    private final ContentService content;
    private final Clock clock;

    AssignmentService(JdbcTemplate jdbc, ClassService classes, ContentService content, Clock clock) {
        this.jdbc = jdbc;
        this.classes = classes;
        this.content = content;
        this.clock = clock;
    }

    @Transactional
    public ClassAssignment create(UUID classId, UUID lessonId, LocalDate dueOn) {
        classes.requireManaged(classId);
        Lesson lesson = content.readableLesson(lessonId);
        if (dueOn.isBefore(clock.today())) {
            throw BusinessException.badRequest("O prazo não pode estar no passado.");
        }
        UUID id = UUID.randomUUID();
        // UNIQUE (turma, aula): a mesma aula duas vezes para a turma vira 409
        jdbc.update("insert into assignment (id, class_id, lesson_id, due_on, created_by) values (?, ?, ?, ?, ?)", id,
                classId, lessonId, Date.valueOf(dueOn), CurrentUser.get().id());
        return forClass(classId).stream().filter(a -> a.id().equals(id)).findFirst()
                .orElse(new ClassAssignment(id, lessonId, lesson.getTitle(), dueOn, 0, 0, List.of()));
    }

    @Transactional(readOnly = true)
    public List<ClassAssignment> forClass(UUID classId) {
        classes.requireManaged(classId);
        return jdbc.query("""
                select t.id, l.id, l.title, t.due_on,
                       count(m.student_id) filter (where d.done), count(m.student_id),
                       coalesce(array_agg(u.name order by u.name) filter (where m.student_id is not null and not coalesce(d.done, false)), '{}')
                from assignment t join lesson l on l.id = t.lesson_id
                     left join class_member m on m.class_id = t.class_id
                     left join app_user u on u.id = m.student_id
                     left join lateral (
                         select bool_or(a.correct_count * 100 / a.total >= ?) as done from quiz_attempt a
                         where a.lesson_id = t.lesson_id and a.student_id = m.student_id
                           and a.submitted_at is not null and a.total > 0
                     ) d on true
                where t.class_id = ?
                group by t.id, l.id order by t.due_on, l.title
                """, (rs, i) -> new ClassAssignment(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                rs.getString(3), rs.getObject(4, LocalDate.class), rs.getLong(5), rs.getLong(6),
                Arrays.asList((String[]) rs.getArray(7).getArray())), Lesson.PASS_PERCENT, classId);
    }

    @Transactional
    public void delete(UUID id) {
        UUID classId = jdbc.query("select class_id from assignment where id = ?",
                rs -> rs.next() ? rs.getObject(1, UUID.class) : null, id);
        if (classId == null) {
            throw BusinessException.notFound("Tarefa não encontrada.");
        }
        classes.requireManaged(classId);
        jdbc.update("delete from assignment where id = ?", id);
    }

    /** Tarefas das turmas do aluno: pendentes e atrasadas primeiro, depois pelo prazo. */
    @Transactional(readOnly = true)
    public List<MyAssignment> mine() {
        CurrentUser u = CurrentUser.get();
        if (u.role() != Role.STUDENT) return List.of();
        LocalDate today = clock.today();
        return jdbc.query("""
                select t.id, l.id, l.title, s.name, s.color, c.name, t.due_on,
                       exists (select 1 from quiz_attempt a where a.lesson_id = l.id and a.student_id = ?
                               and a.submitted_at is not null and a.total > 0 and a.correct_count * 100 / a.total >= ?)
                from assignment t join class_member m on m.class_id = t.class_id and m.student_id = ?
                     join class_group c on c.id = t.class_id join lesson l on l.id = t.lesson_id
                     join module mo on mo.id = l.module_id join subject s on s.id = mo.subject_id
                where s.published
                order by 8, t.due_on, l.title
                """, (rs, i) -> {
            LocalDate due = rs.getObject(7, LocalDate.class);
            Status status = rs.getBoolean(8) ? Status.DONE : due.isBefore(today) ? Status.LATE : Status.PENDING;
            return new MyAssignment(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3),
                    rs.getString(4), rs.getString(5), rs.getString(6), due, status);
        }, u.id(), Lesson.PASS_PERCENT, u.id());
    }
}
