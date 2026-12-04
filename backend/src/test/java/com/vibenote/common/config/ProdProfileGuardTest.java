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

    private static String[] good() {
        return new String[] {
            "app.jwt.secret=" + GOOD_SECRET,
            "app.jwt.refresh-cookie-secure=true",
            "app.upload-dir=" + ABSOLUTE_DIR
        };
    }

    @Test
    void AC1_네_조건이_모두_맞으면_기동한다() {
        runner("prod", good()).run(ctx -> assertThat(ctx).hasNotFailed());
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

    private static void assertFailedWith(
            org.springframework.boot.test.context.assertj.AssertableApplicationContext ctx,
            String key) {
        assertThat(ctx).hasFailed();
        assertThat(ctx.getStartupFailure()).rootCause().message().contains(key);
    }
}
