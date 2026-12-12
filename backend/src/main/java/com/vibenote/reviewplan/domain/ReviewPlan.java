package com.vibenote.reviewplan.domain;

import com.vibenote.reviewplan.ReviewGrade;
import com.vibenote.reviewplan.ReviewPlanDoneVia;
import com.vibenote.reviewplan.ReviewPlanReason;
import com.vibenote.reviewplan.ReviewPlanStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** review_plans 행 (V1, done_via V19). {@code doneAt}·{@code doneVia}는 DONE일 때만 값이 있다. */
public class ReviewPlan {

    private Long id;
    private long userId;
    private long conceptId;
    private LocalDate planDate;
    private ReviewPlanStatus status;
    private ReviewPlanReason reason;
    private LocalDateTime doneAt;
    private ReviewPlanDoneVia doneVia;
    private boolean reviewCounted = true;
    private LocalDateTime createdAt;
    private int step;
    private ReviewGrade grade;
    private Long sourcePlanId;

    /** 간격 단계 0~4 (WP-7). */
    public int getStep() {
        return step;
    }

    public void setStep(int step) {
        this.step = step;
    }

    /** 복습 평가 (DONE이고 평가로 끝냈을 때만, WP-7). */
    public ReviewGrade getGrade() {
        return grade;
    }

    public void setGrade(ReviewGrade grade) {
        this.grade = grade;
    }

    /** 이 TODO를 만든 평가의 계획 id (WP-7 AC4). */
    public Long getSourcePlanId() {
        return sourcePlanId;
    }

    public void setSourcePlanId(Long sourcePlanId) {
        this.sourcePlanId = sourcePlanId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public long getConceptId() {
        return conceptId;
    }

    public void setConceptId(long conceptId) {
        this.conceptId = conceptId;
    }

    public LocalDate getPlanDate() {
        return planDate;
    }

    public void setPlanDate(LocalDate planDate) {
        this.planDate = planDate;
    }

    public ReviewPlanStatus getStatus() {
        return status;
    }

    public void setStatus(ReviewPlanStatus status) {
        this.status = status;
    }

    public ReviewPlanReason getReason() {
        return reason;
    }

    public void setReason(ReviewPlanReason reason) {
        this.reason = reason;
    }

    public LocalDateTime getDoneAt() {
        return doneAt;
    }

    public ReviewPlanDoneVia getDoneVia() {
        return doneVia;
    }

    public void setDoneVia(ReviewPlanDoneVia doneVia) {
        this.doneVia = doneVia;
    }

    public void setDoneAt(LocalDateTime doneAt) {
        this.doneAt = doneAt;
    }

    /** 평가 완료가 하루 복습 수에 들어갔는지 (#464 AC2, V64). TODO면 늘 true. */
    public boolean isReviewCounted() {
        return reviewCounted;
    }

    public void setReviewCounted(boolean reviewCounted) {
        this.reviewCounted = reviewCounted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
