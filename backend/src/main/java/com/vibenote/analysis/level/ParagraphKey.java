package com.vibenote.analysis.level;

import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 고치기(I3)·신고(C5)의 대상 문단 (WP-6 1.3절). {@code field}는 OVERVIEW {@code summary}, FILE {@code
 * summary·whyThisWay·commonMisconception}, FLOW {@code summary·steps.{i}}(i는 0부터)다.
 */
public record ParagraphKey(Level level, ExplanationTarget targetType, long targetId, String field) {

    static final String FIELD_INVALID = "문단 이름이 올바르지 않습니다.";
    static final String TARGET_INVALID = "targetType은 OVERVIEW·FILE·FLOW 중 하나입니다.";

    private static final Pattern STEP = Pattern.compile("steps\\.(0|[1-9]\\d{0,2})");
    private static final Set<String> FILE_FIELDS =
            Set.of("summary", "whyThisWay", "commonMisconception");

    /** 요청 값으로 만든다. 형식이 틀리면 COMMON_400 (AC19·AC23). */
    static ParagraphKey parse(String level, String targetType, Long targetId, String field) {
        Level parsedLevel = LevelRunService.parseLevel(level);
        ExplanationTarget type;
        try {
            type = targetType == null ? null : ExplanationTarget.valueOf(targetType);
        } catch (IllegalArgumentException e) {
            type = null;
        }
        if (type == null) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("targetType", TARGET_INVALID));
        }
        if (targetId == null || targetId <= 0) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("targetId", FIELD_INVALID));
        }
        if (field == null || !validField(type, field)) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("field", FIELD_INVALID));
        }
        return new ParagraphKey(parsedLevel, type, targetId, field);
    }

    private static boolean validField(ExplanationTarget type, String field) {
        return switch (type) {
            case OVERVIEW -> field.equals("summary");
            case FILE -> FILE_FIELDS.contains(field);
            case FLOW -> field.equals("summary") || STEP.matcher(field).matches();
        };
    }

    static String stepField(int index) {
        return "steps." + index;
    }
}
