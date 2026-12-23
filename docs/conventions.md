# 공통 컨벤션 (FE·BE 공용)

> FE와 BE가 이 문서를 기준으로 맞춘다. 바꾸려면 두 사람이 합의하고 `docs/결정로그.md`에 남긴다.
> `contract-checker` 에이전트가 이 문서를 기준으로 검사한다.

## 1. URL

- `/api/` 접두어. 리소스는 **복수형 명사, kebab-case**: `/api/review-plans`, `/api/concepts/{id}/reviews`
- 행위가 리소스로 표현되지 않을 때만 동사 하위 경로를 쓴다: `/api/auth/login`, `/api/users/{id}/follow`
- 관리자 API는 `/api/admin/**` (ROLE_ADMIN만 접근)

## 2. 요청·응답 본문

- JSON 필드는 **camelCase**. DB 컬럼은 snake_case이고 MyBatis `mapUnderscoreToCamelCase=true`로 변환한다.
- Enum 값은 **UPPER_SNAKE** 문자열: `"BEGINNER"`, `"DONE"`
- 날짜·시간은 **ISO-8601 + 오프셋**: `"2026-11-18T14:20:00+09:00"`. 날짜만 필요하면 `"2026-11-18"`
- ID는 숫자(`long`). 프론트에서 문자열로 바꾸지 않는다.

### 성공 응답

봉투(wrapper) 없이 **데이터를 그대로** 반환한다.

| 상황 | 상태 코드 | 본문 |
|---|---|---|
| 조회 | 200 | 객체 또는 목록/페이지 |
| 생성 | 201 | 생성된 리소스 (최소 `{ "id": 1 }`) |
| 수정 | 200 | 수정된 리소스 |
| 삭제, 본문 없는 성공 | 204 | 없음 |
| 비동기 작업 접수 | 202 | `{ "analysisId": 1, "status": "FETCHING" }` |

예외: 공유 미리보기 `GET /api/og/**`(WP-12b R11)는 미리보기 봇에게 주는 `text/html` OG 메타 페이지라 JSON이 아니고, 볼 수 없는 대상도 에러 없이 사이트 기본 HTML(200)을 준다 (있는지 구분 불가, spec AC26).

### 페이지 응답

요청: `?page=1&size=20` (page는 1부터, size 기본 20, 최대 100)

```json
{ "items": [ ... ], "page": 1, "size": 20, "total": 134 }
```

### 실패 응답

```json
{ "code": "CONCEPT_404", "message": "개념 카드를 찾을 수 없습니다.", "details": null }
```

- `message`는 **사용자에게 그대로 보여 줄 수 있는 한국어 문장**.
- `details`는 선택. 검증 실패 시 `{ "필드명": "사유" }`.
- BE는 `@RestControllerAdvice`의 `GlobalExceptionHandler` 한 곳에서 이 형식으로 변환한다. 스택 트레이스는 응답에 넣지 않는다.

## 3. 에러 코드

형식: `<도메인>_<HTTP 상태 or 3자리 번호>`

| 접두어 | 도메인 |
|---|---|
| `COMMON` | 검증 실패(`COMMON_400`), 없는 주소(`COMMON_404`), 허용되지 않은 메서드(`COMMON_405`), 요청 크기 초과(`COMMON_413`: multipart 파일 10MB·요청 전체 12MB, JSON 본문 1MB), 지원하지 않는 Content-Type(`COMMON_415`), `/api/auth/*` 같은 IP 요청 한도 초과·동시에 받는 multipart 업로드 수(`app.multipart.max-concurrent`, FR-1e) 초과(`COMMON_429`, `Retry-After` 헤더, WP-2), 서버 오류(`COMMON_500`) |
| `AUTH` | 인증·토큰 (`AUTH_401` Access 토큰 없음/만료, `AUTH_403` 권한 없음, `AUTH_001` 로그인 실패, `AUTH_002` Refresh 무효·만료 → 다시 로그인) |
| `USER` | 회원, 프로필, 팔로우 (`USER_409` 이메일·닉네임 중복, `details`에 필드 · `USER_404` 없거나 탈퇴한 회원 · `USER_001` 탈퇴 시 비밀번호 불일치, `details.password` · `USER_002` 자기 자신 팔로우·언팔로우 · `USER_003` demo 프로필의 시연 계정 탈퇴(403, WP-2) · `USER_004` 가입 초대 코드가 없거나·틀리거나·만료·취소·소진(400, `details.inviteCode`, WP-3) · `USER_005` 시연 계정의 비밀번호 변경(403, WP-3)) |
| `INVITE` | 가입 초대 코드 관리 (WP-3. `INVITE_404` 관리자 취소 대상 코드가 없음) |
| `ANALYSIS` | 분석 요청·파이프라인 (`ANALYSIS_404` 없는·남의·삭제된 분석(403 대신 404), `ANALYSIS_413` URL로 받은 저장소 압축 파일 상한 초과(업로드 초과는 `COMMON_413`), `ANALYSIS_415` 지원하지 않는 스택, `ANALYSIS_429` 일일 한도, 파이프라인 FAILED 사유 `ANALYSIS_400` 깨진 ZIP·루트 밖 경로·`ANALYSIS_500` 예기치 못한 오류·서버 재시작, `ANALYSIS_001` 그 분석의 파일이 아님(404), `ANALYSIS_002` 개요에 없는 API로 흐름 요청, `ANALYSIS_003` 분석당 흐름 6개 초과(WP-5), `ANALYSIS_409` 분석이 끝나기 전 흐름 요청, `ANALYSIS_005` 진행 중인 분석 삭제(409), `ANALYSIS_006` 완료되지 않은 분석 공개·비밀 링크 만들기(409), `ANALYSIS_007` 구조 그래프 동시 계산 상한이 차서 기다려도 자리가 나지 않음(503), `ANALYSIS_008` ZIP이거나 FAILED가 아닌 분석 재실행(409), `ANALYSIS_009` 분석이 DONE이 아닐 때 파일 설명 요청(409, F-28b), `ANALYSIS_010` 이미 설명이 있는 파일의 설명 요청(409, F-28b), `ANALYSIS_011` 오늘 파일 설명 하루 한도 소진(429, F-28b, 409보다 뒤), `ANALYSIS_012` 분석의 활성 비밀 링크가 이미 5개(409, WP-1), `ANALYSIS_013` 그 분석의 비밀 링크가 아님(404, WP-1), `ANALYSIS_019` 실행 흐름 FAILED 다시 시도 3회 소진(429, WP-2), `ANALYSIS_020` 이미 끝난(DONE·FAILED) 분석 취소(409, WP-4), 취소한 분석의 FAILED 사유 `ANALYSIS_021`(상태 응답 errorCode로만, WP-4), 저장소는 있는데 고른 브랜치가 없는 FAILED 사유 `ANALYSIS_022`(상태 응답 errorCode로만, WP-4 AC22), 분석이 끝나기 전 코드 검색·Markdown 내보내기 `ANALYSIS_031`(409, WP-11), 실행 흐름 회원 하루 한도 소진 `ANALYSIS_032`(429, #458), 선택 단원(FR-1d "내가 고른 코드") 하루 3개 소진 `ANALYSIS_038`(429, KST·실패 제외), 저장소 URL 수집 실패 사유 `ANALYSIS_004` 저장소 없음·비공개(404)·`ANALYSIS_502` 저장소에서 받지 못함·`ANALYSIS_503` 저장소 서비스 요청 한도 · `ANALYSIS_039` 다 끝난 전체 해설을 다시 채우기(409) · `ANALYSIS_040` 한 분석에서 다시 채우기 10번을 다 씀(429)) |
| `CONCEPT` | 개념 카드, 리뷰, 찜 (`CONCEPT_404` 없거나 공개되지 않은 카드, `CONCEPT_001` 수정·삭제할 내 리뷰 없음, `CONCEPT_409` 같은 카드에 두 번째 리뷰, `CONCEPT_002` 관리자 카드 이름 중복, `CONCEPT_003` 공개·숨김 카드를 DRAFT로 되돌리거나 삭제, `CONCEPT_004` 오늘 내 말로 설명 피드백 하루 한도 소진(429, WP-7b), `CONCEPT_005` 카드마다 내 문항 20개 초과(409, WP-7b), `CONCEPT_006` 없는·남의·지운 내 설명(404, WP-7b), `CONCEPT_007` 없는 트랙 key(404, UX-7)) |
| `NCS` | NCS 능력단위·공공데이터 동기화 (K-2a. `NCS_404` 없는 능력단위 코드 · `NCS_001` 서버에 공공데이터 인증키가 없어 동기화 불가(503) · `NCS_002` 공공데이터 API 오류·시간 초과·응답 형식 이상(502)) |
| `QUIZ` | 퀴즈 (`QUIZ_404` 없는 퀴즈·남의 분석 퀴즈·삭제된 분석 퀴즈, 내 분석이지만 퀴즈 없음 · `QUIZ_400` 문항마다 정확히 한 번씩 답하지 않은 제출 · `QUIZ_409` 다시 만들 수 없는 상태(분석 미완료, 퀴즈가 있거나 만드는 중) · `QUIZ_429` 분석당 퀴즈 다시 만들기 횟수 소진 · `QUIZ_001` 남의 풀이·다른 퀴즈의 풀이·없는 풀이 (L-1b)) |
| `INTERVIEW` | 면접 예상 질문 (I-1a. `INTERVIEW_409` 분석이 DONE이 아님·이미 만드는 중(PENDING)·피드백을 만드는 중인 답이 있음(I-1b) · `INTERVIEW_429` 분석당 DONE 다시 만들기 횟수 소진 · `INTERVIEW_003` FAILED 다시 시도 3회 소진(429, WP-2). 생성 실패 사유는 `LLM_502`·`LLM_503`·`ANALYSIS_500`) · 면접 답 피드백 (I-1b. `INTERVIEW_404` 없는·남의·삭제된 분석의 질문·답 · `INTERVIEW_001` 질문을 다시 만드는 중·그 질문에 PENDING 답이 있음·다시 시도할 답이 FAILED가 아님 · `INTERVIEW_002` 오늘 면접 답 피드백 하루 한도 소진(429, F-28a. 접수·다시 시도 모두, `INTERVIEW_001`보다 뒤)) |
| `PITCH` | 프로젝트 소개 자료 (I-2. `PITCH_409` 분석이 DONE이 아님·이미 만드는 중(PENDING) · `PITCH_429` 분석당 DONE 다시 만들기 횟수 소진 · `PITCH_001` 소개 자료가 DONE이 아닐 때 포트폴리오 내보내기 · `PITCH_002` FAILED 다시 시도 3회 소진(429, WP-2). 생성 실패 사유는 `LLM_502`·`LLM_503`·`ANALYSIS_500`) |
| `SPEECH` | 면접 음성 답 받아쓰기 (FR-1e. `SPEECH_400` 음성 파일 없음·빈 파일·webm·ogg·mp4·m4a 밖·녹음 길이 0 이하·180초 초과 · `SPEECH_413` 10MB 초과(multipart 상한에 먼저 걸리면 `COMMON_413`) · `SPEECH_429` 오늘 받아쓰기 하루 한도(20회, 성공만 셈) 소진 · `SPEECH_502` 받아쓰기 공급자 실패·공급자 없음(한도 차감 없음) · `SPEECH_409` 같은 회원의 받아쓰기가 진행 중인데 또 보냄(기다리게 하지 않음). 남의·없는 질문은 `INTERVIEW_404`, 비상 스위치·서비스 하루 토큰 상한은 `LLM_001`, 업로드가 한꺼번에 몰리면 `COMMON_429`) |
| `COVER_LETTER` | 자소서 검증 (WP-9. `COVER_LETTER_404` 없는·남의 검증(관리자도 같다) · `COVER_LETTER_409` 분석이 DONE이 아님·이 분석에 처리 중인 검증이 있음·복습 추가 대상이 DONE CHECK가 아님 · `COVER_LETTER_429` 오늘 자소서 확인 하루 한도(5회) 소진. 처리 실패 사유는 `LLM_502`·`LLM_503`·`ANALYSIS_500`) |
| `QA` | 코드 Q&A (WP-11 K2. `QA_429` 오늘 코드 질문 하루 한도(20회) 소진 · `QA_502` LLM 실패(질문은 FAILED, 한도에 세지 않음) · `QA_409` 같은 대화에 답을 기다리는 질문(WP-15, 한도에 세지 않음). 볼 수 없는 분석·파일·대화는 `ANALYSIS_404`, 진행 중은 `ANALYSIS_031`, 대화 10턴은 `COMMON_400`) |
| `CHANGES` | 이번 버전에서 바뀐 부분 (P-1b. `CHANGES_409` 분석이 DONE이 아님 · `CHANGES_400` 비교할 수 없는 버전(같은 프로젝트·내 것·완료·이 분석보다 먼저인 분석이 아님, 기준 없이 줄 차이 요청, WP-11)) |
| `REVIEW_PLAN` | 복습 계획 (`REVIEW_PLAN_404` 없는 계획·남의 계획·공개되지 않은 카드의 계획 · `REVIEW_PLAN_409` 그 카드의 TODO가 이미 있음, 같은 날짜의 계획이 있음, 되돌릴 때 다른 TODO가 있음 · `REVIEW_PLAN_002` 이미 평가한 복습을 다시 평가, 평가로 끝내지 않은 계획을 되돌림, 다음 회차가 이미 평가됨 · `REVIEW_PLAN_003` 날짜가 아직 오지 않은 복습을 평가, WP-7) |
| `POST` | 게시글, 댓글 (`POST_404` 없는 글, `POST_403` 남의 글 수정·삭제(형식 검증보다 먼저), `POST_001` 첨부할 수 없는 분석(남의·미완료·삭제·없음 구분 안 함), `POST_002` 첨부할 수 없는 개념 카드, `POST_003` 없는 댓글·경로의 글에 속하지 않는 댓글, `POST_004` 남의 댓글 수정·삭제(글 작성자여도, 형식 검증보다 먼저. ADMIN은 삭제만 됨, WP-13b), `POST_005` 내 글·댓글 신고(WP-13b A2)) |
| `TEAM` | 팀, 초대 코드, 멤버, 공유 분석, 팀 목표, 팀 프로젝트·담당 폴더, 팀 현황·피어 질문 (`TEAM_404` 없는 팀·내가 멤버가 아닌 팀 · `TEAM_403` 팀원이 팀장 전용 작업(형식 검증보다 먼저) · `TEAM_001` 유효하지 않은 초대 코드(404) · `TEAM_409` 이미 가입한 팀 · `TEAM_002` 팀 인원 10명 가득 참(409) · `TEAM_003` 1인 5개 팀 초과(409, `TEAM_002`보다 먼저) · `TEAM_005` 내보내거나 팀장을 넘길 대상이 그 팀 멤버가 아님(404) · `TEAM_006` 팀에 공유되지 않았거나 삭제된 분석(404) · `TEAM_007` 이미 팀에 공유한 분석(409) · `TEAM_008` 팀 공유 분석 10개 초과(409) · `TEAM_009` DONE이 아니거나 퀴즈 없는 분석 공유(409) · `TEAM_010` 공유한 사람·팀장이 아닌 팀원의 공유 해제(403) · `TEAM_011` 그 분석에 예정·진행 중 팀 목표가 이미 있음(409) · `TEAM_012` 팀 목표 20개 초과(409) · `TEAM_013` 없는·다른 팀의·삭제된 분석의 팀 목표(404) · `TEAM_014` 이미 팀에 등록한 저장소(409, 정규화 주소 기준) · `TEAM_015` 팀 프로젝트 3개 초과(409, `TEAM_014`보다 뒤) · `TEAM_016` 없는·다른 팀의 팀 프로젝트(404) · `TEAM_017` 만료된 팀 초대 코드(400, 만들거나 다시 만든 뒤 7일, WP-3) · `TEAM_018` 공유한 사람이 아닌 멤버(팀장 포함)의 내용 공개 변경(403, WP-10 K5) · `TEAM_019` 답을 기다리는 피어 질문 10개(409) · `TEAM_020` 받은 사람이 아닌 멤버의 답(403) · `TEAM_021` 없는·다른 팀의 피어 질문(404) · `TEAM_022` 보낸 사람이 아닌 멤버의 질문 삭제(403) · `TEAM_023` 공개 수준 DETAIL이 아닌 남의 상세 현황(403, WP-10 서랍) · `TEAM_024` 남의 개인 레이더(403, FR-1h) · `TEAM_025` 분석 연결을 켜지 않은 팀 프로젝트에 GitHub 아이디 입력(409) · `TEAM_026` GitHub 저장소가 아니거나 흐름 단계 파일이 없어 만든 사람 자동 불러오기 불가(409) · `TEAM_027` GitHub 호출 한도(시간당, 토큰이 없으면 60회)·오류(503). 팀장의 떠나기는 WP-3부터 위임이고 자기 자신 내보내기·넘기기는 `COMMON_400`) |
| `LLM` | LLM 호출 실패·한도 (`LLM_503` 폴백까지 모두 응답 없음·비상 스위치·서비스 전체 하루 상한, `LLM_502` 재시도 후에도 응답 형식 오류. 둘 다 내부용 → 파이프라인 단계 FAILED · `LLM_001` 비상 스위치·서비스 전체 하루 상한으로 AI 요청 접수 거절(503, WP-2. 실행 흐름·면접 질문·소개 자료의 FAILED 다시 시도 포함, WP-2b)) |
| `CHALLENGE` | 학습 챌린지, 참여 (`CHALLENGE_404` 없는 챌린지 · `CHALLENGE_001` 시작한 챌린지의 목표 유형·목표값·시작일 변경(409) · `CHALLENGE_002` 종료된 챌린지 참여·취소(409) · `CHALLENGE_003` 달성한 챌린지 참여 취소(409)) |
| `NOTIFICATION` | 헤더 알림 (NT-1. `NOTIFICATION_404` 없거나 남의 알림(구분하지 않는다)) |
| `PROJECT` | 프로젝트·버전 (`PROJECT_404` 없거나 남의 프로젝트, 분석을 모두 삭제한 프로젝트(존재를 드러내지 않는다) · `PROJECT_409` 진행 중인 분석이 있어 지우거나 합칠 수 없음(WP-11)) |

"형식 검증보다 먼저"(`POST_403`·`POST_004`·`TEAM_403`)에서 형식 검증은 **읽힌 본문의 필드 값 검증**(Bean Validation·Service 검증)을 말한다. 본문을 객체로 읽지 못하는 경우, 곧 본문이 없거나 JSON `null`·객체가 아닌 루트(`[]` 등), 깨진 JSON, 필드 타입 불일치(숫자 필드에 `"abc"` 등)는 권한 확인 전에 실패하므로 권한 없는 사람에게도 400 `COMMON_400`(`details` 없음)이 먼저 나간다 (본문 1MB 초과는 413 `COMMON_413`, JSON이 아닌 Content-Type은 415 `COMMON_415`). 이 순서를 지키려고 숫자 필드를 문자열로 받지는 않는다 (#96). 날짜·게시판 종류(`boardType`)처럼 형식 오류를 필드별 `details`로 알려야 하는 값만 문자열로 받아 Service에서 파싱한다.

새 코드는 spec의 "API 계약 > 에러" 표에 먼저 적고 구현한다.

## 4. 인증

- 헤더: `Authorization: Bearer <accessToken>`
- Access 만료 시 401 + `AUTH_401` → FE 인터셉터가 `/api/auth/refresh` 후 1회 재시도 (`AUTH_001`·`AUTH_002`·`/api/auth/*` 요청은 재시도하지 않음). `responseType: 'blob'` 요청(파일 내려받기)도 같다: 인터셉터가 오류 본문(JSON Blob)을 먼저 객체로 바꾼다 (I-2, PR #342 Codex). 공개 GET도 `Authorization`을 **보냈는데** 만료·위조면 비회원으로 내리지 않고 401이다(봇용 `/api/og/**` 제외, `SecurityConfig.REJECT_INVALID_TOKEN_GET_PATHS`, #376). 재발급까지 실패하면 GET은 로그인 상태를 지우고 토큰 없이 한 번 더 요청해 비회원 화면을 보이고, 그 요청도 401이거나 GET이 아니면 로그인 화면으로 보낸다
- Access 토큰(30분)은 FE 메모리에만 둔다. Refresh 토큰(14일, 회전)은 **HttpOnly 쿠키** `refresh_token`(`SameSite=Strict; Path=/api/auth`)으로만 주고받고 DB에는 SHA-256 해시만 저장한다. 앱 시작 시 refresh로 세션을 복원한다. 상세는 `docs/specs/F-02-login-jwt.md` 1절

## 5. 네이밍

| 대상 | 규칙 | 예 |
|---|---|---|
| DB 테이블·컬럼 | snake_case, 테이블 복수형 | `concept_reviews.user_id` |
| Java 클래스 | PascalCase + 역할 접미어 | `ConceptController`, `ConceptService`, `ConceptMapper`, `ConceptResponse` |
| Java DTO | `XxxRequest` / `XxxResponse` (record) | `SignupRequest` |
| Vue 컴포넌트 | PascalCase, 화면은 `XxxView.vue` | `ConceptCard.vue`, `ConceptDetailView.vue` |
| FE API 함수 | 동사 + 리소스, camelCase | `fetchConcepts`, `createReview` |
| Pinia store | `useXxxStore`, 파일은 `xxx.js` | `useAuthStore` in `stores/auth.js` |
| 브랜치 | `feature/F-xx-slug`, `fix/F-xx-slug`, 로드맵 항목(`docs/로드맵.md`)이면 `feature/<항목 ID>-slug`, follow-up 이슈만 처리하면 `feature/issue-<번호>-slug` | `feature/F-05-analysis-request`, `feature/K-3a-seed-check`, `feature/issue-26-endpoint-case` |

## 6. 커밋 메시지

`타입(범위): 요약` — git `commit-msg` hook이 검사한다.

- 타입: `feat` `fix` `refactor` `test` `wip` (범위 필수) / `docs` `chore` (범위 생략 가능)
- 범위: `F-xx` (기능 ID. 분할 spec은 `F-05a`·`F-05b`처럼 소문자 접미사), 로드맵 항목 ID (`docs/로드맵.md`, `K-3a`·`P-1a`·`HP-3`처럼 대문자 1~4자-숫자 1~2자리-소문자·숫자 0~2자. PR 제목도 같다), `common` (여러 기능에 걸친 공통 코드), `harness` (하네스·도구)
- 예: `feat(F-05): 분석 요청 API 추가`, `wip(F-05): 교대 체크포인트`, `chore(common): Spotless 설정`
- `wip`가 아닌 커밋은 스테이징된 영역(backend/frontend/하네스)의 **빠른 검사**(포맷·린트·관련 테스트, `verify.mjs --staged`)가 통과해야 커밋된다. 관련 테스트는 바뀐 클래스 이름으로 시작하는 테스트(없으면 같은 패키지), `vitest related`, 바뀐 모듈을 import하는 하네스 테스트다 (`scripts/lib/related.mjs`).
- push 전에는 `pre-push` hook이 이번 push에서 develop과 달라진 영역의 **전체 검증**(`verify.mjs be|fe|harness|seed`)을 돌린다. `seed`(시드 예제 검사 `seedExampleTest`, 약 2분 30초)는 `be` 테스트에서 빠져 있고 카드 원본(`data/seed`·`datasets.json`)·예제 검사기·`backend/build.gradle`이 바뀐 push에서만 돈다(커밋 hook 빠른 검사는 `build.gradle`만으로는 돌리지 않음). CI는 항상 `be seed`를 돈다 (12-01). tip 커밋이 `wip`면 건너뛰고(교대 push), 깨끗한 작업 트리에서 통과한 커밋(`.harness/verified.json`) 뒤로 어느 영역도 읽지 않는 문서(`docs/**/*.md` 중 로드맵·NOW 밖)만 바뀌었으면 다시 돌리지 않는다(예: 전체 검증 뒤 결정로그·산출물 커밋만 더한 push는 BE를 다시 돌지 않음. 코드·설정·데이터가 하나라도 바뀌면 그 영역을 다시 돈다). 하네스 영역이 로드맵·NOW만으로 걸렸으면 그 문서를 읽는 하네스 테스트만 돈다(`verify.mjs harness --tests scripts/test/<이름>.test.mjs`, 설정 파일은 전체). 바뀐 파일은 이름 바꾸기의 원래 경로도 본다 (#302). 같은 PC에서 Gradle이 겹치면 `.harness/gradle.lock`으로 차례를 기다린다. `main`·`develop`으로 가는 push(삭제 포함)는 사람의 push도 pre-push가 거부한다. 검증은 작업 트리에서 돌므로, 검증할 커밋이 HEAD가 아니거나(다른 브랜치를 push) 그 영역에 커밋 안 된 변경이 있으면 거부한다. Claude가 push할 때는 전체 검증(BE 약 3분)이 Bash 기본 제한 2분을 넘을 수 있으니 `timeout` 600000으로 실행하거나 직전에 `verify.mjs`를 돌려 둔다(통과 기록이 있으면 다시 돌지 않는다).

## 7. Pull Request (GitHub)

- 대상: `feature/*` → `develop`. `main`은 제출 때 `develop` → `main` PR로 한 번 갱신한다 (사람이 한다). 그 전까지 `main`에는 소스가 없어 개발·실행·배포 모두 `develop`을 쓴다.
- **제목은 커밋 메시지와 같은 형식** `타입(F-xx): 요약` (CI가 검사한다).
- 본문은 `.github/pull_request_template.md`를 채운다 (`/pr-review`가 생성).
- **로드맵 상태는 PR 본문으로 계산한다** (R-1, `docs/로드맵.md`). 이 PR이 끝내는 항목을 `Roadmap: K-3a`(여러 개는 쉼표, 일부만이면 `Roadmap: T-1 (일부)`) 한 줄로 적는다. 머지되면 ✅, 열린 PR·일부·이름에 ID가 든 브랜치는 🔨로 보인다. 로드맵 밖 작업이면 그 줄을 지운다. 일정(기간·의존·넘겨주는 시점)을 바꿀 때는 `docs/로드맵.md` 표만 고친다 (상태 칸은 없다).
- **리뷰는 reviewer 에이전트(`/pr-review`)와 Codex 봇이 한다.** 사람 리뷰 승인은 받지 않는다.
- **CI가 초록이고 Codex가 COMPLETE일 때만** 영역 오너(PR 작성자 본인)가 머지한다. 예외: `docs/`만 바꾸는 주간 `/progress` PR은 Codex 재리뷰를 기다리지 않고 CI 초록이면 머지한다(자동 리뷰에 지적이 달리면 읽고 판단한다). develop 대비 문서만 바꾼 PR의 "Codex" 체크는 리뷰가 없거나 실패해도 ✅ "문서만 PR, Codex 생략"으로 표시된다(#165). head 커밋에 남은 Codex 지적이 모두 P2이고 각각 `follow-up` 이슈로 넘겨 스레드에 이슈 번호를 답했으면 `node scripts/codex-review.mjs <PR> --resolve`로 이관 완료를 표시한다(PR 설명 "후속 작업"에 기록). wip 커밋이 섞여 있으면 **Squash and merge**.
- **공통 코드**(SecurityConfig, GlobalExceptionHandler, 공통 응답·ErrorCode, FE 라우터·레이아웃·공용 컴포넌트·api 클라이언트, 빌드 설정)를 바꾼 PR은 본문에서 상대를 @멘션한다 (A `@whans1996`, B `@JoonseobKim`).
- **develop 동기화**: 상대 PR이 먼저 머지되면 `git merge origin/develop`으로 받는다 (rebase·force push 금지). Claude 세션에서는 세션 시작 hook과 `peer-watch` hook(10분 간격)이 fetch 직후 자동으로 합친다 (`scripts/lib/sync.mjs`): ① 다른 PC가 push한 내 브랜치 커밋(보호 브랜치는 fast-forward만) ② 기능 브랜치(`feature/`·`fix/`)면 origin/develop ③ 체크아웃하지 않은 로컬 `develop`·`main`을 origin으로 fast-forward(작업 트리와 무관해 커밋 안 된 변경이 있어도 한다. 로컬에만 있는 커밋이 있으면 건드리지 않고 알린다). fetch는 `--prune`으로 지워진 원격 브랜치를 정리한다. 추적 파일에 커밋 안 된 변경이 있거나 병합 중이면 미루고 알리며, 충돌하면 `merge --abort`로 되돌리고 충돌 파일을 알린다. 병합으로 `frontend/package*.json`이나 `backend`의 Gradle 설정이 들어오면 `npm ci`·bootRun 재시작을 ⚠️로 알린다. 병합 커밋은 push하지 않는다(다음 push 때 함께). PC별로 끄려면 `git config vibenote.autoSync false`. 머지 전에 한 번 더 합치고 CI 초록을 확인한다. `docs/api/openapi.json`이 충돌하면 한쪽을 고른 뒤 BE 테스트(`OpenApiExportTest`)로 다시 생성한다. Flyway 번호가 겹치면(CI `check-migrations`) develop에 없는 내 파일만 `git mv`로 다음 번호로 바꾼다.
- **리뷰 지적 처리 기준**: 같은 PR에서 고치는 것은 spec 수용 기준이나 보안 기준(인증·인가, 비밀 누출, 경로 조작, 주입, 서비스 중단)을 깨는 지적만이다. 그 밖의 지적은 `follow-up` 라벨 이슈로 넘기고 PR 댓글로 이슈 번호를 답한다. 같은 주제로 재리뷰를 2회 했는데 또 지적이 나오면 사람이 정한다.
  - **하네스 가드는 실수 방지 장치이고 보안 경계가 아니다** (#249, 결정로그 11-27). `guard-bash`·`guard-files`는 셸 명령을 문자열로 짐작해 AI가 평소 쓰는 명령(`cat .env`, 루트 재귀 `grep -r`, `git add .env` 등)이 비밀·eval 데이터를 건드리는 실수를 막는다. 최종 방어선은 비밀이 저장소 밖(`~/.vibenote/.env`)에 있다는 점과 `permissions.deny`, commit-msg·pre-push hook, 브랜치 보호, GitHub push protection이다. 그래서 인용·이스케이프·변수·글롭·별칭을 조합해 일부러 판정을 피하는 **표기 변형 우회**는 P1(보안 기준)이 아니라 P2로 보고, 같은 PR에서 고치지 않는다. AI가 평소 쓸 법한 명령이 새는 경우만 고친다. Codex에도 저장소 루트 `AGENTS.md`로 같은 기준을 알린다.
  - **사람이 Codex 루프를 멈출 때**: 리뷰가 수렴하지 않아 사람이 Codex 없이 머지하기로 하면 결정로그에 한 줄 남기고 PR에 `codex-stopped` 라벨을 붙인다. Stop hook `codex-loop`은 그 PR에 재요청을 지시하지 않는다(라벨을 떼면 다시 본다). 이때는 CI 초록이면 머지한다. 라벨은 사람만 붙인다(GitHub 화면이나 `! gh pr edit <번호> --add-label codex-stopped`. AI가 붙이는 명령은 가드가 막는다). 멈춘 뒤 코드를 더 바꾸면 라벨을 떼고 다시 판단한다.
- **후속 작업은 GitHub Issues(`follow-up` 라벨)로 관리한다.** NOW 파일·spec·PR 설명에는 이슈 번호만 적는다. 만들 때 `area:*` 라벨과 담당자를 함께 단다(9절, 본문 형식은 `.github/ISSUE_TEMPLATE/follow-up.md`).
  - **차단**: 누군가의 작업(커밋·머지·다음 기능)을 막는 이슈에는 `blocker` 라벨을 더한다(`follow-up`과 함께). 세션 시작 배너는 영역과 무관하게 차단 이슈를 🔴로 맨 앞에 보여 주고, `/pickup`·`/spec`은 차단 이슈가 열려 있으면 멈추고 사용자에게 묻는다. 해결되면 닫고, 막지 않게 되면 라벨만 뗀다.
  - **넘겨받을 일**(#314): 로드맵 넘겨주기의 주는 쪽이나 공통 작업을 마친 PR은 받는 쪽이 할 일을 `handoff` 라벨 이슈(`follow-up`·받는 쪽 `area:*`와 함께, 받는 사람에게 할당)로 남긴다. 본문에는 실행 순서·주의·완료 처리·시작 가능일(또는 그 문서 링크)을 적는다. 받는 사람의 세션 시작 배너와 `/pickup` 맨 위 "📥 나에게 넘어온 것"에 끝난 넘겨주기(주는 쪽 PR 머지 뒤 3일), 이 이슈, 나를 @멘션한 상대 머지 PR(마지막으로 보여 준 세션 시작 뒤 것, 최대 3일. HTML 주석·코드 안의 @은 세지 않는다)이 함께 보인다. 점검 절차는 `/pr-review` 10단계.
  - **지표 기록**(#181): `harness-metrics` 라벨의 닫히고 잠긴 이슈 하나(#349)에 PC마다 그 PC 계정의 댓글 하나로 가드 차단·토큰의 날짜별 요약을 남긴다. `/handoff`·`node scripts/weekly.mjs --record`가 자동으로 고치고 `/progress`의 weekly가 모은다. 손으로 고치거나 다시 열지 않는다.
  - **순환**: 세션 시작 배너와 `/pickup`이 차단·내 영역·공통·분류 필요 이슈를 보여 주고, `/spec`은 그 기능에 흡수할 이슈를 spec "관련 이슈"에 적고, `/progress`는 영역별 열림·7일 넘음을 점검한다. 기능 사이 남는 시간에는 내 영역 이슈를 `feature/issue-<번호>-slug` 브랜치에서 처리한다. 이슈 브랜치는 spec 대신 이슈 본문 "제안"을 수용 기준으로 삼고(실패하는 테스트부터), 커밋 범위에는 이슈의 원래 기능 F-xx(없으면 `common`·`harness`)를 쓰며, `/pr-review`의 PR 설명 파일은 `.harness/pr-issue-<번호>.md`로 한다.
  - **닫기**: 해결 PR 본문 "해결 이슈"에 이슈마다 `Closes #n`을 적는다. develop은 기본 브랜치가 아니라 GitHub가 닫지 않으므로 `close-issues` 워크플로가 develop 머지 때 닫는다. 다음 PR에서 닫을 이슈는 `Refs #n`으로 적고, 키워드를 안내 문장에 써야 하면 백틱으로 감싼다 (코드 표기·코드 블록·HTML 주석 안은 닫지 않는다, 12-09 #442가 안내 문장으로 #366·#111을 닫았다). 고치지 않기로 하면 이유를 댓글로 남기고 `gh issue close <n> --reason "not planned"`.
- **완료 표시(spec DONE)는 머지 전 마지막 커밋으로 PR 안에서 한다.** 머지 후 정리 PR은 만들지 않는다. 같은 커밋에서 **자기 항목 행과 재조정한 뒤 항목**의 `docs/로드맵.md`·WBS(04)·간트(05) 날짜를 실제로 고친다(끝 = 머지 예정일 KST. 머지일이 다르면 다음 `/pickup`이 다음 브랜치 첫 커밋으로 바로잡는다). 상대 항목 행은 고치지 않아 충돌을 줄인다. `docs/진행현황.md` 집계는 주간 `/progress` docs PR이 develop 기준으로 맞춘다 (11-19 결정을 11-27에 고침: 일정은 바로 반영).
- **바뀌면 그 즉시 관련 문서를 모두 고친다** (11-27): 담당·넘겨주기·일정·범위·규칙·이슈 흡수처가 바뀌면 같은 PR에서 그 사실이 적힌 문서·산출물·이슈를 모두 고친다 (목록은 `CLAUDE.md` 작업 흐름). PR 설명 "후속 작업"으로 미루지 않는다.
- API를 바꾼 PR은 `docs/api/openapi.json` 변경을 포함해야 한다 (CI가 불일치를 실패 처리).
- GitLab(lab.ssafy.com)은 최종 제출 전용이다. 개발 중에는 push하지 않는다.

## 8. API 문서 (Swagger)

- 모든 Controller에 `@Tag`, 모든 엔드포인트에 `@Operation(summary)`과 에러 `@ApiResponse`, 모든 요청·응답 DTO 필드에 `@Schema(description, example)`를 단다.
- Tag 이름은 한국어 도메인 이름으로 통일한다: `인증`, `회원`, `팔로우`, `피드`, `분석`, `개념 카드`, `퀴즈`, `복습 계획`, `추천`, `커뮤니티`, `팀`, `챌린지`, `알림`, `관리자`, `공유 미리보기`(WP-12b, 분석·회원에 걸친 OG HTML 한 컨트롤러), `샘플 체험`(WP-4, 비회원 샘플 분석 목록·샘플 퀴즈), `뉴스`(FR-1f, 개발 뉴스 목록).
- 정본은 테스트가 추출하는 `docs/api/openapi.json`이다. 제출용 REST API 명세(`docs/산출물/07-REST-API-명세.md`)는 제출 단계에 이 파일에서 생성한다 (`node scripts/export-api-doc.mjs`, 주간 `/progress`·제출 전. HP-5).

### E2E 스모크 선택자 (V-3)

- 시연 6장면 E2E(`scripts/lib/demo/scenes.mjs`)는 역할·접근성 이름(`getByRole`·`getByLabel`)을 먼저 쓰고, 그것으로 안정적으로 못 고르는 곳은 화면이 이미 단 `data-*` 속성(`data-action`·`data-section`·`data-message` 등)을 쓴다. 그래서 **이 속성과 버튼·영역의 접근성 이름을 바꾸면 E2E가 깨질 수 있다**: 바꾼 PR은 `node scripts/demo.mjs --ci`(또는 CI `E2E 스모크` job)로 확인하고 `scenes.mjs`를 같이 고친다. 새로 달아야 하면 `data-e2e`를 쓴다.
- 장면 안의 기다림은 화면 조건(요소·속성·글자·분석 DONE)으로만 한다. 고정 시간 기다림은 하네스 테스트가 막는다.

## 9. 병렬 개발 경계 (11-19)

- **영역 정본은 `.github/CODEOWNERS`**다. 한 사람만 적힌 경로는 그 사람 영역, 두 사람이 적힌 경로는 공통이다. 새 도메인 패키지나 FE 폴더를 만들면 같은 PR에서 한 줄 추가한다. FE views·components는 도메인 폴더(`views/quiz/`, `components/community/` 등)에 둔다.
- 파일 영역 확인: `node scripts/owners.mjs <경로...>`, PR 전 `node scripts/owners.mjs --diff origin/develop`. Claude가 상대 영역·공통 파일을 고치면 `area-notice` hook이 알리고(차단하지 않음), 상대 NOW 파일은 `guard-files`가 막는다.
- **공통 기반은 A가 먼저 만든다** (결정로그 11-19): concept 도메인·Mapper·카드 응답 DTO, ErrorCode·ActivityType 도메인 블록, 라우터·nav 영역별 분리, 공용 컴포넌트, 관리자 레이아웃. B는 공통 기반 PR이 develop에 머지된 뒤 그 위에서 작업한다.
- **공통 enum·배열은 도메인 블록 안에만 추가한다** (ErrorCode, ActivityType, NotificationType, `PUBLIC_GET_PATHS`, `ConceptMapper` Java·XML). 블록은 `// ── 도메인 (영역 기능) ──` 주석으로 나누고 모든 항목 끝에 쉼표를 단다(enum의 `;`는 맨 아래 단독 줄). 파일 끝에 이어 붙이면 두 사람의 추가가 같은 줄에서 충돌한다.
- **FE 라우트·메뉴는 도메인 파일과 route 메타로 나눈다** (F-00b): route는 `frontend/src/router/routes/<도메인>.js`, 메뉴(위쪽 메뉴·휴대폰 아래쪽 메뉴, F-29b·UX-18)는 `meta.nav`, 관리자 메뉴는 `/admin` 자식의 `meta.adminNav`. 상세는 `frontend/CLAUDE.md`.
- **상대 테이블**은 상대 도메인의 Mapper·Service를 통해 읽는다. 쓰기(INSERT·UPDATE)는 그 테이블 주인의 Service만 한다. 필요한 메서드가 없으면 상대에게 요청하거나 PR에서 @멘션하고 최소로 추가한다.
- **push 시점**: `/implement` 체크포인트 커밋, spec 승인 커밋, `/handoff` 뒤에 feature 브랜치를 push한다. 상대의 세션 시작·peer-watch hook과 Mattermost 알림은 원격의 NOW 파일을 본다.
- **알림 경로**: Claude 세션 안(세션 시작 hook, 10분 간격 `peer-watch` hook. 둘 다 사람 화면에도 짧게 보인다), 상태 표시줄(`.claude/hooks/statusline.mjs`: 모델·PC·브랜치·컨텍스트 크기·5시간/7일 사용량, 내 PR의 CI·Codex, 다음 로드맵 항목, 넘겨주는 시점 D-n. PR·로드맵은 `.harness/status.json` 캐시를 `scripts/status-refresh.mjs`가 백그라운드로 2분·10분마다 채운다), Mattermost(`.github/workflows/notify.yml`, PR 열림·머지·NOW push). 급한 합의(공통 파일 동시 수정 등)는 Mattermost에서 직접 말한다.
- **동시 세션 레인** (12-04, #372, 기획서 7.8절 18): 같은 사람이 worktree(`.claude/worktrees/<레인>`) 여러 개에서 세션을 동시에 돌린다. 상한은 메인 포함 `scripts/lib/lanes.mjs`의 `MAX_SESSIONS`개다(기획서 7.8절 44). 레인마다 브랜치·NOW(`docs/handoff/NOW-<key>.<레인>.md`)·dev 서버 포트(`.harness/lane.json`, BE 8080+n·FE 5173+n, `bootRun`·`vite`·`ui-check`가 읽는다)를 따로 쓴다. 로컬 DB도 레인마다 `vibenote_<레인>`을 쓴다(`bootRun`이 처음 띄울 때 만든다. 두 레인이 서로 모르는 V 파일을 한 `flyway_schema_history`에 섞지 않게. PC마다 한 번 `GRANT ALL PRIVILEGES ON \`vibenote\_%\`.* TO 'vibenote'@'localhost'`, `docs/환경설정.md` 0절). 세션은 자기 작업 트리만 고친다: `guard-files`가 상대 NOW·내 다른 세션 NOW와 **다른 작업 트리(메인·다른 레인) 아래 쓰기**를 절대 경로로도 막는다. 메인 작업 트리에서 다른 레인 브랜치로 `git switch`하지 않고, **다른 작업 트리 폴더로 `cd`하지 않는다** (hook이 세션을 cwd의 작업 트리로 판정하므로 그 트리의 NOW·변경으로 체크포인트를 본다. 작업 트리를 옮기는 것은 EnterWorktree나 새 세션으로만). 모든 hook은 `.claude/hooks/run.mjs <이름>`으로 불려 세션 cwd의 작업 트리 hook으로 넘긴다. 넘기는 곳은 `git worktree add`로 등록된 같은 저장소의 작업 트리뿐이다(`.git` 파일만 위조한 폴더는 넘기지 않는다). 넘겨받은 가드가 실행되지 못하면 통과가 아니라 차단한다. eval 블라인드는 레인 세션에서도 메인 작업 트리의 `data/raw/eval`을 막는다. 레인의 `frontend/node_modules`는 메인의 것이므로 **레인에서 `npm install`·`npm ci`를 하지 않는다**(메인 node_modules가 바뀐다. 의존성을 바꾸는 항목은 메인 작업 트리에서 한다). Vite·Vitest 캐시는 레인마다 `frontend/.vite`에 둔다(`vite.config.js` `cacheDir`, eslint·gitignore 제외. frontend 밖에 두면 Vitest가 묶은 의존성이 `vue`를 못 찾는다). 쿠키는 포트를 가리지 않으므로 레인 dev 서버 프록시가 refresh 쿠키를 `refresh_token_<레인>`으로 바꿔 둔다(`frontend/scripts/laneCookie.mjs`, 메인·레인 로그인이 서로 덮어쓰지 않게). `lane.mjs done·prune`은 squash 머지도 머지로 본다(조상·트리 비교·GitHub 머지 PR). 서브에이전트 격리 worktree(`.claude/worktrees/agent-*`)는 세션 수·상한에 넣지 않는다. 레인 만들기·정리(`node scripts/lane.mjs new·open·done·prune`)는 사람 승인 뒤에만 한다 (허용 목록에 없어 실행마다 권한 프롬프트, 세션 시작·`/pickup`이 후보를 제안하고 AskUserQuestion으로 묻는다). 맨 `git worktree remove`는 가드가 막는다(레인 `frontend/node_modules`는 메인으로 이은 junction). PC당 하나인 상태(`pc.json`·`env-check.json`·가드 지표)는 메인 작업 트리 `.harness`에 둔다. 레인 NOW 변경도 Mattermost로 알리고(`notify.mjs`, "· 레인 <이름>"), 세션 시작·`peer-watch`의 상대 NOW 요약과 "develop에 머지 안 된 내 다른 브랜치"(#54)도 레인 NOW를 본다(`peer.mjs`, #373). 절차는 `/lane` 스킬.
- **세션 시작 시간 예산**: 세션 시작 hook은 제한(15초)을 넘기면 출력이 통째로 버려지므로 11초 예산 안에서 fetch → 자동 병합 → gh 조회(이슈·로드맵·환경) → 내 원격 브랜치 조회 순으로 남은 시간을 보고 건너뛰며, 건너뛴 것은 ⚠️로 알린다 (`scripts/lib/budget.mjs`, peer-watch도 같다).
- **git 사용자 이름**: PC마다 `user.name`을 그 PC의 GitHub 계정(`scripts/lib/pcs.json` `github`)과 같게 둔다. 다르면 세션 시작 환경 점검이 ⚠️로 알린다. peer-watch는 develop의 PR 병합 커밋 작성자로 내 머지인지 판정하므로 git 이름이 달라도 내 다른 PC의 머지를 상대 변화로 알리지 않는다. 병합 커밋 작성자는 GitHub 프로필 Name(비어 있으면 계정)이라, 프로필 Name을 계정과 다르게 정하면 내 머지도 상대 변화로 알린다(안전한 쪽). 그래서 프로필 Name은 비우거나 계정과 같게 둔다.
- 이슈 라벨: `area:A`, `area:B`, `area:common`을 `follow-up`과 함께 단다. 이슈 담당은 라벨의 영역 오너다 (공통은 만든 사람. 고치는 사람이 따로 있으면 그 사람도 담당에 넣는다). 하네스(`scripts/`·`.claude/`·hook) 이슈는 두 사람의 작업 흐름에 걸리므로 `area:common`이다 (파일 주인은 CODEOWNERS대로 A, 11-27). 만드는 명령: `gh issue create --label follow-up --label area:<A|B|common> --assignee @me` (내 영역 라벨은 `node scripts/stamp.mjs --area`). 세션 시작 배너는 area 라벨이 없는 이슈를 "분류 필요"로 센다.
