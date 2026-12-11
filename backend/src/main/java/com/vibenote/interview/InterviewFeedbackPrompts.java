package com.vibenote.interview;

import static com.vibenote.analysis.explain.ExplainPrompts.escapeDelimiters;

import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.concept.ConceptStatus;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 면접 답변 피드백 프롬프트의 입력 조각 (I-1b AC2, 5.2절). 질문 → 핵심 포인트 → 관련 개념 → 근거 코드 → 내 답 순서로 채우고, 응답 검증에 쓸 핵심
 * 포인트 수와 개념 id 집합을 함께 돌려준다.
 */
public final class InterviewFeedbackPrompts {

    static final String NONE = "(없음)";

    private static final String FOOTER = "\n<<<END EVIDENCE>>>";

    /** {@link ExplainPrompts#truncate}가 붙이는 "// ... (이하 n자 생략)" 줄의 자리. */
    private static final int TRUNCATION_ROOM = 40;

    private static final Map<InterviewCategory, String> CATEGORY_LABELS =
            Map.of(
                    InterviewCategory.STRUCTURE, "구조",
                    InterviewCategory.TECH_CHOICE, "기술 선택 이유",
                    InterviewCategory.FLOW, "핵심 흐름",
                    InterviewCategory.LIMITATION, "한계와 개선",
                    InterviewCategory.NOT_MINE, "내가 안 만든 부분");

    private InterviewFeedbackPrompts() {}

    /**
     * @param question {@code [범주] 질문}
     * @param keyPoints {@code 1. …} 번호 목록
     * @param concepts {@code id | name | contextNote} 줄. 없으면 {@link #NONE}
     * @param evidence 줄 번호를 붙여 구분자로 감싼 근거 코드. 없으면 {@link #NONE}
     * @param answer 구분자를 바꿔 넣은 내 답
     * @param keyPointCount 핵심 포인트 수. 응답의 {@code coveredPoints}는 1..이 수 안에서만 받는다
     * @param conceptIds 개념 목록에 넣은 카드 id. 응답의 개념 번호는 이 안에서만 받는다
     * @param answerText 구분자를 바꾸기 전 내 답 원문. 응답의 인용(quote)이 여기 있는지 본다 (#460 I-2)
     */
    public record Input(
            String question,
            String keyPoints,
            String concepts,
            String evidence,
            String answer,
            int keyPointCount,
            Set<Long> conceptIds,
            String answerText) {

        public Input(
                String question,
                String keyPoints,
                String concepts,
                String evidence,
                String answer,
                int keyPointCount,
                Set<Long> conceptIds) {
            this(
                    question,
                    keyPoints,
                    concepts,
                    evidence,
                    answer,
                    keyPointCount,
                    conceptIds,
                    answer);
        }
    }

    /**
     * @param question 피드백할 질문
     * @param files 분석의 선별 파일 (근거 원문)
     * @param linked 분석에 연결된 개념 (숨김 포함, 여기서 거른다)
     * @param answer 내 답
     */
    public static Input input(
            InterviewQuestionRow question,
            List<AnalysisFile> files,
            List<LinkedConcept> linked,
            String answer,
            InterviewFeedbackProperties props) {
        return input(question, files, linked, answer, null, null, props);
    }

    /**
     * @param followUpQuestion 꼬리 질문 답이면 그 꼬리 질문 글 (WP-9 AC35). 질문 칸을 이 글로 바꾼다. 아니면 null
     * @param followUpKeyPoints 꼬리 답이면 꼬리 질문의 핵심 포인트 (#460 I-1). 원래 질문 포인트로 채점하지 않는다. 빈 목록(꼬리 포인트가
     *     없던 피드백에서 나온 꼬리 질문)이면 포인트 없이 등급만, null(#460 전에 만든 꼬리 답)이면 전처럼 원래 질문 포인트. 개념·근거는 원래 질문 것을
     *     쓴다
     */
    public static Input input(
            InterviewQuestionRow question,
            List<AnalysisFile> files,
            List<LinkedConcept> linked,
            String answer,
            String followUpQuestion,
            List<String> followUpKeyPoints,
            InterviewFeedbackProperties props) {
        List<String> points =
                followUpQuestion == null || followUpKeyPoints == null
                        ? List.of(question.getKeyPoints())
                        : followUpKeyPoints;
        StringBuilder keyPoints = new StringBuilder();
        for (int i = 0; i < points.size(); i++) {
            if (i > 0) {
                keyPoints.append('\n');
            }
            keyPoints.append(i + 1).append(". ").append(oneLine(points.get(i)));
        }

        Set<Long> questionConcepts = new HashSet<>();
        for (Long id : question.getConceptIds()) {
            if (id != null) {
                questionConcepts.add(id);
            }
        }
        List<LinkedConcept> listed =
                linked.stream()
                        .filter(c -> questionConcepts.contains(c.conceptId()))
                        .filter(c -> !ConceptStatus.HIDDEN.name().equals(c.status()))
                        .collect(
                                Collectors.toMap(
                                        LinkedConcept::conceptId,
                                        Function.identity(),
                                        (a, b) -> a,
                                        LinkedHashMap::new))
                        .values()
                        .stream()
                        .toList();
        Set<Long> conceptIds = new HashSet<>();
        listed.forEach(c -> conceptIds.add(c.conceptId()));
        String concepts =
                listed.isEmpty()
                        ? NONE
                        : listed.stream()
                                .map(
                                        c ->
                                                c.conceptId()
                                                        + " | "
                                                        + oneLine(c.name())
                                                        + (c.contextNote() == null
                                                                ? ""
                                                                : " | " + oneLine(c.contextNote())))
                                .collect(Collectors.joining("\n"));

        String label =
                Objects.requireNonNullElse(
                        CATEGORY_LABELS.get(question.getCategory()),
                        String.valueOf(question.getCategory()));
        String questionText =
                followUpQuestion == null
                        ? "[" + label + "] " + oneLine(question.getQuestion())
                        : "[" + label + " · 꼬리 질문] " + oneLine(followUpQuestion);
        return new Input(
                escapeDelimiters(questionText),
                escapeDelimiters(points.isEmpty() ? NONE : keyPoints.toString()),
                escapeDelimiters(concepts),
                evidence(question.getEvidence(), files, props),
                escapeDelimiters(answer),
                points.size(),
                Set.copyOf(conceptIds),
                answer);
    }

    /**
     * 근거마다 줄 범위 앞뒤로 {@code contextLines}줄을 더한 원문에 실제 줄 번호를 붙인다. 근거 하나는 {@code maxLines}줄까지, 합계는
     * {@code maxChars}까지 넣고(첫 근거는 항상 넣는다), 지워진 파일이나 파일을 넘는 시작 줄은 건너뛴다.
     */
    static String evidence(
            InterviewEvidence[] evidence,
            List<AnalysisFile> files,
            InterviewFeedbackProperties props) {
        Map<Long, AnalysisFile> byId =
                files.stream()
                        .filter(f -> f.getId() != null)
                        .collect(Collectors.toMap(AnalysisFile::getId, f -> f, (a, b) -> a));
        List<String> blocks = new ArrayList<>();
        int total = 0;
        for (InterviewEvidence e : evidence) {
            AnalysisFile file = byId.get(e.fileId());
            if (file == null || file.getContent() == null) {
                continue;
            }
            List<String> lines = file.getContent().lines().toList();
            if (e.startLine() < 1 || e.startLine() > lines.size()) {
                continue;
            }
            int from = Math.max(1, e.startLine() - props.evidenceContextLines());
            int to =
                    Math.min(
                            lines.size(),
                            Math.max(e.startLine(), e.endLine()) + props.evidenceContextLines());
            to = Math.min(to, from + props.evidenceMaxLines() - 1);
            StringBuilder code = new StringBuilder();
            for (int n = from; n <= to; n++) {
                if (n > from) {
                    code.append('\n');
                }
                code.append(n).append(": ").append(lines.get(n - 1));
            }
            String header =
                    "<<<EVIDENCE path=%s lines=%d-%d>>>\n"
                            .formatted(escapeDelimiters(file.getPath()), from, to);
            String body = escapeDelimiters(code.toString());
            if (total + header.length() + body.length() + FOOTER.length()
                    > props.evidenceMaxChars()) {
                if (!blocks.isEmpty()) {
                    break;
                }
                // 첫 근거는 항상 넣되 한 줄이 아주 긴 파일(압축된 JS 등)이어도 상한을 넘지 않게 자른다 (PR #322 Codex P1)
                body =
                        ExplainPrompts.truncate(
                                body,
                                Math.max(
                                        0,
                                        props.evidenceMaxChars()
                                                - header.length()
                                                - FOOTER.length()
                                                - TRUNCATION_ROOM));
            }
            String block = header + body + FOOTER;
            blocks.add(block);
            total += block.length();
        }
        return blocks.isEmpty() ? NONE : String.join("\n\n", blocks);
    }

    private static String oneLine(String value) {
        return value == null ? "" : value.replaceAll("\\R", " ");
    }
}
