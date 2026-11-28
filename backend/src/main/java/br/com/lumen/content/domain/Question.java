package br.com.lumen.content.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

@Entity
public class Question {

    public record OptionInput(String text, boolean correct) {}

    @Id
    private UUID id;
    private UUID lessonId;
    private String statement;
    @Enumerated(EnumType.STRING)
    private Difficulty difficulty;
    private String explanation;
    private boolean archived;
    private Instant createdAt = Instant.now();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "question_id", nullable = false)
    @OrderBy("position")
    private List<QuestionOption> options = new ArrayList<>();

    protected Question() {}

    public Question(UUID lessonId) {
        this.id = UUID.randomUUID();
        this.lessonId = lessonId;
    }

    /**
     * Troca o enunciado e as alternativas. Mesma quantidade e a correta na mesma posição: só o texto muda e as
     * alternativas mantêm o id, então a revisão dos alunos e os quizzes abertos seguem valendo. Senão, recria
     * (a escolha antiga perde a referência; a resposta guarda se acertou).
     */
    public void update(String statement, Difficulty difficulty, String explanation, List<OptionInput> inputs) {
        if (inputs.stream().filter(OptionInput::correct).count() != 1) {
            throw new IllegalArgumentException("Exatamente uma alternativa deve ser a correta.");
        }
        this.statement = statement.trim();
        this.difficulty = difficulty;
        this.explanation = explanation == null ? "" : explanation.trim();
        boolean sameShape = options.size() == inputs.size();
        for (int i = 0; sameShape && i < inputs.size(); i++) {
            sameShape = options.get(i).isCorrect() == inputs.get(i).correct();
        }
        if (sameShape) {
            for (int i = 0; i < inputs.size(); i++) {
                options.get(i).setText(inputs.get(i).text().trim());
            }
        } else {
            options.clear();
            for (int i = 0; i < inputs.size(); i++) {
                options.add(new QuestionOption(inputs.get(i).text().trim(), inputs.get(i).correct(), i));
            }
        }
    }

    public void archive() {
        this.archived = true;
    }

    public UUID getId() { return id; }
    public UUID getLessonId() { return lessonId; }
    public String getStatement() { return statement; }
    public Difficulty getDifficulty() { return difficulty; }
    public String getExplanation() { return explanation; }
    public boolean isArchived() { return archived; }
    public List<QuestionOption> getOptions() { return options; }

    public QuestionOption correctOption() {
        return options.stream().filter(QuestionOption::isCorrect).findFirst().orElseThrow();
    }
}
