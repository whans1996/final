-- FR-1d 선택 단원 (docs/specs/FR-1-flow-redesign.md 2.4절 AC46~AC48, 4절).
-- 지도에서 고른 파일 1~5개로 사용자가 직접 만드는 흐름 단원. 기존 ROUTE 단원과 같은 표·같은 4단계(읽기 → 확인 → 내 말로 → 면접)를 쓴다.
-- 번호(no)는 ROUTE 단원(1~5)과 겹치지 않게 101부터 쓴다: FLOWS를 다시 돌려도 ROUTE 단원만 지우고 1부터 다시 매기기 때문이다.
-- status는 선택 단원만 PENDING(만드는 중)·FAILED(만들기 실패)를 쓴다. ROUTE 단원은 늘 DONE으로 저장된다.
ALTER TABLE analysis_flow_units
    ADD COLUMN source     VARCHAR(8)  NOT NULL DEFAULT 'ROUTE' COMMENT 'ROUTE: 코드가 고른 요청 경로 흐름, CUSTOM: 사용자가 고른 코드 (FR-1d AC46)',
    ADD COLUMN status     VARCHAR(10) NOT NULL DEFAULT 'DONE' COMMENT 'PENDING|DONE|FAILED (선택 단원 생성 상태, FR-1d AC46)',
    ADD COLUMN created_by BIGINT      NULL COMMENT '선택 단원을 만든 회원 (하루 한도 AC47). ROUTE는 NULL',
    ADD KEY idx_analysis_flow_units_creator (created_by, created_at),
    ADD CONSTRAINT fk_analysis_flow_units_creator FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL;
