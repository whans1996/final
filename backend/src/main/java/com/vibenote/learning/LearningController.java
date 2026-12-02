package com.vibenote.learning;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.learning.dto.LearningSummaryResponse;
import com.vibenote.learning.dto.NcsProgressResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 대시보드 학습 현황·이어서 학습 (L-1c AC11). Tag 설명은 UserController에 있다. */
@Tag(name = "회원")
@RestController
@RequestMapping("/api")
public class LearningController {

    private final LearningSummaryService learningSummaryService;

    public LearningController(LearningSummaryService learningSummaryService) {
        this.learningSummaryService = learningSummaryService;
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
