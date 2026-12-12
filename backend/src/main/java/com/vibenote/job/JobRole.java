package com.vibenote.job;

import java.util.Arrays;
import java.util.Optional;

/**
 * 직무 = NCS 세분류 하나 (WP-8 1.3절). 선언 순서가 고정 순서다. 이름·세분류·환승역은 {@code classpath:ncs/job-roles.json}
 * ({@link JobRoles})에 있다.
 */
public enum JobRole {
    APP_SW,
    DB,
    SECURITY,
    UI_UX,
    ARCHITECTURE,
    TEST;

    /** 허용 값 목록 ({@code @Pattern}·문서용). */
    public static final String PATTERN = "APP_SW|DB|SECURITY|UI_UX|ARCHITECTURE|TEST";

    /** 희망 직무 값이 6종 밖일 때 (AC3 {@code details.desiredJob}). */
    public static final String DESIRED_JOB_MESSAGE =
            "희망 직무는 APP_SW·DB·SECURITY·UI_UX·ARCHITECTURE·TEST 중 하나예요.";

    /** 직무 파라미터가 6종 밖일 때 (AC7·AC11·AC19 {@code details.job}·{@code details.code}). */
    public static final String CODE_MESSAGE =
            "직무는 APP_SW·DB·SECURITY·UI_UX·ARCHITECTURE·TEST 중 하나예요.";

    /** 정확히 같은 이름만 받는다 (대소문자 구분). null·빈 값·모르는 값이면 empty. */
    public static Optional<JobRole> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(r -> r.name().equals(value)).findFirst();
    }
}
