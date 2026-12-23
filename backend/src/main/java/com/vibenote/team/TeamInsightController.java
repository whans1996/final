package com.vibenote.team;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.team.dto.GithubLoginRequest;
import com.vibenote.team.dto.GithubLoginResponse;
import com.vibenote.team.dto.MyRadarResponse;
import com.vibenote.team.dto.SaveAuthorsRequest;
import com.vibenote.team.dto.ShareDetailRequest;
import com.vibenote.team.dto.ShareDetailResponse;
import com.vibenote.team.dto.TeamAuthorsResponse;
import com.vibenote.team.dto.TeamHeatmapResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 팀 히트맵·개인 레이더·자세히 공유·작성 × 이해 지도 (FR-1h, docs/specs/FR-1-flow-redesign.md 2.8절). 모든 엔드포인트는 로그인 필요.
 * 판단 순서는 401 → 404 TEAM_404 → 403 → 400 → 404 TEAM_016 → 409·503이다.
 */
@Tag(name = TeamApiDocs.TAG, description = TeamApiDocs.TAG_DESCRIPTION)
@RestController
public class TeamInsightController {

    private static final String UNAUTHORIZED = "로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401)";
    private static final String NOT_FOUND =
            "없는 팀·내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016)";

    private final TeamInsightService service;

    public TeamInsightController(TeamInsightService service) {
        this.service = service;
    }

    @Operation(
            summary = "팀 프로젝트 모듈 × 영역 히트맵",
            description =
                    "팀 화면 기본 보기 (FR-1h AC88·AC89). 참여를 켠 팀원의 기준 분석 퀴즈 최근 풀이와 흐름 단원 설명 판정을 모듈 ×"
                        + " 영역(FE·BE·NETWORK·CS·DB) 칸에 더한 합계만 준다. 사람 이름·아이디·순위는 없다. 공개 수준 HIDDEN은"
                        + " 빠지고, 합계로 합계만 공개한 팀원 한 명의 값을 알아낼 수 있으면 칸을 비우고 hidden=true다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/projects/{projectId:\\d+}/heatmap")
    public TeamHeatmapResponse fetchTeamHeatmap(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user) {
        return service.heatmap(id, user.id(), projectId);
    }

    @Operation(
            summary = "내 레이더 (본인만)",
            description =
                    "나 vs 내 목표 직무 요구선 (FR-1h AC90). 이 팀 프로젝트에 연결한 내 기준 분석의 퀴즈·흐름 설명으로 영역마다 이해 비율을"
                            + " 계산한다. 공개 수준과 관계없이 본인에게만 준다. 요구선은 설정의 목표 직무(없으면 아직 모름)를 따른다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/projects/{projectId:\\d+}/me/radar")
    public MyRadarResponse fetchMyRadar(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user) {
        return service.radar(id, user.id(), projectId, user.id());
    }

    @Operation(
            summary = "팀원 레이더 (본인 것만 허용)",
            description = "개인 레이더는 본인만 본다 (FR-1h AC90). userId가 내가 아니면 공개 수준과 관계없이 403 TEAM_024다.")
    @ApiResponse(responseCode = "200", description = "내 레이더")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "남의 레이더 (TEAM_024)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/projects/{projectId:\\d+}/members/{userId:\\d+}/radar")
    public MyRadarResponse fetchMemberRadar(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @Parameter(description = "회원 ID", example = "3") @PathVariable long userId,
            @AuthenticationPrincipal AuthUser user) {
        return service.radar(id, user.id(), projectId, userId);
    }

    @Operation(
            summary = "자세히 공유 켜기·끄기",
            description =
                    "팀원별 비교에 내 값이 나오게 한다 (FR-1h AC91). 켜면 팀 공개 수준 DETAIL, 끄면 SUMMARY(숨김이면 그대로)이고"
                            + " 기본은 꺼짐이다. 팀원별 상태·팀 프로젝트 팀원 표·상세 현황 서랍이 모두 이 설정을 따른다.")
    @ApiResponse(responseCode = "200", description = "저장 성공")
    @ApiResponse(
            responseCode = "400",
            description = "enabled 없음 (COMMON_400, details.enabled)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 팀·내가 멤버가 아닌 팀 (TEAM_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/teams/{id}/me/share-detail")
    public ShareDetailResponse updateShareDetail(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody ShareDetailRequest request) {
        return service.updateShareDetail(id, user.id(), request.enabled());
    }

    @Operation(
            summary = "내 GitHub 아이디 저장",
            description =
                    "이 팀 프로젝트에서 커밋 작성자와 짝지을 내 GitHub 아이디 (FR-1h AC98). 내 분석 연결을 켠 팀 프로젝트에서만 저장한다."
                            + " 비우면 지운다.")
    @ApiResponse(responseCode = "200", description = "저장 성공")
    @ApiResponse(
            responseCode = "400",
            description = "형식 오류 (COMMON_400, details.githubLogin)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "내 분석 연결을 켜지 않음 (TEAM_025)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/teams/{id}/projects/{projectId:\\d+}/me/github-login")
    public GithubLoginResponse updateMyGithubLogin(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user,
            @RequestBody GithubLoginRequest request) {
        return service.updateGithubLogin(
                id, user.id(), projectId, request == null ? null : request.githubLogin());
    }

    @Operation(
            summary = "작성 × 이해 지도",
            description =
                    "핵심 파일(참여 팀원 기준 분석의 흐름 단계 파일, 최대 30개)의 만든 사람과 모듈마다 만든 사람 수·설명할 수 있는 사람 수, \"만든"
                            + " 사람만 아는 모듈\"·\"발표 버스 팩터 1\" 표시, 격차 모듈의 추천 흐름 단원 (FR-1h AC92~AC96).")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/projects/{projectId:\\d+}/authors")
    public TeamAuthorsResponse fetchTeamAuthors(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user) {
        return service.authors(id, user.id(), projectId);
    }

    @Operation(
            summary = "만든 사람 불러오기 (GitHub)",
            description =
                    "핵심 파일마다 GitHub 커밋 작성자를 가져와 팀원 GitHub 아이디와 짝지은 초안을 채운다 (FR-1h AC92·AC94). 팀이"
                            + " 확정한 파일은 건드리지 않는다. 서버 전체 시간당 한도(GitHub 토큰이 있으면"
                            + " 2,000회, 없으면 60회)를 넘기면 부르지 않고 503이다.")
    @ApiResponse(responseCode = "200", description = "불러온 뒤의 작성 × 이해 지도")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "GitHub 저장소가 아니거나 흐름 단계 파일이 없음 (TEAM_026, 직접 지정)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "GitHub 호출 한도·오류 (TEAM_027, 직접 지정 안내)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/teams/{id}/projects/{projectId:\\d+}/authors/sync")
    public TeamAuthorsResponse syncTeamAuthors(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user) {
        return service.syncAuthors(id, user.id(), projectId);
    }

    @Operation(
            summary = "만든 사람 확인·수정 저장",
            description =
                    "보낸 파일의 만든 사람을 팀원 목록으로 통째로 바꾸고 확정한다 (FR-1h AC93). 빈 목록이면 그 파일의 지정을 지운다. 팀원 누구나"
                            + " 저장할 수 있다.")
    @ApiResponse(responseCode = "200", description = "저장 뒤의 작성 × 이해 지도")
    @ApiResponse(
            responseCode = "400",
            description =
                    "파일 0개·31개 이상, 경로 비었음·중복, 팀원 아닌 ID, 파일당 11명 이상 (COMMON_400, details.files)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/teams/{id}/projects/{projectId:\\d+}/authors")
    public TeamAuthorsResponse saveTeamAuthors(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "팀 프로젝트 ID", example = "7") @PathVariable long projectId,
            @AuthenticationPrincipal AuthUser user,
            @RequestBody SaveAuthorsRequest request) {
        return service.saveAuthors(id, user.id(), projectId, request);
    }
}
