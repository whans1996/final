package com.vibenote.analysis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 내 분석 목록 검색 조건 {@code ?keyword=&status=} (WP-11 U6 AC1~AC3). 페이지는 {@code PageQuery}로 따로 받는다.
 *
 * <p>status는 허용되지 않은 값도 {@code details.status}로 알려 주려고 문자열로 받는다. 둘 다 trim하고 비면 조건 없음(null)이다.
 */
@Schema(description = "내 분석 검색 조건")
public record AnalysisSearchRequest(
        @Schema(description = "제목·메모·프로젝트 이름 부분 일치 검색어 (trim 후 50자 이하, 대소문자 무시)", example = "결제")
                @Size(max = 50, message = "검색어는 50자 이하로 입력하세요.")
                String keyword,
        @Schema(
                        description =
                                "상태 묶음. DONE 완료, FAILED 실패·취소, RUNNING 그 밖(QUEUED~QUIZ). 없으면 전체",
                        allowableValues = {"DONE", "RUNNING", "FAILED"},
                        example = "DONE")
                @Pattern(
                        regexp = "DONE|RUNNING|FAILED",
                        message = "상태는 DONE, RUNNING, FAILED 중 하나여야 합니다.")
                String status) {

    private static final List<String> RUNNING =
            List.of(
                    "QUEUED",
                    "FETCHING",
                    "FILTERING",
                    "SELECTING",
                    "EXPLAINING",
                    "EXTRACTING",
                    "QUIZ");

    public AnalysisSearchRequest {
        keyword = blankToNull(keyword);
        status = blankToNull(status);
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** status 묶음에 드는 실제 상태 값. 조건이 없으면 null. */
    public List<String> statuses() {
        if (status == null) return null;
        return switch (status) {
            case "DONE" -> List.of("DONE");
            case "FAILED" -> List.of("FAILED");
            default -> RUNNING;
        };
    }
}
