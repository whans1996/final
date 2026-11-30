package com.studymate.study;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/** 스터디 참여 신청. 같은 회원이 같은 스터디에 두 번 들어가지 않게 (study_id, user_id)를 유일하게 둔다. */
@Entity
@Table(
        name = "study_members",
        uniqueConstraints = @UniqueConstraint(columnNames = {"study_id", "user_id"}))
public class StudyMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "study_id", nullable = false)
    private Long studyId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private LocalDateTime joinedAt;

    protected StudyMember() {}

    public StudyMember(Long studyId, Long userId) {
        this.studyId = studyId;
        this.userId = userId;
        this.joinedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getStudyId() {
        return studyId;
    }

    public Long getUserId() {
        return userId;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
