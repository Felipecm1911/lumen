package br.com.lumen.quiz.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class QuizAttempt {

    @Id
    private UUID id;
    private UUID studentId;
    private UUID lessonId;
    private Instant startedAt = Instant.now();
    private Instant submittedAt;
    private Integer correctCount;
    private int total;
    private Integer xpAwarded;
    private boolean practice;

    protected QuizAttempt() {}

    public QuizAttempt(UUID studentId, UUID lessonId, int total) {
        this(studentId, lessonId, total, false);
    }

    /** practice: modo treino, sem XP, conquistas, desafio nem sequência. */
    public QuizAttempt(UUID studentId, UUID lessonId, int total, boolean practice) {
        this.id = UUID.randomUUID();
        this.studentId = studentId;
        this.lessonId = lessonId;
        this.total = total;
        this.practice = practice;
    }

    public boolean isPractice() { return practice; }

    public void submit(int correctCount, int xpAwarded) {
        this.submittedAt = Instant.now();
        this.correctCount = correctCount;
        this.xpAwarded = xpAwarded;
    }

    public boolean isSubmitted() {
        return submittedAt != null;
    }

    public int percent() {
        return total == 0 ? 0 : correctCount * 100 / total;
    }

    public UUID getId() { return id; }
    public UUID getStudentId() { return studentId; }
    public UUID getLessonId() { return lessonId; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Integer getCorrectCount() { return correctCount; }
    public int getTotal() { return total; }
    public Integer getXpAwarded() { return xpAwarded; }
}
