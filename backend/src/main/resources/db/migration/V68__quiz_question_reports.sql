-- UC-2 Q9 문항 근거 인용, R1 퀴즈 문항 신고·관리자 처리 (docs/specs/UC-2-quiz-trust.md 4절)
ALTER TABLE quiz_questions
    ADD COLUMN evidence JSON NULL COMMENT '근거 {path, quote} (UC-2 Q9)',
    ADD COLUMN invalidated_at DATETIME NULL COMMENT '신고 인정으로 무효 (UC-2 R1). 무효 문항은 hidden_at도 찍히고 주인이 다시 보이게 할 수 없다';

CREATE TABLE quiz_question_reports (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    question_id  BIGINT       NOT NULL,
    reason       VARCHAR(20)  NOT NULL COMMENT 'WRONG_ANSWER·AMBIGUOUS·NOT_IN_CODE·OTHER',
    comment      VARCHAR(300) NULL,
    status       VARCHAR(10)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN·ACCEPTED·REJECTED',
    created_at   DATETIME     NOT NULL,
    updated_at   DATETIME     NOT NULL,
    resolved_at  DATETIME     NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_quiz_question_reports (user_id, question_id),
    KEY idx_quiz_question_reports_question (question_id, status),
    KEY idx_quiz_question_reports_status (status, updated_at),
    CONSTRAINT fk_quiz_question_reports_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_quiz_question_reports_question FOREIGN KEY (question_id) REFERENCES quiz_questions (id) ON DELETE CASCADE
);
