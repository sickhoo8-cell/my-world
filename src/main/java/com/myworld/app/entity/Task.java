
package com.myworld.app.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "my_tasks",
        indexes = {
                @Index(
                        name = "idx_my_tasks_member_id",
                        columnList = "member_id"
                )
        }
)
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 할 일을 등록한 회원 ID
    @Column(name = "member_id", nullable = false)
    private Long memberId;

    // 할 일 제목
    @Column(
            name = "title",
            nullable = false,
            length = 200
    )
    private String title;

    // 완료 여부
    @Column(name = "completed", nullable = false)
    private boolean completed = false;

    // 생성일
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    // 수정일
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Task() {
    }

    public Task(Long memberId, String title) {
        this.memberId = memberId;
        this.title = title;
        this.completed = false;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // =====================================
    // Getter
    // =====================================

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getTitle() {
        return title;
    }

    public boolean isCompleted() {
        return completed;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    // =====================================
    // Setter
    // =====================================

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
