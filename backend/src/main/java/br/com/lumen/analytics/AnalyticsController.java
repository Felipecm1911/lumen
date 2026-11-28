package br.com.lumen.analytics;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.lumen.classes.ClassService;
import br.com.lumen.content.api.ContentDtos.SubjectDetail;
import br.com.lumen.content.service.ContentService;
import br.com.lumen.content.domain.Lesson;
import br.com.lumen.review.ReviewService;
import br.com.lumen.shared.Clock;
import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;

/** Painéis de leitura: SQL direto, sem regra de negócio além do acesso. */
@RestController
class AnalyticsController {

    record DayXp(LocalDate day, long xp) {}

    record SubjectPerformance(UUID subjectId, String name, String color, long attempts, int accuracy) {}

    record LessonToReview(UUID lessonId, String title, String subjectName, String subjectColor, int bestPercent) {}

    record NextLesson(UUID lessonId, String title, String subjectName, String subjectColor) {}

    record MissedQuestion(UUID questionId, String statement, UUID lessonId, String lessonTitle, long misses) {}

    record StudentDashboard(List<DayXp> xpByDay, List<SubjectPerformance> subjects, List<LessonToReview> toReview,
            List<NextLesson> next, List<MissedQuestion> missed, long reviewDue) {}

    record LessonStats(UUID lessonId, String title, long attempts, Integer accuracy) {}

    record HardQuestion(UUID questionId, String statement, String lessonTitle, long answers, int errorRate) {}

    record SubjectDashboard(UUID subjectId, String name, long activeStudents, long attempts, Integer accuracy,
            List<LessonStats> lessons, List<HardQuestion> hardest) {}

    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final ContentService content;
    private final ReviewService spaced;
    private final ClassService classes;

    AnalyticsController(JdbcTemplate jdbc, Clock clock, ContentService content, ReviewService spaced, ClassService classes) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.content = content;
        this.spaced = spaced;
        this.classes = classes;
    }

    @GetMapping("/api/dashboard/student")
    @Transactional(readOnly = true)
    StudentDashboard student() {
        UUID me = CurrentUser.get().id();
        String zone = clock.zone().getId();
        LocalDate today = clock.today();
        LocalDate from = today.minusDays(29);

        Map<LocalDate, Long> xp = jdbc.query("""
                select (created_at at time zone ?)::date as d, sum(amount) from xp_event
                where student_id = ? and created_at >= ? group by d
                """, (rs, i) -> Map.entry(rs.getObject(1, LocalDate.class), rs.getLong(2)),
                zone, me, Timestamp.from(from.atStartOfDay(clock.zone()).toInstant()))
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        List<DayXp> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(today); d = d.plusDays(1)) {
            days.add(new DayXp(d, xp.getOrDefault(d, 0L)));
        }

        List<SubjectPerformance> subjects = jdbc.query("""
                select s.id, s.name, s.color, count(a.id), (sum(a.correct_count) * 100 / nullif(sum(a.total), 0))
                from quiz_attempt a join lesson l on l.id = a.lesson_id join module m on m.id = l.module_id
                     join subject s on s.id = m.subject_id
                where a.student_id = ? and a.submitted_at is not null
                group by s.id order by s.name
                """, (rs, i) -> new SubjectPerformance(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                rs.getLong(4), rs.getInt(5)), me);

        List<LessonToReview> review = jdbc.query("""
                select l.id, l.title, s.name, s.color, max(a.correct_count * 100 / a.total) as best
                from quiz_attempt a join lesson l on l.id = a.lesson_id join module m on m.id = l.module_id
                     join subject s on s.id = m.subject_id
                where a.student_id = ? and a.submitted_at is not null and a.total > 0 and s.published
                group by l.id, s.id having max(a.correct_count * 100 / a.total) < ?
                order by best limit 5
                """, (rs, i) -> new LessonToReview(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getInt(5)), me, Lesson.PASS_PERCENT);

        // próximas aulas: as primeiras ainda não tentadas, na ordem do curso, em disciplinas que o aluno já começou
        // (ou em qualquer publicada, para quem não começou nada)
        List<NextLesson> next = jdbc.query("""
                with started as (
                    select distinct m.subject_id from quiz_attempt a join lesson l on l.id = a.lesson_id
                    join module m on m.id = l.module_id where a.student_id = ?
                )
                select l.id, l.title, s.name, s.color from lesson l join module m on m.id = l.module_id
                     join subject s on s.id = m.subject_id
                where s.published
                  and exists (select 1 from question q where q.lesson_id = l.id and not q.archived)
                  and not exists (select 1 from quiz_attempt a where a.lesson_id = l.id and a.student_id = ?
                                  and a.submitted_at is not null)
                  and (s.id in (select subject_id from started) or not exists (select 1 from started))
                order by s.name, m.position, l.position limit 3
                """, (rs, i) -> new NextLesson(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                rs.getString(4)), me, me);

        List<MissedQuestion> missed = jdbc.query("""
                select q.id, q.statement, l.id, l.title, count(*) as misses
                from attempt_answer x join quiz_attempt a on a.id = x.attempt_id join question q on q.id = x.question_id
                     join lesson l on l.id = q.lesson_id
                where a.student_id = ? and x.correct = false and not q.archived
                  and not exists (select 1 from attempt_answer y join quiz_attempt b on b.id = y.attempt_id
                                  where b.student_id = a.student_id and y.question_id = q.id and y.correct
                                    and b.submitted_at > a.submitted_at)
                group by q.id, l.id order by misses desc, q.statement limit 5
                """, (rs, i) -> new MissedQuestion(rs.getObject(1, UUID.class), rs.getString(2),
                rs.getObject(3, UUID.class), rs.getString(4), rs.getLong(5)), me);

        return new StudentDashboard(days, subjects, review, next, missed, spaced.dueCount(me));
    }

    /** Filtro opcional por turma: os dois `?` recebem o mesmo classId (null = todos os alunos). */
    private static final String IN_CLASS =
            "(?::uuid is null or a.student_id in (select student_id from class_member where class_id = ?::uuid))";

    /** Painel da disciplina, opcionalmente só de uma turma: só quem edita a disciplina (professor dono ou admin). */
    @GetMapping("/api/dashboard/subjects/{id}")
    @Transactional(readOnly = true)
    SubjectDashboard subject(@PathVariable UUID id, @RequestParam(required = false) UUID classId) {
        SubjectDetail s = editableSubject(id, classId);
        Timestamp since = Timestamp.from(clock.today().minusDays(30).atStartOfDay(clock.zone()).toInstant());
        Map<String, Object> totals = jdbc.queryForMap("""
                select count(distinct a.student_id) filter (where a.submitted_at >= ?) as active,
                       count(a.id) as attempts,
                       sum(a.correct_count) * 100 / nullif(sum(a.total), 0) as accuracy
                from quiz_attempt a join lesson l on l.id = a.lesson_id join module m on m.id = l.module_id
                where m.subject_id = ? and a.submitted_at is not null and %s
                """.formatted(IN_CLASS), since, id, classId, classId);
        List<LessonStats> lessons = jdbc.query("""
                select l.id, l.title, count(a.id), sum(a.correct_count) * 100 / nullif(sum(a.total), 0)
                from lesson l join module m on m.id = l.module_id
                     left join quiz_attempt a on a.lesson_id = l.id and a.submitted_at is not null and %s
                where m.subject_id = ?
                group by l.id, m.position order by m.position, l.position
                """.formatted(IN_CLASS), (rs, i) -> new LessonStats(rs.getObject(1, UUID.class), rs.getString(2),
                rs.getLong(3), rs.getObject(4) == null ? null : rs.getInt(4)), classId, classId, id);
        List<HardQuestion> hardest = jdbc.query("""
                select q.id, q.statement, l.title, count(*), (count(*) filter (where not x.correct)) * 100 / count(*) as err
                from attempt_answer x join quiz_attempt a on a.id = x.attempt_id
                     join question q on q.id = x.question_id join lesson l on l.id = q.lesson_id
                     join module m on m.id = l.module_id
                where m.subject_id = ? and x.correct is not null and not q.archived and %s
                group by q.id, l.id
                order by err desc, count(*) desc limit 5
                """.formatted(IN_CLASS), (rs, i) -> new HardQuestion(rs.getObject(1, UUID.class), rs.getString(2),
                rs.getString(3), rs.getLong(4), rs.getInt(5)), id, classId, classId);
        return new SubjectDashboard(id, s.name(), ((Number) totals.get("active")).longValue(),
                ((Number) totals.get("attempts")).longValue(),
                totals.get("accuracy") == null ? null : ((Number) totals.get("accuracy")).intValue(), lessons, hardest);
    }

    /**
     * Planilha (CSV para Excel em português: ";" e BOM UTF-8) com uma linha por aluno e aula: tentativas,
     * melhor acerto e último envio. Mesmo acesso e filtro do painel.
     */
    @GetMapping(value = "/api/dashboard/subjects/{id}/export.csv", produces = "text/csv;charset=UTF-8")
    @Transactional(readOnly = true)
    ResponseEntity<String> export(@PathVariable UUID id, @RequestParam(required = false) UUID classId) {
        SubjectDetail s = editableSubject(id, classId);
        StringBuilder csv = new StringBuilder("﻿").append(Csv.row("Aluno", "E-mail", "Módulo", "Aula", "Tentativas",
                "Melhor acerto (%)", "Último envio"));
        DateTimeFormatter when = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(clock.zone());
        jdbc.query("""
                select u.name, u.email, m.title, l.title, count(a.id), max(a.correct_count * 100 / a.total), max(a.submitted_at)
                from quiz_attempt a join app_user u on u.id = a.student_id
                     join lesson l on l.id = a.lesson_id join module m on m.id = l.module_id
                where m.subject_id = ? and a.submitted_at is not null and a.total > 0 and %s
                group by u.id, m.id, l.id order by u.name, u.id, m.position, l.position
                """.formatted(IN_CLASS), rs -> {
            csv.append(Csv.row(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                    Long.toString(rs.getLong(5)), Integer.toString(rs.getInt(6)),
                    when.format(rs.getTimestamp(7).toInstant())));
        }, id, classId, classId);
        String file = "lumen-" + Csv.slug(s.name()) + "-" + clock.today() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file).build().toString())
                .body(csv.toString());
    }

    /** Disciplina que o usuário edita; com turma, ela também precisa ser dele (ou ele é admin). */
    private SubjectDetail editableSubject(UUID id, UUID classId) {
        SubjectDetail s = content.subject(id);
        if (!s.canEdit()) {
            throw BusinessException.forbidden("Só o professor da disciplina ou um administrador vê o painel da turma.");
        }
        if (classId != null) {
            classes.requireVisible(classId);
        }
        return s;
    }
}
