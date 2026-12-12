package com.vibenote.user;

import com.vibenote.common.Level;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.domain.User;
import com.vibenote.user.dto.MyProfileResponse;
import com.vibenote.user.dto.SignupRequest;
import com.vibenote.user.dto.UpdateProfileRequest;
import com.vibenote.user.dto.UserProfileResponse;
import com.vibenote.user.invite.SignupInviteService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 회원가입(F-01), 회원 조회, 프로필 조회·수정(F-03). 다른 도메인(auth 등)은 UserMapper 대신 이 Service를 쓴다. */
@Service
public class UserService {

    static final String EMAIL_TAKEN = "이미 사용 중인 이메일입니다.";
    static final String NICKNAME_TAKEN = "이미 사용 중인 닉네임입니다.";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final SignupInviteService signupInviteService;
    private final SignupProperties signupProperties;
    private final TermsProperties termsProperties;
    private final Clock clock;

    public UserService(
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            SignupInviteService signupInviteService,
            SignupProperties signupProperties,
            TermsProperties termsProperties,
            Clock clock) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.signupInviteService = signupInviteService;
        this.signupProperties = signupProperties;
        this.termsProperties = termsProperties;
        this.clock = clock;
    }

    /**
     * API 가입 (F-01, WP-3 AC1~AC5). 고지 버전이 서버와 다르면 COMMON_400(details.termsVersion), 초대 코드가 필요한데 쓸 수
     * 없으면 USER_004를 <b>이메일·닉네임 중복(USER_409)보다 먼저</b> 본다 (코드 없이 이메일 가입 여부를 알아내지 못하게). 코드 행은 잠근 채로 두고
     * 회원 행을 넣은 뒤에 사용 수를 늘리므로 중복으로 실패하면 사용 수가 그대로다 (AC3).
     */
    @Transactional
    public long register(SignupRequest request) {
        if (!termsProperties.version().equals(request.termsVersion())) {
            throw new BusinessException(
                    ErrorCode.COMMON_400,
                    Map.of("termsVersion", SignupRequest.TERMS_VERSION_MESSAGE));
        }
        Long inviteId =
                signupProperties.inviteRequired()
                        ? signupInviteService.lockUsable(request.inviteCode())
                        : null;
        long userId =
                insertMember(
                        request,
                        inviteId,
                        termsProperties.version(),
                        LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
        if (inviteId != null) {
            signupInviteService.markUsed(inviteId);
        }
        return userId;
    }

    /** 지금 가입 화면 설정 (AC5). */
    public boolean inviteRequired() {
        return signupProperties.inviteRequired();
    }

    public String termsVersion() {
        return termsProperties.version();
    }

    /**
     * 동의·초대 코드를 보지 않고 회원을 만든다 (테스트·서버 안 준비용. API는 {@link #register}). 이메일·닉네임이 이미 있으면 USER_409
     * (details에 해당 필드).
     */
    @Transactional
    public long signup(SignupRequest request) {
        return insertMember(request, null, null, null);
    }

    private long insertMember(
            SignupRequest request, Long inviteId, String termsVersion, LocalDateTime agreedAt) {
        Map<String, String> taken = new LinkedHashMap<>();
        if (userMapper.existsByEmail(request.email())) {
            taken.put("email", EMAIL_TAKEN);
        }
        if (userMapper.existsByNickname(request.nickname())) {
            taken.put("nickname", NICKNAME_TAKEN);
        }
        if (!taken.isEmpty()) {
            throw new BusinessException(ErrorCode.USER_409, taken);
        }

        User user =
                User.newMember(
                        request.email(),
                        passwordEncoder.encode(request.password()),
                        request.nickname(),
                        request.levelValue());
        user.setSignupInviteId(inviteId);
        user.setTermsVersion(termsVersion);
        user.setTermsAgreedAt(agreedAt);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 중복 확인과 저장 사이에 같은 값으로 먼저 가입한 경우 (동시 가입)
            throw new BusinessException(ErrorCode.USER_409, takenField(e));
        }
        return user.getId();
    }

    public Optional<User> findByEmail(String email) {
        return userMapper.findByEmail(email);
    }

    public Optional<User> findById(long id) {
        return userMapper.findById(id);
    }

    /**
     * 회원 행을 공유 잠금으로 읽는다. users → refresh_tokens 순서로 잠가 탈퇴(users X 잠금 후 토큰 삭제)와 데드락이 나지 않게 할 때 쓴다
     * (F-03, Codex 리뷰).
     */
    public Optional<User> findByIdForShare(long id) {
        return userMapper.findByIdForShare(id);
    }

    /** 활성 회원의 수준. userId가 null이거나 없거나 탈퇴한 회원이면 null (공개 API가 토큰 주인을 확인할 때, K-1). */
    public Level findActiveLevel(Long userId) {
        return userId == null
                ? null
                : userMapper
                        .findById(userId)
                        .filter(User::isActive)
                        .map(User::getLevel)
                        .orElse(null);
    }

    /** 인증된 회원 본인. Access 토큰이 남아 있어도 탈퇴했으면 AUTH_401 (필터는 DB를 보지 않는다). */
    public User getActiveMember(long userId) {
        return userMapper
                .findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_401));
    }

    /**
     * 활성 회원 행을 배타 잠금으로 읽는다. 호출자의 트랜잭션이 끝날 때까지 같은 회원의 다른 요청이 기다리므로 "세고 → 넣기"가 겹치지 않는다 (F-05a 일일 한도).
     * 탈퇴했으면 AUTH_401.
     */
    public User lockActiveMember(long userId) {
        return userMapper
                .findByIdForUpdate(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_401));
    }

    /** 다른 회원의 행을 잠근다 (탈퇴 여부와 상관없이, 없으면 아무것도 잠그지 않는다). 그 회원을 참조하는 행을 넣기 전에 잠금 순서를 정할 때 쓴다 (#422). */
    public void lockMember(long userId) {
        userMapper.findByIdForUpdate(userId);
    }

    /** 공개 프로필 대상. 없거나 탈퇴했으면 USER_404. */
    public User getPublicMember(long id) {
        return userMapper
                .findById(id)
                .filter(User::isActive)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_404));
    }

    public MyProfileResponse getMe(long userId) {
        return MyProfileResponse.from(getActiveMember(userId));
    }

    public UserProfileResponse getPublicProfile(long id) {
        return UserProfileResponse.from(getPublicMember(id));
    }

    /**
     * 보낸 필드만 바꾼다 (null은 SQL이 건드리지 않아 동시에 온 다른 필드 수정을 덮어쓰지 않는다. bio·desiredJob ''는 지움). 다른 회원의 닉네임이면
     * USER_409 (details.nickname).
     */
    @Transactional
    public MyProfileResponse updateMe(long userId, UpdateProfileRequest request) {
        getActiveMember(userId);
        String nickname = request.nickname();
        if (nickname == null
                && request.bio() == null
                && request.levelValue() == null
                && request.desiredJob() == null
                && request.dailyGoal() == null
                && request.targetDate() == null) {
            return getMe(userId);
        }
        String targetDate = validTargetDate(request.targetDate());
        if (nickname != null && userMapper.existsByNicknameExceptId(nickname, userId)) {
            throw new BusinessException(ErrorCode.USER_409, Map.of("nickname", NICKNAME_TAKEN));
        }
        int updated;
        try {
            updated =
                    userMapper.updateProfile(
                            userId,
                            nickname,
                            request.bio(),
                            request.levelValue(),
                            request.desiredJob(),
                            request.dailyGoal(),
                            targetDate);
        } catch (DuplicateKeyException e) {
            // 중복 확인과 저장 사이에 다른 회원이 같은 닉네임을 가져간 경우 (바꾸는 UNIQUE 컬럼은 닉네임뿐이다)
            throw new BusinessException(ErrorCode.USER_409, Map.of("nickname", NICKNAME_TAKEN));
        }
        if (updated == 0) {
            // 확인과 저장 사이에 탈퇴가 커밋됨: 마스킹된 행을 덮어쓰지 않았다
            throw new BusinessException(ErrorCode.AUTH_401);
        }
        return getMe(userId);
    }

    /** 면접일 (WP-7 AC25): null·''은 그대로, 날짜면 오늘(KST) 이후인지 본다. 형식은 DTO가 먼저 거른다 (없는 날짜는 여기서). */
    private String validTargetDate(String raw) {
        if (raw == null || raw.isEmpty()) {
            return raw;
        }
        try {
            LocalDate date = LocalDate.parse(raw);
            if (!date.isBefore(LocalDate.now(clock))) {
                return date.toString();
            }
        } catch (DateTimeParseException e) {
            // 아래에서 400
        }
        throw new BusinessException(
                ErrorCode.COMMON_400,
                Map.of("targetDate", UpdateProfileRequest.TARGET_DATE_MESSAGE));
    }

    /** 비밀번호 해시를 바꾼다 (WP-3 AC17). 호출자가 {@link #lockActiveMember}로 행을 잠근 뒤 부른다. */
    @Transactional
    public void changePasswordHash(long userId, String passwordHash) {
        if (userMapper.updatePasswordHash(userId, passwordHash) == 0) {
            throw new BusinessException(ErrorCode.AUTH_401);
        }
    }

    /** 탈퇴 마스킹 (F-03). 그 사이 다른 요청이 먼저 탈퇴시켰으면 AUTH_401. 다른 데이터 정리는 UserWithdrawalService가 한다. */
    @Transactional
    public void markWithdrawn(long userId) {
        if (userMapper.withdraw(userId) == 0) {
            throw new BusinessException(ErrorCode.AUTH_401);
        }
    }

    private static Map<String, String> takenField(DuplicateKeyException e) {
        String message = String.valueOf(e.getMessage());
        if (message.contains("uk_users_nickname")) {
            return Map.of("nickname", NICKNAME_TAKEN);
        }
        return Map.of("email", EMAIL_TAKEN);
    }
}
