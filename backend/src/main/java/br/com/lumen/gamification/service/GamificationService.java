package br.com.lumen.gamification.service;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.gamification.domain.Achievement;
import br.com.lumen.gamification.domain.GamificationRules;
import br.com.lumen.gamification.domain.StudentStats;
import br.com.lumen.gamification.domain.WeeklyChallenge;
import br.com.lumen.shared.Clock;

/**
 * Único lugar que credita XP. O crédito é um INSERT no livro-razão com chave única
 * (aluno, origem, referência): repetir o mesmo prêmio, mesmo em pedidos simultâneos, não soma nada.
 */
@Service
public class GamificationService {

    public enum Source { QUESTION, PERFECT, ACHIEVEMENT, CHALLENGE, REVIEW }

    public record Unlocked(Achievement achievement, int xp) {}

    public record ChallengeProgress(WeeklyChallenge challenge, int progress, boolean completed) {}

    public record Profile(long xp, int level, long levelStartXp, long nextLevelXp, int streak, int streakShields, long weekXp,
            int weeklyGoal, long quizzesThisWeek, ChallengeProgress challenge, Map<Achievement, Instant> achievements) {}

    private final JdbcTemplate jdbc;
    private final Clock clock;

    GamificationService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** Credita XP uma única vez por (aluno, origem, referência). Devolve o que entrou (0 se já existia). */
    public int award(UUID studentId, Source source, String ref, int amount) {
        int rows = jdbc.update("""
                insert into xp_event (student_id, amount, source, ref) values (?, ?, ?, ?)
                on conflict (student_id, source, ref) do nothing
                """, studentId, amount, source.name(), ref);
        return rows == 1 ? amount : 0;
    }

    public long totalXp(UUID studentId) {
        return jdbc.queryForObject("select coalesce(sum(amount), 0) from xp_event where student_id = ?", Long.class,
                studentId);
    }

    /**
     * Depois de cada envio: libera conquistas e o desafio semanal. Repete porque uma recompensa pode
     * liberar outra (ex.: o XP de uma conquista leva ao nível 5).
     */
    @Transactional
    public List<Unlocked> evaluate(UUID studentId) {
        List<Unlocked> unlocked = new ArrayList<>();
        ChallengeProgress cp = challengeProgress(studentId);
        if (cp.completed()) {
            int xp = award(studentId, Source.CHALLENGE, cp.challenge().key(), WeeklyChallenge.REWARD_XP);
            if (xp > 0) unlocked.add(new Unlocked(null, xp));
        }
        for (int round = 0; round < Achievement.values().length; round++) {
            boolean any = false;
            for (Achievement a : Achievement.earned(stats(studentId))) {
                int inserted = jdbc.update("""
                        insert into student_achievement (student_id, code) values (?, ?) on conflict do nothing
                        """, studentId, a.name());
                if (inserted == 1) {
                    unlocked.add(new Unlocked(a, award(studentId, Source.ACHIEVEMENT, a.name(), a.rewardXp())));
                    any = true;
                }
            }
            if (!any) break;
        }
        return unlocked;
    }

    @Transactional(readOnly = true)
    public Profile profile(UUID studentId) {
        long xp = totalXp(studentId);
        int level = GamificationRules.levelFor(xp);
        Map<Achievement, Instant> achievements = new HashMap<>();
        jdbc.query("select code, unlocked_at from student_achievement where student_id = ?", rs -> {
            achievements.put(Achievement.valueOf(rs.getString(1)), rs.getTimestamp(2).toInstant());
        }, studentId);
        Integer goal = jdbc.queryForObject("select weekly_goal from app_user where id = ?", Integer.class, studentId);
        GamificationRules.Streak streak = streakInfo(studentId);
        return new Profile(xp, level, GamificationRules.xpForLevel(level), GamificationRules.xpForLevel(level + 1),
                streak.days(), streak.shields(), weekXp(studentId), goal, weekCount(studentId, "*", "true"), challengeProgress(studentId),
                achievements);
    }

    public int streak(UUID studentId) {
        return streakInfo(studentId).days();
    }

    public GamificationRules.Streak streakInfo(UUID studentId) {
        List<LocalDate> days = jdbc.queryForList("""
                select distinct (submitted_at at time zone ?)::date from quiz_attempt
                where student_id = ? and not practice and submitted_at > now() - interval '400 days'
                """, LocalDate.class, clock.zone().getId(), studentId);
        return GamificationRules.streakWithShields(new HashSet<>(days), clock.today());
    }

    public Instant weekStart() {
        return GamificationRules.challengeFor(clock.today()).weekStart().atStartOfDay(clock.zone()).toInstant();
    }

    private long weekXp(UUID studentId) {
        return jdbc.queryForObject("select coalesce(sum(amount), 0) from xp_event where student_id = ? and created_at >= ?",
                Long.class, studentId, Timestamp.from(weekStart()));
    }

    /** Contagem sobre as tentativas enviadas nesta semana; `what` e `filter` são fixos no código, nunca vêm do usuário. */
    private long weekCount(UUID studentId, String what, String filter) {
        return jdbc.queryForObject("select count(" + what + ") from quiz_attempt where student_id = ? and not practice and submitted_at >= ? and "
                + filter, Long.class, studentId, Timestamp.from(weekStart()));
    }

    /** Conta aulas/questões diferentes: repetir o mesmo quiz não adianta o desafio. */
    ChallengeProgress challengeProgress(UUID studentId) {
        WeeklyChallenge c = GamificationRules.challengeFor(clock.today());
        long progress = switch (c.kind()) {
            case SUBMIT_QUIZZES -> weekCount(studentId, "distinct lesson_id", "true");
            case PERFECT_QUIZZES -> weekCount(studentId, "distinct lesson_id", "correct_count = total");
            case CORRECT_ANSWERS -> jdbc.queryForObject("""
                    select count(distinct x.question_id) from attempt_answer x join quiz_attempt a on a.id = x.attempt_id
                    where a.student_id = ? and not a.practice and a.submitted_at >= ? and x.correct
                    """, Long.class, studentId, Timestamp.from(weekStart()));
        };
        return new ChallengeProgress(c, (int) Math.min(progress, c.target()), progress >= c.target());
    }

    private StudentStats stats(UUID studentId) {
        Map<String, Object> row = jdbc.queryForMap("""
                select count(*) filter (where submitted_at is not null) as quizzes,
                       count(*) filter (where submitted_at is not null and correct_count = total) as perfect
                from quiz_attempt where student_id = ? and not practice
                """, studentId);
        long challenges = jdbc.queryForObject("select count(*) from xp_event where student_id = ? and source = 'CHALLENGE'",
                Long.class, studentId);
        long duelsWon = jdbc.queryForObject("""
                select count(*) from duel d
                join quiz_attempt c on c.id = d.challenger_attempt join quiz_attempt o on o.id = d.opponent_attempt
                where c.submitted_at is not null and o.submitted_at is not null
                  and ((d.challenger_id = ? and c.correct_count * 100 / c.total > o.correct_count * 100 / o.total)
                    or (d.opponent_id = ? and o.correct_count * 100 / o.total > c.correct_count * 100 / c.total))
                """, Long.class, studentId, studentId);
        return new StudentStats(((Number) row.get("quizzes")).longValue(), ((Number) row.get("perfect")).longValue(),
                streak(studentId), challenges, GamificationRules.levelFor(totalXp(studentId)), duelsWon);
    }
}
