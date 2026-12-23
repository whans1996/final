-- F-27b: 파일 설명 학습 필드 (LLM). V21 이전 분석·설명 실패 파일은 NULL
ALTER TABLE analysis_files
    ADD COLUMN why_this_way         TEXT NULL COMMENT '왜 이렇게 썼나 (F-27b, LLM)' AFTER summary,
    ADD COLUMN common_misconception TEXT NULL COMMENT '흔한 오해 (F-27b, LLM, 퀴즈 오답 보기 소재)' AFTER why_this_way;
