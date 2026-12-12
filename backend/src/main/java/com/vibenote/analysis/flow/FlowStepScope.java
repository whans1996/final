package com.vibenote.analysis.flow;

import com.vibenote.analysis.domain.AnalysisFile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 보는 사람에 따라 흐름 단계의 파일 정보를 맞춘다 (#468, 결정 D13). 흐름 입력에는 선별 밖 controller·service·mapper 원문도 들어가므로
 * (F-26b AC9) 단계가 선별 밖 파일을 가리킬 수 있다.
 *
 * <ul>
 *   <li>주인: 만들 때 fileId가 붙지 않은 단계(선별 밖 파일)도 경로가 분석 파일과 같으면 fileId·layer를 붙인다. 코드 지도·파일 상세에서 열 수 있다
 *       (F-28b부터 주인은 인덱스 전체를 연다)
 *   <li>남(공개·비밀 링크·비회원): 지금 선별 파일이 아닌 단계는 경로·symbol·fileId·layer를 지운다. 단계 이름·설명은 그대로 둔다. 줄 범위는
 *       fileId가 없으면 붙지 않는다. 만들 때 fileId가 없던 단계도 경로가 지금 선별 파일이면 보이고 fileId·layer를 붙인다 (흐름을 만든 뒤 주인이
 *       선별에 더한 파일, PR #479 Codex)
 * </ul>
 *
 * <p>저장된 steps JSON은 바꾸지 않는다.
 */
public final class FlowStepScope {

    private FlowStepScope() {}

    /**
     * @param files 분석 파일 전체의 id·path·layer·selected (원문 없음)
     */
    public static List<FlowStep> apply(
            List<FlowStep> steps, boolean owner, List<AnalysisFile> files) {
        if (steps == null || steps.isEmpty()) {
            return steps;
        }
        Map<String, AnalysisFile> byPath = new HashMap<>();
        Set<Long> selected = new HashSet<>();
        for (AnalysisFile f : files) {
            byPath.putIfAbsent(f.getPath(), f);
            if (f.isSelected() && f.getId() != null) {
                selected.add(f.getId());
            }
        }
        List<FlowStep> out = new ArrayList<>(steps.size());
        for (FlowStep s : steps) {
            // 만들 때 fileId가 붙지 않은 단계(그때 선별 밖)는 경로로 지금 파일을 찾는다
            AnalysisFile byStepPath =
                    s.fileId() == null && s.path() != null ? byPath.get(s.path()) : null;
            if (owner) {
                out.add(
                        byStepPath == null
                                ? s
                                : withFile(s, byStepPath.getId(), byStepPath.getLayer()));
            } else if (s.fileId() != null) {
                out.add(selected.contains(s.fileId()) ? s : hidden(s));
            } else if (byStepPath != null && selected.contains(byStepPath.getId())) {
                out.add(withFile(s, byStepPath.getId(), byStepPath.getLayer()));
            } else {
                out.add(hidden(s));
            }
        }
        return out;
    }

    private static FlowStep withFile(FlowStep s, Long fileId, String layer) {
        return new FlowStep(
                s.no(),
                layer,
                fileId,
                s.path(),
                s.symbol(),
                s.title(),
                s.description(),
                s.startLine(),
                s.endLine(),
                s.grade());
    }

    private static FlowStep hidden(FlowStep s) {
        return new FlowStep(
                s.no(), null, null, null, null, s.title(), s.description(), null, null, null);
    }
}
