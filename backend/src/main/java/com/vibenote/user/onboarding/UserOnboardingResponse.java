package com.vibenote.user.onboarding;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "가입 직후 3질문·말풍선 도움말 기록 (FR-1b AC26). 아무것도 안 했으면 모두 비어 있다")
public record UserOnboardingResponse(
        @Schema(
                        description = "3질문을 마치거나 건너뛴 처음 시각. 있으면 다시 묻지 않는다 (AC19)",
                        nullable = true,
                        example = "2026-12-22T09:30:00")
                LocalDateTime welcomeDoneAt,
        @Schema(description = "3질문 ② 내 프로젝트가 있나. 답하지 않았으면 null", nullable = true)
                Boolean hasProject,
        @Schema(
                        description = "본 말풍선 key (AC21·AC22). 빈 배열이면 처음부터 다시 (AC23)",
                        example = "[\"analyze-start\",\"map\"]")
                List<String> coachSeen) {}
