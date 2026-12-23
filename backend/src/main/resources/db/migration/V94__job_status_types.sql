-- 작업 상태 열을 VARCHAR + 이름 있는 CHECK로 맞춘다 (15개 중 12개가 이미 VARCHAR).
-- analyses.status는 큰 테이블이라 다음에 상태를 더할 때 옮긴다
ALTER TABLE cover_letter_checks
    MODIFY COLUMN status VARCHAR(16) NOT NULL COMMENT 'PENDING·DONE·FAILED',
    ADD CONSTRAINT ck_clc_status CHECK (status IN ('PENDING', 'DONE', 'FAILED')),
    ADD CONSTRAINT ck_clc_question_status CHECK (question_status IN ('PENDING', 'DONE', 'FAILED'));

ALTER TABLE self_explanations
    MODIFY COLUMN status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING·DONE·FAILED',
    ADD CONSTRAINT ck_self_explanations_status CHECK (status IN ('PENDING', 'DONE', 'FAILED'));

ALTER TABLE analysis_interviews
    MODIFY COLUMN status VARCHAR(16) NOT NULL
        COMMENT 'NONE·PENDING·DONE·FAILED. NONE은 흐름·자소서 질문만 붙은 행 (행이 없는 것도 NONE으로 본다)',
    ADD CONSTRAINT ck_analysis_interviews_status
        CHECK (status IN ('NONE', 'PENDING', 'DONE', 'FAILED'));
