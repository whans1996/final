package com.vibenote.analysis.full;

import com.vibenote.analysis.AnalysisDeletedEvent;
import com.vibenote.analysis.flow.unit.FlowUnitMapper;
import com.vibenote.analysis.selfexplain.FileSelfExplanationMapper;
import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 분석 삭제·회원 탈퇴 때 AX-1 파생 데이터를 정리한다 (PR 리뷰, spec 4절). 분석은 soft delete라 V69의 ON DELETE CASCADE가 돌지
 * 않는다. 삭제 트랜잭션 안에서 처리된다.
 *
 * <ul>
 *   <li>진행 중인 전체 실행은 FAILED로 바꿔 작업의 다음 진행 저장이 0행이 되어 멈추게 한다
 *   <li>모듈·층 요약과 요청 경로를 지운다. 흐름 단원(UX-8a)은 단계만 비운다 (행을 지우면 흐름 문항 풀이 기록이 CASCADE로 사라진다)
 *   <li>지운 파일들의 요약 캐시(file_digests) 중 더 쓰는 파일이 없는 것을 지운다 (file_blobs 정리와 같은 방식)
 *   <li>파일 단위 내 말로 설명은 글·결과만 지우고 행은 하루 한도를 세려고 남긴다 (V70)
 * </ul>
 */
@Component
class FullRunCleanup {

    private final FullRunMapper mapper;
    private final FileSelfExplanationMapper selfExplanations;
    private final FlowUnitMapper flowUnits;
    private final Clock clock;

    FullRunCleanup(
            FullRunMapper mapper,
            FileSelfExplanationMapper selfExplanations,
            FlowUnitMapper flowUnits,
            Clock clock) {
        this.mapper = mapper;
        this.selfExplanations = selfExplanations;
        this.flowUnits = flowUnits;
        this.clock = clock;
    }

    @EventListener
    public void onAnalysisDeleted(AnalysisDeletedEvent event) {
        long id = event.analysisId();
        LocalDateTime now = LocalDateTime.now(clock);
        mapper.cancelRun(id, ErrorCode.ANALYSIS_404.name(), now);
        mapper.deleteModules(id);
        mapper.deleteRoutes(id);
        flowUnits.clearUnits(id);
        if (!event.contentHashes().isEmpty()) {
            mapper.deleteOrphanDigests(event.contentHashes());
        }
        selfExplanations.softDeleteByAnalysis(id, now);
    }
}
