package com.vibenote.reviewplan;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.reviewplan.dto.GradePreviewResponse;
import com.vibenote.reviewplan.dto.NcsPlanAddRequest;
import com.vibenote.reviewplan.dto.NcsPlanAddResponse;
import com.vibenote.reviewplan.dto.ReviewGradeRequest;
import com.vibenote.reviewplan.dto.ReviewGradeResponse;
import com.vibenote.reviewplan.dto.ReviewPlanBulkRequest;
import com.vibenote.reviewplan.dto.ReviewPlanBulkResponse;
import com.vibenote.reviewplan.dto.ReviewPlanCreateRequest;
import com.vibenote.reviewplan.dto.ReviewPlanItemResponse;
import com.vibenote.reviewplan.dto.ReviewPlanListResponse;
import com.vibenote.reviewplan.dto.ReviewPlanStatusRequest;
import com.vibenote.reviewplan.dto.TodayReviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 복습 계획 (docs/specs/F-15-review-plan.md 3절). 로그인 필요 · 본인 계획만. */
@Tag(name = "복습 계획", description = "날짜별 복습 계획 조회, 직접 추가, 완료 체크, 삭제, 간격 복습 평가(WP-7)")
@RestController
@RequestMapping("/api/review-plans")
public class ReviewPlanController {

    private final ReviewPlanService reviewPlanService;

    public ReviewPlanController(ReviewPlanService reviewPlanService) {
        this.reviewPlanService = reviewPlanService;
    }

    @Operation(
            summary = "복습 계획 조회",
            description =
                    "기간(from~to, 생략하면 오늘부터 7일) 안의 내 계획과, 기간과 상관없이 오늘 이전 날짜의 TODO(밀린 복습)."
                            + " 공개되지 않은 카드의 계획은 뺀다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "날짜 형식 오류, 한쪽만 줌, from > to, 31일 초과 (COMMON_400, details에 from·to)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public ReviewPlanListResponse listReviewPlans(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "기간 시작 (YYYY-MM-DD, to와 함께)", example = "2026-11-20")
                    @RequestParam(required = false)
                    String from,
            @Parameter(
                            description = "기간 끝 (YYYY-MM-DD, from과 함께, from부터 30일 뒤까지)",
                            example = "2026-11-26")
                    @RequestParam(required = false)
                    String to) {
        return reviewPlanService.list(user.id(), from, to);
    }

    @Operation(
            summary = "복습 계획 직접 추가",
            description =
                    "공개 카드를 planDate(생략하면 내일)의 TODO로 넣는다 (reason MANUAL). 한 카드의 TODO는 하나만 둔다.")
    @ApiResponse(responseCode = "201", description = "추가 성공")
    @ApiResponse(
            responseCode = "400",
            description = "conceptId 없음·0 이하, planDate가 오늘 이전·오늘+365일 뒤 (COMMON_400, details에 필드)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 카드, 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "그 카드의 TODO가 이미 있음, 같은 날짜의 계획이 있음 (REVIEW_PLAN_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewPlanItemResponse addReviewPlan(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody ReviewPlanCreateRequest request) {
        return reviewPlanService.addManual(user.id(), request.conceptId(), request.planDate());
    }

    @Operation(
            summary = "능력단위로 복습 담기",
            description =
                    "NCS 능력단위에 연결된 공개 카드 중 학습함이 아니고 계획(그 카드의 TODO, 그 날짜의 계획)이 없는 카드를 내 수준 난이도 먼저, 그"
                        + " 안은 인기순으로 최대 5장 골라 그 날짜(생략하면 내일)의 TODO(reason NCS)로 넣는다. 건너뛴 수와 남은 수를 함께"
                        + " 준다. 다시 보내면 남은 카드를 이어서 담는다 (K-2b).")
    @ApiResponse(responseCode = "200", description = "담기 완료 (담을 카드가 없으면 added가 빈 목록)")
    @ApiResponse(
            responseCode = "400",
            description = "planDate가 오늘 이전이거나 오늘+365일 뒤 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료, 탈퇴한 회원 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 능력단위 코드 (NCS_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/ncs-units/{code}")
    public NcsPlanAddResponse addNcsUnitPlans(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable String code,
            @RequestBody(required = false) NcsPlanAddRequest request) {
        return reviewPlanService.addNcsUnit(
                user.id(), code, request == null ? null : request.planDate());
    }

    @Operation(
            summary = "복습 여러 장 담기",
            description =
                    "고른 카드들을 내일부터 빈 날의 TODO(MANUAL)로 담는다. 이미 TODO가 있으면 그 날짜, 공개 카드가 아니면"
                            + " NOT_PUBLISHED (WP-7 AC29).")
    @ApiResponse(responseCode = "200", description = "담기 결과")
    @ApiResponse(
            responseCode = "400",
            description = "conceptIds 없음·빈 배열·50개 초과 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/bulk")
    public ReviewPlanBulkResponse addReviewPlansBulk(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody ReviewPlanBulkRequest request) {
        return reviewPlanService.addBulk(user.id(), request.conceptIds());
    }

    @Operation(
            summary = "복습 완료·되돌림·날짜 바꾸기",
            description =
                    "status: DONE이면 완료 시각을 지금으로, TODO면 완료 시각을 지운다. 이미 그 상태면 바꾸지 않는다."
                            + " planDate: TODO 계획의 날짜만 바꾼다 (WP-7 AC7). 둘 중 하나만 보낸다.")
    @ApiResponse(responseCode = "200", description = "변경 성공")
    @ApiResponse(
            responseCode = "400",
            description =
                    "status·planDate 둘 다 없음·둘 다 보냄, TODO·DONE이 아님, planDate가 오늘 이전·오늘+365일 뒤"
                            + " (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "DONE→TODO인데 그 카드의 다른 TODO가 있음, 그 카드의 그날 계획이 이미 있음 (REVIEW_PLAN_409) /"
                            + " 완료한 계획의 날짜를 바꿈 (REVIEW_PLAN_002)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/{id:\\d+}")
    public ReviewPlanItemResponse changeReviewPlanStatus(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Valid @RequestBody ReviewPlanStatusRequest request) {
        if ((request.status() == null) == (request.planDate() == null)) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("status", "status와 planDate 중 하나만 보내 주세요."));
        }
        return request.status() != null
                ? reviewPlanService.changeStatus(user.id(), id, request.status())
                : reviewPlanService.changeDate(user.id(), id, request.planDate());
    }

    @Operation(summary = "복습 계획 삭제")
    @ApiResponse(responseCode = "204", description = "삭제 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReviewPlan(@AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        reviewPlanService.delete(user.id(), id);
    }

    // ── WP-7 간격 복습 ──

    @Operation(
            summary = "오늘 복습",
            description =
                    "밀린 TODO와 오늘 TODO를 날짜·id 순으로. 카드는 내 수준 요약·본문, 평가별 다음 날짜를 함께 준다 (WP-7 AC9).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/today")
    public TodayReviewResponse todayReview(@AuthenticationPrincipal AuthUser user) {
        return reviewPlanService.today(user.id());
    }

    @Operation(
            summary = "복습 평가",
            description =
                    "TODO 계획을 4버튼 평가로 완료하고 다음 회차 TODO를 만든다. 간격 1·3·7·14·30일, 다시=1일·어려움=유지·알았음=다음"
                            + " 단계·쉬움=두 단계, 목표일 이후면 그 전날로 (WP-7 AC1·AC2).")
    @ApiResponse(responseCode = "200", description = "평가 성공")
    @ApiResponse(
            responseCode = "400",
            description = "grade 누락·목록 밖 (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "이미 평가(완료)한 계획 (REVIEW_PLAN_002), 날짜가 아직 오지 않은 계획 (REVIEW_PLAN_003)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{id:\\d+}/grade")
    public ReviewGradeResponse gradeReviewPlan(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable long id,
            @Valid @RequestBody ReviewGradeRequest request) {
        return reviewPlanService.grade(user.id(), id, request.grade());
    }

    @Operation(
            summary = "복습 평가 되돌리기",
            description = "평가로 완료한 계획을 TODO로 돌리고 평가로 생긴 다음 회차 TODO를 지운다 (WP-7 AC4).")
    @ApiResponse(responseCode = "200", description = "되돌림 성공 (nextPlan은 null)")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description =
                    "평가로 끝낸 계획이 아니거나 다음 회차를 이미 평가함 (REVIEW_PLAN_002), 그 카드의 다른 TODO가 있음"
                            + " (REVIEW_PLAN_409)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{id:\\d+}/grade")
    public ReviewGradeResponse undoReviewGrade(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return reviewPlanService.undoGrade(user.id(), id);
    }

    @Operation(
            summary = "복습 평가 미리보기",
            description = "네 버튼(AGAIN·HARD·GOOD·EASY)의 다음 복습 날짜. 저장하지 않는다 (WP-7 AC3).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id:\\d+}/grade-preview")
    public GradePreviewResponse previewReviewGrade(
            @AuthenticationPrincipal AuthUser user, @PathVariable long id) {
        return reviewPlanService.gradePreview(user.id(), id);
    }
}
