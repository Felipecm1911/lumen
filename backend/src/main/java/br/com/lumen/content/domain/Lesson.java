package br.com.lumen.content.domain;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Lesson {

    /** Acerto mínimo (%) para a aula contar como concluída. */
    public static final int PASS_PERCENT = 70;

    @Id
    private UUID id;
    private UUID moduleId;
    private String title;
    private String content;
    private int position;

    protected Lesson() {}

    public Lesson(UUID moduleId) {
        this.id = UUID.randomUUID();
        this.moduleId = moduleId;
    }

    public void update(String title, String content, int position) {
        this.title = title.trim();
        this.content = content == null ? "" : content;
        this.position = position;
    }

    public UUID getId() { return id; }
    public UUID getModuleId() { return moduleId; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public int getPosition() { return position; }
}
