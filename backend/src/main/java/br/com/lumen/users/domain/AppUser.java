package br.com.lumen.users.domain;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;

@Entity
public class AppUser {

    public enum Visibility { PUBLIC, ANONYMOUS, HIDDEN }

    @Id
    private UUID id;
    private String name;
    private String email;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;
    @Enumerated(EnumType.STRING)
    private Visibility rankingVisibility = Visibility.PUBLIC;
    private int weeklyGoal = 3;
    private boolean active = true;
    private Instant createdAt = Instant.now();

    protected AppUser() {}

    public AppUser(String name, String email, String passwordHash, Role role) {
        this.id = UUID.randomUUID();
        this.name = name.trim();
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.role = role;
    }

    /** Forma única de e-mail para gravar, buscar e contar tentativas de login. */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public CurrentUser toCurrentUser() {
        return new CurrentUser(id, email, name, role);
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public Visibility getRankingVisibility() { return rankingVisibility; }
    public int getWeeklyGoal() { return weeklyGoal; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }

    public void setRole(Role role) { this.role = role; }
    public void setActive(boolean active) { this.active = active; }
    public void setRankingVisibility(Visibility v) { this.rankingVisibility = v; }
    public void setWeeklyGoal(int goal) { this.weeklyGoal = goal; }
    public void setPasswordHash(String hash) { this.passwordHash = hash; }
}
