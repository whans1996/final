package com.vibenote.learning;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.learning.dto.LearningCalendarResponse;
import com.vibenote.learning.dto.LearningHeatmapResponse;
import com.vibenote.learning.dto.LearningSummaryResponse;
import com.vibenote.learning.dto.NcsProgressResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 대시보드 학습 현황·이어서 학습 (L-1c AC11). Tag 설명은 UserController에 있다. */
@Tag(name = "회원")
@RestController
@RequestMapping("/api")
public class LearningController {

    private final LearningSummaryService learningSummaryService;
    private final LearningCalendarService learningCalendarService;

    public LearningController(
            LearningSummaryService learningSummaryService,
            LearningCalendarService learningCalendarService) {
        this.learningSummaryService = learningSummaryService;
        this.learningCalendarService = learningCalendarService;
    }

    @Operation(
            summary = "내 학습 달력·연속 학습",
            description =
                    "그달의 가입일~오늘 하루마다 확인 수(퀴즈 답 + 복습 평가)와 상태(MET 목표 채움·FREEZE 쉬는 날·READ 미달이지만 카드를"
                            + " 읽음·NONE), 오늘 확인 수, 연속 학습, 이번 달 남은 쉬는 날, 기념(7일, FR-1g AC83)을 준다. 쉬는"
                            + " 날은 처음 목표를 채운 날 뒤의 지난 미달 날을 날짜순으로 달마다 2개까지 메운다 (WP-7 AC23·AC24).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "month 형식이 틀리거나 가입한 달 전·이번 달 뒤 (COMMON_400, details.month)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/users/me/learning-calendar")
    public LearningCalendarResponse getCalendar(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "달 yyyy-MM. 없으면 이번 달", example = "2026-12")
                    @RequestParam(required = false)
                    String month) {
        return learningCalendarService.month(user.id(), month);
    }

    @Operation(
            summary = "최근 N주 학습 히트맵",
            description =
                    "(weeks-1)주 전 월요일부터 오늘(KST)까지 퀴즈 답·복습 평가가 있는 날의 수를 날짜순으로 준다. 기록 없는 날은 빼고"
                            + " 보낸다. 대시보드 학습 히트맵이 쓴다 (AU-1 AC50).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "weeks가 1~26 밖이거나 정수가 아님 (COMMON_400, details.weeks)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/users/me/learning-heatmap")
    public LearningHeatmapResponse getHeatmap(
            @AuthenticationPrincipal AuthUser user,
            @Parameter(description = "주 수 1~26. 없으면 12", example = "12")
                    @RequestParam(required = false)
                    String weeks) {
        return learningCalendarService.heatmap(user.id(), weeks);
    }

    @Operation(
            summary = "내 학습 현황·이어서 학습",
            description =
                    "학습함·읽음 공개 카드 수, 오답 노트 문항 수, 퀴즈 정답률과 아직 풀지 않은 내 분석 퀴즈(최신순 3개, 전체 수)를 준다."
                            + " 학습함: 그 카드 문항이 지금 열 수 있는 퀴즈에 있으면 푼 문항의 마지막 답이 모두 정답, 없으면 복습"
                            + " 완료나 정답 기록. 읽음: 문항이 있는데 복습 체크만 함 (L-1c).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/users/me/learning-summary")
    public LearningSummaryResponse getSummary(@AuthenticationPrincipal AuthUser user) {
        return learningSummaryService.getSummary(user.id());
    }

    @Operation(
            summary = "내 능력단위별 학습 진척",
            description =
                    "내가 만난(학습함·읽음·퀴즈 필요인 공개 카드가 있는) NCS 능력단위마다 연결 공개 카드 수, 학습함·읽음 수, 오답 노트 문항 수,"
                            + " 진척(학습함 ÷ 연결 카드, %)을 준다. 진척 낮은 순, 같으면 오답 많은 순, 같으면 코드 순 (K-2b).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "토큰 없음·만료 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/users/me/ncs-progress")
    public List<NcsProgressResponse> getNcsProgress(@AuthenticationPrincipal AuthUser user) {
        return learningSummaryService.getNcsProgress(user.id());
    }
}
