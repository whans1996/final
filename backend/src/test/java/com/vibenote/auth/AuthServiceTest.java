package com.vibenote.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.vibenote.auth.dto.LoginRequest;
import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.security.JwtProperties;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.DemoProperties;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * F-02 AC4·WP-3 AC23: 같은 refresh 토큰으로 동시에 재발급하면 먼저 회전(markRotated)한 요청만 성공한다. WP-3부터 회전은 행을 지우지 않고
 * rotated_at을 채운다.
 *
 * <p>F-03 AC8: 회원을 읽은 뒤 탈퇴가 커밋되면 refresh 행을 만들지 못하므로(INSERT ... WHERE status=ACTIVE) 토큰을 주지 않는다.
 */
class AuthServiceTest {

    private static final String FAMILY = "11111111-2222-3333-4444-555555555555";

    private static final JwtProperties PROPERTIES =
            new JwtProperties(
                    "test-secret-test-secret-test-secret-test-secret",
                    Duration.ofMinutes(30),
                    Duration.ofDays(14),
                    false);

    @Test
    void AC4_조회한_토큰을_다른_요청이_먼저_회전했으면_새_토큰을_만들지_않고_AUTH_002() {
        User user = User.newMember("user@example.com", "hashed", "코딩초보", Level.BEGINNER);
        user.setId(7L);
        UserService userService = mock(UserService.class);
        given(userService.findByIdForShare(7L)).willReturn(Optional.of(user));
        RefreshTokenMapper mapper = mock(RefreshTokenMapper.class);
        given(mapper.findByHash(anyString(), anyLong()))
                .willReturn(
                        Optional.of(
                                new RefreshTokenMapper.StoredRefreshToken(
                                        1L, 7L, FAMILY, false, false, false)));
        given(mapper.markRotated(anyString())).willReturn(0);
        JwtProperties properties =
                new JwtProperties(
                        "test-secret-test-secret-test-secret-test-secret",
                        Duration.ofMinutes(30),
                        Duration.ofDays(14),
                        false);
        AuthService service =
                new AuthService(
                        userService,
                        mapper,
                        mock(JwtTokenProvider.class),
                        properties,
                        mock(PasswordEncoder.class),
                        new DemoProperties(List.of(), null));

        BusinessException e =
                catchThrowableOfType(BusinessException.class, () -> service.refresh("token"));

        assertThat(e).isInstanceOf(AuthService.UnknownRefreshTokenException.class);
        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_002);
        verify(mapper, never()).insert(anyLong(), anyString(), anyLong(), anyString());
    }

    @Test
    void F03_AC8_로그인_중_탈퇴가_커밋되어_refresh_행을_못_만들면_토큰_없이_AUTH_001() {
        User user = User.newMember("user@example.com", "hashed", "코딩초보", Level.BEGINNER);
        user.setId(7L);
        UserService userService = mock(UserService.class);
        given(userService.findByEmail("user@example.com")).willReturn(Optional.of(user));
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        given(encoder.matches("vibe1234", "hashed")).willReturn(true);
        RefreshTokenMapper mapper = mock(RefreshTokenMapper.class);
        given(mapper.insert(anyLong(), anyString(), anyLong(), anyString())).willReturn(0);
        JwtTokenProvider tokenProvider = mock(JwtTokenProvider.class);
        AuthService service =
                new AuthService(
                        userService,
                        mapper,
                        tokenProvider,
                        PROPERTIES,
                        encoder,
                        new DemoProperties(List.of(), null));

        BusinessException e =
                catchThrowableOfType(
                        BusinessException.class,
                        () -> service.login(new LoginRequest("user@example.com", "vibe1234")));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_001);
        verify(tokenProvider, never()).createAccessToken(anyLong(), anyString());
    }

    @Test
    void F03_AC8_재발급_중_탈퇴가_커밋되어_refresh_행을_못_만들면_AUTH_002() {
        User user = User.newMember("user@example.com", "hashed", "코딩초보", Level.BEGINNER);
        user.setId(7L);
        UserService userService = mock(UserService.class);
        given(userService.findByIdForShare(7L)).willReturn(Optional.of(user));
        RefreshTokenMapper mapper = mock(RefreshTokenMapper.class);
        given(mapper.findByHash(anyString(), anyLong()))
                .willReturn(
                        Optional.of(
                                new RefreshTokenMapper.StoredRefreshToken(
                                        1L, 7L, FAMILY, false, false, false)));
        given(mapper.markRotated(anyString())).willReturn(1);
        given(mapper.insert(anyLong(), anyString(), anyLong(), anyString())).willReturn(0);
        JwtTokenProvider tokenProvider = mock(JwtTokenProvider.class);
        AuthService service =
                new AuthService(
                        userService,
                        mapper,
                        tokenProvider,
                        PROPERTIES,
                        mock(PasswordEncoder.class),
                        new DemoProperties(List.of(), null));

        BusinessException e =
                catchThrowableOfType(BusinessException.class, () -> service.refresh("token"));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_002);
        verify(tokenProvider, never()).createAccessToken(anyLong(), anyString());
    }

    @Test
    void F03_재발급은_회원_행을_먼저_잠근_뒤_토큰을_회전한다() {
        // Codex 리뷰: 탈퇴는 users(X) → refresh_tokens 순서로 잠근다. 재발급도 users(S)를 먼저 잠가야 데드락이 나지 않는다
        User user = User.newMember("user@example.com", "hashed", "코딩초보", Level.BEGINNER);
        user.setId(7L);
        UserService userService = mock(UserService.class);
        given(userService.findByIdForShare(7L)).willReturn(Optional.of(user));
        RefreshTokenMapper mapper = mock(RefreshTokenMapper.class);
        given(mapper.findByHash(anyString(), anyLong()))
                .willReturn(
                        Optional.of(
                                new RefreshTokenMapper.StoredRefreshToken(
                                        1L, 7L, FAMILY, false, false, false)));
        given(mapper.markRotated(anyString())).willReturn(1);
        given(mapper.insert(anyLong(), anyString(), anyLong(), anyString())).willReturn(1);
        AuthService service =
                new AuthService(
                        userService,
                        mapper,
                        mock(JwtTokenProvider.class),
                        PROPERTIES,
                        mock(PasswordEncoder.class),
                        new DemoProperties(List.of(), null));

        service.refresh("token");

        InOrder order = inOrder(userService, mapper);
        order.verify(userService).findByIdForShare(7L);
        order.verify(mapper).markRotated(anyString());
        order.verify(mapper).insert(anyLong(), anyString(), anyLong(), anyString());
    }

    /**
     * #405: 없는 이메일·탈퇴 회원도 BCrypt 비교를 한 번 해서 응답 시간으로 가입 여부를 가려낼 수 없게 한다. 시간 대신 encoder.matches가 같은
     * 인코더로 만든 해시와 한 번 불리는지를 본다.
     */
    @Test
    void issue405_없는_이메일이어도_같은_인코더의_해시로_비밀번호를_한_번_비교하고_AUTH_001() {
        UserService userService = mock(UserService.class);
        given(userService.findByEmail("nobody@example.com")).willReturn(Optional.empty());
        PasswordEncoder encoder = spy(new BCryptPasswordEncoder(4));
        AuthService service = loginService(userService, encoder);

        BusinessException e =
                catchThrowableOfType(
                        BusinessException.class,
                        () -> service.login(new LoginRequest("nobody@example.com", "vibe1234")));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_001);
        verify(encoder, times(1)).matches(eq("vibe1234"), argThat(h -> h.startsWith("$2a$04$")));
        verify(userService, never()).findByIdForShare(anyLong());
    }

    @Test
    void issue405_탈퇴_회원이어도_비밀번호를_한_번_비교하고_AUTH_001() {
        PasswordEncoder encoder = spy(new BCryptPasswordEncoder(4));
        User user =
                User.newMember(
                        "gone@example.com", encoder.encode("vibe1234"), "탈퇴", Level.BEGINNER);
        user.setId(9L);
        user.setStatus(User.STATUS_WITHDRAWN);
        UserService userService = mock(UserService.class);
        given(userService.findByEmail("gone@example.com")).willReturn(Optional.of(user));
        AuthService service = loginService(userService, encoder);
        clearInvocations(encoder);

        BusinessException e =
                catchThrowableOfType(
                        BusinessException.class,
                        () -> service.login(new LoginRequest("gone@example.com", "vibe1234")));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUTH_001);
        verify(encoder, times(1)).matches(eq("vibe1234"), anyString());
        verify(userService, never()).findByIdForShare(anyLong());
    }

    private static AuthService loginService(UserService userService, PasswordEncoder encoder) {
        return new AuthService(
                userService,
                mock(RefreshTokenMapper.class),
                mock(JwtTokenProvider.class),
                PROPERTIES,
                encoder,
                new DemoProperties(List.of(), null));
    }
}
