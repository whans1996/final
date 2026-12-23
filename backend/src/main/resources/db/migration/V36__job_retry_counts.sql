-- WP-2 AC23 (R24, docs/specs/WP-2-deploy-base.md 4절): 실행 흐름·면접 질문·소개 자료의 FAILED 다시 시도 횟수.
-- DONE 다시 만들기 횟수(regenerations)와 따로 센다. 상한은 analysis.flow.max-retries·interview.max-retries·pitch.max-retries (기본 3)
ALTER TABLE analysis_flows ADD COLUMN retry_count INT NOT NULL DEFAULT 0;
ALTER TABLE analysis_interviews ADD COLUMN retry_count INT NOT NULL DEFAULT 0;
ALTER TABLE analysis_pitches ADD COLUMN retry_count INT NOT NULL DEFAULT 0;
