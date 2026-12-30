package org.example.kyraagent.memory;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "memory_history")
public class MemoryHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memoryId;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false, length = 20)
    private String action;

    @Column(columnDefinition = "TEXT")
    private String oldContent;

    @Column(columnDefinition = "TEXT")
    private String newContent;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected MemoryHistory() {
    }

    public MemoryHistory(
            Long memoryId,
            String category,
            String action,
            String oldContent,
            String newContent
    ) {
        this.memoryId = memoryId;
        this.category = category;
        this.action = action;
        this.oldContent = oldContent;
        this.newContent = newContent;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getMemoryId() {
        return memoryId;
    }

    public String getCategory() {
        return category;
    }

    public String getAction() {
        return action;
    }

    public String getOldContent() {
        return oldContent;
    }

    public String getNewContent() {
        return newContent;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
