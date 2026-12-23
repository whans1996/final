package com.vibenote.interview;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 면접 음성 답 받아쓰기 (FR-1e AC59·AC62). 면접 질문(I-1a)과 같은 Tag. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class TranscriptionController {

    private final TranscriptionService transcriptionService;

    public TranscriptionController(TranscriptionService transcriptionService) {
        this.transcriptionService = transcriptionService;
    }

    @Operation(
            summary = "면접 음성 답 받아쓰기",
            description =
                    "내 분석의 면접 질문에 녹음한 답을 글로 받아쓴다. 음성은 받아쓰기 공급자(OpenAI)에만 보내고 서버에 저장하지 않으며 응답 뒤 버린다."
                        + " 받아쓴 글을 고쳐 POST /api/interview-questions/{questionId}/answers로 보내면 일반 답과"
                        + " 같은 피드백을 탄다. 기본 mock 프로필은 고정 글을 돌려준다. 하루 한도(ai-limits.speech)는 성공만 센다.")
    @ApiResponse(responseCode = "200", description = "받아쓰기 성공")
    @ApiResponse(
            responseCode = "400",
            description =
                    "audio 파트가 없거나 비었음, webm·ogg·mp4·m4a가 아님, durationSeconds가 0 이하·180초 초과"
                            + " (SPEECH_400)",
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
            description = "같은 회원이 앞서 보낸 받아쓰기가 아직 진행 중 (SPEECH_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "413",
            description = "음성 파일이 10MB 초과 (SPEECH_413, multipart 상한에 먼저 걸리면 COMMON_413)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description =
                    "오늘 받아쓰기 하루 한도를 모두 씀 (SPEECH_429). 업로드가 한꺼번에 몰리면 COMMON_429와 Retry-After"
                            + " (MultipartConcurrencyFilter)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "502",
            description = "받아쓰기 공급자 실패·공급자 없음. 하루 한도를 차감하지 않는다 (SPEECH_502)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 토큰 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(
            value = "/api/interview-questions/{questionId:\\d+}/transcriptions",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TranscriptionResponse transcribe(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long questionId,
            @Parameter(description = "녹음 파일 (webm·ogg·mp4·m4a, 10MB·3분 이하)")
                    @RequestPart(value = "audio", required = false)
                    MultipartFile audio,
            @Parameter(
                            description =
                                    "브라우저가 잰 녹음 길이(초, 0 초과 180 이하). 필수, 없으면 SPEECH_400. multipart 폼"
                                            + " 필드로 보낸다(쿼리 문자열도 받는다)",
                            required = true,
                            example = "42.5")
                    @RequestParam(value = "durationSeconds", required = false)
                    Double durationSeconds) {
        return transcriptionService.transcribe(user.id(), questionId, audio, durationSeconds);
    }

    @Operation(
            summary = "흐름 내 말로 설명 받아쓰기",
            description =
                    "내 분석의 흐름 단원 \"내 말로\" 단계에서 녹음한 설명을 글로 받아쓴다 (UX-17 AC32). 음성은 저장하지 않는다. 받아쓴 글을"
                        + " 고쳐 POST …/flow-units/{unitId}/self-explanations로 보낸다. 형식·길이·하루 한도는 면접"
                        + " 음성 답과 같고 횟수를 함께 센다.")
    @ApiResponse(responseCode = "200", description = "받아쓰기 성공")
    @ApiResponse(
            responseCode = "400",
            description =
                    "audio 파트가 없거나 비었음, webm·ogg·mp4·m4a가 아님, durationSeconds가 0 이하·180초 초과"
                            + " (SPEECH_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·다른 회원의 분석 (ANALYSIS_404), 없거나 다 만들지 못한 흐름 (ANALYSIS_037)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "앞서 보낸 받아쓰기가 진행 중 (SPEECH_409), 분석이 끝나지 않음 (ANALYSIS_033)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "413",
            description = "음성 파일이 10MB 초과 (SPEECH_413, multipart 상한에 먼저 걸리면 COMMON_413)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description =
                    "오늘 받아쓰기 하루 한도를 모두 씀 (SPEECH_429). 업로드가 한꺼번에 몰리면 COMMON_429와 Retry-After"
                            + " (MultipartConcurrencyFilter)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "502",
            description = "받아쓰기 공급자 실패·공급자 없음. 하루 한도를 차감하지 않는다 (SPEECH_502)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 토큰 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(
            value = "/api/analyses/{id:\\d+}/flow-units/{unitId:\\d+}/transcriptions",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TranscriptionResponse transcribeFlow(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long unitId,
            @Parameter(description = "녹음 파일 (webm·ogg·mp4·m4a, 10MB·3분 이하)")
                    @RequestPart(value = "audio", required = false)
                    MultipartFile audio,
            @Parameter(
                            description =
                                    "브라우저가 잰 녹음 길이(초, 0 초과 180 이하). 필수, 없으면 SPEECH_400. multipart 폼"
                                            + " 필드로 보낸다(쿼리 문자열도 받는다)",
                            required = true,
                            example = "42.5")
                    @RequestParam(value = "durationSeconds", required = false)
                    Double durationSeconds) {
        return transcriptionService.transcribeFlow(user.id(), id, unitId, audio, durationSeconds);
    }
}
