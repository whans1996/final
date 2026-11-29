-- L-1c 루프 닫기 (docs/specs/L-1c-loop-close.md 4절).
-- 복습 계획을 어떻게 끝냈는지 남긴다: CHECK 체크박스, QUIZ 정답으로 학습함이 되어 자동 완료. TODO면 NULL.
-- 챌린지 "개념 복습"은 QUIZ와, 퀴즈가 필요 없는 카드의 CHECK만 센다 (AC9).
ALTER TABLE review_plans ADD COLUMN done_via ENUM('CHECK','QUIZ') NULL AFTER done_at;

-- 이전에 완료한 계획은 모두 체크로 끝낸 것이다.
UPDATE review_plans SET done_via = 'CHECK' WHERE status = 'DONE';
