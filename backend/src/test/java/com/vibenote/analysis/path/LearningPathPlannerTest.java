package com.vibenote.analysis.path;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.path.LearningPathPlanner.Node;
import com.vibenote.analysis.path.LearningPathPlanner.Placed;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** UC-8 L2 학습 경로 순서 (AC1·AC4). */
class LearningPathPlannerTest {

    private static Node code(long id, int difficulty, String name) {
        return new Node(id, difficulty, false, name);
    }

    private static Node prereq(long id, int difficulty, String name) {
        return new Node(id, difficulty, true, name);
    }

    @Test
    void AC1_선수_관계로_정렬하고_같은_단계는_난이도_선수_먼저_이름_순이다() {
        Node a = code(1, 1, "A 주니어");
        Node b = code(2, 0, "B 입문");
        Node c = prereq(3, 0, "C 선수");

        List<Placed> path = LearningPathPlanner.plan(List.of(a, b, c), Map.of(1L, List.of(3L)));

        assertThat(path).extracting(p -> p.node().id()).containsExactly(3L, 2L, 1L);
        assertThat(path).extracting(Placed::stage).containsExactly(1, 1, 2);
        assertThat(path).extracting(Placed::order).containsExactly(1, 2, 3);
        assertThat(path.get(2).prerequisiteIds()).containsExactly(3L);
        assertThat(path.get(0).prerequisiteIds()).isEmpty();
    }

    @Test
    void AC1_단계는_선수_단계의_최댓값_더하기_1이고_대상_밖_선수와_자기_자신은_무시한다() {
        Node x = code(1, 0, "X");
        Node y = code(2, 0, "Y");
        Node z = code(3, 2, "Z");

        List<Placed> path =
                LearningPathPlanner.plan(
                        List.of(z, y, x), Map.of(2L, List.of(1L, 99L), 3L, List.of(1L, 2L, 3L)));

        assertThat(path).extracting(p -> p.node().id()).containsExactly(1L, 2L, 3L);
        assertThat(path).extracting(Placed::stage).containsExactly(1, 2, 3);
        assertThat(path.get(1).prerequisiteIds()).containsExactly(1L);
    }

    @Test
    void AC4_순환이_있어도_모든_카드가_한_번씩_나온다() {
        Node c = code(1, 0, "C");
        Node d = code(2, 0, "D");
        Node e = code(3, 1, "E");

        List<Placed> path =
                LearningPathPlanner.plan(
                        List.of(c, d, e),
                        Map.of(1L, List.of(2L), 2L, List.of(1L), 3L, List.of(2L)));

        assertThat(path).extracting(p -> p.node().id()).containsExactlyInAnyOrder(1L, 2L, 3L);
        assertThat(path).extracting(p -> p.node().id()).doesNotHaveDuplicates();
        assertThat(path.get(path.size() - 1).node().id()).isEqualTo(3L);
    }

    @Test
    void AC4_비었으면_빈_경로다() {
        assertThat(LearningPathPlanner.plan(List.of(), Map.of())).isEmpty();
    }

    @Test
    void AC4_순환에_막혀_있을_뿐인_카드는_고리가_풀린_뒤에_놓인다() {
        // C ↔ D 고리, A(입문, 이름이 가장 앞)는 D가 선수라 고리 밖이다
        Node a = new Node(1, 0, true, "A");
        Node c = new Node(2, 0, false, "C");
        Node d = new Node(3, 0, false, "D");
        List<LearningPathPlanner.Placed> placed =
                LearningPathPlanner.plan(
                        List.of(a, c, d),
                        Map.of(2L, List.of(3L), 3L, List.of(2L), 1L, List.of(3L)));

        assertThat(placed).extracting(p -> p.node().id()).containsExactly(2L, 3L, 1L);
        assertThat(placed).extracting(LearningPathPlanner.Placed::stage).containsExactly(1, 2, 3);
    }
}
