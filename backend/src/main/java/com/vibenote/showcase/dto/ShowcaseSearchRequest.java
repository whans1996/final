package com.vibenote.showcase.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/** 공개 분석 목록 조건 {@code ?userId=&keyword=} (WP-13a AC15·AC17). keyword는 trim하고 비면 조건 없음. */
@Schema(description = "공개 분석 목록 조건")
public record ShowcaseSearchRequest(
        @Schema(description = "이 회원의 공개 분석만. 탈퇴했거나 없는 회원이면 빈 목록", example = "7") Long userId,
        @Schema(description = "제목·프로젝트 이름 부분 일치 (trim 후 50자 이하, 대소문자 무시)", example = "블로그")
                @Size(max = 50, message = "검색어는 50자 이하로 입력하세요.")
                String keyword) {

    public ShowcaseSearchRequest {
        if (keyword != null) {
            keyword = keyword.strip();
            if (keyword.isEmpty()) keyword = null;
        }
    }
}
