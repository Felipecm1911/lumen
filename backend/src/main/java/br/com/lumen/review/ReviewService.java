package br.com.lumen.review;

import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import br.com.lumen.review.domain.SpacedReview;
import br.com.lumen.review.domain.SpacedReview.Item;
import br.com.lumen.shared.Clock;

/** Agenda de revisão espaçada do aluno. A regra está em {@link SpacedReview}; aqui só a persistência. */
@Service
public class ReviewService {

    public static final int QUIZ_SIZE = 10;
    public static final int DAILY_XP = 10;

    private final JdbcTemplate jdbc;
    private final Clock clock;

    ReviewService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** Chamado no envio de qualquer quiz, na mesma transação. questionId → acertou. */
    public void record(UUID studentId, Map<UUID, Boolean> results) {
        LocalDate today = clock.today();
        Map<UUID, Item> current = new HashMap<>();
        jdbc.query("select question_id, stage, due_on from review_item where student_id = ? and question_id = any(?)",
                rs -> {
                    current.put(rs.getObject(1, UUID.class), new Item(rs.getInt(2), rs.getObject(3, LocalDate.class)));
                }, studentId, results.keySet().toArray(UUID[]::new));
        results.forEach((questionId, correct) -> {
            Item before = current.get(questionId);
            Item after = SpacedReview.after(before, correct, today);
            if (after == null) {
                if (before != null) {
                    jdbc.update("delete from review_item where student_id = ? and question_id = ?", studentId, questionId);
                }
            } else if (!after.equals(before)) {
                jdbc.update("""
                        insert into review_item (student_id, question_id, stage, due_on) values (?, ?, ?, ?)
                        on conflict (student_id, question_id) do update set stage = excluded.stage, due_on = excluded.due_on
                        """, studentId, questionId, after.stage(), Date.valueOf(after.dueOn()));
            }
        });
    }

    /** Questões vencidas, ainda ativas e de disciplinas publicadas (as mais atrasadas primeiro). */
    public List<UUID> dueQuestions(UUID studentId) {
        return jdbc.queryForList("""
                select r.question_id from review_item r
                join question q on q.id = r.question_id join lesson l on l.id = q.lesson_id
                join module m on m.id = l.module_id join subject s on s.id = m.subject_id
                where r.student_id = ? and r.due_on <= ? and not q.archived and s.published
                order by r.due_on, r.question_id limit ?
                """, UUID.class, studentId, Date.valueOf(clock.today()), QUIZ_SIZE);
    }

    public long dueCount(UUID studentId) {
        return jdbc.queryForObject("""
                select count(*) from review_item r
                join question q on q.id = r.question_id join lesson l on l.id = q.lesson_id
                join module m on m.id = l.module_id join subject s on s.id = m.subject_id
                where r.student_id = ? and r.due_on <= ? and not q.archived and s.published
                """, Long.class, studentId, Date.valueOf(clock.today()));
    }

    /** Chave do prêmio diário no livro-razão de XP. */
    public String todayKey() {
        return clock.today().toString();
    }
}
