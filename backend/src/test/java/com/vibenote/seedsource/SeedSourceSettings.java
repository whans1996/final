package com.vibenote.seedsource;

import java.util.Locale;
import java.util.function.Function;

/**
 * {@code ./gradlew seedSource -P...} 옵션 (K-3b AC9). Gradle이 {@code seedSource.<이름>} 시스템 속성으로 넘긴다.
 *
 * @param card {@code category/slug} 또는 {@code slug} (없으면 전체)
 * @param category 카테고리 (없으면 전체)
 * @param limit 판정할 최대 카드 수
 * @param force 같아도 다시 판정
 * @param judge false면 LLM 없이 열림만 확인 ({@code -Pjudge=none})
 * @param pauseMs 판정 호출 사이 대기
 */
record SeedSourceSettings(
        String card, String category, int limit, boolean force, boolean judge, long pauseMs) {

    static SeedSourceSettings from(Function<String, String> props) {
        String judge = value(props, "judge", "gms").toLowerCase(Locale.ROOT);
        if (!judge.equals("gms") && !judge.equals("none")) {
            throw new IllegalArgumentException("-Pjudge는 gms 또는 none이어야 합니다: " + judge);
        }
        int limit = Integer.parseInt(value(props, "limit", String.valueOf(Integer.MAX_VALUE)));
        if (limit < 1) throw new IllegalArgumentException("-Plimit는 1 이상이어야 합니다: " + limit);
        // -Pforce처럼 값 없이 주면 Gradle이 빈 문자열을 넘긴다 → true
        String force = props.apply("force");
        return new SeedSourceSettings(
                blankToNull(props.apply("card")),
                blankToNull(props.apply("category")),
                limit,
                force != null && (force.isBlank() || Boolean.parseBoolean(force.strip())),
                judge.equals("gms"),
                Long.parseLong(value(props, "pauseMs", "1000")));
    }

    private static String value(Function<String, String> props, String key, String fallback) {
        String v = props.apply(key);
        return v == null || v.isBlank() ? fallback : v.strip();
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.strip();
    }

    /** 카드·카테고리 거르기가 없으면 전체 실행이다 (없어진 카드의 결과를 지운다) */
    boolean isFullRun() {
        return card == null && category == null;
    }

    boolean matches(SeedCard c) {
        if (category != null && !c.path().startsWith(category + "/")) return false;
        if (card == null) return true;
        return card.contains("/") ? c.path().equals(card) : c.path().endsWith("/" + card);
    }

    /** 판정하려면 공급자가 GMS여야 한다 (초안을 쓴 Claude와 다른 계열, 결정로그 11-26) */
    void requireProvider(String provider) {
        if (!judge) return;
        if (provider == null || !provider.strip().equalsIgnoreCase("gms")) {
            throw new IllegalStateException(
                    "출처 대조 판정은 GMS만 씁니다 (LLM_PROVIDER="
                            + provider
                            + "). LLM_PROVIDER=gms로 실행하거나"
                            + " -Pjudge=none으로 열림만 확인하세요.");
        }
    }
}
