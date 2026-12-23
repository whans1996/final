# WP-1 공개 범위·보안

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #374, #377) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-1 (로드맵 트랙 `5 확장`, 12/05~12/06) |
| 우선순위 | 필수: V1·V2·T1·B9·N2·N7·N11·N12 (PR①) / 나중: B10·P11(+R3)·V3·V4·V5·V6 (PR②) |
| 영역 오너 | A 김동환 (공통 파일 `SecurityConfig`·`application*.yml`·`UserStatsMapper.xml`·`R__seed_demo_data.sql`, B 파일 `PostAnalysisAttachment.java`를 고치므로 PR에서 @JoonseobKim 멘션) |
| 관련 필수 요구사항 | 보안·권한(공개 범위), 배포 |
| 의존 spec | F-19(분석 관리·공개), F-28b(선별 밖 파일), T-1a(팀 프로젝트), F-20a·F-20b(팀·팀 이해도), F-03(프로필 통계), F-02(JWT) |
| 관련 이슈 | #356 (PR②에 `Closes #356`, PR①은 `Refs #356`) |
| 승인 | 김동환 2026-12-04 |

## 1. 목적

12/12부터 배포 서버가 공개 주소로 열리므로(초대 코드 가입, 비회원은 랜딩·샘플 공개 분석만, 기획서 7.8절 34), 그 전에 **남에게 보이면 안 되는 것이 보이는 경로**를 막고 **배포 프로필**을 안전하게 만든다.

- 팀 프로젝트가 같은 저장소 주소라는 이유만으로 팀원의 **비공개 분석** 정보(수준·버전·요청 시각·정답 수)를 보여 준다 (V1). 팀원 점수가 동의 없이 전원에게 보인다 (T1).
- 공개 분석은 선별 밖 파일(최대 2,000개, 설정 파일 포함) 원문까지 내준다 (V2). 비회원은 공개 분석도 못 본다 (B9).
- local 프로필로 공개 서버를 띄우면 저장소에 있는 개발 키로 JWT가 서명된다 (N2). 매퍼 DEBUG 로그에 코드 원문이 남고(N7), Swagger가 열려 있고(N11), 업로드 경로가 상대 경로다(N12).
- 특정인에게만 보여 줄 방법이 없다 (P11 비밀 링크).

정본 근거: 기획서 7.8절 결정 1·9·10·14·33·34, `docs/점검/2026-12-04-확장계획.md` 1.5절·1.11절 R3·R5, 2부 "공개 범위 점검"(V1~V6)·"팀·1인 프로젝트 점검"(T1)·"새로 찾은 보완점"(N2·N7·N11·N12).

### 1.1 PR 나누기 (12-04 사용자 결정)

spec은 하나, PR은 둘이다. PR① 본문은 `Roadmap: WP-1 (일부)`(머지돼도 🔨로 남는다), PR② 본문은 `Roadmap: WP-1`을 쓰고, 로드맵 끝 날짜는 PR② 머지일이다.

| PR | 항목 | AC | 이유 |
|---|---|---|---|
| ① 필수 | N2·N7·N11·N12, V2(+공개 전 미리보기), B9, V1, T1 | AC1~AC14 | 높음 항목·O-1a 배포에 필요. WP-4 B3(비회원 샘플 체험)가 B9에 기댄다 |
| ② 나중 | B10, P11·R3, V3, V4, V5, V6 | AC15~AC23 | 12/14에 남으면 이 PR의 남은 항목만 T2로 간다 (7.8절 1) |

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_...()`. "남"은 로그인한 다른 회원, "비회원"은 토큰 없는 요청이다.

### PR① 필수

**배포 프로필 (N2·N7·N11·N12)**

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `prod` 프로필로 기동할 때 | JWT 키가 비었거나, 32바이트 미만이거나, 개발 키(`local-dev-only`를 포함)이면 / `app.jwt.refresh-cookie-secure`가 false이면 / `local` 프로필이 함께 켜져 있으면 / `app.upload-dir`이 절대 경로가 아니면 | 기동이 실패하고, 메시지에 어느 설정이 문제인지(값은 빼고 키 이름만) 나온다. 네 조건이 모두 맞으면 기동한다 |
| AC2 | `prod` 프로필로 떠 있을 때 | 로거 수준을 보고, `GET /v3/api-docs`·`GET /swagger-ui.html`을 요청하면 | `com.vibenote` 로거와 매퍼 로거(`com.vibenote.**.*Mapper`)에서 DEBUG가 꺼져 있다. 두 Swagger 주소는 404다. `local` 프로필은 지금과 같다(DEBUG·Swagger 켜짐) |

**공개 분석의 파일 범위 (V2·B9)**

| ID | Given | When | Then |
|---|---|---|---|
| AC3 | 회원 O의 공개·DONE 분석 A에 선별 파일 f1과 선별 밖 파일 f2가 있을 때 | 남 또는 비회원이 `GET /api/analyses/A/files/f2`를 요청하면 / `GET /api/analyses/A/files?selected=false`를 요청하면 | f2는 404 `ANALYSIS_001`(그 분석의 파일이 아님과 같은 응답)이고, 선별 밖 목록은 200 `[]`이다. f1은 200이다. 예외는 공식 샘플의 대표 흐름이 지나는 파일 하나뿐이다(UX-17 AC42). **O 본인**은 f2·선별 밖 목록을 지금처럼 받는다 (F-28b AC1·AC2 유지). (12-12 #468, 결정 D13) 파생 정보도 같다: 남·비회원이 받는 `GET /flows`·`/explanations`의 흐름 단계 중 지금 선별 파일이 아닌 것은 `path`·`symbol`·`fileId`·`layer`·줄 범위가 null이다(단계 이름·설명은 그대로). 만들 때 fileId가 없던 단계도 경로가 지금 선별 파일이면 남에게 보이고 `fileId`·`layer`가 붙는다(흐름을 만든 뒤 주인이 선별에 더한 파일, PR #479 Codex). O 본인에게는 만들 때 fileId가 붙지 않은 선별 밖 파일 단계에도 경로로 찾은 `fileId`·`layer`·줄 범위가 붙는다. 같은 응답의 웹 바깥 층(`webLayer`) 근거도 남에게는 선별 밖 파일 근거를 뺀다(W-1 AC7). 상세 `GET /api/analyses/A`의 `project`(묶인 프로젝트 이름·id)·`version`(커밋 sha·메시지)은 O 본인에게만 주고 남에게는 null이다. 분석 제목 대체·공개 목록에 쓰는 `projectName`(요청 때 이름)과 공개 저장소 `sourceUrl`은 그대로 준다 |
| AC4 | 비회원이 (토큰 없이) | 공개·DONE 분석 A의 `GET /api/analyses/A`, `/files`, `/files/{선별 파일}`, `/concepts`, `/flows`, `/structure`를 요청하면 | 모두 200이고 내용은 로그인한 남이 보는 것과 같다(메모 `null`). 비공개·진행 중·삭제·주인 탈퇴 분석이면 **404 `ANALYSIS_404`**(401이 아님)다 |
| AC5 | 비회원이 | 분석의 쓰기·주인 전용 API(`POST /flows`, `POST /files/{id}/explanation`, `PATCH /visibility`, `PATCH`, `DELETE`, `GET /status`, `GET /changes`, `GET /quiz`, `GET /api/analyses` 목록)를 요청하면 | 401 `AUTH_401`이다 (공개 GET 경로를 넓히지 않았음을 확인) |
| AC6 | 비회원이 | FE `/analyses/:id`를 열면 | 로그인 화면으로 보내지 않고 공개 분석을 보여 준다. 관리 패널·흐름 생성·파일 설명 요청·퀴즈 풀기 버튼은 보이지 않고, 상단에 "가입하고 내 코드로 분석하기" 안내가 있다. 404면 "볼 수 없는 분석이에요" 안내와 로그인 버튼을 보여 준다. 흐름 단계가 가리키는 파일이 선별 밖이라 `ANALYSIS_001`이면 "공개 범위 밖 파일이에요"를 보여 준다 |

**공개 전 미리보기 (V2, 결정 9)**

| ID | Given | When | Then |
|---|---|---|---|
| AC7 | 회원 O의 DONE 분석 A(선별 3개, 그중 1개에 `[REDACTED]` 2곳, 선별 밖 5개) | O가 `GET /api/analyses/A/visibility/preview`를 요청하면 | 200과 선별 파일 3개(경로·레이어·가린 값 수), `hiddenFileCount` 5, `redactedCount` 2를 받는다. 남·비회원은 404 `ANALYSIS_404`/401, DONE이 아니면 409 `ANALYSIS_006`("완료된 분석만 공개할 수 있습니다")이다 |
| AC8 | O가 분석 상세 관리 패널에서 | 공개로 바꾸는 스위치를 누르면 | 바로 PATCH하지 않고 확인 창이 열려 AC7 미리보기(남에게 보일 파일 목록, 가린 값 n개, "선별 밖 m개 파일은 남에게 보이지 않아요")를 보여 준다. "공개하기"를 눌러야 PATCH하고, 취소하면 스위치가 그대로다. 미리보기를 못 받으면 확인 창에 오류를 보이고 공개하지 않는다 |

**팀 프로젝트 참여 opt-in (V1)**

| ID | Given | When | Then |
|---|---|---|---|
| AC9 | 팀 T의 팀 프로젝트 P(저장소 U)에 멤버 M이 **참여를 켜지 않았고**, M에게 U의 비공개 DONE 분석이 있을 때 | 다른 멤버가 `GET /api/teams/T/projects/P`, `GET /api/teams/T/projects`를 요청하면 | M 행의 `analysis`·`lastAttempt`는 `null`, `modules` `[]`, `hasQuiz` false이고, 응답 어디에도 그 분석의 id·수준·버전·시각·정답 수가 없다. `analyzedMemberCount`·`solvedMemberCount`·레이어·능력단위 합계에도 들어가지 않는다 (지금 테스트가 없는 경로, 점검 문서 V1) |
| AC10 | 멤버 M이 | `PUT /api/teams/T/projects/P/participation`을 하면 / `DELETE`를 하면 | 켜면 200 `{"participating": true}`이고 그때부터 M의 U 최신 DONE 분석(공개 여부 무관)이 기준 분석이 된다(T-1a AC7·AC8 규칙). 끄면 204이고 AC9 상태로 돌아간다. 두 번 켜도 200(멱등). 멤버가 아니면 404 `TEAM_404`, 없는 팀 프로젝트면 404 `TEAM_016`이다. 상세 응답 `me.participating`이 상태를 준다 |
| AC11 | M이 참여를 켠 팀 T에서 | M이 팀을 떠나거나, 팀장이 M을 내보내거나, M이 탈퇴하면 | M의 T 안 참여 행이 모두 지워진다. 다시 가입해도 참여는 꺼진 상태다. 팀 프로젝트를 지우면 참여 행도 지워진다 (FK CASCADE) |

**팀 공개 수준 (T1, 결정 14)**

| ID | Given | When | Then |
|---|---|---|---|
| AC12 | 팀 멤버 M이 | `PUT /api/teams/T/members/me/share-level` `{"shareLevel":"DETAIL"}`을 하면 | 200과 바뀐 값을 받는다. 기본(새 가입·기존 멤버 모두)은 `SUMMARY`다. `DETAIL`·`SUMMARY`·`HIDDEN` 밖의 값·빈 값은 400 `COMMON_400`, 멤버가 아니면 404 `TEAM_404`다. `GET /api/teams/T` 응답 `myShareLevel`이 지금 값을 준다 |
| AC13 | 참여를 켠 멤버 D(`DETAIL`)·S(`SUMMARY`)·H(`HIDDEN`)가 모두 기준 분석 퀴즈를 풀었을 때 | 멤버 X가 팀 프로젝트 상세(`GET /api/teams/T/projects/P`)와 팀 공유 분석 이해도(`GET /api/teams/T/analyses/{id}/understanding`)를 보면 | D 행은 지금처럼 전부 보인다. S·H 행은 닉네임·역할·`shareLevel`·담당 폴더(`ownedPaths`, 늘 보임)만 있고 `analysis`·`lastAttempt`·`mine`·`notMine`은 `null`, `modules` `[]`, `hasQuiz` false다. **S는 팀 합계**(`analyzedMemberCount`·`solvedMemberCount`·레이어별·능력단위별 합)에 들어가고, **H는 합계에서도 빠진다**. 본인 행은 자기 공개 수준과 관계없이 늘 전부 보인다. **역산 막기** (#454, 12-12): 합계에 실제로 든(그 퀴즈를 푼·기준 분석이 있는) 멤버 중 보는 사람과 `DETAIL`을 빼고 `SUMMARY`가 정확히 1명이면 합계에서 그 1명의 값이 그대로 드러나므로, 그 사람에게는 합계를 숨기고 `totalsHidden: true`를 준다 (팀 현황 `summary`의 분석·퀴즈·복습 수 `null`, F-20b 레이어 `correctRate` `null`, 팀 프로젝트 `modules`·`ncsUnits` `[]`, 담당 지도 `understoodCount` `null`). 참여 수(`solvedMemberCount`·`analyzedMemberCount`)·직무 분포·팀 챌린지는 이번에 숨기지 않는다 |
| AC14 | 회원이 FE에서 | 팀 가입 입력란을 보거나, 팀 상세에서 "내 공개 범위"를 바꾸거나, 팀 프로젝트 화면에서 "내 분석 연결"을 켜면 | 가입 입력란 아래에 "팀에 보이는 것: 닉네임·학습 수준·담당 폴더. 퀴즈 결과는 기본 '합계만'(팀 합계에만 들어가고 내 점수는 안 보여요). 팀 상세에서 바꿀 수 있어요"가 있다. 팀 상세의 라디오 3개(자세히/합계만/숨김)는 각 뜻을 한 줄로 보여 주고 저장 결과를 알린다. "내 분석 연결"은 켜기 전에 "이 저장소의 내 최신 분석(비공개 포함)의 수준·버전·퀴즈 결과가 내 공개 범위대로 팀에 보여요" 확인을 거친다. 다른 멤버 행이 `SUMMARY`·`HIDDEN`이면 점수 칸에 "합계만 공개"·"비공개"를 보여 준다 |

### PR② 나중

**공개 전환 (B10)**

| ID | Given | When | Then |
|---|---|---|---|
| AC15 | O가 분석 상세에서 공개 여부를 바꾼 뒤 | 내 분석 목록(`/analyses`)으로 돌아오면 | 새로고침 없이 공개 배지가 바뀌어 있다. 비공개로 바꿀 때도 확인 창("남과 비회원이 더는 못 봐요. 비밀 링크는 그대로 열려요")을 거친다 |

**비밀 링크 (P11·R3, 결정 10)**

| ID | Given | When | Then |
|---|---|---|---|
| AC16 | O의 DONE 분석 A(공개·비공개 무관) | O가 `POST /api/analyses/A/share-links` `{"expiresInDays":7}`을 하면 | 201과 `id`·`token`(43자 base64url, 32바이트 `SecureRandom`)·`expiresAt`을 받는다. **토큰 원문은 이 응답에서만** 주고 DB에는 SHA-256 해시만 저장한다(테스트가 DB에 원문이 없음을 확인). `expiresInDays`는 1·7·30만(그 밖은 400 `COMMON_400`). 활성(만료·취소 안 된) 링크가 이미 5개면 409 `ANALYSIS_012`, DONE이 아니면 409 `ANALYSIS_006`, 남의 분석은 404 `ANALYSIS_404`다 |
| AC17 | A에 링크 L1(활성)·L2(취소)가 있을 때 | O가 `GET /api/analyses/A/share-links`, `DELETE /api/analyses/A/share-links/L1`을 하면 | 목록은 만든 최신순으로 `id`·`createdAt`·`expiresAt`·`status`(ACTIVE·EXPIRED·REVOKED)를 주고 토큰·해시는 없다. 활성 링크는 모두, 만료·취소 링크는 최근 50개만 준다(12-04 PR② 리뷰). 삭제는 204이고 L1이 REVOKED가 된다(행은 남김). 다른 분석의 링크 id면 404 `ANALYSIS_013`, 남은 404 `ANALYSIS_404`다 |
| AC18 | 비회원이 활성 링크의 토큰 t를 가질 때 | `X-Share-Token: t` 헤더로 `GET /api/share-links/current`, 그리고 A의 AC4 GET 6개를 요청하면 | `current`는 200 `{analysisId, expiresAt}`이고, 6개는 **A가 비공개여도** 200이며 보이는 범위는 공개 분석의 남과 같다(선별 파일만, 메모 `null`, AC3 규칙). 만료·취소된 토큰, 다른 분석 id, 삭제된 분석, 주인 탈퇴면 모두 404 `ANALYSIS_404`다. 로그인한 남이 헤더를 붙여도 같다. 쓰기 API는 헤더가 있어도 권한이 생기지 않는다 |
| AC19 | 비회원이 FE에서 | 링크 `{origin}/shared#t`를 열면 | `/shared` 화면이 조각(`#` 뒤)에서 토큰을 읽어 그 탭의 `sessionStorage`에 두고 `router.replace`로 주소와 router 상태에서 조각을 지운 뒤(토큰 형식 43자가 아니면 부르지 않고 만료 안내, 12-04 PR② 리뷰), `current`로 분석 id를 받아 `/analyses/{id}`로 이동한다. 그 분석의 API 호출에만 `X-Share-Token` 헤더가 붙고(로그인한 회원이 열어도 `/status` 대신 공개 상세를 1회 읽는다, 12-04 PR② 리뷰), **토큰이 요청 경로·쿼리에 들어가는 호출이 없다**(Vitest가 axios 호출 주소를 검사). 404면 "링크가 만료되었거나 취소되었어요"를 보여 준다. 조각은 서버로 보내지지 않으므로 Caddy·BE 접근 로그와 Referer에 토큰이 남지 않는다 (R3) |
| AC20 | O가 관리 패널에서 | "공유 범위"를 보면 | 비공개 / 링크 있는 사람(활성 n개) / 공개 3단계로 지금 상태를 보여 준다. "비밀 링크 만들기"(기간 1·7·30일, 기본 7일)를 누르면 링크를 **한 번만** 보여 주고 복사 버튼을 준다("창을 닫으면 다시 볼 수 없어요"). 목록에서 링크별 만료일·상태를 보고 "취소"할 수 있다 |

**남은 공개 범위 (V3·V4·V5·V6)**

| ID | Given | When | Then |
|---|---|---|---|
| AC21 | 회원 O에게 공개 DONE 2개·비공개 DONE 1개가 있을 때 | O 본인이 / 남·비회원이 `GET /api/users/O/stats`를 요청하면 | 본인은 `analysisCount` 3, 남·비회원은 2다 (V3. F-03 AC3의 "본인 기준" 정의는 그대로, 남에게는 공개 분석만). 챌린지 분석 수는 바꾸지 않는다 (8절) |
| AC22 | 게시글에 첨부된 분석이 비공개로 바뀌었거나 삭제됐을 때 | 주인이 아닌 사람이 게시글 목록·상세를 보면 | `analysis`는 `{"id": null, "viewable": false, "title": null, "projectName": null}`이다 (V4. 필드 `long id` → `Long id`). 주인은 지금처럼 id·제목을 받는다. FE 첨부 카드는 id가 없으면 링크 없이 "볼 수 없는 분석"으로 보인다 |
| AC23 | 회원이 / 개념 추출이 | 팀에 분석을 공유하려고 확인 창을 열면 (V5) / 새 카드 초안(`new`)을 만들면 (V6) | 확인 창에 "이 분석의 퀴즈 문항(코드 조각 포함)이 팀원에게 보여요. 비공개 분석이어도 공유돼요"가 있다. 개념 추출 프롬프트 3개(`prompts/concept/{beginner,junior,senior}.md`)에 "새 카드의 name·summary·body·levelSummaries에는 이 프로젝트의 클래스·파일 경로·코드 조각을 쓰지 않는다(`contextNote`에만)" 규칙이 있고, 관리자 카드 상세·목록 응답에 출처 분석의 id·주인·저장소 정보가 없다(회귀 테스트) |

## 3. API 계약

> Swagger Tag: `분석`(분석·비밀 링크), `팀`(참여·공개 수준). 구현 후 `docs/api/openapi.json`과 일치해야 한다.

### 바뀌는 공개 GET (PR①, `SecurityConfig.PUBLIC_GET_PATHS` ANALYSIS 블록)

`/api/analyses/{id:\d+}`, `/api/analyses/{id:\d+}/files`, `/api/analyses/{id:\d+}/files/{fileId:\d+}`, `/api/analyses/{id:\d+}/concepts`, `/api/analyses/{id:\d+}/flows`, `/api/analyses/{id:\d+}/structure`

- 컨트롤러는 `@AuthenticationPrincipal AuthUser user`가 `null`일 수 있게 받고 `user == null ? null : user.id()`로 넘긴다 (ChallengeController와 같은 방식).
- 서비스의 "볼 수 있는 분석" 검사는 `AnalysisViewer(Long userId, String shareTokenHash)`(PR①은 userId만)로 바꾸고, `viewable` SQL에 `#{userId} IS NOT NULL` 조건을 넣는다. PR②에서 링크 분기를 더한다:
  `OR (#{shareTokenHash} IS NOT NULL AND a.status='DONE' AND 주인 ACTIVE AND EXISTS(활성 링크 해시 일치))`
- 파일 단건·선별 밖 목록: 주인이 아니면 `selected = TRUE` 조건을 붙인다 (`findFile`에 `ownerView` 파라미터, 또는 서비스에서 `selected` 확인 후 `ANALYSIS_001`).
- 이 6개 경로는 `Authorization: Bearer`를 **보냈는데** 만료·위조면 비회원으로 내리지 않고 401 `AUTH_401`을 준다 (`SecurityConfig.REJECT_INVALID_TOKEN_GET_PATHS`, `JwtAuthenticationFilter`). 주인이 만료된 Access 토큰으로 남 취급(선별 밖 404·비공개 404)을 받아 FE 재발급(401에서만)을 놓치지 않게 한다 (PR #374 Codex, `PublicAnalysisAccessApiTest#AC3_분석_공개_GET에_잘못된_토큰을_*`). 토큰이 없으면 비회원 그대로다. 다른 도메인 공개 GET은 바꾸지 않는다. (12-12 #376 개정) 공개 GET 전체(봇용 `/api/og/**` 제외)로 넓혔다. FE는 재발급까지 실패하면 GET만 토큰 없이 한 번 더 요청해 공개 화면을 비회원으로 보인다(`api/http.js`).

### `GET /api/analyses/{id}/visibility/preview` (PR①)

- 권한: 로그인 필요, 주인만
- 응답 `200`

```json
{
  "files": [
    { "fileId": 101, "path": "src/main/java/com/example/todo/TodoController.java", "layer": "controller", "redactedCount": 0 },
    { "fileId": 102, "path": "src/main/resources/application.yml", "layer": "config", "redactedCount": 2 }
  ],
  "hiddenFileCount": 5,
  "redactedCount": 2
}
```

- `redactedCount`는 파일 내용의 `[REDACTED]` 개수다 (`SecretRedactor.REDACTED`).
- 에러: 401 `AUTH_401`, 404 `ANALYSIS_404`(없음·삭제·남의 것), 409 `ANALYSIS_006`(DONE 아님. 12-04 구현 때 `ANALYSIS_009`(파일 설명 전용 메시지)에서 바꿈)

### `PUT /api/teams/{id}/projects/{projectId}/participation` · `DELETE` (PR①)

- 권한: 로그인 필요, 팀 멤버
- `PUT` 응답 `200` `{ "participating": true }` (멱등) · `DELETE` 응답 `204` (멱등)
- 에러: 401 `AUTH_401`, 404 `TEAM_404`(없는 팀·멤버 아님), 404 `TEAM_016`(없는 팀 프로젝트)
- 동시성: `updateOwnership`과 같이 users → teams 순서로 잠근다 (내보내기와 겹쳐 떠난 회원의 행이 남지 않게).

### `PUT /api/teams/{id}/members/me/share-level` (PR①)

- 권한: 로그인 필요, 팀 멤버
- 요청 `{ "shareLevel": "SUMMARY" }` (`DETAIL`·`SUMMARY`·`HIDDEN`)
- 응답 `200` `{ "shareLevel": "SUMMARY" }`
- 에러: 400 `COMMON_400`(값 없음·목록 밖), 401 `AUTH_401`, 404 `TEAM_404`

### 바뀌는 팀 응답 (PR①)

- `TeamProjectMemberResponse`·`MemberUnderstandingResponse`에 `shareLevel` 추가. 본인이 아니고 `DETAIL`이 아니면 개인 값을 `null`·`[]`·false로 준다 (AC13).
- `TeamProjectMeResponse`에 `participating`(boolean) 추가. `TeamDetailResponse`에 `myShareLevel` 추가.
- 응답 예 (X가 본 S 행):

```json
{ "userId": 5, "nickname": "합계만님", "role": "MEMBER", "shareLevel": "SUMMARY",
  "analysis": null, "hasQuiz": false, "ownedPaths": ["src/main/java/com/example/todo/service"],
  "lastAttempt": null, "modules": [], "mine": null, "notMine": null }
```

### 비밀 링크 (PR②)

`POST /api/analyses/{id}/share-links` — 로그인·주인. 요청 `{ "expiresInDays": 7 }` → `201`

```json
{ "id": 12, "token": "q3Zx0hW9mY4c1tP8aLk2sV7nB5dR6fJ0uE3iO9wQxYz", "expiresAt": "2026-12-12T14:00:00+09:00" }
```

`GET /api/analyses/{id}/share-links` — 로그인·주인 → `200` (활성 링크 전부 + 만료·취소 링크 최근 50개, 만든 최신순)

```json
[ { "id": 12, "createdAt": "2026-12-05T14:00:00+09:00", "expiresAt": "2026-12-12T14:00:00+09:00", "status": "ACTIVE" } ]
```

`DELETE /api/analyses/{id}/share-links/{linkId}` — 로그인·주인 → `204`

`GET /api/share-links/current` — 공개(`PUBLIC_GET_PATHS`), 헤더 `X-Share-Token` 필수 → `200` `{ "analysisId": 42, "expiresAt": "2026-12-12T14:00:00+09:00" }`

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | `expiresInDays`가 1·7·30 밖 |
| 404 | ANALYSIS_404 | 분석 없음·삭제·남의 것 / 토큰이 없거나 만료·취소·분석 볼 수 없음 |
| 404 | ANALYSIS_013 (새) | 이 분석의 링크가 아님 — "공유 링크를 찾을 수 없습니다." |
| 409 | ANALYSIS_006 | 분석이 DONE 아님 ("완료된 분석만 공개할 수 있습니다") |
| 409 | ANALYSIS_012 (새) | 활성 링크가 이미 5개 — "비밀 링크는 분석당 {max}개까지 만들 수 있어요. 쓰지 않는 링크를 취소해 주세요." |

### 바뀌는 기존 응답 (PR②)

- `GET /api/users/{id}/stats`: `analysisCount`가 남·비회원에게는 공개 DONE 분석 수 (AC21). Swagger 설명 갱신. 만료·위조 Bearer를 보내면 비회원으로 내리지 않고 401 `AUTH_401` (`SecurityConfig.REJECT_INVALID_TOKEN_GET_PATHS`, 본인이 만료 토큰으로 공개분만 보지 않게, 12-04 PR② 리뷰).
- 게시글 첨부 `analysis.id`(`PostAnalysisAttachment`): 볼 수 없으면 `null` (`nullable = true`로 스키마 변경, AC22).

## 4. DB 변경

번호는 `/implement` 때 `node scripts/next-migration.mjs`로 다시 확인한다 (지금 다음 번호 V31. WP-4 worktree와 겹치면 머지 전 내 파일 이름만 `git mv`, 절대 규칙 4).

- **PR①** `V31__team_share_level_participation.sql`

```sql
ALTER TABLE team_members
    ADD COLUMN share_level ENUM('DETAIL','SUMMARY','HIDDEN') NOT NULL DEFAULT 'SUMMARY'
        COMMENT 'WP-1 T1 팀원에게 보이는 내 퀴즈 결과 수준. 기본 합계만';

CREATE TABLE team_project_participants (
    team_project_id BIGINT   NOT NULL,
    user_id         BIGINT   NOT NULL,
    joined_at       DATETIME NOT NULL,
    PRIMARY KEY (team_project_id, user_id),
    KEY idx_team_project_participants_user (user_id),
    CONSTRAINT fk_tpp_project FOREIGN KEY (team_project_id) REFERENCES team_projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpp_user    FOREIGN KEY (user_id)         REFERENCES users (id)         ON DELETE CASCADE
) COMMENT 'WP-1 V1 팀 프로젝트에 내 분석을 붙이기로 켠 멤버 (opt-in)';
```

- **PR②** `V32__analysis_share_links.sql`

```sql
CREATE TABLE analysis_share_links (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    analysis_id BIGINT   NOT NULL,
    token_hash  CHAR(64) NOT NULL COMMENT 'SHA-256 hex. 원문은 저장하지 않는다',
    expires_at  DATETIME NOT NULL,
    revoked_at  DATETIME NULL,
    created_at  DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_share_links_token (token_hash),
    KEY idx_analysis_share_links_analysis (analysis_id, created_at),
    CONSTRAINT fk_share_links_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
) COMMENT 'WP-1 P11 비밀 링크';
```

- 기존 팀 프로젝트는 마이그레이션 뒤 참여가 모두 꺼진다 (본인이 다시 켠다). 데모 시드 `R__seed_demo_data.sql`(repeatable)은 데모 팀 멤버를 `share_level = 'DETAIL'`로 둔다 (시연 장면 6, 가상 계정).
- 사용 테이블: `analyses`·`analysis_files`(읽기), `team_members`·`team_projects`·`team_project_ownerships`(읽기·쓰기), `team_project_participants`·`analysis_share_links`(새), `posts`(읽기)
- 산출물: ERD(03)에 테이블 2개·열 1개, 요구사항 정의서(01) 공개 범위 행, API 명세는 `export-api-doc`가 만든다.

### 배포 프로필 파일 (PR①)

- `application-prod.yml` (새): `logging.level.com.vibenote: info`, `springdoc.api-docs.enabled: false`, `springdoc.swagger-ui.enabled: false`, `app.upload-dir: ${UPLOAD_DIR:}`(빈 기본값: 없으면 가드가 키 이름으로 알린다), `app.jwt.refresh-cookie-secure: true`.
- `ProdProfileGuard` (`common/config`, `@Profile("prod")`): AC1 네 조건을 기동 때 검사한다. 비밀값은 메시지에 넣지 않는다.
- WP-2가 같은 파일에 `forward-headers-strategy`·compose 환경변수·필수 env 검사(R20·R26)·demo 동시 기동 거부(R16)를 더한다. WP-1은 위 네 가지만 넣는다.

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/analyses/:id` `requiresAuth` 해제 (AC6). PR② `/shared` → `SharedLinkView.vue` (새, 비회원 허용, AC19) |
| 컴포넌트 | `AnalysisManagePanel.vue`: 공개 확인 창 + 미리보기(AC8), PR② 공유 범위 3단계·비밀 링크 목록(AC20) → 길어지면 `AnalysisShareLinks.vue`로 뺀다. `AnalysisDetailView.vue`: 비회원·남일 때 주인 전용 UI 숨김, 가입 안내 띠, 404 안내. 흐름 단계의 선별 밖 파일 안내. `TeamProjectView.vue`·`TeamProjectMembersTable.vue`: "내 분석 연결" 스위치·확인, 행별 "합계만 공개"/"비공개". `TeamDetailView.vue`: "내 공개 범위" 라디오. `TeamListView.vue`: 가입 안내 문구. `TeamUnderstandingView.vue`(멤버 표): 같은 표시. PR② `TeamAnalysisPicker.vue`: 공유 확인 문구(AC23) |
| store | 분석 목록이 상세에서 바꾼 공개 여부를 받도록 갱신 (AC15. 목록 store가 없으면 목록 화면이 돌아올 때 다시 불러온다) |
| API 함수 | `src/api/analyses.js`: `fetchVisibilityPreview(id)`, PR② `createShareLink`·`fetchShareLinks`·`revokeShareLink`·`resolveShareLink`. `src/api/teams.js`: `joinTeamProject`·`leaveTeamProject`(participation), `updateShareLevel`. 비밀 링크 헤더는 `src/api` 클라이언트 인터셉터가 `sessionStorage`의 `{analysisId: token}`을 보고 `/api/analyses/{그 id}/…` GET에만 붙인다 |
| 상태별 UI | 미리보기 로딩·오류(공개 안 함) / 비회원 404 안내 / 링크 만료 안내 / 공개 수준 저장 중·실패 |
| 토큰 | 현재 F-29a 토큰과 공통 부품(`BaseButton`·`BaseBadge`·확인 창)을 쓴다. UV-1(12/06 B→A)이 먼저 머지되면 새 토큰을 쓴다 (기획서 7.8절 3) |

## 6. LLM (AI 기능만)

새 LLM 호출 없음. PR② AC23(V6)이 개념 추출 프롬프트 3개에 규칙 한 줄을 더한다. mock fixture는 바꾸지 않는다. 실제 LLM 확인은 사람이 요청할 때 `prompt-evaluator`로만 한다 (EV-3 12/15~16에서 함께 잼).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `common/config/ProdProfileGuardTest#AC1_*` (`ApplicationContextRunner`, 조건별) | 단위 |
| AC2 | `common/config/ProdProfileApiTest#AC2_*` (`@ActiveProfiles("prod")` + 테스트 JWT 키·임시 절대 경로, Testcontainers) | MockMvc 통합 |
| AC3·AC4·AC5 | `analysis/PublicAnalysisAccessApiTest#AC3_*~AC5_*` (`PATCH /visibility`로 공개 전환한 뒤 확인 — 점검 문서 "SQL로 직접 넣음" 공백 메움) | MockMvc 통합 |
| AC6 | `views/__tests__/AnalysisDetailView.guest.spec.js`, `router` 가드 spec | Vitest |
| AC7 | `analysis/VisibilityPreviewApiTest#AC7_*` | MockMvc 통합 |
| AC8 | `components/analysis/__tests__/AnalysisManagePanel.spec.js#AC8` | Vitest |
| AC9·AC10·AC11 | `team/TeamProjectParticipationApiTest#AC9_*~AC11_*` (비공개 분석이 응답 JSON 어디에도 없음을 문자열로도 확인) | MockMvc 통합 |
| AC12·AC13 | `team/TeamShareLevelApiTest#AC12_*`·`#AC13_*` (프로젝트 상세·공유 분석 이해도 둘 다) + `TeamProjectUnderstandingCalculatorTest`·`TeamUnderstandingCalculatorTest` 합계 규칙 | MockMvc 통합 + 단위 |
| AC14 | `views/team/__tests__/TeamProjectView.spec.js`·`TeamDetailView.spec.js`·`TeamListView.spec.js` | Vitest |
| AC15 | `views/__tests__/AnalysisListView.spec.js#AC15`, `AnalysisManagePanel.spec.js#AC15` | Vitest |
| AC16·AC17 | `analysis/ShareLinkApiTest#AC16_*·AC17_*` (DB `token_hash`가 원문과 다르고 64자인지. `AnalysisTestSupport`를 쓰려고 `analysis` 패키지, 12-04 구현) | MockMvc 통합 |
| AC18 | `analysis/ShareLinkAccessApiTest#AC18_*` (만료는 `expires_at`을 과거로 바꿔 흉내 낸다. 서비스는 Clock 빈 기준. 새 Spring 컨텍스트를 만들지 않으려고 고정 Clock 대신, 12-04 구현) | MockMvc 통합 |
| AC19 | `views/__tests__/SharedLinkView.spec.js`, `api/__tests__/shareToken.spec.js` (토큰이 URL에 없음) | Vitest |
| AC20 | `components/analysis/__tests__/AnalysisShareLinks.spec.js` | Vitest |
| AC21 | `user/UserStatsApiTest#AC21_*` (기존 AC3 테스트는 본인 요청으로 유지. 잘못된 토큰 401 포함) | MockMvc 통합 |
| AC22 | `post/PostAnalysisAttachmentTest#AC22_*` + `PostDetailApiTest` AC5 3곳 기대값(`id` null) + `PostAttachment.spec.js` | 단위 + 통합 + Vitest |
| AC23 | `team/__tests__/TeamAnalysisPicker.spec.js`(공유 확인 단계인 고르기 상자의 안내. 따로 확인 창은 없다, 12-04 구현), `concept/ConceptPromptRuleTest#AC23_*`(프롬프트 3개에 규칙 문장), `concept/admin/AdminConceptApiTest#AC23_*` | Vitest + 단위 + 통합 |

화면 점검: PR①·② 각각 ui-verifier로 분석 상세(비회원·주인)·팀 프로젝트·팀 상세, 데스크톱·모바일.

## 8. 범위 밖

- **요청 수 제한**(id 순회 방지, A4 `/api/auth/*`)·Caddy 보안 헤더·`forward-headers-strategy`·compose: WP-2 (R10·R23).
- **챌린지 분석 수에서 삭제 분석 빼기** (점검 문서 V3 후반): F-25 AC7·`backend/CLAUDE.md` "챌린지 집계는 삭제 분석을 거르지 않는다"(11-24 사용자 결정)와 맞지 않아 하지 않는다. 비공개 노출이 아니라 집계 규칙이다.
- **함께 등장한 카드 집계** (V6 앞부분): 개별 정보가 안 보이므로 유지 (점검 문서 "집계는 유지").
- 흐름 단계·구조 그래프에 나오는 선별 밖 파일의 **경로 이름**: 내용이 아니라 경로라 그대로 둔다. 원문은 AC3으로 막는다.
- 팀 챌린지(F-20c) 멤버별 진행도: 팀 목표에 참여하는 기능이라 공개 수준을 적용하지 않는다.
- 작은 팀에서 "합계만"이 빼기로 짐작될 수 있는 문제: 안내 문구로만 알린다 (최소 인원 규칙은 두지 않는다).
- 비공개 분석 공유 퀴즈 자체를 막는 것 (V5): 본인이 공유하는 의도된 동작이라 문구만 더한다.
- 비밀 링크 열람 기록·받는 사람 지정·비회원 퀴즈 풀기 (B3 퀴즈는 WP-4).
- 비회원 Q&A·수준 전환 (WP-11·WP-6이 공개 범위를 이 spec 규칙대로 따른다).
- 이메일 인증·Sentry·OG 미리보기 (7.8절 35로 취소 / R11은 WP-12b, 12-05 WP-12를 나눔).

## 9. 결정 필요

- 없음 (12-04 사용자 결정: V1은 프로젝트마다 참여 켜기 · 담당 폴더는 공개 수준과 무관하게 팀에 보임 · T1 설정 화면은 팀 상세(WP-1 A)로, 로드맵 12/08 넘겨주기 문구에서 뺌 · spec 1개·PR 2개 · B9는 WP-4 B3가 기대므로 필수)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

**PR①**
- [x] 브랜치 `feature/WP-1-visibility-security`
- [x] Flyway `V31__team_share_level_participation.sql`, 데모 시드 share_level
- [x] AC1~AC14 실패 테스트 (red 확인)
- [x] BE 구현 (green): prod 프로필·가드, 공개 GET·`AnalysisViewer`, 선별 파일 제한, 미리보기, 참여·공개 수준
- [x] FE 구현 (green)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신, 새 에러 코드 없음 확인
- [x] contract-checker 통과
- [x] ui-verifier 통과 (데스크톱·모바일)
- [x] reviewer 지적 사항 반영 (반드시 1·권장 2), Codex P2 2건 반영 → Codex ✅ `d4218da`
- [x] 산출물 반영 (ERD 03, 요구사항 01)
- [x] PR #374 CI 초록, `Roadmap: WP-1 (일부)`, `Refs #356`, @JoonseobKim 멘션(공통 파일)

**PR②**
- [x] Flyway `V32__analysis_share_links.sql`, 에러 코드 `ANALYSIS_012`·`ANALYSIS_013`
- [x] AC15~AC23 실패 테스트 → 구현
- [x] contract-checker(✅ 0건)·ui-verifier(✅ 0건)·reviewer(반드시 1·권장 5 반영)·Codex ✅ `94ba3b9`(P2 2건 반영)
- [x] 산출물 반영, PR #377 CI 초록, `Roadmap: WP-1`, `Closes #356`, @JoonseobKim 멘션(B 파일 `PostAnalysisAttachment.java`)
- [x] 상태 DONE (PR #377 완료 표시, 12/04)
