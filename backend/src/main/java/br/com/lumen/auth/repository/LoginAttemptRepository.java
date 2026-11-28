package br.com.lumen.auth.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import br.com.lumen.auth.domain.LoginAttempt;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    @Query("""
            select count(a) from LoginAttempt a
            where a.email = ?1 and a.ip = ?2 and a.success = false and a.attemptedAt > ?3
            """)
    long countFailuresSince(String email, String ip, Instant since);

    /** Trava por e-mail até o fim da transação, sem esperar: false se outro login do mesmo e-mail está em curso. */
    @Query(value = "select pg_try_advisory_xact_lock(hashtext(?1))", nativeQuery = true)
    boolean tryLockEmail(String email);

    @Modifying
    @Query("delete from LoginAttempt a where a.attemptedAt < ?1")
    int deleteBefore(Instant before);
}
