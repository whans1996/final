package com.vibenote.analysis.explain;

import com.vibenote.analysis.AnalysisFileSelectionChangedEvent;
import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.AnalysisProperties;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.dto.AnalysisFileSummaryResponse;
import com.vibenote.analysis.usage.AiLimitKind;
import com.vibenote.analysis.usage.AiUsageService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석 뒤 주인이 파일을 분석에 넣고 뺀다 (WP-5 AC30·AC31, I1). 넣는 파일에 설명이 없으면 요청 시 파일 설명(F-28b)과 같은 한도·실행기로 설명을
 * 요청한다. 빼도 설명·개념 연결·흐름은 지우지 않는다.
 */
@Service
public class FileSelectionService {

    private final AnalysisMapper analysisMapper;
    private final UserService userService;
    private final AiUsageService aiUsageService;
    private final ApplicationEventPublisher events;
    private final AnalysisProperties analysisProperties;
    private final ExplainProperties explainProperties;
    private final Clock clock;

    FileSelectionService(
            AnalysisMapper analysisMapper,
            UserService userService,
            AiUsageService aiUsageService,
            ApplicationEventPublisher events,
            AnalysisProperties analysisProperties,
            ExplainProperties explainProperties,
            Clock clock) {
        this.analysisMapper = analysisMapper;
        this.userService = userService;
        this.aiUsageService = aiUsageService;
        this.events = events;
        this.analysisProperties = analysisProperties;
        this.explainProperties = explainProperties;
        this.clock = clock;
    }

    /**
     * 잠금 순서는 회원 → 분석으로 파일 설명 요청({@link FileExplainRequestService})과 같아, 같은 분석의 넣기·빼기와 같은 회원의 설명 요청이
     * 상한·한도를 함께 넘지 못한다. 검사 순서는 404(남의 분석·파일 없음) → 409(DONE 아님) → 이미 그 상태면 그대로 → 409(상한·마지막 하나) →
     * 429·503(설명 한도).
     */
    @Transactional
    public AnalysisFileSummaryResponse update(
            long userId, long analysisId, long fileId, boolean selected) {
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
        if (file.isSelected() == selected) {
            return AnalysisFileSummaryResponse.from(file, explainProperties.maxFileChars());
        }
        int count = analysisMapper.countSelectedFiles(analysisId);
        if (selected) {
            if (count >= analysisProperties.maxSelectedFiles()) {
                throw new BusinessException(ErrorCode.ANALYSIS_025);
            }
            boolean explain =
                    file.getSummary() == null
                            && !FileExplainRequestService.PENDING.equals(file.getExplainStatus());
            if (explain) {
                // 한도·비상 스위치에 걸리면 선별도 바꾸지 않는다 (트랜잭션 전체가 되돌아간다)
                aiUsageService.checkAvailable(user, AiLimitKind.FILE_EXPLANATION);
            }
            analysisMapper.updateFileSelected(fileId, true);
            if (explain) {
                analysisMapper.startFileExplain(fileId, LocalDateTime.now(clock));
                file.setExplainStatus(FileExplainRequestService.PENDING);
                events.publishEvent(new FileExplainRequestedEvent(fileId));
            }
        } else {
            if (count <= 1) {
                throw new BusinessException(ErrorCode.ANALYSIS_026);
            }
            analysisMapper.updateFileSelected(fileId, false);
        }
        file.setSelected(selected);
        events.publishEvent(new AnalysisFileSelectionChangedEvent(analysisId));
        return AnalysisFileSummaryResponse.from(file, explainProperties.maxFileChars());
    }
}
