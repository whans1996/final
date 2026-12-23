package com.vibenote.interview;

import com.vibenote.analysis.AnalysisSourceService;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.analysis.explain.PromptTemplates;
import com.vibenote.analysis.qa.ChunkRetriever;
import com.vibenote.analysis.qa.CodeChunk;
import com.vibenote.analysis.qa.QaFile;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmClient;
import com.vibenote.llm.LlmRequest;
import com.vibenote.llm.LlmStage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * 면접 답변을 내 코드와 대조한다 (FR-1e AC53~AC57): {@code INTERVIEW_CLAIMS}로 주장 최대 5개 → 주장마다 저장소에서 조각 검색 →
 * {@code INTERVIEW_MATCH}로 판정·왜·트레이드오프·꼬리 질문 → 코드 검사(AC55)와 점수(AC56).
 *
 * <p>실패해도 피드백은 DONE으로 남아야 하므로 {@link #match}는 예외를 던지지 않고 empty를 돌려준다. {@code @Transactional} 안에서
 * 부르지 않는다.
 */
@Component
public class InterviewMatchService {

    private static final Logger log = LoggerFactory.getLogger(InterviewMatchService.class);

    static final int MAX_CLAIMS = 5;
    static final int CHUNKS_PER_CLAIM = 2;
    static final int MAX_PROMPT_CHARS = 15_000;
    static final int MAX_CLAIM_CHARS = 200;
    static final int MAX_REASON_CHARS = 300;
    static final int MAX_TIP_CHARS = 200;
    static final int MAX_FOLLOW_UP_CHARS = 200;

    /** 자소서 질문이 아닐 때 프롬프트의 자소서 문장 자리에 넣는 말 (FR-1f AC68). */
    static final String NO_COVER_LETTER = "(자기소개서 문장 없음)";

    private final LlmClient llm;
    private final PromptTemplates templates;
    private final AnalysisSourceService sources;

    public InterviewMatchService(
            LlmClient llm, PromptTemplates templates, AnalysisSourceService sources) {
        this.llm = llm;
        this.templates = templates;
        this.sources = sources;
    }

    /**
     * @param question 답한 질문 글 (꼬리 답이면 꼬리 질문)
     * @return 대조 결과. LLM 실패·형식 오류·예산 초과면 empty (피드백만 남긴다)
     */
    public Optional<InterviewMatch> match(
            InterviewAnswer answer, String question, long analysisId, Level level) {
        return match(answer, question, analysisId, level, null);
    }

    /**
     * @param coverLetterSentence 자소서 질문이면 그 질문이 나온 자소서 문장 (FR-1f AC68). 아니면 null이고 {@code
     *     consistency}는 남기지 않는다
     */
    public Optional<InterviewMatch> match(
            InterviewAnswer answer,
            String question,
            long analysisId,
            Level level,
            String coverLetterSentence) {
        try {
            return Optional.ofNullable(
                    run(answer, question, analysisId, level, coverLetterSentence));
        } catch (RuntimeException e) {
            log.warn("면접 답 {}: 코드 대조 실패, 피드백만 남긴다 ({})", answer.getId(), e.toString());
            return Optional.empty();
        }
    }

    private InterviewMatch run(
            InterviewAnswer answer,
            String question,
            long analysisId,
            Level level,
            String coverLetterSentence) {
        boolean withCoverLetter = coverLetterSentence != null && !coverLetterSentence.isBlank();
        String q = ExplainPrompts.escapeDelimiters(question);
        String a = ExplainPrompts.escapeDelimiters(answer.getAnswer());
        LlmRequest claimsRequest =
                new LlmRequest(
                        LlmStage.INTERVIEW_CLAIMS,
                        level,
                        templates.render(
                                LlmStage.INTERVIEW_CLAIMS, Map.of("question", q, "answer", a)),
                        answer.getUserId(),
                        analysisId);
        Optional<List<Claim>> claims =
                LlmJsonCall.call(llm, claimsRequest, InterviewMatchService::parseClaims);
        if (claims.isEmpty()) {
            log.warn("면접 답 {}: 주장 뽑기 형식 오류가 두 번 나 대조를 건너뛴다", answer.getId());
            return null;
        }
        List<QaFile> files = claims.get().isEmpty() ? List.of() : sources.findAllFiles(analysisId);
        List<List<CodeChunk>> found = search(claims.get(), files);
        LlmRequest matchRequest =
                new LlmRequest(
                        LlmStage.INTERVIEW_MATCH,
                        level,
                        templates.render(
                                LlmStage.INTERVIEW_MATCH,
                                Map.of(
                                        "question",
                                        q,
                                        "answer",
                                        a,
                                        "claims",
                                        claimsBlock(claims.get(), found),
                                        "coverLetter",
                                        withCoverLetter
                                                ? ExplainPrompts.escapeDelimiters(
                                                        coverLetterSentence.strip())
                                                : NO_COVER_LETTER)),
                        answer.getUserId(),
                        analysisId);
        Optional<InterviewMatch> result =
                LlmJsonCall.call(
                        llm,
                        matchRequest,
                        root ->
                                parseMatch(
                                        root,
                                        claims.get(),
                                        found,
                                        answer.getSource(),
                                        answer.getDelivery(),
                                        withCoverLetter));
        if (result.isEmpty()) {
            log.warn("면접 답 {}: 대조 형식 오류가 두 번 나 대조를 건너뛴다", answer.getId());
        }
        return result.orElse(null);
    }

    /** 뽑은 주장과 검색어. */
    record Claim(String text, String query) {}

    static List<Claim> parseClaims(JsonNode root) {
        JsonNode list = root.get("claims");
        if (list == null || !list.isArray()) {
            throw new InvalidResponseException("claims가 배열이 아님");
        }
        List<Claim> claims = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (JsonNode node : list) {
            if (claims.size() == MAX_CLAIMS) {
                break;
            }
            String text = LlmJsonCall.text(node, "text").strip();
            String query = LlmJsonCall.text(node, "query").strip();
            if (text.isEmpty() || !seen.add(text)) {
                continue;
            }
            claims.add(
                    new Claim(
                            LlmJsonCall.cut(text, MAX_CLAIM_CHARS),
                            LlmJsonCall.cut(query, MAX_CLAIM_CHARS)));
        }
        return claims;
    }

    /** 주장마다 검색어·주장 글로 조각을 2개까지 찾는다. 프롬프트가 15,000자를 넘지 않게 넘치는 조각은 뺀다. */
    static List<List<CodeChunk>> search(List<Claim> claims, List<QaFile> files) {
        List<List<CodeChunk>> found = new ArrayList<>();
        int chars = 0;
        for (Claim claim : claims) {
            Set<String> terms = ChunkRetriever.terms(claim.query() + " " + claim.text(), null);
            List<CodeChunk> picked = new ArrayList<>();
            for (CodeChunk chunk : ChunkRetriever.rank(files, terms, CHUNKS_PER_CLAIM)) {
                if (chars + chunk.text().length() > MAX_PROMPT_CHARS) {
                    continue;
                }
                picked.add(chunk);
                chars += chunk.text().length();
            }
            found.add(picked);
        }
        return found;
    }

    /**
     * 주장마다 {@code <<<CLAIM n>>>}과 그 조각({@code <<<CHUNK n.m fileId=… path=… lines=s-e>>>}, 줄 번호 붙은
     * 원문).
     */
    static String claimsBlock(List<Claim> claims, List<List<CodeChunk>> found) {
        if (claims.isEmpty()) {
            return "(뽑은 주장 없음)";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < claims.size(); i++) {
            int no = i + 1;
            out.append("<<<CLAIM ").append(no).append(">>>\n");
            out.append(ExplainPrompts.escapeDelimiters(claims.get(i).text())).append('\n');
            out.append("<<<END CLAIM ").append(no).append(">>>\n");
            List<CodeChunk> chunks = found.get(i);
            if (chunks.isEmpty()) {
                out.append("(이 주장에 맞는 코드 조각을 찾지 못함)\n");
            }
            for (int k = 0; k < chunks.size(); k++) {
                CodeChunk c = chunks.get(k);
                String tag = no + "." + (k + 1);
                out.append("<<<CHUNK ")
                        .append(tag)
                        .append(" fileId=")
                        .append(c.fileId())
                        .append(" path=")
                        .append(ExplainPrompts.escapeDelimiters(c.path().replace('\n', ' ')))
                        .append(" lines=")
                        .append(c.startLine())
                        .append('-')
                        .append(c.endLine())
                        .append(">>>\n");
                String[] lines = c.text().split("\n", -1);
                for (int j = 0; j < lines.length; j++) {
                    out.append(c.startLine() + j)
                            .append("| ")
                            .append(ExplainPrompts.escapeDelimiters(lines[j]))
                            .append('\n');
                }
                out.append("<<<END CHUNK ").append(tag).append(">>>\n");
            }
            out.append('\n');
        }
        return out.toString().strip();
    }

    static InterviewMatch parseMatch(
            JsonNode root,
            List<Claim> claims,
            List<List<CodeChunk>> found,
            AnswerSource source,
            AnswerDelivery delivery) {
        return parseMatch(root, claims, found, source, delivery, false);
    }

    /**
     * @param withCoverLetter 자소서 문장을 함께 보냈는지 (FR-1f AC68). 아니면 LLM이 무엇을 적든 {@code consistency}는
     *     null
     */
    static InterviewMatch parseMatch(
            JsonNode root,
            List<Claim> claims,
            List<List<CodeChunk>> found,
            AnswerSource source,
            AnswerDelivery delivery,
            boolean withCoverLetter) {
        JsonNode verdicts = root.get("verdicts");
        if (verdicts == null || !verdicts.isArray()) {
            throw new InvalidResponseException("verdicts가 배열이 아님");
        }
        Map<Integer, AnswerClaim> judged = new HashMap<>();
        for (JsonNode v : verdicts) {
            JsonNode no = v.get("claim");
            if (no == null || !no.isInt()) {
                throw new InvalidResponseException("claim이 정수가 아님");
            }
            int index = no.asInt() - 1;
            if (index < 0 || index >= claims.size() || judged.containsKey(index)) {
                continue;
            }
            ClaimVerdict verdict = verdict(LlmJsonCall.text(v, "verdict"));
            String reason =
                    LlmJsonCall.cut(LlmJsonCall.text(v, "reason").strip(), MAX_REASON_CHARS);
            InterviewEvidence evidence = null;
            if (verdict == ClaimVerdict.SUPPORTED) {
                // AC55: 줄 범위가 그 주장에 보여 준 조각 밖이면 근거 일치는 코드가 NOT_FOUND로 판정한다
                evidence = locate(v, found.get(index));
                if (evidence == null) {
                    verdict = ClaimVerdict.NOT_FOUND;
                }
            }
            judged.put(index, new AnswerClaim(claims.get(index).text(), verdict, evidence, reason));
        }
        List<AnswerClaim> result = new ArrayList<>();
        for (int i = 0; i < claims.size(); i++) {
            result.add(
                    judged.getOrDefault(
                            i,
                            new AnswerClaim(
                                    claims.get(i).text(),
                                    ClaimVerdict.NOT_FOUND,
                                    null,
                                    "코드에서 근거를 확인하지 못했어요.")));
        }
        JsonNode why = object(root, "why");
        JsonNode tradeoff = object(root, "tradeoff");
        int whyScore = whyScore(why, result);
        int tradeoffScore = tradeoffScore(tradeoff);
        Double evidenceScore = AnswerScoring.evidence(result);
        Integer deliveryScore = AnswerScoring.delivery(source, delivery);
        AnswerRubric rubric =
                new AnswerRubric(
                        evidenceScore,
                        whyScore,
                        tradeoffScore,
                        deliveryScore,
                        AnswerScoring.total(evidenceScore, whyScore, tradeoffScore, deliveryScore),
                        tip(why),
                        tip(tradeoff),
                        withCoverLetter ? consistency(root) : null);
        String followUpQuestion = null;
        InterviewEvidence followUpEvidence = null;
        JsonNode followUp = root.get("followUp");
        if (followUp != null && followUp.isObject()) {
            String text = LlmJsonCall.text(followUp, "question").strip();
            List<CodeChunk> all = found.stream().flatMap(List::stream).toList();
            InterviewEvidence at = locate(followUp, all);
            // AC57: 근거 줄이 보여 준 조각 안일 때만 코드에서 만든 꼬리 질문으로 쓴다
            if (!text.isEmpty() && at != null) {
                followUpQuestion = LlmJsonCall.cut(text, MAX_FOLLOW_UP_CHARS);
                followUpEvidence = at;
            }
        }
        return new InterviewMatch(List.copyOf(result), rubric, followUpQuestion, followUpEvidence);
    }

    /** SAME·PARTIAL·DIFFERENT만 남긴다. NONE이거나 없거나 다른 값이면 판단하지 못한 것으로 보고 null (대조 전체를 버리지 않는다). */
    private static CoverLetterConsistency consistency(JsonNode root) {
        JsonNode node = root.get("consistency");
        if (node == null || !node.isString()) {
            return null;
        }
        try {
            return CoverLetterConsistency.valueOf(node.asString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static ClaimVerdict verdict(String value) {
        try {
            return ClaimVerdict.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new InvalidResponseException("verdict 값이 아님: " + value);
        }
    }

    /** fileId·줄 범위가 조각 하나 안에 있으면 그 위치, 아니면 null. */
    private static InterviewEvidence locate(JsonNode node, List<CodeChunk> chunks) {
        JsonNode fileId = node.get("fileId");
        JsonNode start = node.get("startLine");
        JsonNode end = node.get("endLine");
        if (fileId == null
                || !fileId.isIntegralNumber()
                || start == null
                || !start.isInt()
                || end == null
                || !end.isInt()) {
            return null;
        }
        for (CodeChunk c : chunks) {
            if (c.fileId() == fileId.asLong() && c.contains(start.asInt(), end.asInt())) {
                return new InterviewEvidence(c.fileId(), c.path(), start.asInt(), end.asInt());
            }
        }
        return null;
    }

    private static JsonNode object(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isObject()) {
            throw new InvalidResponseException(field + "가 객체가 아님");
        }
        return node;
    }

    /** 까닭을 말하지 않았거나 주장이 모두 코드와 반대인 답이 받을 수 있는 가장 높은 "왜" 점수 (UX-17). */
    static final int MAX_WHY_WITHOUT_REASON = 2;

    /**
     * "왜" 점수 (UX-17). 모델이 코드를 보고 짐작한 까닭으로 높은 점수를 주지 않게, 답에서 까닭을 말한 부분({@code reasonQuote})이 없거나 확인한
     * 주장이 모두 코드와 반대면 {@value #MAX_WHY_WITHOUT_REASON}점까지만 준다. {@code reasonQuote}가 없는 이전 형식은 그대로
     * 둔다.
     */
    private static int whyScore(JsonNode why, List<AnswerClaim> claims) {
        int score = score(why);
        boolean noReason = why.has("reasonQuote") && !quoted(why, "reasonQuote");
        return noReason ? Math.min(score, MAX_WHY_WITHOUT_REASON) : capWhy(score, claims);
    }

    /** 확인한 주장이 모두 코드와 반대면 {@value #MAX_WHY_WITHOUT_REASON}점까지만 준다. */
    static int capWhy(int score, List<AnswerClaim> claims) {
        boolean allWrong =
                !claims.isEmpty()
                        && claims.stream().allMatch(c -> c.verdict() == ClaimVerdict.CONTRADICTED);
        return allWrong ? Math.min(score, MAX_WHY_WITHOUT_REASON) : score;
    }

    /** 다른 방법을 말하지 않은 답이 받을 수 있는 가장 높은 점수와, 고르지 않은 이유까지 말한 답이 받을 가장 낮은 점수 (UX-17). */
    static final int MAX_TRADEOFF_WITHOUT_OTHER = 1;

    static final int MIN_TRADEOFF_WITH_REASON = 4;

    /**
     * 트레이드오프 점수 (UX-17). 가운데 점수로 몰리지 않게 답에서 옮긴 두 부분으로 구간을 정한다: 다른 방법({@code otherWay})이 없으면 {@value
     * #MAX_TRADEOFF_WITHOUT_OTHER}점까지, 고르지 않은 이유({@code whyNot})까지 있으면 {@value
     * #MIN_TRADEOFF_WITH_REASON}점부터다. 두 값이 없는 이전 형식은 그대로 둔다.
     */
    private static int tradeoffScore(JsonNode tradeoff) {
        int score = score(tradeoff);
        if (!tradeoff.has("otherWay")) {
            return score;
        }
        if (!quoted(tradeoff, "otherWay")) {
            return Math.min(score, MAX_TRADEOFF_WITHOUT_OTHER);
        }
        return quoted(tradeoff, "whyNot") ? Math.max(score, MIN_TRADEOFF_WITH_REASON) : score;
    }

    private static boolean quoted(JsonNode node, String field) {
        return !node.path(field).asString("").isBlank();
    }

    private static int score(JsonNode node) {
        JsonNode s = node.get("score");
        if (s == null || !s.isInt() || s.asInt() < 0 || s.asInt() > AnswerScoring.MAX_ITEM) {
            throw new InvalidResponseException("score가 0~5 정수가 아님");
        }
        return s.asInt();
    }

    private static String tip(JsonNode node) {
        String tip = LlmJsonCall.text(node, "tip").strip();
        return tip.isEmpty() ? null : LlmJsonCall.cut(tip, MAX_TIP_CHARS);
    }
}
