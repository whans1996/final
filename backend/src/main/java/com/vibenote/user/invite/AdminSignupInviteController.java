package com.vibenote.user.invite;

import com.vibenote.common.AdminApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.user.invite.dto.SignupInviteRequest;
import com.vibenote.user.invite.dto.SignupInviteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 가입 초대 코드 관리 (WP-3 AC6). 관리 화면 {@code /admin/signup-invites}(O-1a AC13~AC15, #448)와 {@code
 * deploy/admin.sh invite}가 쓴다.
 */
@Tag(name = AdminApiDocs.TAG, description = AdminApiDocs.TAG_DESCRIPTION)
@ApiResponse(
        responseCode = "401",
        description = "토큰 없음·만료 (AUTH_401)",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(
        responseCode = "403",
        description = "ADMIN이 아님 (AUTH_403)",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@RestController
@RequestMapping("/api/admin/signup-invites")
public class AdminSignupInviteController {

    private final SignupInviteService signupInviteService;

    public AdminSignupInviteController(SignupInviteService signupInviteService) {
        this.signupInviteService = signupInviteService;
    }

    @Operation(
            summary = "가입 초대 코드 만들기",
            description = "원문 코드(XXXX-XXXX-XXXX)는 이 응답에서 한 번만 준다. 서버에는 해시만 남는다.")
    @ApiResponse(responseCode = "201", description = "만듦")
    @ApiResponse(
            responseCode = "400",
            description = "검증 실패 (COMMON_400, details에 필드별 사유)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SignupInviteResponse create(
            @AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody SignupInviteRequest request) {
        return signupInviteService.create(user.id(), request);
    }

    @Operation(summary = "가입 초대 코드 목록", description = "최근 만든 순. 원문 코드(code)는 null이다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping
    public List<SignupInviteResponse> list() {
        return signupInviteService.list();
    }

    @Operation(summary = "가입 초대 코드 취소", description = "그 뒤로 이 코드로 가입할 수 없다. 이미 취소했어도 204.")
    @ApiResponse(responseCode = "204", description = "취소함")
    @ApiResponse(
            responseCode = "404",
            description = "없는 초대 코드 (INVITE_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@Parameter(description = "초대 코드 ID", example = "3") @PathVariable long id) {
        signupInviteService.revoke(id);
    }
}
