-- WP-7b AC16: 틀린 문항만 다시 푼 일부 문항 풀이 표시.
-- 지난 풀이 요약(lastAttempt)·팀 이해도(최근 풀이)·팀 분석 목록 my_score는 partial 풀이를 빼고 마지막 전체 풀이를 본다.
ALTER TABLE quiz_attempts
    ADD COLUMN partial BOOLEAN NOT NULL DEFAULT FALSE COMMENT '일부 문항만 푼 풀이 (WP-7 AC16)';
