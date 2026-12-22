package com.vibenote.coverletter;

import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import com.vibenote.interview.CoverLetterInterviewQuestion;
import com.vibenote.interview.InterviewEvidence;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * 자소서 면접 질문(FR-1f AC67)의 입력 문장 고르기·프롬프트 블록·응답 검증. 상태가 없는 순수 함수라 LLM 없이 테스트한다.
 *
 * <p>강조 문장 = 코드와 관련된 문장({@code NOT_CODE} 제외) 가운데 확인됨 → 일부 → 못 찾음 순으로 최대 3개.
 */
final class CoverLetterQuestionPrompts {

    static final int MAX_SENTENCES = 3;
    static final int MAX_QUESTIONS = 3;
    static final int MAX_QUESTION_CHARS = 300;
    static final int MAX_KEY_POINTS = 5;
    static final int MAX_KEY_POINT_CHARS = 200;

    private CoverLetterQuestionPrompts() {}

    /**
     * 질문을 만들 문장 하나.
     *
     * @param no 자소서 문장 번호 (1부터)
     * @param text 원문을 저장했으면 그 문장, 아니면 AI가 줄인 주장 요약
     */
    record Picked(
            int no,
            String text,
            CoverLetterLabel label,
            List<InterviewEvidence> evidence,
            List<Long> conceptIds) {}

    /** DONE CHECK 검증에서 강조 문장을 고른다. 코드와 관련된 문장이 없으면 빈 목록. */
    static List<Picked> pick(CoverLetterCheck check) {
        if (check.getResult() == null || check.getResult().sentences() == null) {
            return List.of();
        }
        return check.getResult().sentences().stream()
                .filter(s -> s.label() != null && s.label() != CoverLetterLabel.NOT_CODE)
                .sorted(
                        Comparator.comparingInt(
                                        (CoverLetterResult.Sentence s) -> s.label().ordinal())
                                .thenComparingInt(CoverLetterResult.Sentence::no))
                .limit(MAX_SENTENCES)
                .map(
                        s ->
                                new Picked(
                                        s.no(),
                                        text(check, s),
                                        s.label(),
                                        s.evidence() == null ? List.of() : s.evidence(),
                                        s.conceptIds() == null ? List.of() : s.conceptIds()))
                .toList();
    }

    /** 문장 글: 원문을 저장했으면 나눈 문장, 아니면(또는 번호가 어긋나면) 주장 요약. */
    static String text(CoverLetterCheck check, CoverLetterResult.Sentence sentence) {
        if (check.isSaveOriginal() && check.getOriginalText() != null) {
            List<String> split = CoverLetterSentences.split(check.getOriginalText());
            if (sentence.no() >= 1 && sentence.no() <= split.size()) {
                return split.get(sentence.no() - 1);
            }
        }
        return sentence.claim();
    }

    /** 문장마다 {@code <<<SENTENCE n label=…>>>}과 근거 위치 (코드 원문은 보내지 않는다). n은 고른 순서(1부터). */
    static String block(List<Picked> picked) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < picked.size(); i++) {
            Picked p = picked.get(i);
            int n = i + 1;
            out.append("<<<SENTENCE ")
                    .append(n)
                    .append(" label=")
                    .append(p.label())
                    .append(">>>\n");
            out.append(ExplainPrompts.escapeDelimiters(p.text())).append('\n');
            out.append("<<<END SENTENCE ").append(n).append(">>>\n");
            if (p.evidence().isEmpty()) {
                out.append("근거 위치: 없음\n");
            } else {
                for (InterviewEvidence e : p.evidence()) {
                    out.append("근거 위치: ")
                            .append(ExplainPrompts.escapeDelimiters(e.path().replace('\n', ' ')))
                            .append(':')
                            .append(e.startLine())
                            .append('-')
                            .append(e.endLine())
                            .append('\n');
                }
            }
            out.append('\n');
        }
        return out.toString().strip();
    }

    /**
     * 응답을 검증해 면접 질문으로 바꾼다. 문장 번호가 범위 밖이거나 글·핵심 포인트가 빈 질문은 버리고, 같은 질문은 한 번만, 앞에서 3개. 쓸 수 있는 질문이 3개가
     * 안 되면 형식 오류다 (재시도 1회 뒤 FAILED라 다시 요청할 수 있다. 일부만 저장하고 DONE이 되면 채울 길이 없다, Codex P1).
     */
    static List<CoverLetterInterviewQuestion> parse(
            JsonNode root, long checkId, List<Picked> picked) {
        JsonNode list = root.get("questions");
        if (list == null || !list.isArray()) {
            throw new InvalidResponseException("questions가 배열이 아님");
        }
        List<CoverLetterInterviewQuestion> questions = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (JsonNode node : list) {
            if (questions.size() == MAX_QUESTIONS) {
                break;
            }
            JsonNode index = node.get("sentenceIndex");
            if (index == null || !index.isInt()) {
                throw new InvalidResponseException("sentenceIndex가 정수가 아님");
            }
            String question = LlmJsonCall.text(node, "question").strip();
            List<String> keyPoints = keyPoints(node.get("keyPoints"));
            if (index.asInt() < 1
                    || index.asInt() > picked.size()
                    || question.isEmpty()
                    || keyPoints.isEmpty()
                    || !seen.add(question)) {
                continue;
            }
            Picked from = picked.get(index.asInt() - 1);
            questions.add(
                    new CoverLetterInterviewQuestion(
                            0,
                            checkId,
                            from.no(),
                            LlmJsonCall.cut(question, MAX_QUESTION_CHARS),
                            keyPoints,
                            from.evidence(),
                            from.conceptIds()));
        }
        if (questions.size() < MAX_QUESTIONS) {
            throw new InvalidResponseException("쓸 수 있는 질문이 3개가 아님: " + questions.size());
        }
        return List.copyOf(questions);
    }

    private static List<String> keyPoints(JsonNode node) {
        if (node == null || !node.isArray()) {
            throw new InvalidResponseException("keyPoints가 배열이 아님");
        }
        List<String> points = new ArrayList<>();
        for (JsonNode p : node) {
            if (points.size() == MAX_KEY_POINTS) {
                break;
            }
            if (p.isString() && !p.asString().isBlank()) {
                points.add(LlmJsonCall.cut(p.asString().strip(), MAX_KEY_POINT_CHARS));
            }
        }
        return points;
    }
}
