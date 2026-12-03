-- F-28a 면접 답 피드백 하루 한도 (docs/specs/F-28a-ai-usage-progress.md 4절, 결정로그 12-03)
-- 한도는 "피드백을 요청한 시각"으로 센다. 답을 보낼 때와 FAILED 답을 다시 시도할 때 지금 시각으로 바꾼다.
-- created_at으로 세면 어제 실패한 답을 오늘 다시 시도한 것이 오늘 사용량에 들어가지 않는다 (PR 리뷰).
ALTER TABLE interview_answers
    ADD COLUMN requested_at DATETIME NULL COMMENT '피드백을 마지막으로 요청한 시각 (보냄·다시 시도, F-28a 하루 한도)' AFTER error_code;

UPDATE interview_answers SET requested_at = created_at;

ALTER TABLE interview_answers
    MODIFY COLUMN requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '피드백을 마지막으로 요청한 시각 (보냄·다시 시도, F-28a 하루 한도)',
    ADD KEY idx_interview_answers_user_requested (user_id, requested_at);
