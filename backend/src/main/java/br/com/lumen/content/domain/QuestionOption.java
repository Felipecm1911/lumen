package br.com.lumen.content.domain;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class QuestionOption {

    @Id
    private UUID id;
    private String text;
    private boolean correct;
    private int position;

    protected QuestionOption() {}

    QuestionOption(String text, boolean correct, int position) {
        this.id = UUID.randomUUID();
        this.text = text;
        this.correct = correct;
        this.position = position;
    }

    void setText(String text) { this.text = text; }

    public UUID getId() { return id; }
    public String getText() { return text; }
    public boolean isCorrect() { return correct; }
    public int getPosition() { return position; }
}
