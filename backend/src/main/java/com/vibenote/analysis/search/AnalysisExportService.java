package com.vibenote.analysis.search;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.concept.AnalysisConceptItem;
import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.dto.AnalysisDetailResponse;
import com.vibenote.analysis.dto.AnalysisFileSummaryResponse;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.flow.FlowResponse;
import com.vibenote.analysis.flow.FlowScenario;
import com.vibenote.analysis.flow.FlowService;
import com.vibenote.analysis.flow.FlowStep;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 분석 하나를 Markdown 글로 내보낸다 (docs/specs/WP-11-qa-search.md K3 AC15). 주인의 DONE 분석만. 화면이 쓰는 조회
 * 서비스(상세·선정 파일·흐름·개념)를 그대로 불러 같은 내용을 글로 옮긴다.
 */
@Service
public class AnalysisExportService {

    private final AnalysisService analysisService;
    private final FlowService flowService;
    private final AnalysisConceptService conceptService;

    public AnalysisExportService(
            AnalysisService analysisService,
            FlowService flowService,
            AnalysisConceptService conceptService) {
        this.analysisService = analysisService;
        this.flowService = flowService;
        this.conceptService = conceptService;
    }

    @Transactional(readOnly = true)
    public AnalysisExport export(long userId, long analysisId) {
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_031);
        }
        AnalysisViewer viewer = AnalysisViewer.member(userId);
        AnalysisDetailResponse detail = analysisService.getDetail(viewer, analysisId);
        List<AnalysisFileSummaryResponse> files =
                analysisService.listFiles(viewer, analysisId, true);
        List<FlowResponse> flows = flowService.list(viewer, analysisId);
        List<AnalysisConceptItem> concepts = conceptService.getConcepts(viewer, analysisId).items();

        String name = displayName(detail);
        Integer version = detail.version() == null ? null : detail.version().number();
        StringBuilder md = new StringBuilder();
        md.append("# ").append(name);
        if (version != null) md.append(" (v").append(version).append(')');
        md.append("\n\n- ");
        if (detail.sourceUrl() != null) md.append("저장소: ").append(detail.sourceUrl()).append(" · ");
        md.append("수준: ").append(levelLabel(detail.level()));
        if (detail.createdAt() != null) {
            md.append(" · 만든 날: ").append(detail.createdAt().toLocalDate());
        }
        md.append("\n\n## 개요\n\n");
        AnalysisOverview overview = detail.overview();
        if (overview != null && overview.summary() != null) {
            md.append(overview.summary().strip()).append("\n");
            if (overview.techStack() != null && !overview.techStack().isEmpty()) {
                md.append("\n기술 스택: ").append(String.join(", ", overview.techStack())).append('\n');
            }
        } else {
            md.append("(개요 없음)\n");
        }

        md.append("\n## 파일 설명\n");
        for (AnalysisFileSummaryResponse file : files) {
            md.append("\n### ").append(file.path()).append('\n');
            if (file.role() != null) md.append("\n- 역할: ").append(file.role().strip()).append('\n');
            if (file.summary() != null) md.append('\n').append(file.summary().strip()).append('\n');
        }

        md.append("\n## 실행 흐름\n");
        for (FlowResponse flow : flows) {
            if (flow.steps() == null || flow.steps().isEmpty()) continue;
            md.append("\n### ")
                    .append(flow.method())
                    .append(' ')
                    .append(flow.path())
                    .append(flow.scenario() == FlowScenario.FAILURE ? " (실패 경로)" : " (정상)")
                    .append("\n\n");
            for (FlowStep step : flow.steps()) {
                md.append(step.no()).append(". ");
                if (step.symbol() != null) md.append('`').append(step.symbol()).append("` — ");
                md.append(step.title() == null ? "" : step.title().strip());
                if (step.path() != null) md.append(" (").append(step.path()).append(')');
                md.append('\n');
            }
        }

        md.append("\n## 개념 카드\n\n");
        Set<String> names = new LinkedHashSet<>();
        for (AnalysisConceptItem item : concepts) {
            names.add(item.concept().name());
        }
        if (names.isEmpty()) md.append("(연결된 카드 없음)\n");
        names.forEach(n -> md.append("- ").append(n).append('\n'));

        return new AnalysisExport(filename(name, version), md.toString());
    }

    private static String displayName(AnalysisDetailResponse detail) {
        if (detail.title() != null && !detail.title().isBlank()) return detail.title().strip();
        if (detail.projectName() != null && !detail.projectName().isBlank()) {
            return detail.projectName().strip();
        }
        return "분석-" + detail.id();
    }

    /** 파일 이름에 못 쓰는 글자(경로 구분자·예약 문자·제어 문자·공백)는 {@code _}로 바꾼다. */
    public static String filename(String name, Integer version) {
        String safe = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}\\s]+", "_");
        if (safe.length() > 80) safe = safe.substring(0, 80);
        return safe + (version == null ? "" : "-v" + version) + ".md";
    }

    private static String levelLabel(Level level) {
        if (level == null) return "-";
        return switch (level) {
            case BEGINNER -> "입문";
            case JUNIOR -> "주니어";
            case SENIOR -> "숙련";
        };
    }
}
