-- P-1b 증분 재분석 (docs/specs/P-1b-incremental-reanalysis.md 4절)
-- content_hash는 저장 원문(키 가림)의 SHA-256 hex. 생성 열이라 기존 행이 바로 채워지고 INSERT가 값을 몰라도 된다 (AC7).
ALTER TABLE analysis_files
    ADD COLUMN content_hash       CHAR(64) AS (SHA2(content, 256)) STORED NOT NULL
        COMMENT '저장 원문의 SHA-256 hex (P-1b)' AFTER content,
    ADD COLUMN change_type        VARCHAR(10) NULL COMMENT 'ADDED·MODIFIED·UNCHANGED. 기준 분석이 없으면 NULL',
    ADD COLUMN explanation_reused BOOLEAN NOT NULL DEFAULT FALSE COMMENT '기준 분석의 설명을 복사함';

-- 분석 삭제는 soft delete라 FK가 비우지 않는다. 조회 때 기준의 deleted_at을 본다 (AC6·AC8)
ALTER TABLE analyses
    ADD COLUMN base_analysis_id BIGINT NULL COMMENT '비교·복사에 쓴 이전 분석 (P-1b)',
    ADD COLUMN base_version_id  BIGINT NULL COMMENT '기준 분석의 버전',
    ADD COLUMN removed_files    INT    NULL COMMENT '기준에만 있던 파일 수',
    ADD COLUMN removed_paths    JSON   NULL COMMENT '그 경로 오름차순 최대 200개 (문자열 배열)',
    ADD CONSTRAINT fk_analyses_base_analysis FOREIGN KEY (base_analysis_id) REFERENCES analyses (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_analyses_base_version FOREIGN KEY (base_version_id) REFERENCES project_versions (id) ON DELETE SET NULL;

ALTER TABLE analysis_concepts
    ADD COLUMN new_in_version BOOLEAN NULL COMMENT '기준 분석에 없던 개념. 기준이 없으면 NULL (P-1b)';
