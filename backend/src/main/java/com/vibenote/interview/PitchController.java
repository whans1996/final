package com.vibenote.interview;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 프로젝트 소개 자료 요청·조회 (I-2). 경로가 분석 아래라 Tag는 AnalysisController와 같다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}")
public class PitchController {

    private final PitchService pitchService;

    public PitchController(PitchService pitchService) {
        this.pitchService = pitchService;
    }

    @Operation(
            summary = "프로젝트 소개 자료 요청",
            description =
                    "내 DONE 분석의 코드를 근거로 30초·2분 소개 스크립트와 기술 선택 이유(2~6개, 근거 코드 포함) 생성을 접수하고 바로 202를"
                            + " 준다. 생성은 백그라운드에서 진행되며 GET으로 확인한다. 처음 만들기(NONE)·다시 시도(FAILED, 횟수 안"
                            + " 씀)·다시 만들기(DONE, 분석당 2회)를 상태로 고른다.")
    @ApiResponse(responseCode = "202", description = "접수됨 (status PENDING)")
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
            description = "분석이 DONE이 아님, 이미 만드는 중(PENDING) (PITCH_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description =
                    "DONE 다시 만들기 횟수를 모두 씀 (PITCH_429), FAILED 다시 시도 3회를 모두 씀 (PITCH_002, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한이라 FAILED 다시 시도를 잠시 받지 않음 (LLM_001, WP-2b)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/pitch")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PitchResponse requestPitch(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return pitchService.request(user.id(), id);
    }

    @Operation(
            summary = "프로젝트 소개 자료 조회",
            description =
                    "내 분석의 소개 자료. 요청한 적이 없으면 status NONE. DONE이 아니면 content는 null. 관련 카드는 지금 숨김이"
                            + " 아닌 카드만 준다. 화면은 PENDING이면 3초마다 다시 부른다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/pitch")
    public PitchResponse getPitch(@AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return pitchService.get(user.id(), id);
    }

    @Operation(
            summary = "소개 스크립트 고치기",
            description =
                    "내가 고친 30초·2분 소개를 저장한다. AI 원본(content)은 그대로 두고 editedScript로 따로 준다. 다시 만들어도"
                            + " 고친 글은 남는다. 포트폴리오 Markdown은 고친 글을 쓴다.")
    @ApiResponse(responseCode = "200", description = "저장함 (소개 자료 조회와 같은 응답)")
    @ApiResponse(
            responseCode = "400",
            description =
                    "shortScript 1~600자·longScript 1~3,000자 밖 (COMMON_400,"
                            + " details.shortScript·longScript)",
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
            description = "소개 자료가 DONE이 아님 (PITCH_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/pitch/script")
    public PitchResponse savePitchScript(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @RequestBody PitchScriptRequest request) {
        return pitchService.saveScript(user.id(), id, request);
    }

    @Operation(summary = "고친 소개 스크립트 지우기", description = "고친 글을 지워 AI 원본으로 되돌린다.")
    @ApiResponse(responseCode = "204", description = "지움")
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
            description = "소개 자료가 DONE이 아님 (PITCH_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/pitch/script")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPitchScript(@AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        pitchService.resetScript(user.id(), id);
    }

    /** 내려받는 Markdown 형식. 매핑에 produces를 두지 않아 에러는 지금처럼 JSON으로 나간다. */
    private static final MediaType MARKDOWN =
            new MediaType("text", "markdown", StandardCharsets.UTF_8);

    @Operation(
            summary = "포트폴리오 Markdown 내보내기",
            description =
                    "내 분석의 요약·30초·2분 소개·기술 선택 이유(GitHub 저장소면 커밋 고정 링크)·구조·면접 예상 질문(DONE일 때)을"
                            + " Markdown 파일로 준다. 소개 자료가 DONE이 아니면 409. LLM을 부르지 않는다.")
    @ApiResponse(
            responseCode = "200",
            description = "Markdown 파일 (Content-Disposition attachment, filename*=UTF-8)",
            content = @Content(mediaType = "text/markdown", schema = @Schema(type = "string")))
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
            description = "소개 자료가 DONE이 아님 (PITCH_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/portfolio")
    public ResponseEntity<String> exportPortfolio(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        PitchService.Portfolio portfolio = pitchService.portfolio(user.id(), id);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(portfolio.filename(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .contentType(MARKDOWN)
                .body(portfolio.markdown());
    }
}
