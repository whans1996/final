package com.vibenote.seedsource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;

class SeedSourceSettingsTest {

    private static SeedSourceSettings settings(Map<String, String> props) {
        return SeedSourceSettings.from(k -> props.get("seedSource." + k));
    }

    @Test
    void AC9_기본값은_전체_카드_GMS_판정_limit_없음_대기_1000ms다() {
        SeedSourceSettings s = settings(Map.of());

        assertThat(s.judge()).isTrue();
        assertThat(s.force()).isFalse();
        assertThat(s.limit()).isEqualTo(Integer.MAX_VALUE);
        assertThat(s.pauseMs()).isEqualTo(1000);
        assertThat(s.card()).isNull();
        assertThat(s.category()).isNull();
        assertThat(s.isFullRun()).isTrue();
    }

    @Test
    void AC9_옵션을_읽는다() {
        SeedSourceSettings s =
                settings(
                        Map.of(
                                "seedSource.card", "spring/transactional",
                                "seedSource.limit", "3",
                                "seedSource.force", "true",
                                "seedSource.judge", "none",
                                "seedSource.pauseMs", "0"));

        assertThat(s.judge()).isFalse();
        assertThat(s.force()).isTrue();
        assertThat(s.limit()).isEqualTo(3);
        assertThat(s.pauseMs()).isZero();
        assertThat(s.isFullRun()).isFalse();
        assertThat(
                        s.matches(
                                SeedCard.parse(
                                        "spring/transactional", "---\ncategory: spring\n---\n")))
                .isTrue();
        assertThat(s.matches(SeedCard.parse("spring/aop", "---\ncategory: spring\n---\n")))
                .isFalse();
    }

    @Test
    void AC9_card는_slug만_줘도_되고_category로_거를_수_있다() {
        assertThat(
                        settings(Map.of("seedSource.card", "aop"))
                                .matches(SeedCard.parse("spring/aop", "")))
                .isTrue();
        SeedSourceSettings byCategory = settings(Map.of("seedSource.category", "vue"));
        assertThat(byCategory.matches(SeedCard.parse("vue/ref", "---\ncategory: vue\n---\n")))
                .isTrue();
        assertThat(byCategory.matches(SeedCard.parse("spring/aop", "---\ncategory: spring\n---\n")))
                .isFalse();
    }

    @Test
    void AC9_공급자가_gms가_아니면_판정을_시작하지_않는다() {
        SeedSourceSettings s = settings(Map.of());

        assertThatThrownBy(() -> s.requireProvider("mock"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("출처 대조 판정은 GMS만");
        assertThatThrownBy(() -> s.requireProvider("gemini"))
                .isInstanceOf(IllegalStateException.class);
        s.requireProvider("GMS");
    }

    @Test
    void AC9_judge_none이면_공급자를_보지_않는다() {
        settings(Map.of("seedSource.judge", "none")).requireProvider("mock");
    }

    @Test
    void AC9_잘못된_값은_실패한다() {
        assertThatThrownBy(() -> settings(Map.of("seedSource.judge", "gemini")))
                .hasMessageContaining("judge");
        assertThatThrownBy(() -> settings(Map.of("seedSource.limit", "0")))
                .hasMessageContaining("limit");
    }

    @Test
    void AC9_값_없이_준_force도_다시_판정이다() {
        assertThat(settings(Map.of("seedSource.force", "")).force()).isTrue();
        assertThat(settings(Map.of("seedSource.force", "false")).force()).isFalse();
    }
}
