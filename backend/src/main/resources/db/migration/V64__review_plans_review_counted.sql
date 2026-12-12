-- #464 AC2 (리뷰 반영): 평가 완료가 하루 복습 수(learning_days.review_count)에 들어갔는지.
-- 퀴즈 제출로 끝낸 복습은 이미 퀴즈 수로 셌으므로 FALSE로 남기고, 되돌리기는 이 값이 TRUE일 때만 복습 수를 뺀다.
-- done_via = 'QUIZ'는 "퀴즈로 학습한 카드"라는 뜻이라 복습 화면에서 평가한 계획에도 붙으므로 이 판단에 쓸 수 없다.
-- 이 버전 전의 완료는 모두 복습 수에 들어갔으므로 기본값은 TRUE다.
ALTER TABLE review_plans
    ADD COLUMN review_counted BOOLEAN NOT NULL DEFAULT TRUE AFTER grade;
