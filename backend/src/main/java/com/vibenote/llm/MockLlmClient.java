package com.vibenote.llm;

import com.vibenote.common.Level;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * 개발·테스트용 LLM. 외부 호출 없이 {@code classpath:llm-fixtures/<stage>/<level>.json}이 있으면 그것을, 없으면 {@code
 * llm-fixtures/<stage>.json}을 돌려준다 (F-27b AC13: overview·file·flow·quiz는 수준별 3개, 나머지는 공통 1개). 빈이
 * 아니라 {@link LlmConfig}가 만든다.
 *
 * <p>결정적이어야 하므로 랜덤을 쓰지 않는다. fixture는 dev·demo 데이터로만 만든다 (eval 데이터 금지, CLAUDE.md 11번).
 *
 * <p>CONCEPT 단계만 fixture를 고쳐서 돌려준다: 기존 카드를 DB id 대신 이름({@code conceptName})으로 적고, 프롬프트의 카드 목록에서 id를
 * 찾아 바꾼다 ({@link #linkConceptNames}). 시드 카드 id는 DB마다 다르기 때문이다 (#49).
 */
public class MockLlmClient implements LlmClient {

    static final String MODEL = "mock";

    /** quiz 프롬프트 개념 목록 줄: {@code id | 이름} 또는 {@code id | 이름 | 쓰인 방식}. 나머지를 통째로 잡는다. */
    private static final Pattern QUIZ_CONCEPT_LINE =
            Pattern.compile("(?m)^(\\d+) \\| ([^\\r\\n]+)$");

    /** EXTRACTING 프롬프트 카드 목록의 {@code id | 이름 | 카테고리} 줄 ({@code ConceptPrompts.input}). */
    private static final Pattern CATALOG_LINE =
            Pattern.compile("(?m)^(\\d+) \\| (.+) \\| [^|\\r\\n]+$");

    /** RECOMMEND 프롬프트 카드 줄의 맨 앞 {@code id |} ({@code RecommendationPrompts.cards}). */
    private static final Pattern RECOMMEND_CARD_LINE = Pattern.compile("(?m)^(\\d+) \\|");

    /** 자소서 블록 (WP-9). 그 안의 {@code [n] } 줄이 나눈 문장이다. */
    private static final Pattern COVER_LETTER_BLOCK =
            Pattern.compile("<<<COVER_LETTER>>>\n(.*?)\n<<<END COVER_LETTER>>>", Pattern.DOTALL);

    private static final Pattern COVER_LETTER_SENTENCE =
            Pattern.compile("^\\[(\\d+)] ", Pattern.MULTILINE);

    /** FLOW_LEVEL 프롬프트 단계 머리 줄 ({@code FlowLevelExplainer.steps}, WP-6). */
    private static final Pattern FLOW_LEVEL_STEP = Pattern.compile("<<<STEP no=(\\d+)");

    /** QUIZ 프롬프트 코드 구획의 파일 블록 ({@code ExplainPrompts.fileBlock}, 줄 번호 붙은 내용). */
    private static final Pattern QUIZ_FILE_BLOCK =
            Pattern.compile("(?s)<<<FILE no=(\\d+) [^\n]*>>>\n(.*?)\n<<<END FILE>>>");

    /** 줄 번호 {@code 12: } 뒤의 내용. */
    private static final Pattern NUMBERED_LINE = Pattern.compile("^\\d+: (.*)$");

    /** 주석 줄 ({@code //}·{@code /*}·{@code *}·{@code #}·{@code <!--}로 시작). */
    private static final Pattern COMMENT_LINE = Pattern.compile("^(//|/\\*|\\*|#|<!--)");

    /** COVER_LETTER_QUESTION 프롬프트 문장 머리 줄 ({@code CoverLetterQuestionPrompts.block}, FR-1f). */
    private static final Pattern COVER_LETTER_QUESTION_SENTENCE =
            Pattern.compile("<<<SENTENCE (\\d+) label=");

    /** QUIZ_CHECK 프롬프트 문항 머리 줄 ({@code QuizCheck.questions}). */
    private static final Pattern QUIZ_CHECK_QUESTION = Pattern.compile("<<<QUESTION no=(\\d+)>>>");

    /** INTERVIEW_FEEDBACK 프롬프트 "관련 개념" 절의 첫 카드 줄 ({@code 7 | 이름 ...}, I-1b). */
    private static final Pattern FEEDBACK_CONCEPT =
            Pattern.compile("## 관련 개념[^\\n]*\\n+(\\d+) \\| ");

    /** QA 프롬프트 조각 머리 줄 ({@code <<<CHUNK 1 path=... lines=41-100>>>}, WP-11 K2). */
    private static final Pattern QA_CHUNK =
            Pattern.compile("<<<CHUNK (\\d+) path=[^\\n]*? lines=(\\d+)-(\\d+)>>>");

    /**
     * 면접·개념·흐름 프롬프트의 파일 블록 머리 줄과 내용 ({@code ExplainPrompts.fileBlock}). 내용은 면접·개념이면 줄 번호가 붙어 있고
     * 흐름이면 원문이다 (NU-2 AC6).
     */
    private static final Pattern FILE_BLOCK =
            Pattern.compile(
                    "(?s)<<<FILE no=(\\d+) path=(\\S+) layer=\\S+>>>\n(.*?)\n?<<<END FILE>>>");

    /** 줄 번호를 붙인 내용의 한 줄 {@code 12: ...} 앞 번호. */
    private static final Pattern LINE_NUMBER = Pattern.compile("(?md)^(\\d+): ");

    /** 면접 프롬프트 "지원자의 담당" 절의 팀원 파일 번호 줄 ({@code InterviewPrompts.ownership}). */
    private static final Pattern NOT_MINE_FILES =
            Pattern.compile("팀원이 만든 파일\\(코드 있음\\): ([\\d, ]+)");

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** fixture 경로({@code llm-fixtures/...json}) → 내용. 없으면 null. */
    private final Function<String, String> fixtures;

    /** 실패 경로 흐름 fixture (WP-5 AC23). 단계 0개 응답은 테스트가 {@code flow/failure-empty.json}으로 바꿔 쓴다. */
    static final String FLOW_FAILURE_FIXTURE = "llm-fixtures/flow/failure.json";

    public MockLlmClient() {
        this(MockLlmClient::read);
    }

    /** 테스트용: classpath 대신 주어진 함수로 fixture를 읽는다. 없는 경로에는 null을 돌려줘야 한다. */
    MockLlmClient(Function<String, String> fixtures) {
        this.fixtures = fixtures;
    }

    @Override
    public LlmResponse complete(LlmRequest request) {
        String content = fixture(request.stage(), request.level());
        if (request.stage() == LlmStage.FLOW
                && request.prompt() != null
                && request.prompt().contains(LlmMarkers.FLOW_FAILURE)) {
            // WP-5 AC23: 실패 경로 흐름 (수준 공통 fixture 하나, 없으면 정상 경로 fixture)
            content =
                    spreadFlowPaths(
                            Objects.requireNonNullElse(
                                    fixtures.apply(FLOW_FAILURE_FIXTURE), content),
                            request.prompt(),
                            true);
        } else if (request.stage() == LlmStage.FLOW) {
            content = spreadFlowPaths(content, request.prompt());
        } else if (request.stage() == LlmStage.CONCEPT) {
            content =
                    spreadConceptFiles(
                            linkConceptNames(content, request.prompt()), request.prompt());
        } else if (request.stage() == LlmStage.INTERVIEW) {
            content = spreadInterviewEvidence(content, request.prompt());
        } else if (request.stage() == LlmStage.QUIZ) {
            content = linkQuizConceptNames(content, request.prompt());
        } else if (request.stage() == LlmStage.RECOMMEND) {
            content = linkRecommendIds(content, request.prompt());
        } else if (request.stage() == LlmStage.QUIZ_CHECK) {
            content = fillQuizChecks(content, request.prompt());
        } else if (request.stage() == LlmStage.INTERVIEW_FEEDBACK) {
            content = fillMissedConcept(content, request.prompt());
        } else if (request.stage() == LlmStage.INTERVIEW_MATCH) {
            content = fillMatchEvidence(content, request.prompt());
        } else if (request.stage() == LlmStage.FLOW_LEVEL) {
            content = fillFlowLevelSteps(content, request.prompt());
        } else if (request.stage() == LlmStage.COVER_LETTER) {
            content = fillCoverLetterSentences(content, request.prompt());
        } else if (request.stage() == LlmStage.QA) {
            content = fillQaCitations(content, request.prompt());
        } else if (request.stage() == LlmStage.QA_COACH) {
            content = fillCoachCitations(content, request.prompt());
        } else if (request.stage() == LlmStage.DIGEST) {
            content = fillDigests(content, request.prompt());
        } else if (request.stage() == LlmStage.MODULE) {
            content = fillModules(content, request.prompt());
        } else if (request.stage() == LlmStage.ROUTE) {
            content = fillRoutes(content, request.prompt());
        } else if (request.stage() == LlmStage.CONCEPT_EXPAND) {
            content = fillExpand(content, request.prompt());
        } else if (request.stage() == LlmStage.FILE_SELF_EXPLAIN
                || request.stage() == LlmStage.FLOW_SELF_EXPLAIN) {
            content = fillSelfExplainQuote(content, request.prompt());
        } else if (request.stage() == LlmStage.FLOW_UNIT) {
            content = fillFlowUnits(content, request.prompt());
        } else if (request.stage() == LlmStage.COVER_LETTER_QUESTION) {
            content = fitCoverLetterQuestions(content, request.prompt());
        }
        return new LlmResponse(content, MODEL, 0, 0);
    }

    private static final Pattern EXPLANATION_BLOCK =
            Pattern.compile("<<<EXPLANATION>>>\\R(.+?)\\R<<<END EXPLANATION>>>", Pattern.DOTALL);

    /**
     * file_self_explain fixture에서 quote가 있는 항목의 quote를 학습자 글 앞 15자로 바꾼다 (AX-1 AC36). 고정 응답이어도 화면에
     * 빨간 펜 표시가 보이게 한다.
     */
    public static String fillSelfExplainQuote(String fixture, String prompt) {
        Matcher m = EXPLANATION_BLOCK.matcher(prompt == null ? "" : prompt);
        if (!m.find()) {
            return fixture;
        }
        String text = m.group(1).strip();
        int end = text.offsetByCodePoints(0, Math.min(15, text.codePointCount(0, text.length())));
        String quote = text.substring(0, end);
        JsonNode root = JSON.readTree(fixture);
        if (root instanceof ObjectNode obj && obj.get("items") instanceof ArrayNode items) {
            for (JsonNode item : items) {
                if (item instanceof ObjectNode o
                        && o.get("quote") != null
                        && o.get("quote").isString()) {
                    o.put("quote", quote);
                }
            }
            return JSON.writeValueAsString(obj);
        }
        return fixture;
    }

    /**
     * interview_feedback fixture의 {@code missedConceptIds}를 프롬프트 관련 개념 목록의 첫 카드 id 하나로 채운다 (없으면 빈
     * 배열). 고정 응답이어도 로컬에서 복습 추가(I-1b AC5)까지 보이게 한다.
     */
    public static String fillMissedConcept(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        if (!(root instanceof ObjectNode obj)) {
            return fixture;
        }
        ArrayNode ids = JSON.createArrayNode();
        Matcher m = FEEDBACK_CONCEPT.matcher(prompt == null ? "" : prompt);
        if (m.find()) {
            ids.add(Long.parseLong(m.group(1)));
        }
        obj.set("missedConceptIds", ids);
        return JSON.writeValueAsString(obj);
    }

    /**
     * cover_letter_question fixture의 {@code sentenceIndex}를 프롬프트에 있는 문장 수 안으로 돌려 맞춘다 (FR-1f Codex
     * P1). 강조 문장이 3개보다 적어도 질문 3개가 모두 유효해야 하므로, 범위를 넘는 번호는 1번부터 다시 센다. 문장이 없으면 그대로 둔다.
     *
     * @param fixture cover_letter_question 단계 fixture JSON
     * @param prompt COVER_LETTER_QUESTION 프롬프트
     */
    public static String fitCoverLetterQuestions(String fixture, String prompt) {
        int count = 0;
        Matcher m = COVER_LETTER_QUESTION_SENTENCE.matcher(prompt == null ? "" : prompt);
        while (m.find()) {
            count = Math.max(count, Integer.parseInt(m.group(1)));
        }
        JsonNode root = JSON.readTree(fixture);
        if (count == 0 || !(root.path("questions") instanceof ArrayNode questions)) {
            return fixture;
        }
        for (JsonNode q : questions) {
            if (q instanceof ObjectNode obj && obj.path("sentenceIndex").isInt()) {
                int index = obj.path("sentenceIndex").asInt();
                if (index > count) {
                    obj.put("sentenceIndex", (index - 1) % count + 1);
                }
            }
        }
        return JSON.writeValueAsString(root);
    }

    /**
     * quiz_check fixture의 첫 판정을 본보기로 프롬프트의 문항 번호({@code <<<QUESTION no=n>>>})마다 판정 하나씩 만든다 (F-27b
     * AC13). 공통 fixture는 {@code UNIQUE}라 문항이 빠지지 않는다.
     *
     * @param fixture quiz_check 단계 fixture JSON ({@code checks[0]}이 본보기)
     * @param prompt QUIZ_CHECK 프롬프트
     */
    public static String fillQuizChecks(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode sample = root.path("checks").path(0);
        if (!(root instanceof ObjectNode obj) || !(sample instanceof ObjectNode template)) {
            return fixture;
        }
        ArrayNode checks = JSON.createArrayNode();
        Matcher m = QUIZ_CHECK_QUESTION.matcher(prompt == null ? "" : prompt);
        while (m.find()) {
            ObjectNode check = template.deepCopy();
            check.put("no", Integer.parseInt(m.group(1)));
            checks.add(check);
        }
        obj.set("checks", checks);
        return JSON.writeValueAsString(obj);
    }

    /**
     * flow_level fixture의 첫 단계를 본보기로 프롬프트의 단계 번호({@code <<<STEP no=n}, WP-6 AC4)마다 단계 하나씩 만든다. 원래
     * 흐름과 단계 수가 같아야 하므로 프롬프트에 있는 단계를 모두 채운다.
     *
     * @param fixture flow_level 단계 fixture JSON ({@code steps[0]}이 본보기)
     * @param prompt FLOW_LEVEL 프롬프트
     */
    public static String fillFlowLevelSteps(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode sample = root.path("steps").path(0);
        if (!(root instanceof ObjectNode obj) || !(sample instanceof ObjectNode template)) {
            return fixture;
        }
        ArrayNode steps = JSON.createArrayNode();
        Matcher m = FLOW_LEVEL_STEP.matcher(prompt == null ? "" : prompt);
        while (m.find()) {
            ObjectNode step = template.deepCopy();
            step.put("no", Integer.parseInt(m.group(1)));
            step.put("title", template.path("title").asString() + " " + m.group(1));
            steps.add(step);
        }
        obj.set("steps", steps);
        return JSON.writeValueAsString(obj);
    }

    /**
     * qa fixture의 출처를 프롬프트 첫 조각의 줄 범위 안으로 맞춘다 (WP-11 K2): 조각 1번, 그 조각 첫 줄부터 5줄. 조각이 없으면 {@code
     * found: false}. 고정 응답이어도 출처 검증(AC21)을 통과해 로컬에서 출처 이동까지 보이게 한다.
     */
    private static final Pattern COACH_CHUNK =
            Pattern.compile("<<<CHUNK \\d+ path=[^\\n]*? file=(\\d+) lines=(\\d+)-(\\d+)>>>");

    /**
     * qa_coach fixture의 CODE 출처를 프롬프트 첫 조각의 파일·줄로 바꾼다 (FR-1c AC39). 고정 fixture의 파일 번호는 이번 질문의 조각과
     * 맞지 않아 버려지므로 mock 코치 답에도 코드 출처가 보이게 한다. 조각이 없으면 그대로 둔다.
     */
    public static String fillCoachCitations(String fixture, String prompt) {
        Matcher m = COACH_CHUNK.matcher(prompt == null ? "" : prompt);
        JsonNode root = JSON.readTree(fixture);
        if (!m.find() || !(root instanceof ObjectNode obj)) {
            return fixture;
        }
        int start = Integer.parseInt(m.group(2));
        int end = Integer.parseInt(m.group(3));
        for (JsonNode c : obj.path("citations")) {
            if (c instanceof ObjectNode citation && "CODE".equals(c.path("kind").asString(""))) {
                citation.put("fileId", Long.parseLong(m.group(1)));
                citation.put("startLine", start);
                citation.put("endLine", Math.min(end, start + 4));
            }
        }
        return JSON.writeValueAsString(obj);
    }

    public static String fillQaCitations(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        if (!(root instanceof ObjectNode obj)) {
            return fixture;
        }
        ArrayNode citations = JSON.createArrayNode();
        Matcher m = QA_CHUNK.matcher(prompt == null ? "" : prompt);
        if (m.find()) {
            int start = Integer.parseInt(m.group(2));
            int end = Integer.parseInt(m.group(3));
            ObjectNode citation = citations.addObject();
            citation.put("chunk", Integer.parseInt(m.group(1)));
            citation.put("startLine", start);
            citation.put("endLine", Math.min(end, start + 4));
        } else {
            obj.put("found", false);
            obj.put("answer", "");
        }
        obj.set("citations", citations);
        return JSON.writeValueAsString(obj);
    }

    /**
     * cover_letter fixture의 문장을 본보기로 프롬프트 자소서 블록의 문장 번호마다 하나씩 만든다 (WP-9). n번 문장은 본보기 {@code
     * sentences[(n-1) % 개수]}를 쓰므로 라벨이 섞여 보인다. 질문의 문장 번호는 1..n 안으로 돌린다.
     *
     * @param fixture cover_letter 단계 fixture JSON
     * @param prompt COVER_LETTER 프롬프트
     */
    public static String fillCoverLetterSentences(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode samples = root.path("sentences");
        if (!(root instanceof ObjectNode obj) || !samples.isArray() || samples.isEmpty()) {
            return fixture;
        }
        Matcher block = COVER_LETTER_BLOCK.matcher(prompt == null ? "" : prompt);
        int count = 0;
        ArrayNode sentences = JSON.createArrayNode();
        if (block.find()) {
            Matcher m = COVER_LETTER_SENTENCE.matcher(block.group(1));
            while (m.find()) {
                int no = Integer.parseInt(m.group(1));
                ObjectNode sentence =
                        ((ObjectNode) samples.get((no - 1) % samples.size())).deepCopy();
                sentence.put("no", no);
                sentences.add(sentence);
                count = Math.max(count, no);
            }
        }
        obj.set("sentences", sentences);
        if (count > 0 && root.path("questions") instanceof ArrayNode questions) {
            int i = 0;
            for (JsonNode q : questions) {
                if (q instanceof ObjectNode question) {
                    question.put("sentenceNo", (i++ % count) + 1);
                }
            }
        }
        return JSON.writeValueAsString(obj);
    }

    /** 수준별 fixture({@code <stage>/<level>.json}) → 공통 fixture({@code <stage>.json}) 순으로 찾는다. */
    private static final Pattern DIGEST_FILE =
            Pattern.compile(
                    "<<<FILE no=(\\d+) path=(\\S+) layer=(\\S+) kind=(\\w+)[^>\\n]*>>>\\n"
                            + "([\\s\\S]*?)<<<END FILE>>>");

    private static final Pattern DECLARED_NAME =
            Pattern.compile(
                    "\\d+: .*?\\b(?:class|interface|enum|record|function)\\s+([A-Za-z_$][\\w$]*)");
    private static final Pattern MODULE_BLOCK = Pattern.compile("<<<MODULE no=(\\d+) key=(\\S+)");

    /**
     * digest fixture의 첫 항목을 본보기로 프롬프트의 파일({@code <<<FILE no=n path=… layer=… kind=…>>>})마다 항목 하나씩
     * 만든다 (AX-1 AC8). 경로로 역할 문구를, 층으로 태그를 정하고, 파일에 선언된 첫 클래스·함수 이름이 있으면 요약에 백틱으로 넣는다 (실존 검사를 통과하는
     * 결정적 응답). test 파일은 검증 대상을 비워 두고, migration 파일은 SQL의 첫 CREATE TABLE 이름을 스키마 변경으로 쓴다.
     */
    public static String fillDigests(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode sample = root.path("files").path(0);
        if (!(root instanceof ObjectNode obj) || !(sample instanceof ObjectNode template)) {
            return fixture;
        }
        ArrayNode files = JSON.createArrayNode();
        Matcher m = DIGEST_FILE.matcher(prompt == null ? "" : prompt);
        while (m.find()) {
            ObjectNode item = template.deepCopy();
            String path = m.group(2);
            String layer = m.group(3);
            String kind = m.group(4);
            String body = m.group(5);
            String name = path.substring(path.lastIndexOf('/') + 1);
            item.put("no", Integer.parseInt(m.group(1)));
            item.put("role", "(mock) " + name + " 파일의 역할입니다");
            Matcher declared = DECLARED_NAME.matcher(body);
            ArrayNode symbols = JSON.createArrayNode();
            ArrayNode evidence = JSON.createArrayNode();
            if (declared.find()) {
                String symbol = declared.group(1);
                symbols.add(symbol);
                String line = body.substring(0, declared.start(1));
                int lineNo =
                        Integer.parseInt(line.substring(line.lastIndexOf('\n') + 1).split(":")[0]);
                ObjectNode ev = JSON.createObjectNode();
                ev.put("startLine", lineNo);
                ev.put("endLine", lineNo);
                ev.put("symbol", symbol);
                evidence.add(ev);
                item.put("summary", "(mock) `" + symbol + "`를 선언한 " + name + " 파일의 고정 요약입니다.");
            } else {
                item.put("summary", "(mock) " + name + " 파일의 고정 요약입니다.");
            }
            item.set("symbols", symbols);
            item.set("evidence", evidence);
            item.set("tags", JSON.createArrayNode().add(mockTag(layer)));
            item.put("layerGuess", layer);
            if (kind.equals("TEST")) {
                item.put("verifies", "(mock) " + name + "가 확인하는 동작입니다");
                item.set("targets", testTargets(name, prompt));
            }
            if (kind.equals("MIGRATION")) {
                Matcher table =
                        Pattern.compile(
                                        "(?i)create\\s+table\\s+(?:if\\s+not\\s+exists\\s+)?`?(\\w+)")
                                .matcher(body);
                ArrayNode change = JSON.createArrayNode();
                if (table.find()) {
                    change.add(table.group(1));
                }
                item.set("schemaChange", change);
            }
            files.add(item);
        }
        obj.set("files", files);
        return JSON.writeValueAsString(obj);
    }

    private static final Pattern LISTED_PATH = Pattern.compile("(?m)^- (\\S+)$");

    /** AX-1 AC26: 파일 목록에서 {@code XxxTest}의 이름 {@code Xxx}와 같은 파일을 대상으로 고른다. */
    private static ArrayNode testTargets(String testName, String prompt) {
        ArrayNode out = JSON.createArrayNode();
        String base =
                testName.contains(".") ? testName.substring(0, testName.indexOf('.')) : testName;
        if (!base.endsWith("Test") || base.length() == 4) {
            return out;
        }
        String target = base.substring(0, base.length() - 4);
        Matcher m = LISTED_PATH.matcher(prompt);
        while (m.find()) {
            String path = m.group(1);
            String file = path.substring(path.lastIndexOf('/') + 1);
            int dot = file.indexOf('.');
            if ((dot < 0 ? file : file.substring(0, dot)).equals(target)) {
                out.add(path);
            }
        }
        return out;
    }

    private static final Pattern EXPAND_CATALOG_LINE = Pattern.compile("(?m)^(\\d+) \\| ");
    private static final Pattern EXPAND_FILE = Pattern.compile("(?m)^(\\d+)\\. \\S+ .*? / (.+)$");
    private static final Pattern NAME_AT_LINE = Pattern.compile("([A-Za-z_$][\\w$]*)@(\\d+)");

    /**
     * AX-1 AC28: 카드 목록의 첫 카드를, 선별 밖 파일 목록에서 이름@줄이 있는 첫 파일의 첫 이름에 연결한다. 카드나 이름이 없으면 빈 목록. 이미 연결된 카드는
     * 프롬프트의 카드 목록에서 빠져 있다.
     */
    public static String fillExpand(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode sample = root.path("concepts").path(0);
        if (!(root instanceof ObjectNode obj) || !(sample instanceof ObjectNode template)) {
            return fixture;
        }
        ArrayNode concepts = JSON.createArrayNode();
        String text = prompt == null ? "" : prompt;
        Matcher catalog = EXPAND_CATALOG_LINE.matcher(text);
        Matcher file = EXPAND_FILE.matcher(text);
        while (catalog.find() && file.find()) {
            Matcher at = NAME_AT_LINE.matcher(file.group(2));
            if (!at.find()) {
                continue;
            }
            ObjectNode item = template.deepCopy();
            item.put("conceptId", Long.parseLong(catalog.group(1)));
            item.put("name", "");
            item.put("fileNo", Integer.parseInt(file.group(1)));
            item.put("line", Integer.parseInt(at.group(2)));
            item.put("symbol", at.group(1));
            item.put("contextNote", "(mock) `" + at.group(1) + "`에서 이 개념이 쓰입니다.");
            concepts.add(item);
            break;
        }
        obj.set("concepts", concepts);
        return JSON.writeValueAsString(obj);
    }

    private static String mockTag(String layer) {
        return switch (layer) {
            case "controller" -> "API";
            case "service" -> "비즈니스 로직";
            case "mapper" -> "데이터 접근";
            case "domain" -> "도메인 모델";
            case "config" -> "설정";
            case "vue", "js" -> "화면";
            case "test" -> "테스트";
            case "migration" -> "DB 스키마";
            case "deploy" -> "배포";
            default -> "유틸";
        };
    }

    /**
     * module fixture의 첫 항목을 본보기로 프롬프트의 모듈({@code <<<MODULE no=n key=…>>>})마다 이름·요약을 만든다 (AX-1
     * AC13).
     */
    public static String fillModules(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode sample = root.path("modules").path(0);
        if (!(root instanceof ObjectNode obj) || !(sample instanceof ObjectNode template)) {
            return fixture;
        }
        ArrayNode modules = JSON.createArrayNode();
        Matcher m = MODULE_BLOCK.matcher(prompt == null ? "" : prompt);
        while (m.find()) {
            ObjectNode item = template.deepCopy();
            String key = m.group(2);
            String last = key.substring(key.lastIndexOf('/') + 1);
            item.put("no", Integer.parseInt(m.group(1)));
            item.put("name", last.length() > 15 ? last.substring(0, 15) : last);
            item.put("summary", "(mock) " + key + " 폴더의 파일을 묶은 모듈입니다.");
            modules.add(item);
        }
        obj.set("modules", modules);
        return JSON.writeValueAsString(obj);
    }

    private static final Pattern ROUTE_BLOCK =
            Pattern.compile("<<<ROUTE no=(\\d+)[^\\n]*>>>\\n([\\s\\S]*?)<<<END ROUTE>>>");
    private static final Pattern ROUTE_STEP =
            Pattern.compile("<<<STEP order=(\\d+) [^\\n]*?symbol=(\\S+)[^\\n]*>>>");

    /**
     * route fixture의 첫 단계 문장을 본보기로 프롬프트의 경로({@code <<<ROUTE no=n …>>>})·단계({@code <<<STEP order=k …
     * symbol=s …>>>})마다 문장을 만든다 (AX-1 AC23). 단계 메서드 이름이 있으면 문장에 백틱으로 넣는다 (코드에 있는 이름이라 실존 검사를 통과한다).
     */
    public static String fillRoutes(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode sample = root.path("routes").path(0).path("steps").path(0);
        if (!(root instanceof ObjectNode obj) || !(sample instanceof ObjectNode template)) {
            return fixture;
        }
        ArrayNode routes = JSON.createArrayNode();
        Matcher r = ROUTE_BLOCK.matcher(prompt == null ? "" : prompt);
        while (r.find()) {
            ObjectNode route = JSON.createObjectNode();
            route.put("no", Integer.parseInt(r.group(1)));
            ArrayNode steps = JSON.createArrayNode();
            Matcher st = ROUTE_STEP.matcher(r.group(2));
            while (st.find()) {
                ObjectNode step = template.deepCopy();
                int order = Integer.parseInt(st.group(1));
                String symbol = st.group(2);
                step.put("order", order);
                ArrayNode symbols = JSON.createArrayNode();
                if (symbol.equals("-")) {
                    step.put("sentence", "(mock) " + order + "번째 단계가 요청을 이어 받습니다.");
                } else {
                    symbols.add(symbol);
                    step.put("sentence", "(mock) `" + symbol + "`가 " + order + "번째 단계를 처리합니다.");
                }
                step.set("symbols", symbols);
                steps.add(step);
            }
            route.set("steps", steps);
            routes.add(route);
        }
        obj.set("routes", routes);
        return JSON.writeValueAsString(obj);
    }

    private static final Pattern FLOW_UNIT_BLOCK =
            Pattern.compile("<<<FLOW no=(\\d+)[^\\n]*>>>\\n([\\s\\S]*?)<<<END FLOW>>>");

    /**
     * flow_unit fixture의 첫 흐름을 본보기로 프롬프트의 흐름({@code <<<FLOW no=n …>>>})·단계({@code <<<STEP order=k …
     * symbol=s …>>>})마다 이름·"왜"·확인 문항 3개·면접 질문 2개를 만든다 (UX-8a AC4·AC22). 단계 메서드 이름이 있으면 백틱으로 넣는다 (입력
     * 코드에 있는 이름이라 실존 검사를 통과한다). 결정적이다.
     */
    public static String fillFlowUnits(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode sample = root.path("flows").path(0);
        if (!(root instanceof ObjectNode obj) || !(sample instanceof ObjectNode template)) {
            return fixture;
        }
        ArrayNode flows = JSON.createArrayNode();
        Matcher f = FLOW_UNIT_BLOCK.matcher(prompt == null ? "" : prompt);
        while (f.find()) {
            int no = Integer.parseInt(f.group(1));
            ObjectNode flow = template.deepCopy();
            flow.put("no", no);
            flow.put("title", "(mock) 흐름 " + no);
            ArrayNode steps = JSON.createArrayNode();
            List<int[]> orders = new ArrayList<>();
            Matcher st = ROUTE_STEP.matcher(f.group(2));
            while (st.find()) {
                int order = Integer.parseInt(st.group(1));
                String symbol = st.group(2);
                ObjectNode step = JSON.createObjectNode();
                step.put("order", order);
                ArrayNode names = JSON.createArrayNode();
                if (symbol.equals("-")) {
                    step.put("why", "(mock) " + order + "번째 층이 요청을 이어 받아요.");
                } else {
                    names.add(symbol);
                    step.put("why", "(mock) `" + symbol + "`가 " + order + "번째 층의 일을 맡아요.");
                }
                step.set("symbols", names);
                steps.add(step);
                orders.add(new int[] {order});
            }
            flow.set("steps", steps);
            ArrayNode checks = JSON.createArrayNode();
            for (int i = 0; i < 3; i++) {
                int at = orders.isEmpty() ? 1 : orders.get(i % orders.size())[0];
                ObjectNode check = JSON.createObjectNode();
                check.put(
                        "question",
                        "(mock) 흐름 " + no + "의 " + at + "번째 단계가 하는 일은? (" + (i + 1) + ")");
                ArrayNode choices = JSON.createArrayNode();
                choices.add("(mock) 요청을 이어 받는다");
                choices.add("(mock) 화면을 다시 그린다");
                choices.add("(mock) 설정 파일을 읽는다");
                choices.add("(mock) 로그만 남긴다");
                check.set("choices", choices);
                check.put("answerIndex", 0);
                check.put("explanation", "(mock) 이 단계가 요청을 다음 층으로 넘겨요.");
                check.put("stepOrder", at);
                check.set("symbols", JSON.createArrayNode());
                checks.add(check);
            }
            flow.set("checks", checks);
            ArrayNode interview = JSON.createArrayNode();
            for (int i = 0; i < 2; i++) {
                ObjectNode q = JSON.createObjectNode();
                q.put(
                        "question",
                        "(mock) 흐름 " + no + "의 요청이 어떤 층을 거치는지 설명해 주세요. (" + (i + 1) + ")");
                ArrayNode points = JSON.createArrayNode();
                points.add("(mock) 층마다 맡은 일");
                q.set("keyPoints", points);
                ArrayNode refs = JSON.createArrayNode();
                orders.stream().limit(2).forEach(o -> refs.add(o[0]));
                q.set("stepOrders", refs);
                interview.add(q);
            }
            flow.set("interview", interview);
            flows.add(flow);
        }
        obj.set("flows", flows);
        return JSON.writeValueAsString(obj);
    }

    private String fixture(LlmStage stage, Level level) {
        String common = "llm-fixtures/" + stage.key() + ".json";
        String leveled =
                level == null
                        ? null
                        : "llm-fixtures/%s/%s.json"
                                .formatted(stage.key(), level.name().toLowerCase(Locale.ROOT));
        String content = leveled == null ? null : fixtures.apply(leveled);
        if (content == null) {
            content = fixtures.apply(common);
        }
        if (content == null) {
            throw new IllegalStateException(
                    "Mock LLM fixture가 없습니다: "
                            + (leveled == null ? common : leveled + ", " + common));
        }
        return content;
    }

    private static String read(String path) {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            return null;
        }
        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * concept fixture의 {@code concepts[].conceptName}을 프롬프트 카드 목록에서 같은 이름의 카드 id({@code
     * conceptId})로 바꾼다. 목록에 없는 이름의 항목은 뺀다 (모델이 연결하지 않은 것처럼). {@code conceptId}·{@code new} 항목은 그대로
     * 둔다.
     *
     * @param fixture concept 단계 fixture JSON
     * @param prompt EXTRACTING 프롬프트 (카드 목록 줄을 포함)
     */
    public static String linkConceptNames(String fixture, String prompt) {
        Map<String, Long> idByName = new HashMap<>();
        Matcher m = CATALOG_LINE.matcher(prompt == null ? "" : prompt);
        while (m.find()) {
            idByName.putIfAbsent(m.group(2), Long.parseLong(m.group(1)));
        }
        JsonNode root = JSON.readTree(fixture);
        if (!(root instanceof ObjectNode obj) || !root.path("concepts").isArray()) {
            return fixture;
        }
        ArrayNode linked = JSON.createArrayNode();
        for (JsonNode item : root.path("concepts")) {
            JsonNode name = item.get("conceptName");
            if (name == null || !(item instanceof ObjectNode entry)) {
                linked.add(item);
                continue;
            }
            Long id = idByName.get(name.asString());
            if (id == null) {
                continue;
            }
            ObjectNode copy = entry.deepCopy();
            copy.remove("conceptName");
            copy.put("conceptId", id);
            linked.add(copy);
        }
        obj.set("concepts", linked);
        return JSON.writeValueAsString(obj);
    }

    /**
     * quiz fixture의 {@code questions[].conceptName}을 프롬프트 개념 목록에서 같은 이름의 카드 id({@code conceptId})로
     * 바꾼다. 목록에 없는 이름이면 {@code conceptId}를 null로 둔다 (문항은 남기고 카드 연결만 없는 것처럼). {@code conceptName}이 없는
     * 문항은 그대로 둔다 (#49와 같은 이유: 시드 카드 id는 DB마다 다르다).
     *
     * @param fixture quiz 단계 fixture JSON
     * @param prompt QUIZ 프롬프트 (개념 목록 줄을 포함)
     */
    public static String linkQuizConceptNames(String fixture, String prompt) {
        List<String[]> lines = new ArrayList<>();
        Matcher m = QUIZ_CONCEPT_LINE.matcher(prompt == null ? "" : prompt);
        while (m.find()) {
            lines.add(new String[] {m.group(1), m.group(2)});
        }
        JsonNode root = JSON.readTree(fixture);
        if (!(root instanceof ObjectNode obj) || !root.path("questions").isArray()) {
            return fixture;
        }
        ArrayNode linked = JSON.createArrayNode();
        for (JsonNode item : root.path("questions")) {
            JsonNode name = item.get("conceptName");
            if (name == null || !(item instanceof ObjectNode entry)) {
                linked.add(item);
                continue;
            }
            ObjectNode copy = entry.deepCopy();
            copy.remove("conceptName");
            Long id = quizConceptId(lines, name.asString());
            if (id == null) {
                copy.putNull("conceptId");
            } else {
                copy.put("conceptId", id);
            }
            linked.add(copy);
        }
        obj.set("questions", linked);
        fillQuizEvidence(linked, prompt);
        return JSON.writeValueAsString(obj);
    }

    /**
     * 문항마다 근거 인용(UC-2 Q9)을 채운다. 프롬프트 코드 구획의 파일마다 5자 이상인 줄을 모으고, 문항을 파일에 돌아가며 붙인다 (UC-3 Q3 파일당 문항
     * 상한에 걸리지 않게). 입력 저장소마다 코드가 달라 fixture에 근거를 적을 수 없다. 코드 구획이 없으면 그대로 둔다 (그러면 파서가 문항을 버린다).
     *
     * <p>AU-1 AC6: 실제 응답처럼 인용을 흐트러뜨린다. 문항의 {@code _mockQuote}(응답에서는 뺀다)가 {@code spaced}면 공백·들여쓰기를
     * 바꾸고, {@code ellipsis}면 파일의 첫 줄과 마지막 줄 사이를 {@code // ...}로 줄이고, {@code numbered}면 줄 번호를 붙이고,
     * {@code fabricated}면 원문에 없는 줄을 지어낸다 (파서가 버려야 한다).
     */
    private static void fillQuizEvidence(ArrayNode questions, String prompt) {
        List<String> fileNos = new ArrayList<>();
        List<List<String[]>> lines = new ArrayList<>();
        Matcher block = QUIZ_FILE_BLOCK.matcher(prompt == null ? "" : prompt);
        while (block.find()) {
            List<String[]> usable = new ArrayList<>();
            for (String line : (Iterable<String>) block.group(2).lines()::iterator) {
                Matcher numbered = NUMBERED_LINE.matcher(line);
                String text = numbered.matches() ? numbered.group(1).strip() : "";
                if (text.length() >= 5 && text.length() <= 300) {
                    usable.add(new String[] {line.substring(0, line.indexOf(':')), text});
                }
            }
            if (!usable.isEmpty()) {
                fileNos.add(block.group(1));
                lines.add(usable);
            }
        }
        int k = 0;
        for (JsonNode q : questions) {
            if (!(q instanceof ObjectNode entry)) {
                continue;
            }
            JsonNode mode = entry.remove("_mockQuote");
            if (fileNos.isEmpty()) {
                continue;
            }
            int f = k++ % fileNos.size();
            List<String[]> usable = lines.get(f);
            // 실제 응답처럼 주석이 아닌 첫 코드 줄을 인용한다 (모두 주석이면 첫 줄). 퀴즈 개념 재매칭(AU-1 AC10)이 인용으로 카드를 확인한다
            String first =
                    usable.stream()
                            .map(u -> u[1])
                            .filter(t -> !COMMENT_LINE.matcher(t).find())
                            .findFirst()
                            .orElse(usable.get(0)[1]);
            String quote =
                    switch (mode == null ? "" : mode.asString()) {
                        case "spaced" -> "    " + first.replace(" ", "   ") + "  ";
                        case "ellipsis" ->
                                usable.size() < 2
                                        ? first + " ..."
                                        : first + "\n    // ...\n" + usable.getLast()[1];
                        case "numbered" -> usable.get(0)[0] + ":   " + first;
                        case "fabricated" ->
                                first + "\nthis.repository.deleteEverything(); // 원문에 없음";
                        default -> first;
                    };
            ObjectNode evidence = entry.putObject("evidence");
            evidence.put("fileNo", Integer.parseInt(fileNos.get(f)));
            evidence.put("quote", quote);
        }
    }

    /**
     * recommend fixture의 {@code reasons[i].reason}을 프롬프트 카드 줄의 id에 순서대로 붙여 {@code {"reasons":
     * [{"conceptId", "reason"}]}}로 돌려준다. 카드가 fixture보다 많으면 처음부터 다시 쓴다 (F-16 5절). 카드 id는 DB마다 다르므로
     * fixture에 적지 않는다.
     *
     * @param fixture recommend 단계 fixture JSON
     * @param prompt RECOMMEND 프롬프트 (카드 줄을 포함)
     */
    public static String linkRecommendIds(String fixture, String prompt) {
        JsonNode root = JSON.readTree(fixture);
        JsonNode reasons = root.path("reasons");
        if (!(root instanceof ObjectNode obj) || !reasons.isArray() || reasons.isEmpty()) {
            return fixture;
        }
        ArrayNode linked = JSON.createArrayNode();
        Matcher m = RECOMMEND_CARD_LINE.matcher(prompt == null ? "" : prompt);
        int i = 0;
        while (m.find()) {
            ObjectNode item = JSON.createObjectNode();
            item.put("conceptId", Long.parseLong(m.group(1)));
            item.set("reason", reasons.get(i % reasons.size()).path("reason"));
            linked.add(item);
            i++;
        }
        obj.set("reasons", linked);
        return JSON.writeValueAsString(obj);
    }

    /** 이름이 줄의 나머지 전체이거나 {@code 이름 | }로 시작하는 첫 줄의 id. 이름·쓰인 방식에 구분자가 들어가도 이름이 같아야 맞는다. */
    private static Long quizConceptId(List<String[]> lines, String name) {
        for (String[] line : lines) {
            if (line[1].equals(name) || line[1].startsWith(name + " | ")) {
                return Long.parseLong(line[0]);
            }
        }
        return null;
    }

    // ───────── NU-2 AC6: 근거 파일·줄을 프롬프트에 들어간 파일에 나눈다 ─────────
    // fixture는 dev 저장소(RealWorld) 기준이라 근거가 모두 1·2번 파일 L1-L3에 몰렸다. 입력 저장소마다 파일이 달라 fixture에 적을 수
    // 없으므로
    // 프롬프트의 파일 블록을 읽어 돌아가며 붙이고, 줄 범위는 파일 길이 안에서 항목마다 다르게 고른다. 랜덤 없이 순번으로만 정한다.

    /** 프롬프트 파일 블록 하나: 번호, 경로, 마지막 줄 번호(줄 번호가 없으면 0), 오류 처리기({@code @ControllerAdvice}) 여부. */
    record PromptFile(int no, String path, int lastLine, boolean advice) {}

    /** 개념 파서의 파일당 개념 상한 ({@code ConceptResponseParser.MAX_PER_FILE}과 같게 둔다). */
    static final int MAX_CONCEPTS_PER_FILE = 3;

    /** 오류 응답 처리기 표지 ({@code FlowContextBuilder}가 실패 흐름에 넣는 파일). */
    private static final Pattern ADVICE =
            Pattern.compile("@(?:\\w+\\.)*(?:Rest)?ControllerAdvice\\b");

    static List<PromptFile> promptFiles(String prompt) {
        List<PromptFile> files = new ArrayList<>();
        Matcher block = FILE_BLOCK.matcher(prompt == null ? "" : prompt);
        while (block.find()) {
            int last = 0;
            Matcher line = LINE_NUMBER.matcher(block.group(3));
            while (line.find()) {
                last = Math.max(last, Integer.parseInt(line.group(1)));
            }
            files.add(
                    new PromptFile(
                            Integer.parseInt(block.group(1)),
                            block.group(2),
                            last,
                            ADVICE.matcher(block.group(3)).find()));
        }
        return files;
    }

    /** k번째 근거의 줄 범위 {@code Ls-Le}: 길이 2~10줄, 시작은 파일 안에서 k마다 다르다. */
    static String lineRange(int k, int lastLine) {
        int length = Math.min(lastLine, 2 + (k * 3) % 9);
        int start = 1 + (k * 13 + 4) % Math.max(1, lastLine - length + 1);
        return "L%d-L%d".formatted(start, start + length - 1);
    }

    /**
     * interview fixture 문항의 {@code evidence[].fileNo·lines}를 줄 번호가 있는 프롬프트 파일에 돌아가며 붙인다. "내가 안 만든
     * 부분"({@code NOT_MINE}) 문항은 프롬프트에 적힌 팀원 파일에서만 고른다 (없으면 그대로 둬 파서가 거른다). 파일 블록이 없으면 그대로.
     */
    public static String spreadInterviewEvidence(String fixture, String prompt) {
        List<PromptFile> files =
                promptFiles(prompt).stream().filter(f -> f.lastLine() > 0).toList();
        JsonNode root = JSON.readTree(fixture);
        if (files.isEmpty() || !(root instanceof ObjectNode) || !root.path("questions").isArray()) {
            return fixture;
        }
        List<Integer> notMineNos = new ArrayList<>();
        Matcher notMine = NOT_MINE_FILES.matcher(prompt);
        if (notMine.find()) {
            for (String no : notMine.group(1).split(",")) {
                if (!no.isBlank()) notMineNos.add(Integer.parseInt(no.strip()));
            }
        }
        List<PromptFile> teammates =
                files.stream().filter(f -> notMineNos.contains(f.no())).toList();
        int k = 0;
        for (JsonNode q : root.path("questions")) {
            boolean mineOnlyNot = "NOT_MINE".equals(q.path("category").asString());
            List<PromptFile> pool = mineOnlyNot ? teammates : files;
            if (pool.isEmpty() || !q.path("evidence").isArray()) {
                continue;
            }
            for (JsonNode e : q.path("evidence")) {
                if (e instanceof ObjectNode evidence) {
                    PromptFile file = pool.get(k % pool.size());
                    evidence.put("fileNo", file.no());
                    evidence.put("lines", lineRange(k, file.lastLine()));
                    k++;
                }
            }
        }
        return JSON.writeValueAsString(root);
    }

    /** interview_match 프롬프트의 주장 머리 ({@code InterviewMatchService.claimsBlock}). */
    private static final Pattern MATCH_CLAIM = Pattern.compile("<<<CLAIM (\\d+)>>>");

    /** interview_match 프롬프트의 조각 머리: 주장 번호·파일 id·줄 범위. */
    private static final Pattern MATCH_CHUNK =
            Pattern.compile(
                    "<<<CHUNK (\\d+)\\.\\d+ fileId=(\\d+) path=[^\\n]*? lines=(\\d+)-(\\d+)>>>");

    /** mock 대조 근거·꼬리 질문의 줄 수 상한 (조각 첫 줄부터). */
    static final int MATCH_EVIDENCE_LINES = 5;

    /**
     * interview_match fixture를 프롬프트의 주장·조각에 맞춘다 (FR-1e, #594). 고정 fixture의 {@code fileId: 1}은 이번
     * 분석의 파일이 아니라 AC55 검사에서 모두 "못 찾음"이 되므로, 조각이 붙은 주장은 그 주장 첫 조각의 파일·줄로 {@code SUPPORTED}, 조각이 없는
     * 주장은 {@code NOT_FOUND}로 판정을 다시 쓰고, 꼬리 질문은 첫 조각 줄을 짚는다. mock 시연에서도 "근거 있음 파일:줄"과 코드 꼬리 질문이 보인다.
     * 이유 문장은 fixture의 같은 판정 문장을 쓴다. 주장 머리가 없으면 그대로 둔다.
     */
    public static String fillMatchEvidence(String fixture, String prompt) {
        String text = prompt == null ? "" : prompt;
        List<Integer> claims = new ArrayList<>();
        Matcher claim = MATCH_CLAIM.matcher(text);
        while (claim.find()) {
            claims.add(Integer.parseInt(claim.group(1)));
        }
        JsonNode root = JSON.readTree(fixture);
        if (claims.isEmpty() || !(root instanceof ObjectNode obj)) {
            return fixture;
        }
        Map<Integer, int[]> firstChunk = new HashMap<>();
        int[] first = null;
        Matcher chunk = MATCH_CHUNK.matcher(text);
        while (chunk.find()) {
            int start = Integer.parseInt(chunk.group(3));
            int[] location = {
                Integer.parseInt(chunk.group(2)),
                start,
                Math.min(Integer.parseInt(chunk.group(4)), start + MATCH_EVIDENCE_LINES - 1)
            };
            firstChunk.putIfAbsent(Integer.parseInt(chunk.group(1)), location);
            if (first == null) {
                first = location;
            }
        }
        Map<String, String> reasons = new HashMap<>();
        for (JsonNode v : obj.path("verdicts")) {
            reasons.putIfAbsent(v.path("verdict").asString(""), v.path("reason").asString(""));
        }
        ArrayNode verdicts = JSON.createArrayNode();
        for (int no : claims) {
            int[] at = firstChunk.get(no);
            String verdict = at != null ? "SUPPORTED" : "NOT_FOUND";
            ObjectNode v = verdicts.addObject();
            v.put("claim", no);
            v.put("verdict", verdict);
            if (at != null) {
                v.put("fileId", at[0]);
                v.put("startLine", at[1]);
                v.put("endLine", at[2]);
            } else {
                v.putNull("fileId");
                v.putNull("startLine");
                v.putNull("endLine");
            }
            v.put("reason", reasons.getOrDefault(verdict, "(mock) 대조했어요."));
        }
        obj.set("verdicts", verdicts);
        if (obj.path("followUp") instanceof ObjectNode followUp) {
            if (first != null) {
                followUp.put("fileId", first[0]);
                followUp.put("startLine", first[1]);
                followUp.put("endLine", first[2]);
            } else {
                followUp.putNull("fileId");
                followUp.putNull("startLine");
                followUp.putNull("endLine");
            }
        }
        return JSON.writeValueAsString(obj);
    }

    /**
     * concept fixture에서 {@code fileNo}가 있는 항목을 줄 번호가 있는 프롬프트 파일에 돌아가며 붙이고, {@code lineHint}가 있던 항목은
     * 그 파일 길이 안의 범위로 바꾼다. 파일 블록이 없으면 그대로.
     */
    public static String spreadConceptFiles(String fixture, String prompt) {
        List<PromptFile> files =
                promptFiles(prompt).stream().filter(f -> f.lastLine() > 0).toList();
        JsonNode root = JSON.readTree(fixture);
        if (files.isEmpty() || !(root instanceof ObjectNode) || !root.path("concepts").isArray()) {
            return fixture;
        }
        int k = 0;
        for (JsonNode c : root.path("concepts")) {
            if (c instanceof ObjectNode concept && concept.has("fileNo")) {
                if (k >= files.size() * MAX_CONCEPTS_PER_FILE) {
                    // 파일당 상한을 넘으면 파서가 개념을 통째로 버린다 → 위치 없이 남긴다 (NU-2 reviewer)
                    concept.remove("fileNo");
                    concept.remove("lineHint");
                    k++;
                    continue;
                }
                PromptFile file = files.get(k % files.size());
                concept.put("fileNo", file.no());
                if (concept.has("lineHint")) {
                    concept.put("lineHint", lineRange(k, file.lastLine()));
                }
                k++;
            }
        }
        return JSON.writeValueAsString(root);
    }

    /** 정상 경로 흐름: {@link #spreadFlowPaths(String, String, boolean)}의 failure=false. */
    public static String spreadFlowPaths(String fixture, String prompt) {
        return spreadFlowPaths(fixture, prompt, false);
    }

    /**
     * flow fixture 단계의 {@code path}를 프롬프트 파일 순서(첫 파일이 controller, 그다음 부르는 파일)대로 바꾸고, 파일보다 단계가 많으면
     * 마지막 파일을 쓴다. {@code symbol}은 그 파일의 이름(확장자 뺌)으로 바꾼다. 파일 블록이 없으면 그대로.
     *
     * <p>실패 경로({@code failure})는 마지막 단계("오류 응답 만들기")를 오류 처리기 파일에 붙이고 나머지 단계는 그 밖의 파일 순서대로 붙인다.
     * {@code FlowContextBuilder}가 처리기를 두 번째 자리에 넣어 순서대로만 붙이면 설명과 파일이 어긋난다.
     */
    public static String spreadFlowPaths(String fixture, String prompt, boolean failure) {
        List<PromptFile> all = promptFiles(prompt);
        JsonNode root = JSON.readTree(fixture);
        if (all.isEmpty() || !(root instanceof ObjectNode) || !root.path("steps").isArray()) {
            return fixture;
        }
        PromptFile advice =
                failure ? all.stream().filter(PromptFile::advice).findFirst().orElse(null) : null;
        List<PromptFile> files =
                advice == null || all.size() == 1
                        ? all
                        : all.stream().filter(f -> f != advice).toList();
        int last = root.path("steps").size() - 1;
        int k = 0;
        for (JsonNode s : root.path("steps")) {
            if (s instanceof ObjectNode step) {
                String path =
                        advice != null && k == last && k > 0
                                ? advice.path()
                                : files.get(Math.min(k, files.size() - 1)).path();
                step.put("path", path);
                String name = path.substring(path.lastIndexOf('/') + 1);
                step.put(
                        "symbol",
                        name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name);
                k++;
            }
        }
        return JSON.writeValueAsString(root);
    }
}
