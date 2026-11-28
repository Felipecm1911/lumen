package br.com.lumen.quiz.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

import br.com.lumen.quiz.domain.QuizAttempt;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, UUID> {

    /** Trava a tentativa: dois envios simultâneos não corrigem a mesma tentativa duas vezes. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from QuizAttempt a where a.id = ?1")
    Optional<QuizAttempt> findForUpdate(UUID id);

    @Query("""
            select a from QuizAttempt a
            where a.studentId = ?1 and a.submittedAt is not null and (?2 is null or a.lessonId = ?2)
            order by a.submittedAt desc
            """)
    List<QuizAttempt> history(UUID studentId, UUID lessonId, Pageable page);

    /** Tentativas abertas e nunca enviadas; as respostas saem junto (ON DELETE CASCADE no banco). */
    @Modifying
    @Query("delete from QuizAttempt a where a.submittedAt is null and a.startedAt < ?1")
    int deleteOpenBefore(Instant before);
}
