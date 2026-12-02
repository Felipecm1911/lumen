package br.com.lumen.duel;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.content.domain.Lesson;
import br.com.lumen.content.service.ContentService;
import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;

/**
 * Duelo entre colegas de turma: os dois fazem o quiz da mesma aula em até 3 dias; vale a 1ª tentativa (valendo,
 * não treino) de cada um depois do desafio. Vence quem acertar mais (em %). O prêmio é a conquista Duelista,
 * uma vez só: duelo não é fábrica de XP.
 */
@Service
public class DuelService {

    static final Duration TO_ANSWER = Duration.ofDays(3);

    public enum Outcome { WAITING_ME, WAITING_THEM, WON, LOST, DRAW, EXPIRED }

    public record Opponent(UUID id, String name) {}

    public record DuelView(UUID id, UUID lessonId, String lessonTitle, String opponentName, boolean challengedByMe,
            Integer myPercent, Integer theirPercent, Outcome outcome, Instant expiresAt) {}

    private final JdbcTemplate jdbc;
    private final ContentService content;

    DuelService(JdbcTemplate jdbc, ContentService content) {
        this.jdbc = jdbc;
        this.content = content;
    }

    /**
     * Colegas que dividem uma turma com o aluno. Quem escolheu ficar anônimo ou oculto no ranking não aparece:
     * pediu para não ser comparado.
     */
    @Transactional(readOnly = true)
    public List<Opponent> opponents() {
        UUID me = requireStudent();
        return jdbc.query("""
                select distinct u.id, u.name from class_member mine
                join class_member other on other.class_id = mine.class_id and other.student_id <> mine.student_id
                join app_user u on u.id = other.student_id
                where mine.student_id = ? and u.active and u.ranking_visibility = 'PUBLIC'
                order by u.name
                """, (rs, i) -> new Opponent(rs.getObject(1, UUID.class), rs.getString(2)), me);
    }

    @Transactional
    public DuelView challenge(UUID opponentId, UUID lessonId) {
        UUID me = requireStudent();
        if (opponents().stream().noneMatch(o -> o.id().equals(opponentId))) {
            throw BusinessException.badRequest("Só dá para desafiar colegas da sua turma que aparecem no ranking.");
        }
        Lesson lesson = content.readableLesson(lessonId);
        Boolean open = jdbc.queryForObject("""
                select exists (select 1 from duel where lesson_id = ? and expires_at > now()
                  and ((challenger_attempt is null or opponent_attempt is null))
                  and ((challenger_id = ? and opponent_id = ?) or (challenger_id = ? and opponent_id = ?)))
                """, Boolean.class, lessonId, me, opponentId, opponentId, me);
        if (Boolean.TRUE.equals(open)) {
            throw BusinessException.conflict("Vocês já têm um duelo em andamento nesta aula.");
        }
        UUID id = UUID.randomUUID();
        jdbc.update("insert into duel (id, lesson_id, challenger_id, opponent_id, expires_at) values (?, ?, ?, ?, ?)",
                id, lesson.getId(), me, opponentId, Timestamp.from(Instant.now().plus(TO_ANSWER)));
        return mine().stream().filter(d -> d.id().equals(id)).findFirst().orElseThrow();
    }

    /**
     * Chamado no envio de uma tentativa valendo: preenche o lugar do aluno nos duelos abertos daquela aula.
     * Devolve quem venceu os duelos que terminaram agora (para avaliar a conquista dele).
     */
    public List<UUID> recordAttempt(UUID studentId, UUID lessonId, UUID attemptId) {
        // só vale tentativa começada depois do desafio (ninguém usa uma nota antiga)
        jdbc.update("""
                update duel set challenger_attempt = ? where challenger_id = ? and lesson_id = ?
                  and challenger_attempt is null and expires_at > now()
                  and created_at <= (select started_at from quiz_attempt where id = ?)
                """, attemptId, studentId, lessonId, attemptId);
        jdbc.update("""
                update duel set opponent_attempt = ? where opponent_id = ? and lesson_id = ?
                  and opponent_attempt is null and expires_at > now()
                  and created_at <= (select started_at from quiz_attempt where id = ?)
                """, attemptId, studentId, lessonId, attemptId);
        return jdbc.queryForList("""
                select case when c.correct_count * 100 / c.total > o.correct_count * 100 / o.total then d.challenger_id
                            else d.opponent_id end
                from duel d join quiz_attempt c on c.id = d.challenger_attempt join quiz_attempt o on o.id = d.opponent_attempt
                where (d.challenger_attempt = ? or d.opponent_attempt = ?)
                  and c.correct_count * 100 / c.total <> o.correct_count * 100 / o.total
                """, UUID.class, attemptId, attemptId);
    }

    /** Duelos do aluno, os em andamento primeiro. */
    @Transactional(readOnly = true)
    public List<DuelView> mine() {
        UUID me = requireStudent();
        return jdbc.query("""
                select d.id, l.id, l.title, u.name, d.challenger_id = ?,
                       case when d.challenger_id = ? then c.correct_count * 100 / nullif(c.total, 0)
                            else o.correct_count * 100 / nullif(o.total, 0) end,
                       case when d.challenger_id = ? then o.correct_count * 100 / nullif(o.total, 0)
                            else c.correct_count * 100 / nullif(c.total, 0) end,
                       d.expires_at
                from duel d join lesson l on l.id = d.lesson_id
                join app_user u on u.id = case when d.challenger_id = ? then d.opponent_id else d.challenger_id end
                left join quiz_attempt c on c.id = d.challenger_attempt
                left join quiz_attempt o on o.id = d.opponent_attempt
                where d.challenger_id = ? or d.opponent_id = ?
                order by d.created_at desc limit 20
                """, (rs, i) -> {
            Integer mineP = (Integer) rs.getObject(6);
            Integer theirs = (Integer) rs.getObject(7);
            Instant expires = rs.getTimestamp(8).toInstant();
            Outcome outcome;
            if (mineP != null && theirs != null) {
                outcome = mineP > theirs ? Outcome.WON : mineP < theirs ? Outcome.LOST : Outcome.DRAW;
            } else if (expires.isBefore(Instant.now())) {
                outcome = Outcome.EXPIRED;
            } else {
                outcome = mineP == null ? Outcome.WAITING_ME : Outcome.WAITING_THEM;
            }
            // o resultado do outro só aparece quando os dois terminaram: ninguém responde sabendo a nota a bater
            return new DuelView(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3), rs.getString(4),
                    rs.getBoolean(5), mineP, mineP != null && theirs != null ? theirs : null, outcome, expires);
        }, me, me, me, me, me, me);
    }

    private static UUID requireStudent() {
        CurrentUser u = CurrentUser.get();
        if (u.role() != Role.STUDENT) {
            throw BusinessException.forbidden("Duelos são entre alunos.");
        }
        return u.id();
    }
}
