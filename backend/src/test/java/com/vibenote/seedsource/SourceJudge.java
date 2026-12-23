package com.vibenote.seedsource;

import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmResponse;
import com.vibenote.llm.LlmStage;
import com.vibenote.seedsource.PassageSelector.Passage;
import com.vibenote.seedsource.SentenceSplitter.Sentence;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * GMS로 카드 문장마다 근거를 판정한다 (K-3b AC5·AC6). 카드 문장을 {@link #CHUNK}개씩 나눠 조각마다 1회 {@link
 * LlmStage#SEED_SOURCE}로 부르고 (K-3c 2회차), 문장 번호가 빠지거나 겹치거나 없는 단락 번호를 가리키면 그 조각만 한 번 더 묻는다. 또 틀리면 판정
 * 실패다. 호출 자체가 실패하면 다시 묻지 않는다(크레딧).
 */
final class SourceJudge {

    /**
     * 판정 방식 버전. 프롬프트({@code seedsource/judge.md})·문장 나누기({@link SentenceSplitter})·본문 추출·단락
     * 고르기({@link PageExtractor}·{@link PassageSelector})를 바꿔 판정 입력이 달라지면 올린다. source-check.json의
     * promptVersion이 다르면 다시 판정한다 (AC8. 카드·페이지 해시만으로는 이 코드의 변경을 알 수 없다)
     */
    static final String PROMPT_VERSION = "seed-source-v3";

    /** 한 번에 판정하는 최대 문장 수 (K-3c 2회차, spec 9절. v2에서 50~90문장 카드가 판정 실패 29장을 냈다) */
    static final int CHUNK = 30;

    static final String SUPPORTED = "SUPPORTED";
    static final String CONTRADICTED = "CONTRADICTED";
    static final String NOT_FOUND = "NOT_FOUND";

    /** 공식 문서로 확인할 대상이 아닌 학습 조언·권장·비유 문장 (K-3c AC1). 근거 단락이 없어도 되고 근거 없음 비율의 분모에서 뺀다 */
    static final String ADVICE = "ADVICE";

    /** 판정 값. 스키마 {@code llm-schemas/seed_source.json} enum과 같아야 한다 (SourceJudgeTest AC1) */
    static final Set<String> VERDICTS = Set.of(SUPPORTED, CONTRADICTED, NOT_FOUND, ADVICE);

    static final int MAX_REASON = 100;
    private static final int ATTEMPTS = 2;

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    /**
     * @param no 카드 문장 번호 (1부터)
     * @param verdict SUPPORTED·CONTRADICTED·NOT_FOUND·ADVICE
     * @param passages 근거 단락 번호 (NOT_FOUND면 빈 목록, ADVICE는 적었으면 그대로)
     */
    record Verdict(int no, String verdict, List<Integer> passages, String reason) {}

    /**
     * @param verdicts 문장 번호 순. 판정 실패면 빈 목록
     * @param failure 판정 실패 이유 (성공이면 null)
     * @param model 응답한 모델 (마지막 응답)
     * @param calls 부른 횟수
     */
    record Judgement(
            List<Verdict> verdicts,
            String failure,
            String model,
            int inputTokens,
            int outputTokens,
            int calls) {

        static Judgement failed(String failure, int calls) {
            return new Judgement(List.of(), failure, null, 0, 0, calls);
        }
    }

    private final LlmClient client;
    private final String template;

    SourceJudge(LlmClient client) {
        this.client = client;
        this.template = resource("seedsource/judge.md");
    }

    /**
     * 카드 문장을 최대 {@link #CHUNK}개씩 나눠 조각마다 부르고, 조각 안 번호(1부터)를 카드 문장 번호로 되돌려 합친다 (K-3c 2회차, spec 9절).
     * 문장이 많으면 모델이 문장 번호를 단락 번호 자리에 적어 판정 실패가 났다. 단락은 조각마다 카드 단위로 고른 같은 목록(번호 그대로)을 보낸다. 조각 하나라도 재시도
     * 뒤 실패하면 카드 판정 실패이고 뒤 조각은 부르지 않는다(크레딧).
     */
    Judgement judge(SeedCard card, List<Sentence> sentences, List<Passage> passages) {
        return judge(card, sentences, passages, () -> {});
    }

    /**
     * {@code pause}는 이 카드 안의 판정 호출 사이(조각 경계·형식 오류 재시도)마다 부른다. 첫 호출 앞에는 부르지 않는다 (카드 사이 대기는 {@link
     * SourceCheckJob}이 한다). {@code -PpauseMs}가 조각이 여럿인 카드에도 적용되게 한다 (Codex 리뷰, PR #289)
     */
    Judgement judge(
            SeedCard card, List<Sentence> sentences, List<Passage> passages, Runnable pause) {
        boolean[] called = {false};
        Runnable beforeCall =
                () -> {
                    if (called[0]) pause.run();
                    called[0] = true;
                };
        int chunks = chunkCount(sentences.size());
        List<Verdict> verdicts = new ArrayList<>();
        String model = null;
        int in = 0;
        int out = 0;
        int calls = 0;
        for (int c = 0; c < chunks; c++) {
            int from = c * CHUNK;
            List<Sentence> part = sentences.subList(from, Math.min(from + CHUNK, sentences.size()));
            Judgement j = judgeChunk(card, renumber(part), passages, beforeCall);
            if (j.model() != null) model = j.model();
            in += j.inputTokens();
            out += j.outputTokens();
            calls += j.calls();
            if (j.failure() != null) {
                String where = chunks > 1 ? "조각 %d/%d: ".formatted(c + 1, chunks) : "";
                return new Judgement(List.of(), where + j.failure(), model, in, out, calls);
            }
            for (Verdict v : j.verdicts()) {
                int no = part.get(v.no() - 1).no();
                verdicts.add(new Verdict(no, v.verdict(), v.passages(), v.reason()));
            }
        }
        return new Judgement(List.copyOf(verdicts), null, model, in, out, calls);
    }

    /** 카드 문장 n개를 판정하는 호출 수 (재시도 제외). 예상 호출 수에 쓴다 */
    static int chunkCount(int sentenceCount) {
        return Math.max(1, (sentenceCount + CHUNK - 1) / CHUNK);
    }

    private static List<Sentence> renumber(List<Sentence> part) {
        List<Sentence> out = new ArrayList<>(part.size());
        for (int i = 0; i < part.size(); i++) {
            Sentence s = part.get(i);
            out.add(new Sentence(s.section(), i + 1, s.text()));
        }
        return out;
    }

    /** 조각 하나(문장 번호 1부터)를 판정한다. 형식이 틀리면 한 번 더 묻고, 호출 자체가 실패하면 다시 묻지 않는다 */
    private Judgement judgeChunk(
            SeedCard card, List<Sentence> sentences, List<Passage> passages, Runnable beforeCall) {
        String prompt = prompt(card, sentences, passages);
        String failure = null;
        String model = null;
        int in = 0;
        int out = 0;
        int calls = 0;
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            LlmResponse res;
            beforeCall.run();
            calls++;
            try {
                res = client.complete(new LlmRequest(LlmStage.SEED_SOURCE, null, prompt));
            } catch (RuntimeException e) {
                return new Judgement(List.of(), "호출 실패: " + e.getMessage(), model, in, out, calls);
            }
            model = res.model();
            in += res.inputTokens();
            out += res.outputTokens();
            List<String> errors = new ArrayList<>();
            List<Verdict> verdicts =
                    parse(res.content(), sentences.size(), passages.size(), errors);
            if (errors.isEmpty()) {
                return new Judgement(verdicts, null, model, in, out, calls);
            }
            failure = String.join(", ", errors);
        }
        return new Judgement(List.of(), failure, model, in, out, calls);
    }

    String prompt(SeedCard card, List<Sentence> sentences, List<Passage> passages) {
        StringBuilder s = new StringBuilder();
        for (Sentence sentence : sentences) {
            s.append(sentence.no()).append(". ").append(sentence.text()).append('\n');
        }
        StringBuilder p = new StringBuilder();
        for (Passage passage : passages) {
            if (!p.isEmpty()) p.append("\n\n");
            p.append('[').append(passage.no()).append("] ").append(defang(passage.text()));
        }
        return template.replace("{{name}}", card.name())
                .replace("{{category}}", card.category())
                .replace("{{sentences}}", s.toString().strip())
                // 외부 본문(passages)은 마지막에 넣어 본문 속 {{…}}가 다시 치환되지 않게 한다
                .replace("{{passageCount}}", String.valueOf(passages.size()))
                .replace("{{passages}}", p.toString());
    }

    /** 외부 페이지 본문이 구분자를 흉내 내 본문 밖(지시 영역)으로 빠져나가지 못하게 구분자 글자를 지운다 */
    static String defang(String text) {
        // 겹쳐 쓴 것(<<<<<<DOCUMENT)도 한 번에 지운다 (replace 한 번이면 <<<DOCUMENT가 남는다)
        return text.replaceAll("<{3,}DOCUMENT", "<DOCUMENT")
                .replaceAll("DOCUMENT>{3,}", "DOCUMENT>");
    }

    /** 응답 JSON을 검증해 문장 번호 순으로 돌려준다. 문제는 errors에 모은다 */
    static List<Verdict> parse(
            String content, int sentenceCount, int passageCount, List<String> errors) {
        JsonNode root;
        try {
            root = JSON.readTree(content == null ? "" : content);
        } catch (JacksonException e) {
            errors.add("JSON 아님");
            return List.of();
        }
        JsonNode items = root == null ? null : root.path("sentences");
        if (items == null || !items.isArray()) {
            errors.add("sentences 배열 없음");
            return List.of();
        }
        Verdict[] byNo = new Verdict[sentenceCount + 1];
        for (JsonNode item : items) {
            int no = item.path("no").asInt(-1);
            String verdict = item.path("verdict").asString("");
            if (no < 1 || no > sentenceCount) {
                errors.add("없는 문장 번호 " + no);
                continue;
            }
            if (byNo[no] != null) {
                errors.add("문장 번호 중복 " + no);
                continue;
            }
            if (!VERDICTS.contains(verdict)) {
                errors.add(no + "번 판정 값 오류 " + verdict);
                continue;
            }
            List<Integer> refs = new ArrayList<>();
            Set<Integer> seen = new HashSet<>();
            for (JsonNode ref : item.path("passages")) {
                int n = ref.asInt(-1);
                if (n < 1 || n > passageCount) errors.add("없는 단락 번호 " + n);
                else if (seen.add(n)) refs.add(n);
            }
            // 근거 있음·어긋남은 근거 단락을 가리켜야 한다 (일반 지식으로 SUPPORTED를 주는 것을 구조로 막는다)
            // ADVICE는 문서로 확인할 대상이 아니라 근거 단락이 없어도 된다 (K-3c AC1)
            if ((SUPPORTED.equals(verdict) || CONTRADICTED.equals(verdict)) && refs.isEmpty()) {
                errors.add(no + "번 " + verdict + "에 근거 단락 없음");
            }
            String reason = item.path("reason").asString("").strip();
            if (reason.length() > MAX_REASON) reason = reason.substring(0, MAX_REASON);
            byNo[no] =
                    new Verdict(
                            no,
                            verdict,
                            NOT_FOUND.equals(verdict) ? List.of() : List.copyOf(refs),
                            reason);
        }
        List<Verdict> out = new ArrayList<>();
        for (int no = 1; no <= sentenceCount; no++) {
            if (byNo[no] == null) errors.add("문장 번호 누락 " + no);
            else out.add(byNo[no]);
        }
        return out;
    }

    /** AC6 플래그 이유. 빈 목록이면 플래그가 아니다 */
    static List<String> flagReasons(boolean open, String openNote, Judgement judgement) {
        List<String> reasons = new ArrayList<>();
        if (!open) {
            reasons.add("열리지 않음: " + openNote);
            return reasons;
        }
        if (judgement == null) return reasons;
        if (judgement.failure() != null) {
            reasons.add("판정 실패: " + judgement.failure());
            return reasons;
        }
        List<Verdict> v = judgement.verdicts();
        long contradicted = v.stream().filter(x -> CONTRADICTED.equals(x.verdict())).count();
        long notFound = v.stream().filter(x -> NOT_FOUND.equals(x.verdict())).count();
        long advice = v.stream().filter(x -> ADVICE.equals(x.verdict())).count();
        if (contradicted > 0) reasons.add("어긋남 " + contradicted);
        // 근거 없음 / (판정 문장 - ADVICE) >= 30% (K-3c AC2. 정수로 비교해 경계 오차가 없게, 분모 0이면 이 규칙은 플래그를 내지 않는다)
        long denominator = v.size() - advice;
        if (notFound > 0 && denominator > 0 && notFound * 10 >= denominator * 3) {
            reasons.add("근거 없음 " + notFound + "/" + denominator);
        }
        return reasons;
    }

    static String resource(String path) {
        try (InputStream in = SourceJudge.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("리소스 없음: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
