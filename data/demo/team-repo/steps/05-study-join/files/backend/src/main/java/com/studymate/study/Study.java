package com.studymate.study;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "studies")
public class Study {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    /** 예: 알고리즘, 백엔드, 프론트엔드, 자격증 */
    @Column(nullable = false, length = 30)
    private String category;

    @Column(nullable = false)
    private int maxMembers;

    /** 모집자(회원 id). 회원 엔티티와 직접 연관 짓지 않고 id만 둔다. */
    @Column(nullable = false)
    private Long leaderId;

    @Column(nullable = false)
    private boolean closed;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected Study() {}

    public Study(String title, String description, String category, int maxMembers, Long leaderId) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.maxMembers = maxMembers;
        this.leaderId = leaderId;
        this.createdAt = LocalDateTime.now();
    }

    public void update(String title, String description, String category, int maxMembers) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.maxMembers = maxMembers;
    }

    public void close() {
        this.closed = true;
    }

    public boolean isLeader(Long userId) {
        return leaderId.equals(userId);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public int getMaxMembers() {
        return maxMembers;
    }

    public Long getLeaderId() {
        return leaderId;
    }

    public boolean isClosed() {
        return closed;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
