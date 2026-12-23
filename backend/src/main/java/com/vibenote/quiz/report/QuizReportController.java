package com.vibenote.quiz.report;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.quiz.report.dto.QuizReportRequest;
import com.vibenote.quiz.report.dto.QuizReportResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 퀴즈 문항 신고 (UC-2 R1). */
@Tag(name = "퀴즈", description = "분석한 코드로 만든 객관식 퀴즈 조회, 다시 만들기, 풀이 제출·채점, 풀이 기록, 오답 노트")
@RestController
public class QuizReportController {

    private final QuizReportService service;

    public QuizReportController(QuizReportService service) {
        this.service = service;
    }

    @Operation(
            summary = "퀴즈 문항 \"문항이 틀렸어요\" 신고",
            description =
                    "볼 수 있는 문항(내 분석, 나에게 공유된 팀 분석)을 신고한다. 한 사람이 한 문항에 하나이고, 관리자 처리 전에 다시 보내면 사유·설명이"
                            + " 바뀐다(200). 관리자가 인정하면 문항이 무효가 되어 퀴즈·오답 노트·정답률에서 빠진다.")
    @ApiResponse(responseCode = "201", description = "새 신고")
    @ApiResponse(responseCode = "200", description = "처리 전 신고를 고침")
    @ApiResponse(
            responseCode = "400",
            description = "사유가 목록 밖·설명 300자 초과 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없거나 볼 수 없는 문항 (QUIZ_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "관리자가 이미 처리한 신고 (QUIZ_003)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/quiz-questions/{questionId}/reports")
    public ResponseEntity<QuizReportResponse> report(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long questionId,
            @Valid @RequestBody QuizReportRequest request) {
        QuizReportService.Saved saved = service.report(user.id(), questionId, request);
        return ResponseEntity.status(saved.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(saved.report());
    }
}
