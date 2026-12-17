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
--   - 끝낸 복습 계획은 넣기 전에 이 스크립트가 전에 넣은 행(아래 표지)을 지운다. 날이 바뀐 뒤 다시 띄울 때마다 쌓이면
--     "12월 복습 10번" 챌린지 달성도가 기동한 날 수만큼 올라 달성·알림이 생기기 때문이다 (NU-2 reviewer).
--     표지: 세 회원 · 아래 카드 · DONE · MANUAL · CHECK · GOOD · created_at = plan_date 전날 0시. learning_days는 기록 수만
--     늘고 다른 효과가 없어 지우지 않는다 (다른 경로로 생긴 행과 구별할 표지가 없다).
--   - 회원은 이메일, 카드는 이름(PUBLISHED)으로 JOIN해 찾는다. 없거나 숨긴 카드면 그 행만 건너뛴다(배포 기동을 막지 않는다).
--     이름 오타는 DemoDataTest NU2_AC7이 행 수로 잡는다.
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
SELECT u.id, CURDATE() - INTERVAL v.ago DAY, v.quiz, v.review, v.readn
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
) AS v (email, ago, quiz, review, readn)
JOIN users u ON u.email = v.email;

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
SELECT u.id, c.id, CURDATE() - INTERVAL v.ago DAY
FROM (VALUES
    ROW('minjun@example.com',  'JWT 기반 인증',                   0),
    ROW('minjun@example.com',  '@Transactional 선언적 트랜잭션',  2),
    ROW('minjun@example.com',  '비밀번호 해싱 (PasswordEncoder)', 12),
    ROW('seoyeon@example.com', 'SecurityFilterChain',             1),
    ROW('seoyeon@example.com', '@Transactional 선언적 트랜잭션',  3),
    ROW('jiho@example.com',    'Pinia 스토어',                    4),
    ROW('jiho@example.com',    '네비게이션 가드 (Vue Router)',    11)
) AS v (email, card, ago)
JOIN users u ON u.email = v.email
JOIN concepts c ON c.name = v.card AND c.status = 'PUBLISHED';

-- 전에 이 스크립트가 넣은 끝낸 계획을 지운다 (위 표지)
DELETE r FROM review_plans r
JOIN users u ON u.id = r.user_id
JOIN concepts c ON c.id = r.concept_id
WHERE u.email IN ('minjun@example.com', 'seoyeon@example.com', 'jiho@example.com')
  AND c.name IN ('JWT 기반 인증', '@Transactional 선언적 트랜잭션', '비밀번호 해싱 (PasswordEncoder)',
                 'SecurityFilterChain', 'Pinia 스토어', '네비게이션 가드 (Vue Router)')
  AND r.status = 'DONE' AND r.reason = 'MANUAL' AND r.done_via = 'CHECK' AND r.grade = 'GOOD'
  AND r.created_at = TIMESTAMP(r.plan_date - INTERVAL 1 DAY);

INSERT INTO review_plans (user_id, concept_id, plan_date, status, reason, done_at, done_via, grade, created_at)
SELECT s.user_id, s.concept_id, s.plan_date, 'DONE', 'MANUAL', LEAST(NOW(), s.plan_date + INTERVAL 21 HOUR), 'CHECK',
       'GOOD', TIMESTAMP(s.plan_date - INTERVAL 1 DAY)
FROM demo_recent_plan s
WHERE NOT EXISTS (SELECT 1 FROM review_plans r
                  WHERE r.user_id = s.user_id AND r.concept_id = s.concept_id AND r.plan_date = s.plan_date);

DROP TEMPORARY TABLE IF EXISTS demo_recent_day, demo_recent_plan;
