-- #559: 퀴즈 생성 실패 이유. FAILED일 때만 채우고, 재생성을 시작하면 비운다. 이유를 모르면(중단·감시 실패) NULL
ALTER TABLE analyses
    ADD COLUMN quiz_fail_reason VARCHAR(30) NULL AFTER quiz_status;
