package com.vibenote.concept.domain;

/**
 * 내 분석에 카드가 등장한 위치 한 줄 (F-10, analysis_concepts ⋈ analyses ⋈ analysis_files). analysisTitle은 {@code
 * COALESCE(title, project_name)}이라 null일 수 있다.
 */
public class ConceptAppearance {

    private long conceptId;
    private long analysisId;
    private String analysisTitle;
    private Long fileId;
    private String filePath;
    private String lineHint;
    private String contextNote;
    private Integer lineCount;

    /** 등장 파일의 줄 수 (WP-5 AC3 줄 판정용). 파일이 없으면 null. */
    public Integer getLineCount() {
        return lineCount;
    }

    public void setLineCount(Integer lineCount) {
        this.lineCount = lineCount;
    }

    /** 등장한 카드 id. 여러 카드를 한 번에 읽는 {@code findLatestAppearances}만 채운다 (NU-3 AC3). */
    public long getConceptId() {
        return conceptId;
    }

    public void setConceptId(long conceptId) {
        this.conceptId = conceptId;
    }

    public long getAnalysisId() {
        return analysisId;
    }

    public void setAnalysisId(long analysisId) {
        this.analysisId = analysisId;
    }

    public String getAnalysisTitle() {
        return analysisTitle;
    }

    public void setAnalysisTitle(String analysisTitle) {
        this.analysisTitle = analysisTitle;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getLineHint() {
        return lineHint;
    }

    public void setLineHint(String lineHint) {
        this.lineHint = lineHint;
    }

    public String getContextNote() {
        return contextNote;
    }

    public void setContextNote(String contextNote) {
        this.contextNote = contextNote;
    }
}
