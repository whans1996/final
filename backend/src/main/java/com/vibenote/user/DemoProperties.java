package com.vibenote.user;

import java.util.List;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 시연용 데모 회원 설정 ({@code app.demo.*}, docs/specs/WP-2-deploy-base.md AC12~AC14). 값은 {@code
 * application-demo.yml}에만 있어 demo 프로필이 아니면 목록이 비어 있다.
 *
 * @param emails 데모 회원 이메일 (db/demo/R__seed_demo_data.sql의 회원 8명). 이 회원은 탈퇴할 수 없다
 * @param password 배포 서버(prod + demo)에서 데모 회원 비밀번호로 다시 설정할 값 (환경변수 {@code DEMO_PASSWORD}). 로컬 demo는
 *     쓰지 않는다
 */
@ConfigurationProperties("app.demo")
public record DemoProperties(@DefaultValue List<String> emails, String password) {

    /** 데모 회원 이메일인지 (대소문자·앞뒤 공백 무시). */
    public boolean isDemoAccount(String email) {
        if (email == null) {
            return false;
        }
        String normalized = normalize(email);
        return emails.stream().map(DemoProperties::normalize).anyMatch(normalized::equals);
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
