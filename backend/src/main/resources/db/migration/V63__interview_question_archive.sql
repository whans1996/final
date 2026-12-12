-- #460 (12-11 분석·학습 전수 점검 I-1·I-4, D20)
-- ① 질문 묶음 보관: 다시 만들기가 성공하면 이전 묶음을 지우지 않고 archived_at을 찍어 남긴다(답·피드백이 FK CASCADE로 함께 사라지지 않게).
--    실패하면 이전 묶음을 그대로 둔다. 지금 묶음은 archived_at IS NULL, 묶음 번호는 generation(면접마다 1부터).
-- ② 꼬리 답의 채점 포인트: 꼬리 질문을 낳은 피드백의 followUpKeyPoints를 꼬리 답을 만들 때 복사해 둔다(follow_up_question과 같은 방식).
ALTER TABLE interview_questions
    ADD COLUMN generation  INT      NOT NULL DEFAULT 1 AFTER interview_id,
    ADD COLUMN archived_at DATETIME NULL;

-- 새 유일 키를 먼저 만든 뒤 옛 키를 지운다 (interview_id FK가 쓸 인덱스가 늘 있게)
ALTER TABLE interview_questions ADD UNIQUE KEY uk_interview_questions_generation_no (interview_id, generation, no);
ALTER TABLE interview_questions DROP INDEX uk_interview_questions_no;

ALTER TABLE interview_answers ADD COLUMN follow_up_key_points JSON NULL AFTER follow_up_question;
