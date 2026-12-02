package com.vibenote.team;

import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석 주인의 담당 폴더 (T-1b AC1). 면접 질문 생성이 "내가 안 만든 부분"을 고를 때 쓴다. 같은 주소를 여러 팀이 등록했으면 합치고(팀 프로젝트 id 오름차순 →
 * 고른 순서), 겹치는 경로는 처음 것만 남긴다. 다른 도메인은 팀 SQL을 복사하지 않고 이 컴포넌트를 부른다.
 */
@Component
public class TeamOwnershipReader {

    private final TeamProjectMapper mapper;

    public TeamOwnershipReader(TeamProjectMapper mapper) {
        this.mapper = mapper;
    }

    /** 프로젝트가 없는 분석(ZIP), 같은 주소의 팀 프로젝트가 없거나 담당을 고르지 않았으면 빈 목록. */
    @Transactional(readOnly = true)
    public List<String> findOwnedPaths(long analysisId) {
        return List.copyOf(new LinkedHashSet<>(mapper.findOwnedPathsForAnalysis(analysisId)));
    }
}
