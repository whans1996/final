package com.vibenote.team;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.team.dto.CreateTeamProjectRequest;
import com.vibenote.team.dto.OwnershipResponse;
import com.vibenote.team.dto.TeamProjectCreatedResponse;
import com.vibenote.team.dto.TeamProjectDetailResponse;
import com.vibenote.team.dto.TeamProjectParticipationResponse;
import com.vibenote.team.dto.TeamProjectSummaryResponse;
import com.vibenote.team.dto.UpdateOwnershipRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 팀 프로젝트·담당 폴더·레이어별 이해도 (T-1a). 모든 엔드포인트는 로그인 필요. 판단 순서는 401 → 404 TEAM_404 → 403 TEAM_403 → 400 검증
 * → 404 TEAM_016 → 409다. 본문 검증은 멤버·팀장 확인 뒤 Service가 한다.
 */
@Tag(name = TeamApiDocs.TAG, description = TeamApiDocs.TAG_DESCRIPTION)
@RestController
public class TeamProjectController {

    private static final String UNAUTHORIZED = "로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401)";
    private static final String TEAM_NOT_FOUND = "없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404)";
    private static final String PROJECT_NOT_FOUND = ", 이 팀에 없는 팀 프로젝트 (TEAM_016)";

    private final TeamProjectService teamProjectService;

    public TeamProjectController(TeamProjectService teamProjectService) {
        this.teamProjectService = teamProjectService;
    }

    @Operation(
            summary = "팀 프로젝트 등록 (팀장)",
            description =
                    "팀이 함께 만드는 저장소를 등록한다 (팀당 최대 3개). 주소는 분석 요청과 같은 규칙으로 검사하고 정규화해 저장한다."
                            + " 팀원은 이 주소로 각자 분석을 요청한다.")
    @ApiResponse(responseCode = "201", description = "등록 성공")
    @ApiResponse(
            responseCode = "400",
            description = "sourceUrl 없음·형식 오류 (COMMON_400, details.sourceUrl)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "팀원이 요청 (TEAM_403, 형식 검증보다 먼저)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "이미 등록한 저장소 (TEAM_014), 팀 프로젝트 3개 (TEAM_015)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/teams/{id}/projects")
    @ResponseStatus(HttpStatus.CREATED)
    public TeamProjectCreatedResponse createTeamProject(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @AuthenticationPrincipal AuthUser user,
            @RequestBody CreateTeamProjectRequest request) {
        return teamProjectService.create(id, user.id(), request);
    }

    @Operation(
            summary = "팀 프로젝트 목록",
            description = "등록 최신순으로 전부 준다 (최대 3개). analyzedMemberCount는 이 저장소의 완료 분석이 있는 지금 멤버 수다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/projects")
    public List<TeamProjectSummaryResponse> fetchTeamProjects(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @AuthenticationPrincipal AuthUser user) {
        return teamProjectService.list(id, user.id());
    }

    @Operation(
            summary = "팀 프로젝트 상세·레이어별 이해도",
            description =
                    "멤버마다 기준 분석(이 저장소의 가장 최근 DONE 분석)과 그 퀴즈에서 자기가 가장 최근에 푼 풀이로 레이어별 정답률을"
                            + " 모은다. 담당 폴더를 고른 멤버는 내 담당·안 만든 부분 정답을 나눠 준다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + PROJECT_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/projects/{projectId:\\d+}")
    public TeamProjectDetailResponse fetchTeamProject(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user) {
        return teamProjectService.detail(id, user.id(), projectId);
    }

    @Operation(
            summary = "팀 프로젝트 삭제 (팀장)",
            description = "팀 프로젝트와 팀원의 담당 폴더를 지운다. 각자의 분석과 풀이 기록은 남는다.")
    @ApiResponse(responseCode = "204", description = "삭제 성공")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "팀원이 요청 (TEAM_403)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + PROJECT_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/api/teams/{id}/projects/{projectId:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeamProject(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user) {
        teamProjectService.delete(id, user.id(), projectId);
    }

    @Operation(
            summary = "내 담당 폴더 바꾸기",
            description =
                    "보낸 목록으로 내 담당 폴더를 통째로 바꾼다 (0~10개, 빈 배열이면 모두 지움). 앞뒤 공백·끝 /를 지우고 겹치는 것은"
                            + " 처음 순서대로 하나만 남긴다. 다른 팀원의 담당 폴더는 바꿀 수 없다.")
    @ApiResponse(responseCode = "200", description = "저장 성공 (정리한 결과)")
    @ApiResponse(
            responseCode = "400",
            description = "paths 없음, 11개 이상, 형식 오류 (COMMON_400, details.paths)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + PROJECT_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/teams/{id}/projects/{projectId:\\d+}/ownership")
    public OwnershipResponse updateMyOwnership(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user,
            @RequestBody UpdateOwnershipRequest request) {
        return teamProjectService.updateOwnership(id, user.id(), projectId, request);
    }

    @Operation(
            summary = "내 분석 연결 켜기",
            description =
                    "이 팀 프로젝트에 내 분석을 연결한다 (WP-1 V1, opt-in). 그때부터 이 저장소의 내 가장 최근 DONE 분석(비공개 포함)이"
                            + " 기준 분석이 되고, 그 수준·버전·퀴즈 결과가 내 팀 공개 수준대로 팀원에게 보인다. 이미 켜져 있어도 200이다.")
    @ApiResponse(responseCode = "200", description = "켜짐")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + PROJECT_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/teams/{id}/projects/{projectId:\\d+}/participation")
    public TeamProjectParticipationResponse joinTeamProject(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user) {
        return teamProjectService.participate(id, user.id(), projectId);
    }

    @Operation(
            summary = "내 분석 연결 끄기",
            description = "이 팀 프로젝트에서 내 기준 분석을 뗀다 (WP-1 V1). 이미 꺼져 있어도 204다. 담당 폴더는 그대로다.")
    @ApiResponse(responseCode = "204", description = "꺼짐", content = @Content)
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + PROJECT_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/api/teams/{id}/projects/{projectId:\\d+}/participation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveTeamProject(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user) {
        teamProjectService.leaveProject(id, user.id(), projectId);
    }
}
