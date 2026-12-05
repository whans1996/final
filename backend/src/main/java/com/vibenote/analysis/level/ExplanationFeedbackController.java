package com.vibenote.analysis.level;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.level.dto.ExplanationNoteRequest;
import com.vibenote.analysis.level.dto.ExplanationParagraph;
import com.vibenote.analysis.level.dto.ExplanationReportRequest;
import com.vibenote.analysis.level.dto.ExplanationReportResponse;
import com.vibenote.analysis.share.ShareTokens;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 설명 고치기·메모(WP-6 I3)와 "틀렸어요" 신고(C5). 원본 설명은 바꾸지 않는다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses/{id:\\d+}")
public class ExplanationFeedbackController {

    private static final String PARAGRAPH_400 =
            "level·targetType·field 형식, text 1~2,000자·memo 1~500자가 아님 (COMMON_400)";

    private final ExplanationFeedbackService service;

    ExplanationFeedbackController(ExplanationFeedbackService service) {
        this.service = service;
    }

    @Operation(
            summary = "설명 문단 고치기·메모",
            description =
                    "주인이 한 수준의 문단 하나를 고치거나 메모를 단다. 고친 글은 누구에게나 \"작성자 수정\"으로 보이고 AI 원문은"
                            + " aiText로 남는다. 메모는 주인에게만 보인다. text·memo가 null이면 그것을 지우고, 둘 다 null이면"
                            + " 행을 지운다. 원본 설명 행은 바뀌지 않는다.")
    @ApiResponse(responseCode = "200", description = "저장한 문단")
    @ApiResponse(
            responseCode = "400",
            description = PARAGRAPH_400,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "주인이 아니거나 없는·삭제된 분석 (ANALYSIS_404), 그 수준에 없는 문단 (ANALYSIS_018)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/explanation-notes")
    public ExplanationParagraph saveNote(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @RequestBody ExplanationNoteRequest request) {
        return service.saveNote(user.id(), id, request);
    }

    @Operation(summary = "설명 문단 고친 글·메모 지우기", description = "고친 글과 메모를 모두 지워 AI 원문으로 되돌린다.")
    @ApiResponse(responseCode = "204", description = "지움")
    @ApiResponse(
            responseCode = "400",
            description = "level·targetType·field 형식이 틀림 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "주인이 아니거나 없는·삭제된 분석 (ANALYSIS_404), 그 수준에 없는 문단 (ANALYSIS_018)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    // 쿼리 4개는 문서상 필수지만 @RequestParam은 선택으로 받는다: 빠져도 분석 권한(404)을 먼저 보고 그 뒤 COMMON_400(details)을 주는
    // 순서(AC23)를 지키려고
    @DeleteMapping("/explanation-notes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Parameter(description = "수준", example = "SENIOR", required = true)
                    @Schema(allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"})
                    @RequestParam(required = false)
                    String level,
            @Parameter(description = "문단 단위 종류", example = "FILE", required = true)
                    @Schema(allowableValues = {"OVERVIEW", "FILE", "FLOW"})
                    @RequestParam(required = false)
                    String targetType,
            @Parameter(
                            description = "OVERVIEW면 분석 ID, FILE이면 파일 ID, FLOW면 흐름 ID",
                            example = "12",
                            required = true)
                    @RequestParam(required = false)
                    Long targetId,
            @Parameter(description = "문단 이름", example = "summary", required = true)
                    @RequestParam(required = false)
                    String field) {
        service.deleteNote(user.id(), id, level, targetType, targetId, field);
    }

    @Operation(
            summary = "설명 문단 \"틀렸어요\" 신고",
            description =
                    "분석을 볼 수 있는 로그인 회원이 문단 하나를 신고한다. 같은 문단을 다시 신고하면 행은 하나이고 이유만 바뀐다."
                            + " 관리자 수준 지표(F4)에 쓰인다.")
    @ApiResponse(responseCode = "200", description = "저장한 신고")
    @ApiResponse(
            responseCode = "400",
            description = "level·targetType·field·reason 형식이 틀림 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (비밀 링크만으로는 신고할 수 없음)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "볼 수 없는 분석 (ANALYSIS_404), 그 수준에 없거나 볼 수 없는 문단 (ANALYSIS_018)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/explanation-reports")
    public ExplanationReportResponse report(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 로그인 회원이 링크로 본 비공개 분석도 신고할 수 있다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @RequestBody ExplanationReportRequest request) {
        return new ExplanationReportResponse(
                service.report(AnalysisViewer.of(user, shareToken), id, request).name());
    }
}
