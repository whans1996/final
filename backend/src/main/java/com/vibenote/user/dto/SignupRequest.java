package com.vibenote.user.dto;

import com.vibenote.common.Level;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * 회원가입 요청 (F-01). 검증 전에 email은 trim·소문자, nickname은 trim으로 정규화한다.
 *
 * <p>level은 허용되지 않은 값도 {@code details.level}로 알려 주려고 문자열로 받는다 (enum이면 본문 파싱 자체가 실패한다).
 */
@Schema(description = "회원가입 요청")
public record SignupRequest(
        @Schema(description = "이메일 (앞뒤 공백 제거, 소문자로 저장)", example = "user@example.com")
                @NotBlank(message = EMAIL_MESSAGE)
                @Email(message = EMAIL_MESSAGE)
                @Size(max = 255, message = EMAIL_MESSAGE)
                String email,
        @Schema(
                        description = "비밀번호. 8~64자의 ASCII 영문·숫자·특수문자(공백 포함), 영문과 숫자를 각각 1자 이상",
                        example = "vibe1234")
                @NotNull(message = PASSWORD_MESSAGE)
                @Pattern(regexp = PASSWORD_PATTERN, message = PASSWORD_MESSAGE)
                String password,
        @Schema(description = "닉네임. 2~20자의 한글·영문·숫자·_", example = "코딩초보")
                @NotNull(message = NICKNAME_MESSAGE)
                @Pattern(regexp = NICKNAME_PATTERN, message = NICKNAME_MESSAGE)
                String nickname,
        @Schema(
                        description = "학습 수준",
                        example = "BEGINNER",
                        allowableValues = {"BEGINNER", "JUNIOR", "SENIOR"})
                @NotNull(message = LEVEL_MESSAGE)
                @Pattern(regexp = "BEGINNER|JUNIOR|SENIOR", message = LEVEL_MESSAGE)
                String level,
        @Schema(
                        nullable = true,
                        description =
                                "가입 초대 코드 (WP-3). 대소문자·-·공백은 무시한다. signup-options.inviteRequired가"
                                        + " false면 보내지 않아도 되고 보내도 무시한다",
                        example = "K7QM-X4RT-9PWA")
                // 길이 제한을 두지 않는다: 틀린 코드는 길이와 상관없이 모두 USER_004로 같게 답한다 (AC2, 리뷰)
                String inviteCode,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "이용 안내·개인정보 처리 방침(/terms) 동의. true여야 한다",
                        example = "true")
                @NotNull(message = AGREE_TERMS_MESSAGE)
                @AssertTrue(message = AGREE_TERMS_MESSAGE)
                Boolean agreeTerms,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "만 14세 이상 확인. true여야 한다",
                        example = "true")
                @NotNull(message = AGE_MESSAGE)
                @AssertTrue(message = AGE_MESSAGE)
                Boolean ageOver14,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "동의한 고지 버전 (signup-options.termsVersion). 서버 버전과 다르면 400",
                        example = "2026-12-07")
                @NotBlank(message = TERMS_VERSION_MESSAGE)
                @Size(max = 20, message = TERMS_VERSION_MESSAGE)
                String termsVersion) {

    public static final String EMAIL_MESSAGE = "올바른 이메일 형식이 아닙니다.";
    public static final String PASSWORD_MESSAGE = "비밀번호는 8~64자의 영문·숫자·특수문자이며 영문과 숫자를 모두 포함해야 합니다.";
    public static final String NICKNAME_MESSAGE = "닉네임은 2~20자의 한글·영문·숫자·_만 사용할 수 있습니다.";
    public static final String LEVEL_MESSAGE = "학습 수준을 선택하세요.";
    public static final String INVITE_CODE_MESSAGE = "초대 코드가 올바르지 않거나 만료되었습니다.";
    public static final String AGREE_TERMS_MESSAGE = "이용 안내와 개인정보 처리 방침에 동의해야 가입할 수 있습니다.";
    public static final String AGE_MESSAGE = "만 14세 이상만 가입할 수 있습니다.";
    public static final String TERMS_VERSION_MESSAGE = "고지가 바뀌었습니다. 새로고침 후 다시 확인해 주세요.";

    // ASCII 출력 문자로 제한한다: BCrypt는 72바이트를 넘으면 해시를 만들지 못한다 (한글은 1자 3바이트)
    public static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d)[\\x20-\\x7E]{8,64}$";
    static final String NICKNAME_PATTERN = "^[가-힣A-Za-z0-9_]{2,20}$";

    public SignupRequest {
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        nickname = nickname == null ? null : nickname.trim();
    }

    /**
     * 동의·초대 코드 없이 서버 안에서 회원을 만들 때 쓴다 (테스트·데모 준비. {@link com.vibenote.user.UserService#signup}). API
     * 가입은 {@link com.vibenote.user.UserService#register}로 동의와 초대 코드를 본다.
     */
    public SignupRequest(String email, String password, String nickname, String level) {
        this(email, password, nickname, level, null, true, true, null);
    }

    public Level levelValue() {
        return Level.valueOf(level);
    }
}
