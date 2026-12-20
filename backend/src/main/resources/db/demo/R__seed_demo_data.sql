-- DS-09 데모 회원·활동 데이터 (docs/specs/DS-09-demo-data.md 2.2·4절). demo 프로필에서만 적용된다
-- (application-demo.yml이 Flyway 위치에 classpath:db/demo를 더한다). 반복 마이그레이션이라 내용이 바뀌면 다시 적용된다.
-- 설명 순으로 R__seed_concepts 뒤에 돌아, 찜·리뷰·게시글 첨부는 시드 카드를 이름으로 잇는다.
--
-- 규칙
--   - 가상 인물·@example.com 이메일만 쓴다. 평가(eval) 데이터는 쓰지 않는다 (AC14).
--   - 비밀번호는 BCrypt 해시만 둔다. 공개 비밀번호는 data/demo/README.md에 있다 (AC9).
--   - id는 고정하지 않는다. 회원은 이메일, 카드는 이름, 글은 작성자 + 제목, 챌린지는 작성자 + 제목, 팀은 팀장 + 이름으로 찾는다.
--   - 이름·이메일을 id로 바꿀 때는 NOT NULL 임시 테이블에 먼저 담는다. 참조한 이름이 없으면(오타, 카드 이름 변경·숨김)
--     NULL이 들어가 적용이 실패한다 (AC10, 조용히 건너뛰지 않는다. MySQL 기본 strict 모드 기준).
--   - 다시 적용해도 중복되지 않고(AC12), 이미 있는 행은 바꾸지 않는다. 회원만 닉네임·수준·소개를 파일 값으로 맞춘다
--     (비밀번호·상태는 처음 값 유지). 데모 회원이 시연 중 만든 행(분석·퀴즈 풀이·글 등)은 지우거나 바꾸지 않는다.
--   - 글 제목·댓글 내용·챌린지 제목·팀 이름은 "이미 있는 행인가"를 가리는 자연 키다. 시연 DB에 적용한 뒤에는 바꾸지 않는다
--     (바꾸면 옛 행이 남고 새 행이 하나 더 생긴다. 바꿔야 하면 DB를 새로 만든다). 리뷰는 카드 + 회원이 키다.
--   - MySQL은 한 문장에서 같은 임시 테이블을 두 번 열 수 없다. 임시 테이블은 문장마다 한 번만 쓴다.
--   - 챌린지 참여 progress는 0이다. 데모 데이터에는 복습·퀴즈·분석이 없어 F-25 집계 결과도 0이다.

DROP TEMPORARY TABLE IF EXISTS demo_user, demo_follow, demo_wish, demo_review, demo_post, demo_comment,
    demo_challenge, demo_participant, demo_team_member;

-- ───────────── 회원 8명 (BEGINNER 3 · JUNIOR 3 · SENIOR 2) ─────────────
-- 민준·서연·지호는 시연 저장소(data/demo/team-repo)의 커밋 작성자와 같은 이메일이다 (AC4).

CREATE TEMPORARY TABLE demo_user (
    email     VARCHAR(255) NOT NULL PRIMARY KEY,
    nickname  VARCHAR(30)  NOT NULL,
    level     ENUM('BEGINNER','JUNIOR','SENIOR') NOT NULL,
    bio       VARCHAR(300) NOT NULL,
    joined_at DATETIME     NOT NULL
);

INSERT INTO demo_user (email, nickname, level, bio, joined_at) VALUES
    ('sprout@example.com',      '새싹개발자',   'BEGINNER', 'AI와 팀 프로젝트를 만드는 중인 입문 개발자. 팀원이 만든 로그인 코드를 이해하는 게 목표예요.', '2026-11-02 09:00:00'),
    ('minjun@example.com',      '민준_백엔드',  'SENIOR',   '스터디메이트 백엔드 담당. 인증·JWT와 설정을 맡고 있어요.', '2026-11-01 10:00:00'),
    ('seoyeon@example.com',     '서연_스터디',  'JUNIOR',   '스터디메이트 백엔드 담당 2. 스터디 모집 CRUD를 만들었어요.', '2026-11-01 11:00:00'),
    ('jiho@example.com',        '지호_프론트',  'JUNIOR',   '스터디메이트 프론트 담당. Vue 3와 Pinia로 화면을 만들어요.', '2026-11-01 12:00:00'),
    ('bear@example.com',        '코딩하는곰',   'BEGINNER', '비전공 개발 입문 3개월 차. 매일 카드 한 장씩 읽어요.', '2026-11-05 20:00:00'),
    ('vuekid@example.com',      '뷰린이',       'BEGINNER', 'Vue로 첫 사이드 프로젝트를 만드는 중이에요.', '2026-11-06 21:00:00'),
    ('springlover@example.com', '스프링러버',   'JUNIOR',   '주니어 백엔드 개발자. 트랜잭션과 테스트에 관심이 많아요.', '2026-11-07 19:00:00'),
    ('challenge@example.com',   '챌린지매니저', 'SENIOR',   '왜이코드 학습 챌린지를 여는 운영자 계정이에요.', '2026-11-01 09:00:00');

UPDATE users u
JOIN demo_user s ON s.email = u.email
SET u.nickname = s.nickname, u.level = s.level, u.bio = s.bio;

-- 공개 비밀번호의 BCrypt 해시 (strength 10)
INSERT INTO users (email, password_hash, nickname, bio, level, role, status, created_at, updated_at)
SELECT s.email, '$2a$10$0MS//yNTA6ZKU8awNiGfueTPKwv3yGRQ5.gk5g3GPPwe9eKCTY6q.', s.nickname, s.bio, s.level,
       'USER', 'ACTIVE', s.joined_at, s.joined_at
FROM demo_user s
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.email = s.email);

-- ───────────── 팔로우 ─────────────
-- 주인공은 팀원 3명과 스프링러버를 팔로우한다 (피드에 이들의 활동이 보인다).

CREATE TEMPORARY TABLE demo_follow (
    follower_id  BIGINT   NOT NULL,
    following_id BIGINT   NOT NULL,
    created_at   DATETIME NOT NULL
);

INSERT INTO demo_follow (follower_id, following_id, created_at)
SELECT (SELECT id FROM users WHERE email = v.follower),
       (SELECT id FROM users WHERE email = v.following),
       v.created_at
FROM (VALUES
    ROW('sprout@example.com',      'minjun@example.com',      '2026-11-03 09:10:00'),
    ROW('sprout@example.com',      'seoyeon@example.com',     '2026-11-03 09:11:00'),
    ROW('sprout@example.com',      'jiho@example.com',        '2026-11-03 09:12:00'),
    ROW('sprout@example.com',      'springlover@example.com', '2026-11-12 22:00:00'),
    ROW('minjun@example.com',      'seoyeon@example.com',     '2026-11-02 10:00:00'),
    ROW('minjun@example.com',      'jiho@example.com',        '2026-11-02 10:01:00'),
    ROW('minjun@example.com',      'sprout@example.com',      '2026-11-03 10:00:00'),
    ROW('seoyeon@example.com',     'minjun@example.com',      '2026-11-02 11:00:00'),
    ROW('seoyeon@example.com',     'jiho@example.com',        '2026-11-02 11:01:00'),
    ROW('seoyeon@example.com',     'sprout@example.com',      '2026-11-03 11:00:00'),
    ROW('jiho@example.com',        'minjun@example.com',      '2026-11-02 12:00:00'),
    ROW('jiho@example.com',        'seoyeon@example.com',     '2026-11-02 12:01:00'),
    ROW('bear@example.com',        'sprout@example.com',      '2026-11-10 20:00:00'),
    ROW('bear@example.com',        'minjun@example.com',      '2026-11-10 20:01:00'),
    ROW('vuekid@example.com',      'jiho@example.com',        '2026-11-11 21:00:00'),
    ROW('springlover@example.com', 'minjun@example.com',      '2026-11-12 19:00:00')
) AS v (follower, following, created_at);

INSERT IGNORE INTO follows (follower_id, following_id, created_at)
SELECT follower_id, following_id, created_at FROM demo_follow;

-- ───────────── 찜 ─────────────
-- 인기순(찜 수 → 평점) 상위 카드가 모두 찜·리뷰를 갖도록, 찜한 카드에는 모두 리뷰가 있다 (AC10).

CREATE TEMPORARY TABLE demo_wish (
    user_id    BIGINT   NOT NULL,
    concept_id BIGINT   NOT NULL,
    created_at DATETIME NOT NULL
);

INSERT INTO demo_wish (user_id, concept_id, created_at)
SELECT (SELECT id FROM users WHERE email = v.email),
       (SELECT id FROM concepts WHERE name = v.card AND status = 'PUBLISHED'),
       v.created_at
FROM (VALUES
    ROW('sprout@example.com',      'JWT 기반 인증',                   '2026-11-24 21:00:00'),
    ROW('sprout@example.com',      'SecurityFilterChain',             '2026-11-24 21:05:00'),
    ROW('sprout@example.com',      'Pinia 스토어',                    '2026-11-25 20:30:00'),
    ROW('minjun@example.com',      'JWT 기반 인증',                   '2026-11-20 10:00:00'),
    ROW('minjun@example.com',      '비밀번호 해싱 (PasswordEncoder)', '2026-11-20 10:05:00'),
    ROW('minjun@example.com',      '@Transactional 선언적 트랜잭션',  '2026-11-21 14:00:00'),
    ROW('seoyeon@example.com',     'JWT 기반 인증',                   '2026-11-22 13:00:00'),
    ROW('seoyeon@example.com',     '@Transactional 선언적 트랜잭션',  '2026-11-22 13:10:00'),
    ROW('seoyeon@example.com',     'SecurityFilterChain',             '2026-11-26 15:00:00'),
    ROW('jiho@example.com',        'Pinia 스토어',                    '2026-11-23 16:00:00'),
    ROW('jiho@example.com',        '네비게이션 가드 (Vue Router)',    '2026-11-23 16:10:00'),
    ROW('jiho@example.com',        'JWT 기반 인증',                   '2026-11-27 11:00:00'),
    ROW('bear@example.com',        'JWT 기반 인증',                   '2026-11-25 22:00:00'),
    ROW('bear@example.com',        '비밀번호 해싱 (PasswordEncoder)', '2026-11-25 22:10:00'),
    ROW('vuekid@example.com',      'Pinia 스토어',                    '2026-11-26 21:00:00'),
    ROW('vuekid@example.com',      '네비게이션 가드 (Vue Router)',    '2026-11-26 21:10:00'),
    ROW('springlover@example.com', '@Transactional 선언적 트랜잭션',  '2026-11-27 19:00:00'),
    ROW('springlover@example.com', 'SecurityFilterChain',             '2026-11-27 19:10:00'),
    ROW('springlover@example.com', 'CORS',                            '2026-11-28 20:00:00'),
    ROW('jiho@example.com',        'CORS',                            '2026-11-28 10:00:00')
) AS v (email, card, created_at);

INSERT IGNORE INTO concept_wishes (user_id, concept_id, created_at)
SELECT user_id, concept_id, created_at FROM demo_wish;

INSERT INTO activities (user_id, type, target_id, created_at)
SELECT s.user_id, 'WISH', s.concept_id, s.created_at
FROM demo_wish s
WHERE NOT EXISTS (SELECT 1 FROM activities a
                  WHERE a.user_id = s.user_id AND a.type = 'WISH' AND a.target_id = s.concept_id);

-- ───────────── 리뷰 ─────────────

CREATE TEMPORARY TABLE demo_review (
    user_id    BIGINT        NOT NULL,
    concept_id BIGINT        NOT NULL,
    rating     TINYINT       NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at DATETIME      NOT NULL
);

INSERT INTO demo_review (user_id, concept_id, rating, content, created_at)
SELECT (SELECT id FROM users WHERE email = v.email),
       (SELECT id FROM concepts WHERE name = v.card AND status = 'PUBLISHED'),
       v.rating, v.content, v.created_at
FROM (VALUES
    ROW('sprout@example.com',      'JWT 기반 인증', 5,
        '팀원이 만든 로그인 코드에서 토큰을 어디서 꺼내는지 몰랐는데, 필터에서 헤더를 읽는 흐름이 그림처럼 이해됐어요.', '2026-11-24 21:30:00'),
    ROW('minjun@example.com',      'JWT 기반 인증', 4,
        '서명 검증과 만료 처리를 왜 서버가 해야 하는지 팀원에게 설명할 때 이 카드를 보여 줬어요.', '2026-11-20 10:30:00'),
    ROW('bear@example.com',        'JWT 기반 인증', 5,
        '세션과 비교한 표가 있어서 처음 봐도 차이가 보였어요.', '2026-11-25 22:30:00'),
    ROW('seoyeon@example.com',     'SecurityFilterChain', 4,
        'permitAll 순서 때문에 401이 나던 문제를 이 카드 보고 찾았어요.', '2026-11-26 15:30:00'),
    ROW('springlover@example.com', 'SecurityFilterChain', 5,
        '필터 순서를 직접 출력해 보라는 팁이 실무에서도 바로 쓸 만해요.', '2026-11-27 19:30:00'),
    ROW('jiho@example.com',        'Pinia 스토어', 5,
        '로그인 상태를 스토어 하나에 모으니 화면마다 토큰을 다루지 않아도 됐어요.', '2026-11-23 16:30:00'),
    ROW('vuekid@example.com',      'Pinia 스토어', 4,
        'storeToRefs를 왜 써야 하는지 예제로 이해했어요.', '2026-11-26 21:30:00'),
    ROW('jiho@example.com',        '네비게이션 가드 (Vue Router)', 4,
        '로그인 안 한 사용자를 로그인 화면으로 보내는 코드를 이 카드대로 고쳤어요.', '2026-11-23 16:40:00'),
    ROW('minjun@example.com',      '비밀번호 해싱 (PasswordEncoder)', 5,
        '해시와 암호화의 차이를 입문 팀원에게 설명하기 좋은 카드예요.', '2026-11-20 10:40:00'),
    ROW('seoyeon@example.com',     '@Transactional 선언적 트랜잭션', 4,
        '스터디 참여 인원 갱신을 한 트랜잭션으로 묶어야 하는 이유를 정리할 수 있었어요.', '2026-11-22 13:30:00'),
    ROW('springlover@example.com', '@Transactional 선언적 트랜잭션', 5,
        '같은 클래스 안에서 부르면 프록시를 안 거친다는 부분이 특히 유용했어요.', '2026-11-27 19:40:00'),
    ROW('springlover@example.com', 'CORS', 4,
        '프론트 dev 서버에서만 막히던 이유가 Origin 차이라는 걸 알았어요.', '2026-11-28 20:30:00')
) AS v (email, card, rating, content, created_at);

INSERT INTO concept_reviews (concept_id, user_id, rating, content, created_at, updated_at)
SELECT s.concept_id, s.user_id, s.rating, s.content, s.created_at, s.created_at
FROM demo_review s
WHERE NOT EXISTS (SELECT 1 FROM concept_reviews r
                  WHERE r.concept_id = s.concept_id AND r.user_id = s.user_id);

-- 리뷰 활동의 대상은 리뷰 id다 (FeedMapper)
INSERT INTO activities (user_id, type, target_id, created_at)
SELECT r.user_id, 'REVIEW', r.id, s.created_at
FROM demo_review s
JOIN concept_reviews r ON r.concept_id = s.concept_id AND r.user_id = s.user_id
WHERE NOT EXISTS (SELECT 1 FROM activities a
                  WHERE a.user_id = r.user_id AND a.type = 'REVIEW' AND a.target_id = r.id);

-- 찜 수·평점(반정규화)을 실제 행으로 다시 센다. 서비스(ConceptWishMapper·ConceptReviewMapper)와 같은 식이다
UPDATE concepts c
SET c.wish_count = (SELECT COUNT(*) FROM concept_wishes w WHERE w.concept_id = c.id),
    c.updated_at = c.updated_at
WHERE c.id IN (SELECT concept_id FROM demo_wish);

UPDATE concepts c
SET c.avg_rating = COALESCE((SELECT ROUND(AVG(r.rating), 1) FROM concept_reviews r WHERE r.concept_id = c.id), 0.0),
    c.updated_at = c.updated_at
WHERE c.id IN (SELECT concept_id FROM demo_review);

-- ───────────── 게시판 3종 × 글 3개, 댓글 ─────────────
-- 첨부 카드(card)는 있으면 PUBLISHED 시드 카드여야 한다. 없는 이름이면 CHECK로 실패한다.

CREATE TEMPORARY TABLE demo_post (
    slot       VARCHAR(20)  NOT NULL PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    board_type ENUM('QNA','REVIEW','FREE') NOT NULL,
    title      VARCHAR(200) NOT NULL,
    content    TEXT         NOT NULL,
    card       VARCHAR(100) NULL,
    concept_id BIGINT       NULL,
    created_at DATETIME     NOT NULL,
    post_id    BIGINT       NULL,
    CHECK (card IS NULL OR concept_id IS NOT NULL)
);

INSERT INTO demo_post (slot, user_id, board_type, title, content, card, concept_id, created_at)
SELECT v.slot, (SELECT id FROM users WHERE email = v.email), v.board_type, v.title, v.content, v.card,
       (SELECT id FROM concepts WHERE name = v.card AND status = 'PUBLISHED'), v.created_at
FROM (VALUES
    ROW('qna-jwt', 'sprout@example.com', 'QNA', 'JWT 필터는 컨트롤러보다 먼저 도나요?',
        '팀 프로젝트에서 로그인 부분을 다른 팀원이 만들었는데, 요청이 들어오면 JwtAuthenticationFilter가 언제 실행되는지 궁금해요. 카드를 읽어 봤는데 실제 순서를 확인하는 방법이 있을까요?',
        'JWT 기반 인증', '2026-11-25 21:00:00'),
    ROW('qna-cors', 'vuekid@example.com', 'QNA', 'Vite dev 서버에서만 CORS 에러가 나요',
        '배포하면 괜찮은데 로컬에서 5173 포트로 띄우면 API 호출이 막혀요. 프록시 설정과 서버 CORS 설정 중 무엇을 고쳐야 하나요?',
        'CORS', '2026-11-27 22:00:00'),
    ROW('qna-n1', 'springlover@example.com', 'QNA', '스터디 목록에서 참여자 수를 셀 때 쿼리가 너무 많이 나가요',
        '목록 20개를 불러오면 참여자 수 조회가 20번 더 나갑니다. MyBatis에서 한 번에 가져오려면 어떻게 하나요?',
        'N+1 쿼리 문제', '2026-11-28 19:30:00'),
    ROW('review-team', 'minjun@example.com', 'REVIEW', '스터디메이트 v1을 만들고 나서',
        '세 명이 폴더를 나눠 AI와 함께 만들었더니 빠르긴 했지만, 서로의 코드를 설명하지 못하는 순간이 많았어요. 왜이코드로 인증 부분을 수준별로 다시 읽고 팀원에게 설명할 수 있게 됐습니다.',
        NULL, '2026-11-26 10:00:00'),
    ROW('review-pinia', 'jiho@example.com', 'REVIEW', 'Pinia로 로그인 상태 관리하기 후기',
        '토큰을 localStorage와 스토어에 같이 두다가 꼬였는데, 스토어 하나로 모으고 나니 화면 코드가 훨씬 짧아졌어요.',
        'Pinia 스토어', '2026-11-27 12:00:00'),
    ROW('review-quiz', 'bear@example.com', 'REVIEW', '카드 읽고 퀴즈 풀기 2주 해 본 후기',
        '매일 카드 한 장 읽고 퀴즈를 풀었더니 면접 준비 때 설명할 거리가 생겼어요. 틀린 문제는 복습 계획에 들어가서 좋았어요.',
        NULL, '2026-11-28 22:00:00'),
    ROW('free-hello', 'sprout@example.com', 'FREE', '입문 개발자 새싹입니다',
        '팀 프로젝트로 스터디 모집 앱을 만들고 있어요. 저는 아직 입문이라 팀원 코드를 따라가는 게 목표입니다. 잘 부탁드려요!',
        NULL, '2026-11-03 09:30:00'),
    ROW('free-study', 'seoyeon@example.com', 'FREE', '12월 스프링 트랜잭션 같이 공부하실 분',
        '12월 리뷰 챌린지에 맞춰 트랜잭션 카드를 하루 한 장씩 읽으려고 해요. 같이 하실 분 댓글 남겨 주세요.',
        '@Transactional 선언적 트랜잭션', '2026-11-28 13:00:00'),
    ROW('free-tip', 'challenge@example.com', 'FREE', '12월 학습 챌린지가 열렸어요',
        '12월 한 달 동안 복습 10번에 도전하는 챌린지를 열었어요. 챌린지 화면에서 참여하면 달성도가 자동으로 쌓입니다.',
        NULL, '2026-11-29 09:00:00')
) AS v (slot, email, board_type, title, content, card, created_at);

INSERT INTO posts (user_id, board_type, title, content, concept_id, created_at, updated_at)
SELECT s.user_id, s.board_type, s.title, s.content, s.concept_id, s.created_at, s.created_at
FROM demo_post s
WHERE NOT EXISTS (SELECT 1 FROM posts p WHERE p.user_id = s.user_id AND p.title = s.title);

UPDATE demo_post s
JOIN posts p ON p.user_id = s.user_id AND p.title = s.title
SET s.post_id = p.id;

INSERT INTO activities (user_id, type, target_id, created_at)
SELECT s.user_id, 'POST', s.post_id, s.created_at
FROM demo_post s
WHERE NOT EXISTS (SELECT 1 FROM activities a
                  WHERE a.user_id = s.user_id AND a.type = 'POST' AND a.target_id = s.post_id);

CREATE TEMPORARY TABLE demo_comment (
    post_id    BIGINT        NOT NULL,
    user_id    BIGINT        NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at DATETIME      NOT NULL
);

INSERT INTO demo_comment (post_id, user_id, content, created_at)
SELECT (SELECT post_id FROM demo_post WHERE slot = v.slot),
       (SELECT id FROM users WHERE email = v.email),
       v.content, v.created_at
FROM (VALUES
    ROW('qna-jwt',      'minjun@example.com',      '네, 시큐리티 필터 체인이 디스패처 서블릿보다 앞이라 컨트롤러 전에 돌아요. 필터에 로그를 찍어 보면 바로 보여요.', '2026-11-25 21:20:00'),
    ROW('qna-jwt',      'springlover@example.com', '디버그 로그 레벨을 org.springframework.security로 올리면 필터 순서가 다 찍혀요.', '2026-11-25 22:00:00'),
    ROW('qna-jwt',      'sprout@example.com',      '둘 다 해 보니 순서가 보이네요. 감사합니다!', '2026-11-25 22:30:00'),
    ROW('qna-cors',     'jiho@example.com',        '로컬은 vite.config의 proxy로 /api를 8080에 넘기면 브라우저 입장에서 같은 출처라 막히지 않아요.', '2026-11-27 22:20:00'),
    ROW('qna-cors',     'springlover@example.com', '배포 환경까지 생각하면 서버 CORS 허용 출처도 환경변수로 빼 두는 게 좋아요.', '2026-11-27 23:00:00'),
    ROW('qna-n1',       'seoyeon@example.com',     '저도 같은 문제였는데 GROUP BY로 참여자 수를 한 번에 세는 서브쿼리로 바꿨어요.', '2026-11-28 20:00:00'),
    ROW('qna-n1',       'minjun@example.com',      'resultMap의 collection으로 한 번에 받는 방법도 있어요. 카드 예제가 그 방식이에요.', '2026-11-28 20:30:00'),
    ROW('review-team',  'seoyeon@example.com',     '저도 인증 부분은 민준 님 설명 듣고서야 이해했어요.', '2026-11-26 10:30:00'),
    ROW('review-team',  'jiho@example.com',        '프론트에서 401 처리할 때 이 흐름을 알고 나니 편했어요.', '2026-11-26 11:00:00'),
    ROW('review-team',  'sprout@example.com',      '저도 v2 리프레시 토큰은 제 수준으로 분석해 보려고요!', '2026-11-26 21:00:00'),
    ROW('review-pinia', 'vuekid@example.com',      '저도 토큰을 두 군데 두다가 꼬였는데 참고할게요.', '2026-11-27 21:30:00'),
    ROW('review-quiz',  'sprout@example.com',      '저도 퀴즈부터 시작해 볼게요.', '2026-11-28 22:30:00'),
    ROW('free-hello',   'minjun@example.com',      '환영해요! 모르는 부분은 언제든 물어보세요.', '2026-11-03 10:00:00'),
    ROW('free-hello',   'bear@example.com',        '저도 입문이에요. 같이 열심히 해요.', '2026-11-10 20:10:00'),
    ROW('free-study',   'springlover@example.com', '저 참여할게요. 전파 속성 카드부터 같이 봐요.', '2026-11-28 19:50:00'),
    ROW('free-study',   'sprout@example.com',      '입문이지만 같이 해도 될까요?', '2026-11-28 21:00:00'),
    ROW('free-tip',     'bear@example.com',        '바로 참여했어요!', '2026-11-29 10:00:00'),
    ROW('free-tip',     'sprout@example.com',      '발표 전에 꼭 달성해 볼게요.', '2026-11-29 12:00:00')
) AS v (slot, email, content, created_at);

INSERT INTO comments (post_id, user_id, content, created_at, updated_at)
SELECT s.post_id, s.user_id, s.content, s.created_at, s.created_at
FROM demo_comment s
WHERE NOT EXISTS (SELECT 1 FROM comments c
                  WHERE c.post_id = s.post_id AND c.user_id = s.user_id AND c.content = s.content);

-- ───────────── 챌린지 2개 (끝난 11월 1개, 발표일 12/24를 포함하는 12월 1개), 참여 ─────────────

CREATE TEMPORARY TABLE demo_challenge (
    slot         VARCHAR(20)  NOT NULL PRIMARY KEY,
    title        VARCHAR(100) NOT NULL,
    description  TEXT         NOT NULL,
    start_date   DATE         NOT NULL,
    end_date     DATE         NOT NULL,
    goal_type    ENUM('REVIEW_COUNT','QUIZ_COUNT','ANALYSIS_COUNT') NOT NULL,
    goal_value   INT          NOT NULL,
    created_by   BIGINT       NOT NULL,
    created_at   DATETIME     NOT NULL,
    challenge_id BIGINT       NULL
);

INSERT INTO demo_challenge (slot, title, description, start_date, end_date, goal_type, goal_value, created_by, created_at)
SELECT v.slot, v.title, v.description, v.start_date, v.end_date, v.goal_type, v.goal_value,
       (SELECT id FROM users WHERE email = 'challenge@example.com'), v.created_at
FROM (VALUES
    ROW('nov-quiz', '11월 퀴즈 5일 챌린지',
        '11월 셋째 주까지 서로 다른 날 퀴즈를 5번 풀어 보세요. 같은 퀴즈를 같은 날 여러 번 풀면 한 번으로 셉니다.',
        DATE '2026-11-03', DATE '2026-11-23', 'QUIZ_COUNT', 5, '2026-11-01 09:30:00'),
    ROW('dec-review', '12월 복습 10번 챌린지',
        '12월 한 달 동안 복습 계획을 10번 완료해 보세요. 발표 전까지 내 프로젝트 개념을 다시 다지는 챌린지예요.',
        DATE '2026-12-01', DATE '2026-12-31', 'REVIEW_COUNT', 10, '2026-11-29 08:30:00')
) AS v (slot, title, description, start_date, end_date, goal_type, goal_value, created_at);

INSERT INTO challenges (title, description, start_date, end_date, goal_type, goal_value, created_by, created_at, updated_at)
SELECT s.title, s.description, s.start_date, s.end_date, s.goal_type, s.goal_value, s.created_by, s.created_at, s.created_at
FROM demo_challenge s
WHERE NOT EXISTS (SELECT 1 FROM challenges c WHERE c.created_by = s.created_by AND c.title = s.title);

UPDATE demo_challenge s
JOIN challenges c ON c.created_by = s.created_by AND c.title = s.title
SET s.challenge_id = c.id;

CREATE TEMPORARY TABLE demo_participant (
    challenge_id BIGINT   NOT NULL,
    user_id      BIGINT   NOT NULL,
    joined_at    DATETIME NOT NULL
);

INSERT INTO demo_participant (challenge_id, user_id, joined_at)
SELECT (SELECT challenge_id FROM demo_challenge WHERE slot = v.slot),
       (SELECT id FROM users WHERE email = v.email),
       v.joined_at
FROM (VALUES
    ROW('nov-quiz',   'bear@example.com',        '2026-11-05 20:30:00'),
    ROW('nov-quiz',   'seoyeon@example.com',     '2026-11-06 12:00:00'),
    ROW('nov-quiz',   'sprout@example.com',      '2026-11-07 21:00:00'),
    ROW('dec-review', 'seoyeon@example.com',     '2026-11-29 09:30:00'),
    ROW('dec-review', 'springlover@example.com', '2026-11-29 10:00:00'),
    ROW('dec-review', 'minjun@example.com',      '2026-11-29 10:30:00'),
    ROW('dec-review', 'bear@example.com',        '2026-11-29 11:00:00')
) AS v (slot, email, joined_at);

INSERT IGNORE INTO challenge_participants (challenge_id, user_id, progress, joined_at)
SELECT challenge_id, user_id, 0, joined_at FROM demo_participant;

INSERT INTO activities (user_id, type, target_id, created_at)
SELECT s.user_id, 'CHALLENGE_JOIN', s.challenge_id, s.joined_at
FROM demo_participant s
WHERE NOT EXISTS (SELECT 1 FROM activities a
                  WHERE a.user_id = s.user_id AND a.type = 'CHALLENGE_JOIN' AND a.target_id = s.challenge_id);

-- ───────────── 팀 "스터디메이트" (OWNER 인증 담당 + MEMBER 3, 스펙 4.2절) ─────────────
-- 초대 코드는 InviteCodeGenerator 문자 집합(I·O·0·1 제외) 안의 고정값이다. 분석 공유·팀 챌린지는 ST-1에서 화면으로 만든다.

INSERT INTO teams (name, description, owner_id, invite_code, created_at, updated_at)
SELECT '스터디메이트', '스터디 모임 모집 앱을 만드는 팀. 서로의 코드를 설명할 수 있을 때까지 같이 공부해요.',
       (SELECT id FROM users WHERE email = 'minjun@example.com'), 'STUDYM8T',
       '2026-11-02 10:30:00', '2026-11-02 10:30:00'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teams t JOIN users u ON u.id = t.owner_id
                  WHERE t.name = '스터디메이트' AND u.email = 'minjun@example.com');

-- UX-7 AC30: 소개의 "3인 팀"이 실제 멤버 수(4명 이상)와 맞지 않았다 → 인원 수를 빼고, 이미 만든 팀의 소개도 고친다
UPDATE teams t JOIN users u ON u.id = t.owner_id
SET t.description = '스터디 모임 모집 앱을 만드는 팀. 서로의 코드를 설명할 수 있을 때까지 같이 공부해요.'
WHERE t.name = '스터디메이트' AND u.email = 'minjun@example.com' AND t.description LIKE '%3인 팀%';

CREATE TEMPORARY TABLE demo_team_member (
    team_id   BIGINT   NOT NULL,
    user_id   BIGINT   NOT NULL,
    role      ENUM('OWNER','MEMBER') NOT NULL,
    joined_at DATETIME NOT NULL
);

INSERT INTO demo_team_member (team_id, user_id, role, joined_at)
SELECT (SELECT t.id FROM teams t JOIN users o ON o.id = t.owner_id
        WHERE t.name = '스터디메이트' AND o.email = 'minjun@example.com'),
       (SELECT id FROM users WHERE email = v.email),
       v.role, v.joined_at
FROM (VALUES
    ROW('minjun@example.com',  'OWNER',  '2026-11-02 10:30:00'),
    ROW('seoyeon@example.com', 'MEMBER', '2026-11-02 11:10:00'),
    ROW('jiho@example.com',    'MEMBER', '2026-11-02 12:10:00'),
    ROW('sprout@example.com',  'MEMBER', '2026-11-03 09:20:00')
) AS v (email, role, joined_at);

INSERT IGNORE INTO team_members (team_id, user_id, role, joined_at)
SELECT team_id, user_id, role, joined_at FROM demo_team_member;

-- WP-1 T1: 데모 팀원(가상 계정)은 시연 장면 6을 위해 퀴즈 결과를 자세히 공개한다 (기본은 SUMMARY)
UPDATE team_members m
JOIN demo_team_member d ON d.team_id = m.team_id AND d.user_id = m.user_id
SET m.share_level = 'DETAIL';

-- WP-8 AC20: 장면 6 팀 화면의 직무 분포가 비지 않게 팀원 희망 직무를 넣는다 (세 직무). 주인공은 비워 두어 시연에서 직접 고른다
UPDATE users u
JOIN (VALUES
    ROW('minjun@example.com',  'SECURITY'),
    ROW('seoyeon@example.com', 'DB'),
    ROW('jiho@example.com',    'UI_UX')
) AS v (email, job) ON v.email = u.email
SET u.desired_job = v.job;

DROP TEMPORARY TABLE IF EXISTS demo_user, demo_follow, demo_wish, demo_review, demo_post, demo_comment,
    demo_challenge, demo_participant, demo_team_member;
