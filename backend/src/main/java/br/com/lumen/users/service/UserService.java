package br.com.lumen.users.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;
import br.com.lumen.users.domain.AppUser;
import br.com.lumen.users.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository repository;
    private final FindByIndexNameSessionRepository<? extends Session> sessions;
    private final JdbcTemplate jdbc;

    UserService(UserRepository repository, FindByIndexNameSessionRepository<? extends Session> sessions, JdbcTemplate jdbc) {
        this.repository = repository;
        this.sessions = sessions;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<AppUser> list() {
        return repository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public AppUser current() {
        return get(CurrentUser.get().id());
    }

    public AppUser get(UUID id) {
        return repository.findById(id).orElseThrow(() -> BusinessException.notFound("Usuário não encontrado."));
    }

    /** Muda perfil/ativo e derruba as sessões abertas: o perfil antigo não segue valendo no cookie. */
    @Transactional
    public AppUser update(UUID id, Role role, boolean active) {
        if (id.equals(CurrentUser.get().id())) {
            throw BusinessException.badRequest("Você não pode alterar o próprio perfil.");
        }
        AppUser u = get(id);
        boolean changed = u.getRole() != role || u.isActive() != active;
        UUID actor = CurrentUser.get().id();
        if (u.getRole() != role) {
            audit(actor, "ROLE_CHANGED", id, u.getRole() + " → " + role);
        }
        if (u.isActive() != active) {
            audit(actor, active ? "ACTIVATED" : "DEACTIVATED", id, "");
        }
        u.setRole(role);
        u.setActive(active);
        if (changed) {
            // depois do commit: o Spring Session usa outra transação
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sessions.findByPrincipalName(id.toString()).keySet().forEach(sessions::deleteById);
                }
            });
        }
        return u;
    }

    public record AuditEntry(long id, String actorName, String action, String targetName, String details, Instant at) {}

    /** Últimas alterações feitas na administração (mais recentes primeiro). */
    @Transactional(readOnly = true)
    public List<AuditEntry> audit() {
        return jdbc.query("""
                select l.id, a.name, l.action, t.name, l.details, l.at from audit_log l
                join app_user a on a.id = l.actor_id left join app_user t on t.id = l.target_id
                order by l.at desc, l.id desc limit 100
                """, (rs, i) -> new AuditEntry(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getString(5), rs.getTimestamp(6).toInstant()));
    }

    private void audit(UUID actor, String action, UUID target, String details) {
        jdbc.update("insert into audit_log (actor_id, action, target_id, details) values (?, ?, ?, ?)", actor, action,
                target, details);
    }

    @Transactional
    public AppUser updatePreferences(AppUser.Visibility visibility, int weeklyGoal) {
        AppUser u = get(CurrentUser.get().id());
        u.setRankingVisibility(visibility);
        u.setWeeklyGoal(weeklyGoal);
        return u;
    }
}
