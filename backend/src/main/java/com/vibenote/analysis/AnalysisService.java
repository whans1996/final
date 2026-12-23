package com.vibenote.analysis;

import com.vibenote.analysis.concept.ConceptExtractProperties;
import com.vibenote.analysis.deploy.DeployConfig;
import com.vibenote.analysis.deploy.DeployConfigReader;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.dto.AnalysisDetailResponse;
import com.vibenote.analysis.dto.AnalysisEstimateResponse;
import com.vibenote.analysis.dto.AnalysisFileResponse;
import com.vibenote.analysis.dto.AnalysisFileSummaryResponse;
import com.vibenote.analysis.dto.AnalysisSearchRequest;
import com.vibenote.analysis.dto.AnalysisStatusResponse;
import com.vibenote.analysis.dto.AnalysisSummaryResponse;
import com.vibenote.analysis.dto.CreateAnalysisRequest;
import com.vibenote.analysis.dto.CreateAnalysisResponse;
import com.vibenote.analysis.dto.UpdateAnalysisRequest;
import com.vibenote.analysis.dto.VisibilityPreviewFileResponse;
import com.vibenote.analysis.dto.VisibilityPreviewResponse;
import com.vibenote.analysis.dto.VisibilityResponse;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ExplainProperties;
import com.vibenote.analysis.explain.ExplanationNameChecker;
import com.vibenote.analysis.explain.FileExplanation;
import com.vibenote.analysis.fetch.RepositoryCommit;
import com.vibenote.analysis.flow.FlowContextBuilder;
import com.vibenote.analysis.flow.FlowProperties;
import com.vibenote.analysis.level.LevelMapper;
import com.vibenote.analysis.pipeline.ExcludedFiles;
import com.vibenote.analysis.pipeline.SecretRedactor;
import com.vibenote.analysis.pipeline.SelectedFile;
import com.vibenote.analysis.pipeline.UnsupportedFiles;
import com.vibenote.analysis.project.ProjectService;
import com.vibenote.analysis.sample.SampleFlowFiles;
import com.vibenote.analysis.stack.StackDepth;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.analysis.version.BaseLinks;
import com.vibenote.analysis.version.ContentHash;
import com.vibenote.analysis.version.VersionCompareService;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.mybatis.LikeEscape;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.feed.ActivityService;
import com.vibenote.feed.ActivityType;
import com.vibenote.notification.NotificationService;
import com.vibenote.notification.NotificationType;
import com.vibenote.quiz.QuizFailReason;
import com.vibenote.quiz.QuizProperties;
import com.vibenote.quiz.QuizStatus;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 분석 요청 접수, 내 분석 목록, 진행 상태 (F-05a), 결과 조회 (F-06), 수정·공개·삭제와 공개 분석 열람 (F-19), 실패 분석 재실행과 퀴즈 상태
 * (L-1a). 파이프라인 실행은 AnalysisPipeline이 한다.
 */
@Service
public class AnalysisService {

    /** 개요에 보이는 실행·배포 구성 파일 수 (AS-1 AC5). */
    private static final int MAX_DEPLOY_FILES = 20;

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

    /** 탈퇴로 중단한 분석의 error_message. 주인이 탈퇴해 화면에 나오지 않는다. */
    private static final String WITHDRAWN_MESSAGE = "회원 탈퇴로 분석을 중단했습니다.";

    /** analyses.title 길이. project_name(200)보다 짧으므로 둘 다 이 길이로 자른다. */
    static final int MAX_NAME_LENGTH = 100;

    static final String DEFAULT_PROJECT_NAME = "project";

    static final int DONE_PROGRESS = 100;

    /** analysis_files INSERT 한 번의 행 수 (F-26a 5.5절). */
    static final int INSERT_CHUNK = 100;

    /**
     * analysis_files INSERT 한 번의 content 글자 수 상한. 행이 100개가 안 돼도 이 값을 넘기 전에 끊는다. 글자당 최대 3바이트(U+FFFD
     * 포함)에 드라이버 이스케이프까지 더해도 MySQL 기본 {@code max_allowed_packet}(64MB) 안에 든다.
     */
    static final int INSERT_CHUNK_CHARS = 4_000_000;

    /** 알림 문장에 끼우는 분석 제목 상한 (NT-2 1.2절). */
    private static final int NOTIFY_TITLE_MAX = 40;

    private final AnalysisMapper analysisMapper;
    private final UserService userService;
    private final AnalysisTempFiles tempFiles;
    private final ApplicationEventPublisher events;
    private final ActivityService activityService;
    private final QuizProperties quizProperties;
    private final ProjectService projectService;
    private final VersionCompareService versionCompareService;
    private final AiUsageService aiUsageService;
    private final LevelMapper levelMapper;
    private final ExplainProperties explainProperties;
    private final ConceptExtractProperties conceptProperties;
    private final FlowProperties flowProperties;
    private final Clock clock;
    private final NotificationService notificationService;
    private final ExplanationNameChecker nameChecker;
    private final SampleFlowFiles sampleFlowFiles;

    /** 중단된 분석을 한 건씩 실패 처리할 새 트랜잭션 (NT-2 AC4, 리뷰). */
    private final TransactionTemplate perAnalysis;

    public AnalysisService(
            AnalysisMapper analysisMapper,
            UserService userService,
            AnalysisTempFiles tempFiles,
            ApplicationEventPublisher events,
            ActivityService activityService,
            QuizProperties quizProperties,
            ProjectService projectService,
            VersionCompareService versionCompareService,
            AiUsageService aiUsageService,
            LevelMapper levelMapper,
            ExplainProperties explainProperties,
            ConceptExtractProperties conceptProperties,
            FlowProperties flowProperties,
            Clock clock,
            NotificationService notificationService,
            ExplanationNameChecker nameChecker,
            SampleFlowFiles sampleFlowFiles,
            PlatformTransactionManager txManager) {
        this.analysisMapper = analysisMapper;
        this.userService = userService;
        this.tempFiles = tempFiles;
        this.events = events;
        this.activityService = activityService;
        this.quizProperties = quizProperties;
        this.projectService = projectService;
        this.versionCompareService = versionCompareService;
        this.aiUsageService = aiUsageService;
        this.levelMapper = levelMapper;
        this.explainProperties = explainProperties;
        this.conceptProperties = conceptProperties;
        this.flowProperties = flowProperties;
        this.clock = clock;
        this.notificationService = notificationService;
        this.nameChecker = nameChecker;
        this.sampleFlowFiles = sampleFlowFiles;
        this.perAnalysis = new TransactionTemplate(txManager);
        perAnalysis.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * 한도 확인 → 행 INSERT → (ZIP만) 임시 파일 저장을 한 트랜잭션으로 하고, 커밋된 뒤 파이프라인이 시작된다
     * (AnalysisPipelineLauncher). 회원 행을 잠가 같은 회원의 동시 요청이 한도를 함께 통과하지 못하게 한다. 저장소 URL은 여기서 외부 요청을 하지
     * 않고 FETCHING 단계에서 받는다 (F-05b AC1).
     *
     * <p>분석은 프로젝트에 붙는다 (P-1a AC1·AC4·AC5). 프로젝트를 먼저 정해 잘못된 {@code projectId}는 한도보다 먼저 거절하고, 실패하면
     * 프로젝트·버전·분석이 모두 롤백된다.
     */
    @Transactional
    public CreateAnalysisResponse request(long userId, CreateAnalysisRequest request) {
        User user = userService.lockActiveMember(userId);
        LocalDateTime now = now();
        Level level = request.level() != null ? request.level() : user.getLevel();
        Analysis analysis;
        if (request.repository() != null) {
            analysis = Analysis.newUrl(userId, request.repository(), request.scope(), level, now);
            analysis.setProjectId(
                    projectService.assignUrl(
                            userId,
                            request.projectId(),
                            request.repository(),
                            request.scope(),
                            now));
        } else {
            String name = projectName(request.file().getOriginalFilename());
            analysis = Analysis.newZip(userId, name, level, now);
            // WP-4 AC22: ZIP도 하위 폴더만 분석할 수 있다 (프로젝트 구분에는 쓰지 않는다)
            analysis.setSourceSubdir(request.scope().subdir());
            ProjectService.Assignment assignment =
                    projectService.assignZip(userId, request.projectId(), name, now);
            analysis.setProjectId(assignment.projectId());
            analysis.setProjectVersionId(assignment.versionId());
        }
        aiUsageService.checkAvailable(user, AiLimitKind.ANALYSIS);

        analysis.setFocus(request.focus());
        analysis.setFullAnalysis(request.fullAnalysis());
        analysisMapper.insert(analysis);
        if (request.file() != null) {
            tempFiles.save(analysis.getId(), request.file());
        }
        events.publishEvent(new AnalysisRequestedEvent(analysis.getId()));
        return new CreateAnalysisResponse(
                analysis.getId(), analysis.getStatus(), analysis.getProjectId());
    }

    /**
     * 실패한 내 URL 분석을 같은 설정으로 다시 실행한다 (L-1a AC1~AC3). 원본 soft delete와 새 분석 INSERT를 한 트랜잭션으로 하고, 커밋된 뒤
     * 새 분석의 파이프라인이 시작된다. 회원 행을 잠가 같은 분석의 동시 재실행은 차례로 판단되고, 뒤의 요청은 원본이 이미 삭제되어 404가 된다. 한도를 넘으면 원본
     * 삭제까지 롤백된다.
     */
    @Transactional
    public CreateAnalysisResponse rerun(long userId, long analysisId) {
        User user = userService.lockActiveMember(userId);
        LocalDateTime now = now();
        if (analysisMapper.softDeleteFailedUrl(analysisId, userId, now) != 1) {
            analysisMapper
                    .findOwned(analysisId, userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
            throw new BusinessException(ErrorCode.ANALYSIS_008);
        }
        aiUsageService.checkAvailable(user, AiLimitKind.ANALYSIS);
        Analysis analysis = Analysis.rerunOf(findForPipeline(analysisId), now);
        analysisMapper.insert(analysis);
        deleteChildren(analysisId);
        events.publishEvent(new AnalysisRequestedEvent(analysis.getId()));
        return new CreateAnalysisResponse(
                analysis.getId(), analysis.getStatus(), analysis.getProjectId());
    }

    @Transactional(readOnly = true)
    public PageResponse<AnalysisSummaryResponse> listMine(
            long userId, AnalysisSearchRequest search, PageQuery query) {
        String keyword = LikeEscape.escape(search.keyword());
        List<String> statuses = search.statuses();
        var items =
                analysisMapper
                        .findByUser(userId, keyword, statuses, query.size(), query.offset())
                        .stream()
                        .map(AnalysisSummaryResponse::from)
                        .toList();
        return PageResponse.of(items, query, analysisMapper.countByUser(userId, keyword, statuses));
    }

    /** 예상 시간 표본 수 (WP-4 AC21). */
    static final int ESTIMATE_SAMPLE = 20;

    /** 예상 시간을 내는 최소 표본 수 (WP-4 AC21). */
    static final int ESTIMATE_MIN_SAMPLE = 3;

    /** 최근 DONE 분석 20개의 소요 시간 중앙값 (WP-4 AC21). 요청 화면이 "보통 약 n분 걸려요"로 보인다. */
    @Transactional(readOnly = true)
    public AnalysisEstimateResponse estimate() {
        List<Long> durations = analysisMapper.findRecentDurations(ESTIMATE_SAMPLE);
        return new AnalysisEstimateResponse(typicalSeconds(durations), durations.size());
    }

    /** 중앙값(짝수면 가운데 둘의 평균을 반올림). 표본이 {@value #ESTIMATE_MIN_SAMPLE}개 미만이면 null. */
    static Integer typicalSeconds(List<Long> durations) {
        if (durations.size() < ESTIMATE_MIN_SAMPLE) {
            return null;
        }
        List<Long> sorted = durations.stream().sorted().toList();
        int mid = sorted.size() / 2;
        if (sorted.size() % 2 == 1) {
            return Math.toIntExact(sorted.get(mid));
        }
        return Math.toIntExact(Math.round((sorted.get(mid - 1) + sorted.get(mid)) / 2.0));
    }

    /** 진행 중(QUEUED·끝난 분석 제외) 분석의 남은 시간 = round(중앙값 × (100 − 진행률) / 100). 중앙값이 없으면 null. */
    private Integer estimatedSecondsLeft(Analysis analysis) {
        AnalysisStatus status = analysis.getStatus();
        if (status == AnalysisStatus.QUEUED
                || status == AnalysisStatus.DONE
                || status == AnalysisStatus.FAILED) {
            return null;
        }
        Integer typical = typicalSeconds(analysisMapper.findRecentDurations(ESTIMATE_SAMPLE));
        return typical == null
                ? null
                : Math.toIntExact(Math.round(typical * (100 - analysis.getProgress()) / 100.0));
    }

    /** 볼 수 있는 분석의 상태 (F-19)와 단계 표시용 개수 (F-28a AC7). 볼 수 없으면 ANALYSIS_404. */
    public AnalysisStatusResponse getStatus(long userId, long analysisId) {
        return statusOf(checkViewable(userId, analysisId), userId);
    }

    /**
     * 상태 응답. 대기 중이면 순번(WP-4 AC6), 진행 중이면 설명이 저장된 파일 경로(AC7)를 붙인다. 끝난 분석은 진행 기록을 읽지 않는다 (2초 폴링 비용).
     */
    private AnalysisStatusResponse statusOf(Analysis analysis, long viewerId) {
        long id = analysis.getId();
        AnalysisStatus status = analysis.getStatus();
        Integer queuePosition =
                status == AnalysisStatus.QUEUED ? analysisMapper.countQueuedBefore(id) + 1 : null;
        boolean inProgress = status != AnalysisStatus.DONE && status != AnalysisStatus.FAILED;
        List<String> recentFiles =
                inProgress && status != AnalysisStatus.QUEUED
                        ? analysisMapper.findRecentExplainedPaths(id)
                        : List.of();
        return AnalysisStatusResponse.from(
                analysis,
                analysisMapper.findStatusCounts(id),
                queuePosition,
                recentFiles,
                estimatedSecondsLeft(analysis),
                // 버전은 FETCHING에서 정해지므로 그 전에는 찾지 않는다 (2초 폴링 비용). 이전 분석은 주인의 것이라 주인에게만 준다
                analysis.getProjectVersionId() == null || analysis.getUserId() != viewerId
                        ? null
                        : analysisMapper.findSameCommitAnalysisId(id));
    }

    /**
     * 진행 중인 내 분석을 취소한다 (WP-4 AC9). FAILED·{@code ANALYSIS_021}로 바꾸면 파이프라인은 다음 단계 경계나 저장 시점에서 멈추고(진행
     * 중일 때만 쓰는 조건부 갱신) 그 뒤 결과를 저장하지 않는다. 하루 한도는 EXPLAINING 전이면 세지 않는다 ({@code
     * countRequestedSince}).
     */
    @Transactional
    public AnalysisStatusResponse cancel(long userId, long analysisId) {
        Analysis analysis =
                analysisMapper
                        .findOwned(analysisId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        int changed =
                analysisMapper.cancel(
                        analysisId,
                        userId,
                        ErrorCode.ANALYSIS_021.name(),
                        ErrorCode.ANALYSIS_021.message(),
                        now());
        if (changed != 1) {
            throw new BusinessException(ErrorCode.ANALYSIS_020);
        }
        tempFiles.delete(analysisId);
        return statusOf(
                analysisMapper
                        .findOwned(analysis.getId(), userId)
                        .orElseThrow(() -> new IllegalStateException("취소한 분석 없음")),
                userId);
    }

    /**
     * 볼 수 있는 분석(미삭제이고 내 것이거나 공개·DONE이고 주인이 ACTIVE)을 준다 (F-19). 없거나 볼 수 없으면 존재를 드러내지 않도록
     * ANALYSIS_404.
     */
    public Analysis checkViewable(long userId, long analysisId) {
        return checkViewable(AnalysisViewer.member(userId), analysisId);
    }

    /**
     * 회원 {@code userId}가 지금 열 수 있는 분석 id (F-19 볼 수 있는 분석과 같은 조건, 팀 공유는 내용 열기 {@code content_open}이
     * 참일 때만). 근거 링크처럼 분석 화면으로 보내기 전에 거른다 (NU-3 AC1).
     */
    public Set<Long> viewableIds(long userId, Collection<Long> analysisIds) {
        LocalDateTime at = now();
        return analysisIds.stream()
                .distinct()
                .filter(id -> analysisMapper.findViewable(id, userId, null, at).isPresent())
                .collect(Collectors.toSet());
    }

    /** 비회원도 받는 공개 GET용 (WP-1 AC4). 비회원은 공개·DONE·주인 ACTIVE 분석만 본다. */
    public Analysis checkViewable(AnalysisViewer viewer, long analysisId) {
        return analysisMapper
                .findViewable(analysisId, viewer.userId(), viewer.shareTokenHash(), now())
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
    }

    /** 내 미삭제 분석. 없거나 남의 것이거나 삭제됐으면 empty (L-1a 재생성 거절 사유). */
    public Optional<Analysis> findOwned(long userId, long analysisId) {
        return analysisMapper.findOwned(analysisId, userId);
    }

    /** 삭제하지 않은 내 분석인지 (WP-7 AC19 퀴즈 주인 여부). */
    @Transactional(readOnly = true)
    public boolean isOwned(long userId, long analysisId) {
        return analysisMapper.findOwned(analysisId, userId).isPresent();
    }

    /** 내 미삭제 분석인지 확인한다. 없거나 남의 것이거나 삭제됐으면 ANALYSIS_404 (F-14 퀴즈 조회). */
    public void checkOwned(long userId, long analysisId) {
        if (analysisMapper.findOwned(analysisId, userId).isEmpty()) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
    }

    /**
     * 진행 중인 분석을 FAILED로 바꾼다. 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 끝난 트랜잭션에 참여하지 않게 새 트랜잭션으로 쓴다. 실제로 바꿨으면
     * 주인에게 실패 알림을 넣는다 (NT-2 AC2). 이미 끝났거나 사용자가 취소한 뒤면 0행이라 알림이 없다 (AC3).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long analysisId, ErrorCode code, String message) {
        Analysis analysis = analysisMapper.findById(analysisId).orElse(null);
        if (analysis == null) {
            return;
        }
        lockOwner(analysis.getUserId());
        if (analysisMapper.markFailed(analysisId, code.name(), message, now()) == 1) {
            notifyFinished(analysis, NotificationType.ANALYSIS_FAILED, "분석이 실패했어요 · ");
        }
    }

    /** 파이프라인이 다음 단계로 넘어간다. 분석이 없거나 이미 끝났으면(DONE·FAILED, 재시작 복구 등) false. */
    @Transactional
    public boolean advance(long analysisId, AnalysisStatus status, int progress) {
        return analysisMapper.updateStage(analysisId, status, progress, now()) == 1;
    }

    /**
     * 분석이 아직 진행 중이고 삭제되지 않았으면 행을 잠그고 true. 파이프라인이 자식 행을 넣기 직전에 호출자 트랜잭션 안에서 부른다. 탈퇴(#91)가 분석을
     * FAILED·삭제로 바꾸는 중이면 그 커밋을 기다린 뒤 false가 되어, 삭제된 분석에 코드·연결이 다시 남지 않는다.
     */
    @Transactional
    public boolean lockInProgress(long analysisId) {
        return analysisMapper.lockInProgress(analysisId).isPresent();
    }

    /**
     * 마스킹이 끝난 인덱스 전체와 인덱스 수치, 기준 분석과의 비교(P-1b AC1·AC2)를 한 트랜잭션으로 저장한다 (SELECTING, F-26a 5.5절). 그사이
     * 중단·삭제됐으면 저장하지 않는다. MySQL {@code max_allowed_packet}을 넘지 않게 {@link #chunks}로 나눠 넣는다.
     *
     * @param files 저장 순서 (선별 파일 먼저)
     * @param droppedFiles 상한으로 버린 파일 수
     */
    @Transactional
    public void saveFiles(long analysisId, List<SelectedFile> files, int droppedFiles) {
        saveFiles(analysisId, files, droppedFiles, ExcludedFiles.NONE);
    }

    /**
     * {@link #saveFiles(long, List, int)}와 같고 상한으로 뺀 파일 경로(AU-1 AC16)도 남긴다.
     *
     * @param excluded 뺀 파일 수와 경로 앞 200개
     */
    @Transactional
    public void saveFiles(
            long analysisId, List<SelectedFile> files, int droppedFiles, ExcludedFiles excluded) {
        if (!lockInProgress(analysisId)) {
            return;
        }
        // 원문은 file_blobs에 한 번만 (WP-2 AC28, N8). 같은 원문을 공유하는 다른 트랜잭션(다른 분석 저장·삭제)과
        // 잠금 순서가 엇갈려 교착되지 않게 해시 순으로 넣는다. 삭제의 IN 범위도 PK(해시) 순으로 잠근다 (리뷰 반영)
        for (List<SelectedFile> chunk : chunks(byContentHash(files))) {
            analysisMapper.insertBlobs(
                    chunk.stream().map(f -> AnalysisFile.of(analysisId, f)).toList());
        }
        for (List<SelectedFile> chunk : chunks(files)) {
            analysisMapper.insertFiles(chunk.stream().map(f -> fileRow(analysisId, f)).toList());
        }
        analysisMapper.updateIndexCounts(
                analysisId, files.size(), droppedFiles, excluded.total() == 0 ? null : excluded);
        versionCompareService.compare(analysisId);
    }

    /** 저장할 행. 전역 예외 처리기 표시를 여기서 계산해 흐름·API 탐지 쿼리가 원문을 훑지 않게 한다 (#470). */
    private static AnalysisFile fileRow(long analysisId, SelectedFile file) {
        AnalysisFile row = AnalysisFile.of(analysisId, file);
        row.setErrorAdvice(FlowContextBuilder.isErrorAdvice(row));
        return row;
    }

    /** 감지한 스택(WP-4 AC25)과 지원 밖 파일(AC19)을 저장한다 (SELECTING). 그사이 중단·삭제됐으면 저장하지 않는다. */
    @Transactional
    public void saveIndexSummary(
            long analysisId, String stackSummary, UnsupportedFiles unsupported) {
        if (!lockInProgress(analysisId)) {
            return;
        }
        analysisMapper.updateIndexSummary(
                analysisId,
                stackSummary,
                unsupported.count(),
                unsupported.extensions().toArray(UnsupportedFiles.Extension[]::new));
    }

    /** 원문 해시 순으로 정렬한 사본 (해시는 파일마다 한 번만 계산한다). */
    static List<SelectedFile> byContentHash(List<SelectedFile> files) {
        record Keyed(String hash, SelectedFile file) {}
        return files.stream()
                .map(f -> new Keyed(ContentHash.sha256Hex(f.content()), f))
                .sorted(Comparator.comparing(Keyed::hash))
                .map(Keyed::file)
                .toList();
    }

    /**
     * 순서를 지켜 {@value #INSERT_CHUNK}행 또는 content {@value #INSERT_CHUNK_CHARS}자 중 먼저 닿는 쪽에서 끊는다. 상한보다
     * 큰 파일 하나는 혼자 묶음이 된다.
     */
    static List<List<SelectedFile>> chunks(List<SelectedFile> files) {
        List<List<SelectedFile>> chunks = new ArrayList<>();
        int from = 0;
        long chars = 0;
        for (int i = 0; i < files.size(); i++) {
            int length = files.get(i).content().length();
            if (i > from && (i - from == INSERT_CHUNK || chars + length > INSERT_CHUNK_CHARS)) {
                chunks.add(files.subList(from, i));
                from = i;
                chars = 0;
            }
            chars += length;
        }
        if (from < files.size()) {
            chunks.add(files.subList(from, files.size()));
        }
        return chunks;
    }

    /**
     * 저장소 아카이브를 받은 분석을 그 커밋의 버전에 붙인다 (P-1a AC2·AC3). 커밋을 조회하지 못했으면 커밋 정보 없는 새 버전이다. 그사이 중단·삭제됐으면
     * 버전을 만들지 않는다. 분석 → 프로젝트 순서로 잠근다.
     */
    @Transactional
    public void attachVersion(long analysisId, RepositoryCommit commit) {
        if (!lockInProgress(analysisId)) {
            return;
        }
        Analysis analysis = findForPipeline(analysisId);
        analysisMapper.updateVersion(
                analysisId, projectService.versionFor(analysis.getProjectId(), commit, now()));
    }

    /** 파이프라인이 처리할 분석 (삭제 여부와 상관없음). 없으면 예기치 못한 오류다. */
    public Analysis findForPipeline(long analysisId) {
        return analysisMapper
                .findById(analysisId)
                .orElseThrow(() -> new IllegalStateException("분석 없음: " + analysisId));
    }

    /**
     * 본인의 미삭제 분석 + overview를 행 잠금으로 읽는다. 호출자의 트랜잭션 안에서 불러 같은 분석의 요청을 차례로 처리한다 (I-1a AC7). 없거나 남의
     * 것(팀 공유 포함)·삭제된 것이면 empty.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<AnalysisDetail> lockOwnedDetail(long userId, long analysisId) {
        return analysisMapper.lockOwnedDetail(analysisId, userId);
    }

    /** 전체 실행 EXPLAIN 대상 파일 id, 중요도 순 (UX-8a AC19). */
    public List<Long> findExplainTargetIds(long analysisId) {
        return analysisMapper.findExplainTargetIds(analysisId);
    }

    /**
     * 전체 실행 EXPLAIN 해설을 저장한다 (UX-8a AC19, F-28b와 같은 열). 하나라도 저장하면 커밋 뒤 구조 캐시가 그 분석을 비운다. 저장한 수를
     * 돌려준다.
     */
    @Transactional
    public int saveFullRunExplanations(
            long analysisId, List<com.vibenote.analysis.explain.FileExplanation> explanations) {
        int saved = 0;
        for (com.vibenote.analysis.explain.FileExplanation e : explanations) {
            saved += analysisMapper.saveFullRunExplanation(e);
        }
        if (saved > 0) {
            events.publishEvent(new AnalysisFileExplainedEvent(analysisId));
        }
        return saved;
    }

    /** 요청 시 생성(I-1a 면접 질문)이 읽는 분석 + overview (삭제 여부와 상관없음). 없으면 예기치 못한 오류다. */
    public AnalysisDetail findDetailForPipeline(long analysisId) {
        return analysisMapper
                .findDetailById(analysisId)
                .orElseThrow(() -> new IllegalStateException("분석 없음: " + analysisId));
    }

    /**
     * 내 분석에서 인덱스 상한으로 뺀 파일 (AU-1 AC16).
     *
     * @throws BusinessException ANALYSIS_404 없는·삭제된·남의 분석 (공유·공개여도 주인만)
     */
    @Transactional(readOnly = true)
    public com.vibenote.analysis.dto.ExcludedFilesResponse getExcludedFiles(
            long userId, long analysisId) {
        return analysisMapper
                .findExcludedFiles(analysisId, userId)
                .map(com.vibenote.analysis.dto.ExcludedFilesResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
    }

    /** 저장된 선별 파일 전체 (content·importance 포함, id 오름차순). EXPLAINING 이후 단계의 입력이다. */
    public List<AnalysisFile> findFiles(long analysisId) {
        return analysisMapper.findFiles(analysisId);
    }

    /** 분석 파일 전체의 id·path·layer·selected (원문 없음). 흐름 단계를 보는 사람에 맞출 때 쓴다 (#468). */
    public List<AnalysisFile> findFileRefs(long analysisId) {
        return analysisMapper.findFileRefs(analysisId);
    }

    /** 저장된 인덱스 전체 (id 오름차순, content는 루트 README만). 개요 입력의 README·파일 목록에만 쓴다 (F-26a 5.5절). */
    public List<AnalysisFile> findIndexFiles(long analysisId) {
        return analysisMapper.findIndexFiles(analysisId);
    }

    /**
     * API 탐지·실행 흐름 입력 파일: 선별 파일 + 선별 밖 controller·service·mapper (content 포함, 선별 먼저 id 오름차순, F-26b
     * 5.5절).
     */
    public List<AnalysisFile> findApiAndFlowFiles(long analysisId) {
        return analysisMapper.findApiAndFlowFiles(analysisId);
    }

    /** 인덱스 파일 전체(선별 밖 포함, content 포함, id 오름차순). 구조 그래프 scope=all 입력이다 (WP-5 AC15). */
    public List<AnalysisFile> findStructureFiles(long analysisId) {
        return analysisMapper.findStructureFiles(analysisId);
    }

    /** id가 주어진 파일(선별 밖 포함, content 포함, id 오름차순). 실행 흐름 단계의 줄 범위 입력이다 (WP-5 AC1·AC31). */
    public List<AnalysisFile> findFilesByIds(long analysisId, java.util.Collection<Long> ids) {
        return ids.isEmpty() ? List.of() : analysisMapper.findFilesByIds(analysisId, ids);
    }

    /**
     * (분석, 경로) 묶음의 파일 원문을 쿼리 한 번으로 읽는다 (선별 밖 포함, content 포함, id 오름차순, NU-3 AC1·AC2). 퀴즈 근거 인용의 줄
     * 범위를 찾는 데 쓴다. 경로는 열 콜레이션상 대소문자를 무시하고 비교되므로 호출자가 경로를 그대로 다시 맞춰 본다.
     */
    @Transactional(readOnly = true)
    public List<AnalysisFile> findFilesByPaths(java.util.Collection<FileRef> refs) {
        return refs.isEmpty() ? List.of() : analysisMapper.findFilesByPaths(refs);
    }

    /** 분석 하나의 파일 경로 (NU-3 {@link #findFilesByPaths}). */
    public record FileRef(long analysisId, String path) {}

    /** 전역 예외 처리기로 보이는 Java 파일(선별 밖 포함, content 포함). 실패 흐름 바깥 층의 "오류 응답" 근거다 (#462). */
    public List<AnalysisFile> findAdviceFiles(long analysisId) {
        return analysisMapper.findAdviceFiles(analysisId);
    }

    /** controller 파일 전체(선별 밖 포함, content 포함). 구조 계산이 개요 API의 잘림·중복을 다시 훑는다 (F-26b AC10). */
    public List<AnalysisFile> findControllerFiles(long analysisId) {
        return analysisMapper.findControllerFiles(analysisId);
    }

    /** 기준 분석의 설명을 안 바뀐 선별 파일에 복사한다 (EXPLAINING, P-1b AC3). 그사이 중단·삭제됐으면 하지 않는다. */
    @Transactional
    public void reuseExplanations(long analysisId) {
        if (lockInProgress(analysisId)) {
            versionCompareService.copyExplanations(analysisId);
        }
    }

    /** 개념 추출 전에 읽어 둔 기준 분석의 연결 (P-1b AC4). 기준이 없거나 이미 삭제됐으면 비어 있다 (AC6). */
    public Optional<BaseLinks> findBaseLinks(long analysisId) {
        return versionCompareService.findBaseLinks(analysisId);
    }

    /** 개요 저장 (EXPLAINING, F-06). LLM 호출과 분리한 짧은 트랜잭션. 그사이 취소·중단·삭제됐으면 저장하지 않는다 (WP-4 AC9). */
    @Transactional
    public void saveOverview(long analysisId, AnalysisOverview overview) {
        if (lockInProgress(analysisId)) {
            analysisMapper.updateOverview(analysisId, overview);
        }
    }

    /**
     * 파일 묶음 하나의 역할·설명 저장 (EXPLAINING, F-06). 저장 시각은 진행 기록 순서다 (WP-4 AC7). 그사이 취소·중단·삭제됐으면 저장하지 않는다
     * (AC9).
     */
    @Transactional
    public void saveFileExplanations(long analysisId, List<FileExplanation> explanations) {
        if (!lockInProgress(analysisId)) {
            return;
        }
        LocalDateTime now = now();
        for (FileExplanation e : explanations) {
            analysisMapper.updateFileExplanation(
                    analysisId,
                    e.fileId(),
                    e.role(),
                    e.summary(),
                    e.whyThisWay(),
                    e.commonMisconception(),
                    now);
        }
    }

    /** 볼 수 있는 분석의 상세 (F-06 AC9, F-19 AC9). 진행 중이면 overview가 null일 수 있다. */
    @Transactional(readOnly = true)
    public AnalysisDetailResponse getDetail(long userId, long analysisId) {
        return getDetail(AnalysisViewer.member(userId), analysisId);
    }

    /** 비회원도 받는 공개 GET (WP-1 AC4). 주인이 아니면 메모가 null이다. */
    @Transactional(readOnly = true)
    public AnalysisDetailResponse getDetail(AnalysisViewer viewer, long analysisId) {
        return analysisMapper
                .findViewableDetail(analysisId, viewer.userId(), viewer.shareTokenHash(), now())
                .map(
                        d ->
                                AnalysisDetailResponse.from(
                                        d,
                                        viewer.userId(),
                                        quizProperties.maxRegenerations(),
                                        conceptProperties.maxReruns(),
                                        d.getOverview() == null
                                                ? List.of()
                                                : StackDepth.of(
                                                        analysisMapper.findStackReach(analysisId),
                                                        d.getUnsupportedExtensions()),
                                        deployConfigs(d, viewer),
                                        flowProperties.maxPerAnalysis()))
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
    }

    /** AS-1 AC5: 실행·배포 구성. 선별 밖 파일의 내용이라 파일 목록처럼 주인에게만 준다 (WP-1 AC3). */
    private List<DeployConfig> deployConfigs(AnalysisDetail d, AnalysisViewer viewer) {
        if (viewer.userId() == null || !viewer.userId().equals(d.getUserId())) {
            return List.of();
        }
        return analysisMapper.findDeployFiles(d.getId(), MAX_DEPLOY_FILES).stream()
                .map(f -> DeployConfigReader.read(f.getId(), f.getPath(), f.getContent()))
                .filter(c -> c.kind() != null)
                .toList();
    }

    /** 볼 수 있는 분석의 상태·개요 (F-21a 구조 그래프). 진행 중이면 개요가 null일 수 있다. 볼 수 없으면 ANALYSIS_404. */
    @Transactional(readOnly = true)
    public AnalysisDetail checkViewableDetail(long userId, long analysisId) {
        return checkViewableDetail(AnalysisViewer.member(userId), analysisId);
    }

    /** 비회원도 받는 공개 GET용 (WP-1 AC4, 구조 그래프). */
    @Transactional(readOnly = true)
    public AnalysisDetail checkViewableDetail(AnalysisViewer viewer, long analysisId) {
        return analysisMapper
                .findViewableDetail(analysisId, viewer.userId(), viewer.shareTokenHash(), now())
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
    }

    /**
     * 볼 수 있는 분석의 파일 목록 (content 제외, F-06 AC10). selected가 false면 선별 밖 파일만 경로순 (F-28b AC1). 선별 밖 목록은
     * 주인에게만 주고 남·비회원은 빈 목록이다 (WP-1 AC3, V2).
     */
    @Transactional(readOnly = true)
    public List<AnalysisFileSummaryResponse> listFiles(
            AnalysisViewer viewer, long analysisId, boolean selected) {
        Analysis analysis = checkViewable(viewer, analysisId);
        if (!selected && !viewer.isOwnerOf(analysis.getUserId())) {
            return List.of();
        }
        return analysisMapper.findFileSummaries(analysisId, selected).stream()
                .map(f -> AnalysisFileSummaryResponse.from(f, explainProperties.maxFileChars()))
                .toList();
    }

    /**
     * 볼 수 있는 분석의 파일 하나 (F-06 AC11, 선별 밖 포함 F-28b AC2). 분석을 볼 수 없으면 ANALYSIS_404, 파일이 그 분석 것이 아니면
     * ANALYSIS_001. 선별 밖 파일은 주인만 받고 남·비회원에게는 그 분석의 파일이 아닌 것과 같게 ANALYSIS_001이다 (WP-1 AC3, V2). 공식
     * 샘플은 흐름이 지나는 파일까지 준다 (UX-17 AC42).
     */
    @Transactional(readOnly = true)
    public AnalysisFileResponse getFile(AnalysisViewer viewer, long analysisId, long fileId) {
        AnalysisFile file = findViewableFile(viewer, analysisId, fileId);
        return AnalysisFileResponse.from(
                file, explainProperties.maxFileChars(), nameChecker.unverified(file));
    }

    /** 볼 수 있는 분석의 파일 행 (원문 포함). 권한·에러는 {@link #getFile}과 같다 (WP-5 AC16 메서드 목록이 쓴다). */
    @Transactional(readOnly = true)
    public AnalysisFile findViewableFile(AnalysisViewer viewer, long analysisId, long fileId) {
        Analysis analysis = checkViewable(viewer, analysisId);
        boolean owner = viewer.isOwnerOf(analysis.getUserId());
        return analysisMapper
                .findFile(analysisId, fileId)
                .filter(
                        f ->
                                owner
                                        || f.isSelected()
                                        || sampleFlowFiles.openFileIds(analysisId).contains(fileId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_001));
    }

    /** 내 분석의 제목·메모를 바꾸고 바뀐 상세를 준다 (F-19 AC1). 진행 중이어도 되고 파이프라인에는 영향이 없다. */
    @Transactional
    public AnalysisDetailResponse update(
            long userId, long analysisId, UpdateAnalysisRequest request) {
        if (analysisMapper.updateInfo(analysisId, userId, request.title(), request.memo(), now())
                != 1) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        return getDetail(userId, analysisId);
    }

    /**
     * 공개 여부를 바꾼다 (F-19 AC4·AC5). 피드 활동은 새로 만들지 않는다: 완료 때 남긴 ANALYSIS 활동이 공개 여부에 따라 보이고 빠진다 (F-04
     * AC7).
     */
    @Transactional
    public VisibilityResponse updateVisibility(long userId, long analysisId, boolean isPublic) {
        if (analysisMapper.updateVisibility(analysisId, userId, isPublic, now()) != 1) {
            analysisMapper
                    .findOwned(analysisId, userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
            throw new BusinessException(ErrorCode.ANALYSIS_006);
        }
        return new VisibilityResponse(analysisId, isPublic);
    }

    /**
     * 공개 전 미리보기 (WP-1 AC7, 결정 9): 공개하면 남·비회원에게 보일 선별 파일과 가린 값 수, 보이지 않는 선별 밖 파일 수. 내 미삭제 분석이 아니면
     * ANALYSIS_404, DONE이 아니면 공개할 수 없으므로 ANALYSIS_006.
     */
    @Transactional(readOnly = true)
    public VisibilityPreviewResponse previewVisibility(long userId, long analysisId) {
        Analysis analysis =
                analysisMapper
                        .findOwned(analysisId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_006);
        }
        List<VisibilityPreviewFileResponse> files =
                analysisMapper.findPreviewFiles(analysisId, SecretRedactor.REDACTED).stream()
                        .map(VisibilityPreviewFileResponse::from)
                        .toList();
        int redacted = files.stream().mapToInt(VisibilityPreviewFileResponse::redactedCount).sum();
        return new VisibilityPreviewResponse(
                files, analysisMapper.countUnselectedFiles(analysisId), redacted);
    }

    /**
     * 끝난(DONE·FAILED) 내 분석을 soft delete하고 파일·흐름·개념 연결을 지운다 (F-19 AC6~AC8). 퀴즈와 풀이 기록은 남긴다. 판단은
     * UPDATE 한 문장이라 파이프라인 상태 갱신과 경쟁하지 않고, 0행이면 소유를 다시 보고 404와 409를 고른다.
     */
    @Transactional
    public void delete(long userId, long analysisId) {
        if (analysisMapper.softDelete(analysisId, userId, now()) != 1) {
            analysisMapper
                    .findOwned(analysisId, userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
            throw new BusinessException(ErrorCode.ANALYSIS_005);
        }
        deleteChildren(analysisId);
    }

    /**
     * 회원 탈퇴 때 그 회원의 분석을 모두 지운다 (#91, 09-데이터셋 6절 "삭제"). 진행 중인 분석은 먼저 FAILED로 바꿔 파이프라인이 다음 {@link
     * #advance}에서 멈추게 한 뒤, F-19 삭제와 같이 soft delete하고 파일·흐름·개념 연결을 지운다. 탈퇴 트랜잭션에 참여한다.
     */
    @Transactional
    public void deleteAllOf(long userId) {
        LocalDateTime now = now();
        for (long id : analysisMapper.findUndeletedIds(userId)) {
            analysisMapper.markFailed(id, ErrorCode.ANALYSIS_500.name(), WITHDRAWN_MESSAGE, now);
            analysisMapper.softDelete(id, userId, now);
            deleteChildren(id);
        }
    }

    private void deleteChildren(long analysisId) {
        // 진행 중인 수준 전환 작업은 취소해 다음 단위부터 LLM을 부르지 않게 한다 (WP-6 AC8)
        levelMapper.cancelRunsOf(analysisId, now());
        // #457: 수준별 설명과 주인이 고친 글·메모도 지운다 (soft delete라 V33·V35의 ON DELETE CASCADE가 돌지 않는다).
        // 작업 행(analysis_level_runs)은 코드·글이 없고 하루 한도를 세므로 남긴다. 신고(explanation_reports)는 관리자 지표용으로
        // 남긴다.
        // 늦게 끝난 작업의 저장은 이 트랜잭션이 잡은 분석 행 잠금을 기다린 뒤 취소된 작업이라 버려진다 (LevelRunService.saveUnit)
        levelMapper.deleteExplanationsOf(analysisId);
        levelMapper.deleteNotesOf(analysisId);
        // analysis_concepts.file_id가 analysis_files를 참조하므로 개념 연결을 먼저 지운다
        analysisMapper.deleteConceptLinks(analysisId);
        analysisMapper.deleteFlows(analysisId);
        // 파일을 지운 뒤 아무도 참조하지 않게 된 원문을 지운다 (WP-2 AC29). 다른 분석이 쓰는 원문은 남는다
        List<String> hashes = analysisMapper.findContentHashes(analysisId);
        analysisMapper.deleteFiles(analysisId);
        if (!hashes.isEmpty()) {
            analysisMapper.deleteOrphanBlobs(hashes);
        }
        events.publishEvent(new AnalysisDeletedEvent(analysisId, hashes));
    }

    /**
     * DONE으로 바꾸고 피드 활동(ANALYSIS)을 남긴다. 그 사이에 이미 끝난 분석이면 아무것도 하지 않는다. 분석 챌린지 달성도는 커밋 뒤 {@link
     * AnalysisCompletedEvent}로 별도 트랜잭션에서 센다 (F-25 AC7). 집계 실패가 분석을 롤백하지 않게 하려는 것이다 (#105).
     *
     * <p>회원 행을 먼저 잠가 탈퇴(users → analyses)와 잠금 순서를 맞춘다. 반대 순서면 activities INSERT의 users FK 잠금과 엇갈려
     * 데드락이 난다 (#91). 그사이 탈퇴했으면 분석도 중단·삭제되었으므로 끝낸다.
     */
    @Transactional
    public void complete(long analysisId) {
        Analysis analysis =
                analysisMapper
                        .findById(analysisId)
                        .orElseThrow(() -> new IllegalStateException("분석 없음: " + analysisId));
        try {
            userService.lockActiveMember(analysis.getUserId());
        } catch (BusinessException withdrawn) {
            return;
        }
        if (analysisMapper.updateStage(analysisId, AnalysisStatus.DONE, DONE_PROGRESS, now())
                != 1) {
            return;
        }
        activityService.record(analysis.getUserId(), ActivityType.ANALYSIS, analysisId);
        notifyFinished(analysis, NotificationType.ANALYSIS_DONE, "분석이 끝났어요 · ");
        events.publishEvent(
                new AnalysisCompletedEvent(
                        analysisId, analysis.getUserId(), analysis.getCreatedAt().toLocalDate()));
    }

    /** QUIZ 단계의 퀴즈 상태를 기록한다 (L-1a AC4). 퀴즈 저장 트랜잭션에 참여한다. */
    @Transactional
    public void updateQuizStatus(long analysisId, QuizStatus status) {
        analysisMapper.updateQuizStatus(analysisId, status);
    }

    /** 퀴즈 실패 이유를 기록한다 (#559). 퀴즈 상태를 기록한 트랜잭션에 참여한다. */
    @Transactional
    public void updateQuizFailReason(long analysisId, QuizFailReason reason) {
        analysisMapper.updateQuizFailReason(analysisId, reason);
    }

    /**
     * 퀴즈 재생성을 시작한다 (L-1a AC5·AC7). 내 미삭제 DONE 분석의 퀴즈가 FAILED이고 횟수가 max 미만이면 GENERATING으로 바꾸고 횟수를 1
     * 늘린 뒤 true. 판단과 갱신이 UPDATE 한 문장이라 동시 요청 중 하나만 true다.
     */
    @Transactional
    public boolean startQuizRegeneration(long userId, long analysisId, int max) {
        return analysisMapper.startQuizRegeneration(analysisId, userId, max) == 1;
    }

    /** READY 퀴즈에 문항 더 만들기를 시작한다 (WP-7 AC20). 조건은 {@link #startQuizRegeneration}과 같고 퀴즈가 READY다. */
    @Transactional
    public boolean startQuizAppend(long userId, long analysisId, int max) {
        return analysisMapper.startQuizAppend(analysisId, userId, max) == 1;
    }

    /**
     * 재생성 결과를 기록한다 (L-1a AC5·AC6). 아직 GENERATING이고 삭제되지 않았을 때만 바꾸고 true. 그사이 삭제·탈퇴했으면 false (AC8).
     * 퀴즈 저장 트랜잭션에 참여한다.
     */
    @Transactional
    public boolean finishQuizRegeneration(long analysisId, QuizStatus status) {
        return finishQuizRegeneration(analysisId, status, null);
    }

    /** attempt가 있으면 그 실행 번호일 때만 끝낸다 (UC-1: 감시로 실패한 옛 실행이 다시 요청한 결과를 덮지 않게) */
    @Transactional
    public boolean finishQuizRegeneration(long analysisId, QuizStatus status, Integer attempt) {
        return finishQuizRegeneration(analysisId, status, attempt, status == QuizStatus.FAILED);
    }

    /** {@code refund}면 쓴 재생성 횟수를 하나 돌려준다 (AU-1 AC5: 빈 결과로 끝난 재생성·문항 더 만들기는 차감하지 않는다). */
    @Transactional
    public boolean finishQuizRegeneration(
            long analysisId, QuizStatus status, Integer attempt, boolean refund) {
        return analysisMapper.finishQuizRegeneration(analysisId, status, attempt, refund) == 1;
    }

    /**
     * 재생성을 FAILED로 끝낸다 (L-1a AC6). 실행기 거절처럼 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 {@link #markFailed}와 같이
     * 끝난 트랜잭션에 참여하지 않게 새 트랜잭션으로 쓴다. 아직 GENERATING이고 삭제되지 않았을 때만 바꾼다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failQuizRegeneration(long analysisId) {
        // 덧붙이기(WP-7 AC20)였으면 이미 있는 문항이 그대로라 READY로 돌린다
        analysisMapper.failQuizRegeneration(analysisId, null);
    }

    /** attempt가 있으면 그 실행 번호일 때만 실패로 (UC-1) */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failQuizRegeneration(long analysisId, Integer attempt) {
        analysisMapper.failQuizRegeneration(analysisId, attempt);
    }

    /** 퀴즈 재생성 실행 번호 (UC-1). 실행기에서 시작할 때 읽어 결과 저장·실패에 넘긴다 */
    public Integer quizAttempt(long analysisId) {
        return analysisMapper.findQuizAttempt(analysisId);
    }

    /** 퀴즈 재생성 중이고 삭제되지 않은 분석인지. 재생성 실행기가 LLM을 부르기 전에 확인한다 (L-1a AC8). */
    public boolean isQuizRegenerating(long analysisId) {
        return analysisMapper.isQuizRegenerating(analysisId);
    }

    /** 재생성 중이던 퀴즈를 모두 FAILED로 바꾼다 (서버 재시작, L-1a AC8). 바꾼 수를 돌려준다. */
    @Transactional
    public int failInterruptedQuizRegenerations() {
        return failInterruptedQuizRegenerations(null);
    }

    /** 시작한 뒤 그 시각보다 오래 멈춘 퀴즈 재생성만 (UC-1 S5 감시). {@code null}이면 모두 (재시작). */
    @Transactional
    public int failInterruptedQuizRegenerations(LocalDateTime before) {
        return analysisMapper.failInterruptedQuizRegenerations(before);
    }

    /** 진행 중이던 미삭제 분석을 모두 FAILED·ANALYSIS_500으로 바꾼다 (서버 재시작, AC11). 바꾼 수를 돌려준다. */
    public int failInterrupted(String message) {
        return failInterrupted(message, null);
    }

    /**
     * {@code before}보다 오래 멈춘(updated_at) 미삭제 분석만 FAILED·ANALYSIS_500으로 (WP-2 AC25 감시). {@code
     * null}이면 모두.
     *
     * <p>분석마다 새 트랜잭션에서 상태와 실패 알림을 함께 바꾼다 (NT-2 AC4). 한 건이 실패하면(알림 INSERT 오류·잠금 대기 초과) 그 분석만 그대로 두고
     * 로그를 남긴 뒤 나머지를 계속한다. 재시작 복구가 이 예외로 기동을 막거나 감시 한 회차가 통째로 롤백되지 않게 하려는 것이다 (리뷰). 남은 분석은 다음 감시 회차가
     * 다시 고른다.
     */
    public int failInterrupted(String message, LocalDateTime before) {
        LocalDateTime now = now();
        int changed = 0;
        for (Analysis analysis : analysisMapper.findInterrupted(before)) {
            try {
                if (Boolean.TRUE.equals(
                        perAnalysis.execute(status -> failOne(analysis, message, now, before)))) {
                    changed++;
                }
            } catch (RuntimeException e) {
                log.warn("중단된 분석 {}을 실패로 바꾸지 못함", analysis.getId(), e);
            }
        }
        return changed;
    }

    /**
     * 회원 행을 먼저 잠그고(complete·탈퇴와 같은 users → analyses 순서) 같은 조건으로 한 행을 바꾼다. 실제로 바꿨을 때만 실패 알림을 넣는다
     * (NT-2 AC4).
     */
    private boolean failOne(
            Analysis analysis, String message, LocalDateTime now, LocalDateTime before) {
        lockOwner(analysis.getUserId());
        if (analysisMapper.failInterrupted(
                        analysis.getId(), ErrorCode.ANALYSIS_500.name(), message, now, before)
                != 1) {
            return false;
        }
        notifyFinished(analysis, NotificationType.ANALYSIS_FAILED, "분석이 실패했어요 · ");
        return true;
    }

    /**
     * 회원 행을 잠가 탈퇴(users → analyses)·{@link #complete}와 잠금 순서를 맞춘다. 알림 INSERT가 회원 행에 공유 잠금을 걸기 때문이다.
     * 탈퇴한 회원이면 그냥 넘어간다 (알림은 {@code insertForActive}가 거른다).
     */
    private void lockOwner(long userId) {
        try {
            userService.lockActiveMember(userId);
        } catch (BusinessException withdrawn) {
            // 탈퇴 트랜잭션이 이미 분석을 FAILED·삭제로 바꿨다
        }
    }

    /** 분석 완료·실패 알림 (NT-2 1.2절). 같은 트랜잭션에서 넣어 상태 변경이 롤백되면 알림도 없다. */
    private void notifyFinished(Analysis analysis, NotificationType type, String prefix) {
        notificationService.notify(
                analysis.getUserId(),
                type,
                null,
                prefix + NotificationService.clip(analysis.getTitle(), NOTIFY_TITLE_MAX),
                "/analyses/" + analysis.getId());
    }

    /**
     * 서비스 시계(Asia/Seoul)의 현재 시각. created_at·updated_at을 DB 기본값(세션 시간대) 대신 이 값으로 써서, 응답에 붙이는 +09:00과
     * 어긋나지 않게 한다.
     */
    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    /** 업로드 파일명에서 경로와 .zip을 뗀 이름. 비면 "project". */
    static String projectName(String originalFilename) {
        String name = originalFilename == null ? "" : originalFilename;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        if (name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            name = name.substring(0, name.length() - ".zip".length());
        }
        name = name.strip();
        if (name.isEmpty()) {
            return DEFAULT_PROJECT_NAME;
        }
        return name.length() > MAX_NAME_LENGTH ? name.substring(0, MAX_NAME_LENGTH) : name;
    }

    /** 실행기에서 시작할 때 (UC-1 S2). 감시는 이 시각부터 잰다. */
    @Transactional
    public void markQuizStarted(long id) {
        analysisMapper.markQuizStarted(id, now());
    }
}
