package com.vibenote.auth;

import com.vibenote.auth.dto.ChangePasswordRequest;
import com.vibenote.auth.dto.LoginRequest;
import com.vibenote.auth.dto.LoginResponse;
import com.vibenote.auth.dto.LoginResponse.LoginUser;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.security.JwtProperties;
import com.vibenote.common.security.JwtTokenProvider;
import com.vibenote.user.DemoProperties;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로그인·재발급·로그아웃 (F-02).
 *
 * <p>Refresh 토큰은 32바이트 랜덤 문자열이고 DB에는 SHA-256 해시만 둔다. 재발급할 때마다 새 토큰을 만들고(회전) 옛 행은 지우지 않고 {@code
 * rotated_at}을 채운다. 로그인 한 번에서 이어진 토큰은 같은 {@code family_id}다 (WP-3 AC20). 회전된 토큰이 {@value
 * #ROTATION_GRACE_SECONDS}초 안에 다시 오면 다른 탭이 먼저 회전한 것으로 보고 거절만 하고, 그 뒤에 오면 탈취로 보고 그 family를 모두 폐기한다
 * (AC21·AC22, R25·N9).
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int REFRESH_TOKEN_BYTES = 32;

    /** 회전된 토큰을 여러 탭 경쟁으로 보는 시간 (WP-3 AC21). 이보다 늦게 오면 재사용(탈취 의심)이다. */
    static final long ROTATION_GRACE_SECONDS = 30;

    private final UserService userService;
    private final RefreshTokenMapper refreshTokenMapper;
    private final JwtTokenProvider tokenProvider;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final DemoProperties demoProperties;

    /** 회원이 없을 때 비교할 해시. 같은 인코더로 만들어 BCrypt cost가 실제 회원 해시와 같다 (#405). */
    private final String timingDummyHash;

    public AuthService(
            UserService userService,
            RefreshTokenMapper refreshTokenMapper,
            JwtTokenProvider tokenProvider,
            JwtProperties jwtProperties,
            PasswordEncoder passwordEncoder,
            DemoProperties demoProperties) {
        this.userService = userService;
        this.refreshTokenMapper = refreshTokenMapper;
        this.tokenProvider = tokenProvider;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.demoProperties = demoProperties;
        this.timingDummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /** 발급 결과. body는 응답 본문, refreshToken은 쿠키로 보낼 원문. */
    public record IssuedTokens(LoginResponse body, String refreshToken) {}

    /** DB에 없거나 다른 요청이 먼저 회전한 토큰 (AUTH_002). */
    public static class UnknownRefreshTokenException extends BusinessException {
        UnknownRefreshTokenException() {
            super(ErrorCode.AUTH_002);
        }
    }

    /**
     * 이메일 없음·비밀번호 불일치·탈퇴 회원을 구분하지 않고 AUTH_001.
     *
     * <p>비밀번호를 확인한 뒤 회원 행을 공유 잠금으로 다시 읽어 해시가 그대로인지 본다. 비밀번호 변경(배타 잠금)이 그 사이 커밋됐으면 옛 비밀번호로 새 세션을 만들지
     * 않고, 잠금을 쥔 동안 발급하면 뒤이은 변경이 이 세션도 지운다 (WP-3 AC17, Codex 리뷰).
     */
    @Transactional
    public IssuedTokens login(LoginRequest request) {
        Optional<User> active = userService.findByEmail(request.email()).filter(User::isActive);
        // 없는 이메일·탈퇴 회원도 같은 비용의 비교를 한 번 해서 응답 시간으로 가입 여부를 알 수 없게 한다 (#405)
        boolean matched =
                passwordEncoder.matches(
                        request.password(),
                        active.map(User::getPasswordHash).orElse(timingDummyHash));
        User checked =
                active.filter(u -> matched)
                        .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
        User user =
                userService
                        .findByIdForShare(checked.getId())
                        .filter(User::isActive)
                        .filter(u -> u.getPasswordHash().equals(checked.getPasswordHash()))
                        .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_001));
        return issue(user, ErrorCode.AUTH_001, newFamily());
    }

    /**
     * 쿠키의 Refresh 토큰을 같은 family의 새 토큰으로 바꾼다 (회전). 실패하면 AUTH_002.
     *
     * <ul>
     *   <li>DB에 없거나 회전된 지 {@value #ROTATION_GRACE_SECONDS}초 안의 토큰: {@link
     *       UnknownRefreshTokenException} (다른 탭이 먼저 회전해 받은 새 쿠키를 지키려고 쿠키를 지우지 않는다, AC21)
     *   <li>그보다 오래전에 회전된 토큰: 그 family를 모두 지운다 (탈취 의심, AC22)
     *   <li>만료·탈퇴: 그 행을 지운다
     * </ul>
     *
     * <p>실패해도 삭제를 남기려고 BusinessException에는 롤백하지 않는다. 같은 토큰으로 동시에 들어오면 둘 다 조회에 성공할 수 있지만 조건부 {@code
     * markRotated}는 커밋된 최신 행을 보고 잠그므로 하나만 1행이고 다른 하나는 AC21이 된다 (AC23).
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public IssuedTokens refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.AUTH_002);
        }
        String hash = sha256(refreshToken);
        RefreshTokenMapper.StoredRefreshToken stored =
                refreshTokenMapper
                        .findByHash(hash, ROTATION_GRACE_SECONDS)
                        .orElseThrow(UnknownRefreshTokenException::new);
        // 잠금 순서를 users → refresh_tokens로 맞춘다. 탈퇴도 users(X)를 먼저 잠그므로 순서가 엇갈려 데드락이 나지 않는다.
        // role·status는 Access 토큰이 아니라 DB에서 다시 읽는다 (탈퇴·권한 변경 반영)
        Optional<User> user = userService.findByIdForShare(stored.userId());
        if (stored.rotated()) {
            if (stored.rotatedWithinGrace()) {
                throw new UnknownRefreshTokenException();
            }
            refreshTokenMapper.deleteByFamily(stored.familyId());
            // 토큰 원문·해시는 남기지 않는다 (AC22)
            log.warn(
                    "Refresh 토큰 재사용 감지: 회원 {} family {}… 폐기",
                    stored.userId(),
                    stored.familyId().substring(0, Math.min(8, stored.familyId().length())));
            throw new BusinessException(ErrorCode.AUTH_002);
        }
        if (stored.expired()) {
            refreshTokenMapper.deleteByHash(hash);
            throw new BusinessException(ErrorCode.AUTH_002);
        }
        Optional<User> active = user.filter(User::isActive);
        if (active.isEmpty()) {
            refreshTokenMapper.deleteByHash(hash);
            throw new BusinessException(ErrorCode.AUTH_002);
        }
        if (refreshTokenMapper.markRotated(hash) == 0) {
            throw new UnknownRefreshTokenException();
        }
        return issue(active.get(), ErrorCode.AUTH_002, stored.familyId());
    }

    /**
     * 비밀번호를 바꾸고 이 회원의 모든 Refresh 토큰을 폐기한 뒤 새 family 하나로 발급한다 (WP-3 AC17). 다른 기기는 Access 만료 뒤
     * 로그아웃된다. 데모 회원이면 USER_005, 현재 비밀번호가 틀리면 USER_001(details.currentPassword), 새 비밀번호가 현재와 같으면
     * COMMON_400.
     */
    @Transactional
    public IssuedTokens changePassword(long userId, ChangePasswordRequest request) {
        // users 행을 먼저 잠근다 (refresh → users 순서와 같게, 같은 회원의 동시 변경 줄 세우기)
        User user = userService.lockActiveMember(userId);
        if (demoProperties.isDemoAccount(user.getEmail())) {
            throw new BusinessException(ErrorCode.USER_005);
        }
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(
                    ErrorCode.USER_001, Map.of("currentPassword", ErrorCode.USER_001.message()));
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException(
                    ErrorCode.COMMON_400,
                    Map.of("newPassword", ChangePasswordRequest.SAME_MESSAGE));
        }
        userService.changePasswordHash(userId, passwordEncoder.encode(request.newPassword()));
        refreshTokenMapper.deleteByUserId(userId);
        return issue(user, ErrorCode.AUTH_401, newFamily());
    }

    /** 모든 기기에서 로그아웃 (WP-3 AC18). 탈퇴한 회원이면 AUTH_401. */
    @Transactional
    public void logoutAll(long userId) {
        userService.lockActiveMember(userId);
        refreshTokenMapper.deleteByUserId(userId);
    }

    /** 이 기기의 로그인 묶음(그 토큰의 family, 회전된 옛 행 포함)을 지운다. 다른 기기 세션은 유지한다. 토큰이 없거나 모르는 값이어도 조용히 끝낸다. */
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            String hash = sha256(refreshToken);
            refreshTokenMapper
                    .findByHash(hash, ROTATION_GRACE_SECONDS)
                    .ifPresentOrElse(
                            stored -> refreshTokenMapper.deleteByFamily(stored.familyId()),
                            () -> refreshTokenMapper.deleteByHash(hash));
        }
    }

    /** 그 회원의 모든 기기 세션(Refresh 토큰)을 폐기한다 (탈퇴, F-03). */
    @Transactional
    public void revokeAll(long userId) {
        refreshTokenMapper.deleteByUserId(userId);
    }

    /**
     * Refresh 행을 만들고 토큰을 준다. 회원을 읽은 뒤 탈퇴가 커밋되어 행을 만들지 못하면 토큰 없이 {@code failure}로 끝낸다 (F-03: 탈퇴 직후
     * refresh 행이 남지 않게).
     */
    private IssuedTokens issue(User user, ErrorCode failure, String familyId) {
        // 만료 행은 id만 읽어 PK로 지운다. user_id로 훑어 지우면 다른 기기의 재발급이 잠근 행을 기다려 교착한다 (WP-3 리뷰)
        List<Long> expired = refreshTokenMapper.findExpiredIdsOf(user.getId());
        if (!expired.isEmpty()) {
            refreshTokenMapper.deleteExpiredByIds(expired);
        }
        String refreshToken = newRefreshToken();
        int inserted =
                refreshTokenMapper.insert(
                        user.getId(),
                        sha256(refreshToken),
                        jwtProperties.refreshTokenValidity().toSeconds(),
                        familyId);
        if (inserted == 0) {
            throw new BusinessException(failure);
        }
        LoginResponse body =
                new LoginResponse(
                        tokenProvider.createAccessToken(user.getId(), user.getRole()),
                        jwtProperties.accessTokenValidity().toSeconds(),
                        new LoginUser(
                                user.getId(), user.getNickname(), user.getLevel(), user.getRole()));
        return new IssuedTokens(body, refreshToken);
    }

    private static String newFamily() {
        return UUID.randomUUID().toString();
    }

    private static String newRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String value) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 쓸 수 없습니다.", e);
        }
    }
}
