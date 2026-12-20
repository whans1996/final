package com.vibenote.job.career.dto;

import com.vibenote.job.career.CareerJobRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 취업 목표 저장 요청 (UX-7 AC81·AC82). company·postingText는 앞뒤 공백을 지우고 비면 null(지움)로 본다. 면접일은 학습 목표의
 * 면접일(PATCH /api/users/me targetDate)을 그대로 쓴다.
 */
@Schema(description = "취업 목표 저장 요청. 보낸 값으로 통째로 바꾼다")
public record CareerGoalRequest(
        @Schema(
                        description = "희망 직무 (채용 직무명)",
                        example = "BACKEND",
                        allowableValues = {"BACKEND", "FRONTEND", "FULLSTACK", "DATA", "UNDECIDED"})
                @NotNull(message = CareerJobRole.MESSAGE)
                @Pattern(regexp = CareerJobRole.PATTERN, message = CareerJobRole.MESSAGE)
                String jobRole,
        @Schema(description = "목표 회사 (100자 이하, 선택)", example = "왜이코드", nullable = true)
                @Size(max = 100, message = COMPANY_MESSAGE)
                String company,
        @Schema(description = "채용 공고 본문 (5,000자 이하, 선택. 본인만 본다)", nullable = true)
                @Size(max = 5000, message = POSTING_MESSAGE)
                String postingText) {

    public static final String COMPANY_MESSAGE = "목표 회사는 100자 이하로 입력하세요.";
    public static final String POSTING_MESSAGE = "채용 공고는 5,000자 이하로 붙여 넣으세요.";

    public CareerGoalRequest {
        company = blankToNull(company);
        postingText = blankToNull(postingText);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }

    /** 로그에 공고 본문이 찍히지 않게 길이만 보인다 (AC92). */
    @Override
    public String toString() {
        return "CareerGoalRequest[jobRole="
                + jobRole
                + ", postingLength="
                + (postingText == null ? 0 : postingText.length())
                + "]";
    }
}
