package com.vibenote.seedsource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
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
        assertThatThrownBy(() -> settings(Map.of("seedSource.judge", "ollama")))
                .hasMessageContaining("judge");
        assertThatThrownBy(() -> settings(Map.of("seedSource.limit", "0")))
                .hasMessageContaining("limit");
    }

    @Test
    void AC9_값_없이_준_force도_다시_판정이다() {
        assertThat(settings(Map.of("seedSource.force", "")).force()).isTrue();
        assertThat(settings(Map.of("seedSource.force", "false")).force()).isFalse();
    }

    private static SeedCard c(String path) {
        return SeedCard.parse(path, "---\ncategory: " + path.split("/")[0] + "\n---\n");
    }

    @Test
    void K3d_AC6_judge_gemini면_판정하고_LLM_PROVIDER를_보지_않는다() {
        SeedSourceSettings s =
                settings(Map.of("seedSource.judge", "gemini", "seedSource.cards", "spring/aop"));

        assertThat(s.judge()).isTrue();
        assertThat(s.judgeWith()).isEqualTo("gemini");
        s.requireProvider("mock");
        s.requireProvider(null);
    }

    @Test
    void K3d_AC6_judge_gms는_지금처럼_공급자가_gms여야_한다() {
        assertThat(settings(Map.of()).judgeWith()).isEqualTo("gms");
        assertThat(settings(Map.of("seedSource.judge", "none")).judgeWith()).isNull();
        assertThatThrownBy(() -> settings(Map.of()).requireProvider("gemini"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void K3d_AC6_cards는_목록만_주어진_순서대로_고른다() {
        SeedSourceSettings s =
                settings(Map.of("seedSource.cards", " vue/ref , spring/aop,java/record "));
        List<SeedCard> all =
                List.of(c("java/record"), c("spring/aop"), c("spring/tx"), c("vue/ref"));

        assertThat(s.select(all))
                .extracting(SeedCard::path)
                .containsExactly("vue/ref", "spring/aop", "java/record");
        assertThat(s.isFullRun()).isFalse();
    }

    @Test
    void K3d_AC6_cards에_없는_경로가_있으면_시작_전에_실패한다() {
        SeedSourceSettings s = settings(Map.of("seedSource.cards", "spring/aop,spring/nope"));

        assertThatThrownBy(() -> s.select(List.of(c("spring/aop"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("spring/nope");
    }

    @Test
    void K3d_AC6_cards가_없으면_select는_지금처럼_거른다() {
        SeedSourceSettings s = settings(Map.of("seedSource.category", "spring"));

        assertThat(s.select(List.of(c("java/record"), c("spring/aop"))))
                .extracting(SeedCard::path)
                .containsExactly("spring/aop");
    }

    @Test
    void K3d_AC6_gemini로_전체를_판정하려면_시작_전에_실패한다() {
        assertThatThrownBy(() -> settings(Map.of("seedSource.judge", "gemini")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("-Pcards");
    }
}
