package com.vibenote.team;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.team.dto.AnswerPeerQuestionRequest;
import com.vibenote.team.dto.CreatePeerQuestionRequest;
import com.vibenote.team.dto.PeerQuestionCreatedResponse;
import com.vibenote.team.dto.PeerQuestionResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 팀 피어 질문 (WP-10 P13). 모든 엔드포인트는 로그인 필요. 판단 순서는 401 → 404 TEAM_404 → 400 검증 → 404 대상 → 403 → 409이다.
 * 본문 검증은 멤버 확인 뒤 Service가 한다.
 */
@Tag(name = TeamApiDocs.TAG, description = TeamApiDocs.TAG_DESCRIPTION)
@RestController
public class TeamPeerQuestionController {

    private static final String UNAUTHORIZED = "로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401)";
    private static final String TEAM_NOT_FOUND = "없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404)";
    private static final String QUESTION_NOT_FOUND = "없는 질문이거나 다른 팀의 질문 (TEAM_021)";

    private final TeamPeerQuestionService service;

    public TeamPeerQuestionController(TeamPeerQuestionService service) {
        this.service = service;
    }

    @Operation(
            summary = "팀원에게 질문 보내기",
            description =
                    "팀원에게 내 코드에 대한 질문을 보낸다 (LLM 없음). 받은 사람에게 PEER_QUESTION 알림. 답을 기다리는 내 질문은 팀마다"
                            + " 최대 10개.")
    @ApiResponse(responseCode = "201", description = "보냄")
    @ApiResponse(
            responseCode = "400",
            description =
                    "질문 공백·500자 초과 (details.question), path 300자 초과 (details.path), 받는 사람 없음·나"
                            + " (details.toUserId) (COMMON_400)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + ", 받는 사람이 팀원이 아님 (TEAM_005), 이 팀에 없는 팀 프로젝트 (TEAM_016)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "답을 기다리는 질문 10개 (TEAM_019)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/teams/{id}/peer-questions")
    @ResponseStatus(HttpStatus.CREATED)
    public PeerQuestionCreatedResponse createPeerQuestion(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @AuthenticationPrincipal AuthUser user,
            @RequestBody CreatePeerQuestionRequest request) {
        return service.create(id, user.id(), request);
    }

    @Operation(
            summary = "받은·보낸 질문",
            description = "box=received면 받은 질문, sent면 보낸 질문을 보낸 시각 최신순으로 준다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "400",
            description = "box가 received·sent가 아님 (COMMON_400, details.box)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/teams/{id}/peer-questions")
    public List<PeerQuestionResponse> fetchPeerQuestions(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(
                            description = "received(받은 질문)·sent(보낸 질문)",
                            schema =
                                    @Schema(
                                            type = "string",
                                            allowableValues = {"received", "sent"}))
                    @RequestParam(required = false)
                    String box,
            @AuthenticationPrincipal AuthUser user) {
        return service.list(id, user.id(), box);
    }

    @Operation(
            summary = "받은 질문에 답하기",
            description = "받은 사람만 답한다. 다시 보내면 고쳐 쓰고, 처음 답할 때만 보낸 사람에게 PEER_ANSWER 알림.")
    @ApiResponse(responseCode = "200", description = "저장 성공")
    @ApiResponse(
            responseCode = "400",
            description = "답 공백·2000자 초과 (COMMON_400, details.answer)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "받은 사람이 아님 (TEAM_020)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + ", " + QUESTION_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/teams/{id}/peer-questions/{questionId:\\d+}/answer")
    public PeerQuestionResponse answerPeerQuestion(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "질문 ID", example = "31") @PathVariable long questionId,
            @AuthenticationPrincipal AuthUser user,
            @RequestBody AnswerPeerQuestionRequest request) {
        return service.answer(id, user.id(), questionId, request);
    }

    @Operation(summary = "보낸 질문 지우기", description = "보낸 사람만 지운다.")
    @ApiResponse(responseCode = "204", description = "삭제 성공")
    @ApiResponse(
            responseCode = "401",
            description = UNAUTHORIZED,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "보낸 사람이 아님 (TEAM_022)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = TEAM_NOT_FOUND + ", " + QUESTION_NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/api/teams/{id}/peer-questions/{questionId:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePeerQuestion(
            @Parameter(description = "팀 ID", example = "12") @PathVariable long id,
            @Parameter(description = "질문 ID", example = "31") @PathVariable long questionId,
            @AuthenticationPrincipal AuthUser user) {
        service.delete(id, user.id(), questionId);
    }
}
