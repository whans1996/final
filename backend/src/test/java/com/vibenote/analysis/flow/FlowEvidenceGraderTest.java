package com.vibenote.analysis.flow;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.EvidenceGrade;
import com.vibenote.analysis.structure.EdgeType;
import com.vibenote.analysis.structure.StructureEdge;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** WP-5 AC1·AC2 흐름 단계 근거 등급 (docs/specs/WP-5-code-map.md 1.2절 결정 2). */
class FlowEvidenceGraderTest {

    private static FlowStep step(int no, Long fileId, String symbol) {
        return new FlowStep(no, "service", fileId, "F" + fileId + ".java", symbol, "t", "d");
    }

    private static final Map<String, SymbolRange> RANGES =
            Map.of(
                    "101|C.create", new SymbolRange(20, 35),
                    "102|S.create", new SymbolRange(40, 52),
                    "103|M.insert", new SymbolRange(7, 7),
                    "104|X.run", new SymbolRange(3, 9));

    private static SymbolRange range(long fileId, String symbol) {
        return RANGES.get(fileId + "|" + symbol);
    }

    private static final FileLinks LINKS =
            FileLinks.of(
                    List.of(
                            new StructureEdge(101, 102, EdgeType.IMPORT, 18),
                            // 방향 무관: mapper XML → 서비스 쪽이 아니라 서비스 → mapper만 있어도 이어진다
                            new StructureEdge(103, 102, EdgeType.MYBATIS, 1)));

    @Test
    void WP5_AC2_찾아지고_앞_단계와_이어지면_CODE_아니면_AI() {
        List<FlowStep> graded =
                FlowEvidenceGrader.grade(
                        List.of(
                                step(1, 101L, "C.create"),
                                step(2, 102L, "S.create"),
                                step(3, 103L, "M.insert"),
                                step(4, 104L, "X.run"),
                                step(5, 104L, "X.missing"),
                                step(6, null, "Y.run"),
                                step(7, 102L, null)),
                        FlowEvidenceGraderTest::range,
                        LINKS);

        assertThat(graded)
                .extracting(FlowStep::startLine, FlowStep::endLine, FlowStep::grade)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(20, 35, EvidenceGrade.CODE),
                        org.assertj.core.groups.Tuple.tuple(40, 52, EvidenceGrade.CODE),
                        // 방향이 반대인 간선도 이어짐으로 본다
                        org.assertj.core.groups.Tuple.tuple(7, 7, EvidenceGrade.CODE),
                        // 찾았지만 앞 단계(103)와 간선이 없다
                        org.assertj.core.groups.Tuple.tuple(3, 9, EvidenceGrade.AI),
                        // 같은 파일이라 이어지지만 찾지 못했다
                        org.assertj.core.groups.Tuple.tuple(null, null, EvidenceGrade.AI),
                        // fileId가 null이면 찾지 않는다
                        org.assertj.core.groups.Tuple.tuple(null, null, EvidenceGrade.AI),
                        // symbol이 null이면 찾지 않는다
                        org.assertj.core.groups.Tuple.tuple(null, null, EvidenceGrade.AI));
        // 나머지 필드는 그대로
        assertThat(graded.get(1).symbol()).isEqualTo("S.create");
        assertThat(graded.get(1).description()).isEqualTo("d");
    }

    @Test
    void WP5_AC2_같은_파일의_다음_단계는_이어진_것으로_본다() {
        List<FlowStep> graded =
                FlowEvidenceGrader.grade(
                        List.of(step(1, 104L, "X.run"), step(2, 104L, "X.run")),
                        FlowEvidenceGraderTest::range,
                        FileLinks.of(List.of()));

        assertThat(graded).extracting(FlowStep::grade).containsOnly(EvidenceGrade.CODE);
    }

    @Test
    void WP5_AC2_구조를_모르면_이어짐을_확인할_수_없어_두_번째_단계부터_AI() {
        List<FlowStep> graded =
                FlowEvidenceGrader.grade(
                        List.of(step(1, 101L, "C.create"), step(2, 102L, "S.create")),
                        FlowEvidenceGraderTest::range,
                        null);

        assertThat(graded)
                .extracting(FlowStep::startLine, FlowStep::grade)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(20, EvidenceGrade.CODE),
                        org.assertj.core.groups.Tuple.tuple(40, EvidenceGrade.AI));
    }

    @Test
    void WP5_AC2_단계가_없으면_그대로() {
        assertThat(FlowEvidenceGrader.grade(null, FlowEvidenceGraderTest::range, LINKS)).isNull();
        assertThat(FlowEvidenceGrader.grade(List.of(), FlowEvidenceGraderTest::range, LINKS))
                .isEmpty();
    }
}
