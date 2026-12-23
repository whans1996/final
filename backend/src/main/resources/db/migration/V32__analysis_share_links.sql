-- WP-1 P11·R3 비밀 링크 (docs/specs/WP-1-visibility-security.md 4절). 토큰 원문은 저장하지 않고 SHA-256 hex만 둔다.
-- 취소해도 행은 남긴다(revoked_at). 분석을 물리 삭제하면 링크도 지운다 (soft delete된 분석은 viewable 검사가 막는다).
CREATE TABLE analysis_share_links (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    analysis_id BIGINT   NOT NULL,
    token_hash  CHAR(64) NOT NULL COMMENT 'SHA-256 hex. 원문은 저장하지 않는다',
    expires_at  DATETIME NOT NULL,
    revoked_at  DATETIME NULL,
    created_at  DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_share_links_token (token_hash),
    KEY idx_analysis_share_links_analysis (analysis_id, created_at),
    CONSTRAINT fk_share_links_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
) COMMENT 'WP-1 P11 비밀 링크';
