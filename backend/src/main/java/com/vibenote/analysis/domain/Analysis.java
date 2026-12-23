package com.vibenote.analysis.domain;

import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.SourceType;
import com.vibenote.analysis.concept.ConceptStatus;
import com.vibenote.analysis.fetch.RepositoryUrl;
import com.vibenote.analysis.fetch.SourceScope;
import com.vibenote.common.Level;
import com.vibenote.quiz.QuizFailReason;
import com.vibenote.quiz.QuizStatus;
import java.time.LocalDateTime;

/** analyses 행 (overview 제외). Controller 응답으로 직접 내보내지 않는다 (DTO로 변환). */
public class Analysis {

    private Long id;
    private Long userId;

    /** 묶인 프로젝트 (P-1a AC1·AC4). */
    private Long projectId;

    /** 묶인 버전. 저장소 분석은 FETCHING에서 정하므로 그 전·수집 실패면 null (P-1a AC2·AC3). */
    private Long projectVersionId;

    private SourceType sourceType;
    private String sourceUrl;

    /** 브랜치 (WP-4 AC22). 빈 값 = 기본 브랜치. */
    private String sourceRef = "";

    /** 하위 폴더 (WP-4 AC22). 빈 값 = 전체. */
    private String sourceSubdir = "";

    /** 감지한 스택 (WP-4 AC25). SELECTING 전·이전 분석은 null. */
    private String stackSummary;

    /**
     * 읽지 않은 파일 확장자 JSON 원문 (WP-4 AC19 {@code unsupported_extensions}). 개요 빌드·설정 요약에 쓴다 (UC-3 Q5).
     */
    private String unsupportedExtensionsJson;

    private String projectName;
    private String title;
    private String memo;
    private Level level;
    private AnalysisStatus status;
    private int progress;
    private boolean isPublic;
    private String errorCode;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 퀴즈 상태. QUIZ 단계를 끝내기 전에는 null (L-1a AC4). */
    private QuizStatus quizStatus;

    /** 퀴즈 실패 이유. FAILED가 아니거나 이유를 모르면 null (#559). */
    private QuizFailReason quizFailReason;

    /** 퀴즈 재생성 요청 수 (L-1a AC5). */
    private int quizRegenerations;

    /** 실패해 돌려준 재생성 횟수 (AU-1 AC5). {@link #quizRegenerations}는 실행 번호로도 쓰여 줄이지 않는다 */
    private int quizRegenRefunds;

    /** 사용자가 적은 중점 (WP-5 AC32, 200자 이하). 없으면 null */
    private String focus;

    /** 모든 파일 해설 동의 (AX-1 AC1·AC2, V69 analyses.full_analysis). */
    private boolean fullAnalysis;

    /** 개념 추출 결과 (WP-5 AC34): READY·EMPTY·FAILED·RUNNING. F-26a 이전·진행 중 분석은 null */
    private ConceptStatus conceptStatus;

    /** 개념 다시 뽑기 횟수 (WP-5 AC35) */
    private int conceptReruns;

    /** 막 접수된 ZIP 분석 (QUEUED, progress 0, 비공개, WP-4 AC6). 제목은 프로젝트 이름으로 시작한다. */
    public static Analysis newZip(
            long userId, String projectName, Level level, LocalDateTime createdAt) {
        Analysis analysis = new Analysis();
        analysis.userId = userId;
        analysis.sourceType = SourceType.ZIP;
        analysis.projectName = projectName;
        analysis.title = projectName;
        analysis.level = level;
        analysis.status = AnalysisStatus.QUEUED;
        analysis.createdAt = createdAt;
        return analysis;
    }

    /** 막 접수된 저장소 URL 분석 (F-05b AC1). 주소는 정규화한 값, 이름은 마지막 조각이다. */
    public static Analysis newUrl(
            long userId, RepositoryUrl repository, Level level, LocalDateTime createdAt) {
        return newUrl(userId, repository, SourceScope.EMPTY, level, createdAt);
    }

    /** 브랜치·폴더 범위가 있는 저장소 분석 (WP-4 AC22·AC23). 이름은 {@code repo (dev) / backend}처럼 조합을 보인다. */
    public static Analysis newUrl(
            long userId,
            RepositoryUrl repository,
            SourceScope scope,
            Level level,
            LocalDateTime createdAt) {
        Analysis analysis = newZip(userId, scope.label(repository.name()), level, createdAt);
        analysis.sourceType = SourceType.URL;
        analysis.sourceUrl = repository.normalized();
        analysis.sourceRef = scope.ref();
        analysis.sourceSubdir = scope.subdir();
        return analysis;
    }

    /**
     * 실패한 URL 분석을 같은 설정으로 다시 실행할 새 분석 (L-1a AC1). 주소·이름·수준·제목·메모를 그대로 쓰고 비공개·QUEUED로 시작한다 (WP-4
     * AC6).
     */
    public static Analysis rerunOf(Analysis failed, LocalDateTime createdAt) {
        Analysis analysis = newZip(failed.userId, failed.projectName, failed.level, createdAt);
        analysis.sourceType = SourceType.URL;
        analysis.sourceUrl = failed.sourceUrl;
        // WP-4 AC23: 재실행은 같은 브랜치·폴더 조합을 쓴다
        analysis.sourceRef = failed.sourceRef;
        analysis.sourceSubdir = failed.sourceSubdir;
        analysis.title = failed.title;
        analysis.memo = failed.memo;
        analysis.focus = failed.focus;
        analysis.fullAnalysis = failed.fullAnalysis;
        // 같은 프로젝트에 붙고 버전은 FETCHING에서 다시 정한다 (P-1a AC12)
        analysis.projectId = failed.projectId;
        return analysis;
    }

    public String getFocus() {
        return focus;
    }

    public void setFocus(String focus) {
        this.focus = focus;
    }

    public boolean isFullAnalysis() {
        return fullAnalysis;
    }

    public void setFullAnalysis(boolean fullAnalysis) {
        this.fullAnalysis = fullAnalysis;
    }

    public ConceptStatus getConceptStatus() {
        return conceptStatus;
    }

    public void setConceptStatus(ConceptStatus conceptStatus) {
        this.conceptStatus = conceptStatus;
    }

    public int getConceptReruns() {
        return conceptReruns;
    }

    public void setConceptReruns(int conceptReruns) {
        this.conceptReruns = conceptReruns;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public Long getProjectVersionId() {
        return projectVersionId;
    }

    public void setProjectVersionId(Long projectVersionId) {
        this.projectVersionId = projectVersionId;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType;
    }

    public String getSourceRef() {
        return sourceRef;
    }

    public void setSourceRef(String sourceRef) {
        this.sourceRef = sourceRef == null ? "" : sourceRef;
    }

    public String getSourceSubdir() {
        return sourceSubdir;
    }

    public void setSourceSubdir(String sourceSubdir) {
        this.sourceSubdir = sourceSubdir == null ? "" : sourceSubdir;
    }

    public String getStackSummary() {
        return stackSummary;
    }

    public void setStackSummary(String stackSummary) {
        this.stackSummary = stackSummary;
    }

    public String getUnsupportedExtensionsJson() {
        return unsupportedExtensionsJson;
    }

    public void setUnsupportedExtensionsJson(String unsupportedExtensionsJson) {
        this.unsupportedExtensionsJson = unsupportedExtensionsJson;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMemo() {
        return memo;
    }

    public void setMemo(String memo) {
        this.memo = memo;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public AnalysisStatus getStatus() {
        return status;
    }

    public void setStatus(AnalysisStatus status) {
        this.status = status;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public boolean getIsPublic() {
        return isPublic;
    }

    public void setIsPublic(boolean isPublic) {
        this.isPublic = isPublic;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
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

    public QuizStatus getQuizStatus() {
        return quizStatus;
    }

    public void setQuizStatus(QuizStatus quizStatus) {
        this.quizStatus = quizStatus;
    }

    public QuizFailReason getQuizFailReason() {
        return quizFailReason;
    }

    public void setQuizFailReason(QuizFailReason quizFailReason) {
        this.quizFailReason = quizFailReason;
    }

    public int getQuizRegenerations() {
        return quizRegenerations;
    }

    public void setQuizRegenerations(int quizRegenerations) {
        this.quizRegenerations = quizRegenerations;
    }

    public int getQuizRegenRefunds() {
        return quizRegenRefunds;
    }

    public void setQuizRegenRefunds(int quizRegenRefunds) {
        this.quizRegenRefunds = quizRegenRefunds;
    }

    /** 쓴 재생성 횟수 = 요청 수 - 실패해 돌려준 수 (AU-1 AC5). */
    public int getQuizRegenerationsUsed() {
        return quizRegenerations - quizRegenRefunds;
    }
}
