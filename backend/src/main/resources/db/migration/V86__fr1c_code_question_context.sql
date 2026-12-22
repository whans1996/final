-- FR-1c AC28 (docs/specs/FR-1-flow-redesign.md 0.2절·4절): 서랍 묻기의 방과 맥락을 질문에 남긴다.
-- 예전 질문은 둘 다 NULL. 출처 kind는 기존 citations JSON 안에 둔다
ALTER TABLE code_questions
    ADD COLUMN room    VARCHAR(16) NULL COMMENT 'OVERVIEW | MAP | LEARN | TALK (FR-1c)' AFTER end_line,
    ADD COLUMN context JSON        NULL COMMENT '서랍 맥락 {room, fileId, startLine, endLine, nodeId, flowUnitId, stepOrder, quizQuestionId, conceptId}' AFTER room;
