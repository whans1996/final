package com.vibenote.analysis.explain;

import com.vibenote.analysis.AnalysisFileExplainedEvent;
import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.dto.AnalysisFileResponse;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 요청 시 파일 설명 접수·상태 바꾸기 (F-28b). 분석 주인이 설명 없는 파일(선별 밖 또는 파이프라인 설명 실패)을 골라 요청하면 PENDING으로 두고, 커밋 뒤
 * {@link FileExplainLauncher}가 {@link FileExplainJob}을 실행한다.
 */
@Service
public class FileExplainRequestService {

    static final String PENDING = "PENDING";

    private final AnalysisMapper analysisMapper;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final ApplicationEventPublisher events;
    private final ExplainProperties explainProperties;
    private final Clock clock;

    FileExplainRequestService(
            AnalysisMapper analysisMapper,
            UserService userService,
            AiUsageService aiUsageService,
            ApplicationEventPublisher events,
            ExplainProperties explainProperties,
            Clock clock) {
        this.analysisMapper = analysisMapper;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.events = events;
        this.explainProperties = explainProperties;
        this.clock = clock;
    }

    /**
     * 설명을 요청한다 (AC3~AC8). 잠금 순서는 회원 → 분석이라 같은 회원의 동시 요청이 한도를 함께 넘지 못하고 같은 파일의 두 요청은 하나만 시작한다. 검사
     * 순서는 404(남의 분석·파일 없음) → 409(DONE 아님·이미 설명) → 이미 PENDING이면 그대로 → 429.
     */
    @Transactional
    public AnalysisFileResponse request(long userId, long analysisId, long fileId) {
        User user = userService.lockActiveMember(userId);
        AnalysisDetail analysis =
                analysisMapper
                        .lockOwnedDetail(analysisId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        AnalysisFile file =
                analysisMapper
                        .findFile(analysisId, fileId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_001));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_009);
        }
        if (file.getSummary() != null) {
            throw new BusinessException(ErrorCode.ANALYSIS_010);
        }
        if (PENDING.equals(file.getExplainStatus())) {
            return AnalysisFileResponse.from(file, explainProperties.maxFileChars(), List.of());
        }
        aiUsageService.checkAvailable(user, AiLimitKind.FILE_EXPLANATION);
        analysisMapper.startFileExplain(fileId, LocalDateTime.now(clock));
        file.setExplainStatus(PENDING);
        events.publishEvent(new FileExplainRequestedEvent(fileId));
        return AnalysisFileResponse.from(file, explainProperties.maxFileChars(), List.of());
    }

    /** PENDING이면 설명을 저장하고 DONE (AC3). 커밋 뒤 구조 캐시가 그 분석을 비운다 (WP-5 AC4 노드 요약, Codex #434). */
    @Transactional
    public void markDone(long analysisId, FileExplanation explanation) {
        markDone(analysisId, explanation, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional
    public void markDone(long analysisId, FileExplanation explanation, Integer attempt) {
        if (analysisMapper.finishFileExplain(
                        explanation.fileId(),
                        explanation.role(),
                        explanation.summary(),
                        explanation.whyThisWay(),
                        explanation.commonMisconception(),
                        attempt)
                == 1) {
            events.publishEvent(new AnalysisFileExplainedEvent(analysisId));
        }
    }

    /**
     * PENDING이면 FAILED (AC5). 실행기가 거절할 때 커밋 이후 콜백(AFTER_COMMIT)에서도 불리므로 새 트랜잭션으로 쓴다 (끝난 요청 트랜잭션에
     * 참여하면 커밋되지 않는다, reviewer 지적).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long fileId) {
        markFailed(fileId, null);
    }

    /**
     * @param attempt 시작 때 읽은 실행 번호 (#386). 다시 시도로 번호가 바뀌었으면 저장하지 않는다. null이면 번호를 보지 않는다(접수 직후 실행기
     *     거절)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(long fileId, Integer attempt) {
        analysisMapper.failFileExplain(fileId, attempt);
    }

    /** 재시작으로 중단된 요청 시 설명을 FAILED로 (AC10). */
    @Transactional
    public int failInterrupted() {
        return failInterrupted(null);
    }

    /** 그 시각보다 먼저 요청한 것만 FAILED·ANALYSIS_500으로 (WP-2 AC25 감시). {@code null}이면 모두. */
    @Transactional
    public int failInterrupted(LocalDateTime before) {
        return analysisMapper.failInterruptedFileExplains(before);
    }

    /** 실행기에서 시작할 때 (UC-1 S2). 감시는 이 시각부터 잰다. */
    @Transactional
    public void markStarted(long id) {
        analysisMapper.markFileExplainStarted(id, LocalDateTime.now(clock));
    }
}
