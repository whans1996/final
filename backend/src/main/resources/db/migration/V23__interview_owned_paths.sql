-- T-1b 면접 "내가 안 만든 부분"(NOT_MINE) 질문 (docs/specs/T-1b-interview-not-mine.md 4절)
-- 질문을 만들 때 쓴 담당 폴더를 남겨 화면에 "담당 폴더 기준"으로 보인다. 담당 없이 만들었거나 DONE이 아니면 NULL.
-- interview_questions.category(VARCHAR(20))에는 NOT_MINE이 그대로 들어간다.
ALTER TABLE analysis_interviews
    ADD COLUMN owned_paths JSON NULL COMMENT '질문을 만들 때 쓴 담당 폴더 배열 (T-1b). 담당 없이 만들었으면 NULL' AFTER generated_at;
