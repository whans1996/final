package com.vibenote.interview;

/** interview_questions 행 (V17). JSON 열은 배열로 읽는다. */
public class InterviewQuestionRow {

    private Long id;
    private long interviewId;
    private int generation;
    private java.time.LocalDateTime archivedAt;
    private int no;
    private InterviewCategory category;
    private String question;
    private String[] keyPoints;
    private InterviewEvidence[] evidence;
    private Long[] conceptIds;

    /** 유형 (AU-1 AC42). 옛 행은 null이라 범주로 매핑한다 */
    private InterviewQuestionType type;

    /** 꼬리 질문 (AU-1 AC41). 옛 행은 null */
    private InterviewFollowUp[] followUps;

    /** 흐름 면접 질문이면 그 흐름 단원 (UX-8a AC17). 아니면 null */
    private Long flowUnitId;

    /** 흐름 면접 질문이 다루는 단계 순서 (UX-8a AC17). 아니면 null */
    private Integer[] stepOrders;

    /** 자소서 면접 질문이면 그 검증 기록 (FR-1f AC67). 아니면 null */
    private Long coverLetterId;

    /** 자소서 면접 질문이 나온 문장 번호 (FR-1f AC68·AC69). 아니면 null */
    private Integer coverLetterSentenceNo;

    public Long getCoverLetterId() {
        return coverLetterId;
    }

    public void setCoverLetterId(Long coverLetterId) {
        this.coverLetterId = coverLetterId;
    }

    public Integer getCoverLetterSentenceNo() {
        return coverLetterSentenceNo;
    }

    public void setCoverLetterSentenceNo(Integer coverLetterSentenceNo) {
        this.coverLetterSentenceNo = coverLetterSentenceNo;
    }

    public Long getFlowUnitId() {
        return flowUnitId;
    }

    public void setFlowUnitId(Long flowUnitId) {
        this.flowUnitId = flowUnitId;
    }

    public Integer[] getStepOrders() {
        return stepOrders;
    }

    public void setStepOrders(Integer[] stepOrders) {
        this.stepOrders = stepOrders;
    }

    public InterviewQuestionType getType() {
        return type;
    }

    public void setType(InterviewQuestionType type) {
        this.type = type;
    }

    /** 유형: 저장값, 없으면 범주의 기본 유형. */
    public InterviewQuestionType shownType() {
        return type != null ? type : InterviewQuestionType.of(category);
    }

    public InterviewFollowUp[] getFollowUps() {
        return followUps;
    }

    public void setFollowUps(InterviewFollowUp[] followUps) {
        this.followUps = followUps;
    }

    /** 꼬리 질문 목록 (없으면 빈 목록). */
    public java.util.List<InterviewFollowUp> followUpList() {
        return followUps == null ? java.util.List.of() : java.util.List.of(followUps);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getInterviewId() {
        return interviewId;
    }

    public void setInterviewId(long interviewId) {
        this.interviewId = interviewId;
    }

    public int getNo() {
        return no;
    }

    public void setNo(int no) {
        this.no = no;
    }

    public InterviewCategory getCategory() {
        return category;
    }

    public void setCategory(InterviewCategory category) {
        this.category = category;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String[] getKeyPoints() {
        return keyPoints;
    }

    public void setKeyPoints(String[] keyPoints) {
        this.keyPoints = keyPoints;
    }

    public InterviewEvidence[] getEvidence() {
        return evidence;
    }

    public void setEvidence(InterviewEvidence[] evidence) {
        this.evidence = evidence;
    }

    public Long[] getConceptIds() {
        return conceptIds;
    }

    public void setConceptIds(Long[] conceptIds) {
        this.conceptIds = conceptIds;
    }

    public int getGeneration() {
        return generation;
    }

    public void setGeneration(int generation) {
        this.generation = generation;
    }

    /** 보관한 묶음이면 보관 시각 (#460). 지금 묶음이면 null. */
    public java.time.LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    public void setArchivedAt(java.time.LocalDateTime archivedAt) {
        this.archivedAt = archivedAt;
    }
}
