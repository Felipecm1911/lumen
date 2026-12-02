package br.com.lumen.quiz.domain;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class AttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID attemptId;
    private UUID questionId;
    private int position;
    private UUID chosenOptionId;
    private String chosenText;
    private Boolean correct;
    private boolean hintUsed;

    protected AttemptAnswer() {}

    public void useHint() { this.hintUsed = true; }
    public boolean isHintUsed() { return hintUsed; }

    public AttemptAnswer(UUID attemptId, UUID questionId, int position) {
        this.attemptId = attemptId;
        this.questionId = questionId;
        this.position = position;
    }

    public void answer(UUID optionId, String optionText, boolean correct) {
        this.chosenOptionId = optionId;
        this.chosenText = optionText;
        this.correct = correct;
    }

    public UUID getQuestionId() { return questionId; }
    public int getPosition() { return position; }
    public UUID getChosenOptionId() { return chosenOptionId; }
    public String getChosenText() { return chosenText; }
    public Boolean getCorrect() { return correct; }
}
