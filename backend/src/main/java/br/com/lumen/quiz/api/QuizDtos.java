package br.com.lumen.quiz.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import br.com.lumen.content.domain.Difficulty;

public final class QuizDtos {

    private QuizDtos() {}

    /** Alternativa como o aluno vê antes de responder: sem indicar a correta. */
    public record PublicOption(UUID id, String text) {}

    public record PublicQuestion(UUID id, String statement, Difficulty difficulty, List<PublicOption> options) {}

    public record AttemptView(UUID attemptId, UUID lessonId, String lessonTitle, List<PublicQuestion> questions) {}

    /** O cliente só manda as escolhas; pontos são do servidor. questionId → optionId. */
    public record SubmitRequest(@NotNull @Size(max = 200) Map<UUID, UUID> answers) {}

    /** chosenText: o texto que o aluno viu ao responder (null em respostas anteriores a esse registro). */
    public record Feedback(UUID questionId, String statement, Difficulty difficulty, UUID chosenOptionId,
            String chosenText, UUID correctOptionId, boolean correct, String explanation, int xp, List<PublicOption> options) {}

    public record AchievementGain(String code, String title, String icon, int xp) {}

    public record Result(UUID attemptId, UUID lessonId, String lessonTitle, int correct, int total, int percent,
            boolean passed, int xpQuestions, int xpPerfectBonus, int xpRewards, int levelBefore, int levelAfter,
            long totalXp, List<AchievementGain> achievements, boolean challengeCompleted, List<Feedback> feedback) {}

    public record Review(UUID attemptId, UUID lessonId, String lessonTitle, int correct, int total, int percent,
            int xp, Instant submittedAt, List<Feedback> feedback) {}

    public record HistoryItem(UUID attemptId, UUID lessonId, String lessonTitle, String subjectName, int correct,
            int total, int percent, int xp, Instant submittedAt) {}
}
