-- WP-15 대화형 챗봇 (docs/specs/WP-15-spring-ai-chat.md 4절). 새 테이블 없이 질문 행에 대화 id를 더한다.
-- 대화 id = 그 대화 첫 질문 id. 첫 질문은 begin이 넣은 뒤 같은 트랜잭션에서 자기 id로 채운다 (그래서 NULL 허용).
-- FK는 걸지 않는다: 대화 삭제가 thread_id로 행을 지운다.
ALTER TABLE code_questions
    ADD COLUMN thread_id BIGINT NULL COMMENT '대화 id = 그 대화 첫 질문 id (WP-15). 첫 질문은 자기 id' AFTER user_id,
    ADD KEY idx_code_questions_thread (thread_id, created_at);

-- V59 전 질문은 각자 1턴짜리 대화가 된다
UPDATE code_questions SET thread_id = id WHERE thread_id IS NULL;
