package br.com.lumen.quiz.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import br.com.lumen.content.domain.Difficulty;
import br.com.lumen.content.domain.QuestionKind;

public final class QuizDtos {

    private QuizDtos() {}

    /** Alternativa como o aluno vê antes de responder: sem indicar a correta. */
    public record PublicOption(UUID id, String text) {}

    /** Lacuna (TEXT) não mostra opções. hasHint diz se há dica, sem revelar o texto. */
    public record PublicQuestion(UUID id, String statement, Difficulty difficulty, List<PublicOption> options, QuestionKind kind,
            boolean hasHint) {}

    public record AttemptView(UUID attemptId, UUID lessonId, String lessonTitle, List<PublicQuestion> questions, boolean practice) {}

    /**
     * O cliente só manda as escolhas; pontos são do servidor. answers: questão → alternativa (múltipla escolha);
     * texts: questão → texto digitado (lacuna).
     */
    public record SubmitRequest(@NotNull @Size(max = 200) Map<UUID, UUID> answers,
            @Size(max = 200) Map<UUID, @Size(max = 200) String> texts) {

        public Map<UUID, String> textsOrEmpty() {
            return texts == null ? Map.of() : texts;
        }
    }

    public record Hint(String hint) {}

    /** chosenText: o texto que o aluno viu (escolha) ou digitou (lacuna). Na lacuna, options são as respostas aceitas. */
    public record Feedback(UUID questionId, String statement, Difficulty difficulty, UUID chosenOptionId,
            String chosenText, UUID correctOptionId, boolean correct, String explanation, int xp, List<PublicOption> options,
            QuestionKind kind, boolean hintUsed) {}

    public record AchievementGain(String code, String title, String icon, int xp) {}

    public record Result(UUID attemptId, UUID lessonId, String lessonTitle, int correct, int total, int percent,
            boolean passed, int xpQuestions, int xpPerfectBonus, int xpRewards, int levelBefore, int levelAfter,
            long totalXp, List<AchievementGain> achievements, boolean challengeCompleted, List<Feedback> feedback,
            boolean practice) {}

    public record Review(UUID attemptId, UUID lessonId, String lessonTitle, int correct, int total, int percent,
            int xp, Instant submittedAt, List<Feedback> feedback, boolean practice) {}

    public record HistoryItem(UUID attemptId, UUID lessonId, String lessonTitle, String subjectName, int correct,
            int total, int percent, int xp, Instant submittedAt, boolean practice) {}
}
