package com.vibenote.analysis.fetch;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * 저장소 분석 범위: 브랜치와 하위 폴더 (WP-4 AC22·AC23). 빈 값은 기본 브랜치·저장소 전체다. 주소 + 브랜치 + 폴더가 프로젝트를 구분한다. 형식은 FE
 * {@code utils/sourceScope.js}와 같다. 허용 문자가 ASCII뿐이라 DB 열을 {@code ascii}로 둔다 (V46).
 *
 * @param ref 브랜치. 빈 값이면 기본 브랜치
 * @param subdir 앞뒤 {@code /}를 뗀 상대 경로. 빈 값이면 전체
 */
public record SourceScope(String ref, String subdir) {

    public static final SourceScope EMPTY = new SourceScope("", "");

    public static final String BRANCH_INVALID = "브랜치 이름은 영문·숫자와 . _ / - 로 100자까지 쓸 수 있습니다.";
    public static final String SUBDIR_INVALID =
            "하위 폴더는 backend, apps/api처럼 저장소 안 경로로 200자까지 쓸 수 있습니다.";

    static final int MAX_BRANCH = 100;
    static final int MAX_SUBDIR = 200;
    private static final int MAX_NAME = 100;

    private static final Pattern BRANCH = Pattern.compile("[A-Za-z0-9._/-]{1,100}");
    private static final Pattern SEGMENT = Pattern.compile("[A-Za-z0-9._-]+");

    public SourceScope {
        ref = ref == null ? "" : ref;
        subdir = subdir == null ? "" : subdir;
    }

    public boolean isEmpty() {
        return ref.isEmpty() && subdir.isEmpty();
    }

    public boolean hasRef() {
        return !ref.isEmpty();
    }

    /** 앞뒤 공백을 뗀 브랜치가 형식에 맞으면 true. 빈 값도 true. */
    public static boolean validBranch(String value) {
        String v = value == null ? "" : value.strip();
        if (v.isEmpty()) {
            return true;
        }
        return BRANCH.matcher(v).matches()
                && !v.contains("..")
                && !v.contains("//")
                && !v.startsWith("/")
                && !v.startsWith("-")
                && !v.endsWith("/")
                && !v.endsWith(".lock")
                // git check-ref-format: 조각은 .으로 시작하지 않고 이름은 .으로 끝나지 않는다 (zipball/. 같은 경로 정규화 방지)
                && !v.startsWith(".")
                && !v.contains("/.")
                && !v.endsWith(".");
    }

    /** 앞뒤 공백과 {@code /}를 뗀 폴더 경로. */
    public static String normalizeSubdir(String value) {
        String v = value == null ? "" : value.strip();
        int start = 0;
        int end = v.length();
        while (start < end && v.charAt(start) == '/') {
            start++;
        }
        while (end > start && v.charAt(end - 1) == '/') {
            end--;
        }
        return v.substring(start, end);
    }

    /** 정리한 폴더가 형식에 맞으면 true. 빈 값도 true. */
    public static boolean validSubdir(String value) {
        String v = normalizeSubdir(value);
        if (v.isEmpty()) {
            return true;
        }
        return v.length() <= MAX_SUBDIR
                && Arrays.stream(v.split("/", -1))
                        .allMatch(
                                s ->
                                        SEGMENT.matcher(s).matches()
                                                && !s.equals("..")
                                                && !s.equals("."));
    }

    /** 검증을 통과한 값으로 만든다. 형식이 틀리면 {@link IllegalArgumentException}. */
    public static SourceScope of(String branch, String subdir) {
        if (!validBranch(branch) || !validSubdir(subdir)) {
            throw new IllegalArgumentException("분석 범위 형식이 아님");
        }
        return new SourceScope(branch == null ? "" : branch.strip(), normalizeSubdir(subdir));
    }

    /**
     * 프로젝트·분석 이름: {@code repo}, {@code repo (dev)}, {@code repo / backend}, {@code repo (dev) /
     * backend}. 100자에서 자른다.
     */
    public String label(String repoName) {
        StringBuilder name = new StringBuilder(repoName);
        if (hasRef()) {
            name.append(" (").append(ref).append(')');
        }
        if (!subdir.isEmpty()) {
            name.append(" / ").append(subdir);
        }
        return name.length() <= MAX_NAME ? name.toString() : name.substring(0, MAX_NAME);
    }
}
