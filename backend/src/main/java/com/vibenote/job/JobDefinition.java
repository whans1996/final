package com.vibenote.job;

import java.util.List;

/**
 * 직무 하나의 정의 ({@code job-roles.json} 한 행). 직무 능력단위 M(J) = {@code subClass}의 능력단위 전부(본선) + {@code
 * related}(환승역, 0~3개).
 *
 * @param searchQuery 고용24 채용 검색어 (H5)
 * @param work24JobsCd 고용24 공채속보 직종코드 3자리 중분류 (H5, 1개 이상. 여럿이면 모두 불러 합친다)
 * @param titleKeywords 공채 제목에 이 말이 있으면 앞에 보인다 (#396, 1개 이상. 중분류가 넓어 직무와 먼 공고가 섞이므로 순서만 바꾼다)
 */
public record JobDefinition(
        JobRole role,
        String name,
        String subClass,
        String description,
        List<String> related,
        String searchQuery,
        List<String> work24JobsCd,
        List<String> titleKeywords) {

    public JobDefinition {
        related = List.copyOf(related);
        work24JobsCd = List.copyOf(work24JobsCd);
        titleKeywords = List.copyOf(titleKeywords);
    }

    /** 이 능력단위가 M(J)에 드는가 (본선이거나 환승역). */
    public boolean covers(String code, String unitSubClass) {
        return subClass.equals(unitSubClass) || related.contains(code);
    }

    /** 환승역인가 (다른 세분류에서 붙인 능력단위). */
    public boolean isRelated(String code, String unitSubClass) {
        return !subClass.equals(unitSubClass) && related.contains(code);
    }
}
