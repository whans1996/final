-- #386: 같은 행을 다시 PENDING으로 만드는 작업(흐름·면접 질문·소개 자료·파일 설명·면접 답 피드백)의 실행 번호.
-- 다시 시도·다시 만들기·다시 요청 때 1 늘리고, 작업은 시작 때 읽은 번호가 그대로일 때만 결과·실패를 저장한다.
-- 감시(WP-2 AC25)가 FAILED로 바꾼 뒤 다시 시도했을 때 옛 스레드의 늦은 저장이 새 시도를 덮지 않게 한다 (수준 전환 attempt V34와 같은 방식).
ALTER TABLE analysis_flows ADD COLUMN attempt INT NOT NULL DEFAULT 0;
ALTER TABLE analysis_interviews ADD COLUMN attempt INT NOT NULL DEFAULT 0;
ALTER TABLE analysis_pitches ADD COLUMN attempt INT NOT NULL DEFAULT 0;
ALTER TABLE analysis_files ADD COLUMN explain_attempt INT NOT NULL DEFAULT 0;
ALTER TABLE interview_answers ADD COLUMN attempt INT NOT NULL DEFAULT 0;
