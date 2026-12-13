package br.com.lumen.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.auth.api.AuthDtos.SignupRequest;
import br.com.lumen.auth.domain.LoginAttempt;
import br.com.lumen.auth.repository.LoginAttemptRepository;
import br.com.lumen.shared.RateLimiter;
import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;
import br.com.lumen.users.domain.AppUser;
import br.com.lumen.users.repository.UserRepository;

@Service
public class AuthService {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final UserRepository users;
    private final LoginAttemptRepository attempts;
    private final PasswordEncoder passwordEncoder;
    // compara contra um hash qualquer quando o e-mail não existe: o tempo de resposta não denuncia o cadastro
    private final String dummyHash;
    private final RateLimiter rateLimiter;
    private final int signupsPerHour;

    AuthService(UserRepository users, LoginAttemptRepository attempts, PasswordEncoder passwordEncoder,
            RateLimiter rateLimiter, @Value("${app.rate.signups-per-hour:20}") int signupsPerHour) {
        this.users = users;
        this.attempts = attempts;
        this.passwordEncoder = passwordEncoder;
        this.dummyHash = passwordEncoder.encode("senha-que-nao-existe");
        this.rateLimiter = rateLimiter;
        this.signupsPerHour = signupsPerHour;
    }

    /** Cadastro público é sempre de aluno; professor e admin são promovidos por um admin. Limitado por IP. */
    @Transactional
    public CurrentUser signup(SignupRequest req, String ip) {
        rateLimiter.hit("signup:" + ip, signupsPerHour, Duration.ofHours(1),
                "Muitos cadastros a partir desta rede. Tente de novo em uma hora.");
        String email = AppUser.normalizeEmail(req.email());
        if (users.existsByEmail(email)) {
            throw BusinessException.conflict("Este e-mail já está cadastrado.");
        }
        return users.save(new AppUser(req.name(), email, passwordEncoder.encode(req.password()), Role.STUDENT))
                .toCurrentUser();
    }

    /** noRollbackFor mantém a falha gravada mesmo com o 401/429. */
    @Transactional(noRollbackFor = BusinessException.class)
    public CurrentUser login(String rawEmail, String password, String ip) {
        String email = AppUser.normalizeEmail(rawEmail);
        // a trava impede que pedidos paralelos testem várias senhas antes de a contagem subir
        if (!attempts.tryLockEmail(email)) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
                    "Já existe um login desta conta em andamento. Tente de novo em instantes.");
        }
        if (attempts.countFailuresSince(email, ip, Instant.now().minus(WINDOW)) >= MAX_FAILURES) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
                    "Muitas tentativas. Aguarde 15 minutos e tente de novo.");
        }
        Optional<AppUser> user = users.findByEmail(email);
        // compara sempre (mesmo sem conta) e só depois olha se a conta existe: tempo igual e nada de get() em vazio
        boolean matches = passwordEncoder.matches(password, user.map(AppUser::getPasswordHash).orElse(dummyHash));
        boolean ok = matches && user.isPresent() && user.get().isActive();
        attempts.save(new LoginAttempt(email, ip, ok));
        if (!ok) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos.");
        }
        return user.get().toCurrentUser();
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    @Transactional
    public int purgeOldAttempts() {
        return attempts.deleteBefore(Instant.now().minus(WINDOW));
    }
}
