-- FR-1e 말하기 방 면접 (docs/specs/FR-1-flow-redesign.md 4절): 음성 답·답변↔코드 대조·항목 점수.
-- 음성 원본은 저장하지 않는다 (받아쓴 글만 answer에 남는다, AC59). 번호는 PR 직전 next-migration으로 다시 맞춘다 (0.4절).
ALTER TABLE interview_answers
    ADD COLUMN source   VARCHAR(8) NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT·VOICE (AC60)' AFTER answer,
    ADD COLUMN claims   JSON       NULL COMMENT '[{text, verdict SUPPORTED·NOT_FOUND·CONTRADICTED, fileId, startLine, endLine, reason}] 대조 결과 (AC53~AC55, DONE만)' AFTER feedback,
    ADD COLUMN rubric   JSON       NULL COMMENT '{evidence, why, tradeoff, delivery, total} 항목 점수 (AC56, DONE만)' AFTER claims,
    ADD COLUMN delivery JSON       NULL COMMENT '{syllablesPerMinute, longPauses, fillers} 브라우저가 잰 전달력 (AC61, VOICE만)' AFTER rubric;
