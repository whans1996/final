package com.vibenote.analysis.flow.unit;

import java.time.LocalDateTime;
import java.util.List;

/**
 * analysis_flow_units 행 (UX-8a 4절).
 *
 * @param steps 단계 JSON ({@link FlowUnitStep} 목록)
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
        LocalDateTime createdAt) {

    List<FlowUnitStep> stepList() {
        return FlowUnitJson.steps(steps);
    }
}
