-- UX-7 AC67·AC73: 개념 카드 그림(Mermaid 원문)·"실무에서는"·"면접에서 이렇게 물어요" 칸. 시드 카드 `## diagram`·`## practice`·`## interview` 절이 채운다
ALTER TABLE concepts
    ADD COLUMN diagram        TEXT NULL COMMENT 'Mermaid 그림 원문 (UX-7 AC67)' AFTER example_code,
    ADD COLUMN practice_note  TEXT NULL COMMENT '실무에서는 (UX-7 AC73)' AFTER diagram,
    ADD COLUMN interview_note TEXT NULL COMMENT '면접에서 이렇게 물어요 (UX-7 AC73)' AFTER practice_note;
