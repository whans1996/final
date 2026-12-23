package com.vibenote.analysis.sample;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * 공식 샘플에서 비주인에게 더 여는 파일 (UX-17 AC42). 남의 공개 분석은 선별 파일만 보이는데(WP-1 AC3), 큰 저장소는 흐름이 지나는 파일이 선별 30개
 * 밖이라 샘플 체험에 흐름이 하나도 보이지 않았다. 그래서 운영자가 {@code app.samples.analysis-ids}로 고른 공개 분석만, 코드가 고른
 * 흐름({@code ROUTE})이 지나는 파일까지 연다. 주인이 고른 단원({@code CUSTOM})과 그 밖의 분석은 전과 같다.
 */
@Component
public class SampleFlowFiles {

    private final SampleMapper mapper;
    private final Set<Long> sampleIds;

    public SampleFlowFiles(SampleMapper mapper, SampleProperties properties) {
        this.mapper = mapper;
        this.sampleIds = new HashSet<>(properties.analysisIds());
        this.sampleIds.removeIf(Objects::isNull);
    }

    /** 선별 여부와 상관없이 비주인에게 여는 파일 ID. 공식 샘플이 아니거나 공개 조건 미달이면 빈 집합이다. */
    public Set<Long> openFileIds(long analysisId) {
        if (!sampleIds.contains(analysisId)) {
            return Set.of();
        }
        List<Long> ids = mapper.findFlowFileIds(analysisId);
        return new HashSet<>(ids);
    }
}
