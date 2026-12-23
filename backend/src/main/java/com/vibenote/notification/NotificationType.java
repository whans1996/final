package com.vibenote.notification;

/**
 * notifications.type (V18, VARCHAR(40)). 헤더 알림 종류 (NT-1·NT-2).
 *
 * <p>새 종류는 <b>자기 도메인 블록 안에만</b> 추가하고 모든 항목 끝에 쉼표를 단다 ({@code ActivityType}과 같은 규칙,
 * docs/conventions.md 9절). 컬럼이 VARCHAR라 마이그레이션은 필요 없고, FE는 모르는 종류도 기본 아이콘으로 그린다.
 */
public enum NotificationType {
    // ── SOCIAL (B NT-1) ──
    COMMENT,
    FOLLOW,
    CHALLENGE_COMPLETE,
    REPLY, // WP-13b J7 내 댓글에 답글

    // ── ANALYSIS·REVIEW·TEAM (A NT-2) ──
    PEER_QUESTION, // WP-10 P13 팀원이 나에게 질문
    PEER_ANSWER, // WP-10 P13 내 질문에 답
    ANALYSIS_DONE, // NT-2 내 분석이 끝남
    ANALYSIS_FAILED, // NT-2 내 분석이 실패함 (직접 취소는 빼고)
    REVIEW_DUE, // NT-2 U4 오늘 복습할 카드 (매일 08:00)
    WEEKLY_SUMMARY, // NT-2 P8 지난주 학습 요약 (월요일 08:00)
    TEAM_ANALYSIS_SHARED, // NT-2 팀원이 분석을 공유함
    TEAM_CHALLENGE_CREATED, // NT-2 팀장이 팀 목표를 만듦
    TEAM_MEMBER_JOINED, // NT-2 내 팀에 새 팀원 (팀장이 받음)
    TEAM_MEMBER_REMOVED, // NT-2 팀장이 나를 내보냄
    TEAM_OWNER_CHANGED, // NT-2 내가 새 팀장이 됨
    ;
}
