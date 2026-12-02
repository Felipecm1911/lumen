package br.com.lumen.content.api;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import br.com.lumen.content.domain.Difficulty;
import br.com.lumen.content.domain.QuestionKind;

public final class ContentDtos {

    private ContentDtos() {}

    public record SubjectRequest(
            @NotBlank(message = "Informe o nome") @Size(max = 120) String name,
            @Size(max = 500) String description,
            @NotNull @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Cor inválida") String color,
            boolean published) {}

    public record ModuleRequest(@NotBlank(message = "Informe o título") @Size(max = 160) String title,
            @Min(0) @Max(10_000) int position) {}

    public record LessonRequest(@NotBlank(message = "Informe o título") @Size(max = 160) String title,
            @Size(max = 50_000) String content, @Min(0) @Max(10_000) int position) {}

    public record OptionRequest(@NotBlank(message = "Alternativa vazia") @Size(max = 500) String text, boolean correct) {}

    /** kind ausente = CHOICE. Em TEXT (lacuna) as opções são as respostas aceitas. A quantidade certa por tipo é conferida no domínio. */
    public record QuestionRequest(
            @NotBlank(message = "Informe o enunciado") @Size(max = 1000) String statement,
            @NotNull Difficulty difficulty,
            @Size(max = 1000) String explanation,
            @NotNull @Size(min = 1, max = 6, message = "Use de 1 a 6 alternativas") List<@Valid OptionRequest> options,
            QuestionKind kind,
            @Size(max = 300, message = "Dica de até 300 caracteres") String hint) {

        public QuestionRequest(String statement, Difficulty difficulty, String explanation, List<OptionRequest> options) {
            this(statement, difficulty, explanation, options, QuestionKind.CHOICE, "");
        }

        public QuestionKind kindOrDefault() {
            return kind == null ? QuestionKind.CHOICE : kind;
        }
    }

    public record SubjectSummary(UUID id, String name, String description, String color, boolean published,
            boolean canEdit, int lessonCount, int completedLessons) {}

    public record LessonSummary(UUID id, String title, int position, int questionCount, Integer bestPercent) {}

    public record ModuleView(UUID id, String title, int position, List<LessonSummary> lessons) {}

    public record SubjectDetail(UUID id, String name, String description, String color, boolean published,
            boolean canEdit, List<ModuleView> modules) {}

    public record LessonDetail(UUID id, UUID moduleId, UUID subjectId, String subjectName, String subjectColor,
            String title, String content, int position, int questionCount, Integer bestPercent, boolean canEdit) {}

    public record OptionView(UUID id, String text, boolean correct) {}

    /** Inclui o gabarito: só para quem edita a disciplina. */
    public record QuestionView(UUID id, String statement, Difficulty difficulty, String explanation,
            List<OptionView> options, QuestionKind kind, String hint) {}
}
