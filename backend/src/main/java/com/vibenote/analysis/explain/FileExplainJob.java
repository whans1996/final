package com.vibenote.analysis.explain;

import com.vibenote.analysis.AnalysisMapper;
import com.vibenote.analysis.domain.AnalysisDetail;
import com.vibenote.analysis.domain.AnalysisFile;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 요청 시 파일 설명 한 건 (F-28b AC3·AC5). 파일·분석을 읽고 트랜잭션 밖에서 {@link FileExplainer}를 그 파일 하나로 부른 뒤, 결과가 있으면
 * 설명을 저장하고 DONE, 없으면 FAILED로 바꾼다. 그사이 분석이 삭제돼 파일 행이 없으면 아무것도 하지 않는다.
 */
@Component
public class FileExplainJob {

    private static final Logger log = LoggerFactory.getLogger(FileExplainJob.class);

    private final AnalysisMapper analysisMapper;
    private final FileExplainer explainer;
    private final FileExplainRequestService requestService;

    FileExplainJob(
            AnalysisMapper analysisMapper,
            FileExplainer explainer,
            FileExplainRequestService requestService) {
        this.analysisMapper = analysisMapper;
        this.explainer = explainer;
        this.requestService = requestService;
    }

    public void run(long fileId) {
        Integer attempt = null;
        try {
            Optional<AnalysisFile> file = analysisMapper.findFileById(fileId);
            if (file.isEmpty() || !"PENDING".equals(file.get().getExplainStatus())) {
                return;
            }
            // #386: 시작 때 읽은 번호로만 저장한다 (감시 FAILED 뒤 다시 요청한 새 시도를 옛 스레드가 덮지 않게)
            attempt = file.get().getExplainAttempt();
            Optional<AnalysisDetail> analysis =
                    analysisMapper.findDetailById(file.get().getAnalysisId());
            if (analysis.isEmpty()) {
                requestService.markFailed(fileId, attempt);
                return;
            }
            AnalysisDetail detail = analysis.get();
            String overviewSummary =
                    detail.getOverview() == null || detail.getOverview().summary() == null
                            ? ""
                            : detail.getOverview().summary();
            List<FileExplanation> result =
                    explainer.explain(
                            detail,
                            overviewSummary,
                            detail.getOverview() == null ? null : detail.getOverview().metaphor(),
                            List.of(file.get()));
            if (result.isEmpty()) {
                requestService.markFailed(fileId, attempt);
            } else {
                requestService.markDone(detail.getId(), result.get(0), attempt);
            }
        } catch (RuntimeException e) {
            log.warn("파일 {} 설명 요청 실패", fileId, e);
            requestService.markFailed(fileId, attempt);
        }
    }
}
