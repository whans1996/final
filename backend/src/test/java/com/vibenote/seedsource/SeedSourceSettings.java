package com.vibenote.seedsource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * {@code ./gradlew seedSource -P...} 옵션 (K-3b AC9, K-3d AC6). Gradle이 {@code seedSource.<이름>} 시스템
 * 속성으로 넘긴다.
 *
 * @param card {@code category/slug} 또는 {@code slug} (없으면 전체)
 * @param category 카테고리 (없으면 전체)
 * @param cards {@code -Pcards=a/b,c/d}: 이 목록만 주어진 순서대로 판정한다 (K-3d AC6, 없으면 null)
 * @param limit 판정할 최대 카드 수
 * @param force 같아도 다시 판정
 * @param judgeWith 판정 공급자 {@code gms}(기본)·{@code gemini}(K-3d만, 결정로그 12-03). {@code -Pjudge=none}이면
 *     null(열림만 확인)
 * @param pauseMs 판정 호출 사이 대기
 */
record SeedSourceSettings(
        String card,
        String category,
        List<String> cards,
        int limit,
        boolean force,
        String judgeWith,
        long pauseMs) {

    static SeedSourceSettings from(Function<String, String> props) {
        String judge = value(props, "judge", "gms").toLowerCase(Locale.ROOT);
        if (!judge.equals("gms") && !judge.equals("gemini") && !judge.equals("none")) {
            throw new IllegalArgumentException("-Pjudge는 gms·gemini·none 중 하나여야 합니다: " + judge);
        }
        int limit = Integer.parseInt(value(props, "limit", String.valueOf(Integer.MAX_VALUE)));
        if (limit < 1) throw new IllegalArgumentException("-Plimit는 1 이상이어야 합니다: " + limit);
        // -Pforce처럼 값 없이 주면 Gradle이 빈 문자열을 넘긴다 → true
        String force = props.apply("force");
        String cardsValue = blankToNull(props.apply("cards"));
        SeedSourceSettings s =
                new SeedSourceSettings(
                        blankToNull(props.apply("card")),
                        blankToNull(props.apply("category")),
                        cardsValue == null
                                ? null
                                : Arrays.stream(cardsValue.split(","))
                                        .map(String::strip)
                                        .filter(c -> !c.isEmpty())
                                        .toList(),
                        limit,
                        force != null && (force.isBlank() || Boolean.parseBoolean(force.strip())),
                        judge.equals("none") ? null : judge,
                        Long.parseLong(value(props, "pauseMs", "1000")));
        // Gemini는 결제 키다. 러너는 판정 모델이 다른 결과를 모두 다시 판정하므로, 거르지 않고 돌리면 200장 전부를 판정한다 (K-3d AC6)
        if ("gemini".equals(s.judgeWith()) && s.isFullRun()) {
            throw new IllegalArgumentException(
                    "-Pjudge=gemini는 전체 실행을 하지 않습니다. -Pcards=<category/slug,…>(또는"
                            + " -Pcard·-Pcategory)로 대상을 주세요.");
        }
        return s;
    }

    private static String value(Function<String, String> props, String key, String fallback) {
        String v = props.apply(key);
        return v == null || v.isBlank() ? fallback : v.strip();
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.strip();
    }

    /** LLM으로 판정하는가 ({@code -Pjudge=none}이면 false) */
    boolean judge() {
        return judgeWith != null;
    }

    /** 카드·카테고리·목록 거르기가 없으면 전체 실행이다 (없어진 카드의 결과를 지운다) */
    boolean isFullRun() {
        return card == null && category == null && cards == null;
    }

    boolean matches(SeedCard c) {
        if (category != null && !c.path().startsWith(category + "/")) return false;
        if (card == null) return true;
        return card.contains("/") ? c.path().equals(card) : c.path().endsWith("/" + card);
    }

    /** 판정할 카드. {@code -Pcards}면 그 목록을 주어진 순서대로(없는 경로는 시작 전에 실패), 아니면 {@link #matches}로 거른다 */
    List<SeedCard> select(List<SeedCard> all) {
        if (cards == null) return all.stream().filter(this::matches).toList();
        Map<String, SeedCard> byPath =
                all.stream().collect(Collectors.toMap(SeedCard::path, c -> c, (a, b) -> a));
        List<String> missing = cards.stream().filter(p -> !byPath.containsKey(p)).toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("-Pcards에 없는 카드: " + String.join(", ", missing));
        }
        List<SeedCard> out = new ArrayList<>();
        for (String p : cards) if (!out.contains(byPath.get(p))) out.add(byPath.get(p));
        return out;
    }

    /** GMS로 판정하려면 공급자가 GMS여야 한다 (초안을 쓴 Claude와 다른 계열, 결정로그 11-26). Gemini는 이 설정을 보지 않는다 */
    void requireProvider(String provider) {
        if (!"gms".equals(judgeWith)) return;
        if (provider == null || !provider.strip().equalsIgnoreCase("gms")) {
            throw new IllegalStateException(
                    "출처 대조 판정은 GMS만 씁니다 (LLM_PROVIDER="
                            + provider
                            + "). LLM_PROVIDER=gms로 실행하거나"
                            + " -Pjudge=none으로 열림만 확인하세요. Gemini는 -Pjudge=gemini (K-3d).");
        }
    }
}
