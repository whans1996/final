package com.vibenote.coverletter;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 자소서 검증 (WP-9 L1~L7). 면접·소개 자료처럼 분석 아래 기능이라 Tag는 AnalysisController와 같다. 본인만 본다 (R5). */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class CoverLetterController {

    private final CoverLetterService service;
    private final CoverLetterQuestionService questionService;

    public CoverLetterController(
            CoverLetterService service, CoverLetterQuestionService questionService) {
        this.service = service;
        this.questionService = questionService;
    }

    @Operation(
            summary = "자소서 검증 요청",
            description =
                    "내 DONE 분석의 코드로 자소서 문장마다 근거를 찾는다(CHECK) 또는 자소서 없이 쓸 거리를 찾는다(MATERIAL). 바로 202를"
                        + " 주고 백그라운드에서 처리하며 GET /api/cover-letters/{id}로 확인한다. 자소서를 고쳐 쓰거나 대신 쓰지"
                        + " 않는다. 원문은 saveOriginal이 true일 때만 남고, 아니면 처리가 끝날 때 지운다. 하루"
                        + " 5회(CHECK·MATERIAL 합, FAILED 제외).")
    @ApiResponse(responseCode = "202", description = "접수됨 (status PENDING)")
    @ApiResponse(
            responseCode = "400",
            description =
                    "text 50~3000자 밖·문장 40개 초과·MATERIAL에 text, consent가 true 아님, mode 값"
                            + " (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아님, 이 분석에 처리 중인 내 검증이 있음 (COVER_LETTER_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 자소서 확인 횟수 소진 (COVER_LETTER_429)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/analyses/{id:\\d+}/cover-letters")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CoverLetterAcceptedResponse requestCoverLetter(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @RequestBody CoverLetterRequest request) {
        return service.request(user.id(), id, request);
    }

    @Operation(
            summary = "자소서 확인 기록",
            description = "그 분석의 내 자소서 확인 기록을 최근 요청 순으로 최대 20개 준다. 원문·주장 요약은 없다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/analyses/{id:\\d+}/cover-letters")
    public List<CoverLetterSummaryResponse> listCoverLetters(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return service.list(user.id(), id);
    }

    @Operation(
            summary = "자소서 검증 결과",
            description =
                    "문장별 라벨(CONFIRMED·PARTIAL·NOT_FOUND·NOT_CODE)·근거·관련 카드·과장 경고, 예상 면접 질문, 자소서에 없는"
                        + " 강점. MATERIAL이면 쓸 거리·빈칸 질문·STAR 뼈대. 원문을 저장하지 않았으면 문장 text는 null이고 claim만"
                        + " 있다. 화면은 PENDING이면 3초마다 다시 부른다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 검증, 다른 회원의 검증 (관리자도 같다) (COVER_LETTER_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/cover-letters/{id:\\d+}")
    public CoverLetterResponse getCoverLetter(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return service.get(user.id(), id);
    }

    @Operation(summary = "자소서 검증 지우기", description = "검증 기록을 완전히 지운다.")
    @ApiResponse(responseCode = "204", description = "지움")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 검증, 다른 회원의 검증 (COVER_LETTER_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/api/cover-letters/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCoverLetter(@AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        service.delete(user.id(), id);
    }

    @Operation(
            summary = "자소서 원문 지우기",
            description = "저장한 원문만 지운다. 라벨·근거·주장 요약은 남는다. 원문이 이미 없어도 204.")
    @ApiResponse(responseCode = "204", description = "지움")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 검증, 다른 회원의 검증 (COVER_LETTER_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/api/cover-letters/{id:\\d+}/original")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCoverLetterOriginal(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        service.deleteOriginal(user.id(), id);
    }

    @Operation(
            summary = "자소서 카드를 면접 전 복습에 추가",
            description =
                    "DONE CHECK 검증에서 코드로 확인된(CONFIRMED·PARTIAL) 문장의 카드와 자소서에 없는 강점의 카드를 내일부터 복습"
                        + " 계획(사유 INTERVIEW)에 넣는다. 숨긴 카드는 빼고, 이미 복습 중(TODO)인 카드는 건너뛴다. 요청 본문은 없다.")
    @ApiResponse(responseCode = "200", description = "추가함 (카드가 없으면 added·skipped 0)")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 검증, 다른 회원의 검증 (COVER_LETTER_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "DONE인 자소서 확인(CHECK)이 아님 (COVER_LETTER_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/cover-letters/{id:\\d+}/review")
    public CoverLetterReviewResponse addCoverLetterReview(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return service.addReview(user.id(), id);
    }

    @Operation(
            summary = "자소서로 면접 질문 만들기",
            description =
                    "코드 근거 확인을 끝낸 내 자소서(CHECK·DONE)의 강조 문장(확인됨 → 일부 → 못 찾음 순, 코드와 무관한 문장 제외 최대"
                        + " 3개)에서 면접 질문 3개를 만들어 그 분석의 면접 목록에 붙인다. 바로 202를 주고 백그라운드에서 처리하며 GET"
                        + " /api/cover-letters/{id}의 questionStatus로 확인한다. 만든 질문은 GET"
                        + " /api/analyses/{id}/interview에 coverLetterId·coverLetterSentenceNo와 함께"
                        + " 나오고, 면접 질문 다시 만들기가 보관하지 않는다. 검증 하나에 한 번만 만든다 (FAILED면 다시 요청). 요청 본문은"
                        + " 없다.")
    @ApiResponse(responseCode = "202", description = "접수됨 (questionStatus PENDING)")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 검증, 다른 회원의 검증 (COVER_LETTER_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "DONE인 자소서 확인(CHECK)이 아님, 코드와 관련된 문장이 없음, 이미 만들었거나 만드는 중 (COVER_LETTER_409,"
                            + " 이유는 message)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "LLM 비상 스위치·서비스 하루 상한 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/cover-letters/{id:\\d+}/interview-questions")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CoverLetterQuestionsAcceptedResponse requestCoverLetterInterviewQuestions(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return questionService.request(user.id(), id);
    }
}
