package osipov.dev.flowspace.comments;

import java.time.OffsetDateTime;
import java.util.UUID;

import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.tasks.TaskEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "comments")
public class CommentEntity {
    @Id
    @Column(nullable = false, updatable = false, name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private TaskEntity task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private UserEntity author;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected CommentEntity() {
    }

    public CommentEntity(TaskEntity task, UserEntity author, String content) {
        this.task = task;
        this.author = author;
        this.content = content;
    }

    @PrePersist
    private void setCreatedAt() {
        this.createdAt = OffsetDateTime.now();
        this.id = UUID.randomUUID();
    }

    public UUID getId() {
        return id;
    }

    public TaskEntity getTask() {
        return task;
    }

    public UserEntity getAuthor() {
        return author;
    }

    public String getContent() {
        return content;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
