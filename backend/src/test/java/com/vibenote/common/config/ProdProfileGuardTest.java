package com.vibenote.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * WP-1 AC1 (N2·N12): prod 프로필 기동 검사. JWT 키·Refresh 쿠키 Secure·local 프로필 동시 켜짐·업로드 경로를 보고, 문제가 있으면 키
 * 이름만 담은 메시지로 기동을 멈춘다.
 */
class ProdProfileGuardTest {

    static final String GOOD_SECRET = "prod-test-secret-0123456789-abcdefghij";
    static final String ABSOLUTE_DIR = Path.of("build/prod-uploads").toAbsolutePath().toString();

    private ApplicationContextRunner runner(String profiles, String... properties) {
        return new ApplicationContextRunner()
                .withInitializer(ctx -> ctx.getEnvironment().setActiveProfiles(profiles.split(",")))
                .withUserConfiguration(ProdProfileGuard.class)
                .withPropertyValues(properties);
    }

    private static String[] good(String... extra) {
        String[] base = {
            "app.jwt.secret=" + GOOD_SECRET,
            "app.jwt.refresh-cookie-secure=true",
            "app.upload-dir=" + ABSOLUTE_DIR,
            // WP-2 AC9: DB 비밀번호·GitHub 토큰·실제 LLM 공급자 키
            "spring.datasource.password=db-secret",
            "analysis.fetch.github-token=gh-token",
            "llm.provider=gms",
            "llm.gms.api-key=gms-key"
        };
        String[] all = java.util.Arrays.copyOf(base, base.length + extra.length);
        System.arraycopy(extra, 0, all, base.length, extra.length);
        return all;
    }

    /** good()에서 key로 시작하는 값을 뺀다. */
    private static String[] goodWithout(String key, String... extra) {
        return java.util.Arrays.stream(good(extra))
                .filter(p -> !p.startsWith(key + "="))
                .toArray(String[]::new);
    }

    @Test
    void AC1_네_조건이_모두_맞으면_기동한다() {
        runner("prod", good()).run(ctx -> assertThat(ctx).hasNotFailed());
    }

    @Test
    void WP3_AC5_prod에서_가입_초대_코드를_끄면_기동하지_않는다() {
        runner("prod", good("app.signup.invite-required=false"))
                .run(ctx -> assertFailedWith(ctx, "app.signup.invite-required"));
    }

    @Test
    void AC1_prod가_아니면_검사하지_않는다() {
        runner("local", "app.jwt.secret=short", "app.upload-dir=./uploads")
                .run(ctx -> assertThat(ctx).hasNotFailed());
    }

    @Test
    void AC1_JWT_키가_비었으면_기동하지_않는다() {
        runner(
                        "prod",
                        "app.jwt.secret=",
                        "app.jwt.refresh-cookie-secure=true",
                        "app.upload-dir=" + ABSOLUTE_DIR)
                .run(ctx -> assertFailedWith(ctx, "app.jwt.secret"));
    }

    @Test
    void AC1_JWT_키가_32바이트_미만이면_기동하지_않는다() {
        runner(
                        "prod",
                        "app.jwt.secret=too-short-secret",
                        "app.jwt.refresh-cookie-secure=true",
                        "app.upload-dir=" + ABSOLUTE_DIR)
                .run(
                        ctx -> {
                            assertFailedWith(ctx, "app.jwt.secret");
                            assertThat(ctx.getStartupFailure())
                                    .rootCause()
                                    .message()
                                    .doesNotContain("too-short-secret");
                        });
    }

    @Test
    void AC1_개발_키를_쓰면_기동하지_않고_메시지에_값을_넣지_않는다() {
        String devKey = "local-dev-only-jwt-secret-do-not-use-in-production";
        runner(
                        "prod",
                        "app.jwt.secret=" + devKey,
                        "app.jwt.refresh-cookie-secure=true",
                        "app.upload-dir=" + ABSOLUTE_DIR)
                .run(
                        ctx -> {
                            assertFailedWith(ctx, "app.jwt.secret");
                            assertThat(ctx.getStartupFailure())
                                    .rootCause()
                                    .message()
                                    .doesNotContain(devKey);
                        });
    }

    @Test
    void AC1_Refresh_쿠키_Secure가_꺼져_있으면_기동하지_않는다() {
        runner(
                        "prod",
                        "app.jwt.secret=" + GOOD_SECRET,
                        "app.jwt.refresh-cookie-secure=false",
                        "app.upload-dir=" + ABSOLUTE_DIR)
                .run(ctx -> assertFailedWith(ctx, "app.jwt.refresh-cookie-secure"));
    }

    @Test
    void AC1_local_프로필이_함께_켜져_있으면_기동하지_않는다() {
        runner("prod,local", good()).run(ctx -> assertFailedWith(ctx, "local"));
    }

    @Test
    void AC1_업로드_경로가_상대_경로면_기동하지_않는다() {
        runner(
                        "prod",
                        "app.jwt.secret=" + GOOD_SECRET,
                        "app.jwt.refresh-cookie-secure=true",
                        "app.upload-dir=./uploads")
                .run(ctx -> assertFailedWith(ctx, "app.upload-dir"));
    }

    @Test
    void AC1_업로드_경로가_없으면_기동하지_않는다() {
        runner("prod", "app.jwt.secret=" + GOOD_SECRET, "app.jwt.refresh-cookie-secure=true")
                .run(ctx -> assertFailedWith(ctx, "app.upload-dir"));
    }

    @Test
    void AC1_여러_문제를_한_번에_알린다() {
        runner("prod,local", "app.jwt.secret=", "app.upload-dir=./uploads")
                .run(
                        ctx -> {
                            assertFailedWith(ctx, "app.jwt.secret");
                            assertFailedWith(ctx, "app.jwt.refresh-cookie-secure");
                            assertFailedWith(ctx, "local");
                            assertFailedWith(ctx, "app.upload-dir");
                        });
    }

    /** 실제 application-prod.yml: UPLOAD_DIR이 없어도 placeholder 예외 대신 가드가 키 이름으로 알린다 (리뷰 권장). */
    @Test
    void AC1_실제_prod_설정에서_UPLOAD_DIR이_없으면_가드가_키_이름으로_알린다() throws Exception {
        var env = new org.springframework.mock.env.MockEnvironment();
        new org.springframework.boot.env.YamlPropertySourceLoader()
                .load(
                        "prod",
                        new org.springframework.core.io.ClassPathResource("application-prod.yml"))
                .forEach(env.getPropertySources()::addLast);

        assertThat(ProdProfileGuard.problems(env))
                .anyMatch(problem -> problem.contains("app.upload-dir"));
    }

    /** AC2 뒷부분: local 프로필은 지금처럼 DEBUG·Swagger가 켜져 있다 (prod 설정이 local로 새지 않는다). */
    @Test
    void AC2_local_프로필은_DEBUG와_Swagger를_그대로_둔다() throws Exception {
        var sources =
                new org.springframework.boot.env.YamlPropertySourceLoader()
                        .load(
                                "local",
                                new org.springframework.core.io.ClassPathResource(
                                        "application-local.yml"));
        var local = sources.getFirst();
        assertThat(String.valueOf(local.getProperty("logging.level.com.vibenote")))
                .isEqualToIgnoringCase("debug");
        assertThat(local.getProperty("springdoc.api-docs.enabled")).isNull();
        assertThat(local.getProperty("springdoc.swagger-ui.enabled")).isNull();
    }

    // ───────────── WP-2 AC9 (R20·R17): 필수 env와 이메일 승격·면제 키 ─────────────

    @Test
    void AC9_DB_비밀번호가_비었으면_기동하지_않는다() {
        runner("prod", goodWithout("spring.datasource.password"))
                .run(ctx -> assertFailedWith(ctx, "DB_PASSWORD"));
    }

    @Test
    void AC9_GitHub_토큰이_비었으면_기동하지_않는다() {
        runner("prod", goodWithout("analysis.fetch.github-token"))
                .run(ctx -> assertFailedWith(ctx, "GITHUB_TOKEN"));
    }

    @Test
    void AC9_mock_LLM은_allow_mock_llm이_true일_때만_기동한다() {
        runner("prod", good("llm.provider=mock")).run(ctx -> assertFailedWith(ctx, "llm.provider"));
        runner("prod", good("llm.provider=mock", "app.deploy.allow-mock-llm=true"))
                .run(ctx -> assertThat(ctx).hasNotFailed());
    }

    @Test
    void AC7_O1c_openai인데_OpenAI_키가_비었으면_기동하지_않고_GMS_키는_선택이다() {
        runner("prod", goodWithout("llm.gms.api-key", "llm.provider=openai"))
                .run(ctx -> assertFailedWith(ctx, "OPENAI_API_KEY"));
        runner(
                        "prod",
                        goodWithout(
                                "llm.gms.api-key",
                                "llm.provider=openai",
                                "llm.openai.api-key=openai-key"))
                .run(ctx -> assertThat(ctx).hasNotFailed());
    }

    @Test
    void AC9_gms인데_키가_비었으면_기동하지_않는다() {
        runner("prod", goodWithout("llm.gms.api-key"))
                .run(ctx -> assertFailedWith(ctx, "GMS_API_KEY"));
    }

    @Test
    void AC9_관리자_이메일_승격_키가_있으면_기동하지_않고_값을_넣지_않는다() {
        runner("prod", good("app.admin.bootstrap-email=boss@vibe.dev"))
                .run(
                        ctx -> {
                            assertFailedWith(ctx, "ADMIN_BOOTSTRAP_EMAIL");
                            assertThat(ctx.getStartupFailure())
                                    .rootCause()
                                    .message()
                                    .doesNotContain("boss@vibe.dev");
                        });
        runner("prod", good("ADMIN_BOOTSTRAP_EMAIL=boss@vibe.dev"))
                .run(ctx -> assertFailedWith(ctx, "ADMIN_BOOTSTRAP_EMAIL"));
    }

    @Test
    void AC9_옛_이메일_한도_면제_키가_있으면_기동하지_않는다() {
        runner("prod", good("AI_LIMITS_EXEMPT_EMAILS=a@vibe.dev"))
                .run(ctx -> assertFailedWith(ctx, "AI_LIMITS_EXEMPT_EMAILS"));
        runner("prod", good("ai-limits.exempt-emails=a@vibe.dev"))
                .run(ctx -> assertFailedWith(ctx, "AI_LIMITS_EXEMPT_EMAILS"));
    }

    // ───────────── WP-2 AC12 (R16): prod + demo는 공개가 아닌 DEMO_PASSWORD가 있어야 한다 ─────────────

    @Test
    void AC12_demo와_함께_켜고_DEMO_PASSWORD가_없으면_기동하지_않는다() {
        runner("prod,demo", good()).run(ctx -> assertFailedWith(ctx, "DEMO_PASSWORD"));
    }

    @Test
    void AC12_DEMO_PASSWORD가_12자_미만이면_기동하지_않는다() {
        runner("prod,demo", good("app.demo.password=short-pw1"))
                .run(ctx -> assertFailedWith(ctx, "DEMO_PASSWORD"));
    }

    @Test
    void AC12_DEMO_PASSWORD가_공개_비밀번호면_기동하지_않고_값을_넣지_않는다() {
        runner("prod,demo", good("app.demo.password=VibeDemo2026!"))
                .run(
                        ctx -> {
                            assertFailedWith(ctx, "DEMO_PASSWORD");
                            assertThat(ctx.getStartupFailure())
                                    .rootCause()
                                    .message()
                                    .doesNotContain("VibeDemo2026!");
                        });
    }

    @Test
    void AC12_올바른_DEMO_PASSWORD면_기동한다() {
        runner("prod,demo", good("app.demo.password=a-strong-demo-password"))
                .run(ctx -> assertThat(ctx).hasNotFailed());
    }

    @Test
    void AC12_demo가_아니면_DEMO_PASSWORD를_보지_않는다() {
        runner("prod", good()).run(ctx -> assertThat(ctx).hasNotFailed());
    }

    private static void assertFailedWith(
            org.springframework.boot.test.context.assertj.AssertableApplicationContext ctx,
            String key) {
        assertThat(ctx).hasFailed();
        assertThat(ctx.getStartupFailure()).rootCause().message().contains(key);
    }
}
