package com.app.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * Todo Entity
 * ============
 * Represents a todo item in the system with tracking for task details,
 * status management, and timestamp information.
 * 
 * Fields:
 * - id: Unique identifier for the todo
 * - title: Brief title/name of the todo task
 * - description: Detailed description of the todo task
 * - dueDate: Target completion date and time
 * - createdDate: Timestamp when the todo was created
 * - updatedDate: Timestamp of the last update
 * - status: Current status of the todo (CREATED, IN_PROGRESS, COMPLETED, REJECTED)
 * 
 * The entity uses PostgreSQL SERIAL for auto-generated IDs and tracks
 * creation and update timestamps automatically.
 */
@Entity
@Table(name = "todos")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Todo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @Column(name = "updated_date")
    private LocalDateTime updatedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TodoStatus status;

    /**
     * PrePersist - Executed before entity is first persisted
     * Sets the created date and updated date to current time
     * Initializes status to CREATED if not set
     */
    @PrePersist
    protected void onCreate() {
        this.createdDate = LocalDateTime.now();
        this.updatedDate = LocalDateTime.now();
        if (this.status == null) {
            this.status = TodoStatus.CREATED;
        }
    }

    /**
     * PreUpdate - Executed before entity is updated
     * Updates the updated date to current time
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedDate = LocalDateTime.now();
    }

    /**
     * Todo Status Enum
     * ================
     * Represents the possible states of a todo item:
     * - CREATED: Initial state when todo is created
     * - IN_PROGRESS: Todo is currently being worked on
     * - COMPLETED: Todo has been successfully completed
     * - REJECTED: Todo has been rejected or cancelled
     */
    public enum TodoStatus {
        CREATED,
        IN_PROGRESS,
        COMPLETED,
        REJECTED
    }
}
