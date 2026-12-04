-- WP-6 F3 수준 전환: 다시 요청마다 늘리는 작업 세대 (PR① 리뷰, 결정로그 12-04).
-- 취소 직후 같은 행을 다시 요청하면 옛 작업이 새 작업의 행에 쓰지 않도록, 작업의 모든 쓰기를 attempt가 같고 RUNNING일 때만 한다.
ALTER TABLE analysis_level_runs
    ADD COLUMN attempt INT NOT NULL DEFAULT 0 COMMENT '다시 요청(AC9)마다 +1. 작업은 시작 때 읽은 값과 같을 때만 쓴다' AFTER status;
