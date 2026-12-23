-- WP-9 자소서 검증 (docs/specs/WP-9-interview-cover-letter.md 4절, L1~L7)
-- 원문(original_text)은 처리 중에만 있고, save_original = FALSE면 DONE·FAILED 저장 트랜잭션에서 NULL로 지운다.
-- result에는 문장 원문을 넣지 않는다 (AI 주장 요약 claim만). 본인만 읽는다: CoverLetterMapper 밖에서 이 테이블을 쓰지 않는다 (R5, AC17)
-- 분석·회원은 soft delete라 CASCADE가 닿지 않으므로 CoverLetterService가 분석 삭제 이벤트에서 hard delete한다 (AC18)
CREATE TABLE cover_letter_checks (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    user_id        BIGINT       NOT NULL,
    analysis_id    BIGINT       NOT NULL,
    mode           ENUM('CHECK', 'MATERIAL') NOT NULL,
    status         ENUM('PENDING', 'DONE', 'FAILED') NOT NULL,
    error_code     VARCHAR(40)  NULL,
    save_original  BOOLEAN      NOT NULL DEFAULT FALSE,
    original_text  TEXT         NULL COMMENT '처리 중에만 있음. save_original=FALSE면 DONE·FAILED 때 NULL',
    sentence_count INT          NOT NULL DEFAULT 0,
    owned_paths    JSON         NULL,
    result         JSON         NULL COMMENT '문장(no·claim·label·evidence·conceptIds·warning)·questions·missingStrengths 또는 materials·blanks·star. 원문 문장 없음',
    requested_at   DATETIME(6)  NOT NULL,
    completed_at   DATETIME(6)  NULL,
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_clc_user_requested (user_id, requested_at),
    KEY idx_clc_analysis_user (analysis_id, user_id, created_at),
    CONSTRAINT fk_clc_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_clc_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);

-- 새 단계 이름 cover_letter_material(21자)이 들어가도록 넓힌다
ALTER TABLE llm_usage_logs MODIFY stage VARCHAR(40) NOT NULL COMMENT 'LlmStage.key()';
