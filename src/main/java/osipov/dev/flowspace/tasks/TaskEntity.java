package osipov.dev.flowspace.tasks;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import osipov.dev.flowspace.project.ProjectEntity;
import osipov.dev.flowspace.user.UserEntity;

@Entity
@Table(name = "tasks")
public class TaskEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private ProjectEntity project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private UserEntity assignee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private UserEntity createdBy;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private TasksStatus status;

    @Column(name = "priority", nullable = false)
    @Enumerated(EnumType.STRING)
    private TasksPriority priority;

    @Column(name = "due_date")
    private OffsetDateTime dueDate;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    protected TaskEntity() {
    }

    public TaskEntity(ProjectEntity project, UserEntity assignee, UserEntity createdBy, String title,
            String description,
            TasksPriority priority, OffsetDateTime dueDate) {
        this.project = project;
        this.assignee = assignee;
        this.createdBy = createdBy;
        this.title = title;
        this.description = description;
        this.status = TasksStatus.TODO;
        this.priority = priority != null ? priority : TasksPriority.MEDIUM;
        this.dueDate = dueDate;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public void updateDetails(String title,
            String description,
            TasksPriority priority,
            OffsetDateTime dueDate) {
        if (title != null) {
            this.title = title;
        }
        if (description != null) {
            this.description = description;
        }
        if (priority != null) {
            this.priority = priority;
        }
        if (dueDate != null) {
            this.dueDate = dueDate;
        }
    }

    public void changeStatus(TasksStatus status) {
        this.status = status;
    }

    public void changePriority(TasksPriority priority) {
        this.priority = priority;
    }

    public void assignTo(UserEntity assignee) {
        this.assignee = assignee;
    }

    public void unassign() {
        this.assignee = null;
    }

    public void changeDueDate(OffsetDateTime dueDate) {
        this.dueDate = dueDate;
    }

    public void changeSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public UUID getId() {
        return id;
    }

    public ProjectEntity getProject() {
        return project;
    }

    public UserEntity getAssignee() {
        return assignee;
    }

    public UserEntity getCreatedBy() {
        return createdBy;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public TasksStatus getStatus() {
        return status;
    }

    public TasksPriority getPriority() {
        return priority;
    }

    public OffsetDateTime getDueDate() {
        return dueDate;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
