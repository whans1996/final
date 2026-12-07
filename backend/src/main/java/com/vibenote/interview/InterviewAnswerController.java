package com.vibenote.interview;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 면접 답 보내기·AI 피드백 조회·다시 시도 (I-1b). 면접 질문(I-1a)과 같은 Tag. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class InterviewAnswerController {

    private final InterviewAnswerService answerService;

    public InterviewAnswerController(InterviewAnswerService answerService) {
        this.answerService = answerService;
    }

    @Operation(
            summary = "면접 답 보내기",
            description =
                    "내 분석의 면접 질문에 답을 보내고 바로 202를 준다. AI 피드백(짚은·빠진 포인트, 개념 오류, 보완 방향)은 백그라운드에서 만들며"
                        + " GET /api/interview-answers/{id}로 확인한다. 빠지거나 틀린 개념은 복습 계획에 자동으로 넣는다(사유"
                        + " INTERVIEW).")
    @ApiResponse(responseCode = "202", description = "접수됨 (status PENDING)")
    @ApiResponse(
            responseCode = "400",
            description =
                    "답이 없거나 앞뒤 공백을 뗀 뒤 10자 미만·2,000자 초과 (details.answer), elapsedSeconds가 0~3600"
                            + " 밖 (details.elapsedSeconds), followUpOf가 꼬리 질문이 있는 이 질문의 내 원래 답이 아님"
                            + " (details.followUpOf) (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 질문, 다른 회원 분석의 질문, 삭제된 분석의 질문 (INTERVIEW_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "질문을 다시 만드는 중이거나 그 질문에 피드백을 만드는 중인 답이 있음 (INTERVIEW_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 면접 답 피드백 하루 한도를 모두 씀 (INTERVIEW_002, F-28a). 409보다 뒤에 판정",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/interview-questions/{questionId:\\d+}/answers")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public InterviewAnswerResponse submitAnswer(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long questionId,
            @RequestBody InterviewAnswerRequest request) {
        return answerService.submit(user.id(), questionId, request);
    }

    @Operation(
            summary = "면접 답·피드백 조회",
            description = "내 답 하나와 AI 피드백. DONE이 아니면 feedback은 null. 화면은 PENDING이면 3초마다 다시 부른다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 답, 다른 회원의 답, 삭제된 분석의 답 (INTERVIEW_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/interview-answers/{answerId:\\d+}")
    public InterviewAnswerResponse getAnswer(
            @AuthenticationPrincipal AuthUser user, @PathVariable long answerId) {
        return answerService.get(user.id(), answerId);
    }

    @Operation(
            summary = "면접 답 피드백 다시 시도",
            description = "FAILED 답의 피드백을 같은 답으로 다시 만든다. 202를 바로 주고 GET으로 확인한다.")
    @ApiResponse(responseCode = "202", description = "접수됨 (status PENDING)")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 답, 다른 회원의 답, 삭제된 분석의 답 (INTERVIEW_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "FAILED가 아님, 질문을 다시 만드는 중, 그 질문에 피드백을 만드는 중인 다른 답이 있음 (INTERVIEW_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 면접 답 피드백 하루 한도를 모두 씀 (INTERVIEW_002, F-28a). 409보다 뒤에 판정",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/interview-answers/{answerId:\\d+}/retry")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public InterviewAnswerResponse retryAnswer(
            @AuthenticationPrincipal AuthUser user, @PathVariable long answerId) {
        return answerService.retry(user.id(), answerId);
    }
}
