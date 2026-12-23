-- WP-13a I8 카드별 내 메모 (docs/specs/WP-13a-cards-showcase.md 4절). 본인만 보고, 탈퇴하면 UserWithdrawalService가 지운다
CREATE TABLE concept_notes (
    user_id    BIGINT        NOT NULL,
    concept_id BIGINT        NOT NULL,
    content    VARCHAR(2000) NOT NULL,
    created_at DATETIME      NOT NULL,
    updated_at DATETIME      NOT NULL,
    PRIMARY KEY (user_id, concept_id),
    KEY idx_concept_notes_concept (concept_id),
    CONSTRAINT fk_concept_notes_user    FOREIGN KEY (user_id)    REFERENCES users (id)    ON DELETE CASCADE,
    CONSTRAINT fk_concept_notes_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE
) COMMENT '카드별 내 메모 (WP-13a I8, 본인만 봄)';
