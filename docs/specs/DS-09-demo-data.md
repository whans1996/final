# DS-09 데모 데이터 (시연용 소형 팀 저장소 + 데모 회원·활동)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #284) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | DS-09 (로드맵 트랙 B, 12/01~12/06 계획 → 11/30 완료) |
| 우선순위 | T1 (기획서 7.4b) |
| 영역 오너 | B 김준섭 (카드·소셜·평가 실행) |
| 관련 필수 요구사항 | 시연 (V-5), NF-01 사용성 |
| 의존 spec | P-1a 프로젝트·버전·새 커밋 배지, F-05a·F-05b 분석 요청, F-04 팔로우·피드, F-12 찜, F-11 리뷰, F-17·F-18 게시판·댓글, F-24·F-25 챌린지, F-20a 팀, LP-1 랜딩(카드 절 `sort=POPULAR&size=4`) |
| 관련 이슈 | #283 (AC6 JWT 필터 선별, A) |
| 승인 | 김준섭 2026-11-30 |

## 1. 목적

시연 주인공은 "AI로 팀 프로젝트를 만든 팀"이다 (기획서 1절). 입문 팀원이 다른 팀원이 만든 로그인·JWT 부분을 자기 수준으로 이해하고, 팀원이 새 커밋을 올리면 프로젝트에 "새 커밋이 있어요" 배지가 떠 v2를 분석한다 (P-1a).
지금은 이 이야기에 쓸 저장소와, 빈 DB로는 보여 줄 수 없는 소셜 화면(피드·인기 카드·게시판·챌린지·팀)의 데이터가 없다. DS-09는 두 가지를 만든다 (기획서 7.6, 결정로그 11-26·11-27·11-30).

1. **시연용 소형 팀 저장소** (Spring Boot + Vue, 세 사람이 담당 폴더를 나눠 만든 것처럼 커밋 이력이 있다). 원본은 이 저장소 `data/demo/team-repo/`에 두고, 사람이 공개 GitHub 저장소로 올린다. v2 커밋은 시연 때 push한다.
2. **데모 회원·활동 데이터**: `demo` 프로필에서만 적용되는 반복 마이그레이션. 분석 데이터는 넣지 않는다 (실제 분석은 ST-1 시연 사전 분석에서 한다).

시나리오: 발표자가 `demo` 프로필로 띄운 서버에 입문 팀원 계정 `새싹개발자`로 로그인 → 피드에 팀원 활동, 랜딩·카드 목록에 찜·리뷰가 쌓인 카드, 진행 중인 챌린지, 팀 "스터디메이트"가 보인다 → 공개 GitHub 저장소 주소를 분석(ST-1에 미리 실행) → 백엔드 담당 팀원이 v2 커밋을 push → 프로젝트 화면에 새 커밋 배지 → "최신 커밋 분석".

## 2. 수용 기준 (Acceptance Criteria)

> BE 테스트 이름에 AC 번호를 넣는다: `AC6_데모_프로필이면_시드_회원_8명이_생긴다()`. 저장소 빌더 테스트는 `node:test`로 `AC1 …` 이름을 쓴다.

### 2.1 시연용 소형 팀 저장소

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `data/demo/team-repo/steps/`의 단계 폴더들 | `node data/demo/team-repo/build.mjs --out <빈 폴더>`를 실행하면 | `<폴더>`에 git 저장소가 생기고 기본 브랜치 `main`에 v1 커밋들(단계 `01-`~`0N-`, 6~9개)이 순서대로 쌓인다. 각 커밋의 author·committer 이름·이메일·시각은 단계의 `commit.json` 값이고, 같은 입력이면 **몇 번을 실행해도 커밋 SHA가 같다**. 출력 폴더가 비어 있지 않으면 아무것도 바꾸지 않고 exit 1 |
| AC2 | 같은 빌더로 | `--with-v2`를 붙이면 | v1 뒤에 v2 단계(`v2-`로 시작하는 폴더 1개) 커밋이 하나 더 쌓인다. `--patch <파일>`이면 v1 저장소에 `git am`으로 적용할 수 있는 v2 패치 파일을 만든다 (시연 때 사람이 적용·push) |
| AC3 | v1 트리가 | 만들어지면 | Spring Boot(Java) 백엔드와 Vue 3 프론트엔드로 된 "스터디 모임 모집" 앱이다. 소스 파일 25~45개, 합계 300KB 이하, `README.md`(앱 소개·폴더별 담당자)와 `LICENSE`(MIT, 저작자 "VibeNote Team")가 있다. `.env`·키 파일·실제 비밀값이 없고 JWT 비밀키는 환경변수(`JWT_SECRET`)로 받는다 |
| AC4 | v1 커밋 이력에서 | 작성자별로 바뀐 경로를 보면 | 작성자 3명이 담당 폴더를 나눈다: 백엔드 담당(인증·JWT `backend/.../auth/`, `.../config/`), 백엔드 담당 2(스터디 CRUD `backend/.../study/`), 프론트 담당(`frontend/`). README·빌드 파일을 만든 첫 커밋 말고는 자기 폴더 밖을 바꾸지 않는다. 작성자 이메일은 2.2절 데모 계정의 이메일과 같다 |
| AC5 | v2 커밋은 | 백엔드 담당(인증) 작성자가 | 리프레시 토큰으로 로그인을 유지하는 기능(BE 재발급 API + FE 401 시 재발급)을 넣는다. 메시지 첫 줄은 `feat: 리프레시 토큰으로 로그인 유지`이고, 바뀐 파일은 3~8개다 |
| AC6 | v1 트리를 ZIP으로 만들어 | mock 프로필 로컬 서버에 분석을 요청하면 (수동) | `DONE`이 되고, `FILTERING`에서 버린 파일이 없으며(`dropped_files` 0), 선별(F-26a)된 파일에 JWT 필터와 로그인 화면(Vue)이 들어 있다. 결과를 PR 본문에 적는다. JWT 필터는 선별기 이슈 #283(A, F-26b 흡수 제안)이 해결된 뒤 다시 확인한다 (11-30 결정, 결정로그) |

### 2.2 데모 회원·활동 데이터 (`demo` 프로필)

| ID | Given | When | Then |
|---|---|---|---|
| AC7 | `spring.profiles.active`에 `demo`가 있으면 (예: `local,demo`) | 서버가 기동하면 | Flyway가 `classpath:db/migration`에 더해 `classpath:db/demo`를 적용한다. `demo`가 없으면 데모 행이 하나도 생기지 않는다 (기존 테스트 DB·로컬 DB 그대로) |
| AC8 | 빈 DB에 `demo` 프로필로 | 마이그레이션을 적용하면 | 회원 8명이 생긴다: 모두 `role=USER`·`status=ACTIVE`, 이메일은 `@example.com`, 닉네임은 F-01 규칙(`^[가-힣A-Za-z0-9_]{2,20}$`)을 지킨다. 수준은 BEGINNER 3·JUNIOR 3·SENIOR 2. 시연 주인공 `새싹개발자`(BEGINNER), 팀원 3명(AC4 작성자), 커뮤니티 회원 3명, 운영자 페르소나 1명(챌린지 작성자, USER) |
| AC9 | 데모 회원 누구든 | `POST /api/auth/login`에 문서(`data/demo/README.md`)의 공개 비밀번호를 보내면 | 200과 Access 토큰을 받는다. 비밀번호는 F-01 규칙을 지키고 SQL에는 BCrypt 해시만 있다 |
| AC10 | `demo` 데이터가 적용된 서버에서 | `GET /api/concepts?sort=POPULAR&size=4`를 비회원으로 부르면 | 4장 모두 `wishCount` 1 이상, 리뷰가 있어 `avgRating`이 null이 아니다. 찜·리뷰는 `PUBLISHED` 시드 카드에만 이름으로 연결되고, 참조한 카드 이름이 시드에 없으면 마이그레이션이 실패한다 (조용히 건너뛰지 않는다) |
| AC11 | 시연 주인공으로 로그인해 | 피드(`GET /api/feed`)·게시판·챌린지·팀 API를 부르면 | 피드에 팔로우한 회원의 활동이 5건 이상(찜·리뷰·글·챌린지 참여), 게시판 3종에 글이 각 3개(일부는 시드 카드 첨부)와 댓글 합계 15개 이상, 챌린지 2개(진행 중 1개는 기간이 2026-12-01~2026-12-31로 발표일 12/24를 포함, 끝난 1개), 참여 5건 이상이 보인다. 참여 `progress`는 F-25 집계 규칙으로 다시 계산해도 같은 값이다. 팀 "스터디메이트"(4명: OWNER 1 = 인증 담당, MEMBER 3 = 나머지 작성자 둘과 주인공, 4.2절)가 내 팀 목록에 있다 |
| AC12 | 데모 데이터가 이미 있는 DB에 | 시드 파일이 바뀌어 다시 적용되거나 같은 내용으로 두 번 적용되면 | 행이 중복되지 않는다 (회원은 이메일, 나머지는 자연 키·`NOT EXISTS`로 막는다). 데모 회원이 시연 중 만든 행(분석·퀴즈 풀이·ST-1 사전 분석 등)은 지우거나 바꾸지 않는다 |
| AC13 | 최신 스키마(develop의 모든 `V*`)에서 | `DemoDataTest`가 별도 데이터베이스에 `demo` 위치까지 적용하면 | AC8·AC10·AC11·AC12를 확인하고 통과한다. 뒤 마이그레이션이 데모 SQL을 깨뜨리면 CI에서 실패한다. 다른 통합 테스트가 쓰는 공용 DB에는 데모 행이 없다 |
| AC14 | 데모 데이터와 저장소에 | 실제 개인정보·평가 데이터가 | 없다: 이름·이메일은 가상, eval 분할(`data/datasets.json` `split=eval`) 저장소 코드·라벨을 쓰지 않는다. 시드 카드는 이름으로만 참조한다 |

### 2.3 문서

| ID | Given | When | Then |
|---|---|---|---|
| AC15 | 사람이 | `data/demo/README.md`를 읽으면 | 저장소 빌드 → 공개 GitHub 저장소 만들기·v1 push → `demo` 프로필 기동(로컬·O-1 Compose) → 데모 계정 표(닉네임·이메일·수준·역할, 공개 비밀번호) → 시연 때 v2 적용·push → 실패 시 ZIP v2로 전환하는 순서를 그대로 따라 할 수 있다. `docs/산출물/09-데이터셋.md` DS-09 절과 `data/datasets.json` DS-09 행이 실제 규모·형식·수집 일자로 갱신되어 있다 |

## 3. API 계약

새 API나 바뀌는 API는 없다. `docs/api/openapi.json` 변경 없음.

## 4. DB 변경

- Flyway 버전 마이그레이션: 없음
- 새 반복 마이그레이션: `backend/src/main/resources/db/demo/R__seed_demo_data.sql`
  - 반복 마이그레이션은 설명(description) 순으로 돌므로 `seed_concepts` 뒤에 오게 이름을 `seed_demo_data`로 한다 (빈 DB에서 카드가 먼저 있어야 찜·리뷰를 이름으로 잇는다)
  - 회원: 이메일로 `UPDATE`(닉네임·수준·bio만. 비밀번호·상태는 처음 값을 유지) 뒤 `INSERT ... SELECT ... WHERE NOT EXISTS`(이메일). `ON DUPLICATE KEY UPDATE`는 nickname도 UNIQUE라 닉네임이 겹치는 다른 회원 행을 덮을 수 있어 쓰지 않는다 (11-30 구현)
  - 팔로우·찜·참여·팀 멤버: 복합 PK라 `INSERT IGNORE`
  - 글·댓글·리뷰·챌린지·팀·활동: `INSERT ... SELECT ... WHERE NOT EXISTS (작성자 + 제목/대상 등 자연 키)`. 시연 DB에 적용한 뒤에는 자연 키 열(글 제목·댓글 내용·챌린지 제목·팀 이름)을 바꾸지 않는다 (바꾸면 새 행이 생긴다. SQL 머리 주석·README 3절)
  - id는 고정하지 않고 이메일·카드 이름·글 제목으로 찾는다
  - 사용 테이블: users, follows, activities, concept_wishes, concept_reviews, posts, comments, challenges, challenge_participants, teams, team_members
- 설정: `backend/src/main/resources/application-demo.yml`에 `spring.flyway.locations: classpath:db/migration,classpath:db/demo`

### 4.1 Flyway 주의

`demo` 프로필로 한 번 띄운 DB를 `demo` 없이 띄우면 Flyway validate가 "적용됐지만 로컬에 없는 마이그레이션"으로 실패한다. 시연 DB(O-1)는 늘 `demo`로 띄우고, 개발 로컬 DB에서 써 보려면 별도 데이터베이스를 쓴다 (README에 적는다).

### 4.2 팀

팀 "스터디메이트"는 `teams`·`team_members`(V8)에 넣는다. OWNER는 백엔드 담당(인증), MEMBER는 나머지 두 작성자와 시연 주인공이다. `team_analyses`(분석 공유)·`team_challenges`는 실제 분석이 있어야 하므로 ST-1 사전 분석 때 화면에서 만든다. team은 A 영역이라 T-1(12/03~12/08)이 스키마를 바꾸면 `DemoDataTest`가 실패해 알린다. 구현 PR은 공통 파일(`application-demo.yml`, `db/demo`)을 추가하므로 A를 @멘션한다.

## 5. 프론트엔드

없음 (시연 저장소 안의 Vue 앱은 바이브노트 FE가 아니다).

## 6. LLM

없음. 실제 분석(GMS)은 ST-1 시연 사전 분석에서 사람이 요청할 때 한다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2·AC4·AC5 | `data/demo/team-repo/build.test.mjs` (`node --test "data/demo/team-repo/*.test.mjs"`) | node:test, 임시 폴더에 빌드·git log 검사. CI·hook 대상(`scripts/test/`)이 아니므로 PR 전에 직접 돌리고 결과를 PR 본문에 적는다 |
| AC3 | 같은 파일 (파일 수·크기·LICENSE·README·`.env` 없음·비밀값 패턴) | node:test |
| AC6 | 로컬 mock 프로필 수동 분석 | 수동, PR 본문 |
| AC7 | `DemoDataTest#AC7_…`(demo 위치 적용) + 기존 통합 테스트가 그대로 통과(공용 DB에 데모 행 없음) | Testcontainers |
| AC8·AC10·AC11·AC12·AC13 | `backend/src/test/java/com/vibenote/demo/DemoDataTest` (같은 컨테이너의 별도 데이터베이스에 Flyway를 직접 돌리고, AC10·AC11은 그 DB를 쓰는 MockMvc 컨텍스트 또는 SQL 조회로 확인. AC12는 적용 뒤 같은 SQL을 `ScriptUtils`로 한 번 더 실행하고, 데모 회원이 만든 행을 넣은 뒤 다시 실행해 행 수가 같은지 본다) | Testcontainers MySQL |
| AC9 | `DemoDataTest#AC9_…` (해시를 `PasswordEncoder.matches`로 확인, 로그인 API 한 번) | Testcontainers |
| AC14 | `build.test.mjs`(eval 저장소 이름·라이선스 문구 없음) + 리뷰 | node:test + reviewer |
| AC15 | 문서 리뷰 | reviewer |

## 8. 범위 밖

- 데모 회원의 분석·퀴즈·오답 노트·복습 계획·면접 준비 데이터 (ST-1 시연 사전 분석에서 실제로 만든다)
- 공개 GitHub 저장소 생성·push (사람이 한다. 빌더와 README만 준다)
- 시연 계정 AI 한도 늘리기 (F-28, A)
- Compose·Tunnel 배포 설정 (O-1, A. `demo` 프로필을 켜는 방법만 README에 적는다)
- 알림(NT-1) 시드, 챌린지 이미지 파일
- Playwright E2E 시연 스크립트 (V-3)

## 9. 결정 필요

- 없음 (11-30 결정 4개는 결정로그에 남겼다)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/DS-09-demo-data`
- [x] 시연 저장소 단계 폴더·빌더 (AC1~AC5) + `build.test.mjs` (11-30, 11개 통과, v1·v2 BE 컴파일·기동, FE vite build 확인)
- [x] AC6 mock 분석 수동 확인 (11-30: DONE, 인덱스 38·`dropped_files` 0, 선별 30에 `LoginView.vue` 있음, `JwtAuthenticationFilter`는 빠짐 → #283)
- [x] `application-demo.yml`, `db/demo/R__seed_demo_data.sql` (11-30. 이름·이메일은 NOT NULL 임시 테이블로 id를 풀어 없는 이름이면 실패. 회원은 이메일 기준 UPDATE + `NOT EXISTS` INSERT로, 닉네임이 겹치는 다른 회원을 덮지 않는다)
- [x] AC별 실패 테스트 작성 (red 확인) → green (11-30, `DemoDataTest` 8개 AC7~AC13, `build.test.mjs` AC4 SQL 연결 1개 추가 → 12개)
- [x] `data/demo/README.md`, 09-데이터셋 DS-09, `datasets.json` (11-30)
- [x] reviewer 지적 사항 반영 (11-30: 반드시 수정 없음. 권장 반영 — README 공개 비밀번호·터널 운영과 자연 키 주의, spec 4절 회원 시드 방식, AC14 테스트가 DS-02 하위 eval 저장소 이름까지 검사, AC7 공용 DB 검사를 별도 테스트로 나눠 건너뛸 때 이유를 남김, 빌더가 실패하면 출력 폴더를 남기지 않음, `git am` 안내 통일 → `build.test.mjs` 13개, `DemoDataTest` 9개)
- [x] PR CI 초록, A @멘션 (공통 파일) (11-30 PR #284, Codex ✅ 6f069f7, P2 1건 → #285)
- [x] 상태 DONE (PR #284)
