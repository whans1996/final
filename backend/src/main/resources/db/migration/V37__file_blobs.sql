-- WP-2 AC28·AC29 (N8, #293): 같은 파일 원문(키 가림 뒤)을 한 번만 저장한다 (docs/specs/WP-2-deploy-base.md 4절)
-- analysis_files.content를 file_blobs(hash PK)로 옮기고 analysis_files는 content_hash로 참조한다.
-- 해시는 이제 앱이 키를 가린 원문의 SHA-256 hex(UTF-8)로 계산한다. MySQL SHA2(utf8mb4 원문)와 같은 값이라 기존 행과 비교(P-1b)가 이어진다.
CREATE TABLE file_blobs (
    hash       CHAR(64)   NOT NULL COMMENT '원문(키 가림 뒤)의 SHA-256 hex',
    content    MEDIUMTEXT NOT NULL,
    created_at DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (hash)
) COMMENT '파일 원문 공유 저장 (N8). 어떤 analysis_files도 참조하지 않으면 분석 삭제 때 지운다 (AC29)';

-- 기존 원문을 옮긴다. 같은 해시는 한 행만 남는다
INSERT IGNORE INTO file_blobs (hash, content)
SELECT content_hash, content FROM analysis_files;

-- 생성 열을 일반 열로 바꾼다 (저장된 값은 그대로 남는다)
ALTER TABLE analysis_files
    MODIFY COLUMN content_hash CHAR(64) NOT NULL COMMENT '원문 file_blobs.hash (P-1b 비교, N8)';

ALTER TABLE analysis_files
    DROP COLUMN content,
    ADD CONSTRAINT fk_analysis_files_blob FOREIGN KEY (content_hash) REFERENCES file_blobs (hash);
