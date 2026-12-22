package com.vibenote.analysis.practice;

import com.vibenote.analysis.AnalysisApiDocs;
import com.vibenote.analysis.AnalysisViewer;
import com.vibenote.analysis.search.AnalysisExport;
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
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** UX-7 AC89 실무 수준으로 고쳐 보기 과제, AC90 포트폴리오 Markdown. 둘 다 규칙으로 만들고 AI를 부르지 않는다. */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
public class PracticeController {

    private static final MediaType MARKDOWN =
            new MediaType("text", "markdown", StandardCharsets.UTF_8);

    private final PracticeTaskService taskService;
    private final AnalysisPortfolioService portfolioService;

    public PracticeController(
            PracticeTaskService taskService, AnalysisPortfolioService portfolioService) {
        this.taskService = taskService;
        this.portfolioService = portfolioService;
    }

    @Operation(
            summary = "실무 수준으로 고쳐 보기 과제",
            description =
                    "선정 파일 원문을 규칙으로 훑어 고쳐 볼 곳을 최대 3개 준다(비밀값 하드코딩, MyBatis ${}, 빈 catch, 같은 클래스의"
                        + " @Transactional 호출, 필드 주입 @Autowired, 확인 없는 테스트,"
                        + " System.out·printStackTrace, console.log, SELECT * 순). 규칙마다 하나가 원칙이고 2개가"
                        + " 안 되면 같은 규칙의 다른 곳으로 채운다. 테스트 파일은 확인 없는 테스트 규칙만 보고, 선정 밖 테스트 파일은 주인에게만"
                        + " 알린다. 비밀값은 돌려주지 않고 줄 번호만 준다. AI를 쓰지 않는다.")
    @ApiResponse(responseCode = "200", description = "과제 (못 찾으면 빈 배열)")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 볼 수 없는 분석, 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/analyses/{id:\\d+}/practice-tasks")
    public PracticeTasksResponse practiceTasks(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return taskService.tasks(AnalysisViewer.of(user, shareToken), id);
    }

    @Operation(
            summary = "포트폴리오 Markdown 내보내기",
            description =
                    "내 DONE 분석을 포트폴리오 Markdown 파일로 준다: 프로젝트 요약, 기술 스택, 한 장 그림(개요 레이어 순서의 Mermaid"
                        + " flowchart), 증명된 역량(이 분석에 붙은 숨기지 않은 공개 개념), 내가 답한 면접 질문(지금 묶음, 질문마다 가장"
                        + " 최근 원래 답). 소개 자료가 없어도 되고 AI를 쓰지 않는다. 파일 이름은 Content-Disposition"
                        + " filename*(UTF-8).")
    @ApiResponse(
            responseCode = "200",
            description = "Markdown 첨부",
            content = @Content(mediaType = "text/markdown", schema = @Schema(type = "string")))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 남의 분석, 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 끝나지 않음 (ANALYSIS_031)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/analyses/{id:\\d+}/portfolio.md")
    public ResponseEntity<String> portfolio(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        AnalysisExport export = portfolioService.portfolio(user.id(), id);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(export.filename(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .contentType(MARKDOWN)
                .body(export.markdown());
    }
}
