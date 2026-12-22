package com.vibenote.interview;

import java.time.LocalDateTime;

/** {@code interview_answers} 행 (I-1b 4절). 응답으로 직접 내보내지 않는다 ({@link InterviewAnswerResponse}). */
public class InterviewAnswer {

    private Long id;

    /** 실행 번호 (#386). 다시 시도·다시 만들기 때 1 늘고, 작업은 시작 때 읽은 번호로만 저장한다. */
    private int attempt;

    private long questionId;
    private long userId;
    private String answer;
    private InterviewAnswerStatus status;
    private String errorCode;
    private FeedbackGrade grade;
    private StoredFeedback feedback;
    private LocalDateTime feedbackAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int version;
    private Long followUpOf;
    private String followUpQuestion;

    /** 꼬리 답이면 채점할 꼬리 질문 포인트 (#460, 원래 답 피드백의 followUpKeyPoints를 복사). 옛 꼬리 답·원래 답은 null. */
    private String[] followUpKeyPoints;

    /** 저장한 꼬리 질문(질문의 followUps)에 한 답이면 그 번호 1~3 (AU-1 AC45). 대표 질문 답·피드백 꼬리 답은 null */
    private Integer followUpNo;

    public Integer getFollowUpNo() {
        return followUpNo;
    }

    public void setFollowUpNo(Integer followUpNo) {
        this.followUpNo = followUpNo;
    }

    /** 대표 질문에 한 답인지 (피드백 꼬리 답·저장한 꼬리 답이 아님). */
    public boolean isOriginal() {
        return followUpOf == null && followUpNo == null;
    }

    private Integer elapsedSeconds;

    /** 답을 쓴 방법 (FR-1e AC60). 옛 답은 TEXT. */
    private AnswerSource source = AnswerSource.TEXT;

    /** 음성 답의 전달력 (AC61). 글 답은 null. */
    private AnswerDelivery delivery;

    /** 주장별 코드 대조 (AC53~AC55). DONE이고 대조가 성공했을 때만. */
    private AnswerClaim[] claims;

    /** 항목 점수 (AC56). DONE이고 대조가 성공했을 때만. */
    private AnswerRubric rubric;

    static InterviewAnswer pending(long questionId, long userId, String answer, LocalDateTime now) {
        InterviewAnswer a = new InterviewAnswer();
        a.questionId = questionId;
        a.userId = userId;
        a.answer = answer;
        a.status = InterviewAnswerStatus.PENDING;
        a.createdAt = now;
        a.updatedAt = now;
        return a;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(long questionId) {
        this.questionId = questionId;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public InterviewAnswerStatus getStatus() {
        return status;
    }

    public void setStatus(InterviewAnswerStatus status) {
        this.status = status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public FeedbackGrade getGrade() {
        return grade;
    }

    public void setGrade(FeedbackGrade grade) {
        this.grade = grade;
    }

    public StoredFeedback getFeedback() {
        return feedback;
    }

    public void setFeedback(StoredFeedback feedback) {
        this.feedback = feedback;
    }

    public LocalDateTime getFeedbackAt() {
        return feedbackAt;
    }

    public void setFeedbackAt(LocalDateTime feedbackAt) {
        this.feedbackAt = feedbackAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public Long getFollowUpOf() {
        return followUpOf;
    }

    public void setFollowUpOf(Long followUpOf) {
        this.followUpOf = followUpOf;
    }

    public String getFollowUpQuestion() {
        return followUpQuestion;
    }

    public void setFollowUpQuestion(String followUpQuestion) {
        this.followUpQuestion = followUpQuestion;
    }

    public Integer getElapsedSeconds() {
        return elapsedSeconds;
    }

    public void setElapsedSeconds(Integer elapsedSeconds) {
        this.elapsedSeconds = elapsedSeconds;
    }

    public String[] getFollowUpKeyPoints() {
        return followUpKeyPoints;
    }

    public void setFollowUpKeyPoints(String[] followUpKeyPoints) {
        this.followUpKeyPoints = followUpKeyPoints;
    }

    public int getAttempt() {
        return attempt;
    }

    public void setAttempt(int attempt) {
        this.attempt = attempt;
    }

    public AnswerSource getSource() {
        return source;
    }

    public void setSource(AnswerSource source) {
        this.source = source == null ? AnswerSource.TEXT : source;
    }

    public AnswerDelivery getDelivery() {
        return delivery;
    }

    public void setDelivery(AnswerDelivery delivery) {
        this.delivery = delivery;
    }

    public AnswerClaim[] getClaims() {
        return claims;
    }

    public void setClaims(AnswerClaim[] claims) {
        this.claims = claims;
    }

    public AnswerRubric getRubric() {
        return rubric;
    }

    public void setRubric(AnswerRubric rubric) {
        this.rubric = rubric;
    }
}
