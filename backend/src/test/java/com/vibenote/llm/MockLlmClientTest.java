package com.vibenote.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vibenote.common.Level;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class MockLlmClientTest {

    private final MockLlmClient client = new MockLlmClient();

    @Test
    void 단계별_fixture를_그대로_돌려준다() throws Exception {
        // src/test/resources/llm-fixtures/overview/beginner.json (테스트 전용 fixture)
        LlmResponse response =
                client.complete(new LlmRequest(LlmStage.OVERVIEW, Level.BEGINNER, "prompt"));

        JsonNode json = new ObjectMapper().readTree(response.content());
        assertThat(json.path("summary").asString()).isNotBlank();
        assertThat(response.model()).isEqualTo("mock");
    }

    /** FR-1c AC27·AC39: 예약 단계 6개는 수준 없이도 공통 fixture를 돌려주고, qa_coach는 출처 kind가 하나씩 나온다. */
    @Test
    void FR1c_AC27_예약_단계는_수준_없이_공통_fixture를_돌려주고_qa_coach는_kind별_출처가_하나씩이다() throws Exception {
        for (LlmStage stage :
                Set.of(
                        LlmStage.QA_COACH,
                        LlmStage.INTERVIEW_CLAIMS,
                        LlmStage.INTERVIEW_MATCH,
                        LlmStage.CUSTOM_UNIT,
                        LlmStage.COVER_LETTER_QUESTION,
                        LlmStage.NEWS_TAG)) {
            assertThat(client.complete(new LlmRequest(stage, null, "prompt")).content())
                    .as(stage.key())
                    .startsWith("{");
        }

        JsonNode coach =
                new ObjectMapper()
                        .readTree(
                                client.complete(new LlmRequest(LlmStage.QA_COACH, null, "p"))
                                        .content());
        assertThat(coach.path("askBack").asString()).isNotBlank();
        assertThat(coach.path("citations").valueStream().map(c -> c.path("kind").asString()))
                .containsExactlyInAnyOrder("CODE", "CARD", "NCS", "RECORD");
    }

    /** FR-1f Codex P1: 강조 문장이 하나뿐이어도 mock 질문 3개가 모두 그 문장을 가리켜 유효하다. */
    @Test
    void FR1f_AC67_자소서_질문_mock은_프롬프트의_문장_수_안으로_번호를_맞춘다() throws Exception {
        String one = "<<<SENTENCE 1 label=CONFIRMED>>>\n문장\n<<<END SENTENCE 1>>>";
        JsonNode json =
                new ObjectMapper()
                        .readTree(
                                client.complete(
                                                new LlmRequest(
                                                        LlmStage.COVER_LETTER_QUESTION, null, one))
                                        .content());
        assertThat(json.path("questions").valueStream().map(q -> q.path("sentenceIndex").asInt()))
                .containsExactly(1, 1, 1);

        String three =
                one
                        + "\n<<<SENTENCE 2 label=PARTIAL>>>\nb\n<<<END SENTENCE 2>>>"
                        + "\n<<<SENTENCE 3 label=NOT_FOUND>>>\nc\n<<<END SENTENCE 3>>>";
        JsonNode same =
                new ObjectMapper()
                        .readTree(
                                client.complete(
                                                new LlmRequest(
                                                        LlmStage.COVER_LETTER_QUESTION,
                                                        null,
                                                        three))
                                        .content());
        assertThat(same.path("questions").valueStream().map(q -> q.path("sentenceIndex").asInt()))
                .containsExactly(1, 1, 2);
    }

    /** FR-1e (#594): mock 대조도 프롬프트 조각의 파일·줄을 근거로 쓴다 (고정 fileId 1은 AC55 검사에서 모두 "못 찾음"이 된다). */
    @Test
    void FR1e_interview_match는_조각이_붙은_주장을_그_조각_줄로_SUPPORTED_없는_주장은_NOT_FOUND_꼬리_질문은_첫_조각()
            throws Exception {
        String prompt =
                """
                ## 주장과 주장별 코드 조각

                <<<CLAIM 1>>>
                컨트롤러가 요청을 받는다
                <<<END CLAIM 1>>>
                <<<CHUNK 1.1 fileId=42 path=src/A.java lines=10-30>>>
                10| class A {}
                <<<END CHUNK 1.1>>>
                <<<CHUNK 1.2 fileId=43 path=src/B.java lines=1-3>>>
                1| class B {}
                <<<END CHUNK 1.2>>>

                <<<CLAIM 2>>>
                캐시를 쓴다
                <<<END CLAIM 2>>>
                (이 주장에 맞는 코드 조각을 찾지 못함)

                <<<CLAIM 3>>>
                서비스가 저장한다
                <<<END CLAIM 3>>>
                <<<CHUNK 3.1 fileId=43 path=src/B.java lines=7-8>>>
                7| void save() {}
                <<<END CHUNK 3.1>>>
                """;

        JsonNode got =
                new ObjectMapper()
                        .readTree(
                                client.complete(
                                                new LlmRequest(
                                                        LlmStage.INTERVIEW_MATCH, null, prompt))
                                        .content());

        JsonNode verdicts = got.path("verdicts");
        assertThat(verdicts).hasSize(3);
        assertThat(verdicts.get(0).path("verdict").asString()).isEqualTo("SUPPORTED");
        assertThat(verdicts.get(0).path("fileId").asLong()).isEqualTo(42);
        assertThat(verdicts.get(0).path("startLine").asInt()).isEqualTo(10);
        assertThat(verdicts.get(0).path("endLine").asInt()).isEqualTo(14);
        assertThat(verdicts.get(1).path("verdict").asString()).isEqualTo("NOT_FOUND");
        assertThat(verdicts.get(1).path("fileId").isNull()).isTrue();
        assertThat(verdicts.get(1).path("reason").asString()).isNotBlank();
        assertThat(verdicts.get(2).path("fileId").asLong()).isEqualTo(43);
        assertThat(verdicts.get(2).path("endLine").asInt()).isEqualTo(8);
        assertThat(got.path("followUp").path("fileId").asLong()).isEqualTo(42);
        assertThat(got.path("followUp").path("endLine").asInt()).isEqualTo(14);
        assertThat(got.path("why").path("score").asInt()).isEqualTo(3);

        // 주장 머리가 없으면 fixture 그대로
        assertThat(MockLlmClient.fillMatchEvidence("{\"verdicts\":[]}", "prompt"))
                .isEqualTo("{\"verdicts\":[]}");
    }

    @Test
    void FR1c_AC39_qa_coach_mock은_CODE_출처를_프롬프트_첫_조각의_파일_줄로_채우고_같은_요청에는_같은_답이다() throws Exception {
        String prompt =
                "<<<CHUNK 1 path=src/A.java file=42 lines=10-30>>>\n10| a\n<<<END CHUNK 1>>>\n"
                        + "<<<CHUNK 2 path=src/B.java file=7 lines=1-3>>>\n";
        String first = client.complete(new LlmRequest(LlmStage.QA_COACH, null, prompt)).content();
        assertThat(client.complete(new LlmRequest(LlmStage.QA_COACH, null, prompt)).content())
                .isEqualTo(first);
        JsonNode code =
                new ObjectMapper()
                        .readTree(first)
                        .path("citations")
                        .valueStream()
                        .filter(c -> "CODE".equals(c.path("kind").asString()))
                        .findFirst()
                        .orElseThrow();
        assertThat(code.path("fileId").asLong()).isEqualTo(42L);
        assertThat(code.path("startLine").asInt()).isEqualTo(10);
        assertThat(code.path("endLine").asInt()).isEqualTo(14);
    }

    @Test
    void 같은_요청에는_항상_같은_응답() {
        LlmRequest request = new LlmRequest(LlmStage.OVERVIEW, Level.SENIOR, "prompt");

        assertThat(client.complete(request)).isEqualTo(client.complete(request));
    }

    @Test
    void issue49_concept_fixture의_conceptName을_프롬프트_카드_목록의_id로_바꾼다() throws Exception {
        String fixture =
                """
                { "concepts": [
                  { "conceptName": "의존성 주입 (DI)", "fileNo": 1, "contextNote": "생성자 주입" },
                  { "conceptName": "목록에 없는 카드", "contextNote": "빠져야 한다" },
                  { "conceptId": 7, "contextNote": "id로 적은 항목은 그대로" },
                  { "new": { "name": "GraphQL" }, "contextNote": "새 개념은 그대로" }
                ] }
                """;
        String prompt =
                """
                ## 카드 목록 (id | 이름 | 카테고리)

                103 | @RestController와 요청 매핑 | web
                118 | 의존성 주입 (DI) | spring

                ## 코드 (줄 번호가 붙어 있다)

                1: class A { int a | b; }
                """;

        JsonNode concepts =
                new ObjectMapper()
                        .readTree(MockLlmClient.linkConceptNames(fixture, prompt))
                        .path("concepts");

        assertThat(concepts).hasSize(3);
        assertThat(concepts.get(0).path("conceptId").asLong()).isEqualTo(118L);
        assertThat(concepts.get(0).has("conceptName")).isFalse();
        assertThat(concepts.get(0).path("contextNote").asString()).isEqualTo("생성자 주입");
        assertThat(concepts.get(1).path("conceptId").asLong()).isEqualTo(7L);
        assertThat(concepts.get(2).path("new").path("name").asString()).isEqualTo("GraphQL");
    }

    @Test
    void issue49_이름에_구분자가_들어간_카드도_마지막_구분자_앞까지를_이름으로_읽는다() throws Exception {
        String fixture =
                """
                { "concepts": [ { "conceptName": "A | B 패턴", "contextNote": "구분자 포함" } ] }
                """;
        String prompt =
                """
                120 | A | B 패턴 | spring
                121 | A | web
                """;

        JsonNode concepts =
                new ObjectMapper()
                        .readTree(MockLlmClient.linkConceptNames(fixture, prompt))
                        .path("concepts");

        assertThat(concepts).hasSize(1);
        assertThat(concepts.get(0).path("conceptId").asLong()).isEqualTo(120L);
    }

    @Test
    void issue49_complete는_CONCEPT_단계에서만_conceptName을_id로_바꾼다() throws Exception {
        String fixture =
                """
                { "concepts": [ { "conceptName": "의존성 주입 (DI)", "contextNote": "생성자 주입" } ] }
                """;
        MockLlmClient fixed = new MockLlmClient(path -> fixture);
        String prompt = "118 | 의존성 주입 (DI) | spring\n";

        JsonNode concept =
                new ObjectMapper()
                        .readTree(
                                fixed.complete(
                                                new LlmRequest(
                                                        LlmStage.CONCEPT, Level.JUNIOR, prompt))
                                        .content())
                        .path("concepts")
                        .get(0);
        String overview =
                fixed.complete(new LlmRequest(LlmStage.OVERVIEW, Level.JUNIOR, prompt)).content();

        assertThat(concept.path("conceptId").asLong()).isEqualTo(118L);
        assertThat(concept.has("conceptName")).isFalse();
        assertThat(overview).isEqualTo(fixture);
    }

    @Test
    void AC11_quiz_fixture의_conceptName을_프롬프트_개념_목록의_id로_바꾸고_없으면_null() throws Exception {
        String fixture =
                """
                { "questions": [
                  { "conceptName": "의존성 주입 (DI)", "question": "q1" },
                  { "conceptName": "@RestController와 요청 매핑", "question": "q2" },
                  { "conceptName": "목록에 없는 카드", "question": "q3" },
                  { "conceptId": null, "question": "q4" }
                ] }
                """;
        String prompt =
                """
                ## 개념 목록 (id | 이름 | 이 코드에서 쓰인 방식)

                103 | @RestController와 요청 매핑
                118 | 의존성 주입 (DI) | 생성자로 서비스를 받는다

                ## 코드
                """;
        MockLlmClient fixed = new MockLlmClient(path -> fixture);

        JsonNode questions =
                new ObjectMapper()
                        .readTree(
                                fixed.complete(new LlmRequest(LlmStage.QUIZ, Level.JUNIOR, prompt))
                                        .content())
                        .path("questions");

        assertThat(questions).hasSize(4);
        assertThat(questions.get(0).path("conceptId").asLong()).isEqualTo(118L);
        assertThat(questions.get(0).has("conceptName")).isFalse();
        assertThat(questions.get(0).path("question").asString()).isEqualTo("q1");
        assertThat(questions.get(1).path("conceptId").asLong()).isEqualTo(103L);
        assertThat(questions.get(2).path("conceptId").isNull()).isTrue();
        assertThat(questions.get(2).has("conceptName")).isFalse();
        assertThat(questions.get(3).path("conceptId").isNull()).isTrue();
    }

    @Test
    void F27b_AC13_수준별_fixture도_공통_fixture도_없으면_두_경로를_알리는_오류() {
        // 테스트 함수는 없는 fixture에 null을 돌려준다 (classpath 읽기와 같은 약속)
        MockLlmClient empty = new MockLlmClient(path -> null);

        assertThatThrownBy(
                        () -> empty.complete(new LlmRequest(LlmStage.FLOW, Level.JUNIOR, "prompt")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("llm-fixtures/flow/junior.json")
                .hasMessageContaining("llm-fixtures/flow.json");
    }

    @Test
    void F27b_AC13_수준별_fixture가_있으면_그것을_없으면_공통_fixture를_돌려준다() {
        Map<String, String> files =
                Map.of(
                        "llm-fixtures/overview/senior.json", "{\"summary\": \"senior\"}",
                        "llm-fixtures/overview.json", "{\"summary\": \"공통\"}");
        MockLlmClient mock = new MockLlmClient(files::get);

        assertThat(mock.complete(new LlmRequest(LlmStage.OVERVIEW, Level.SENIOR, "p")).content())
                .contains("senior");
        assertThat(mock.complete(new LlmRequest(LlmStage.OVERVIEW, Level.JUNIOR, "p")).content())
                .contains("공통");
        // 수준이 없는 요청(평가 도구 등)은 공통 fixture
        assertThat(mock.complete(new LlmRequest(LlmStage.OVERVIEW, null, "p")).content())
                .contains("공통");
    }

    @Test
    void F27b_AC13_수준별_quiz_fixture도_conceptName을_프롬프트_개념_id로_바꾼다() throws Exception {
        Map<String, String> files =
                Map.of(
                        "llm-fixtures/quiz/beginner.json",
                        """
                        {"questions": [{"conceptName": "의존성 주입 (DI)", "question": "q",
                          "choices": ["a", "b", "c", "d"], "answerIndex": 0, "explanation": "e"}]}
                        """);
        MockLlmClient mock = new MockLlmClient(files::get);

        JsonNode question =
                new ObjectMapper()
                        .readTree(
                                mock.complete(
                                                new LlmRequest(
                                                        LlmStage.QUIZ,
                                                        Level.BEGINNER,
                                                        "42 | 의존성 주입 (DI)\n"))
                                        .content())
                        .path("questions")
                        .get(0);

        assertThat(question.path("conceptId").asLong()).isEqualTo(42L);
        assertThat(question.has("conceptName")).isFalse();
    }

    /** spec 6.5절: overview·file·flow·quiz는 수준별 3개, 나머지 단계는 공통 1개. 공통 4개는 지운다. */
    @Test
    void F27b_AC13_main_fixture는_네_단계가_수준별_3개이고_나머지는_공통이다() {
        Path main = Path.of("src/main/resources/llm-fixtures");
        Set<LlmStage> leveled =
                Set.of(
                        LlmStage.OVERVIEW,
                        LlmStage.FILE,
                        LlmStage.FLOW,
                        LlmStage.QUIZ,
                        LlmStage.FLOW_LEVEL);
        for (LlmStage stage : LlmStage.values()) {
            Path common = main.resolve(stage.key() + ".json");
            if (leveled.contains(stage)) {
                assertThat(common).as(stage.key()).doesNotExist();
                for (Level level : Level.values()) {
                    assertThat(
                                    main.resolve(stage.key())
                                            .resolve(
                                                    level.name().toLowerCase(Locale.ROOT)
                                                            + ".json"))
                            .as(stage.key() + "/" + level.name().toLowerCase(Locale.ROOT))
                            .exists();
                }
            } else {
                assertThat(common).as(stage.key()).exists();
            }
        }
    }

    @Test
    void 모든_단계와_수준에_classpath_fixture가_있다() {
        for (LlmStage stage : LlmStage.values()) {
            for (Level level : Level.values()) {
                assertThat(
                                new ClassPathResource(
                                                        "llm-fixtures/%s/%s.json"
                                                                .formatted(
                                                                        stage.key(),
                                                                        level.name()
                                                                                .toLowerCase(
                                                                                        Locale
                                                                                                .ROOT)))
                                                .exists()
                                        || new ClassPathResource(
                                                        "llm-fixtures/" + stage.key() + ".json")
                                                .exists())
                        .as(stage.key() + "/" + level.name().toLowerCase(Locale.ROOT))
                        .isTrue();
            }
        }
    }

    @Test
    void linkRecommendIds_fixture_이유를_프롬프트_카드_순서대로_붙이고_카드가_더_많으면_처음부터_다시_쓴다() {
        String fixture =
                """
                { "reasons": [ { "reason": "첫째" }, { "reason": "둘째" } ] }
                """;
        String prompt =
                """
                ## 카드 목록 (id | 이름)

                31 | JWT 인증 | security | JUNIOR | 요약: 토큰 | 근거: 없음(수준 맞춤·인기)
                7 | 트랜잭션 | spring | JUNIOR | 요약: 묶음 | 근거: 내 분석 코드에 나온 개념이에요
                105 | 빈 | spring | BEGINNER | 요약: 객체 | 근거: 없음(수준 맞춤·인기)
                """;
        MockLlmClient fixed = new MockLlmClient(path -> fixture);

        JsonNode reasons =
                new ObjectMapper()
                        .readTree(
                                fixed.complete(
                                                new LlmRequest(
                                                        LlmStage.RECOMMEND, Level.JUNIOR, prompt))
                                        .content())
                        .path("reasons");

        assertThat(reasons).hasSize(3);
        assertThat(reasons.get(0).path("conceptId").asLong()).isEqualTo(31L);
        assertThat(reasons.get(0).path("reason").asString()).isEqualTo("첫째");
        assertThat(reasons.get(1).path("conceptId").asLong()).isEqualTo(7L);
        assertThat(reasons.get(1).path("reason").asString()).isEqualTo("둘째");
        assertThat(reasons.get(2).path("conceptId").asLong()).isEqualTo(105L);
        assertThat(reasons.get(2).path("reason").asString()).isEqualTo("첫째");
    }

    @Test
    void F27b_AC13_quiz_check는_프롬프트의_문항_번호마다_UNIQUE를_돌려준다() throws Exception {
        String prompt =
                """
                ## 문항

                <<<QUESTION no=1>>>
                질문: a
                <<<END QUESTION>>>

                <<<QUESTION no=2>>>
                질문: b
                <<<END QUESTION>>>

                <<<QUESTION no=3>>>
                질문: c
                <<<END QUESTION>>>\
                """;

        LlmResponse response =
                client.complete(new LlmRequest(LlmStage.QUIZ_CHECK, Level.JUNIOR, prompt));

        JsonNode checks = new ObjectMapper().readTree(response.content()).path("checks");
        assertThat(checks).hasSize(3);
        for (int i = 0; i < 3; i++) {
            assertThat(checks.get(i).path("no").asInt()).isEqualTo(i + 1);
            assertThat(checks.get(i).path("verdict").asString()).isEqualTo("UNIQUE");
            assertThat(checks.get(i).path("reason").asString()).isNotBlank();
        }
    }

    @Test
    void WP6_AC4_flow_level_fixture를_프롬프트의_단계_번호마다_채운다() {
        String fixture =
                "{\"summary\":\"요약\",\"steps\":[{\"no\":1,\"title\":\"받기\","
                        + "\"description\":\"설명\"}]}";
        String prompt = "흐름\n<<<STEP no=1 ...\n<<<STEP no=2 ...\n<<<STEP no=3 ...";

        JsonNode json =
                new ObjectMapper().readTree(MockLlmClient.fillFlowLevelSteps(fixture, prompt));

        assertThat(json.path("summary").asString()).isEqualTo("요약");
        assertThat(json.path("steps")).hasSize(3);
        assertThat(json.path("steps").get(2).path("no").asInt()).isEqualTo(3);
        assertThat(json.path("steps").get(2).path("title").asString()).isEqualTo("받기 3");
        assertThat(json.path("steps").get(2).path("description").asString()).isEqualTo("설명");
        // 단계 머리 줄이 없으면 빈 단계 (FlowLevelExplainer가 단계 수 불일치로 실패 처리), 본보기가 없으면 그대로
        assertThat(
                        new ObjectMapper()
                                .readTree(MockLlmClient.fillFlowLevelSteps(fixture, null))
                                .path("steps"))
                .isEmpty();
        assertThat(MockLlmClient.fillFlowLevelSteps("{\"steps\":[]}", prompt))
                .isEqualTo("{\"steps\":[]}");
    }

    // ───────── NU-2 AC6: mock 근거를 프롬프트에 들어간 파일·줄에 맞춘다 ─────────

    /** 줄 번호를 붙인 파일 블록 (ExplainPrompts.fileBlock + numberCodeLines 모양). */
    private static String numberedBlock(int no, String path, String layer, int lines) {
        StringBuilder body = new StringBuilder();
        for (int i = 1; i <= lines; i++) {
            body.append(i).append(": line ").append(i).append(" of ").append(path).append('\n');
        }
        return "<<<FILE no=%d path=%s layer=%s>>>\n%s<<<END FILE>>>"
                .formatted(no, path, layer, body);
    }

    private static final Map<Integer, Integer> NU2_LINES = Map.of(1, 12, 2, 40, 3, 25);

    private static String nu2Prompt(String extra) {
        return "코드\n"
                + numberedBlock(
                        1, "src/main/java/com/studymate/auth/AuthController.java", "CONTROLLER", 12)
                + "\n\n"
                + numberedBlock(
                        2, "src/main/java/com/studymate/study/StudyService.java", "SERVICE", 40)
                + "\n\n"
                + numberedBlock(3, "src/main/resources/mapper/StudyMapper.xml", "MAPPER", 25)
                + "\n"
                + extra;
    }

    private static void assertRangeInside(int fileNo, int start, int end) {
        assertThat(NU2_LINES).containsKey(fileNo);
        assertThat(start).isBetween(1, end);
        assertThat(end).isLessThanOrEqualTo(NU2_LINES.get(fileNo));
    }

    @Test
    void NU2_AC6_interview_근거를_프롬프트의_여러_파일에_나누고_줄_범위를_파일_길이_안에서_다르게_고른다() throws Exception {
        String prompt =
                nu2Prompt("담당 폴더:\n- src/main/java/com/studymate/auth\n팀원이 만든 파일(코드 있음): 3");
        LlmRequest request = new LlmRequest(LlmStage.INTERVIEW, Level.JUNIOR, prompt);

        String content = client.complete(request).content();
        JsonNode questions = new ObjectMapper().readTree(content).path("questions");

        Set<Integer> files = new java.util.HashSet<>();
        Set<String> ranges = new java.util.HashSet<>();
        for (JsonNode q : questions) {
            for (JsonNode e : q.path("evidence")) {
                int fileNo = e.path("fileNo").asInt();
                java.util.regex.Matcher m =
                        java.util.regex.Pattern.compile("L(\\d+)-L(\\d+)")
                                .matcher(e.path("lines").asString());
                assertThat(m.matches()).as(e.toString()).isTrue();
                assertRangeInside(
                        fileNo, Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
                files.add(fileNo);
                ranges.add(fileNo + ":" + e.path("lines").asString());
                // 내가 안 만든 부분 질문의 근거는 팀원 파일에서만
                if ("NOT_MINE".equals(q.path("category").asString())) {
                    assertThat(fileNo).isEqualTo(3);
                }
            }
        }
        assertThat(files).hasSizeGreaterThanOrEqualTo(2);
        assertThat(ranges).hasSizeGreaterThanOrEqualTo(5);
        // 결정적이다
        assertThat(client.complete(request).content()).isEqualTo(content);
    }

    @Test
    void NU2_AC6_concept_등장_파일과_lineHint를_프롬프트_파일에_나눈다() throws Exception {
        String catalog = "카드 목록\n1 | @RestController와 요청 매핑 | spring\n2 | 의존성 주입 (DI) | spring\n";
        LlmRequest request = new LlmRequest(LlmStage.CONCEPT, Level.JUNIOR, nu2Prompt(catalog));
        // 테스트 classpath의 concept.json은 빈 목록이라 main fixture를 직접 읽는다
        Path main = Path.of("src/main/resources");
        MockLlmClient mainClient =
                new MockLlmClient(
                        path -> {
                            try {
                                Path file = main.resolve(path);
                                return java.nio.file.Files.exists(file)
                                        ? java.nio.file.Files.readString(file)
                                        : null;
                            } catch (java.io.IOException e) {
                                throw new java.io.UncheckedIOException(e);
                            }
                        });

        JsonNode concepts =
                new ObjectMapper()
                        .readTree(mainClient.complete(request).content())
                        .path("concepts");
        assertThat(concepts).isNotEmpty();

        Set<Integer> files = new java.util.HashSet<>();
        for (JsonNode c : concepts) {
            int fileNo = c.path("fileNo").asInt();
            assertThat(NU2_LINES).containsKey(fileNo);
            files.add(fileNo);
            if (c.hasNonNull("lineHint")) {
                java.util.regex.Matcher m =
                        java.util.regex.Pattern.compile("L(\\d+)-L(\\d+)")
                                .matcher(c.path("lineHint").asString());
                assertThat(m.matches()).isTrue();
                assertRangeInside(
                        fileNo, Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
            }
        }
        assertThat(files).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void NU2_AC6_flow_단계_파일을_프롬프트에_들어간_파일로_바꾼다() throws Exception {
        String prompt =
                "흐름\n"
                        + "<<<FILE no=1 path=src/main/java/com/studymate/study/StudyController.java"
                        + " layer=CONTROLLER>>>\n"
                        + "class StudyController {}\n"
                        + "<<<END FILE>>>\n\n"
                        + "<<<FILE no=2 path=src/main/java/com/studymate/study/StudyService.java"
                        + " layer=SERVICE>>>\n"
                        + "class StudyService {}\n"
                        + "<<<END FILE>>>";
        LlmRequest request = new LlmRequest(LlmStage.FLOW, Level.JUNIOR, prompt);

        JsonNode steps =
                new ObjectMapper().readTree(client.complete(request).content()).path("steps");

        Set<String> paths = new java.util.LinkedHashSet<>();
        for (JsonNode step : steps) {
            String path = step.path("path").asString();
            assertThat(path)
                    .isIn(
                            "src/main/java/com/studymate/study/StudyController.java",
                            "src/main/java/com/studymate/study/StudyService.java");
            paths.add(path);
            String cls = path.substring(path.lastIndexOf('/') + 1, path.lastIndexOf('.'));
            assertThat(step.path("symbol").asString()).isEqualTo(cls);
        }
        assertThat(paths).hasSize(2);
        assertThat(steps.get(0).path("path").asString()).endsWith("StudyController.java");
    }

    @Test
    void NU2_AC6_줄_범위는_1줄_2줄_파일에서도_파일_안이다() {
        for (int last = 1; last <= 30; last++) {
            for (int k = 0; k <= 30; k++) {
                java.util.regex.Matcher m =
                        java.util.regex.Pattern.compile("L(\\d+)-L(\\d+)")
                                .matcher(MockLlmClient.lineRange(k, last));
                assertThat(m.matches()).isTrue();
                int start = Integer.parseInt(m.group(1));
                int end = Integer.parseInt(m.group(2));
                assertThat(start).as("k=%d last=%d", k, last).isBetween(1, end);
                assertThat(end).as("k=%d last=%d", k, last).isLessThanOrEqualTo(last);
            }
        }
        assertThat(MockLlmClient.lineRange(7, 1)).isEqualTo("L1-L1");
    }

    @Test
    void NU2_AC6_concept_파일당_상한을_넘는_개념은_위치_없이_남긴다() throws Exception {
        String prompt =
                "<<<FILE no=1 path=src/A.java layer=SERVICE>>>\n"
                        + "1: class A {}\n"
                        + "2: }\n"
                        + "<<<END FILE>>>";
        StringBuilder fixture = new StringBuilder("{\"concepts\":[");
        for (int i = 0; i < 5; i++) {
            fixture.append(i == 0 ? "" : ",")
                    .append("{\"name\":\"c")
                    .append(i)
                    .append("\",\"fileNo\":2,\"lineHint\":\"L1-L3\"}");
        }
        fixture.append("]}");

        JsonNode concepts =
                new ObjectMapper()
                        .readTree(MockLlmClient.spreadConceptFiles(fixture.toString(), prompt))
                        .path("concepts");

        assertThat(concepts).hasSize(5);
        for (int i = 0; i < 5; i++) {
            JsonNode c = concepts.get(i);
            if (i < MockLlmClient.MAX_CONCEPTS_PER_FILE) {
                assertThat(c.path("fileNo").asInt()).isEqualTo(1);
            } else {
                assertThat(c.has("fileNo")).as("c" + i).isFalse();
                assertThat(c.has("lineHint")).as("c" + i).isFalse();
            }
        }
    }

    @Test
    void NU2_AC6_실패_흐름의_마지막_단계는_오류_처리기_파일에_붙는다() throws Exception {
        String prompt =
                "<<<FILE no=1 path=src/StudyController.java layer=CONTROLLER>>>\n"
                        + "1: class StudyController {}\n"
                        + "<<<END FILE>>>\n\n"
                        + "<<<FILE no=2 path=src/GlobalExceptionHandler.java layer=OTHER>>>\n"
                        + "1: @RestControllerAdvice\n"
                        + "2: class GlobalExceptionHandler {}\n"
                        + "<<<END FILE>>>\n\n"
                        + "<<<FILE no=3 path=src/StudyService.java layer=SERVICE>>>\n"
                        + "1: class StudyService {}\n"
                        + "<<<END FILE>>>";
        String fixture =
                "{\"steps\":[{\"no\":1,\"title\":\"요청 받기\",\"path\":\"x\"},"
                        + "{\"no\":2,\"title\":\"입력 검사 실패\",\"path\":\"y\"},"
                        + "{\"no\":3,\"title\":\"오류 응답 만들기\",\"path\":\"z\"}]}";

        JsonNode failure =
                new ObjectMapper()
                        .readTree(MockLlmClient.spreadFlowPaths(fixture, prompt, true))
                        .path("steps");
        java.util.List<String> failurePaths = new java.util.ArrayList<>();
        failure.forEach(step -> failurePaths.add(step.path("path").asString()));
        assertThat(failurePaths)
                .containsExactly(
                        "src/StudyController.java",
                        "src/StudyService.java",
                        "src/GlobalExceptionHandler.java");

        // 정상 경로는 프롬프트 순서 그대로다
        JsonNode normal =
                new ObjectMapper()
                        .readTree(MockLlmClient.spreadFlowPaths(fixture, prompt))
                        .path("steps");
        assertThat(normal.get(1).path("path").asString())
                .isEqualTo("src/GlobalExceptionHandler.java");
    }

    @Test
    void NU2_AC6_팀원_파일이_없으면_NOT_MINE_근거는_그대로_둔다() throws Exception {
        String prompt =
                "<<<FILE no=1 path=src/A.java layer=SERVICE>>>\n1: class A {}\n<<<END FILE>>>";
        String fixture =
                "{\"questions\":[{\"category\":\"NOT_MINE\",\"evidence\":"
                        + "[{\"fileNo\":9,\"lines\":\"L1-L3\"}]}]}";

        JsonNode evidence =
                new ObjectMapper()
                        .readTree(MockLlmClient.spreadInterviewEvidence(fixture, prompt))
                        .path("questions")
                        .get(0)
                        .path("evidence")
                        .get(0);

        assertThat(evidence.path("fileNo").asInt()).isEqualTo(9);
        assertThat(evidence.path("lines").asString()).isEqualTo("L1-L3");
    }

    @Test
    void NU2_AC6_프롬프트에_파일_블록이_없으면_근거를_바꾸지_않는다() throws Exception {
        String raw =
                new String(
                        new ClassPathResource("llm-fixtures/interview.json")
                                .getInputStream()
                                .readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8);
        String content =
                client.complete(new LlmRequest(LlmStage.INTERVIEW, Level.JUNIOR, "파일 없음"))
                        .content();

        assertThat(new ObjectMapper().readTree(content))
                .isEqualTo(new ObjectMapper().readTree(raw));
    }
}
