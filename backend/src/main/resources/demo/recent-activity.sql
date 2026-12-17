-- NU-2 AC7 데모 팀 "스터디메이트" 최근 학습 기록 (docs/specs/NU-2-new-ui-fixes.md 4절). demo 프로필에서만 돈다.
-- db/demo/R__seed_demo_data.sql의 활동 날짜는 11월로 고정이라 시연일에 팀 현황 7일·30일 창이 비었다.
-- 이 파일은 날짜를 서버를 띄운 날(세션 시간대 KST의 CURDATE()) 기준으로 넣는다.
--
-- Flyway 반복 마이그레이션이 아니다: 내용이 같으면 다시 적용되지 않아 날짜가 기동일을 따라가지 못하고, 플레이스홀더 치환은 꺼져 있다
-- (backend/CLAUDE.md). 그래서 team.DemoRecentActivitySeed가 기동할 때마다(Flyway 뒤) 이 스크립트를 실행한다.
--
-- 규칙 (R__seed_demo_data.sql과 같다)
--   - 팀장·팀원(민준·서연·지호)만 넣는다. 시연 주인공 sprout의 기록은 만들지 않는다 (시연 중 직접 쌓는다).
--   - 다시 적용해도 중복되지 않는다: learning_days는 (회원, 날짜) 키로 INSERT IGNORE, 복습 계획은 (회원, 카드, 날짜)가 없을 때만.
--     이미 있는 행은 바꾸지 않는다. 날이 바뀐 뒤 다시 띄우면 새 날짜 행이 더해지고 지난 행은 그대로 남는다.
--   - 회원은 이메일, 카드는 이름으로 찾고 NOT NULL 임시 테이블에 담아, 이름이 틀리면 적용이 실패한다.
--   - 가상 인물·데모 데이터만 쓴다. 평가(eval) 데이터는 쓰지 않는다.

DROP TEMPORARY TABLE IF EXISTS demo_recent_day, demo_recent_plan;

-- ───────────── 학습한 날 (팀 현황 퀴즈·복습 수, 마지막 학습일) ─────────────

CREATE TEMPORARY TABLE demo_recent_day (
    user_id      BIGINT NOT NULL,
    day          DATE   NOT NULL,
    quiz_count   INT    NOT NULL,
    review_count INT    NOT NULL,
    read_count   INT    NOT NULL
);

INSERT INTO demo_recent_day (user_id, day, quiz_count, review_count, read_count)
SELECT (SELECT id FROM users WHERE email = v.email), CURDATE() - INTERVAL v.ago DAY, v.quiz, v.review, v.readn
FROM (VALUES
    ROW('minjun@example.com',  0, 4, 2, 1),
    ROW('minjun@example.com',  2, 6, 3, 2),
    ROW('minjun@example.com',  5, 3, 1, 0),
    ROW('minjun@example.com', 12, 5, 2, 1),
    ROW('minjun@example.com', 20, 2, 1, 1),
    ROW('seoyeon@example.com', 1, 5, 1, 2),
    ROW('seoyeon@example.com', 3, 2, 2, 1),
    ROW('seoyeon@example.com', 9, 4, 0, 1),
    ROW('seoyeon@example.com', 16, 3, 1, 0),
    ROW('jiho@example.com',    4, 3, 1, 1),
    ROW('jiho@example.com',   11, 2, 0, 2),
    ROW('jiho@example.com',   24, 4, 1, 0)
) AS v (email, ago, quiz, review, readn);

INSERT IGNORE INTO learning_days (user_id, day, quiz_count, review_count, read_count)
SELECT user_id, day, quiz_count, review_count, read_count FROM demo_recent_day;

-- ───────────── 복습 계획 (팀 현황 복습 완료율) ─────────────
-- 끝낸 계획(DONE)만 넣는다. 회원·카드당 TODO는 하나뿐이라(#329) 미뤄진 TODO가 쌓이지 않게 한다.

CREATE TEMPORARY TABLE demo_recent_plan (
    user_id    BIGINT NOT NULL,
    concept_id BIGINT NOT NULL,
    plan_date  DATE   NOT NULL
);

INSERT INTO demo_recent_plan (user_id, concept_id, plan_date)
SELECT (SELECT id FROM users WHERE email = v.email),
       (SELECT id FROM concepts WHERE name = v.card AND status = 'PUBLISHED'),
       CURDATE() - INTERVAL v.ago DAY
FROM (VALUES
    ROW('minjun@example.com',  'JWT 기반 인증',                   0),
    ROW('minjun@example.com',  '@Transactional 선언적 트랜잭션',  2),
    ROW('minjun@example.com',  '비밀번호 해싱 (PasswordEncoder)', 12),
    ROW('seoyeon@example.com', 'SecurityFilterChain',             1),
    ROW('seoyeon@example.com', '@Transactional 선언적 트랜잭션',  3),
    ROW('jiho@example.com',    'Pinia 스토어',                    4),
    ROW('jiho@example.com',    '네비게이션 가드 (Vue Router)',    11)
) AS v (email, card, ago);

INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at, done_via, grade, created_at)
SELECT s.user_id, s.concept_id, s.plan_date, 'DONE', 'MANUAL', s.plan_date + INTERVAL 21 HOUR, 'CHECK', 'GOOD',
       s.plan_date - INTERVAL 1 DAY
FROM demo_recent_plan s
WHERE NOT EXISTS (SELECT 1 FROM review_plans r
                  WHERE r.user_id = s.user_id AND r.concept_id = s.concept_id AND r.plan_date = s.plan_date);

DROP TEMPORARY TABLE IF EXISTS demo_recent_day, demo_recent_plan;
