-- WP-5 PR③ (docs/specs/WP-5-code-map.md 4절)

-- AC23: 흐름 시나리오 (정상·실패 경로). 같은 API의 NORMAL과 FAILURE는 따로 있을 수 있다
ALTER TABLE analysis_flows
    ADD COLUMN scenario VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL | FAILURE' AFTER endpoint,
    DROP INDEX uk_analysis_flows_endpoint,
    ADD UNIQUE KEY uk_analysis_flows_endpoint_scenario (analysis_id, endpoint, scenario);

-- AC32: 요청 때 중점 (I2). AC34·AC35: 개념 추출 결과 상태 (C2)와 다시 뽑기 횟수
ALTER TABLE analyses
    ADD COLUMN focus          VARCHAR(200) NULL COMMENT '사용자가 적은 중점 (WP-5 I2)',
    ADD COLUMN concept_status VARCHAR(20)  NULL COMMENT 'READY | EMPTY | FAILED | RUNNING. F-26a 이전 분석은 NULL',
    ADD COLUMN concept_reruns TINYINT      NOT NULL DEFAULT 0 COMMENT '개념 다시 뽑기 횟수 (analysis.concept.max-reruns)';

-- #433: 개념 위치 판정(AC3)이 링크 행마다 원문 전체로 줄 수를 세지 않게 저장 때 한 번 계산한다.
-- 끝 줄바꿈은 줄을 늘리지 않고 빈 원문은 0줄 (ConceptLocationGrader와 같은 규칙)
ALTER TABLE file_blobs
    ADD COLUMN line_count INT GENERATED ALWAYS AS (
        CHAR_LENGTH(content) - CHAR_LENGTH(REPLACE(content, CHAR(10 USING utf8mb4), ''))
        + (CHAR_LENGTH(content) > 0 AND RIGHT(content, 1) <> CHAR(10 USING utf8mb4))
    ) STORED COMMENT '원문 줄 수 (WP-5 #433)';
