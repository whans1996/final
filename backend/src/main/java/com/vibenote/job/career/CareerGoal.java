package com.vibenote.job.career;

import java.time.LocalDateTime;

/** {@code user_career_goal} 행 (UX-7 AC81·AC82). 공고 본문은 본인 응답에만 담는다 (AC92). */
public record CareerGoal(
        long userId, String jobRole, String company, String postingText, LocalDateTime updatedAt) {

    /** 로그에 공고 본문이 찍히지 않게 길이만 보인다 (AC92). */
    @Override
    public String toString() {
        return "CareerGoal[userId="
                + userId
                + ", jobRole="
                + jobRole
                + ", postingLength="
                + (postingText == null ? 0 : postingText.length())
                + "]";
    }
}
