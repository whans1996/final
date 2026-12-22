package com.vibenote.user.onboarding;

import java.time.LocalDateTime;

/** user_onboarding 한 행. coach_seen은 JSON 문자열 그대로 (없으면 null). */
record OnboardingRow(
        long userId, LocalDateTime welcomeDoneAt, Boolean hasProject, String coachSeen) {}
