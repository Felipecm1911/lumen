package br.com.lumen.gamification.service;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.gamification.domain.GamificationRules;
import br.com.lumen.gamification.domain.LeagueRules;
import br.com.lumen.gamification.domain.LeagueRules.Standing;
import br.com.lumen.gamification.domain.LeagueRules.Tier;
import br.com.lumen.shared.Clock;
import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;

/**
 * Ligas semanais. A semana atual é aberta uma vez (trava no banco) a partir do fechamento da anterior, pela regra
 * pura de {@link LeagueRules}. A tabela de XP é o mesmo livro-razão do ranking: nada novo para fraudar.
 */
@Service
public class LeagueService {

    public enum Zone { UP, STAY, DOWN }

    public record LeagueEntry(int position, String name, long xp, boolean me, Zone zone) {}

    public record League(Tier tier, LocalDate weekStart, int daysLeft, int promote, int demote, List<LeagueEntry> standings) {}

    private final JdbcTemplate jdbc;
    private final Clock clock;

    LeagueService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    LocalDate currentWeek() {
        return GamificationRules.challengeFor(clock.today()).weekStart();
    }

    /** De hora em hora (e em cada leitura): abre a semana se ainda não foi aberta. Idempotente. */
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    @Transactional
    public void openCurrentWeek() {
        openWeek(currentWeek());
    }

    /** Abre a semana que começa em `week` a partir do fechamento da anterior (público para testes de semanas isoladas). */
    @Transactional
    public void openWeek(LocalDate week) {
        jdbc.queryForObject("select pg_advisory_xact_lock(hashtext('league-week'))::text", String.class);
        Boolean opened = jdbc.queryForObject("select exists (select 1 from league_membership where week_start = ?)",
                Boolean.class, Date.valueOf(week));
        if (Boolean.TRUE.equals(opened)) return;

        LocalDate previous = week.minusWeeks(1);
        List<Standing> closed = jdbc.query("""
                select m.student_id, m.tier, coalesce(sum(e.amount), 0)
                from league_membership m
                left join xp_event e on e.student_id = m.student_id and e.created_at >= ? and e.created_at < ?
                where m.week_start = ?
                group by m.student_id, m.tier
                """, (rs, i) -> new Standing(rs.getObject(1, UUID.class), Tier.valueOf(rs.getString(2)), rs.getLong(3)),
                start(previous), start(week), Date.valueOf(previous));
        Map<UUID, Tier> next = LeagueRules.next(closed);
        next.forEach((student, tier) -> jdbc.update(
                "insert into league_membership (student_id, week_start, tier) values (?, ?, ?) on conflict do nothing",
                student, Date.valueOf(week), tier.name()));
        // quem não estava em liga nenhuma começa no Bronze
        jdbc.update("""
                insert into league_membership (student_id, week_start, tier)
                select id, ?, 'BRONZE' from app_user where role = 'STUDENT' and active
                on conflict do nothing
                """, Date.valueOf(week));
    }

    /** A liga do aluno nesta semana, com a classificação e as zonas de subida e queda. */
    @Transactional
    public League mine() {
        CurrentUser u = CurrentUser.get();
        if (u.role() != Role.STUDENT) return null;
        openCurrentWeek();
        LocalDate week = currentWeek();
        jdbc.update("insert into league_membership (student_id, week_start, tier) values (?, ?, 'BRONZE') on conflict do nothing",
                u.id(), Date.valueOf(week));
        Tier tier = Tier.valueOf(jdbc.queryForObject("select tier from league_membership where student_id = ? and week_start = ?",
                String.class, u.id(), Date.valueOf(week)));

        record Row(UUID id, String name, String vis, long xp) {}
        List<Row> rows = jdbc.query("""
                select u.id, u.name, u.ranking_visibility, coalesce(sum(e.amount), 0) as xp
                from league_membership m join app_user u on u.id = m.student_id
                left join xp_event e on e.student_id = u.id and e.created_at >= ?
                where m.week_start = ? and m.tier = ? and u.active
                group by u.id order by xp desc, u.id
                """, (rs, i) -> new Row(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getLong(4)),
                start(week), Date.valueOf(week), tier.name());

        int n = rows.size();
        int promote = tier == Tier.DIAMANTE ? 0 : LeagueRules.promoteCount(n);
        int demote = tier == Tier.BRONZE ? 0 : LeagueRules.promoteCount(n);
        List<LeagueEntry> entries = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            Row r = rows.get(i);
            boolean me = r.id().equals(u.id());
            if (!me && "HIDDEN".equals(r.vis())) continue; // oculto some da lista dos outros, mas conta na posição
            Zone zone = i < promote && r.xp() > 0 ? Zone.UP : i >= n - demote || (tier != Tier.BRONZE && r.xp() == 0) ? Zone.DOWN : Zone.STAY;
            String name = !me && "ANONYMOUS".equals(r.vis()) ? RankingService.ANONYMOUS_NAME : r.name();
            entries.add(new LeagueEntry(i + 1, name, r.xp(), me, zone));
        }
        int daysLeft = (int) ChronoUnit.DAYS.between(clock.today(), week.plusWeeks(1));
        return new League(tier, week, daysLeft, promote, demote, entries);
    }

    private Timestamp start(LocalDate day) {
        return Timestamp.from(day.atStartOfDay(clock.zone()).toInstant());
    }
}
