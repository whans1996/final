package com.vibenote.analysis.sample;

import com.vibenote.analysis.sample.dto.SampleQuizResponse;
import com.vibenote.analysis.sample.dto.SampleResponse;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 비회원 샘플 체험 (WP-4 AC14·AC15, B3·P1). 설정 {@code app.samples.analysis-ids}의 분석 중 공개·DONE·미삭제·주인
 * ACTIVE인 것만 설정 순서로 준다. 아무것도 저장하지 않고 LLM을 부르지 않는다 (사전 분석 결과만 읽음, 결정 20).
 */
@Service
public class SampleService {

    private final SampleMapper mapper;
    private final SampleFlowFiles flowFiles;
    private final List<Long> sampleIds;

    public SampleService(
            SampleMapper mapper, SampleFlowFiles flowFiles, SampleProperties properties) {
        this.mapper = mapper;
        this.flowFiles = flowFiles;
        this.sampleIds =
                properties.analysisIds().stream().filter(Objects::nonNull).distinct().toList();
    }

    @Transactional(readOnly = true)
    public List<SampleResponse> list() {
        if (sampleIds.isEmpty()) {
            return List.of();
        }
        Map<Long, SampleSummary> found =
                mapper.findSamples(sampleIds).stream()
                        .collect(Collectors.toMap(SampleSummary::analysisId, Function.identity()));
        return sampleIds.stream()
                .map(found::get)
                .filter(Objects::nonNull)
                .map(SampleResponse::from)
                .toList();
    }

    /**
     * 샘플 목록에 없거나 조건 미달·퀴즈 READY 아님이면 404 {@code ANALYSIS_404}. unitId를 주면 그 흐름의 확인 문항을 주고(UX-17
     * AC41), 보여 줄 흐름 문항이 없으면 분석 전체 문항을 준다.
     */
    @Transactional(readOnly = true)
    public SampleQuizResponse quiz(long analysisId, Long unitId) {
        if (!sampleIds.contains(analysisId)) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        List<SampleQuestion> questions =
                unitId == null
                        ? List.of()
                        : mapper.findFlowQuestions(
                                analysisId, unitId, flowFiles.openFileIds(analysisId));
        if (questions.isEmpty()) {
            questions = mapper.findQuizQuestions(analysisId);
        }
        if (questions.isEmpty()) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        return SampleQuizResponse.of(analysisId, questions);
    }
}
