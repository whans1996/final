-- K-2a NCS 공공데이터 바탕 데이터 (docs/specs/K-2a-ncs-catalog.md 4절)
-- 공공데이터포털 15150267 "국가기술자격시험_공통 NCS 정보"(한국산업인력공단, 이용허락범위 제한 없음)의 능력단위 중
-- 개발 6종 세분류만 둔다. 내용은 R__seed_ncs_units.sql(스냅샷 data/ncs/ncs-units.json에서 생성)과
-- 관리자 동기화(POST /api/admin/ncs-units/sync)가 채운다. 개념 카드는 능력단위에 연결된 파생 학습 콘텐츠다.
CREATE TABLE ncs_units (
    code             VARCHAR(20)   NOT NULL COMMENT 'NCS 능력단위 코드 (ncsClCd)',
    name             VARCHAR(100)  NOT NULL,
    level            TINYINT       NOT NULL COMMENT 'NCS 수준 1~8',
    definition       VARCHAR(1000) NOT NULL,
    large_class      VARCHAR(100)  NOT NULL,
    middle_class     VARCHAR(100)  NOT NULL,
    small_class      VARCHAR(100)  NOT NULL,
    sub_class        VARCHAR(100)  NOT NULL,
    source_linked_on DATE          NULL COMMENT 'ncsLastLinkDt',
    synced_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (code),
    KEY idx_ncs_units_sub_class (sub_class)
);

-- 카드 ↔ 능력단위. 카드를 지우면 연결도 지운다. 능력단위는 지우지 않는다 (동기화도 upsert만)
CREATE TABLE concept_ncs_units (
    concept_id BIGINT      NOT NULL,
    ncs_code   VARCHAR(20) NOT NULL,
    PRIMARY KEY (concept_id, ncs_code),
    KEY idx_concept_ncs_units_code (ncs_code),
    CONSTRAINT fk_concept_ncs_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE,
    CONSTRAINT fk_concept_ncs_unit FOREIGN KEY (ncs_code) REFERENCES ncs_units (code)
);
