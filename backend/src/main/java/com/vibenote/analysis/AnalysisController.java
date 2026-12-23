package com.vibenote.analysis;

import com.vibenote.analysis.concept.AnalysisConceptService;
import com.vibenote.analysis.concept.AnalysisConceptsResponse;
import com.vibenote.analysis.concept.ConceptLinkCreateRequest;
import com.vibenote.analysis.concept.ConceptLinkHideRequest;
import com.vibenote.analysis.concept.ConceptRerunResponse;
import com.vibenote.analysis.concept.ConceptRerunService;
import com.vibenote.analysis.dto.AnalysisDetailResponse;
import com.vibenote.analysis.dto.AnalysisEstimateResponse;
import com.vibenote.analysis.dto.AnalysisFileResponse;
import com.vibenote.analysis.dto.AnalysisFileSummaryResponse;
import com.vibenote.analysis.dto.AnalysisSearchRequest;
import com.vibenote.analysis.dto.AnalysisStatusResponse;
import com.vibenote.analysis.dto.AnalysisSummaryResponse;
import com.vibenote.analysis.dto.CreateAnalysisRequest;
import com.vibenote.analysis.dto.CreateAnalysisResponse;
import com.vibenote.analysis.dto.UpdateAnalysisRequest;
import com.vibenote.analysis.dto.UpdateFileSelectionRequest;
import com.vibenote.analysis.dto.UpdateVisibilityRequest;
import com.vibenote.analysis.dto.VisibilityPreviewResponse;
import com.vibenote.analysis.dto.VisibilityResponse;
import com.vibenote.analysis.explain.FileExplainRequestService;
import com.vibenote.analysis.explain.FileSelectionService;
import com.vibenote.analysis.share.ShareTokens;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.common.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 분석 요청(ZIP F-05a·저장소 URL F-05b), 내 분석 목록, 진행 상태 (F-05a), 상세·파일 조회 (F-06), 개념 조회 (F-08), 수정·공개·삭제와
 * 공개 분석 열람 (F-19), 실패 분석 재실행 (L-1a).
 */
@Tag(name = AnalysisApiDocs.TAG, description = AnalysisApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/analyses")
public class AnalysisController {

    private final AnalysisService analysisService;
    private final AnalysisConceptService analysisConceptService;
    private final FileExplainRequestService fileExplainRequestService;
    private final FileSelectionService fileSelectionService;
    private final ConceptRerunService conceptRerunService;

    public AnalysisController(
            AnalysisService analysisService,
            AnalysisConceptService analysisConceptService,
            FileExplainRequestService fileExplainRequestService,
            FileSelectionService fileSelectionService,
            ConceptRerunService conceptRerunService) {
        this.analysisService = analysisService;
        this.analysisConceptService = analysisConceptService;
        this.fileExplainRequestService = fileExplainRequestService;
        this.fileSelectionService = fileSelectionService;
        this.conceptRerunService = conceptRerunService;
    }

    @Operation(
            summary = "분석 요청 (ZIP·저장소 URL)",
            description =
                    "ZIP 파일(file) 또는 공개 GitHub·GitLab(gitlab.com) 저장소 주소(sourceUrl) 중 하나를 접수하고 바로"
                            + " 202를 준다. 저장소는 기본 브랜치 아카이브를 백그라운드 FETCHING 단계에서 받는다. 코드 수집·필터·선별은"
                            + " 백그라운드에서 진행되며 상태는 /api/analyses/{id}/status로 확인한다. 하루(Asia/Seoul)"
                            + " 5회까지(ZIP·URL 합산)이며 FAILED는 세지 않는다.")
    @ApiResponse(responseCode = "202", description = "접수됨")
    @ApiResponse(
            responseCode = "400",
            description =
                    "검증 실패 (COMMON_400,"
                            + " details.file·sourceUrl·consent·level·projectId·branch·subdir)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "413",
            description = "업로드 10MB 초과 (COMMON_413)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "projectId가 없거나 남의 프로젝트 (PROJECT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 분석 요청 횟수를 다 씀 (ANALYSIS_429)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CreateAnalysisResponse create(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "프로젝트 ZIP (.zip, 10MB 이하). sourceUrl과 둘 중 하나만 보낸다")
                    @RequestPart(value = "file", required = false)
                    MultipartFile file,
            @Parameter(
                            description =
                                    "공개 GitHub·GitLab(gitlab.com) 저장소 주소 (500자 이하, 브랜치·파일 경로 없이)."
                                            + " file과 둘 중 하나만 보낸다",
                            schema =
                                    @Schema(
                                            type = "string",
                                            maxLength = 500,
                                            example = "https://github.com/octo/todo-app"))
                    @RequestPart(value = "sourceUrl", required = false)
                    String sourceUrl,
            @Parameter(
                            description = "분석 수준. 생략하면 내 프로필 수준",
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"}))
                    @RequestPart(value = "level", required = false)
                    String level,
            @Parameter(
                            description = "외부 AI 모델(OpenAI) 전송 고지 동의. true여야 한다",
                            required = true,
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"true"}))
                    @RequestPart(value = "consent", required = false)
                    String consent,
            @Parameter(
                            description =
                                    "붙일 내 프로젝트 ID (P-1a). 없으면 저장소는 같은 주소의 내 프로젝트(없으면 새로),"
                                            + " ZIP은 새 프로젝트에 붙는다. 저장소 프로젝트에는 같은 주소만, ZIP 프로젝트에는"
                                            + " ZIP만 보낼 수 있다",
                            schema = @Schema(type = "string", example = "12"))
                    @RequestPart(value = "projectId", required = false)
                    String projectId,
            @Parameter(
                            description =
                                    "분석할 브랜치 (WP-4 AC22, 저장소 주소만). 영문·숫자·. _ / -, 100자 이하. 생략하면 기본"
                                            + " 브랜치. 없는 브랜치면 분석이 FAILED ANALYSIS_022",
                            schema = @Schema(type = "string", maxLength = 100, example = "dev"))
                    @RequestPart(value = "branch", required = false)
                    String branch,
            @Parameter(
                            description =
                                    "이 폴더 아래만 분석 (WP-4 AC22). 저장소 안 상대 경로, 조각은 영문·숫자·. _ -, 200자"
                                            + " 이하. 앞뒤 /는 뗀다. 생략하면 전체",
                            schema = @Schema(type = "string", maxLength = 200, example = "backend"))
                    @RequestPart(value = "subdir", required = false)
                    String subdir,
            @Parameter(
                            description =
                                    "중점 (WP-5 AC32, 선택, 200자 이하). 경로에 중점 낱말이 든 파일을 더 고르고 개요·파일 설명에"
                                            + " 참고로 넣는다. 넘으면 COMMON_400",
                            schema =
                                    @Schema(
                                            type = "string",
                                            maxLength = 200,
                                            example = "로그인과 JWT 인증 흐름"))
                    @RequestPart(value = "focus", required = false)
                    String focus,
            @Parameter(
                            description =
                                    "모든 파일 해설 (AX-1). 없거나 true면 분석이 끝난 뒤 모든 코드 파일을 비밀·설정값을 지우고 AI로"
                                            + " 요약한다. false면 선별한 30개만 AI에 보낸다",
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"true", "false"}))
                    @RequestPart(value = "fullAnalysis", required = false)
                    String fullAnalysis) {
        return analysisService.request(
                user.id(),
                CreateAnalysisRequest.of(
                        file,
                        sourceUrl,
                        level,
                        consent,
                        projectId,
                        branch,
                        subdir,
                        focus,
                        fullAnalysis));
    }

    @Operation(
            summary = "실패한 저장소 분석 재실행",
            description =
                    "FAILED로 끝난 내 저장소 URL 분석을 같은 주소·수준·제목·메모로 새 분석으로 다시 접수하고 202를 준다. 실패한 분석은"
                            + " 삭제된다(F-19 삭제와 같음). 새 분석은 비공개이고 오늘 요청 1회로 센다. ZIP 분석은 원본을 보관하지 않아 다시"
                            + " 올려야 한다.")
    @ApiResponse(responseCode = "202", description = "새 분석 접수됨")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석(공개·팀 공유여도), 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "ZIP 분석이거나 FAILED가 아닌 분석 (ANALYSIS_008)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 분석 요청 횟수를 다 씀 (ANALYSIS_429)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{id:\\d+}/rerun")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CreateAnalysisResponse rerun(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return analysisService.rerun(user.id(), id);
    }

    @Operation(
            summary = "내 분석 목록·검색",
            description =
                    "삭제하지 않은 내 분석을 요청 시각 최신순으로 준다. keyword는 제목·메모·프로젝트 이름 부분 일치(대소문자 무시),"
                            + " status는 DONE·RUNNING(QUEUED~QUIZ)·FAILED 묶음 (WP-11 U6).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "page·size 범위 밖, 검색어 50자 초과, 모르는 status (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public PageResponse<AnalysisSummaryResponse> list(
            @AuthenticationPrincipal AuthUser user,
            @Valid @ParameterObject AnalysisSearchRequest search,
            @Valid @ParameterObject PageQuery query) {
        return analysisService.listMine(user.id(), search, query);
    }

    @Operation(
            summary = "분석 예상 소요 시간",
            description =
                    "최근 DONE 분석 20개(전체 회원, 재실행 포함)의 소요 시간(완료 시각 − 접수 시각) 중앙값 (WP-4 AC21). 요청 화면이"
                            + " \"보통 약 n분 걸려요\"로 보인다. 표본이 3개 미만이면 typicalSeconds가 null이다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/estimate")
    public AnalysisEstimateResponse estimate() {
        return analysisService.estimate();
    }

    @Operation(
            summary = "분석 진행 상태",
            description = "내 분석 또는 공개·완료된 남의 분석의 단계·진행률·실패 사유·저장소 주소. 진행 화면이 2초마다 폴링한다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}/status")
    public AnalysisStatusResponse getStatus(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return analysisService.getStatus(user.id(), id);
    }

    @Operation(
            summary = "인덱스에서 뺀 파일 목록",
            description =
                    "인덱스 상한(파일 2,000개·합계 30MB·단일 파일 크기)으로 뺀 파일 경로를 폴더별로 준다 (AU-1 AC16). 경로는 앞"
                            + " 200개까지 저장하고 total은 뺀 파일 전체 수다. 분석 주인만 (공유·공개 분석이어도 남은 404).")
    @ApiResponse(responseCode = "200", description = "조회 성공. 뺀 파일이 없으면 total 0")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 다른 회원의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}/excluded-files")
    public com.vibenote.analysis.dto.ExcludedFilesResponse getExcludedFiles(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return analysisService.getExcludedFiles(user.id(), id);
    }

    @Operation(
            summary = "분석 취소",
            description =
                    "진행 중(QUEUED~QUIZ)인 내 분석을 취소한다 (WP-4 AC9). FAILED·ANALYSIS_021이 되고 파이프라인은 다음 단계"
                            + " 경계나 저장 시점에서 멈춘다. EXPLAINING 전(진행률 40 미만)에 취소하면 하루 한도에 세지 않는다.")
    @ApiResponse(responseCode = "200", description = "취소함. 상태 응답과 같은 모양")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 다른 회원의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "이미 끝난(DONE·FAILED) 분석 (ANALYSIS_020)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{id:\\d+}/cancel")
    public AnalysisStatusResponse cancel(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return analysisService.cancel(user.id(), id);
    }

    @Operation(
            summary = "분석 상세",
            description =
                    "내 분석 또는 공개·완료된 남의 분석의 정보와 개요(요약·기술 스택·레이어·읽는 순서·API 목록). 진행 중이거나 개요 생성에 실패했으면"
                        + " overview가 null이다. 남의 분석이면 mine = false, memo = null. 비회원(토큰 없음)도 공개 분석을"
                        + " 본다 (WP-1 AC4). LLM을 부르지 않는다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}")
    public AnalysisDetailResponse getDetail(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return analysisService.getDetail(AnalysisViewer.of(user, shareToken), id);
    }

    @Operation(
            summary = "분석 파일 목록",
            description =
                    "내 분석 또는 공개·완료된 남의 분석에서 선별한 파일(최대 30개)을 선별 우선순위(id 오름차순)로 준다. selected=false면"
                            + " 분석 때 선별하지 않은(인덱스에만 있는) 파일을 경로 오름차순으로 준다 (F-28b). 선별 밖 목록은 주인에게만 주고"
                            + " 남·비회원은 빈 배열이다 (WP-1 AC3). 코드 내용은 단건 조회에서 받는다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공 (파일 저장 전이면 빈 배열)")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}/files")
    public List<AnalysisFileSummaryResponse> listFiles(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @Parameter(description = "true(기본)면 선별 파일, false면 선별 밖 파일 (F-28b)")
                    @RequestParam(defaultValue = "true")
                    boolean selected) {
        return analysisService.listFiles(AnalysisViewer.of(user, shareToken), id, selected);
    }

    @Operation(
            summary = "분석 파일 하나",
            description =
                    "내 분석 또는 공개·완료된 남의 분석의 파일 역할·설명과 코드 내용. 선별 밖 파일은 주인만 열 수 있고 남·비회원은"
                            + " ANALYSIS_001이다 (F-28b, WP-1 AC3. 공식 샘플의 대표 흐름이 지나는 파일은 열린다, UX-17"
                            + " AC42). 키·비밀 설정값은 [REDACTED]로 가려져 있다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description =
                    "없는 분석·삭제된 분석·볼 수 없는 남의 분석 (ANALYSIS_404), 그 분석의 파일이 아님·남에게 선별 밖 파일"
                            + " (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}/files/{fileId:\\d+}")
    public AnalysisFileResponse getFile(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id,
            @PathVariable long fileId) {
        return analysisService.getFile(AnalysisViewer.of(user, shareToken), id, fileId);
    }

    @Operation(
            summary = "파일 설명 요청 (요청 시 설명)",
            description =
                    "내 DONE 분석에서 설명이 없는 파일(선별 밖 또는 분석 때 설명 실패) 하나를 AI로 설명한다 (F-28b). 202와 PENDING인"
                        + " 파일을 바로 주고, 설명은 백그라운드에서 만든다. 파일 단건 조회로 explainStatus가 DONE·FAILED가 될 때까지"
                        + " 확인한다. 이미 PENDING이면 다시 세지 않고 지금 상태를 준다. 하루(Asia/Seoul) 20회이며 FAILED는 세지"
                        + " 않는다.")
    @ApiResponse(responseCode = "202", description = "접수됨 (explainStatus PENDING)")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·삭제된 분석·남의 분석(공개여도) (ANALYSIS_404), 그 분석의 파일이 아님 (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아님 (ANALYSIS_009), 이미 설명이 있는 파일 (ANALYSIS_010)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "오늘 파일 설명 횟수 소진 (ANALYSIS_011)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{id:\\d+}/files/{fileId:\\d+}/explanation")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AnalysisFileResponse requestFileExplanation(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long fileId) {
        return fileExplainRequestService.request(user.id(), id, fileId);
    }

    @Operation(
            summary = "개념 다시 뽑기",
            description =
                    "개념 추출이 실패(FAILED)했거나 연결이 0개(EMPTY)인 내 DONE 분석에서 개념 추출 단계만 다시 돌린다 (WP-5 AC35)."
                        + " 접수하면 202와 RUNNING이고 끝나면 상세의 conceptStatus가 READY·EMPTY·FAILED가 된다. 손으로"
                        + " 단 연결·숨긴 연결은 그대로 두고 AI 연결만 더한다. 분석당 2회.")
    @ApiResponse(responseCode = "202", description = "접수됨 (RUNNING, 남은 횟수)")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·삭제된 분석·남의 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "분석이 DONE이 아님 (ANALYSIS_009), 개념 상태가 READY·RUNNING·없음 (ANALYSIS_030)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "분석당 다시 뽑기 횟수 소진 (ANALYSIS_029)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{id:\\d+}/concepts/extract")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ConceptRerunResponse rerunConcepts(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return conceptRerunService.request(user.id(), id);
    }

    @Operation(
            summary = "분석 파일 넣기·빼기",
            description =
                    "DONE인 내 분석에서 파일을 분석에 넣거나 뺀다 (WP-5 AC30·AC31). 넣는 파일에 설명이 없으면 요청 시 파일 설명과 같이"
                        + " 설명을 요청하고(오늘 파일 설명 횟수 1회, explainStatus PENDING) 이미 있으면 선별만 바꾼다. 선별은"
                        + " 30개까지이고 모두 뺄 수는 없다. 빼도 설명·개념 연결·흐름은 지우지 않는다. 이미 그 상태면 바꾸지 않고 200이다.")
    @ApiResponse(responseCode = "200", description = "바뀐 파일 (파일 목록 항목과 같은 형식)")
    @ApiResponse(
            responseCode = "400",
            description = "selected 없음 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석·삭제된 분석·남의 분석(공개여도) (ANALYSIS_404), 그 분석의 파일이 아님 (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "분석이 DONE이 아님 (ANALYSIS_009), 넣기인데 이미 30개 (ANALYSIS_025), 빼기인데 하나 남음"
                            + " (ANALYSIS_026)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "429",
            description = "넣기에 설명이 필요한데 오늘 파일 설명 횟수 소진 (ANALYSIS_011). 선별은 바뀌지 않는다",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "넣기에 설명이 필요한데 비상 스위치·서비스 전체 하루 상한 (LLM_001). 선별은 바뀌지 않는다",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/{id:\\d+}/files/{fileId:\\d+}")
    public AnalysisFileSummaryResponse updateFileSelection(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long fileId,
            @Valid @RequestBody UpdateFileSelectionRequest request) {
        return fileSelectionService.update(user.id(), id, fileId, request.selected());
    }

    @Operation(
            summary = "분석의 개념 카드",
            description =
                    "내 분석 또는 공개·완료된 남의 분석의 코드에 쓰인 공개 개념 카드와 위치(파일·줄·맥락). 검수 전 AI 초안은"
                            + " 수(pendingCount)만 준다. 추출 전이거나 연결이 없으면 빈 목록이다. LLM을 부르지 않는다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}/concepts")
    public AnalysisConceptsResponse listConcepts(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(
                            in = ParameterIn.HEADER,
                            description = "비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다")
                    @RequestHeader(value = ShareTokens.HEADER, required = false)
                    String shareToken,
            @PathVariable long id) {
        return analysisConceptService.getConcepts(AnalysisViewer.of(user, shareToken), id);
    }

    @Operation(
            summary = "개념 연결 숨기기·되살리기",
            description =
                    "내 분석의 개념 연결을 숨기거나(hidden true) 되살린다. 숨긴 연결은 개념 탭·카드 상세 등장 위치·직무 강조·NCS"
                            + " 만남에서 빠지고 주인만 hiddenConcepts로 본다 (WP-7 AC28). 응답은 바뀐 개념 탭이다.")
    @ApiResponse(responseCode = "200", description = "변경 성공")
    @ApiResponse(
            responseCode = "400",
            description = "hidden 없음 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "내 미삭제 분석이 아님 (ANALYSIS_404), 그 분석에 없는 연결 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/{id:\\d+}/concepts/{conceptId:\\d+}")
    public AnalysisConceptsResponse hideConceptLink(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @PathVariable long conceptId,
            @Valid @RequestBody ConceptLinkHideRequest request) {
        return analysisConceptService.setHidden(user.id(), id, conceptId, request.hidden());
    }

    @Operation(
            summary = "카드 직접 연결",
            description = "끝난 내 분석에 공개 카드를 직접 연결한다(source MANUAL, WP-7 AC28). 응답은 바뀐 개념 탭이다.")
    @ApiResponse(responseCode = "201", description = "연결 성공")
    @ApiResponse(
            responseCode = "400",
            description = "conceptId 없음 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description =
                    "내 미삭제 분석이 아님 (ANALYSIS_404), 공개 카드가 아님 (CONCEPT_404), 이 분석의 파일이 아님"
                            + " (ANALYSIS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "이미 연결된 카드, 숨긴 연결 포함 (ANALYSIS_023), 끝나지 않은 분석 (ANALYSIS_024)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{id:\\d+}/concepts")
    @ResponseStatus(HttpStatus.CREATED)
    public AnalysisConceptsResponse linkConcept(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Valid @RequestBody ConceptLinkCreateRequest request) {
        return analysisConceptService.link(user.id(), id, request.conceptId(), request.fileId());
    }

    @Operation(
            summary = "분석 제목·메모 수정",
            description =
                    "내 분석의 제목(100자)·메모(1000자)를 보낸 값으로 바꾼다 (누락·빈 문자열은 null). 진행 중이어도 되고 파이프라인에는"
                            + " 영향이 없다.")
    @ApiResponse(responseCode = "200", description = "수정됨 (바뀐 상세)")
    @ApiResponse(
            responseCode = "400",
            description = "제목 100자·메모 1000자 초과 (COMMON_400, details.title·memo)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석(공개여도), 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/{id:\\d+}")
    public AnalysisDetailResponse update(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Valid @RequestBody UpdateAnalysisRequest request) {
        return analysisService.update(user.id(), id, request);
    }

    @Operation(
            summary = "공개 전 미리보기",
            description =
                    "내 DONE 분석을 공개하면 남·비회원에게 보일 선별 파일(경로·레이어·가린 값 수)과, 보이지 않는 선별 밖 파일 수를 준다"
                            + " (WP-1 AC7). 공개 확인 창이 쓴다. LLM을 부르지 않는다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석(공개여도), 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "DONE이 아닌 분석 (ANALYSIS_006)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}/visibility/preview")
    public VisibilityPreviewResponse previewVisibility(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return analysisService.previewVisibility(user.id(), id);
    }

    @Operation(
            summary = "분석 공개 설정",
            description =
                    "공개하면 완료 때 기록된 피드 활동이 팔로워에게 보이고, 다른 회원이 읽기 전용으로 열람할 수 있다. 공개는 DONE일 때만"
                            + " 되고, 비공개는 상태와 관계없이 된다.")
    @ApiResponse(responseCode = "200", description = "바뀜")
    @ApiResponse(
            responseCode = "400",
            description = "isPublic 누락·null (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석(공개여도), 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "DONE이 아닌 분석을 공개로 바꾸려 함 (ANALYSIS_006)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/{id:\\d+}/visibility")
    public VisibilityResponse updateVisibility(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Valid @RequestBody UpdateVisibilityRequest request) {
        return analysisService.updateVisibility(user.id(), id, request.isPublic());
    }

    @Operation(
            summary = "분석 삭제",
            description = "끝난(DONE·FAILED) 내 분석을 지운다. 파일·실행 흐름·개념 연결은 지우고 퀴즈 풀이 기록과 일일 한도 집계는 남긴다.")
    @ApiResponse(responseCode = "204", description = "삭제됨")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 분석, 다른 회원의 분석(공개여도), 이미 삭제된 분석 (ANALYSIS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "진행 중(FETCHING~QUIZ)인 분석 (ANALYSIS_005)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        analysisService.delete(user.id(), id);
    }
}
