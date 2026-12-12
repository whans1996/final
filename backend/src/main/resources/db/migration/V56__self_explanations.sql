-- WP-7b AC32·AC33 내 말로 설명하기 (G10). 표는 V44가 만들었고, 구현에 필요한 열을 더한다.
-- 내 글은 본인만 본다. 지우면(DELETE) 글·결과를 비우고 deleted_at만 남긴다: 행을 지우면 확인·삭제를 되풀이해 하루 한도를
-- 넘길 수 있어서다 (cover_letter_usages와 같은 이유, 행 하나로 처리). 하루 한도는 오늘 요청 중 FAILED가 아닌 것(지운 것 포함)을 센다.
ALTER TABLE self_explanations
    ADD COLUMN level      VARCHAR(10) NOT NULL DEFAULT 'JUNIOR' COMMENT '요청 때 회원 수준 (카드 본문·프롬프트 수준)' AFTER concept_id,
    MODIFY COLUMN text    TEXT        NULL COMMENT '내 글 (30~1000자). 지우면 NULL',
    ADD COLUMN error_code VARCHAR(40) NULL AFTER status,
    ADD COLUMN deleted_at DATETIME    NULL AFTER completed_at,
    ADD KEY idx_self_explanations_concept_user (concept_id, user_id, requested_at),
    ADD KEY idx_self_explanations_status (status);
