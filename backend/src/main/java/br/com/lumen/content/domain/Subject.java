package br.com.lumen.content.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

@Entity
public class Subject {

    @Id
    private UUID id;
    private UUID ownerId;
    private String name;
    private String description;
    private String color;
    private boolean published;
    private Instant createdAt = Instant.now();
    @Version
    private int version;

    protected Subject() {}

    public Subject(UUID ownerId) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
    }

    public void update(String name, String description, String color, boolean published) {
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
        this.color = color;
        this.published = published;
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getColor() { return color; }
    public boolean isPublished() { return published; }
    public int getVersion() { return version; }
}
