package com.vibenote.analysis.structure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** WP-5 AC15 scope=all 노드·간선 상한 (순수 함수). */
class StructureScopeTest {

    private static StructureNode node(long id, String path, boolean selected) {
        return new StructureNode(id, path, path, "other", null, null, List.of(), selected);
    }

    private static StructureEdge edge(long from, long to) {
        return new StructureEdge(from, to, EdgeType.IMPORT, 1);
    }

    @Test
    void WP5_AC15_scope_값은_selected_all만_받고_없으면_selected() {
        assertThat(StructureScope.parse(null)).isEqualTo(StructureScope.SELECTED);
        assertThat(StructureScope.parse("")).isEqualTo(StructureScope.SELECTED);
        assertThat(StructureScope.parse("selected")).isEqualTo(StructureScope.SELECTED);
        assertThat(StructureScope.parse("ALL")).isEqualTo(StructureScope.ALL);
        assertThat(StructureScope.parse("every")).isNull();
    }

    @Test
    void WP5_AC15_노드가_상한을_넘으면_선별_이어진_파일_경로순으로_남기고_간선도_거른다() {
        AnalysisStructureResponse full =
                new AnalysisStructureResponse(
                        List.of(
                                node(1, "z/Selected.java", true),
                                node(2, "a/Lonely.java", false),
                                node(3, "y/Linked.java", false),
                                node(4, "b/Other.java", false),
                                node(5, "m/AlsoLinked.java", false)),
                        List.of(edge(1, 3), edge(2, 4), edge(5, 1)),
                        List.of(
                                new UnresolvedLink(
                                        2,
                                        1,
                                        UnresolvedKind.IMPORT,
                                        UnresolvedReason.NOT_SELECTED,
                                        "x"),
                                new UnresolvedLink(
                                        3,
                                        1,
                                        UnresolvedKind.IMPORT,
                                        UnresolvedReason.NOT_SELECTED,
                                        "x")),
                        false,
                        false,
                        List.of(),
                        false);

        AnalysisStructureResponse limited = StructureScope.limit(full, 4, 600);

        // 선별 1, 이어진 5·3, 남은 자리 1개는 경로순 a/Lonely(2)
        assertThat(limited.nodes())
                .extracting(StructureNode::fileId)
                .containsExactly(1L, 2L, 3L, 5L);
        assertThat(limited.nodesTruncated()).isTrue();
        assertThat(limited.edges()).containsExactly(edge(1, 3), edge(5, 1));
        assertThat(limited.unresolved()).extracting(UnresolvedLink::fileId).containsExactly(2L, 3L);
        assertThat(limited.edgesTruncated()).isFalse();
    }

    @Test
    void WP5_AC15_상한_안이면_그대로이고_간선이_상한을_넘으면_자르고_표시한다() {
        AnalysisStructureResponse full =
                new AnalysisStructureResponse(
                        List.of(node(1, "a", true), node(2, "b", false), node(3, "c", false)),
                        List.of(edge(1, 2), edge(1, 3), edge(2, 3)),
                        List.of(),
                        false,
                        false,
                        List.of(),
                        false);

        AnalysisStructureResponse limited = StructureScope.limit(full, 400, 2);

        assertThat(limited.nodes()).hasSize(3);
        assertThat(limited.nodesTruncated()).isFalse();
        assertThat(limited.edges()).containsExactly(edge(1, 2), edge(1, 3));
        assertThat(limited.edgesTruncated()).isTrue();
    }

    @Test
    void WP5_AC15_간선을_자를_때는_양끝_선별_한쪽_선별_나머지_순으로_남기고_원래_순서를_지킨다() {
        AnalysisStructureResponse full =
                new AnalysisStructureResponse(
                        List.of(
                                node(1, "a", true),
                                node(2, "b", true),
                                node(3, "c", false),
                                node(4, "d", false)),
                        List.of(edge(3, 4), edge(4, 1), edge(3, 4), edge(1, 2), edge(2, 3)),
                        List.of(),
                        false,
                        false,
                        List.of(),
                        false);

        AnalysisStructureResponse limited = StructureScope.limit(full, 400, 3);

        // 1→2(양끝 선별), 4→1·2→3(한쪽 선별)이 남고 테스트 파일끼리 3→4는 잘린다. 응답 순서는 분석기 순서 그대로
        assertThat(limited.edges()).containsExactly(edge(4, 1), edge(1, 2), edge(2, 3));
        assertThat(limited.edgesTruncated()).isTrue();
    }

    private static StructureNode node(long id, String path, String layer) {
        return new StructureNode(id, path, path, layer, null, null, List.of(), false);
    }

    private static AnalysisStructureResponse only(List<StructureNode> nodes) {
        return new AnalysisStructureResponse(
                nodes, List.of(), List.of(), false, false, false, List.of(), false);
    }

    @Test
    void AU1_AC8_나머지는_패키지별로_번갈아_남겨_한_패키지만_남지_않는다() {
        List<StructureNode> nodes = new java.util.ArrayList<>();
        for (int i = 0; i < 10; i++) {
            nodes.add(node(i + 1, "src/main/java/com/x/analysis/A" + i + ".java", "other"));
        }
        nodes.add(node(20, "src/main/java/com/x/quiz/Quiz.java", "other"));
        nodes.add(node(21, "src/main/java/com/x/team/Team.java", "other"));
        nodes.add(node(22, "src/main/java/com/x/user/User.java", "other"));

        AnalysisStructureResponse limited = StructureScope.limit(only(nodes), 4, 600);

        assertThat(limited.nodes())
                .extracting(StructureNode::path)
                .containsExactly(
                        "src/main/java/com/x/analysis/A0.java",
                        "src/main/java/com/x/quiz/Quiz.java",
                        "src/main/java/com/x/team/Team.java",
                        "src/main/java/com/x/user/User.java");
    }

    @Test
    void AU1_AC8_층별로도_번갈아_남기고_하위_폴더까지_고르게_고른다() {
        List<StructureNode> nodes =
                List.of(
                        node(1, "be/a/deep/one/X1.java", "service"),
                        node(2, "be/a/deep/one/X2.java", "service"),
                        node(3, "be/a/deep/two/Y1.java", "service"),
                        node(4, "be/b/Z.java", "service"),
                        node(5, "fe/views/V1.vue", "vue"),
                        node(6, "fe/views/V2.vue", "vue"));

        AnalysisStructureResponse limited = StructureScope.limit(only(nodes), 4, 600);

        // service에서 a·b 패키지 하나씩, vue에서 두 개 (층을 번갈아, 층 안에서는 패키지를 번갈아)
        assertThat(limited.nodes())
                .extracting(StructureNode::fileId)
                .containsExactly(1L, 4L, 5L, 6L);
    }
}
