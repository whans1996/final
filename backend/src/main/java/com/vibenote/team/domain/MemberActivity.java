package com.vibenote.team.domain;

import java.time.LocalDate;

/**
 * 팀 현황의 멤버 한 명 학습 활동 (WP-10 AC1·AC2). 기간 안 합계와 기간과 무관한 마지막 학습일. Controller 응답으로 직접 내보내지 않는다.
 *
 * @param lastStudyDate 퀴즈·복습·읽기 수 합이 0보다 큰 가장 늦은 날. 없으면 null
 */
public record MemberActivity(
        long userId,
        int quizCount,
        int reviewCount,
        LocalDate lastStudyDate,
        int interviewAnswerCount,
        int analysisCount,
        int reviewDue,
        int reviewDone) {}
