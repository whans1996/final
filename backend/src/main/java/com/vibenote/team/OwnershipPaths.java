package com.vibenote.team;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 담당 폴더 경로 정리·검증·포함 판정 (T-1a AC5·AC6·AC7). 여기서는 형식만 본다. 실제 폴더인지는 기준 분석이 있을 때 {@link
 * TeamProjectService}가 그 분석의 파일 목록으로 본다 (WP-10 T7). DB를 보지 않는 순수 계산이다.
 */
public final class OwnershipPaths {

    static final int MAX_PATHS = 10;
    static final int MAX_LENGTH = 300;
    static final String FIELD = "paths";
    static final String REQUIRED = "담당 폴더 목록(paths)을 보내 주세요.";
    static final String TOO_MANY = "담당 폴더는 최대 10개까지 고를 수 있습니다.";
    static final String INVALID = "폴더 경로 형식이 올바르지 않습니다.";

    /** 기준 분석이 있을 때 그 분석에 아래 파일이 없는 폴더 (WP-10 T7 AC8). 뒤에 폴더를 쉼표로 잇는다. */
    static final String NOT_IN_ANALYSIS = "기준 분석에 없는 폴더예요: ";

    private OwnershipPaths() {}

    /**
     * 앞뒤 공백과 끝 {@code /}를 지우고, 겹치는 것은 처음 순서대로 하나만 남긴다. 형식이 틀린 항목이 하나라도 있으면 {@link #INVALID}, 정리한 뒤
     * 10개를 넘으면 {@link #TOO_MANY}로 {@code COMMON_400}을 던진다.
     */
    static List<String> normalize(List<String> paths) {
        if (paths == null) {
            throw invalid(REQUIRED);
        }
        Set<String> result = new LinkedHashSet<>();
        for (String raw : paths) {
            String path = clean(raw);
            if (!isValid(path)) {
                throw invalid(INVALID);
            }
            result.add(path);
        }
        if (result.size() > MAX_PATHS) {
            throw invalid(TOO_MANY);
        }
        return new ArrayList<>(result);
    }

    /** 파일 경로가 담당 폴더 중 하나와 같거나 그 아래에 있으면 true. 면접 NOT_MINE(T-1b)도 이 규칙을 쓴다. */
    public static boolean covers(List<String> owned, String filePath) {
        for (String dir : owned) {
            if (filePath.equals(dir) || filePath.startsWith(dir + "/")) {
                return true;
            }
        }
        return false;
    }

    private static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        String path = raw.strip();
        while (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    private static boolean isValid(String path) {
        if (path.isEmpty() || path.length() > MAX_LENGTH || path.contains("\\")) {
            return false;
        }
        if (path.startsWith("/")) {
            return false;
        }
        for (String segment : path.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                return false;
            }
        }
        return true;
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.COMMON_400, Map.of(FIELD, message));
    }
}
