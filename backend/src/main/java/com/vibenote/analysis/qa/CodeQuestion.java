package com.vibenote.analysis.qa;

import java.time.LocalDateTime;
import java.util.List;

/** {@code code_questions} 한 행 (V58, WP-11 K2. V59 대화 id, WP-15). */
public class CodeQuestion {

    private Long id;
    private long analysisId;
    private long userId;
    private Long threadId;
    private String question;
    private String presetKey;
    private Long fileId;
    private Integer startLine;
    private Integer endLine;
    private QaRoom room;
    private QaContext context;
    private CodeQuestionStatus status;
    private boolean found;
    private String answer;
    private Citation[] citations;
    private LocalDateTime createdAt;

    /** MyBatis용. */
    public CodeQuestion() {}

    static CodeQuestion pending(
            long analysisId,
            long userId,
            String question,
            String presetKey,
            Long fileId,
            Integer startLine,
            Integer endLine,
            QaRoom room,
            QaContext context,
            Long threadId,
            LocalDateTime now) {
        CodeQuestion q = new CodeQuestion();
        q.analysisId = analysisId;
        q.userId = userId;
        q.threadId = threadId;
        q.question = question;
        q.presetKey = presetKey;
        q.fileId = fileId;
        q.startLine = startLine;
        q.endLine = endLine;
        q.room = room;
        q.context = context;
        q.status = CodeQuestionStatus.PENDING;
        q.createdAt = now;
        return q;
    }

    void answered(boolean found, String answer, List<Citation> citations) {
        this.status = CodeQuestionStatus.DONE;
        this.found = found;
        this.answer = answer;
        this.citations = citations.toArray(Citation[]::new);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getAnalysisId() {
        return analysisId;
    }

    public long getUserId() {
        return userId;
    }

    /** 대화 id = 그 대화 첫 질문 id (V59, WP-15). 저장이 끝난 행은 모두 값이 있다. */
    public Long getThreadId() {
        return threadId;
    }

    void startThread() {
        this.threadId = id;
    }

    public String getQuestion() {
        return question;
    }

    public String getPresetKey() {
        return presetKey;
    }

    public Long getFileId() {
        return fileId;
    }

    public Integer getStartLine() {
        return startLine;
    }

    public Integer getEndLine() {
        return endLine;
    }

    /** 질문을 보낸 방 (FR-1c AC28). 예전 질문은 null. */
    public QaRoom getRoom() {
        return room;
    }

    /** 서랍 맥락 (FR-1c AC28). 예전 질문은 null. */
    public QaContext getContext() {
        return context;
    }

    public CodeQuestionStatus getStatus() {
        return status;
    }

    public boolean isFound() {
        return found;
    }

    public String getAnswer() {
        return answer;
    }

    /** JSON 컬럼 매핑용 배열 (MyBatis는 배열 타입으로 읽는다, backend/CLAUDE.md). */
    public Citation[] getCitations() {
        return citations;
    }

    public void setCitations(Citation[] citations) {
        this.citations = citations;
    }

    public List<Citation> citationList() {
        return citations == null ? List.of() : List.of(citations);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
