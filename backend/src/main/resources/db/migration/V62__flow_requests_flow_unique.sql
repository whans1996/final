-- #458 리뷰: 흐름마다 접수 기록 하나(flow_id 유일 키). 기록은 INSERT … ON DUPLICATE KEY UPDATE created_at 으로 남겨
-- 다시 시도하면 그 흐름의 기록 시각을 다시 시도한 때로 옮긴다(V61 주석의 "다시 시도는 기록하지 않는다"를 바꿈).
-- 유일 키가 없으면 NOT EXISTS 하위 질의가 테이블 전체를 훑어 회원끼리 next-key 잠금으로 교착할 수 있었다.
ALTER TABLE flow_requests ADD UNIQUE KEY uk_flow_requests_flow (flow_id);
