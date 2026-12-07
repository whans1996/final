package com.vibenote.coverletter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.coverletter.CoverLetterResult.Sentence;
import com.vibenote.interview.InterviewPrompts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** WP-9 AC11·AC12·AC14·AC15·AC30 (라벨 규칙·형식 오류·과장 경고·빠진 강점·소재). */
class CoverLetterResponseParserTest {

    static final JsonMapper JSON = JsonMapper.builder().build();

    /** 파일 1(frontend, 30줄)·2(backend/team, 10줄)는 코드를 넣었고, 3은 목록에만 있다. */
    static final List<AnalysisFile> FILES =
            List.of(
                    file(101, "frontend/src/Board.vue"),
                    file(102, "backend/team/TeamService.java"),
                    file(103, "backend/other/X.java"));

    static final InterviewPrompts.Input PERSONAL =
            new InterviewPrompts.Input("", "", "", "", FILES, Map.of(1, 30, 2, 10), Set.of(7L, 8L));

    static final InterviewPrompts.Input TEAM =
            new InterviewPrompts.Input(
                    "",
                    "",
                    "",
                    "",
                    FILES,
                    Map.of(1, 30, 2, 10),
                    Set.of(7L, 8L),
                    "담당 폴더:\n- backend/team",
                    Set.of(1),
                    List.of("backend/team"));

    static AnalysisFile file(long id, String path) {
        AnalysisFile f = new AnalysisFile();
        f.setId(id);
        f.setPath(path);
        f.setLayer("x");
        return f;
    }

    static Map<String, Object> ev(Object fileNo, String lines) {
        return Map.of("fileNo", fileNo, "lines", lines);
    }

    static Map<String, Object> s(
            int no, String kind, String support, boolean firstPerson, List<?> evidence) {
        Map<String, Object> m = new HashMap<>();
        m.put("no", no);
        m.put("claim", "주장 " + no);
        m.put("kind", kind);
        m.put("support", support);
        m.put("firstPerson", firstPerson);
        m.put("evidence", evidence);
        m.put("conceptIds", List.of(7, 99));
        return m;
    }

    static List<Map<String, Object>> questions(int n) {
        List<Map<String, Object>> qs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            qs.add(Map.of("sentenceNo", 1, "question", "질문 " + i, "intent", "의도"));
        }
        return qs;
    }

    static JsonNode root(List<?> sentences, List<?> questions, List<?> strengths) {
        return JSON.valueToTree(
                Map.of(
                        "sentences", sentences,
                        "questions", questions,
                        "missingStrengths", strengths));
    }

    @Test
    void AC11_라벨은_서버가_정하고_근거_검증에_실패하면_NOT_FOUND다() {
        CoverLetterResult result =
                CoverLetterResponseParser.parseCheck(
                        root(
                                List.of(
                                        s(1, "CODE", "FULL", true, List.of(ev(1, "L1-L5"))),
                                        s(2, "code", "partial", true, List.of(ev(2, "L2"))),
                                        s(
                                                3,
                                                "CODE",
                                                "FULL",
                                                true,
                                                List.of(ev(3, "L1"), ev(1, "L31-L40"))),
                                        s(4, "NOT_CODE", "FULL", true, List.of(ev(1, "L1"))),
                                        s(5, "CODE", "NONE", true, List.of(ev(1, "L1")))),
                                questions(3),
                                List.of()),
                        PERSONAL,
                        5);

        List<Sentence> ss = result.sentences();
        assertThat(ss)
                .extracting(Sentence::label)
                .containsExactly(
                        CoverLetterLabel.CONFIRMED,
                        CoverLetterLabel.PARTIAL,
                        CoverLetterLabel.NOT_FOUND,
                        CoverLetterLabel.NOT_CODE,
                        CoverLetterLabel.NOT_FOUND);
        assertThat(ss.get(0).evidence().get(0).path()).isEqualTo("frontend/src/Board.vue");
        assertThat(ss.get(0).evidence().get(0).startLine()).isEqualTo(1);
        assertThat(ss.get(0).evidence().get(0).endLine()).isEqualTo(5);
        assertThat(ss.get(0).conceptIds()).containsExactly(7L);
        assertThat(ss.get(2).evidence()).isEmpty();
        assertThat(ss.get(3).evidence()).isEmpty();
        assertThat(ss.get(4).evidence()).isEmpty();
        assertThat(ss).allMatch(x -> x.warning() == null);
    }

    @Test
    void AC12_문장_번호가_빠지거나_겹치거나_claim이_틀리면_형식_오류다() {
        List<?> qs = questions(3);
        List<?> ok = List.of(ev(1, "L1"));
        assertThatThrownBy(
                        () ->
                                CoverLetterResponseParser.parseCheck(
                                        root(
                                                List.of(s(1, "CODE", "FULL", true, ok)),
                                                qs,
                                                List.of()),
                                        PERSONAL,
                                        2))
                .isInstanceOf(InvalidResponseException.class);
        assertThatThrownBy(
                        () ->
                                CoverLetterResponseParser.parseCheck(
                                        root(
                                                List.of(
                                                        s(1, "CODE", "FULL", true, ok),
                                                        s(1, "CODE", "FULL", true, ok)),
                                                qs,
                                                List.of()),
                                        PERSONAL,
                                        2))
                .isInstanceOf(InvalidResponseException.class);
        Map<String, Object> longClaim = s(1, "CODE", "FULL", true, ok);
        longClaim.put("claim", "가".repeat(41));
        assertThatThrownBy(
                        () ->
                                CoverLetterResponseParser.parseCheck(
                                        root(List.of(longClaim), qs, List.of()), PERSONAL, 1))
                .isInstanceOf(InvalidResponseException.class);
        Map<String, Object> blankClaim = s(1, "CODE", "FULL", true, ok);
        blankClaim.put("claim", "  ");
        assertThatThrownBy(
                        () ->
                                CoverLetterResponseParser.parseCheck(
                                        root(List.of(blankClaim), qs, List.of()), PERSONAL, 1))
                .isInstanceOf(InvalidResponseException.class);
    }

    @Test
    void AC12_claim이_원문_문장을_그대로_옮기면_형식_오류다_원문이_result에_남지_않게() {
        List<String> sentences = List.of("팀원과 매일 코드 리뷰를 했습니다.", "저는 게시판 프로젝트에서 댓글 기능을 맡았습니다.");
        Map<String, Object> copied = s(1, "NOT_CODE", "NONE", true, List.of());
        copied.put("claim", "팀원과 매일 코드 리뷰를 했습니다");
        Map<String, Object> summary = s(2, "CODE", "FULL", true, List.of(ev(1, "L1")));
        summary.put("claim", "게시판 댓글 기능 담당");

        assertThatThrownBy(
                        () ->
                                CoverLetterResponseParser.parseCheck(
                                        root(List.of(copied, summary), questions(3), List.of()),
                                        PERSONAL,
                                        sentences))
                .isInstanceOf(InvalidResponseException.class)
                .hasMessage("문장 1의 claim이 원문과 같음")
                .hasMessageNotContaining("코드 리뷰");

        // 원문의 일부만 짧게 요약한 claim은 받는다
        Map<String, Object> shortened = s(1, "NOT_CODE", "NONE", true, List.of());
        shortened.put("claim", "매일 코드 리뷰");
        CoverLetterResult ok =
                CoverLetterResponseParser.parseCheck(
                        root(List.of(shortened, summary), questions(3), List.of()),
                        PERSONAL,
                        sentences);
        assertThat(ok.sentences())
                .extracting(Sentence::claim)
                .containsExactly("매일 코드 리뷰", "게시판 댓글 기능 담당");
    }

    @Test
    void AC12_범위_밖_질문은_버리고_유효한_질문이_3개_미만이면_형식_오류_최대_5개() {
        List<?> one = List.of(s(1, "CODE", "FULL", true, List.of(ev(1, "L1"))));
        List<Map<String, Object>> qs = new ArrayList<>(questions(2));
        qs.add(Map.of("sentenceNo", 2, "question", "범위 밖", "intent", "x"));
        assertThatThrownBy(
                        () ->
                                CoverLetterResponseParser.parseCheck(
                                        root(one, qs, List.of()), PERSONAL, 1))
                .isInstanceOf(InvalidResponseException.class);

        CoverLetterResult result =
                CoverLetterResponseParser.parseCheck(
                        root(one, questions(7), List.of()), PERSONAL, 1);
        assertThat(result.questions()).hasSize(5);
        assertThat(result.questions().get(0).sentenceNo()).isEqualTo(1);
        assertThat(result.questions().get(0).intent()).isEqualTo("의도");
    }

    @Test
    void AC14_담당이_유효하고_내가_했다는_문장의_근거가_모두_담당_밖이면_경고() {
        CoverLetterResult result =
                CoverLetterResponseParser.parseCheck(
                        root(
                                List.of(
                                        s(1, "CODE", "FULL", true, List.of(ev(1, "L1"))),
                                        s(
                                                2,
                                                "CODE",
                                                "FULL",
                                                true,
                                                List.of(ev(1, "L1"), ev(2, "L1"))),
                                        s(3, "CODE", "FULL", false, List.of(ev(1, "L1")))),
                                questions(3),
                                List.of()),
                        TEAM,
                        3);

        assertThat(result.sentences().get(0).warning())
                .isEqualTo(
                        new CoverLetterResult.Warning(
                                "OUTSIDE_OWNERSHIP", List.of("frontend/src/Board.vue")));
        assertThat(result.sentences().get(1).warning()).isNull();
        assertThat(result.sentences().get(2).warning()).isNull();

        CoverLetterResult personal =
                CoverLetterResponseParser.parseCheck(
                        root(
                                List.of(s(1, "CODE", "FULL", true, List.of(ev(1, "L1")))),
                                questions(3),
                                List.of()),
                        PERSONAL,
                        1);
        assertThat(personal.sentences().get(0).warning()).isNull();
    }

    @Test
    void AC15_빠진_강점은_유효_근거가_있는_것만_최대_3개() {
        List<Map<String, Object>> strengths = new ArrayList<>();
        strengths.add(
                Map.of(
                        "title",
                        "무효",
                        "detail",
                        "d",
                        "evidence",
                        List.of(ev(3, "L1")),
                        "conceptIds",
                        List.of()));
        for (int i = 0; i < 4; i++) {
            strengths.add(
                    Map.of(
                            "title",
                            "강점" + i,
                            "detail",
                            "d",
                            "evidence",
                            List.of(ev(2, "L1-L2")),
                            "conceptIds",
                            List.of(8)));
        }
        CoverLetterResult result =
                CoverLetterResponseParser.parseCheck(
                        root(
                                List.of(s(1, "NOT_CODE", "NONE", true, List.of())),
                                questions(3),
                                strengths),
                        PERSONAL,
                        1);

        assertThat(result.missingStrengths())
                .extracting(CoverLetterResult.Strength::title)
                .containsExactly("강점0", "강점1", "강점2");
        assertThat(result.missingStrengths().get(0).conceptIds()).containsExactly(8L);

        CoverLetterResult none =
                CoverLetterResponseParser.parseCheck(
                        root(
                                List.of(s(1, "NOT_CODE", "NONE", true, List.of())),
                                questions(3),
                                List.of()),
                        PERSONAL,
                        1);
        assertThat(none.missingStrengths()).isEmpty();
    }

    @Test
    void AC30_소재는_유효_근거가_2개_이상이어야_하고_STAR의_행동_결과는_받지_않는다() {
        Map<String, Object> m1 =
                Map.of(
                        "no",
                        1,
                        "title",
                        "t1",
                        "detail",
                        "d1",
                        "evidence",
                        List.of(ev(1, "L1")),
                        "conceptIds",
                        List.of());
        Map<String, Object> m2 =
                Map.of(
                        "no",
                        2,
                        "title",
                        "t2",
                        "detail",
                        "d2",
                        "evidence",
                        List.of(ev(2, "L1")),
                        "conceptIds",
                        List.of());
        Map<String, Object> bad =
                Map.of(
                        "no",
                        3,
                        "title",
                        "t3",
                        "detail",
                        "d3",
                        "evidence",
                        List.of(ev(3, "L1")),
                        "conceptIds",
                        List.of());
        JsonNode root =
                JSON.valueToTree(
                        Map.of(
                                "materials", List.of(m1, m2, bad),
                                "blanks",
                                        List.of(
                                                Map.of("materialNo", 1, "question", "q1"),
                                                Map.of("materialNo", 3, "question", "버림"),
                                                Map.of("materialNo", 2, "question", "q2"),
                                                Map.of("materialNo", 1, "question", "q3")),
                                "star",
                                        List.of(
                                                Map.of(
                                                        "materialNo", 1,
                                                        "situation", "s",
                                                        "task", "t",
                                                        "action", "대필",
                                                        "result", "대필"))));

        CoverLetterResult result = CoverLetterResponseParser.parseMaterial(root, PERSONAL);
        assertThat(result.materials())
                .extracting(CoverLetterResult.Material::no)
                .containsExactly(1, 2);
        assertThat(result.blanks())
                .containsExactly(
                        new CoverLetterResult.Blank(1, "q1"),
                        new CoverLetterResult.Blank(2, "q2"),
                        new CoverLetterResult.Blank(1, "q3"));
        assertThat(result.star()).containsExactly(new CoverLetterResult.Star(1, "s", "t"));

        JsonNode one =
                JSON.valueToTree(
                        Map.of(
                                "materials",
                                List.of(m1, bad),
                                "blanks",
                                List.of(),
                                "star",
                                List.of()));
        assertThatThrownBy(() -> CoverLetterResponseParser.parseMaterial(one, PERSONAL))
                .isInstanceOf(InvalidResponseException.class);
    }

    @Test
    void AC30_남은_빈칸_질문이_3개_미만이면_형식_오류다() {
        List<Map<String, Object>> materials = new ArrayList<>();
        for (int no = 1; no <= 2; no++) {
            materials.add(
                    Map.of(
                            "no",
                            no,
                            "title",
                            "t" + no,
                            "detail",
                            "d",
                            "evidence",
                            List.of(ev(no, "L1")),
                            "conceptIds",
                            List.of()));
        }
        JsonNode two =
                JSON.valueToTree(
                        Map.of(
                                "materials", materials,
                                "blanks",
                                        List.of(
                                                Map.of("materialNo", 1, "question", "q1"),
                                                Map.of("materialNo", 2, "question", "q2"),
                                                Map.of("materialNo", 9, "question", "없는 소재")),
                                "star", List.of()));
        assertThatThrownBy(() -> CoverLetterResponseParser.parseMaterial(two, PERSONAL))
                .isInstanceOf(InvalidResponseException.class)
                .hasMessageContaining("빈칸 질문 2개");
    }
}
