package com.vibenote.analysis.selfexplain;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.qa.CodeQuestionMapper;
import com.vibenote.analysis.qa.QaFile;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 파일 단위 내 말로 설명 (AX-1 AC35·AC37~AC39). 카드 단위(WP-7)와 같은 표·하루 한도·지우기를 쓰고, 주인 전용 분석 요청과 같은 규칙으로 막는다.
 * 처리는 커밋 뒤 {@link FileSelfExplanationLauncher}가 짧은 작업 실행기에 넘긴다.
 */
@Service
public class FileSelfExplanationService {

    static final int MIN_CHARS = 30;
    static final int MAX_CHARS = 1000;
    static final int MAX_CITED = 5;
    static final int LIST_LIMIT = 5;

    private final FileSelfExplanationMapper mapper;
    private final AnalysisService analysisService;
    private final CodeQuestionMapper files;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public FileSelfExplanationService(
            FileSelfExplanationMapper mapper,
            AnalysisService analysisService,
            CodeQuestionMapper files,
            UserService userService,
            AiUsageService aiUsageService,
            ApplicationEventPublisher events,
            Clock clock) {
        this.mapper = mapper;
        this.analysisService = analysisService;
        this.files = files;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.events = events;
        this.clock = clock;
    }

    /**
     * @throws BusinessException COMMON_400 글 길이·근거 칩, ANALYSIS_404 남의·없는 분석, ANALYSIS_001 없는 파일,
     *     ANALYSIS_033 DONE이 아님, LLM_001 서비스 전체 한도, CONCEPT_004 하루 한도
     */
    @Transactional
    public FileSelfExplanationAcceptedResponse request(
            long userId, long analysisId, long fileId, FileSelfExplanationRequest request) {
        String text = validText(request == null ? null : request.text());
        List<LineRange> cited =
                request == null || request.citedLines() == null ? List.of() : request.citedLines();
        if (cited.size() > MAX_CITED) {
            throw invalid("citedLines", "근거 줄은 " + MAX_CITED + "개까지 넣을 수 있어요.");
        }
        // 회원 잠금을 첫 조회로 둔다 (카드 단위와 같은 이유: 한도 셈이 앞 요청의 행을 보게)
        User user = userService.lockActiveMember(userId);
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_033);
        }
        QaFile file =
                files.findFile(analysisId, fileId, false)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_001));
        int lineCount = lineCount(file.content());
        for (LineRange r : cited) {
            if (r == null
                    || r.startLine() == null
                    || r.endLine() == null
                    || r.startLine() < 1
                    || r.endLine() < r.startLine()
                    || r.endLine() > lineCount) {
                throw invalid("citedLines", "근거 줄은 파일 안(1~" + lineCount + "줄)에서 골라 주세요.");
            }
        }
        aiUsageService.checkAvailable(user, AiLimitKind.SELF_EXPLANATION);
        FileSelfExplanation explanation =
                FileSelfExplanation.pending(
                        userId,
                        analysisId,
                        fileId,
                        user.getLevel(),
                        text,
                        cited.toArray(LineRange[]::new),
                        now());
        mapper.insert(explanation);
        events.publishEvent(new FileSelfExplanationRequestedEvent(explanation.getId()));
        return new FileSelfExplanationAcceptedResponse(
                explanation.getId(), explanation.getStatus());
    }

    /** 그 파일의 내 설명, 지운 것 빼고 최근 순 5개. 주인이 아니면 ANALYSIS_404. */
    @Transactional(readOnly = true)
    public FileSelfExplanationListResponse list(long userId, long analysisId, long fileId) {
        analysisService
                .findOwned(userId, analysisId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        files.findFile(analysisId, fileId, false)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_001));
        return new FileSelfExplanationListResponse(
                mapper.findByFile(fileId, userId, LIST_LIMIT).stream()
                        .map(FileSelfExplanationResponse::from)
                        .toList());
    }

    static int lineCount(String content) {
        if (content == null || content.isEmpty()) {
            return 0;
        }
        return content.split("\\R", -1).length - (content.endsWith("\n") ? 1 : 0);
    }

    private static String validText(String raw) {
        String text = raw == null ? "" : raw.strip();
        int length = text.codePointCount(0, text.length());
        if (length < MIN_CHARS) {
            throw invalid("text", "설명은 " + MIN_CHARS + "자 이상 써 주세요.");
        }
        if (length > MAX_CHARS) {
            throw invalid("text", "설명은 " + MAX_CHARS + "자까지 쓸 수 있어요.");
        }
        return text;
    }

    private static BusinessException invalid(String field, String message) {
        return new BusinessException(ErrorCode.COMMON_400, Map.of(field, message));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
