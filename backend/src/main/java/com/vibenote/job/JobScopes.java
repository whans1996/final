package com.vibenote.job;

import com.vibenote.job.domain.ConceptUnitLink;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 카드 × 능력단위 연결을 직무 능력단위 M(J)별 서로 다른 카드로 모은다 (WP-8 AC12·AC14). */
final class JobScopes {

    private JobScopes() {}

    /** 직무마다 M(J)에 걸린 서로 다른 카드 id. 모든 직무가 키로 있다. */
    static Map<JobRole, Set<Long>> conceptsByRole(
            List<JobDefinition> roles, Collection<ConceptUnitLink> links) {
        Map<JobRole, Set<Long>> out = new EnumMap<>(JobRole.class);
        for (JobDefinition def : roles) {
            Set<Long> ids = new HashSet<>();
            for (ConceptUnitLink link : links) {
                if (def.covers(link.code(), link.subClass())) {
                    ids.add(link.conceptId());
                }
            }
            out.put(def.role(), ids);
        }
        return out;
    }
}
