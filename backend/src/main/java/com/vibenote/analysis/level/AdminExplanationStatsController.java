package com.vibenote.analysis.level;

import com.vibenote.analysis.level.dto.ExplanationReportStatsResponse;
import com.vibenote.common.AdminApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 관리자 설명 신고·수준 지표 (WP-6 F4). */
@Tag(name = AdminApiDocs.TAG, description = AdminApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/admin/explanation-reports")
public class AdminExplanationStatsController {

    private final ExplanationStatsService service;

    AdminExplanationStatsController(ExplanationStatsService service) {
        this.service = service;
    }

    @Operation(
            summary = "설명 신고·수준 지표",
            description =
                    "수준별 설명 묶음 수(기간 안에 DONE이 된 원래 수준 분석 + DONE 수준 전환 작업), 이유별 \"틀렸어요\" 신고 수,"
                            + " 수준 안 맞음 비율, 수준 전환 방향(원래 수준 → 만든 수준)별 DONE 작업 수.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "days가 1~90이 아님 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "관리자가 아님",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/stats")
    public ExplanationReportStatsResponse stats(
            @Parameter(description = "기간 (1~90일, 기본 30)", example = "30")
                    @RequestParam(required = false)
                    Integer days) {
        return service.stats(days);
    }
}
