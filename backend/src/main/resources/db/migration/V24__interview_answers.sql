-- I-1b 면접 답변 AI 피드백 (docs/specs/I-1b-interview-feedback.md 4절)
-- 질문마다 내 답을 여러 번 쓸 수 있고, 답마다 피드백을 비동기로 만든다. 질문을 다시 만들면 답도 함께 지워진다 (FK CASCADE).
CREATE TABLE interview_answers (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    question_id   BIGINT        NOT NULL,
    user_id       BIGINT        NOT NULL COMMENT '분석 소유자 (F-28 면접 피드백 하루 한도가 센다)',
    answer        VARCHAR(2000) NOT NULL,
    status        VARCHAR(16)   NOT NULL COMMENT 'PENDING·DONE·FAILED',
    error_code    VARCHAR(30)   NULL,
    grade         VARCHAR(10)   NULL COMMENT 'GOOD·PARTIAL·WEAK (DONE만)',
    feedback      JSON          NULL COMMENT '{coveredPoints, missedPoints, conceptErrors[{quote, correction, conceptId}], advice, review[{conceptId, action, planDate}]} (DONE만)',
    feedback_at   DATETIME      NULL,
    created_at    DATETIME      NOT NULL,
    updated_at    DATETIME      NOT NULL,
    PRIMARY KEY (id),
    KEY idx_interview_answers_question (question_id, id),
    KEY idx_interview_answers_status (status),
    KEY idx_interview_answers_user_created (user_id, created_at),
    CONSTRAINT fk_interview_answers_question FOREIGN KEY (question_id) REFERENCES interview_questions (id) ON DELETE CASCADE,
    CONSTRAINT fk_interview_answers_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- 면접 피드백이 빠졌다·틀렸다고 짚은 개념의 자동 복습 (I-1b AC5)
ALTER TABLE review_plans MODIFY COLUMN reason ENUM('WRONG','WISH','MANUAL','INTERVIEW') NOT NULL;
