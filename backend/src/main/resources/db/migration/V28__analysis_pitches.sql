-- I-2 소개 스크립트·기술 선택 이유 (docs/specs/I-2-project-pitch.md 4절)
-- 분석마다 한 행. 요청 시 생성(I-1a와 같은 실행기)이 PENDING → DONE·FAILED로 바꾼다. 내용은 DONE일 때만 있다.
CREATE TABLE analysis_pitches (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    analysis_id    BIGINT      NOT NULL,
    status         VARCHAR(16) NOT NULL COMMENT 'PENDING·DONE·FAILED (I-2). 행이 없으면 NONE',
    error_code     VARCHAR(30) NULL,
    regenerations  INT         NOT NULL DEFAULT 0 COMMENT 'DONE 다시 만들기 사용 수',
    content        JSON        NULL COMMENT '{shortScript, longScript, techChoices[{name, role, alternatives[], tradeoff, evidence[{fileId, path, startLine, endLine}], conceptIds[]}]} (DONE만)',
    generated_at   DATETIME    NULL COMMENT '마지막으로 DONE이 된 시각',
    created_at     DATETIME    NOT NULL,
    updated_at     DATETIME    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_pitches_analysis (analysis_id),
    KEY idx_analysis_pitches_status (status),
    CONSTRAINT fk_analysis_pitches_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);
