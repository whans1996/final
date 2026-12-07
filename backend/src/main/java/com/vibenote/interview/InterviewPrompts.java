package com.vibenote.interview;

import static com.vibenote.analysis.explain.ExplainPrompts.escapeDelimiters;

import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.analysis.explain.ExplainPrompts;
import com.vibenote.analysis.version.ChangeType;
import com.vibenote.analysis.version.ChangedPath;
import com.vibenote.concept.ConceptStatus;
import com.vibenote.team.OwnershipPaths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 면접 질문 프롬프트의 입력 조각 (I-1a AC2, 5.2절). 개요 → 파일 목록 → 개념 목록 → 줄 번호를 붙인 코드 순서로 채우고, 응답 검증에 쓸 파일 순서·코드를
 * 넣은 파일별 줄 수·개념 id를 함께 돌려준다.
 */
public final class InterviewPrompts {

    static final String NONE = "(없음)";

    /** 담당이 유효할 때 코드 예산에 먼저 넣는 담당 밖 파일 수 (T-1b AC2). */
    private static final int NOT_MINE_FIRST = 2;

    private static final String BLOCK_SEPARATOR = "\n\n";

    /** "이번 버전에서 바뀐 파일" 절 (P-1b AC10). 한 줄에 {@code - 경로 (새 파일|바뀜)}. 없으면 {@link #NONE}. */
    static String changedFiles(List<ChangedPath> changed) {
        if (changed.isEmpty()) {
            return NONE;
        }
        return changed.stream()
                .map(
                        c ->
                                "- "
                                        + escapeDelimiters(c.path())
                                        + (c.change() == ChangeType.ADDED ? " (새 파일)" : " (바뀜)"))
                .collect(Collectors.joining("\n"));
    }

    /**
     * "지원자의 담당 (팀 프로젝트)" 절과 NOT_MINE 규칙 전체 (WP-9 AC19, T5). 담당이 유효하지 않으면(개인 프로젝트 포함) 빈 문자열이라 절이 통째로
     * 빠진다.
     */
    public static String ownershipSection(Input input) {
        if (input.ownedPaths().isEmpty()) {
            return "";
        }
        return "## 지원자의 담당 (팀 프로젝트)\n\n"
                + input.ownership()
                + "\n\n(규칙) `NOT_MINE` 질문을 2~3개 만들고, 그 근거(evidence)의 fileNo는 \"팀원이 만든 파일\" 번호에서만"
                + " 쓴다. 파일 목록의 \"(내 담당)\"은 지원자가 만든 파일, \"(팀원)\"은 다른 팀원이 만든 파일이다.\n\n";
    }

    /** 잘린 코드의 마지막 줄이 번호 접두사까지 보이는지 ({@code 12: }). */
    private static final Pattern NUMBERED_LINE = Pattern.compile("^\\d+: .*");

    private InterviewPrompts() {}

    /**
     * @param overview 개요 요약·기술 스택·레이어 역할·API
     * @param fileList {@code no. path [layer] role} 줄
     * @param concepts {@code id | name | contextNote} 줄
     * @param files 줄 번호를 붙여 구분자로 감싼 코드
     * @param orderedFiles 파일 번호(1..n) 순서의 선별 파일
     * @param codeLines 코드를 넣은 파일 번호 → 넣은 줄 수. 응답의 근거는 이 안에서만 받는다
     * @param conceptIds 개념 목록에 넣은 카드 id
     * @param ownership "지원자의 담당" 절 (T-1b AC2). 유효한 담당이 없으면 {@link #NONE}
     * @param notMineFileNos 코드를 넣은 담당 밖 파일 번호. NOT_MINE 근거는 이 안에서만 받는다 (T-1b AC4)
     * @param ownedPaths 유효할 때 쓴 담당 폴더. 아니면 빈 목록 (T-1b AC5, {@code owned_paths})
     */
    public record Input(
            String overview,
            String fileList,
            String concepts,
            String files,
            List<AnalysisFile> orderedFiles,
            Map<Integer, Integer> codeLines,
            Set<Long> conceptIds,
            String ownership,
            Set<Integer> notMineFileNos,
            List<String> ownedPaths) {

        /** 담당 없는 입력 (I-1a). */
        public Input(
                String overview,
                String fileList,
                String concepts,
                String files,
                List<AnalysisFile> orderedFiles,
                Map<Integer, Integer> codeLines,
                Set<Long> conceptIds) {
            this(
                    overview,
                    fileList,
                    concepts,
                    files,
                    orderedFiles,
                    codeLines,
                    conceptIds,
                    NONE,
                    Set.of(),
                    List.of());
        }
    }

    /**
     * @param overview 분석 개요 (없으면 null)
     * @param files 선별 파일 전체 (content·importance 포함)
     * @param concepts 분석에 연결된 개념 (HIDDEN은 뺀다)
     */
    public static Input input(
            AnalysisOverview overview,
            List<AnalysisFile> files,
            List<LinkedConcept> concepts,
            InterviewProperties props) {
        return input(overview, files, concepts, props, Set.of(), List.of());
    }

    public static Input input(
            AnalysisOverview overview,
            List<AnalysisFile> files,
            List<LinkedConcept> concepts,
            InterviewProperties props,
            Set<String> priorityPaths) {
        return input(overview, files, concepts, props, priorityPaths, List.of());
    }

    /**
     * @param priorityPaths 코드 예산을 먼저 채울 파일 경로 (P-1b AC10 "이번 버전에서 바뀐 파일"). 질문 근거는 코드를 넣은 파일에서만 받으므로
     *     파일 번호가 뒤여도 먼저 넣는다
     * @param ownedPaths 분석 주인의 담당 폴더 (T-1b AC1). 담당 안·밖 파일이 둘 다 있고 담당 밖 파일에 코드를 넣었을 때만 쓰고(유효), 아니면
     *     I-1a와 같은 입력이다 (AC3)
     */
    public static Input input(
            AnalysisOverview overview,
            List<AnalysisFile> files,
            List<LinkedConcept> concepts,
            InterviewProperties props,
            Set<String> priorityPaths,
            List<String> ownedPaths) {
        List<AnalysisFile> ordered = order(overview, files);
        boolean[] owned = new boolean[ordered.size()];
        for (int i = 0; i < ordered.size(); i++) {
            owned[i] = OwnershipPaths.covers(ownedPaths, ordered.get(i).getPath());
        }
        boolean bothSides = hasBothSides(owned);

        // 코드 예산: 바뀐 파일(P-1b) → 담당 밖 파일 앞에서 2개(T-1b AC2) → 나머지. 그래도 담당 밖 파일에 코드를 하나도 넣지 못했으면 담당이
        // 없는 것으로 보고 I-1a·P-1b 순서로 다시 채운다 (AC3: 무효면 입력이 I-1a와 같다)
        Budget budget =
                budget(ordered, candidates(ordered, owned, priorityPaths, bothSides), props);
        Set<Integer> notMine = new TreeSet<>();
        if (bothSides) {
            budget.codeLines().keySet().stream().filter(no -> !owned[no - 1]).forEach(notMine::add);
            if (notMine.isEmpty()) {
                budget = budget(ordered, candidates(ordered, owned, priorityPaths, false), props);
            }
        }
        Map<Integer, String> blocks = budget.blocks();
        Map<Integer, Integer> codeLines = budget.codeLines();
        boolean valid = !notMine.isEmpty();

        List<String> fileLines = new ArrayList<>();
        for (int i = 0; i < ordered.size(); i++) {
            AnalysisFile f = ordered.get(i);
            fileLines.add(
                    escapeDelimiters(
                            (i + 1)
                                    + ". "
                                    + f.getPath()
                                    + " ["
                                    + f.getLayer()
                                    + "]"
                                    + (f.getRole() == null ? "" : " " + oneLine(f.getRole()))
                                    + (!valid ? "" : owned[i] ? " (내 담당)" : " (팀원)")));
        }
        String fileList =
                fileLines.isEmpty()
                        ? NONE
                        : ExplainPrompts.limitLines(fileLines, props.fileListMaxChars(), "줄");

        List<LinkedConcept> listed =
                concepts.stream()
                        .filter(c -> !ConceptStatus.HIDDEN.name().equals(c.status()))
                        .toList();
        String conceptText =
                ExplainPrompts.limitLines(
                        listed.stream()
                                .map(
                                        c ->
                                                escapeDelimiters(
                                                        c.conceptId()
                                                                + " | "
                                                                + oneLine(c.name())
                                                                + (c.contextNote() == null
                                                                        ? ""
                                                                        : " | "
                                                                                + oneLine(
                                                                                        c
                                                                                                .contextNote()))))
                                .toList(),
                        props.conceptListMaxChars(),
                        "개");
        Set<Long> conceptIds = new HashSet<>();
        int conceptLines = (int) conceptText.lines().filter(l -> !l.startsWith("... (이하 ")).count();
        listed.stream().limit(conceptLines).forEach(c -> conceptIds.add(c.conceptId()));

        return new Input(
                overview(overview, props.maxApis()),
                fileList,
                conceptText.isEmpty() ? NONE : conceptText,
                String.join(BLOCK_SEPARATOR, blocks.values()),
                List.copyOf(ordered),
                Map.copyOf(codeLines),
                Set.copyOf(conceptIds),
                valid ? ownership(ownedPaths, notMine) : NONE,
                Set.copyOf(notMine),
                valid ? List.copyOf(ownedPaths) : List.of());
    }

    /** 코드를 넣은 파일 번호 → 코드 블록(파일 번호 순서), 넣은 줄 수. */
    private record Budget(Map<Integer, String> blocks, Map<Integer, Integer> codeLines) {}

    /** 후보 순서대로 예산 안에 들 파일 코드를 넣고 넘으면 거기서 멈춘다(첫 파일은 항상 넣는다). 코드는 파일 번호 순서로 둔다. */
    private static Budget budget(
            List<AnalysisFile> ordered, List<Integer> candidates, InterviewProperties props) {
        Map<Integer, String> blocks = new TreeMap<>();
        Map<Integer, Integer> lineCounts = new HashMap<>();
        int length = 0;
        for (int i : candidates) {
            AnalysisFile f = ordered.get(i);
            String numbered =
                    ExplainPrompts.numberLines(Objects.requireNonNullElse(f.getContent(), ""));
            String block =
                    ExplainPrompts.fileBlock(
                            i + 1, f.getPath(), f.getLayer(), numbered, props.maxFileChars());
            int added = (blocks.isEmpty() ? 0 : BLOCK_SEPARATOR.length()) + block.length();
            if (!blocks.isEmpty() && length + added > props.maxChars()) {
                break;
            }
            length += added;
            blocks.put(i + 1, block);
            lineCounts.put(i + 1, visibleLines(numbered, props.maxFileChars()));
        }
        Map<Integer, Integer> codeLines = new LinkedHashMap<>();
        blocks.keySet().forEach(no -> codeLines.put(no, lineCounts.get(no)));
        return new Budget(blocks, codeLines);
    }

    /** 담당 안·밖 파일이 둘 다 있는지 (T-1b 1절 "유효한 담당"). */
    private static boolean hasBothSides(boolean[] owned) {
        boolean in = false;
        boolean out = false;
        for (boolean o : owned) {
            in |= o;
            out |= !o;
        }
        return in && out;
    }

    /** 코드를 넣어 볼 파일 순서 (0부터): 바뀐 파일 → (담당 안·밖이 다 있으면) 담당 밖 파일 앞에서 2개 → 나머지, 각각 파일 번호 순서. */
    private static List<Integer> candidates(
            List<AnalysisFile> ordered,
            boolean[] owned,
            Set<String> priorityPaths,
            boolean withNotMine) {
        Set<Integer> result = new LinkedHashSet<>();
        for (int i = 0; i < ordered.size(); i++) {
            if (priorityPaths.contains(ordered.get(i).getPath())) {
                result.add(i);
            }
        }
        if (withNotMine) {
            int picked = 0;
            for (int i = 0; i < ordered.size() && picked < NOT_MINE_FIRST; i++) {
                if (!owned[i]) {
                    result.add(i);
                    picked++;
                }
            }
        }
        for (int i = 0; i < ordered.size(); i++) {
            result.add(i);
        }
        return new ArrayList<>(result);
    }

    /** "지원자의 담당" 절: 담당 폴더 줄과 코드를 넣은 팀원 파일 번호. */
    private static String ownership(List<String> ownedPaths, Set<Integer> notMine) {
        StringBuilder out = new StringBuilder("담당 폴더:");
        ownedPaths.forEach(p -> out.append("\n- ").append(oneLine(p)));
        out.append("\n팀원이 만든 파일(코드 있음): ")
                .append(notMine.stream().map(String::valueOf).collect(Collectors.joining(", ")));
        return escapeDelimiters(out.toString());
    }

    /** 개요 {@code readingOrder}의 선별 파일 먼저(그 순서, 중복 제외), 그다음 나머지를 중요도 내림차순·id 오름차순. */
    static List<AnalysisFile> order(AnalysisOverview overview, List<AnalysisFile> files) {
        Map<Long, AnalysisFile> byId = new HashMap<>();
        files.forEach(f -> byId.put(f.getId(), f));
        Set<AnalysisFile> ordered = new LinkedHashSet<>();
        if (overview != null && overview.readingOrder() != null) {
            for (AnalysisOverview.ReadingStep step : overview.readingOrder()) {
                AnalysisFile f = step.fileId() == null ? null : byId.get(step.fileId());
                if (f != null) {
                    ordered.add(f);
                }
            }
        }
        files.stream()
                .sorted(
                        Comparator.comparing(
                                        (AnalysisFile f) ->
                                                Objects.requireNonNullElse(f.getImportance(), 0),
                                        Comparator.reverseOrder())
                                .thenComparing(AnalysisFile::getId))
                .forEach(ordered::add);
        return new ArrayList<>(ordered);
    }

    /** {@code maxChars}에서 자른 뒤에도 번호 접두사까지 보이는 줄 수. */
    private static int visibleLines(String numbered, int maxChars) {
        if (numbered.isEmpty()) {
            return 0;
        }
        if (numbered.length() <= maxChars) {
            return (int) numbered.lines().count();
        }
        List<String> lines = numbered.substring(0, maxChars).lines().toList();
        int count = lines.size();
        return NUMBERED_LINE.matcher(lines.get(count - 1)).matches() ? count : count - 1;
    }

    private static String overview(AnalysisOverview overview, int maxApis) {
        if (overview == null) {
            return NONE;
        }
        StringBuilder out = new StringBuilder();
        out.append("요약: ").append(oneLine(Objects.requireNonNullElse(overview.summary(), "")));
        out.append("\n기술 스택: ")
                .append(
                        overview.techStack() == null || overview.techStack().isEmpty()
                                ? NONE
                                : String.join(", ", overview.techStack()));
        out.append("\n레이어 역할:");
        if (overview.layers() == null || overview.layers().isEmpty()) {
            out.append(' ').append(NONE);
        } else {
            overview.layers()
                    .forEach(
                            l ->
                                    out.append("\n- ")
                                            .append(l.layer())
                                            .append(": ")
                                            .append(oneLine(l.role())));
        }
        out.append("\nAPI:");
        if (overview.apis() == null || overview.apis().isEmpty()) {
            out.append(' ').append(NONE);
        } else {
            overview.apis().stream()
                    .limit(maxApis)
                    .forEach(
                            a ->
                                    out.append("\n- ")
                                            .append(a.method())
                                            .append(' ')
                                            .append(a.path()));
        }
        return escapeDelimiters(out.toString());
    }

    static String oneLine(String value) {
        return value == null ? "" : value.replaceAll("\\R", " ");
    }
}
