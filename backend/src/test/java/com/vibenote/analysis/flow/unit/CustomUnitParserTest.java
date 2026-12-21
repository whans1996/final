package com.vibenote.analysis.flow.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.analysis.full.RouteStep;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** FR-1d AC46: {@code custom_unit} 응답 검증 (파일 번호·줄 범위·이름 모양·실존·순서). */
class CustomUnitParserTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final String SERVICE =
            """
            public class TodoService {
                public void add(String title) {
                    todoMapper.insert(title);
                }
            }\
            """;

    private final FlowUnitMapper.CustomFile service =
            new FlowUnitMapper.CustomFile(11L, "src/TodoService.java", "service", SERVICE);
    private final FlowUnitMapper.CustomFile mapper =
            new FlowUnitMapper.CustomFile(12L, "src/TodoMapper.java", "mapper", "void insert();");

    private CustomUnitParser.Draft parse(String json) {
        JsonNode root = JSON.readTree(json);
        return CustomUnitParser.parse(
                root,
                List.of(
                        new CustomUnitParser.Shown(1, service, 4),
                        new CustomUnitParser.Shown(2, mapper, 1)),
                Map.of(11L, SERVICE, 12L, "void insert();"),
                Set.of("TodoService", "TodoMapper"));
    }

    @Test
    void AC46_파일_번호를_ID로_바꾸고_order로_정렬해_1부터_다시_매긴다() {
        CustomUnitParser.Draft d =
                parse(
                        """
                        {"title": "할 일 저장", "oneLine": "할 일을 저장해요",
                         "steps": [
                          {"order": 5, "fileId": 2, "symbol": "insert", "startLine": 1, "endLine": 9,
                           "sentence": "`insert`가 저장해요.", "why": "저장을 떼어 두려고요."},
                          {"order": 2, "fileId": 1, "symbol": "add()", "startLine": 2, "endLine": 4,
                           "sentence": "`add`가 매퍼를 불러요.", "why": "규칙을 모으려고요."}
                         ]}
                        """);

        assertThat(d.title()).isEqualTo("할 일 저장");
        assertThat(d.steps()).extracting(RouteStep::order).containsExactly(1, 2);
        assertThat(d.steps()).extracting(RouteStep::fileId).containsExactly(11L, 12L);
        assertThat(d.steps().get(0).symbol()).isEqualTo("add");
        assertThat(d.steps().get(0).layer()).isEqualTo("service");
        // 보여 준 줄(파일 2는 1줄) 밖은 자른다
        assertThat(d.steps().get(1).startLine()).isEqualTo(1);
        assertThat(d.steps().get(1).endLine()).isEqualTo(1);
        assertThat(d.why()).containsEntry(1, "규칙을 모으려고요.");
        assertThat(d.grounded()).isTrue();
    }

    @Test
    void AC46_범위_밖_파일은_버리고_이상한_이름과_줄은_비우고_없는_이름은_추정이다() {
        CustomUnitParser.Draft d =
                parse(
                        """
                        {"title": "묶음", "oneLine": null,
                         "steps": [
                          {"order": 1, "fileId": 9, "symbol": "x", "startLine": 1, "endLine": 1, "sentence": "s", "why": "w"},
                          {"order": 2, "fileId": 1, "symbol": "이상한 이름", "startLine": 50, "endLine": 60,
                           "sentence": "`deleteAll`이 지워요.", "why": "w"}
                         ]}
                        """);

        assertThat(d.oneLine()).isNull();
        assertThat(d.steps()).hasSize(1);
        RouteStep s = d.steps().get(0);
        assertThat(s.symbol()).isNull();
        assertThat(s.startLine()).isNull();
        assertThat(s.endLine()).isNull();
        assertThat(s.grounded()).isFalse();
        assertThat(d.grounded()).isFalse();
    }

    @Test
    void AC46_이름이_없거나_쓸_단계가_없으면_형식_오류다() {
        assertThatThrownBy(() -> parse("{\"steps\": []}"))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(
                        () ->
                                parse(
                                        "{\"title\": \"t\", \"steps\": [{\"order\": 1, \"fileId\":"
                                                + " 3}]}"))
                .isInstanceOf(InvalidResponseException.class);
    }

    @Test
    void AC46_단계는_8개까지만_남긴다() {
        StringBuilder steps = new StringBuilder();
        for (int i = 1; i <= 10; i++) {
            if (i > 1) {
                steps.append(',');
            }
            steps.append("{\"order\": ").append(i).append(", \"fileId\": 1}");
        }
        CustomUnitParser.Draft d = parse("{\"title\": \"t\", \"steps\": [" + steps + "]}");

        assertThat(d.steps()).hasSize(CustomUnitParser.MAX_STEPS);
    }

    @Test
    void 고른_파일_이름은_확장자를_뺀다() {
        assertThat(FlowUnitCustomGenerator.known(List.of(service, mapper)))
                .containsExactly("TodoService", "TodoMapper");
    }
}
