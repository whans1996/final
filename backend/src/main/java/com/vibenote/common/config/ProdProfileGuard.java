package com.vibenote.common.config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

/**
 * prod 프로필 기동 검사 (docs/specs/WP-1-visibility-security.md AC1, 점검 문서 N2·N12). 공개 서버를 개발 키·http
 * 쿠키·local 설정·상대 업로드 경로로 띄우지 않게 기동을 멈춘다. 메시지에는 설정 키 이름만 넣고 값(비밀)은 넣지 않는다.
 *
 * <p>WP-2(docs/specs/WP-2-deploy-base.md AC9·AC12)가 필수 환경변수(DB 비밀번호·GitHub 토큰·LLM 키, R20), 이메일 문자열로
 * 관리자·한도 면제를 주는 옛 키 거부(R17), prod + demo일 때 공개가 아닌 {@code DEMO_PASSWORD}(R16)를 더한다.
 */
@Configuration(proxyBeanMethods = false)
@Profile("prod")
public class ProdProfileGuard {

    /** {@code JwtTokenProvider.MIN_SECRET_BYTES}와 같다. */
    static final int MIN_SECRET_BYTES = 32;

    /** application-local.yml 개발 키의 표식. 이 문자열이 든 키는 저장소에 공개되어 있다. */
    static final String DEV_KEY_MARK = "local-dev-only";

    /** data/demo/README.md에 적힌 데모 회원 공개 비밀번호. 배포 서버에서는 쓰지 못한다 (R16). */
    static final String PUBLIC_DEMO_PASSWORD = "VibeDemo2026!";

    /** 배포 서버 데모 비밀번호 최소 길이 (AC12). */
    static final int MIN_DEMO_PASSWORD_LENGTH = 12;

    public ProdProfileGuard(Environment env) {
        List<String> problems = problems(env);
        if (!problems.isEmpty()) {
            throw new IllegalStateException(
                    "prod 프로필 설정이 안전하지 않아 기동하지 않습니다: " + String.join(" / ", problems));
        }
    }

    static List<String> problems(Environment env) {
        List<String> problems = new ArrayList<>();
        String secret = env.getProperty("app.jwt.secret", "");
        if (secret.isBlank()) {
            problems.add("app.jwt.secret(JWT_SECRET)이 비었습니다");
        } else if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            problems.add("app.jwt.secret(JWT_SECRET)이 " + MIN_SECRET_BYTES + "바이트 미만입니다");
        } else if (secret.contains(DEV_KEY_MARK)) {
            problems.add("app.jwt.secret(JWT_SECRET)에 개발 전용 키를 쓰고 있습니다");
        }
        if (!env.getProperty("app.jwt.refresh-cookie-secure", Boolean.class, false)) {
            problems.add("app.jwt.refresh-cookie-secure가 true가 아닙니다");
        }
        if (Arrays.asList(env.getActiveProfiles()).contains("local")) {
            problems.add("local 프로필을 prod와 함께 켤 수 없습니다");
        }
        String uploadDir = env.getProperty("app.upload-dir", "");
        if (uploadDir.isBlank() || !Path.of(uploadDir).isAbsolute()) {
            problems.add("app.upload-dir(UPLOAD_DIR)이 절대 경로가 아닙니다");
        }
        deployProblems(env, problems);
        return problems;
    }

    /** WP-2 AC9·AC12. 메시지에는 키 이름만 넣는다. */
    private static void deployProblems(Environment env, List<String> problems) {
        if (blank(env, "spring.datasource.password")) {
            problems.add("spring.datasource.password(DB_PASSWORD)가 비었습니다");
        }
        if (blank(env, "analysis.fetch.github-token")) {
            problems.add("analysis.fetch.github-token(GITHUB_TOKEN)이 비었습니다");
        }
        String provider = env.getProperty("llm.provider", "mock").strip();
        if ("mock".equals(provider)
                && !env.getProperty("app.deploy.allow-mock-llm", Boolean.class, false)) {
            problems.add(
                    "llm.provider(LLM_PROVIDER)가 mock입니다 (로컬 compose 연습이면"
                            + " app.deploy.allow-mock-llm(ALLOW_MOCK_LLM)=true)");
        }
        if ("gms".equals(provider) && blank(env, "llm.gms.api-key")) {
            problems.add("llm.gms.api-key(GMS_API_KEY)가 비었습니다");
        }
        // O-1c AC7: openai는 OpenAI 키가 필수이고 GMS 키는 폴백용이라 선택이다
        if ("openai".equals(provider) && blank(env, "llm.openai.api-key")) {
            problems.add("llm.openai.api-key(OPENAI_API_KEY)가 비었습니다");
        }
        if (!blank(env, "app.admin.bootstrap-email") || !blank(env, "ADMIN_BOOTSTRAP_EMAIL")) {
            problems.add(
                    "ADMIN_BOOTSTRAP_EMAIL은 배포 서버에서 쓸 수 없습니다 (승격은 deploy/admin.sh promote <회원ID>)");
        }
        if (!blank(env, "ai-limits.exempt-emails") || !blank(env, "AI_LIMITS_EXEMPT_EMAILS")) {
            problems.add(
                    "AI_LIMITS_EXEMPT_EMAILS는 없어진 키입니다 (AI_LIMITS_EXEMPT_USER_IDS에 회원 ID를 적습니다)");
        }
        // WP-3 AC5: 공개 서버는 초대 코드로만 가입받는다 (7.8절 34)
        if (!env.getProperty("app.signup.invite-required", Boolean.class, true)) {
            problems.add("app.signup.invite-required(SIGNUP_INVITE_REQUIRED)가 false입니다");
        }
        if (Arrays.asList(env.getActiveProfiles()).contains("demo")) {
            String demoPassword = env.getProperty("app.demo.password", "");
            if (demoPassword.isBlank()
                    || demoPassword.length() < MIN_DEMO_PASSWORD_LENGTH
                    || PUBLIC_DEMO_PASSWORD.equals(demoPassword)) {
                problems.add(
                        "app.demo.password(DEMO_PASSWORD)가 비었거나 "
                                + MIN_DEMO_PASSWORD_LENGTH
                                + "자 미만이거나 공개 비밀번호입니다");
            }
        }
    }

    private static boolean blank(Environment env, String key) {
        return env.getProperty(key, "").isBlank();
    }
}
