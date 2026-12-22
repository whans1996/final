package com.vibenote.user.onboarding;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 보낸 필드만 바꾼다 (null이면 그대로). */
@Schema(description = "가입 직후 3질문·말풍선 기록 바꾸기 (FR-1b AC26). 보낸 필드만 바꾼다")
public record UserOnboardingRequest(
        @Schema(
                        description =
                                "true면 3질문을 마친(또는 건너뛴) 것으로 남긴다. 처음 시각을 지키므로 다시 보내도 그대로다. false나"
                                        + " null이면 바꾸지 않는다 (마친 기록은 지우지 않는다)",
                        nullable = true)
                Boolean welcomeDone,
        @Schema(description = "3질문 ② 내 프로젝트가 있나", nullable = true) Boolean hasProject,
        @Schema(
                        description =
                                "새로 본 말풍선 key. 이미 본 것에 더한다 (겹치면 하나로, 다른 탭·PC가 남긴 것은 그대로). 영문"
                                        + " 소문자·숫자·`-`·`.` 40자 이하, 더한 뒤 100개 이하. 빈 배열이면 모두 지운다"
                                        + " (AC23)",
                        nullable = true)
                @Size(max = 100)
                List<@NotNull @Pattern(regexp = "[a-z0-9][a-z0-9.-]{0,39}") String> coachSeen) {}
