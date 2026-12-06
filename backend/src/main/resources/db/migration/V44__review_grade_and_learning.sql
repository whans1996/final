-- WP-7 학습 루프 (docs/specs/WP-7-learning-loop.md 4절). 필수·나중 항목의 스키마를 한 파일로 둔다.

-- G2·P4 간격 복습: 단계(0~4 → 1·3·7·14·30일), 평가, 평가로 생긴 다음 회차의 원래 계획 (되돌리기 AC4)
ALTER TABLE review_plans
    ADD COLUMN step TINYINT NOT NULL DEFAULT 0 COMMENT '간격 단계 0~4 (1·3·7·14·30일, WP-7 G2)',
    ADD COLUMN grade ENUM('AGAIN','HARD','GOOD','EASY') NULL COMMENT '복습 평가 (DONE일 때만, WP-7 P4)',
    ADD COLUMN source_plan_id BIGINT NULL COMMENT '이 TODO를 만든 평가의 계획 (WP-7 AC4 되돌리기)',
    ADD CONSTRAINT fk_review_plans_source FOREIGN KEY (source_plan_id) REFERENCES review_plans (id) ON DELETE SET NULL;

-- 확신하고 틀리면 "다시" (기획서 7.8절 21, AC5)
ALTER TABLE quiz_answers
    ADD COLUMN confident BOOLEAN NOT NULL DEFAULT FALSE COMMENT '답할 때 확신 체크 (WP-7 AC5)';

-- G11 문항 유형, I5 문항 숨김
ALTER TABLE quiz_questions
    ADD COLUMN type ENUM('MCQ','OX','CODE_BLANK') NOT NULL DEFAULT 'MCQ' COMMENT '문항 유형 (WP-7 G11)',
    ADD COLUMN code TEXT NULL COMMENT 'CODE_BLANK의 코드 (빈칸 ____ 1개)',
    ADD COLUMN hidden_at DATETIME NULL COMMENT '분석 주인이 숨긴 시각 (WP-7 I5)';

-- G8 목표량, P7 목표일(면접일)
ALTER TABLE users
    ADD COLUMN daily_goal TINYINT NOT NULL DEFAULT 3 COMMENT '하루 목표 확인 행동 수 1~20 (WP-7 G8)',
    ADD COLUMN target_date DATE NULL COMMENT '면접일(목표일), 다음 복습을 그 전날로 당김 (WP-7 P7)';

-- G8 학습한 날: KST 하루 단위 확인 행동 수 (퀴즈 답·복습 평가)와 카드 읽기
CREATE TABLE learning_days (
    user_id      BIGINT   NOT NULL,
    day          DATE     NOT NULL,
    quiz_count   INT      NOT NULL DEFAULT 0,
    review_count INT      NOT NULL DEFAULT 0,
    read_count   INT      NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id, day),
    CONSTRAINT fk_learning_days_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- 같은 날 같은 카드 읽기는 한 번만 센다 (AC22)
CREATE TABLE learning_reads (
    user_id    BIGINT NOT NULL,
    concept_id BIGINT NOT NULL,
    day        DATE   NOT NULL,
    PRIMARY KEY (user_id, concept_id, day),
    CONSTRAINT fk_learning_reads_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_learning_reads_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE
);

-- G9 선수 개념 (시드 frontmatter prereq, R__seed_concepts.sql이 채운다)
CREATE TABLE concept_prerequisites (
    concept_id BIGINT NOT NULL,
    prereq_id  BIGINT NOT NULL,
    PRIMARY KEY (concept_id, prereq_id),
    CONSTRAINT fk_concept_prereq_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE,
    CONSTRAINT fk_concept_prereq_prereq FOREIGN KEY (prereq_id) REFERENCES concepts (id) ON DELETE CASCADE
);

-- I5 내 문항 (본인만 보고 오늘 복습 모드에서 푼다)
CREATE TABLE user_questions (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    concept_id   BIGINT       NOT NULL,
    type         ENUM('MCQ','OX') NOT NULL,
    question     VARCHAR(300) NOT NULL,
    choices      JSON         NOT NULL,
    answer_index TINYINT      NOT NULL,
    explanation  VARCHAR(500) NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_questions_user_concept (user_id, concept_id),
    CONSTRAINT fk_user_questions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_questions_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE
);

-- I4 개념 연결 숨김·직접 연결
ALTER TABLE analysis_concepts
    ADD COLUMN hidden_at DATETIME NULL COMMENT '분석 주인이 숨긴 시각 (WP-7 I4)',
    ADD COLUMN source ENUM('AI','MANUAL') NOT NULL DEFAULT 'AI' COMMENT '연결 출처 (WP-7 I4)';

-- G10 내 말로 설명하기 (LLM 피드백, 비동기)
CREATE TABLE self_explanations (
    id           BIGINT   NOT NULL AUTO_INCREMENT,
    user_id      BIGINT   NOT NULL,
    concept_id   BIGINT   NOT NULL,
    text         TEXT     NOT NULL,
    status       ENUM('PENDING','DONE','FAILED') NOT NULL DEFAULT 'PENDING',
    result       JSON     NULL,
    requested_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    PRIMARY KEY (id),
    KEY idx_self_explanations_user_requested (user_id, requested_at),
    CONSTRAINT fk_self_explanations_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_self_explanations_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE
);
