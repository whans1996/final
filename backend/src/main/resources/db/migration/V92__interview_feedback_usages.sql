-- 면접 답 피드백 하루 사용 기록. 답 행을 세면 분석을 지울 때 답이 CASCADE로 사라져 한도가 되살아난다 (V55 cover_letter_usages와 같은 방식).
-- 답 내용 없이 요청 시각만 남긴다. FAILED는 세지 않으므로 실패하면 이 행을 지운다 (InterviewFeedbackSaveService)
CREATE TABLE interview_feedback_usages (
    id           BIGINT   NOT NULL AUTO_INCREMENT,
    user_id      BIGINT   NOT NULL,
    answer_id    BIGINT   NULL COMMENT '답을 지우면 NULL (사용 횟수는 남김)',
    requested_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_ifu_answer (answer_id),
    KEY idx_ifu_user_requested (user_id, requested_at),
    CONSTRAINT fk_ifu_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ifu_answer FOREIGN KEY (answer_id) REFERENCES interview_answers (id) ON DELETE SET NULL
);

INSERT INTO interview_feedback_usages (user_id, answer_id, requested_at)
SELECT user_id, id, requested_at FROM interview_answers WHERE status <> 'FAILED';
