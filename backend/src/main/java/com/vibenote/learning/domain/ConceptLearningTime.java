package com.vibenote.learning.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 한 회원의 개념 하나의 학습 시각 (WP-7 AC8).
 *
 * @param learnedAt 학습함이 된 마지막 확인 시각 (학습함이 아니면 null, {@code LearningMapper.conceptStates})
 * @param nextPlanId 그 카드의 TODO 복습 계획 id (없으면 null)
 * @param nextPlanDate 그 카드의 TODO 복습 날짜 (없으면 null)
 */
public record ConceptLearningTime(
        long conceptId, LocalDateTime learnedAt, Long nextPlanId, LocalDate nextPlanDate) {}
