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
 * <p>WP-2가 compose 환경변수·필수 env 검사(R20·R26)·demo 동시 기동 거부(R16)를 더한다.
 */
@Configuration(proxyBeanMethods = false)
@Profile("prod")
public class ProdProfileGuard {

    /** {@code JwtTokenProvider.MIN_SECRET_BYTES}와 같다. */
    static final int MIN_SECRET_BYTES = 32;

    /** application-local.yml 개발 키의 표식. 이 문자열이 든 키는 저장소에 공개되어 있다. */
    static final String DEV_KEY_MARK = "local-dev-only";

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
        return problems;
    }
}
