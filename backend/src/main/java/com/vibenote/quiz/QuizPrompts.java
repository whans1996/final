package com.vibenote.quiz;

import static com.vibenote.analysis.explain.ExplainPrompts.escapeDelimiters;

import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.ExplainPrompts;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;

/**
 * QUIZ 프롬프트의 입력 조각 (F-14 AC2, 6.2절). 연결 개념 목록 → 코드 순서로 채우고, 응답 검증에 쓸 개념 id와 근거 원문을 함께 돌려준다. 코드에는 줄
 * 번호를 붙인다 (UC-2 Q11, 개념·면접과 같은 형식).
 */
public final class QuizPrompts {

    static final String NO_CONCEPTS = "(없음)";

    /** 흔한 오해 조각의 최대 줄 수 (F-27b AC7). */
    static final int MAX_MISCONCEPTIONS = 10;

    private QuizPrompts() {}

    /**
     * @param concepts {@code id | name | contextNote} 줄. 연결이 없으면 {@link #NO_CONCEPTS}
     * @param misconceptions 코드에 넣은 파일의 흔한 오해 {@code - <경로>: <오해>} 줄 (최대 10줄, F-27b AC7). 없으면 {@link
     *     #NO_CONCEPTS}
     * @param files 구분자로 감싼 코드 (상한 안에서 채운 만큼)
     * @param conceptIds 개념 목록에 실제로 넣은 카드 id. 응답의 {@code conceptId}는 이 안에 있어야 한다
     * @param sources 코드 구획의 파일 번호 → 모델이 본 원문. 응답의 근거 인용을 검사한다 (UC-2 Q9)
     */
    public record Input(
            String concepts,
            String misconceptions,
            String files,
            Set<Long> conceptIds,
            Map<Integer, QuizEvidence.Source> sources) {}

    /**
     * @param concepts 분석의 연결 개념 (HIDDEN 제외, {@code concept_id} 오름차순)
     * @param files 선별 파일 전체 ({@code analysis_files.id} 오름차순)
     */
    public static Input input(
            List<LinkedConcept> concepts, List<AnalysisFile> allFiles, QuizProperties props) {
        // AU-1 AC11: 테스트 파일에서는 문제를 내지 않는다 (해설한 파일·연결 개념에서만)
        List<AnalysisFile> files = allFiles.stream().filter(f -> !isTestFile(f)).toList();
        String list = NO_CONCEPTS;
        Set<Long> ids = new HashSet<>();
        if (!concepts.isEmpty()) {
            list =
                    ExplainPrompts.limitLines(
                            concepts.stream().map(QuizPrompts::line).toList(),
                            props.conceptListMaxChars(),
                            "개");
            int listed = (int) list.lines().filter(l -> !l.startsWith("... (이하 ")).count();
            concepts.stream().limit(listed).forEach(c -> ids.add(c.conceptId()));
        }

        // 코드 상한은 오해 조각 후보(코드에 다 들어갔을 때) 길이를 먼저 뺀다. 실제 조각은 코드에 넣은 파일만이라 후보보다 짧다
        int budget =
                props.maxChars()
                        - list.length()
                        - misconceptions(files, allNumbers(files.size())).length();
        // UC-3 Q1·Q2: 코드는 layer 라운드로빈 순서로 넣고(넘치는 파일은 건너뜀), import 줄은 빼며, 구획은 파일 번호 순으로 둔다
        Map<Integer, String> blocks = new TreeMap<>();
        Map<Integer, QuizEvidence.Source> sources = new LinkedHashMap<>();
        int length = 0;
        for (int i : ExplainPrompts.layerRoundRobin(files)) {
            AnalysisFile f = files.get(i);
            String numbered =
                    ExplainPrompts.numberCodeLines(f.getContent() == null ? "" : f.getContent());
            String block =
                    ExplainPrompts.fileBlock(
                            i + 1, f.getPath(), f.getLayer(), numbered, props.maxFileChars());
            int added = (blocks.isEmpty() ? 0 : 2) + block.length();
            if (length + added > budget) {
                continue;
            }
            length += added;
            blocks.put(i + 1, block);
            sources.put(
                    i + 1,
                    new QuizEvidence.Source(
                            f.getPath(), ExplainPrompts.truncate(numbered, props.maxFileChars())));
        }
        return new Input(
                list,
                misconceptions(files, blocks.keySet()),
                String.join("\n\n", blocks.values()),
                Set.copyOf(ids),
                Map.copyOf(sources));
    }

    private static final java.util.regex.Pattern TEST_NAME =
            java.util.regex.Pattern.compile("(?i).*\\.(spec|test)\\.[a-z0-9]+$");

    /**
     * 테스트 파일인지 (AU-1 AC11): 층 {@code test}, {@code src/test/}·{@code __tests__/} 아래, {@code
     * *.spec.*}·{@code *.test.*}.
     */
    static boolean isTestFile(AnalysisFile f) {
        String path = f.getPath() == null ? "" : f.getPath().replace('\\', '/');
        return "test".equalsIgnoreCase(f.getLayer())
                || path.startsWith("src/test/")
                || path.contains("/src/test/")
                || path.contains("__tests__/")
                || TEST_NAME.matcher(path).matches();
    }

    /** 코드를 넣은 파일({@code coded} 번호) 중 오해가 있는 파일을 번호 순으로 최대 10줄. */
    private static String misconceptions(List<AnalysisFile> files, Set<Integer> coded) {
        List<String> lines =
                IntStream.range(0, files.size())
                        .filter(i -> coded.contains(i + 1))
                        .mapToObj(files::get)
                        .filter(
                                f ->
                                        f.getCommonMisconception() != null
                                                && !f.getCommonMisconception().isBlank())
                        .limit(MAX_MISCONCEPTIONS)
                        .map(
                                f ->
                                        escapeDelimiters(
                                                "- "
                                                        + oneLine(f.getPath())
                                                        + ": "
                                                        + oneLine(f.getCommonMisconception())))
                        .toList();
        return lines.isEmpty() ? NO_CONCEPTS : String.join("\n", lines);
    }

    private static Set<Integer> allNumbers(int n) {
        Set<Integer> all = new HashSet<>();
        for (int i = 1; i <= n; i++) {
            all.add(i);
        }
        return all;
    }

    private static String line(LinkedConcept c) {
        String line = c.conceptId() + " | " + oneLine(c.name());
        if (c.contextNote() != null && !c.contextNote().isBlank()) {
            line += " | " + oneLine(c.contextNote());
        }
        return escapeDelimiters(line);
    }

    /**
     * 문항 더 만들기 지시 (WP-7 AC20). 기본 퀴즈 프롬프트 뒤에 붙인다: 기본 프롬프트 파일을 바꾸지 않아 분석 파이프라인·평가(EV-3)의 입력은 그대로다.
     * 지금 문항의 질문은 데이터 구획으로 넣는다.
     */
    /**
     * 퀴즈 템플릿 {@code {{perFileMax}}}: 근거 파일 하나에 낼 문항 수. 파서가 버리는 기준({@link
     * QuizResponseParser#perFileCap})과 같고, 최대 문항 수를 넘지 않는다 (UC-3 Q3, PR #511 Codex 리뷰: 파일이 적으면
     * 늘린다).
     */
    public static String perFileMax(Map<Integer, QuizEvidence.Source> sources, int max) {
        return String.valueOf(Math.min(max, QuizResponseParser.perFileCap(sources, max)));
    }

    public static String moreSection(
            int count, QuizDifficulty difficulty, List<String> existingQuestions) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n\n## 문항 더 만들기\n");
        sb.append("이미 있는 문항과 겹치지 않는 새 문항을 정확히 ")
                .append(count)
                .append("개 만든다. 난이도: ")
                .append(difficulty.label())
                .append(". 아래 지금 문항의 질문·정답을 다시 묻지 않는다.\n");
        sb.append("<existing_questions>\n");
        for (int i = 0; i < existingQuestions.size(); i++) {
            sb.append(i + 1)
                    .append(". ")
                    .append(escapeDelimiters(oneLine(existingQuestions.get(i))));
            sb.append('\n');
        }
        sb.append("</existing_questions>\n");
        return sb.toString();
    }

    private static String oneLine(String value) {
        return value.strip().replaceAll("\\R", " ");
    }
}
