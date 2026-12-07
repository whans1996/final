package com.vibenote.team;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.team.dto.MemberStatusResponse;
import com.vibenote.team.dto.TeamStatusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 팀 현황 (WP-10). 모든 엔드포인트는 로그인 필요. 판단 순서는 401 → 404 TEAM_404 → 400 검증 → 404 대상이다. 쿼리 값 검증은 멤버 확인 뒤
 * Service가 한다.
 */
@Tag(name = TeamApiDocs.TAG, description = TeamApiDocs.TAG_DESCRIPTION)
@RestController
public class TeamStatusController {

    private static final String UNAUTHORIZED = "로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401)";
    private static final String TEAM_NOT_FOUND = "없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404)";

    private final TeamStatusService teamStatusService;

    public TeamStatusController(TeamStatusService teamStatusService) {
        this.teamStatusService = teamStatusService;
    }

    @Operation(
            summary = "팀 현황",
            description =
                    "기간(오늘을 포함한 7·30일, KST) 팀 요약, 멤버 행(팀장 → 가입 순, 점수 순 정렬 없음), 팀 프로젝트를 고르면 담당 지도를"
                            + " 준다. 개인 값은 본인과 공개 수준 DETAIL만 보이고, 팀 합계는 HIDDEN 멤버를 뺀다. 폴더를 이해한 멤버는"
                            + " 기준 분석 퀴즈 최근 풀이에서 그 폴더 아래 문항 정답률이 60% 이상인 멤버다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description =
                    "days가 7·30이 아님 (details.days), projectId가 1 미만·숫자 아님 (details.projectId)"
                            + " (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + ", 이 팀에 없는 팀 프로젝트 (TEAM_016)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/status")
    public TeamStatusResponse fetchTeamStatus(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(
                            description = "기간 일수 7·30 (기본 7)",
                            schema =
                                    @Schema(
                                            type = "integer",
                                            allowableValues = {"7", "30"},
                                            defaultValue = "7"))
                    @RequestParam(required = false)
                    String days,
            @Parameter(
                            description = "담당 지도를 볼 팀 프로젝트 ID (없으면 지도 없음)",
                            schema = @Schema(type = "integer", format = "int64", minimum = "1"),
                            example = "7")
                    @RequestParam(required = false)
                    String projectId,
            @AuthenticationPrincipal AuthUser user) {
        return teamStatusService.status(id, user.id(), days, projectId);
    }

    @Operation(
            summary = "팀원 상세 현황 (서랍)",
            description =
                    "이번 주를 포함한 최근 4주(KST 월요일 시작, 오래된 순) 주별 퀴즈 정답·문항 수와 그 기간 오답이 많은 개념 3개(같으면"
                            + " conceptId 순). 남의 것은 공개 수준 DETAIL일 때만 준다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "남의 공개 수준이 DETAIL이 아님 (TEAM_023)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + ", 대상이 팀원이 아님 (TEAM_005)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/members/{userId:\\d+}/status")
    public MemberStatusResponse fetchMemberStatus(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "볼 팀원 ID", example = "5") @PathVariable long userId,
            @AuthenticationPrincipal AuthUser user) {
        return teamStatusService.memberStatus(id, user.id(), userId);
    }
}
