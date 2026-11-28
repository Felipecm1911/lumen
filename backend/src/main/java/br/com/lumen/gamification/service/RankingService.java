package br.com.lumen.gamification.service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.gamification.domain.GamificationRules;
import br.com.lumen.shared.security.CurrentUser;

/**
 * Ranking só de alunos ativos. Privacidade: HIDDEN fica fora, ANONYMOUS aparece sem nome.
 * Quem pede sempre vê a própria posição, mesmo oculto — sem que ela empurre a dos outros.
 */
@Service
public class RankingService {

    static final int TOP = 20;
    public static final String ANONYMOUS_NAME = "Estudante anônimo";

    public record Entry(int position, String name, long xp, int level, boolean me, boolean hidden) {}

    public record Ranking(String period, List<Entry> top, Entry me) {}

    private final JdbcTemplate jdbc;
    private final GamificationService gamification;

    RankingService(JdbcTemplate jdbc, GamificationService gamification) {
        this.jdbc = jdbc;
        this.gamification = gamification;
    }

    @Transactional(readOnly = true)
    /** classId null = escola toda; senão só os alunos da turma (o acesso à turma é checado por quem chama). */
    public Ranking ranking(boolean allTime, UUID classId) {
        UUID me = CurrentUser.get().id();
        Instant since = allTime ? Instant.EPOCH : gamification.weekStart();
        // shortcut: soma todo o xp_event e traz todos os alunos a cada pedido; ok para centenas de alunos,
        // com dezenas de milhares cortar o top 20 no SQL (mantendo a linha do próprio aluno) ou cachear por 1 min.
        // v: ranking público; h: o próprio aluno oculto, com a posição que teria (sem empurrar ninguém)
        List<Entry> rows = jdbc.query("""
                with t as (
                    select u.id, u.name, u.ranking_visibility as vis,
                           coalesce(sum(e.amount), 0) as total,
                           coalesce(sum(e.amount) filter (where e.created_at >= ?), 0) as period
                    from app_user u left join xp_event e on e.student_id = u.id
                    where u.role = 'STUDENT' and u.active and (u.ranking_visibility <> 'HIDDEN' or u.id = ?)
                      and (?::uuid is null or u.id in (select student_id from class_member where class_id = ?::uuid))
                    group by u.id
                ),
                v as (
                    select t.*, rank() over (order by period desc) as pos
                    from t where vis <> 'HIDDEN' and (period > 0 or id = ?)
                ),
                h as (
                    select t.*, (select count(*) from v where v.period > t.period) + 1 as pos
                    from t where vis = 'HIDDEN'
                )
                select * from v union all select * from h
                order by period desc, name
                """, (rs, i) -> {
            UUID id = rs.getObject("id", UUID.class);
            boolean isMe = id.equals(me);
            String vis = rs.getString("vis");
            String name = !isMe && "ANONYMOUS".equals(vis) ? ANONYMOUS_NAME : rs.getString("name");
            return new Entry(rs.getInt("pos"), name, rs.getLong("period"),
                    GamificationRules.levelFor(rs.getLong("total")), isMe, "HIDDEN".equals(vis));
        }, Timestamp.from(since), me, classId, classId, me);
        Entry mine = rows.stream().filter(Entry::me).findFirst().orElse(null);
        List<Entry> top = rows.stream().filter(e -> !e.hidden() && e.position() <= TOP).toList();
        return new Ranking(allTime ? "all" : "week", top, mine);
    }
}
