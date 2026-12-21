-- FR-1d AC44 (docs/specs/FR-1-flow-redesign.md 2.4절·10절): 근거 줄이 없는 AI 문항은 확인 문제·퀴즈에 보이지 않는다.
-- 새 문항은 저장할 때(QuizSaveService) 숨기고, 이 파일은 이미 저장된 문항을 같은 규칙으로 숨긴다.
-- 근거 없음: 분석 퀴즈 문항(flow_unit_id NULL)은 evidence가 NULL, 흐름 확인 문항(flow_unit_id 있음)은 step_order가 NULL.
-- 규칙으로 만든 예측 문항(PREDICT_NEXT)은 코드 자체가 근거라 늘 남긴다.
-- 퀴즈에 근거 있는 보이는 문항이 하나도 없으면(근거를 저장하기 전 옛 퀴즈) 그 퀴즈는 건드리지 않는다: 통째로 비지 않게.
-- 이미 숨긴 문항(주인이 숨김·신고 인정 무효)은 그대로 둔다. 주인은 문항 관리(WP-7 AC19 숨긴 문항)에서 되살릴 수 있다.
-- DISTINCT 파생 테이블은 병합되지 않고 먼저 만들어져서 같은 테이블을 고치는 UPDATE에서 읽을 수 있다 (MySQL 1093 회피).
UPDATE quiz_questions q
JOIN (SELECT DISTINCT g.quiz_id
      FROM quiz_questions g
      WHERE g.hidden_at IS NULL
        AND (g.type = 'PREDICT_NEXT'
             OR (g.flow_unit_id IS NULL AND g.evidence IS NOT NULL AND JSON_TYPE(g.evidence) <> 'NULL')
             OR (g.flow_unit_id IS NOT NULL AND g.step_order IS NOT NULL))) grounded
  ON grounded.quiz_id = q.quiz_id
SET q.hidden_at = NOW()
WHERE q.hidden_at IS NULL
  AND q.type <> 'PREDICT_NEXT'
  AND ((q.flow_unit_id IS NULL AND (q.evidence IS NULL OR JSON_TYPE(q.evidence) = 'NULL'))
       OR (q.flow_unit_id IS NOT NULL AND q.step_order IS NULL));
