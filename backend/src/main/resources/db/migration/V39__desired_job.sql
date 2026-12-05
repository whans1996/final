-- WP-8 H1 희망 직무 (docs/specs/WP-8-job.md 4절). 값은 JobRole 코드(NCS 세분류 6종), 정하지 않으면 NULL.
-- 직무 ↔ 세분류·환승역 매핑은 테이블이 아니라 classpath:ncs/job-roles.json 이다.
ALTER TABLE users
    ADD COLUMN desired_job VARCHAR(20) NULL COMMENT '희망 직무 JobRole 코드 (WP-8 H1, NCS 세분류)';
