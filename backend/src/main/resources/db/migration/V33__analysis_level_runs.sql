-- WP-6 F3 수준 전환 (docs/specs/WP-6-level-explain.md 4절)
CREATE TABLE analysis_level_runs (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    analysis_id   BIGINT      NOT NULL,
    level         ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    status        VARCHAR(16) NOT NULL COMMENT 'PENDING·RUNNING·DONE·FAILED·CANCELED',
    focus_file_id BIGINT      NULL     COMMENT '먼저 만들 파일 (지금 보는 파일)',
    total_units   INT         NOT NULL DEFAULT 0,
    done_units    INT         NOT NULL DEFAULT 0 COMMENT '이 수준에서 만든 단위 수 (다시 요청하면 이미 만든 수부터)',
    made_units    INT         NOT NULL DEFAULT 0 COMMENT '이번 요청에서 만든 단위 수. 0이면 한도에서 빠진다 (AC7·AC8·AC12)',
    failed_units  INT         NOT NULL DEFAULT 0,
    error_code    VARCHAR(30) NULL,
    requested_by  BIGINT      NOT NULL,
    requested_at  DATETIME    NOT NULL COMMENT '하루 분석 한도 세기 (AC12). 다시 요청하면 새로 쓴다',
    finished_at   DATETIME    NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_level_runs (analysis_id, level),
    KEY idx_analysis_level_runs_user_requested (requested_by, requested_at),
    KEY idx_analysis_level_runs_status (status),
    CONSTRAINT fk_analysis_level_runs_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE,
    CONSTRAINT fk_analysis_level_runs_user FOREIGN KEY (requested_by) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE analysis_level_explanations (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    analysis_id  BIGINT      NOT NULL,
    level        ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    target_type  VARCHAR(10) NOT NULL COMMENT 'OVERVIEW·FILE·FLOW',
    target_id    BIGINT      NOT NULL COMMENT 'OVERVIEW면 분석 id, FILE이면 analysis_files.id, FLOW면 analysis_flows.id',
    content      JSON        NOT NULL COMMENT 'OVERVIEW {summary, layers, readingOrder} · FILE {role, summary, whyThisWay, commonMisconception} · FLOW {summary, steps[{title, description}]}',
    created_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_level_explanations (analysis_id, level, target_type, target_id),
    CONSTRAINT fk_analysis_level_explanations_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);
