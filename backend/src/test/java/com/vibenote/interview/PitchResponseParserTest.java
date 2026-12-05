package com.vibenote.interview;

import static com.vibenote.interview.InterviewPromptsTest.PROPS;
import static com.vibenote.interview.InterviewPromptsTest.file;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** I-2 AC3·AC4 — 소개 자료 응답 검증·정리 (5.3절). */
class PitchResponseParserTest {

    static final JsonMapper JSON = JsonMapper.builder().build();
    static final PitchProperties PITCH = new PitchProperties(2, 2, 6, 3);

    /** 파일 1(5줄)·파일 2(3줄)에 코드를 넣고 개념 7·9를 넣은 입력. */
    static InterviewPrompts.Input base() {
        return InterviewPrompts.input(
                null,
                List.of(
                        file(101, "src/A.java", "controller", 90, "a\nb\nc\nd\ne"),
                        file(102, "src/B.java", "service", 80, "a\nb\nc")),
                List.of(
                        new LinkedConcept(7, "MyBatis", "PUBLISHED", null),
                        new LinkedConcept(9, "JWT", "DRAFT", null)),
                PROPS);
    }

    static Map<String, Object> choice(String name) {
        Map<String, Object> c = new HashMap<>();
        c.put("name", name);
        c.put("role", name + "의 역할입니다.");
        c.put("alternatives", List.of("대안 A"));
        c.put("tradeoff", name + "로 포기한 것입니다.");
        c.put("evidence", List.of(ev(1, "L1-L2")));
        c.put("conceptIds", List.of(7));
        return c;
    }

    static Map<String, Object> ev(Object fileNo, String lines) {
        Map<String, Object> e = new HashMap<>();
        e.put("fileNo", fileNo);
        e.put("lines", lines);
        return e;
    }

    static Map<String, Object> response(List<Map<String, Object>> choices) {
        Map<String, Object> root = new HashMap<>();
        root.put("shortScript", "  30초 소개입니다.  ");
        root.put("longScript", "2분 소개입니다.");
        root.put("techChoices", choices);
        return root;
    }

    static PitchContent parse(Map<String, Object> root) {
        JsonNode tree = JSON.valueToTree(root);
        return PitchResponseParser.parse(tree, base(), PITCH);
    }

    @Test
    void AC3_스크립트는_공백을_지우고_400자_1500자에서_자른다() {
        Map<String, Object> root = response(List.of(choice("MyBatis"), choice("JWT")));
        PitchContent ok = parse(root);
        assertThat(ok.shortScript()).isEqualTo("30초 소개입니다.");
        assertThat(ok.longScript()).isEqualTo("2분 소개입니다.");

        root.put("shortScript", "가".repeat(450));
        root.put("longScript", "나".repeat(1600));
        PitchContent cut = parse(root);
        assertThat(cut.shortScript()).hasSize(400);
        assertThat(cut.longScript()).hasSize(1500);
    }

    @Test
    void AC3_항목_필드를_자르고_대안은_빈_것을_빼고_3개_근거는_검증해_fileId로_바꾼다() {
        Map<String, Object> c = choice("MyBatis");
        c.put("name", "M".repeat(80));
        c.put("role", "r".repeat(350));
        c.put("tradeoff", "t".repeat(350));
        c.put("alternatives", List.of("", "JPA", "  ", "JDBC", "x".repeat(120), "넷째"));
        c.put(
                "evidence",
                List.of(
                        ev(1, "L1-L5"),
                        ev(1, "L4-L6"), // 넣은 줄(5) 넘음
                        ev(3, "L1"), // 코드 없는 파일
                        ev(2, "L2"),
                        ev("1", "L1"), // 번호가 문자열
                        ev(1, "12-30"), // 형식 틀림
                        ev(2, "L3-L1"), // 거꾸로
                        ev(1, "L3"),
                        ev(2, "L1")));
        c.put("conceptIds", List.of(9, 7, 7, 100, 9));

        TechChoice t = parse(response(List.of(c, choice("JWT")))).techChoices().get(0);

        assertThat(t.name()).hasSize(60);
        assertThat(t.role()).hasSize(300);
        assertThat(t.tradeoff()).hasSize(300);
        assertThat(t.alternatives()).containsExactly("JPA", "JDBC", "x".repeat(100));
        assertThat(t.evidence())
                .containsExactly(
                        new InterviewEvidence(101, "src/A.java", 1, 5),
                        new InterviewEvidence(102, "src/B.java", 2, 2),
                        new InterviewEvidence(101, "src/A.java", 3, 3));
        assertThat(t.conceptIds()).containsExactly(9L, 7L);
    }

    @Test
    void AC3_이름_역할_포기한_것이_비었거나_근거가_0개인_항목과_같은_이름은_버린다() {
        Map<String, Object> noName = choice("이름 없음");
        noName.put("name", "  ");
        Map<String, Object> noRole = choice("역할 없음");
        noRole.remove("role");
        Map<String, Object> noTradeoff = choice("포기 없음");
        noTradeoff.put("tradeoff", 3);
        Map<String, Object> noEvidence = choice("근거 없음");
        noEvidence.put("evidence", List.of(ev(5, "L1")));
        Map<String, Object> dup = choice(" mybatis ");
        Map<String, Object> noAlt = choice("JWT");
        noAlt.remove("alternatives");
        noAlt.remove("conceptIds");

        List<TechChoice> result =
                parse(
                                response(
                                        List.of(
                                                choice("MyBatis"),
                                                noName,
                                                noRole,
                                                noTradeoff,
                                                noEvidence,
                                                dup,
                                                noAlt)))
                        .techChoices();

        assertThat(result).extracting(TechChoice::name).containsExactly("MyBatis", "JWT");
        assertThat(result.get(1).alternatives()).isEmpty();
        assertThat(result.get(1).conceptIds()).isEmpty();
    }

    @Test
    void AC3_남은_항목은_앞에서_6개까지다() {
        List<Map<String, Object>> choices = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            choices.add(choice("기술" + i));
        }

        assertThat(parse(response(choices)).techChoices())
                .extracting(TechChoice::name)
                .containsExactly("기술1", "기술2", "기술3", "기술4", "기술5", "기술6");
    }

    @Test
    void AC4_스크립트가_없거나_비었거나_남은_항목이_2개_미만이면_형식_오류다() {
        Map<String, Object> noShort = response(List.of(choice("A"), choice("B")));
        noShort.remove("shortScript");
        Map<String, Object> blankLong = response(List.of(choice("A"), choice("B")));
        blankLong.put("longScript", "   ");
        Map<String, Object> oneLeft = response(List.of(choice("A"), choice("a")));
        Map<String, Object> noArray = response(List.of());
        noArray.put("techChoices", "없음");

        assertThatThrownBy(() -> parse(noShort)).isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> parse(blankLong)).isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> parse(oneLeft)).isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(() -> parse(noArray)).isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(
                        () -> PitchResponseParser.parse(JSON.valueToTree(List.of()), base(), PITCH))
                .isInstanceOf(InvalidResponseException.class);
    }
}
