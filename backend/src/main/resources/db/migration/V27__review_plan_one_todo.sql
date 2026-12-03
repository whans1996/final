-- #329: 한 회원·카드의 TODO 복습 계획은 하나다. UNIQUE (user_id, concept_id, plan_date)는 같은 날짜만 막아, 다른 날짜로
-- 동시에 넣으면(능력단위 담기·직접 추가·찜·퀴즈 오답·면접 자동 복습·DONE→TODO 되돌림) TODO가 둘 생길 수 있었다.
-- TODO일 때만 concept_id를 갖는 생성 열에 UNIQUE를 걸어 DB가 강제한다 (DONE은 NULL이라 여러 개 허용).
-- concept_id에 ON DELETE CASCADE 외래 키가 있어 STORED 생성 열은 만들 수 없다 (MySQL 1215) → VIRTUAL + 보조 인덱스.

-- 이미 겹친 TODO는 계획 날짜가 가장 이른 것(같으면 id가 작은 것) 하나만 남긴다
DELETE rp
FROM review_plans rp
JOIN review_plans keep
  ON keep.user_id = rp.user_id
 AND keep.concept_id = rp.concept_id
 AND keep.status = 'TODO'
 AND (keep.plan_date < rp.plan_date OR (keep.plan_date = rp.plan_date AND keep.id < rp.id))
WHERE rp.status = 'TODO';

ALTER TABLE review_plans
    ADD COLUMN todo_concept_id BIGINT GENERATED ALWAYS AS (IF(status = 'TODO', concept_id, NULL)) VIRTUAL
        COMMENT 'TODO일 때만 concept_id (회원·카드당 TODO 하나, #329)',
    ADD CONSTRAINT uk_review_plans_one_todo UNIQUE (user_id, todo_concept_id);
