package com.vibenote.prompteval;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeMap;
import java.util.function.Function;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * 채점 결과 여러 개의 요약 Markdown (E-1 AC10, E-2 AC7). 공급자 × 단계 × 분할 × 오염 그룹(팀 생성 {@code none} / {@code
 * low} / {@code high})으로 묶어 저장소 평균(개수는 합계)과 v2 절대 하한 대비 ✅/❌, (있으면) 기준선 대비 표와 쌍 비교 표를 낸다.
 * <b>점수·개수만</b> 쓰고 fixture id·라벨 내용(개념 이름·파일 경로·금지 사실)은 쓰지 않는다. 세부는 각 {@code *-grade.json}의 {@code
 * details}에만 있다.
 */
final class EvalSummary {

    private static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final List<String> CONTAMINATION = List.of("none", "low", "high");
    private static final List<String> SPLIT = List.of("eval", "dev", "demo");

    /** 열 값의 종류: 비율(평균, %), 개수(합), 1~5점(평균). 기준선 대비 허용폭도 종류마다 다르다 (E-2 AC7). */
    enum Kind {
        RATIO(0.03),
        COUNT(1),
        SCORE(0.15);

        /** 판정 LLM 지표에서 유지로 보는 하락 폭: 비율 3%p, 금지 사실 합 +1건, 1~5점 0.15점. */
        final double tolerance;

        Kind(double tolerance) {
            this.tolerance = tolerance;
        }
    }

    /**
     * 지표 열: 머리글 → 저장소 하나의 값 (없으면 null). {@code lowerBetter}는 낮을수록 좋은 지표, {@code judged}는 판정 LLM
     * 지표(기준선 대비에서 허용폭 안의 하락을 유지로 본다).
     */
    private record Column(
            String header,
            Function<JsonNode, Double> value,
            Kind kind,
            boolean lowerBetter,
            boolean judged) {

        Column(String header, Function<JsonNode, Double> value, Kind kind) {
            this(header, value, kind, false, false);
        }
    }

    private static final List<Column> COLUMNS =
            List.of(
                    new Column("A 첫 시도(최저 단계)", s -> worstStage(s, "firstPass"), Kind.RATIO),
                    new Column("A 최종(최저 단계)", s -> worstStage(s, "ok"), Kind.RATIO),
                    new Column(
                            "B 없는 경로", s -> number(s, "B", "unknownPath"), Kind.RATIO, true, false),
                    new Column(
                            "B 없는 심볼",
                            s -> number(s, "B", "unknownSymbol"),
                            Kind.RATIO,
                            true,
                            false),
                    new Column(
                            "B 금지 사실(합)",
                            s -> number(s, "B", "forbiddenHits"),
                            Kind.COUNT,
                            true,
                            true),
                    new Column("C must 재현율", s -> number(s, "C", "mustRecall"), Kind.RATIO),
                    new Column("C 정밀도", s -> number(s, "C", "precision"), Kind.RATIO),
                    new Column(
                            "C wrong", s -> number(s, "C", "wrongRate"), Kind.RATIO, true, false),
                    new Column("C 근거 일치", s -> number(s, "C", "mustEvidenceMatch"), Kind.RATIO),
                    new Column(
                            "C 뺀 수준(합)", s -> number(s, "C", "excluded"), Kind.COUNT, true, false),
                    new Column("D 수준 구분", s -> number(s, "D", "accuracy"), Kind.RATIO, false, true),
                    new Column(
                            "D 수준 구분(새 필드)",
                            s -> number(s.path("D"), "full", "accuracy"),
                            Kind.RATIO,
                            false,
                            true),
                    new Column(
                            "D 기준표",
                            s -> number(s.path("D"), "rubric", "mean"),
                            Kind.SCORE,
                            false,
                            true),
                    new Column("E 기계 검사", s -> number(s, "E", "mechanical"), Kind.RATIO),
                    new Column(
                            "E 정답 유일",
                            s -> number(s, "E", "uniqueAnswer"),
                            Kind.RATIO,
                            false,
                            true),
                    new Column(
                            "E 근거",
                            s -> number(s.path("E"), "rubric", "grounding"),
                            Kind.SCORE,
                            false,
                            true),
                    new Column(
                            "E 오답 보기",
                            s -> number(s.path("E"), "rubric", "distractors"),
                            Kind.SCORE,
                            false,
                            true),
                    new Column(
                            "E 해설",
                            s -> number(s.path("E"), "rubric", "explanation"),
                            Kind.SCORE,
                            false,
                            true),
                    new Column("파일 선별", s -> number(s, "coverage", "labelFiles"), Kind.RATIO),
                    new Column("FE 파일 선별", s -> number(s, "coverage", "labelFeFiles"), Kind.RATIO),
                    new Column("API 재현율", s -> number(s, "coverage", "apiRecall"), Kind.RATIO),
                    new Column("API 정밀도", s -> number(s, "coverage", "apiPrecision"), Kind.RATIO),
                    new Column("근거 유효율", s -> number(s, "evidence", "valid"), Kind.RATIO));

    /** 기준표 열. 기준선이 E-2 전 채점기로 채점되어 이 열이 비면 다시 채점하라고 안내한다. */
    private static final List<String> RUBRIC_COLUMNS = List.of("D 기준표", "E 근거", "E 오답 보기", "E 해설");

    /** 쌍 비교 단계 열 (단계 → 머리글). */
    private static final Map<String, String> PAIR_STAGES = new LinkedHashMap<>();

    static {
        PAIR_STAGES.put("overview", "개요");
        PAIR_STAGES.put("file", "파일");
        PAIR_STAGES.put("flow", "흐름");
        PAIR_STAGES.put("quiz", "퀴즈");
    }

    /** v2 절대 하한 (기획서 6.1절): 머리글 → 저장소 평균에 대한 하한. */
    private record Floor(String header, Function<JsonNode, Double> value, double min) {}

    private static final List<Floor> FLOORS =
            List.of(
                    new Floor("스키마 최종 100%", s -> worstStage(s, "ok"), 1.0),
                    new Floor("근거 유효율 90%", s -> number(s, "evidence", "valid"), 0.9),
                    new Floor("수준 구분 70%", s -> number(s, "D", "accuracy"), 0.7),
                    new Floor("정답 유일 100%", s -> number(s, "E", "uniqueAnswer"), 1.0));

    private EvalSummary() {}

    static String markdown(List<Map<String, Object>> grades) {
        return markdown(grades, null);
    }

    /**
     * @param grades 채점 결과. 같은 공급자·모델·fixture·단계가 여럿이면 하나만 쓴다: 돌린 수준이 가장 많은 것, 같으면 목록에서 마지막 것(보고서 파일
     *     이름이 시각순이라 최신)
     * @param baselines 기준선(v1)을 이 채점기로 채점한 결과 ({@code -Pbaseline} 폴더의 {@code *-grade.json}, E-2
     *     AC7). 같은 중복 제거 규칙을 쓴다. null이거나 비었으면 기준선 대비 표를 쓰지 않는다
     */
    static String markdown(List<Map<String, Object>> grades, List<Map<String, Object>> baselines) {
        Map<List<String>, JsonNode> latest = latest(grades);
        int replaced = grades.size() - latest.size();
        Map<List<String>, List<JsonNode>> groups = groups(latest.values());

        StringBuilder md = new StringBuilder("# 프롬프트 평가 요약\n\n");
        md.append(
                "> 점수·개수만 쓴다 (E-1 AC10). 저장소가 여럿인 그룹은 평균이고 금지 사실은 합계다. 항목별 세부는 각"
                        + " `*-grade.json`에 있다. `-`는 계산 대상 없음·라벨 없음·판정 건너뜀. 점수는 분할 `eval`만이고"
                        + " `dev`·`demo`는 개발용 참고다. 기준표 열은 1~5점이다.\n");
        if (replaced > 0) {
            md.append("> 같은 공급자·모델·저장소·단계를 다시 채점한 결과 ")
                    .append(replaced)
                    .append("개를 빼고 저장소마다 하나만 셌다 (돌린 수준이 가장 많은 것, 같으면 최신).\n");
        }
        md.append("\n## 지표\n\n| 공급자 | 단계 | 분할 | 오염 | 저장소 |");
        COLUMNS.forEach(c -> md.append(' ').append(c.header()).append(" |"));
        md.append("\n|---|---|---|---|---|").append("---|".repeat(COLUMNS.size())).append('\n');
        groups.forEach(
                (key, scores) -> {
                    md.append(row(key, scores));
                    for (Column c : COLUMNS) {
                        md.append(' ')
                                .append(format(aggregate(scores, c.value(), c.kind()), c.kind()))
                                .append(" |");
                    }
                    md.append('\n');
                });

        md.append("\n## v2 절대 하한\n\n| 공급자 | 단계 | 분할 | 오염 | 저장소 |");
        FLOORS.forEach(f -> md.append(' ').append(f.header()).append(" |"));
        md.append("\n|---|---|---|---|---|").append("---|".repeat(FLOORS.size())).append('\n');
        groups.forEach(
                (key, scores) -> {
                    md.append(row(key, scores));
                    for (Floor f : FLOORS) {
                        Double value = aggregate(scores, f.value(), Kind.RATIO);
                        md.append(' ')
                                .append(
                                        value == null
                                                ? "-"
                                                : (value >= f.min() - 1e-9 ? "✅ " : "❌ ")
                                                        + format(value, Kind.RATIO))
                                .append(" |");
                    }
                    md.append('\n');
                });

        if (baselines != null && baselines.isEmpty()) {
            // -Pbaseline을 줬는데 기준선을 먼저 채점하지 않은 경우 (EV-1r 빠뜨림)
            md.append("\n## 기준선 대비\n\n")
                    .append("> 기준선 채점 결과(`*-grade.json`)가 없다. 기준선 폴더를 이 채점기로 먼저 채점한 뒤")
                    .append(" (`promptGrade -Preport=<기준선 폴더>`) 다시 돌린다.\n");
        } else if (baselines != null) {
            baseline(md, groups, groups(latest(baselines).values()));
        }
        pairwise(md, groups);
        confusion(md, groups);
        forbiddenByStage(md, groups);
        return md.toString();
    }

    /** 수준 이름 → 혼동 행렬 머리글. */
    private static final Map<String, String> LEVEL_NAMES =
            Map.of("beginner", "입문", "junior", "주니어", "senior", "시니어");

    /** D 단계별 정확도 열 (단계 → 머리글). */
    private static final Map<String, String> D_STAGES = new LinkedHashMap<>();

    /** B 금지 사실 단계별 열 (단계 → 머리글, {@link ForbiddenJudge#BY_STAGE} 순서). */
    private static final Map<String, String> B_STAGES = new LinkedHashMap<>();

    static {
        D_STAGES.put("overview", "개요");
        D_STAGES.put("file", "파일");
        D_STAGES.put("flow", "흐름");
        B_STAGES.put("overview", "개요");
        B_STAGES.put("file", "파일");
        B_STAGES.put("flow", "흐름");
        B_STAGES.put("concept", "개념");
        B_STAGES.put("quiz", "퀴즈");
        B_STAGES.put("other", "그 밖");
        B_STAGES.put("unknown", "단계 모름");
    }

    /**
     * D 수준 혼동 절 (E-3 AC8 ①). 그룹마다 혼동 행렬이 있는 저장소 수, 정답 → 판정 9칸 개수 합, 단계별 정확도(맞힌 수 합 / 판정 수 합). E-3 전
     * 채점 결과만 있으면 쓰지 않는다.
     */
    private static void confusion(StringBuilder md, Map<List<String>, List<JsonNode>> groups) {
        if (none(groups, s -> s.path("D").path("confusion"))) {
            return;
        }
        md.append("\n## D 수준 혼동 (그룹별 합)\n\n| 공급자 | 단계 | 분할 | 오염 | 저장소 |");
        for (String level : LevelJudge.LEVELS) {
            for (String guess : LevelJudge.LEVELS) {
                md.append(' ')
                        .append(LEVEL_NAMES.get(level))
                        .append('→')
                        .append(LEVEL_NAMES.get(guess))
                        .append(" |");
            }
        }
        D_STAGES.values().forEach(s -> md.append(' ').append(s).append(" |"));
        md.append("\n|---|---|---|---|---|")
                .append("---|".repeat(9 + D_STAGES.size()))
                .append('\n');
        groups.forEach(
                (key, scores) -> {
                    List<JsonNode> ds =
                            scores.stream()
                                    .map(s -> s.path("D"))
                                    .filter(d -> d.path("confusion").isObject())
                                    .toList();
                    if (ds.isEmpty()) {
                        return;
                    }
                    md.append("| ").append(String.join(" | ", key)).append(" | ").append(ds.size());
                    for (String level : LevelJudge.LEVELS) {
                        for (String guess : LevelJudge.LEVELS) {
                            int count = 0;
                            for (JsonNode d : ds) {
                                count += d.path("confusion").path(level).path(guess).asInt(0);
                            }
                            md.append(" | ").append(count);
                        }
                    }
                    for (String stage : D_STAGES.keySet()) {
                        int judged = 0;
                        int correct = 0;
                        for (JsonNode d : ds) {
                            judged += d.path("byStage").path(stage).path("judged").asInt(0);
                            correct += d.path("byStage").path(stage).path("correct").asInt(0);
                        }
                        md.append(" | ")
                                .append(
                                        format(
                                                judged == 0 ? null : (double) correct / judged,
                                                Kind.RATIO));
                    }
                    md.append(" |\n");
                });
    }

    /** B 금지 사실 단계별 절 (E-3 AC8 ②). 그룹마다 단계별 개수가 있는 저장소 수와 단계별 개수 합. E-3 전 채점 결과만 있으면 쓰지 않는다. */
    private static void forbiddenByStage(
            StringBuilder md, Map<List<String>, List<JsonNode>> groups) {
        if (none(groups, s -> s.path("B").path("forbiddenByStage"))) {
            return;
        }
        md.append("\n## B 금지 사실 단계별 (그룹별 합)\n\n| 공급자 | 단계 | 분할 | 오염 | 저장소 |");
        B_STAGES.values().forEach(s -> md.append(' ').append(s).append(" |"));
        md.append("\n|---|---|---|---|---|").append("---|".repeat(B_STAGES.size())).append('\n');
        groups.forEach(
                (key, scores) -> {
                    List<JsonNode> counts =
                            scores.stream()
                                    .map(s -> s.path("B").path("forbiddenByStage"))
                                    .filter(JsonNode::isObject)
                                    .toList();
                    if (counts.isEmpty()) {
                        return;
                    }
                    md.append("| ")
                            .append(String.join(" | ", key))
                            .append(" | ")
                            .append(counts.size());
                    for (String stage : B_STAGES.keySet()) {
                        int count = 0;
                        for (JsonNode c : counts) {
                            count += c.path(stage).asInt(0);
                        }
                        md.append(" | ").append(count);
                    }
                    md.append(" |\n");
                });
    }

    /** 어느 그룹의 어느 저장소에도 {@code value}가 객체가 아니면 true. */
    private static boolean none(
            Map<List<String>, List<JsonNode>> groups, Function<JsonNode, JsonNode> value) {
        return groups.values().stream()
                .flatMap(List::stream)
                .noneMatch(s -> value.apply(s).isObject());
    }

    /** 다시 돌린 결과를 실행(공급자·모델·fixture·단계)마다 하나만 남긴다. */
    private static Map<List<String>, JsonNode> latest(List<Map<String, Object>> grades) {
        // 다시 돌린 보고서가 평균에 두 번 들어가지 않게 하나만 남긴다. 세 수준 보고서 뒤에 수준 하나로 다시 돌린 보고서가 와도
        // 세 수준 결과(D 수준 구분)를 버리지 않는다 (#223)
        Map<List<String>, JsonNode> latest = new LinkedHashMap<>();
        for (Map<String, Object> grade : grades) {
            JsonNode node = JSON.valueToTree(grade);
            List<String> run =
                    List.of(
                            text(node, "provider"),
                            text(node, "model"),
                            text(node, "fixture"),
                            text(node, "stage"));
            JsonNode kept = latest.get(run);
            if (kept != null && kept.path("levels").size() > node.path("levels").size()) {
                continue;
            }
            latest.remove(run);
            latest.put(run, node);
        }
        return latest;
    }

    /** 공급자 × 단계 × 분할 × 오염 그룹 → 저장소별 {@code scores}. */
    private static Map<List<String>, List<JsonNode>> groups(Collection<JsonNode> nodes) {
        // 단계 구성(overview만·all 등)이 다르면 지표가 달라 평균하지 않고, dev·demo 결과가 eval 점수에 섞이지 않게 분할도 그룹에 넣는다
        // (09-데이터셋 5절)
        Map<List<String>, List<JsonNode>> groups =
                new TreeMap<>(
                        Comparator.<List<String>, String>comparing(k -> k.get(0))
                                .thenComparing(k -> k.get(1))
                                .thenComparing(k -> order(SPLIT, k.get(2)))
                                .thenComparing(k -> k.get(2))
                                .thenComparing(k -> order(CONTAMINATION, k.get(3)))
                                .thenComparing(k -> k.get(3)));
        for (JsonNode node : nodes) {
            List<String> key =
                    List.of(
                            text(node, "provider"),
                            text(node, "stage"),
                            text(node, "split"),
                            text(node, "contamination"));
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(node.path("scores"));
        }
        return groups;
    }

    /**
     * 기준선 대비 표 (E-2 AC7 ①). 그룹·지표마다 기준선 평균·v2 평균·차이·판정. 높을수록 좋은 지표는 v2 ≥ 기준선, 낮을수록 좋은 지표는 v2 ≤
     * 기준선이면 ✅이고, 판정 LLM 지표는 허용폭 안의 하락도 ✅ 유지다. 기준선에 없는 그룹·값은 {@code -}.
     */
    private static void baseline(
            StringBuilder md,
            Map<List<String>, List<JsonNode>> groups,
            Map<List<String>, List<JsonNode>> baselineGroups) {
        md.append("\n## 기준선 대비 (허용폭: 판정 지표 비율 3%p · 1~5점 0.15점 · 금지 사실 +1건)\n\n")
                .append("| 공급자 | 단계 | 분할 | 오염 | 지표 | 기준선 | v2 | 차이 | 판정 |\n")
                .append("|---|---|---|---|---|---|---|---|---|\n");
        boolean rescore = false;
        for (Map.Entry<List<String>, List<JsonNode>> group : groups.entrySet()) {
            List<JsonNode> base = baselineGroups.getOrDefault(group.getKey(), List.of());
            for (Column c : COLUMNS) {
                Double v1 = base.isEmpty() ? null : aggregate(base, c.value(), c.kind());
                Double v2 = aggregate(group.getValue(), c.value(), c.kind());
                if (!base.isEmpty()
                        && v1 == null
                        && v2 != null
                        && RUBRIC_COLUMNS.contains(c.header())) {
                    rescore = true;
                }
                boolean both = v1 != null && v2 != null;
                md.append("| ")
                        .append(String.join(" | ", group.getKey()))
                        .append(" | ")
                        .append(c.header())
                        .append(" | ")
                        .append(format(v1, c.kind()))
                        .append(" | ")
                        .append(format(v2, c.kind()))
                        .append(" | ")
                        .append(both ? diff(v2 - v1, c.kind()) : "-")
                        .append(" | ")
                        .append(both ? verdict(c, v1, v2) : "-")
                        .append(" |\n");
            }
        }
        if (rescore) {
            md.append(
                    "\n> 기준선 채점 결과에 기준표 값이 없다. 기준선을 이 채점기로 다시 채점한 뒤"
                            + " (`promptGrade -Preport=<기준선 폴더>`) 비교한다.\n");
        }
        // E-3: 금지 사실 판정 프롬프트가 바뀌어 E-3 전 채점기의 기준선과는 B 금지 사실을 바로 비교할 수 없다
        Function<JsonNode, Boolean> e3 = s -> s.path("B").path("forbiddenByStage").isObject();
        boolean baseBefore =
                !baselineGroups.isEmpty()
                        && baselineGroups.values().stream()
                                .flatMap(List::stream)
                                .noneMatch(e3::apply);
        boolean currentAfter = groups.values().stream().flatMap(List::stream).anyMatch(e3::apply);
        if (baseBefore && currentAfter) {
            md.append(
                    "\n> 기준선은 E-3 전 채점기로 채점한 결과다. B 금지 사실은 E-3에서 판정 프롬프트가 바뀌어 바로 비교되지 않고"
                            + " D 수준 구분(새 필드)은 기준선 값이 없다. 기준선을 이 채점기로 다시 채점한 뒤"
                            + " (`promptGrade -Preport=<기준선 폴더>`) 비교한다.\n");
        }
        // 그룹 평균끼리 비교하므로 저장소 구성이 다르면(채점 실패로 빠짐 등) 알린다. 금지 사실 합은 저장소 수에 그대로 좌우된다
        for (Map.Entry<List<String>, List<JsonNode>> group : groups.entrySet()) {
            int base = baselineGroups.getOrDefault(group.getKey(), List.of()).size();
            int v2 = group.getValue().size();
            if (base != v2) {
                md.append("\n> 저장소 수가 다른 그룹 | ")
                        .append(String.join(" | ", group.getKey()))
                        .append(" |: 기준선 저장소 ")
                        .append(base)
                        .append("개 · v2 ")
                        .append(v2)
                        .append("개 (다른 저장소 집합의 평균·합이다)\n");
            }
        }
    }

    private static String verdict(Column c, double v1, double v2) {
        double change = c.lowerBetter() ? v1 - v2 : v2 - v1;
        if (change >= -1e-9) {
            return "✅";
        }
        return c.judged() && change >= -c.kind().tolerance - 1e-9 ? "✅ 유지" : "❌";
    }

    private static String diff(double value, Kind kind) {
        return switch (kind) {
            case RATIO -> String.format(Locale.ROOT, "%+.1f%%p", value * 100);
            case COUNT -> String.format(Locale.ROOT, "%+d", Math.round(value));
            case SCORE -> String.format(Locale.ROOT, "%+.2f", value);
        };
    }

    /**
     * 쌍 비교 표 (E-2 AC7 ②). 그룹마다 쌍 비교를 한 저장소 수, 개수 합, 합으로 다시 계산한 승률과 단계별 승률. 쌍 비교 결과가 하나도 없으면 쓰지 않는다.
     */
    private static void pairwise(StringBuilder md, Map<List<String>, List<JsonNode>> groups) {
        boolean any =
                groups.values().stream()
                        .flatMap(List::stream)
                        .anyMatch(s -> s.path("pairwise").isObject());
        if (!any) {
            return;
        }
        md.append("\n## 쌍 비교 (v2 vs 기준선, 순서 바꿔 2회, 엇갈리면 무승부)\n\n")
                .append("| 공급자 | 단계 | 분할 | 오염 | 저장소 | v2 승 | 기준선 승 | 무승부 | 엇갈림 | 승률 |");
        PAIR_STAGES.values().forEach(s -> md.append(' ').append(s).append(" |"));
        md.append("\n|---|---|---|---|---|---|---|---|---|---|")
                .append("---|".repeat(PAIR_STAGES.size()))
                .append('\n');
        groups.forEach(
                (key, scores) -> {
                    List<JsonNode> pairs =
                            scores.stream()
                                    .map(s -> s.path("pairwise"))
                                    .filter(JsonNode::isObject)
                                    .toList();
                    if (pairs.isEmpty()) {
                        return;
                    }
                    int[] total = sum(pairs);
                    md.append("| ")
                            .append(String.join(" | ", key))
                            .append(" | ")
                            .append(pairs.size());
                    for (int count : total) {
                        md.append(" | ").append(count);
                    }
                    md.append(" | ").append(winRate(total));
                    for (String stage : PAIR_STAGES.keySet()) {
                        List<JsonNode> byStage =
                                pairs.stream().map(p -> p.path("byStage").path(stage)).toList();
                        md.append(" | ").append(winRate(sum(byStage)));
                    }
                    md.append(" |\n");
                });
    }

    /** {v2 승, 기준선 승, 무승부, 엇갈림} 합. */
    private static int[] sum(List<JsonNode> counts) {
        int[] total = new int[4];
        for (JsonNode c : counts) {
            total[0] += c.path("v2Wins").asInt(0);
            total[1] += c.path("v1Wins").asInt(0);
            total[2] += c.path("ties").asInt(0);
            total[3] += c.path("inconsistent").asInt(0);
        }
        return total;
    }

    /** (v2 승 + 무승부/2) / 판정 수. 판정이 없으면 {@code -}. */
    private static String winRate(int[] c) {
        int judged = c[0] + c[1] + c[2];
        return judged == 0 ? "-" : format((c[0] + 0.5 * c[2]) / judged, Kind.RATIO);
    }

    private static String row(List<String> key, List<JsonNode> scores) {
        return "| " + String.join(" | ", key) + " | " + scores.size() + " |";
    }

    private static String text(JsonNode node, String field) {
        String value = node.path(field).asString(null);
        return value == null || value.isBlank() ? "unknown" : value;
    }

    /** 정해 둔 순서의 위치. 목록에 없으면 맨 뒤. */
    private static int order(List<String> values, String value) {
        int i = values.indexOf(value);
        return i < 0 ? values.size() : i;
    }

    /** 숫자가 있는 저장소만 평균(개수는 합). 하나도 없으면 null. */
    private static Double aggregate(
            List<JsonNode> scores, Function<JsonNode, Double> value, Kind kind) {
        List<Double> values = scores.stream().map(value).filter(v -> v != null).toList();
        if (values.isEmpty()) {
            return null;
        }
        if (kind == Kind.COUNT) {
            return values.stream().mapToDouble(Double::doubleValue).sum();
        }
        OptionalDouble mean = values.stream().mapToDouble(Double::doubleValue).average();
        return mean.getAsDouble();
    }

    private static String format(Double value, Kind kind) {
        if (value == null) {
            return "-";
        }
        return switch (kind) {
            case COUNT -> String.valueOf(Math.round(value));
            case SCORE -> String.format(Locale.ROOT, "%.2f", value);
            case RATIO -> String.format(Locale.ROOT, "%.1f%%", value * 100);
        };
    }

    private static Double number(JsonNode scores, String metric, String field) {
        JsonNode value = scores.path(metric).path(field);
        return value.isNumber() ? value.asDouble() : null;
    }

    /** 지표 A에서 가장 낮은 단계의 값 (최종 100% 하한은 모든 단계가 100%여야 한다). */
    private static Double worstStage(JsonNode scores, String field) {
        Double worst = null;
        for (JsonNode stage : scores.path("A")) {
            JsonNode value = stage.path(field);
            if (value.isNumber()) {
                worst = worst == null ? value.asDouble() : Math.min(worst, value.asDouble());
            }
        }
        return worst;
    }
}
