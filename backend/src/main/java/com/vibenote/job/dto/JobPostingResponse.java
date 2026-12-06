package com.vibenote.job.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** 공채 한 건 (WP-8 AC17). 고용24에서 받은 값을 고치지 않는다 (앞뒤 공백만 뺌). */
@Schema(description = "공채속보 한 건")
public record JobPostingResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "공고 제목",
                        example = "2026년 하반기 신입사원 공개채용 (IT)")
                String title,
        @Schema(description = "회사명. 없으면 null", example = "○○공사", nullable = true) String company,
        @Schema(description = "접수 시작일. 없거나 형식이 다르면 null", example = "2026-12-01", nullable = true)
                LocalDate startDate,
        @Schema(description = "마감일. 없거나 형식이 다르면 null", example = "2026-12-15", nullable = true)
                LocalDate endDate,
        @Schema(
                        description = "채용사이트 주소. http(s)://가 아니면 null",
                        example = "https://recruit.example.or.kr/notice/123",
                        nullable = true)
                String url) {}
