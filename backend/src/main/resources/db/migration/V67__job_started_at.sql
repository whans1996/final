-- UC-1 S2·S5 (docs/specs/UC-1-demo-stability.md 4절): 멈춘 작업 감시가 대기열에서 기다린 시간을 빼고
-- 실행기에서 실제로 시작한 시각부터 재도록 시작 시각을 남긴다. 다시 요청하면 NULL로 비우고 시작할 때 다시 채운다.
ALTER TABLE analysis_flows ADD COLUMN started_at DATETIME NULL COMMENT '실행기에서 시작한 시각 (UC-1)';
ALTER TABLE analysis_interviews ADD COLUMN started_at DATETIME NULL COMMENT '실행기에서 시작한 시각 (UC-1)';
ALTER TABLE interview_answers ADD COLUMN started_at DATETIME NULL COMMENT '실행기에서 시작한 시각 (UC-1)';
ALTER TABLE analysis_pitches ADD COLUMN started_at DATETIME NULL COMMENT '실행기에서 시작한 시각 (UC-1)';
ALTER TABLE cover_letter_checks ADD COLUMN started_at DATETIME(6) NULL COMMENT '실행기에서 시작한 시각 (UC-1)';
ALTER TABLE self_explanations ADD COLUMN started_at DATETIME NULL COMMENT '실행기에서 시작한 시각 (UC-1)';
ALTER TABLE analysis_level_runs ADD COLUMN started_at DATETIME NULL COMMENT 'RUNNING으로 바뀐 시각 (UC-1)';
ALTER TABLE analysis_files ADD COLUMN explain_started_at DATETIME NULL COMMENT '파일 설명을 실행기에서 시작한 시각 (UC-1)';
ALTER TABLE analyses
    ADD COLUMN concept_started_at DATETIME NULL COMMENT '개념 다시 뽑기를 실행기에서 시작한 시각 (UC-1 S5)',
    ADD COLUMN quiz_started_at DATETIME NULL COMMENT '퀴즈 재생성을 실행기에서 시작한 시각 (UC-1 S5)';
