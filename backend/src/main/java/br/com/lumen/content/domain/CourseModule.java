package br.com.lumen.content.domain;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** "Módulo" de uma disciplina (o nome Module colide com java.lang.Module). */
@Entity
@Table(name = "module")
public class CourseModule {

    @Id
    private UUID id;
    private UUID subjectId;
    private String title;
    private int position;

    protected CourseModule() {}

    public CourseModule(UUID subjectId) {
        this.id = UUID.randomUUID();
        this.subjectId = subjectId;
    }

    public void update(String title, int position) {
        this.title = title.trim();
        this.position = position;
    }

    public UUID getId() { return id; }
    public UUID getSubjectId() { return subjectId; }
    public String getTitle() { return title; }
    public int getPosition() { return position; }
}
