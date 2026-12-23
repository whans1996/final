# WP-3 계정·고지 (가입 초대 코드·동의·팀장 위임·세션 보안)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #393) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-3 (로드맵 트랙 `5 확장`, 12/06~12/07) |
| 우선순위 | **전부 필수, PR 1개** (12-05 사용자 결정 ⑤): 가입 초대 코드 · A3(축소)·P6 · A1·T2·U12 · A5 · R25·N9 · J6·T8 · I11 · R27. U17은 B 화면 몫 (5.2절) |
| 영역 오너 | A 김동환 (서버 전부, 초대 코드, 고지 화면, 팀 화면, 가입 화면 최소 칸). B 김준섭 (가입 화면 다듬기·U17, 설정 화면 A5·I11, 12/07 넘겨받은 뒤 B 일정대로). 공통·B 파일(`auth`·`user`·`notification`·`SecurityConfig`·`ErrorCode`·`SignupView.vue`·`stores/auth.js`·`router`·`LicensesView.vue`)을 고치므로 PR에서 @JoonseobKim 멘션 |
| 관련 필수 요구사항 | 회원 CRUD, 보안·권한, 배포 |
| 의존 spec | F-01 가입, F-02 로그인·JWT(Refresh 회전), F-03 탈퇴, F-20a 팀·초대 코드, NT-1 헤더 알림, WP-1 공개 범위(팀 상세), WP-2 배포 기반(`ProdProfileGuard`·`deploy/admin.sh`·A4 요청 제한) |
| 관련 이슈 | #360 (WP-3 본 이슈). 구현 PR에 `Closes #360`. B 화면 몫은 PR 때 `handoff` 이슈로 넘긴다 (5.2절) |
| 승인 | 김동환, 2026-12-05 (`/implement WP-3 머지전까지 진행해` 지시로 승인) |

## 1. 목적

12/12 시험 배포(O-1a, 12-09 12/10로 당김)부터 서버가 공개 주소로 열린다. 가입은 **초대 코드로만** 받고(기획서 7.8절 34), 가입할 때 무엇을 수집해 어디로 보내는지 한 화면으로 알리고 동의를 받는다(35 축소, P6). 계정을 지키는 기본 수단(비밀번호 변경·모든 기기 로그아웃·Refresh 토큰 재사용 감지)을 갖추고, 팀장이 탈퇴하면 팀 전체가 사라지는 문제(T2)를 위임으로 고친다.

정본 근거: 기획서 7.8절 결정 15·28·33·34·35, `docs/점검/2026-12-04-확장계획.md` 1.11절 R25·R27, 2부 A1·A3·A5·I11·J6·N9·P6·T2·T8·U12·U17, 이슈 #360, 결정로그 11-23(F-20a 위임 없음 → 이 spec으로 바뀜).

### 1.1 12-05 사용자 결정 (`/spec WP-3`)

| # | 주제 | 결정 |
|---|---|---|
| ① | 가입 초대 코드 | **코드 테이블 + 관리 명령**. 코드마다 이름표·최대 사용 수·만료일·취소. 원문은 만들 때 한 번만 보이고 DB에는 해시만 둔다. 관리자 API와 `deploy/admin.sh invite`로 만든다 (첫 운영자는 회원이 없을 때 가입해야 하므로 CLI가 필요). local·test는 설정으로 끌 수 있고 prod는 끌 수 없다. 관리자 화면은 범위 밖 |
| ② | 팀장 탈퇴·떠나기 | **자동 위임 + 위임 API**. 팀장이 떠나거나 탈퇴하면 가장 먼저 가입한 팀원이 팀장이 되고, 혼자면 팀을 지운다. 팀장은 팀원을 골라 직접 넘길 수도 있다 |
| ③ | R25·N9 | **30초 유예 + FE 1회 재시도**. 회전된 토큰이 30초 안에 다시 오면 탭끼리 경쟁한 것으로 보고 거절만 한다. 30초 뒤에 다시 오면 탈취로 보고 그 로그인 묶음(family)을 모두 폐기한다. FE는 재발급이 AUTH_002면 잠시 뒤 쿠키로 한 번 더 시도한다 |
| ④ | 가입 화면 | **A가 최소 칸만, B가 다듬기**. 초대 코드·동의·만 14세 칸은 이 PR에서 A가 기능으로 넣어 O-1a가 B 일정에 묶이지 않게 한다. 비밀번호 보기(U17)·디자인·설정 화면(A5·I11)은 B |
| ⑤ | 필수/나중 | **전부 필수**, PR 1개 |
| ⑥ | I11 범위 | **알림 종류별 끄기만**. 기본 수준은 이미 설정에 있다. 하루 목표량(G8)은 WP-7 |
| ⑦ | R27 LICENSE | 저장소에 LICENSE 파일을 **두지 않는다**. README에 "학습 프로젝트, 라이선스를 부여하지 않음(모든 권리 보유)" 한 줄. 앱 `/licenses`에 사용한 소프트웨어·글꼴 절과 NOTICE에 GSAP을 더한다 |

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_초대_코드가_맞으면_가입하고_사용_수를_늘린다()`

### 2.1 가입 초대 코드·동의 (7.8절 34·35, A3)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `app.signup.invite-required=true`, 사용 가능한 코드(최대 3회, 1회 사용)가 있을 때 | 그 코드(대소문자·`-`·공백 무시)와 `agreeTerms=true`, `ageOver14=true`, 현재 `termsVersion`으로 가입하면 | 201이다. 코드 `used_count`가 2가 되고, 회원 행에 `signup_invite_id`·`terms_version`·`terms_agreed_at`이 남는다 |
| AC2 | 초대 코드가 필요할 때 | 코드가 없음·틀림·만료·취소·사용 수 다 참 중 하나로 가입하면 | 모두 같은 400 `USER_004`(`details.inviteCode`)이고 회원이 생기지 않으며 사용 수도 그대로다. 이메일·닉네임 중복(`USER_409`)보다 **먼저** 본다 (코드 없이 이메일 가입 여부를 알아낼 수 없게) |
| AC3 | 남은 사용 수가 1인 코드로 | 두 요청이 동시에 가입하면 | 하나만 201이고 다른 하나는 `USER_004`다 (코드 행 잠금). 코드는 맞는데 이메일 중복으로 실패하면 사용 수가 늘지 않는다 (같은 트랜잭션) |
| AC4 | 어떤 설정이든 | `agreeTerms`나 `ageOver14`가 true가 아니거나, `termsVersion`이 서버의 `app.terms.version`과 다르면 | 400 `COMMON_400`, `details`에 그 필드 (`termsVersion`은 "고지가 바뀌었습니다. 새로고침 후 다시 확인해 주세요.") |
| AC5 | 비회원이 | `GET /api/auth/signup-options`를 부르면 | `{inviteRequired, termsVersion}`을 받는다. local 프로필 기본은 `inviteRequired=false`이고 그때 가입 요청의 `inviteCode`는 무시한다. ~~prod 프로필에서 `app.signup.invite-required=false`면 `ProdProfileGuard`가 기동을 거부한다~~ → **12-23 바뀜**: 기본이 `false`라 배포 서버도 누구나 가입한다. `SIGNUP_INVITE_REQUIRED=true`로 켜면 코드가 있어야 가입한다 |
| AC6 | ADMIN이 | `POST /api/admin/signup-invites`(이름표·최대 사용 수 1~500·유효 일수 1~30)로 만들면 | 201과 **원문 코드**(12자, 헷갈리는 0·O·1·I·L 없는 대문자·숫자, `SecureRandom`)를 받는다. DB에는 정규화한 원문의 SHA-256만 남는다. `GET`은 원문 없이 목록(이름표·사용 수·만료·취소 여부)을, `DELETE /{id}`는 취소(204, 이미 취소면 그대로 204)를 한다. USER는 403, 없는 id는 404 `INVITE_404` |
| AC7 | VM에서 운영자가 | `deploy/admin.sh invite create <이름표> <최대 사용 수> <유효 일수>` · `invite list` · `invite revoke <id>`를 쓰면 | API와 같은 형식·해시로 코드를 만들어 원문을 한 번만 출력하고, 목록·취소를 한다. 숫자 인자가 숫자가 아니면 SQL을 실행하지 않는다 (WP-2 AC15와 같은 방식). `deploy/README.md` 배포 절차의 "운영자가 먼저 가입"이 이 명령으로 시작한다 |
| AC8 | 가입 화면(`/signup`)에서 | `inviteRequired=true`이면 | 초대 코드 칸이 보이고, "이용 안내·개인정보 처리 방침(`/terms`, 새 탭)에 동의"와 "만 14세 이상입니다" 체크를 둘 다 켜야 가입 버튼이 눌린다. `USER_004`는 초대 코드 칸 아래에 보인다. `inviteRequired=false`면 코드 칸을 숨긴다. 설정을 못 받으면 코드 칸 없이 "다시 시도"를 보이고 제출할 때도 다시 받으며, 서버가 `USER_004`를 주면 그때 코드 칸을 보인다 (12-23 화면 점검) |

### 2.2 고지 (A3 축소·P6·GMS 문구)

| ID | Given | When | Then |
|---|---|---|---|
| AC9 | 누구나 | `/terms`를 열면 | 한 화면에 ① 학습 프로젝트이며 법률 자문을 받지 않았다는 안내와 운영 기간(12/12~12/24 시연, 운영 서비스 아님) ② 수집 항목(이메일·닉네임·비밀번호 해시·소개·수준, 업로드 코드와 분석 결과, 퀴즈·면접 답, 게시글·댓글, 팀·팔로우, AI 사용 기록) ③ 이용 목적 ④ 외부 전송(분석·설명·퀴즈 때 선정 파일 내용이 교육용 AI 게이트웨이를 거쳐 OpenAI 모델로. 게이트웨이 장애 때는 서버에 로컬 AI(Ollama)가 있으면 그것으로 간이 분석하고 외부로 보내지 않으며 없으면 실패, 공개 저장소 주소는 GitHub·GitLab으로. 12-05 리뷰: 처음 적은 "장애 대체·임베딩은 Google Gemini"는 코드(`LlmConfig` gms → Ollama 폴백, 임베딩 없음)와 달라 고침) ⑤ **업로드 코드 사용처(P6)**: 설명·개념·퀴즈 생성에만 쓰고, 업로드 ZIP은 처리 뒤 바로 지우며, 인덱스 파일 원문은 분석이 있는 동안 보관 ⑥ **탈퇴 때 지우는 것**(파일 원문·파일 설명·실행 흐름·개념 연결, 분석은 목록·공유에서 사라짐, 팔로우·팀 멤버십·알림·로그인 세션)과 **남는 것**(게시글·댓글·카드 리뷰는 "탈퇴한 회원"으로, 분석 요약·퀴즈 문항과 풀이 기록·찜·챌린지 참여·면접 답, AI 사용 기록. 12-05 리뷰: 분석은 soft delete라 요약·퀴즈 문항이 남는다) ⑦ 만 14세 미만 가입 불가 ⑧ 고지 버전 날짜(`signup-options.termsVersion`)가 보인다. 항목은 구현 때 코드(`UserWithdrawalService`·`AnalysisService.deleteAllOf`·`LlmConfig`)와 대조해 쓴다 |
| AC10 | 분석 요청 화면(`/analyses/new`)의 전송 고지가 | 보이면 | "SSAFY GMS"라는 내부 이름 없이 "선정한 주요 파일이 교육용 AI 게이트웨이를 거쳐 외부 AI 모델(OpenAI)로 전송됩니다"로 쓰고 `/terms` 링크를 둔다. 사용자에게 보이는 FE 문자열에 `SSAFY GMS`가 없다 (코드 주석은 제외) |
| AC11 | `/licenses` 화면에 | "사용한 소프트웨어·글꼴" 절이 | `frontend/package.json` `dependencies`의 모든 패키지와 BE 주요 의존성(Spring Boot·MyBatis·jjwt·MySQL Connector/J·springdoc·Flyway)의 이름·라이선스·주소를 보인다. GSAP은 "GreenSock Standard 'No Charge' License"로 적는다. FE 테스트가 `package.json` `dependencies`에 있는데 목록에 없는 패키지가 있으면 실패한다. `NOTICE`에 GSAP 항목을, `README.md`에 라이선스 없음 한 줄을 더한다 (UV-1이 바꾼 글꼴 줄과 충돌하면 develop을 먼저 합친다) |

### 2.3 팀장 위임 (A1·T2·U12)

| ID | Given | When | Then |
|---|---|---|---|
| AC12 | 팀장이 | `PUT /api/teams/{id}/owner` `{userId}`로 팀원을 고르면 | 204. 그 팀원이 `OWNER`, 나는 `MEMBER`가 되고 `teams.owner_id`가 바뀐다. 팀원이 아니면 404 `TEAM_005`, 나 자신이면 400 `COMMON_400`, 팀장이 아니면 403 `TEAM_403`, 팀이 없거나 멤버가 아니면 404 `TEAM_404` |
| AC13 | 팀원이 있는 팀의 팀장이 | `DELETE /api/teams/{id}/members/me`로 떠나면 | 204. **가장 먼저 가입한 팀원**(같으면 회원 ID 작은 쪽)이 팀장이 되고 나는 빠진다 (내가 공유한 분석 해제 등 F-20b AC8 정리는 그대로). 혼자인 팀장이면 팀을 지운다. `TEAM_004`는 없어진다 |
| AC14 | 팀장인 회원이 | 탈퇴하면 | 팀원이 있는 팀은 AC13 규칙으로 넘어가고 혼자인 팀만 지워진다. 팀원의 팀 프로젝트·담당·공유 분석은 남는다 |
| AC15 | 팀 상세(`GET /api/teams/{id}`)가 | 팀장에게 응답하면 | `nextOwnerId`(내가 떠나면 팀장이 될 회원, 혼자면 null)가 있다. 팀원에게는 null이다 |
| AC16 | 팀 상세 화면에서 팀장이 | 팀원 행의 "팀장 넘기기"나 "팀 떠나기"를 누르면 | 확인창에 "○○님이 팀장이 됩니다"(혼자면 "팀이 삭제됩니다")를 보이고 확인 뒤 API를 부른다. 성공하면 넘긴 경우 화면을 다시 읽고, 떠난 경우 내 팀 목록으로 간다. "삭제"는 그대로 남는다 |

### 2.4 비밀번호 변경·모든 기기 로그아웃 (A5)

| ID | Given | When | Then |
|---|---|---|---|
| AC17 | 로그인한 회원이 | `POST /api/auth/password` `{currentPassword, newPassword}`로 바꾸면 | 200 + 새 `LoginResponse` + 새 Refresh 쿠키. 해시가 바뀌고 **이 회원의 모든 Refresh 토큰이 폐기**된 뒤 새 family 하나만 생긴다 (다른 기기는 Access 만료(최대 30분) 뒤 로그아웃). 현재 비밀번호가 틀리면 400 `USER_001`(`details.currentPassword`), 새 비밀번호가 규칙(F-01)에 안 맞거나 현재와 같으면 400 `COMMON_400`, 데모 계정이면 403 `USER_005` |
| AC18 | 로그인한 회원이 | `POST /api/auth/logout-all`을 부르면 | 204, 이 회원의 모든 Refresh 토큰을 폐기하고 쿠키를 지운다. 비로그인은 401 `AUTH_401` |
| AC19 | 같은 IP가 | `/api/auth/password`를 10분에 5회 넘게 부르면 | 429 `COMMON_429` (WP-2 A4 규칙에 `password` 추가) |

### 2.5 Refresh 재사용 감지·여러 탭 (R25·N9)

| ID | Given | When | Then |
|---|---|---|---|
| AC20 | 로그인·비밀번호 변경이 | 토큰을 처음 발급하면 | 새 `family_id`를 만든다. 재발급(회전)은 같은 family로 새 행을 만들고 옛 행은 지우지 않고 `rotated_at`을 채운다 |
| AC21 | 회전된 지 30초 **안**인 토큰으로 | 재발급하면 | 401 `AUTH_002`이고 **family를 폐기하지 않으며** 쿠키도 지우지 않는다 (다른 탭이 먼저 회전한 경우) |
| AC22 | 회전된 지 30초가 **지난** 토큰으로 | 재발급하면 | 401 `AUTH_002`, 그 family의 행을 모두 지우고(탈취 의심) 쿠키를 지우며 WARN 로그에 회원 ID·family 앞 8자만 남긴다 (토큰 원문·해시는 남기지 않음). 같은 회원의 다른 family(다른 기기)는 그대로다 |
| AC23 | 같은 토큰으로 | 동시에 두 번 재발급하면 | 하나만 200이고 다른 하나는 AC21이다 (조건부 `UPDATE … WHERE rotated_at IS NULL`). 발급할 때 그 회원의 만료된 행을 지운다 |
| AC24 | FE에서 **로그인 상태였던 탭의** 재발급이 | `AUTH_002`로 실패하면 | 500ms 뒤 한 번만 다시 시도하고(그 사이 다른 탭이 받은 새 쿠키를 씀), 또 실패하면 지금처럼 로그아웃 처리한다. 다른 에러·네트워크 오류는 이 자리에서 다시 시도하지 않는다. 단 로그인이 끝났는지 모르는 실패(5xx·408·연결 끊김·시간 초과)면 429(UC-1 S3)처럼 **로그아웃하지 않고** 오류만 내서 다음 요청이 다시 재발급하고, 앱 시작 `restore`는 뒤에서 2·5·10·20·30초 간격으로 다시 복원한다 (12-23 강사 리뷰 8: 백엔드 재시작 중 새로고침하면 로그인이 풀린 것처럼 보였다). 세션이 없던 탭(앱 시작 `restore`, 비회원)과 기다리는 동안 로그아웃·`clear`된 경우도 `AUTH_002`를 다시 시도하지 않는다 (12-05 리뷰: 쿠키가 없어도 `AUTH_002`라 비회원 첫 화면마다 500ms·요청 하나가 더 들었다) |

### 2.6 팀 초대 코드 만료 (J6·T8)

| ID | Given | When | Then |
|---|---|---|---|
| AC25 | 팀을 만들거나 코드를 다시 만들면 | | 코드 만료가 7일 뒤로 정해지고 응답(`TeamCreatedResponse`·`InviteCodeResponse`)과 팀 상세에 `inviteCodeExpiresAt`이 있다. 마이그레이션 때 기존 팀은 적용 시각 + 7일 |
| AC26 | 만료된 팀 초대 코드로 | 가입하면 | 400 `TEAM_017` "만료된 초대 코드입니다. 팀장에게 새 코드를 받으세요." 팀 상세 화면은 만료 날짜와 만료 표시를 보인다. 기획서 4·6절에 팀 상한(팀당 10명·1인 5팀·팀 프로젝트 3개)을 적는다 (T8) |

### 2.7 알림 종류별 끄기 (I11)

| ID | Given | When | Then |
|---|---|---|---|
| AC27 | 로그인한 회원이 | `GET /api/users/me/notification-settings`를 부르면 | `NotificationType`의 모든 종류가 `{type, enabled}`로 온다 (기본 true) |
| AC28 | 회원이 | `PUT /api/users/me/notification-settings` `{type:"FOLLOW", enabled:false}`로 끄면 | 200과 전체 목록. 그 뒤 그 종류 알림은 만들어지지 않고(`NotificationService.notify`가 거름) 다른 종류는 그대로다. 다시 켜면 그 뒤부터 온다. 모르는 종류는 400 `COMMON_400`. 탈퇴하면 설정 행도 지운다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. Swagger Tag: `인증`(signup-options·password·logout-all), `회원`(notification-settings), `팀`(owner), `관리자`(signup-invites).

### `GET /api/auth/signup-options` (공개)

```json
{ "inviteRequired": true, "termsVersion": "2026-12-07" }
```

### `POST /api/auth/signup` (공개, 바뀜)

```json
{
  "email": "user@example.com",
  "password": "vibe1234",
  "nickname": "코딩초보",
  "level": "BEGINNER",
  "inviteCode": "K7QM-X4RT-9PWA",
  "agreeTerms": true,
  "ageOver14": true,
  "termsVersion": "2026-12-07"
}
```

- 응답 `201` 그대로 (`{ "id": 12 }`, F-01 `SignupResponse`)
- 에러: 400 `COMMON_400`(검증·동의·버전), 400 `USER_004`(초대 코드), 409 `USER_409`, 429 `COMMON_429`

### `POST /api/auth/password` (로그인 필요)

```json
{ "currentPassword": "vibe1234", "newPassword": "newVibe5678" }
```

- 응답 `200`: `LoginResponse`(로그인과 같음) + `Set-Cookie: refresh_token=…`
- 에러: 400 `USER_001`·`COMMON_400`, 401 `AUTH_401`, 403 `USER_005`, 429 `COMMON_429`

### `POST /api/auth/logout-all` (로그인 필요)

- 응답 `204` + 쿠키 지움. 에러 401 `AUTH_401`

### `POST /api/auth/refresh` (바뀜 없음, 동작만 AC20~AC23)

### `POST|GET /api/admin/signup-invites`, `DELETE /api/admin/signup-invites/{id}` (ADMIN)

요청

```json
{ "label": "12/24 발표 청중", "maxUses": 50, "validDays": 14 }
```

응답 `201` (원문은 이때 한 번만)

```json
{ "id": 3, "code": "K7QM-X4RT-9PWA", "label": "12/24 발표 청중", "maxUses": 50, "usedCount": 0, "expiresAt": "2026-12-26T23:59:59+09:00", "revoked": false, "createdAt": "2026-12-12T10:00:00+09:00" }
```

`GET` 응답 `200`: 위 객체에서 `code`를 뺀 배열 (최근 만든 순). `DELETE` 204. 에러 400 `COMMON_400`, 403 `AUTH_403`, 404 `INVITE_404`

### `PUT /api/teams/{id}/owner` (팀장)

```json
{ "userId": 7 }
```

- 응답 `204`. 에러 400 `COMMON_400`(자기 자신), 403 `TEAM_403`, 404 `TEAM_404`·`TEAM_005`

### `GET /api/teams/{id}` (바뀜): 필드 추가 `nextOwnerId`(nullable), `inviteCodeExpiresAt`(nullable, 코드를 받는 사람에게만)

### `POST /api/teams`·`POST /api/teams/{id}/invite-code` (바뀜): 응답에 `inviteCodeExpiresAt`

### `POST /api/teams/join` (바뀜): 에러 400 `TEAM_017` 추가

### `DELETE /api/teams/{id}/members/me` (바뀜): 팀장도 204 (AC13), `TEAM_004` 삭제

### `GET|PUT /api/users/me/notification-settings` (로그인 필요)

```json
{ "settings": [ { "type": "COMMENT", "enabled": true }, { "type": "FOLLOW", "enabled": false }, { "type": "CHALLENGE_COMPLETE", "enabled": true } ] }
```

PUT 요청 `{ "type": "FOLLOW", "enabled": false }`. 에러 400 `COMMON_400`, 401 `AUTH_401`

### 새 에러 코드

| 코드 | 상태 | 메시지 |
|---|---|---|
| `USER_004` | 400 | 초대 코드가 올바르지 않거나 만료되었습니다. |
| `USER_005` | 403 | 시연 계정은 비밀번호를 바꿀 수 없습니다. |
| `TEAM_017` | 400 | 만료된 초대 코드입니다. 팀장에게 새 코드를 받으세요. |
| `INVITE_404` | 404 | 초대 코드를 찾을 수 없습니다. |

## 4. DB 변경

- Flyway: `V38__account_notice.sql` (번호는 구현 직전 `node scripts/next-migration.mjs`로 다시 확인. 레인 wp4와 겹치면 나중 머지가 `git mv`)
  - `signup_invites(id, code_hash CHAR(64) UNIQUE, label VARCHAR(50), max_uses INT, used_count INT DEFAULT 0, expires_at DATETIME, revoked_at DATETIME NULL, created_by BIGINT NULL FK users SET NULL, created_at)`
  - `users` + `signup_invite_id BIGINT NULL`(FK SET NULL), `terms_version VARCHAR(20) NULL`, `terms_agreed_at DATETIME NULL` (기존 회원·데모 회원은 NULL)
  - `refresh_tokens` + `family_id CHAR(36) NOT NULL`(기존 행은 `UUID()`), `rotated_at DATETIME NULL`, `KEY (family_id)`
  - `teams` + `invite_code_expires_at DATETIME NOT NULL`(기존 행 `NOW() + INTERVAL 7 DAY`)
  - `notification_mutes(user_id, type VARCHAR(40), created_at, PK(user_id, type), FK users CASCADE)`
- 사용 테이블: users, refresh_tokens, signup_invites, teams, team_members, notifications, notification_mutes
- 산출물: ERD(03)·Schema.sql, 요구사항 정의서(01) 회원·팀 행, 화면 설계서(06) 가입·팀 상세·고지·라이선스

## 5. 프론트엔드

### 5.1 A (이 PR)

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/terms` → 새 `TermsView.vue`(공개, `src/content/terms.js`에 본문). `/signup` `SignupView.vue` 최소 칸(AC8). `/teams/:id` `TeamDetailView.vue` 위임·떠나기·만료 표시(AC16·AC26). `/analyses/new` 고지 문구(AC10). `/licenses` 소프트웨어 절(`src/content/ossLicenses.js`, AC11) |
| store | `stores/auth.js` `refresh()` AUTH_002 1회 재시도(AC24) |
| API 함수 | `api/auth.js` `fetchSignupOptions()`·`changePassword()`·`logoutAll()`, `api/teams.js` `transferOwner(id, userId)`, `api/users.js` `fetchNotificationSettings()`·`updateNotificationSetting()` (B 화면이 쓴다) |
| 상태별 UI | signup-options 실패면 코드 칸을 보이고(안전한 쪽) 고지 버전 없이 가입하면 AC4 에러를 그대로 보인다 |

### 5.2 B (12/07 넘겨받은 뒤, `handoff` 이슈)

- 가입 화면 다듬기 + **U17 비밀번호 보기 토글** (UI v2 토큰)
- 설정 화면(`MySettingsView.vue`): **비밀번호 변경**(AC17 API, 성공하면 새 토큰으로 auth store 갱신), **모든 기기에서 로그아웃**(AC18, 끝나면 로그인 화면), **알림 종류별 끄기**(AC27·AC28), 탈퇴 확인창에 "팀장인 팀은 다음 팀원에게 넘어갑니다"
- 이 PR이 API·API 함수를 넣으므로 B는 화면만 만든다. 받는 쪽 실행 순서·완료 처리는 PR 본문과 handoff 이슈에 적는다

## 6. LLM

해당 없음.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC5 | `SignupInviteTest`(초대 필요 켬), `AuthControllerTest`(signup-options·동의), `ProdProfileGuardTest` | MockMvc 통합 |
| AC6 | `AdminSignupInviteControllerTest` | MockMvc 통합 |
| AC7 | `scripts/test/deploy-admin.test.mjs`(인자 검사·SQL 문 생성, 기존 promote 테스트 방식) | node:test |
| AC8 | `SignupView.spec.js` | Vitest |
| AC9·AC10 | `TermsView.spec.js`(8개 절·버전), `AnalysisRequestView.spec.js`, `scripts/test`나 Vitest의 `SSAFY GMS` 문자열 검사 | Vitest |
| AC11 | `LicensesView.spec.js`(package.json 대조) | Vitest |
| AC12~AC15 | `TeamOwnerTransferTest`, `UserWithdrawalTest`(팀장 탈퇴) | MockMvc 통합 |
| AC16·AC26 FE | `TeamDetailView.spec.js` | Vitest |
| AC17~AC19 | `PasswordChangeTest`, `AuthRateLimitTest` | MockMvc 통합 |
| AC20~AC23 | `RefreshReuseTest`(시각은 `Clock` 고정·이동) | MockMvc 통합 |
| AC24 | `stores/__tests__/auth.spec.js` | Vitest (가짜 타이머) |
| AC25·AC26 | `TeamInviteExpiryTest` | MockMvc 통합 |
| AC27·AC28 | `NotificationSettingsTest`, `NotificationServiceTest` | MockMvc 통합 |

`IntegrationTestBase`는 `app.signup.invite-required=false`로 두어 기존 가입 테스트를 그대로 두고, 초대 코드 테스트만 켠다.

## 8. 범위 밖

- 메일 전부(인증·비밀번호 찾기, 7.8절 35), 기존 회원의 재동의 화면, 약관 버전별 이력 테이블
- 초대 코드 관리자 **화면** (API·CLI만), 초대 코드별 가입자 통계
- Access 토큰 즉시 무효화(블랙리스트). 비밀번호 변경·모든 기기 로그아웃 뒤 다른 기기는 Access 만료(최대 30분)까지 쓸 수 있다
- 새 팀장에게 알림 (NT-2), 팀장 위임 수락 절차
- 알림 외 설정(하루 목표량 G8은 WP-7, 기본 수준은 이미 있음), 이메일·푸시 알림
- B 화면 몫(5.2절)과 U17

## 9. 결정 필요

- 없음 (12-05 결정 ①~⑦ 반영)

## 10. 구현 체크리스트

- [x] 브랜치 `feature/WP-3-account-notice`
- [x] Flyway `V38__account_notice.sql` (번호 재확인)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] BE 구현 (green): 초대 코드·동의 → 팀 위임·만료 → 비밀번호·모든 기기 → Refresh family → 알림 끄기
- [x] `deploy/admin.sh invite`, `deploy/README.md` 절차
- [x] FE 구현 (green): 가입 칸·고지·라이선스·팀 상세·auth 재시도·API 함수 (랜딩 푸터 `/terms` 링크는 B 영역이라 넘겨주기 이슈에)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신, `docs/conventions.md` 3절 에러 코드(`USER_004`·`USER_005`·`TEAM_017`·새 접두어 `INVITE`, `TEAM_004` 삭제)
- [x] contract-checker 통과
- [x] ui-verifier 통과 (가입·고지·팀 상세·라이선스, 데스크톱·모바일)
- [x] reviewer 지적 사항 반영 (중간 4·낮음 8, Codex P1 3·P2 2도 반영: 2c9b1ce·d7d405c)
- [x] 산출물 반영 (ERD·Schema·요구사항 정의서·화면 설계서), 기획서 팀 상한(T8, 팀 기능이 정의된 2절 F-20 행에 적음), F-20a spec 위임 메모
- [x] B `handoff` 이슈 (5.2절) → #394
- [x] PR CI 초록, `Roadmap: WP-3`, `Closes #360`, @JoonseobKim 멘션
- [x] 상태 DONE (PR #393, Codex ✅ d7d405c)
