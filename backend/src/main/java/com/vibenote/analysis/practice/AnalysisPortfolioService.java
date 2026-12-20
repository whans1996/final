package com.vibenote.analysis.practice;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.domain.Analysis;
import com.vibenote.analysis.dto.AnalysisDetailResponse;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.practice.PracticeMapper.AnsweredQuestion;
import com.vibenote.analysis.search.AnalysisExport;
import com.vibenote.analysis.search.AnalysisExportService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UX-7 AC90 분석 하나를 포트폴리오 Markdown으로 내보낸다: 프로젝트 요약·기술 스택·한 장 그림(Mermaid, 개요의 레이어 순서)·증명된 역량(이 분석에 붙은
 * 공개 개념)·내가 답한 면접 질문. 주인의 DONE 분석만 되고 LLM을 부르지 않는다. 소개 자료(I-2 {@code /portfolio})가 없어도 된다.
 */
@Service
public class AnalysisPortfolioService {

    /** Mermaid 노드 이름에 붙이는 역할 글 상한 */
    static final int ROLE_LABEL_MAX = 24;

    private static final Map<String, String> LAYER_LABELS =
            Map.of(
                    "controller", "Controller",
                    "service", "Service",
                    "mapper", "Mapper",
                    "vue", "Vue 화면",
                    "js", "JS",
                    "config", "설정",
                    "domain", "도메인",
                    "other", "기타");

    private final AnalysisService analysisService;
    private final PracticeMapper mapper;

    public AnalysisPortfolioService(AnalysisService analysisService, PracticeMapper mapper) {
        this.analysisService = analysisService;
        this.mapper = mapper;
    }

    /** 내 미삭제 분석이 아니면 ANALYSIS_404, DONE이 아니면 ANALYSIS_031. */
    @Transactional(readOnly = true)
    public AnalysisExport portfolio(long userId, long analysisId) {
        Analysis analysis =
                analysisService
                        .findOwned(userId, analysisId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (analysis.getStatus() != AnalysisStatus.DONE) {
            throw new BusinessException(ErrorCode.ANALYSIS_031);
        }
        AnalysisDetailResponse detail =
                analysisService.getDetail(AnalysisViewer.member(userId), analysisId);
        String name = displayName(detail);
        Integer version = detail.version() == null ? null : detail.version().number();
        String markdown =
                render(
                        name,
                        version,
                        detail.sourceUrl(),
                        detail.overview(),
                        mapper.findConceptNames(analysisId),
                        mapper.findAnsweredQuestions(analysisId, userId));
        return new AnalysisExport(
                AnalysisExportService.filename(name + "-포트폴리오", version), markdown);
    }

    static String render(
            String name,
            Integer version,
            String sourceUrl,
            AnalysisOverview overview,
            List<String> concepts,
            List<AnsweredQuestion> answered) {
        StringBuilder md = new StringBuilder();
        md.append("# ").append(oneLine(name));
        if (version != null) md.append(" (v").append(version).append(')');
        md.append("\n\n");
        if (sourceUrl != null && !sourceUrl.isBlank()) {
            md.append("- 저장소: ").append(oneLine(sourceUrl)).append("\n\n");
        }

        md.append("## 프로젝트 요약\n\n");
        String summary = overview == null ? null : overview.summary();
        md.append(summary == null || summary.isBlank() ? "(요약 없음)" : summary.strip()).append('\n');

        md.append("\n## 기술 스택\n\n");
        List<String> stack = overview == null ? null : overview.techStack();
        if (stack == null || stack.isEmpty()) {
            md.append("(기술 스택 없음)\n");
        } else {
            stack.forEach(s -> md.append("- ").append(oneLine(s)).append('\n'));
        }

        md.append("\n## 한 장 그림\n\n");
        String diagram = mermaid(overview == null ? null : overview.layers());
        if (diagram == null) {
            md.append("(구조 정보 없음)\n");
        } else {
            md.append("```mermaid\n").append(diagram).append("```\n");
        }

        md.append("\n## 증명된 역량\n\n");
        Set<String> names = new LinkedHashSet<>(concepts);
        if (names.isEmpty()) {
            md.append("(연결된 개념 없음)\n");
        } else {
            md.append("이 프로젝트 코드에서 근거를 찾은 개념이에요.\n\n");
            names.forEach(n -> md.append("- ").append(oneLine(n)).append('\n'));
        }

        md.append("\n## 내가 답한 면접 질문\n");
        if (answered.isEmpty()) {
            md.append("\n(아직 답한 질문 없음)\n");
        }
        for (AnsweredQuestion q : answered) {
            md.append("\n### Q").append(q.no()).append(". ").append(oneLine(q.question()));
            md.append("\n\n");
            for (String line : q.answer().strip().split("\\R", -1)) {
                md.append(line.isBlank() ? ">" : "> " + line.stripTrailing()).append('\n');
            }
        }

        md.append("\n---\n\n왜이코드(WayCode)에서 내보낸 포트폴리오예요.\n");
        return md.toString();
    }

    /** 레이어를 개요 순서대로 잇는 {@code flowchart LR}. 레이어가 없으면 null */
    static String mermaid(List<AnalysisOverview.LayerRole> layers) {
        if (layers == null || layers.isEmpty()) return null;
        List<String> nodes = new ArrayList<>();
        StringBuilder out = new StringBuilder("flowchart LR\n");
        for (int i = 0; i < layers.size(); i++) {
            AnalysisOverview.LayerRole layer = layers.get(i);
            String id = "L" + (i + 1);
            String label = LAYER_LABELS.getOrDefault(layer.layer(), layer.layer());
            String role = layer.role() == null ? "" : oneLine(layer.role());
            if (role.length() > ROLE_LABEL_MAX) role = role.substring(0, ROLE_LABEL_MAX) + "…";
            String text = role.isEmpty() ? label : label + "<br/>" + role;
            out.append("    ").append(id).append("[\"").append(mermaidText(text)).append("\"]\n");
            nodes.add(id);
        }
        if (nodes.size() > 1) out.append("    ").append(String.join(" --> ", nodes)).append('\n');
        return out.toString();
    }

    /** Mermaid 따옴표 라벨 안에서 깨지는 글자(따옴표·백틱)를 바꾼다. {@code <br/>}는 줄바꿈으로 쓰려고 남긴다 */
    private static String mermaidText(String text) {
        return text.replace("\"", "'").replace("`", "'");
    }

    private static String oneLine(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").strip();
    }

    private static String displayName(AnalysisDetailResponse detail) {
        if (detail.title() != null && !detail.title().isBlank()) return detail.title().strip();
        if (detail.projectName() != null && !detail.projectName().isBlank()) {
            return detail.projectName().strip();
        }
        return "분석-" + detail.id();
    }
}
