# DS-09 데모 데이터 — 시연 따라 하기

발표 시연용 데이터 두 가지를 준비하는 순서다 (spec `docs/specs/DS-09-demo-data.md`, 데이터셋 `docs/산출물/09-데이터셋.md` DS-09).

1. **시연용 소형 팀 저장소** `team-repo/`: "스터디메이트"(스터디 모임 모집 앱, Spring Boot + Vue 3)를 세 사람이 폴더를 나눠 만든 커밋 이력. 빌더가 같은 SHA로 다시 만든다.
2. **데모 회원·활동 데이터** `backend/src/main/resources/db/demo/R__seed_demo_data.sql`: `demo` 프로필에서만 적용되는 반복 마이그레이션 (회원 8명, 팔로우·찜·리뷰·게시판·챌린지·팀).

시나리오: 입문 팀원 `새싹개발자`로 로그인 → 피드·인기 카드·게시판·챌린지·팀 "스터디메이트"가 채워져 있다 → 미리 분석해 둔 저장소 프로젝트(v1)를 연다 → 백엔드 담당이 v2 커밋(리프레시 토큰)을 push → 프로젝트 화면에 "새 커밋이 있어요" 배지 → "최신 커밋 분석".

> 모든 이름·이메일은 가상이고(`@example.com`), 평가(eval) 데이터는 쓰지 않았다. 아래 비밀번호는 **시연 전용 공개 값**이다. 실제 서비스 계정에 쓰지 않는다.

## 1. 저장소 빌드

저장소 루트에서 (Node 24, git):

```bash
node data/demo/team-repo/build.mjs --out ../studymate          # v1: main에 커밋 8개 (빈 폴더여야 한다)
node data/demo/team-repo/build.mjs --patch ../studymate-v2.patch  # 시연 때 적용할 v2 패치
node --test "data/demo/team-repo/*.test.mjs"                     # 빌더 검사 (13개)
```

- v1 HEAD는 `360a76b`(어느 PC에서 빌드해도 같다). 작성자: `민준_백엔드`(인증·JWT·config), `서연_스터디`(스터디 CRUD), `지호_프론트`(frontend).
- `--with-v2`를 붙이면 v2까지 쌓은 저장소를 만든다 (ZIP 대체용, 5절).

## 2. 공개 GitHub 저장소 만들기·v1 push (사람)

1. GitHub에서 **빈 공개 저장소**를 만든다 (예: `studymate-demo`. README·LICENSE 자동 생성은 끈다. 앱 LICENSE는 v1에 들어 있다).
2. v1을 올린다:

   ```bash
   cd ../studymate
   git remote add origin https://github.com/<계정>/studymate-demo.git
   git push -u origin main
   ```

3. 기본 브랜치가 `main`인지 확인한다. 왜이코드는 공개 저장소 주소만 분석한다 (F-05b).

## 3. `demo` 프로필로 서버 띄우기

`demo`는 다른 프로필에 **더해서** 켠다. Flyway가 `classpath:db/migration`에 `classpath:db/demo`를 더해 적용한다 (`application-demo.yml`).

**로컬** (backend 폴더). 개발 DB와 섞이지 않게 **별도 데이터베이스**를 쓴다:

```bash
# MySQL에서 한 번 (사용자·호스트는 로컬 설정에 맞춘다): CREATE DATABASE vibenote_demo CHARACTER SET utf8mb4; GRANT ALL ON vibenote_demo.* TO 'vibenote'@'localhost';
DB_URL='jdbc:mysql://localhost:3306/vibenote_demo?serverTimezone=Asia/Seoul&characterEncoding=UTF-8' \
  ./gradlew bootRun --args='--spring.profiles.active=local,demo'
```

**시연 서버 (O-1a·O-1b Compose, 12-04 기획서 7.8절)**: 백엔드 컨테이너의 `SPRING_PROFILES_ACTIVE`에 `demo`를 더한다 (예: `prod,demo`. 앞의 프로필 이름은 O-1 설정을 따른다). `application-demo.yml`은 `spring.flyway.locations` 목록을 통째로 정하므로, 앞 프로필이 위치를 더 넣으면 `application-demo.yml`에도 같이 넣는다.

> ⚠️ `demo`로 한 번 띄운 DB를 `demo` 없이 띄우면 Flyway validate가 "적용됐지만 로컬에 없는 마이그레이션"으로 실패한다. 시연 DB는 늘 `demo`로 띄우고, 개발 DB에는 적용하지 않는다.

- 다시 띄워도 행이 중복되지 않는다. 시드 파일을 바꾸면 다시 적용되지만, 시연 중 만든 행(분석·퀴즈 풀이·글 등)은 지우거나 바꾸지 않는다. 회원은 닉네임·수준·소개만 파일 값으로 되돌린다.
- 찜·리뷰·게시글 첨부는 시드 카드를 **이름으로** 잇는다. 카드 이름이 바뀌거나 숨겨지면 적용이 실패하므로(일부러 조용히 건너뛰지 않는다) 그 카드 이름을 SQL에서 고친다. CI의 `DemoDataTest`가 최신 스키마로 매번 확인한다.
- 시연 DB에 한 번 적용한 뒤에는 **글 제목, 댓글 내용, 챌린지 제목, 팀 이름을 SQL에서 바꾸지 않는다.** 이 값들이 "이미 있는 행인가"를 가리는 키라, 바꾸면 옛 행이 남고 새 행이 하나 더 생긴다. 바꿔야 하면 DB를 새로 만들어 다시 시드한다. 글 본문, 리뷰 내용·별점(키는 카드 + 회원)은 바꿔도 행이 늘지 않지만, 이미 있는 행은 고쳐지지 않는다.

## 4. 데모 계정

공개 비밀번호 (8명 공통): **`VibeDemo2026!`**

> ⚠️ 이 비밀번호는 공개 저장소에 있다. 12-04부터 배포 서버는 12/10~12/24 동안(12-09 O-1a를 12/12에서 당김) 공개 주소(DuckDNS)에 **계속** 열려 있으므로(O-1a·O-1b), 이 비밀번호를 그대로 쓰면 누구나 데모 계정으로 로그인해 실제 LLM(GMS) 크레딧을 쓰거나 계정을 탈퇴시키거나 비밀번호를 바꿀 수 있다 (위험 R16).
> - **배포 서버에는 이 공개 비밀번호를 쓰지 않는다** (WP-2, `docs/specs/WP-2-deploy-base.md` AC12~AC14·AC16).
>   - `prod,demo`로 띄우면 기동할 때마다 위 8명의 비밀번호를 환경변수 `DEMO_PASSWORD`(12자 이상, 공개 값 금지. 비거나 약하면 기동 거부)로 다시 설정한다. 누가 비밀번호를 바꿔도 다음 배포에 돌아온다. `demo`만 켠 로컬·시연 PC는 위 공개 비밀번호 그대로다.
>   - `demo` 프로필에서는 이 8명이 탈퇴할 수 없다 (403 `USER_003`).
>   - 한도 면제는 이메일이 아니라 회원 ID(`AI_LIMITS_EXEMPT_USER_IDS`)로만 준다. 데모 이메일로 남이 먼저 가입해도 면제를 얻지 못한다.
> - 그래도 데이터가 망가지면 DB를 새로 만들어 다시 시드하고 ST-1 사전 분석을 다시 하거나, `deploy/restore.sh`로 백업을 되돌린다 (`deploy/README.md` 6절).

| 닉네임 | 이메일 | 수준 | 역할 |
|---|---|---|---|
| 새싹개발자 | sprout@example.com | BEGINNER | **시연 주인공** (입문 팀원). 팀 스터디메이트 MEMBER |
| 민준_백엔드 | minjun@example.com | SENIOR | 저장소 백엔드 담당(인증·JWT·config), v2 작성자. 팀 OWNER |
| 서연_스터디 | seoyeon@example.com | JUNIOR | 저장소 백엔드 담당 2(스터디 CRUD). 팀 MEMBER |
| 지호_프론트 | jiho@example.com | JUNIOR | 저장소 프론트 담당. 팀 MEMBER |
| 코딩하는곰 | bear@example.com | BEGINNER | 커뮤니티 회원 |
| 뷰린이 | vuekid@example.com | BEGINNER | 커뮤니티 회원 |
| 스프링러버 | springlover@example.com | JUNIOR | 커뮤니티 회원 |
| 챌린지매니저 | challenge@example.com | SENIOR | 운영자 페르소나 (챌린지 작성자, 권한은 USER) |

- 모두 `role=USER`다. 관리자 화면을 보여 줄 때는 지금처럼 `ADMIN_BOOTSTRAP_EMAIL`로 승격한다 (F-00b).
- 들어 있는 활동: 팔로우 16, 찜 20·리뷰 12(시드 카드 7장. 인기순 상위 카드에 찜·리뷰가 있다), 게시판 3종 글 9·댓글 18, 챌린지 2(11월 퀴즈 챌린지는 끝남, "12월 복습 10번 챌린지"는 12/01~12/31로 발표일 포함)·참여 7, 팀 "스터디메이트"(초대 코드 `STUDYM8T`).
- 최근 학습 기록 (NU-2 AC7): 서버를 띄울 때마다 `team.DemoRecentActivitySeed`가 `backend/src/main/resources/demo/recent-activity.sql`로 민준·서연·지호의 학습한 날(최근 0~24일)과 끝낸 복습 계획을 **그날(KST) 기준**으로 더 넣고, 세 사람의 진행 중 챌린지 달성도를 다시 센다. 팀 현황 7일·30일 창이 시연일에도 채워진다. 주인공 `새싹개발자`의 기록은 넣지 않는다.
- 분석·퀴즈·복습·면접 데이터는 없다. **ST-1 시연 사전 분석** 때 `새싹개발자`로 로그인해 2절 저장소 주소(v1)를 분석하고, 팀 공유·팀 챌린지도 그때 화면에서 만든다. 실제 LLM(GMS) 분석이므로 크레딧을 쓴다.

## 5. 시연 때 v2 적용·push (사람)

1. 발표 전: 2절 저장소가 v1(`main`)이고, 왜이코드 프로젝트 화면에 "최신 커밋을 분석했어요"가 보이는지 확인한다.
2. 시연 중 (백엔드 담당 역할):

   ```bash
   cd ../studymate
   git am ../studymate-v2.patch     # 작성자 민준_백엔드, 메시지 "feat: 리프레시 토큰으로 로그인 유지"
   git push origin main
   ```

3. 프로젝트 화면을 새로 고치면 "새 커밋이 있어요 · feat: 리프레시 토큰으로 로그인 유지" 배지가 뜬다. 최신 커밋 조회 결과는 5분 동안 다시 쓰므로(`analysis.project.latest-commit-ttl`) 배지가 늦으면 잠시 뒤 다시 연다.
4. "최신 커밋 분석"으로 v2를 분석한다.
5. 리허설 뒤 되돌리기: `git reset --hard 360a76b && git push --force origin main` (데모 저장소에서만). 왜이코드의 v2 분석은 프로젝트 화면에서 지운다.

## 6. 실패하면 ZIP v2로 전환

GitHub 접속·API 한도·네트워크 문제로 배지나 URL 분석이 안 되면 ZIP으로 바꾼다. 저장소 프로젝트에는 ZIP을 올릴 수 없으므로(P-1a AC5) **ZIP 프로젝트를 따로** 준비한다.

1. 발표 전 (ST-1): v1 ZIP을 만들어 `새싹개발자`로 분석해 둔다.

   ```bash
   node data/demo/team-repo/build.mjs --out ../studymate-v1 && git -C ../studymate-v1 archive --format=zip -o ../studymate-v1.zip HEAD
   node data/demo/team-repo/build.mjs --out ../studymate-v2 --with-v2 && git -C ../studymate-v2 archive --format=zip -o ../studymate-v2.zip HEAD
   ```

2. 시연 중: 그 ZIP 프로젝트 화면의 "ZIP 다시 올리기"로 `studymate-v2.zip`을 올린다 (새 버전 2가 생긴다. 새 커밋 배지는 없다).

v1 ZIP은 mock 분석에서 `DONE`, 인덱스 38개·버린 파일 0개였다 (11-30, DS-09 AC6). F-26b(12-01) 뒤로는 선별 30개에 `auth/JwtAuthenticationFilter.java`가 들어간다 (#283).

## 7. 공개 오픈소스 저장소 분석 장면 (K-2a, 12-02)

팀 시나리오(위 1~6, DS-09 스터디메이트) 앞에, 남이 만든 **공개 오픈소스 저장소**를 분석하는 장면을 하나 넣는다. "사용자가 만든 가상 데이터만 쓰는 서비스"가 아니라는 점을 보여 주는 장면이다.

- 대상: DS-02-04 `mybatis/spring-boot-starter` (Apache-2.0 + NOTICE, `data/datasets.json` DS-02 `split: demo`). 개념 카드와 연결이 잘 보이는 XML 매퍼 샘플(`mybatis-spring-boot-samples/mybatis-spring-boot-sample-xml`)이 들어 있다.
- 입력: 분석 요청 화면에 `https://github.com/mybatis/spring-boot-starter`를 넣는다. 서버가 **GitHub API(외부 API, JSON)** 로 저장소 정보를 확인하고 아카이브를 받는다. 브랜치·폴더 주소(`/tree/…`)는 받지 않으므로 저장소 전체를 받고, 큰 저장소의 중요한 파일 선별(F-26a)이 샘플 쪽 파일을 고른다.
- 말할 것: 공개 데이터(GitHub 공개 저장소)를 외부 API로 받아 분석하고, 추출된 개념 카드가 NCS 능력단위(DS-10, 공공데이터포털)에 연결되어 있다는 점. 카드 상세의 "NCS 능력단위" 절과 카드 목록의 "능력단위로 찾기"로 이어서 보여 준다.
- 준비 (ST-1): 발표 전에 `시연` 계정으로 한 번 분석해 결과를 남겨 두고(사전 분석), 시연 중 실시간 분석이 늦거나 실패하면 그 결과로 넘어간다. 선별된 파일 수·분석 시간은 리허설에서 잰다 (아직 실측 없음).
- eval 분할 저장소는 쓰지 않는다 (DS-02-04는 `demo` 분할).
