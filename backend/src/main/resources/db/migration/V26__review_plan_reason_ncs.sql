-- 복습 계획에서 NCS 능력단위를 골라 담은 카드 (K-2b AC5)
ALTER TABLE review_plans MODIFY COLUMN reason ENUM('WRONG','WISH','MANUAL','INTERVIEW','NCS') NOT NULL;
