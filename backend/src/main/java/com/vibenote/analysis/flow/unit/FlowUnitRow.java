package com.vibenote.analysis.flow.unit;

import java.time.LocalDateTime;
import java.util.List;

/**
 * analysis_flow_units 행 (UX-8a 4절).
 *
 * @param steps 단계 JSON ({@link FlowUnitStep} 목록). 만드는 중인 선택 단원은 고른 파일만 담는다
 * @param source ROUTE(코드가 고른 요청 경로) 또는 CUSTOM(사용자가 고른 코드, FR-1d AC46)
 * @param status PENDING·DONE·FAILED. ROUTE는 늘 DONE
 * @param createdBy 선택 단원을 만든 회원. ROUTE는 null
 */
public record FlowUnitRow(
        long id,
        long analysisId,
        int no,
        String method,
        String path,
        String title,
        String oneLine,
        String steps,
        boolean grounded,
        String promptVersion,
        String model,
        LocalDateTime createdAt,
        String source,
        String status,
        Long createdBy) {

    static final String ROUTE = "ROUTE";
    static final String CUSTOM = "CUSTOM";
    static final String DONE = "DONE";
    static final String PENDING = "PENDING";
    static final String FAILED = "FAILED";

    boolean done() {
        return DONE.equals(status);
    }

    List<FlowUnitStep> stepList() {
        return FlowUnitJson.steps(steps);
    }
}
