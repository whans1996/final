-- F-28b 요청 시 파일 설명 (docs/specs/F-28b-unselected-file-explain.md 4절)
-- 분석 주인이 설명 없는 파일(선별 밖 또는 파이프라인 설명 실패)을 골라 설명을 요청한다.
-- 파이프라인이 만든 설명은 explain_status가 NULL이다. 하루 한도는 explain_requested_at으로 센다 (FAILED 제외).
ALTER TABLE analysis_files
    ADD COLUMN explain_status       VARCHAR(10) NULL COMMENT '요청 시 설명 상태 PENDING·DONE·FAILED. 파이프라인 설명은 NULL (F-28b)',
    ADD COLUMN explain_requested_at DATETIME    NULL COMMENT '요청 시 설명을 마지막으로 요청한 시각 (하루 한도 세기)',
    ADD KEY idx_analysis_files_explain_requested (explain_requested_at);
