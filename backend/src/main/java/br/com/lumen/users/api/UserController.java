package br.com.lumen.users.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import br.com.lumen.shared.security.Role;
import br.com.lumen.users.domain.AppUser;
import br.com.lumen.users.service.UserService;

@RestController
class UserController {

    record UserResponse(UUID id, String name, String email, Role role, boolean active, Instant createdAt) {
        static UserResponse of(AppUser u) {
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.isActive(), u.getCreatedAt());
        }
    }

    record UpdateUserRequest(@NotNull Role role, @NotNull Boolean active) {}

    record PreferencesRequest(@NotNull AppUser.Visibility rankingVisibility,
            @NotNull @Min(value = 1, message = "Meta mínima: 1 quiz") @Max(value = 50, message = "Meta máxima: 50 quizzes") Integer weeklyGoal) {}

    record PreferencesResponse(AppUser.Visibility rankingVisibility, int weeklyGoal) {
        static PreferencesResponse of(AppUser u) {
            return new PreferencesResponse(u.getRankingVisibility(), u.getWeeklyGoal());
        }
    }

    private final UserService users;

    UserController(UserService users) {
        this.users = users;
    }

    @GetMapping("/api/admin/users")
    List<UserResponse> list() {
        return users.list().stream().map(UserResponse::of).toList();
    }

    @PatchMapping("/api/admin/users/{id}")
    UserResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest req) {
        return UserResponse.of(users.update(id, req.role(), req.active()));
    }

    @GetMapping("/api/admin/audit")
    List<UserService.AuditEntry> audit() {
        return users.audit();
    }

    @GetMapping("/api/me/preferences")
    PreferencesResponse preferences() {
        return PreferencesResponse.of(users.current());
    }

    @PatchMapping("/api/me/preferences")
    PreferencesResponse updatePreferences(@Valid @RequestBody PreferencesRequest req) {
        return PreferencesResponse.of(users.updatePreferences(req.rankingVisibility(), req.weeklyGoal()));
    }
}
