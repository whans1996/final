package com.vibenote.analysis.full;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** AX-1 AC10·AC11: 요약 속 이름·근거 줄의 실존 검사. */
class GroundingCheckerTest {

    private static final String CODE =
            """
            public class TodoService {
                public Todo create(String title) {
                    return repository.save(new Todo(title));
                }
            }
            """;

    @Test
    void AC10_백틱과_symbols의_이름을_모으고_경로와_문장은_건너뛴다() {
        Set<String> names =
                GroundingChecker.names(
                        List.of("TodoService"),
                        "`TodoService.create()`가 `POST /api/todos`를 처리하고 `@Valid`로 검증합니다.");

        assertThat(names).containsExactly("TodoService", "create", "Valid");
    }

    @Test
    void AC10_코드와_인덱스_이름에_없는_이름만_빠진_것이다() {
        Set<String> names = Set.of("TodoService", "create", "GhostRepository", "TodoController");

        List<String> missing = GroundingChecker.missing(names, CODE, Set.of("TodoController"));

        assertThat(missing).containsExactly("GhostRepository");
    }

    @Test
    void AC10_낱말_경계로만_일치한다() {
        assertThat(GroundingChecker.occurs("Todo", CODE)).isTrue();
        assertThat(GroundingChecker.occurs("TodoServ", CODE)).isFalse();
    }

    @Test
    void AC11_줄_범위를_넘거나_그_범위에_심볼이_없으면_버린다() {
        List<String> lines = CODE.lines().toList();

        assertThat(GroundingChecker.validEvidence(lines, 2, 4, "create")).isTrue();
        assertThat(GroundingChecker.validEvidence(lines, 1, 1, null)).isTrue();
        assertThat(GroundingChecker.validEvidence(lines, 4, 40, "create")).isFalse();
        assertThat(GroundingChecker.validEvidence(lines, 3, 4, "create")).isFalse();
        assertThat(GroundingChecker.validEvidence(lines, 0, 2, null)).isFalse();
        assertThat(GroundingChecker.validEvidence(lines, 3, 2, null)).isFalse();
    }

    @Test
    void AC12_목록_밖_태그는_버리고_최대_3개다() {
        assertThat(DigestTags.filter(List.of("API", "할 일", "검증", "테스트", "설정")))
                .containsExactly("API", "검증", "테스트");
        assertThat(DigestTags.filter(List.of("할 일"))).isEmpty();
    }
}
