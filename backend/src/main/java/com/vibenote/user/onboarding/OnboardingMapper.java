package com.vibenote.user.onboarding;

import java.time.LocalDateTime;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface OnboardingMapper {

    Optional<OnboardingRow> findByUserId(@Param("userId") long userId);

    /** 빈 행을 만든다 (이미 있으면 그대로). */
    void insertIfAbsent(@Param("userId") long userId);

    /** 처음 마친 시각만 남긴다 (이미 있으면 그대로, AC19). */
    void markWelcomeDone(@Param("userId") long userId, @Param("now") LocalDateTime now);

    void clearWelcomeDone(@Param("userId") long userId);

    void updateHasProject(@Param("userId") long userId, @Param("hasProject") boolean hasProject);

    void updateCoachSeen(@Param("userId") long userId, @Param("coachSeen") String coachSeenJson);

    void deleteByUserId(@Param("userId") long userId);
}
