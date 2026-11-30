package com.studymate.auth;

import com.studymate.auth.dto.LoginRequest;
import com.studymate.auth.dto.ReissueRequest;
import com.studymate.auth.dto.SignupRequest;
import com.studymate.auth.dto.TokenResponse;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private static final String LOGIN_FAILED = "이메일 또는 비밀번호가 올바르지 않습니다.";
    private static final String LOGIN_AGAIN = "로그인이 만료되었습니다. 다시 로그인해 주세요.";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final long refreshTokenValiditySeconds;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            @Value("${jwt.refresh-token-validity-seconds:1209600}") long refreshTokenValiditySeconds) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenValiditySeconds = refreshTokenValiditySeconds;
    }

    @Transactional
    public Long signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 가입한 이메일입니다.");
        }
        User user = new User(request.email(), passwordEncoder.encode(request.password()), request.nickname());
        return userRepository.save(user).getId();
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        // 이메일이 없을 때와 비밀번호가 틀릴 때 같은 메시지를 준다 (가입 여부를 알려 주지 않는다)
        User user = userRepository
                .findByEmail(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, LOGIN_FAILED));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, LOGIN_FAILED);
        }
        return issueTokens(user);
    }

    /** 리프레시 토큰이 저장된 값과 같고 만료 전이면 Access·리프레시 토큰을 모두 새로 준다. */
    @Transactional
    public TokenResponse reissue(ReissueRequest request) {
        RefreshToken saved = refreshTokenRepository
                .findByToken(request.refreshToken())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, LOGIN_AGAIN));
        if (saved.isExpired(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, LOGIN_AGAIN);
        }
        User user = userRepository
                .findById(saved.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, LOGIN_AGAIN));
        return issueTokens(user);
    }

    private TokenResponse issueTokens(User user) {
        String accessToken = jwtTokenProvider.createAccessToken(user.getId());
        String refreshToken = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(refreshTokenValiditySeconds);
        refreshTokenRepository
                .findByUserId(user.getId())
                .ifPresentOrElse(
                        token -> token.rotate(refreshToken, expiresAt),
                        () -> refreshTokenRepository.save(new RefreshToken(user.getId(), refreshToken, expiresAt)));
        return new TokenResponse(
                accessToken, refreshToken, jwtTokenProvider.getAccessTokenValiditySeconds(), user.getNickname());
    }
}
