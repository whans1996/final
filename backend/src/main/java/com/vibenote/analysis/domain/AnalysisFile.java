package com.vibenote.analysis.domain;

import com.vibenote.analysis.pipeline.SelectedFile;

/**
 * analysis_files 행. role·summary는 EXPLAINING 단계가 채운다 (F-06). 목록 조회에서는 content가 null이다. 인덱스 전체가 저장되고
 * 설명 대상은 selected인 행이다 (F-26a). selected는 인덱스·API 탐지용 조회(findIndexFiles·findApiAndFlowFiles·
 * findControllerFiles)만 읽고, 나머지 조회에서는 기본값 true다 (선별 파일만 읽으므로).
 */
public class AnalysisFile {

    private Long id;

    /** 실행 번호 (#386). 다시 시도·다시 만들기 때 1 늘고, 작업은 시작 때 읽은 번호로만 저장한다. */
    private int explainAttempt;

    private long analysisId;
    private String path;
    private String layer;
    private boolean selected = true;
    private Integer importance;

    /** 전역 예외 처리기 후보 (#470). 저장할 때 {@code AnalysisService#saveFiles}가 채운다. */
    private boolean errorAdvice;

    private String role;
    private String content;
    private String summary;
    private String whyThisWay;
    private String commonMisconception;
    private boolean explanationReused;
    private String explainStatus;
    // UX-8a AC19: 전체 실행 EXPLAIN이 만든 해설이면 FULL_RUN, 그 밖에는 null
    private String explainSource;

    /** 원문 길이(UTF-16 단위, {@code String.length()}와 같음). 선별 파일 목록에서만 채운다 (WP-4 AC18). */
    private Integer contentLength;

    public Integer getContentLength() {
        return contentLength != null ? contentLength : content != null ? content.length() : null;
    }

    public void setContentLength(Integer contentLength) {
        this.contentLength = contentLength;
    }

    public static AnalysisFile of(long analysisId, SelectedFile file) {
        AnalysisFile row = new AnalysisFile();
        row.analysisId = analysisId;
        row.path = file.path();
        row.layer = file.layer().value();
        row.selected = file.selected();
        row.importance = file.importance();
        row.content = file.content();
        return row;
    }

    /**
     * 원문(키 가림 뒤)의 SHA-256 hex. {@code file_blobs.hash}이자 {@code analysis_files.content_hash}다 (WP-2
     * AC28). 저장할 때만 쓴다. MySQL {@code SHA2(utf8mb4 원문, 256)}과 같은 값이라 V37 전 행과 비교(P-1b)가 이어진다.
     */
    public String getContentHash() {
        return com.vibenote.analysis.version.ContentHash.sha256Hex(content);
    }

    /** 기준 분석의 설명을 복사함 (P-1b AC3). findFiles만 읽는다. */
    public boolean isExplanationReused() {
        return explanationReused;
    }

    public void setExplanationReused(boolean explanationReused) {
        this.explanationReused = explanationReused;
    }

    /** 요청 시 설명 상태 PENDING·DONE·FAILED (F-28b). 요청한 적 없거나 파이프라인 설명이면 null. */
    public String getExplainStatus() {
        return explainStatus;
    }

    public void setExplainStatus(String explainStatus) {
        this.explainStatus = explainStatus;
    }

    public String getExplainSource() {
        return explainSource;
    }

    public void setExplainSource(String explainSource) {
        this.explainSource = explainSource;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean isErrorAdvice() {
        return errorAdvice;
    }

    public void setErrorAdvice(boolean errorAdvice) {
        this.errorAdvice = errorAdvice;
    }

    public Integer getImportance() {
        return importance;
    }

    public void setImportance(Integer importance) {
        this.importance = importance;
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

    public void setAnalysisId(long analysisId) {
        this.analysisId = analysisId;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getLayer() {
        return layer;
    }

    public void setLayer(String layer) {
        this.layer = layer;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    /** 왜 이렇게 썼나 (F-27b). 파일 하나 조회({@code findFile})만 채운다. */
    public String getWhyThisWay() {
        return whyThisWay;
    }

    public void setWhyThisWay(String whyThisWay) {
        this.whyThisWay = whyThisWay;
    }

    /** 흔한 오해 (F-27b, 퀴즈 오답 보기 소재). 파일 하나 조회({@code findFile})와 퀴즈 입력 조회만 채운다. */
    public String getCommonMisconception() {
        return commonMisconception;
    }

    public void setCommonMisconception(String commonMisconception) {
        this.commonMisconception = commonMisconception;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public int getExplainAttempt() {
        return explainAttempt;
    }

    public void setExplainAttempt(int explainAttempt) {
        this.explainAttempt = explainAttempt;
    }
}
