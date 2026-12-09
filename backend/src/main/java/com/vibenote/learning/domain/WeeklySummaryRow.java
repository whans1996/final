package com.vibenote.learning.domain;

/** 회원 한 명의 한 주 학습 요약: DONE 분석 수, 퀴즈 답 수, 복습 평가 수 (NT-2 AC9). */
public record WeeklySummaryRow(long userId, int analyses, int quizzes, int reviews) {}
