package com.vibenote.interview;

import java.util.List;

/**
 * 기술 선택 이유 한 항목 (I-2 AC3).
 *
 * @param name 기술 이름 (60자 이하)
 * @param role 이 코드에서의 역할 (300자 이하)
 * @param alternatives 대안 (0~3개, 각 100자 이하)
 * @param tradeoff 포기한 것 (300자 이하)
 * @param evidence 근거 코드 (1~3곳)
 * @param conceptIds 관련 카드 id (0~2개)
 */
public record TechChoice(
        String name,
        String role,
        List<String> alternatives,
        String tradeoff,
        List<InterviewEvidence> evidence,
        List<Long> conceptIds) {}
