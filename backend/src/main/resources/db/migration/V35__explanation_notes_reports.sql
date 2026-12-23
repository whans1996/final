-- WP-6 I3 설명 고치기·메모, C5 "틀렸어요" 신고 (docs/specs/WP-6-level-explain.md 4절)
CREATE TABLE explanation_notes (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    analysis_id  BIGINT      NOT NULL,
    level        ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    target_type  VARCHAR(10) NOT NULL,
    target_id    BIGINT      NOT NULL,
    field        VARCHAR(40) NOT NULL COMMENT 'summary·whyThisWay·commonMisconception·steps.{i}',
    edited_text  TEXT        NULL     COMMENT '주인이 고친 글 (누구에게나 보임). NULL이면 AI 원문',
    memo         VARCHAR(500) NULL    COMMENT '주인만 보는 메모',
    updated_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_explanation_notes (analysis_id, level, target_type, target_id, field),
    CONSTRAINT fk_explanation_notes_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);

CREATE TABLE explanation_reports (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    user_id      BIGINT      NOT NULL,
    analysis_id  BIGINT      NOT NULL,
    level        ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    target_type  VARCHAR(10) NOT NULL,
    target_id    BIGINT      NOT NULL,
    field        VARCHAR(40) NOT NULL,
    reason       VARCHAR(30) NOT NULL COMMENT 'CODE_MISMATCH·HARD_TO_UNDERSTAND·LEVEL_MISMATCH',
    created_at   DATETIME    NOT NULL,
    updated_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_explanation_reports (user_id, analysis_id, level, target_type, target_id, field),
    KEY idx_explanation_reports_created (created_at),
    CONSTRAINT fk_explanation_reports_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_explanation_reports_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);
