package com.vibenote.quiz.report;

import com.vibenote.common.AdminApiDocs;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.quiz.report.dto.AdminQuizReportResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 퀴즈 문항 신고 처리 (UC-2 R1). /api/admin/**은 ADMIN만 (SecurityConfig). */
@Tag(name = AdminApiDocs.TAG, description = AdminApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/admin/quiz-reports")
public class AdminQuizReportController {

    private final QuizReportService service;

    public AdminQuizReportController(QuizReportService service) {
        this.service = service;
    }

    @Operation(summary = "퀴즈 신고 목록", description = "그 상태의 신고가 있는 문항을 문항마다 한 행으로 묶어 최근 신고 순으로 준다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "상태·페이지 값 오류 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "관리자 아님 (AUTH_403)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public PageResponse<AdminQuizReportResponse> list(
            @Parameter(
                            description = "신고 상태",
                            schema =
                                    @Schema(
                                            allowableValues = {"OPEN", "ACCEPTED", "REJECTED"},
                                            defaultValue = "OPEN"))
                    @RequestParam(defaultValue = "OPEN")
                    String status,
            @Valid @ParameterObject PageQuery page) {
        return service.list(status(status), page);
    }

    @Operation(
            summary = "퀴즈 신고 인정",
            description = "그 문항의 열린 신고를 모두 인정하고 문항을 무효·숨김으로 한다. 퀴즈·오답 노트·정답률·오답 복습 판정에서 빠진다.")
    @ApiResponse(responseCode = "204", description = "처리됨", content = @Content)
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "관리자 아님 (AUTH_403)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "열린 신고 없음 (QUIZ_002)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{questionId}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@PathVariable long questionId) {
        service.accept(questionId);
    }

    @Operation(summary = "퀴즈 신고 기각", description = "그 문항의 열린 신고를 모두 기각한다. 문항은 그대로다.")
    @ApiResponse(responseCode = "204", description = "처리됨", content = @Content)
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "관리자 아님 (AUTH_403)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "열린 신고 없음 (QUIZ_002)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{questionId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@PathVariable long questionId) {
        service.reject(questionId);
    }

    private static QuizReportStatus status(String value) {
        try {
            return QuizReportStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(
                    ErrorCode.COMMON_400,
                    Map.of("status", "status는 OPEN·ACCEPTED·REJECTED 중 하나입니다."));
        }
    }
}
