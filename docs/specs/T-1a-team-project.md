# T-1a 팀 프로젝트 (팀 저장소 등록 · 담당 폴더 · 레이어별 이해도 · #201 · #203)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #317) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | T-1a (로드맵 트랙 2 학습·팀·면접, 계획 12/02~12/05 → 12/02 완료. T-1을 T-1a·T-1b로 나눔, 결정로그 12-02) |
| 우선순위 | P0 (기획서 7.4b T0 시연 줄거리) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프, 팀은 11-26부터 A) |
| 관련 필수 요구사항 | ⑫ 확장 (팀), 문제 6·7 (기획서 1절·7.4a) |
| 의존 spec | F-20a 팀(`TeamService`·`team_members`), F-20b 공유 분석·레이어 이해도(`TeamAnalysisService`, 문항 → 개념 → 파일 → 레이어 규칙), F-20c 팀 목표, P-1a 프로젝트·버전(`projects.source_url` 정규화 주소, 같은 주소 자동 묶기), F-05b 저장소 분석 요청(`RepositoryUrl.parse`), F-14 퀴즈·풀이, F-25 챌린지 집계(#203), V-4 `useLatestRequest`, F-29 Tailwind 토큰 |
| 관련 이슈 | #201 (공유 선택 목록 100개 제한·퀴즈 없는 분석), #203 (챌린지 집계 기준 안내·팀 삭제 확인 문구). #250은 바꾸는 팀 화면 칸만 체크(`Closes` 안 씀) |
| 승인 | 김동환 2026-12-02 |

## 1. 목적

AI로 팀 프로젝트를 만든 팀은 같은 저장소를 쓰지만 팀원마다 수준이 다르고, 내가 만들지 않은 부분은 설명하지 못한다 (문제 6·7). 지금 팀 기능(F-20b)은 분석 **하나**를 공유해 퀴즈만 함께 푼다. 그래서 수준별 설명이 없고, "누가 어느 부분을 맡았는지"도 알 수 없다.

T-1a는 **팀에 저장소(팀 프로젝트)를 등록**하고, 팀원이 **각자 자기 수준으로 분석**한다. 기존 분석 요청 API에 개인 한도를 쓰고, 같은 주소는 P-1a가 내 프로젝트로 묶는다. 팀원은 **담당 폴더를 직접 고른다**. 저장소를 압축 파일로 받아 git 작성자를 알 수 없기 때문이다. 팀 프로젝트 화면은 팀원마다 가장 최근 완료 분석과 퀴즈 풀이를 모아 **레이어별 이해도**와 **내 담당·안 만든 부분 정답률**을 보여 준다. 약한 레이어를 누르면 **내 분석의 그 레이어 파일 설명**으로 간다.

시나리오: 팀장 `백엔드담당`이 팀 "스터디메이트"에 `https://github.com/demo/study-mate`를 등록한다 → 입문 팀원 `새싹개발자`가 팀 프로젝트 화면에서 "내 수준으로 분석"을 누른다 (주소가 채워진 분석 요청 화면, BEGINNER) → 분석이 끝나면 담당 폴더로 `frontend/src/views`를 고르고 퀴즈를 푼다 → 팀 프로젝트 화면에서 "컨트롤러 40%"가 가장 약하고 "안 만든 부분 정답률 35%"인 것을 본다 → "내 분석에서 보기"로 내 BEGINNER 분석의 컨트롤러 파일 설명을 읽는다 → (T-1b) 면접 준비에서 "내가 안 만든 부분" 질문에 답한다.

**정한 것 (12-02 사용자 선택)**: ① 분석은 **팀원이 각자** 한다 (분석 권한 규칙은 그대로이고 비용은 팀원 수만큼 든다. 같은 버전·수준 분석 공유는 하지 않는다) ② F-20b 분석 공유·팀 목표는 **그대로 두고** #201을 고친다 ③ NOT_MINE 면접 질문은 **T-1b**에서 하고, 면접 프롬프트에 담당 폴더를 넘긴다 ④ T-1을 T-1a(이 spec)·T-1b 두 PR로 나눈다.

**규칙 (이 spec에서 정함)**
- 팀 프로젝트 등록·삭제는 **팀장만** 한다. 팀당 **3개**까지 등록할 수 있다. 주소는 분석 요청과 같은 규칙(공개 GitHub·gitlab.com)으로 검사하고 **정규화한 주소**로 저장한다.
- 담당 폴더는 **팀원마다 자기 것만** 정한다. 폴더 경로를 0~10개 고를 수 있다 (0개 = 아직 안 정함). 파일 하나가 경로 `p`와 같거나 `p/`로 시작하면 "내 담당"이다.
- 팀원의 **기준 분석**은 그 팀원의 삭제하지 않은 `DONE` 분석 가운데, 프로젝트 주소(`projects.source_url`)가 팀 프로젝트 주소와 같은 것 중 가장 최근 것(`created_at DESC, id DESC`)이다. 수준은 따지지 않는다.
- 이해도는 팀원마다 **자기 기준 분석의 퀴즈에서 자기가 가장 최근에 푼 풀이**로 센다. 문항 → 레이어 규칙은 F-20b AC6과 같다. 문항의 파일 경로가 담당 폴더 안이면 "내 담당", 밖이면 "안 만든 부분"이다. 파일이 없는(`other`로 묶인) 문항은 두 칸 어디에도 넣지 않는다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_팀장이_저장소를_등록하면_201을_받는다()`
> BE 테스트는 다른 테스트의 데이터나 시드 카드에 기대지 않는다. 회원·팀·프로젝트·분석(`DONE`)·파일·개념·퀴즈·문항·풀이를 테스트마다 직접 넣고 id로 확인한다.
> 권한 판단 순서는 F-20b와 같다: **401 → 404 `TEAM_404`(없는 팀·멤버가 아닌 팀) → 403 `TEAM_403`(팀장 전용, 형식 검증보다 먼저) → 400 검증 → 404 `TEAM_016` → 409**.

### 백엔드

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 팀 T의 팀장 U가 | `POST /api/teams/{T}/projects` `{sourceUrl: "https://github.com/Demo/study-mate.git"}`를 보내면 | 201과 `{id, name: "study-mate", sourceUrl: "https://github.com/Demo/study-mate", createdAt}`을 받는다. 저장되는 주소는 `RepositoryUrl.parse(..).normalized()`이고, 이름은 주소의 마지막 조각(100자까지)이다. 같은 주소를 다른 팀 T2에도 등록할 수 있다 |
| AC2 | T의 팀장 U / 팀원 W / 멤버가 아닌 X가 | 등록 요청이 잘못되면 | `sourceUrl`이 없거나 빈 문자열이거나 지원하지 않는 주소(GitLab 자체 호스팅·파일 경로 포함 등) → 400 `COMMON_400`(`details.sourceUrl`, 분석 요청과 같은 문구). T에 같은 정규화 주소가 이미 있으면(대소문자·`.git`·끝 `/`가 달라도) → 409 `TEAM_014` "이미 팀에 등록한 저장소입니다.". 이미 3개면 → 409 `TEAM_015` "팀 프로젝트는 최대 3개까지 등록할 수 있습니다.". 팀원 W는 본문과 관계없이 403 `TEAM_403`, X는 404 `TEAM_404`. 어느 경우든 행은 생기지 않는다. 상한은 `teams` 행을 `FOR UPDATE`로 잠근 뒤 센다 (F-20b와 같은 방식) |
| AC3 | T에 P1(11/30 등록)·P2(12/01 등록)가 있고, 멤버 3명 중 U·V가 P1 주소로 `DONE` 분석을 가졌을 때 (W는 `EXPLAINING` 분석만 있음) | 멤버가 `GET /api/teams/{T}/projects`를 요청하면 | 200과 `[P2, P1]`(`created_at DESC, id DESC`)을 받는다. 항목은 `{id, name, sourceUrl, createdBy{userId,nickname}, createdAt, memberCount, analyzedMemberCount}`이고 P1의 `memberCount`는 3, `analyzedMemberCount`는 기준 분석이 있는 **지금 멤버** 수 2다. 없으면 `[]`, 멤버가 아니면 404 `TEAM_404` |
| AC4 | T에 P가 있을 때 | 팀장이 `DELETE /api/teams/{T}/projects/{P}`를 보내면 / 팀원이 보내면 / T에 없는 프로젝트 id(다른 팀의 것 포함)면 | 204이고 P와 P의 담당 폴더 행만 지워진다 (팀원들의 분석·풀이는 그대로) / 403 `TEAM_403` / 404 `TEAM_016` "팀 프로젝트를 찾을 수 없습니다." (팀장이 보낸 경우) |
| AC5 | T의 팀원 W가 P에 대해 | `PUT /api/teams/{T}/projects/{P}/ownership` `{paths: ["frontend/src/views/", " frontend/src/views ", "backend/src/main/java/com/demo/auth"]}`를 보내면 | 200과 `{paths: ["frontend/src/views", "backend/src/main/java/com/demo/auth"]}`를 받는다 (앞뒤 공백·끝 `/`를 지우고, 겹치는 것은 처음 순서대로 하나만 남긴다). W의 이전 담당 폴더는 모두 이 목록으로 바뀐다. `{paths: []}`이면 W의 담당 폴더가 모두 지워진다. 다른 팀원의 담당 폴더는 바뀌지 않는다 |
| AC6 | AC5에서 | 본문이 잘못되면 | `paths`가 없음 → 400 `COMMON_400`(`details.paths`). 정리한 뒤 11개 이상 → `details.paths` "담당 폴더는 최대 10개까지 고를 수 있습니다.". 정리한 뒤 빈 문자열, 300자 초과, `/`나 `\`로 시작, `\` 포함, 빈 조각(`a//b`)이나 `.`·`..` 조각이 있는 항목 → `details.paths` "폴더 경로 형식이 올바르지 않습니다.". T에 없는 P → 404 `TEAM_016`. 멤버가 아니면 404 `TEAM_404`. 어느 경우든 바뀌지 않는다 |
| AC7 | T(멤버 U 팀장·V·W) · P(주소 `…/study-mate`)에서 U는 BEGINNER 분석 A1(`DONE`, 퀴즈 4문항: q1·q2 → `controller`·`backend/.../AuthController.java`, q3 → `vue`·`frontend/src/views/Login.vue`, q4 개념 없음)을 갖고 담당 폴더가 `frontend/src/views`이며 q1·q3·q4를 맞혔다(최근 풀이). V는 SENIOR 분석 A2(`DONE`, 문항 q5 → `controller`)를 갖고 q5를 틀렸고 담당 폴더가 없다. W는 분석이 없다 | 멤버가 `GET /api/teams/{T}/projects/{P}`를 요청하면 | 200과 3절 `TeamProjectDetailResponse`를 받는다. `memberCount` 3, `analyzedMemberCount` 2, `solvedMemberCount` 2. `modules`는 레이어 순서(F-20b와 같음) 중 푼 문항이 있는 것만 `[{controller, correct:1, total:3, correctRate:33}, {vue,1,1,100}, {other,1,1,100}]`이다. `members`는 F-20a 상세와 같은 순서(팀장 먼저, `joined_at ASC, user id ASC`)다. U는 `analysis {analysisId:A1, level:BEGINNER, versionNumber, createdAt}`, `hasQuiz true`, `ownedPaths ["frontend/src/views"]`, `lastAttempt {score:3,total:4,createdAt}`, `modules [{controller,1,2},{vue,1,1},{other,1,1}]`, `mine {correct:1,total:1}`, `notMine {correct:1,total:2}`(q4는 어느 칸에도 없음)이다. V는 `ownedPaths []`, `mine null`, `notMine null`(담당 폴더가 없으면 나누지 않는다)이다. W는 `analysis null`, `lastAttempt null`, `modules []`다. `me`는 요청자의 `{userId, analysisId}`다 (기준 분석이 없으면 `analysisId null`) |
| AC8 | AC7에서 | 경계 조건이면 | 기준 분석은 **그 팀원의 `DONE` 분석 중 가장 최근 것**이다: U가 A1보다 늦게 요청한 `EXPLAINING`·`FAILED` 분석, 삭제한 분석, 주소가 다른 프로젝트의 분석은 기준이 되지 않는다. 그 팀원이 A1보다 늦은 `DONE` 분석 A3(퀴즈 없음)을 가지면 기준은 A3이고 `hasQuiz false`, `lastAttempt null`이다. 그 팀원이 기준 분석 퀴즈를 풀지 않았으면 `lastAttempt null`·`modules []`·`mine`·`notMine`은 `null`이다. **다른 사람이 낸 풀이**(F-20b 공유로 남의 분석 퀴즈를 푼 것)와 **남이 푼 내 분석 풀이**는 세지 않는다. 아무도 풀지 않았으면 `modules []`, `solvedMemberCount` 0이다. 팀을 떠난 회원은 `members`·집계에 없다. T에 없는 P면 404 `TEAM_016`, 멤버가 아니면 404 `TEAM_404` |
| AC9 | 팀원 V가 T와 T2에 속하고 둘 다 같은 주소의 팀 프로젝트에 담당 폴더를 정했을 때 | V가 T를 탈퇴하거나 팀장이 V를 내보내면 / 팀장이 T를 삭제하면 / V가 회원 탈퇴하면 | V의 **T 프로젝트** 담당 폴더만 지워지고 T2는 남는다 (`TeamService.leave`·`removeMember`가 같은 트랜잭션에서 지운다) / T의 팀 프로젝트와 담당 폴더가 모두 지워진다 (FK CASCADE) / V의 담당 폴더가 모두 지워진다 (`TeamService.removeAllOf`). 분석·풀이는 어느 경우든 그대로다 |
| AC10 | 내 분석 목록에 `DONE`·퀴즈 있음 A, `DONE`·퀴즈 없음 B, `EXPLAINING` C가 있을 때 (#201) | `GET /api/analyses`를 요청하면 | 항목마다 `hasQuiz`가 있다: A `true`, B·C `false`. 다른 필드·정렬·페이지는 그대로다 |
| AC11 | 토큰 없음·만료·형식 오류이거나 탈퇴한 회원의 남은 Access 토큰일 때 | 3절의 새 API 5개를 요청하면 | 401 `AUTH_401`이고 아무것도 바뀌지 않는다 |

### 프론트엔드

| ID | Given | When | Then |
|---|---|---|---|
| AC12 | 팀 T의 멤버가 | SC-23 `/teams/{T}`를 열면 | 멤버 목록 아래, 공유 분석 위에 "팀 프로젝트 {n}/3" 영역이 보인다. 항목마다 이름, 주소, "{analyzedMemberCount}/{memberCount}명 분석", "열기"(→ SC-29 `/teams/{T}/projects/{P}`)가 있다. 0개면 팀장에게는 "팀이 함께 만드는 저장소를 등록해 보세요."와 등록 폼을, 팀원에게는 "팀장이 저장소를 등록하면 여기에 보입니다."를 보여 준다. **팀장**에게만 주소 입력 + "등록" 버튼(3개면 비활성)과 항목별 "삭제"가 보인다. "삭제"는 확인 대화상자 "이 팀 프로젝트와 팀원의 담당 폴더를 삭제할까요? 각자의 분석과 풀이 기록은 남습니다."에서 확인해야 요청한다. `COMMON_400`의 `details.sourceUrl`과 `TEAM_014`·`TEAM_015`는 입력 아래에 서버 문구로 보여 주고 입력값을 유지한다. 목록 조회가 실패하면 그 영역에만 서버 `message`와 "다시 시도"를 보여 준다 |
| AC13 | 멤버가 | SC-29 `/teams/:id(\d+)/projects/:projectId(\d+)`를 열면 | 이름·주소·"← 팀으로"가 보인다. **내 상태**: 기준 분석이 없으면 "아직 이 저장소를 분석하지 않았어요."와 "내 수준으로 분석"(→ `/analyses/new?sourceUrl={주소}`)이 보인다. 있으면 "내 분석 · {수준 라벨} · v{versionNumber}"(→ `/analyses/{analysisId}`), "다시 분석"(같은 링크), 퀴즈가 있으면 "퀴즈 풀기"(→ `/analyses/{analysisId}/quiz`)가 보인다. **레이어별 이해도**: F-20b `ModuleUnderstandingBars`와 같은 막대(라벨, "{total}문항", 정답률)에 가장 낮은 레이어 하나(같으면 앞 순서)는 "가장 약한 레이어" 칩이 붙는다. 내 기준 분석이 있으면 레이어마다 "내 분석에서 보기"(→ `/analyses/{me.analysisId}?tab=files&layer={layer}`)가 있다 (`other` 제외). **멤버별 표**: 행 = 멤버(닉네임 → `/users/{userId}`, 분석 수준 또는 "분석 전", 담당 폴더 수), 열 = 레이어·"내 담당"·"안 만든 부분", 칸 = "{correct}/{total}" 또는 "–". 아무도 풀지 않았으면 표 대신 "아직 퀴즈를 푼 팀원이 없습니다. 각자 분석하고 퀴즈를 풀면 레이어별 이해도가 보입니다." `TEAM_016`이면 "팀 프로젝트를 찾을 수 없습니다." + "← 팀으로", `TEAM_404`면 "팀을 찾을 수 없습니다." + "← 내 팀으로", 그 밖의 실패는 서버 `message`와 "다시 시도" |
| AC14 | SC-29에서 기준 분석이 있는 멤버가 | "담당 폴더 고르기"를 열면 | 내 기준 분석의 파일 목록(`GET /api/analyses/{analysisId}/files`)에서 뽑은 **폴더 트리**(파일 경로의 모든 상위 폴더, 폴더마다 "파일 {n}개")가 체크 목록으로 열리고 지금 담당 폴더가 체크돼 있다. 상위 폴더를 체크하면 그 아래 폴더는 체크가 비활성("상위 폴더에 포함")이다. "저장"을 누르면 `PUT …/ownership`을 보낸 뒤 화면을 다시 불러오고 목록을 닫는다. 10개를 넘게 고르면 "저장"이 비활성이고 "최대 10개까지 고를 수 있어요."가 보인다. 요청 중에는 "저장"이 비활성이다. 서버 400이면 목록 아래에 `details.paths`를 보여 주고 선택을 유지한다. 기준 분석이 없으면 버튼 대신 "분석을 마친 뒤 담당 폴더를 고를 수 있어요."가 보인다 |
| AC15 | 분석 상세에 `?tab=files&layer=controller`로 들어오면 | 파일 탭이 열릴 때 | 그 레이어 묶음(`[data-layer="controller"]`)으로 스크롤하고 묶음 제목을 강조한다 (`file` 쿼리가 있으면 `file`이 먼저다). 없는 레이어면 아무 일도 하지 않는다 (`AnalysisFilesTab.vue`·`AnalysisDetailView.vue`) |
| AC16 | 분석 요청 화면 SC-05를 `?sourceUrl=https://github.com/demo/study-mate`로 열면 | 화면이 뜰 때 | "저장소 주소" 방식이 선택되고 주소 입력이 그 값으로 채워진다. 동의·수준·한도 표시는 그대로이고 사람이 "분석 요청"을 눌러야 요청한다. `projectId` 쿼리가 함께 있으면 `projectId`가 먼저다 (P-1a 흐름 그대로). 500자를 넘거나 `http`로 시작하지 않으면 무시한다 |
| AC17 | SC-23에서 "분석 공유"를 열면 (#201) | 고르기 목록이 뜰 때 | 내 분석을 `size: 50`씩 불러오고, 더 있으면 목록 아래 "더 보기"로 다음 페이지를 붙인다. `DONE`이고 이 팀에 아직 공유하지 않은 것만 보인다. `hasQuiz`가 `false`인 항목은 선택할 수 없고 "퀴즈가 없어 공유할 수 없어요"가 붙는다. 고를 수 있는 항목이 하나도 없고 더 불러올 페이지도 없으면 지금 문구("공유할 수 있는 완료된 분석이 없습니다." + "분석 요청하기")를 보여 준다. 나머지 동작은 F-20b AC11과 같다 |
| AC18 | (#203) | 챌린지 상세 SC-13에서 목표를 보면 / 팀장이 SC-23에서 "팀 삭제"를 누르면 | 목표 문구 아래에 집계 기준 한 줄이 보인다 (참여 패널은 목표 문구가 없어 상세의 목표 칸에만 둔다): 개념 복습 "학습함이 된 복습만 셉니다 (퀴즈로 끝냈거나, 풀 퀴즈가 없는 카드의 복습 완료).", 퀴즈 "같은 퀴즈는 하루에 한 번만 셉니다.", 분석 "기간 안에 요청해 완료된 분석을 셉니다." (`challenge/labels.js`의 `GOAL_TYPES[].criterion`, BE `ChallengeParticipantMapper.xml` `countDoneReviews`·`countQuizDays`·`countDoneAnalyses`와 맞춘다) / 확인 대화상자가 "팀을 삭제하면 멤버, 팀에 공유한 분석 연결, 팀 목표, 팀 프로젝트와 담당 폴더가 모두 삭제됩니다. 각자의 분석과 풀이 기록은 남습니다."이다 |
| AC19 | SC-23·SC-29를 | 375px 폭에서 열면 | **페이지** 가로 스크롤이 없다 (SC-29 멤버 표는 표 영역 안에서만 가로 스크롤, NF-02). SC-29와 이번에 바꾸는 팀 화면(`TeamDetailView`·`TeamAnalysisPicker`·새 컴포넌트)은 Tailwind·F-29 토큰으로 쓰고 라이트·다크 모두 글자가 읽힌다. 조회는 `useLatestRequest`로 해서 팀·프로젝트를 빠르게 바꿔도 늦은 응답이 화면을 덮지 않는다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다 (contract-checker, CI가 검사). Swagger Tag: **`팀`**. 새 클래스는 `com.vibenote.team`: `TeamProjectController`(5개 엔드포인트), `TeamProjectService`, `TeamProjectMapper`(+ `mapper/team/TeamProjectMapper.xml`), `TeamProjectUnderstandingCalculator`(순수 계산, 단위 테스트), `OwnershipPaths`(경로 정리·검증·포함 판정, 단위 테스트), `team/dto`의 새 DTO. 모든 엔드포인트는 **로그인 필요**이고 `UserService.getActiveMember`로 탈퇴 회원을 막는다. 멤버·팀장 판단은 `TeamService`의 기존 메서드를 쓴다. `TeamProjectMapper.xml`은 `projects`·`project_versions`·`analyses`·`analysis_files`·`analysis_concepts`·`quizzes`·`quiz_questions`·`quiz_attempts`·`quiz_answers`를 **읽기만** 한다.
> 분석 쪽 변경은 `GET /api/analyses` 응답에 `hasQuiz` 하나를 더하는 것뿐이다 (AC10).

### `POST /api/teams/{id}/projects` (팀장, 저장소 등록)

- 요청 `{ "sourceUrl": "https://github.com/demo/study-mate" }`
- 응답 `201`

```json
{ "id": 7, "name": "study-mate", "sourceUrl": "https://github.com/demo/study-mate", "createdAt": "2026-12-03T10:00:00+09:00" }
```

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | `sourceUrl` 없음·형식 오류 (`details.sourceUrl`) |
| 401 | AUTH_401 | 토큰 없음·만료·탈퇴 |
| 403 | TEAM_403 | 팀원이 요청 (형식 검증보다 먼저) |
| 404 | TEAM_404 | 없는 팀·멤버가 아닌 팀 |
| 409 | TEAM_014 | 같은 정규화 주소가 이미 팀에 있음 |
| 409 | TEAM_015 | 팀 프로젝트 3개 초과 (`TEAM_014`보다 뒤) |

### `GET /api/teams/{id}/projects` (멤버)

- 응답 `200` (`TeamProjectSummaryResponse[]`, 최대 3개, 페이지 없음)

```json
[
  {
    "id": 7,
    "name": "study-mate",
    "sourceUrl": "https://github.com/demo/study-mate",
    "createdBy": { "userId": 3, "nickname": "백엔드담당" },
    "createdAt": "2026-12-03T10:00:00+09:00",
    "memberCount": 4,
    "analyzedMemberCount": 2
  }
]
```

- 에러: 401 `AUTH_401` · 404 `TEAM_404`

### `GET /api/teams/{id}/projects/{projectId}` (멤버, 팀 프로젝트 상세·이해도)

- 응답 `200` (`TeamProjectDetailResponse`)

```json
{
  "id": 7,
  "name": "study-mate",
  "sourceUrl": "https://github.com/demo/study-mate",
  "createdAt": "2026-12-03T10:00:00+09:00",
  "memberCount": 3,
  "analyzedMemberCount": 2,
  "solvedMemberCount": 2,
  "modules": [
    { "layer": "controller", "correct": 1, "total": 3, "correctRate": 33 },
    { "layer": "vue", "correct": 1, "total": 1, "correctRate": 100 },
    { "layer": "other", "correct": 1, "total": 1, "correctRate": 100 }
  ],
  "members": [
    {
      "userId": 3,
      "nickname": "새싹개발자",
      "role": "OWNER",
      "analysis": { "analysisId": 42, "level": "BEGINNER", "versionNumber": 2, "createdAt": "2026-12-03T11:00:00+09:00" },
      "hasQuiz": true,
      "ownedPaths": ["frontend/src/views"],
      "lastAttempt": { "attemptId": 91, "score": 3, "total": 4, "createdAt": "2026-12-03T12:00:00+09:00" },
      "modules": [
        { "layer": "controller", "correct": 1, "total": 2 },
        { "layer": "vue", "correct": 1, "total": 1 },
        { "layer": "other", "correct": 1, "total": 1 }
      ],
      "mine": { "correct": 1, "total": 1 },
      "notMine": { "correct": 1, "total": 2 }
    },
    {
      "userId": 5, "nickname": "프론트담당", "role": "MEMBER",
      "analysis": null, "hasQuiz": false, "ownedPaths": [], "lastAttempt": null,
      "modules": [], "mine": null, "notMine": null
    }
  ],
  "me": { "userId": 3, "analysisId": 42 }
}
```

- `modules[].correctRate` = `round(correct ÷ total × 100)` 정수. `total`이 0인 레이어는 넣지 않는다. 레이어 순서는 F-20b와 같다 (`controller, service, mapper, vue, js, config, domain, other`, 레이어가 없거나 알 수 없는 값이면 `other`).
- `analysis.versionNumber`는 P-1a 버전 번호이고, 버전이 없으면 `null`이다.
- 에러: 401 `AUTH_401` · 404 `TEAM_404`·`TEAM_016`

### `DELETE /api/teams/{id}/projects/{projectId}` (팀장)

- 응답 `204`
- 에러: 401 `AUTH_401` · 403 `TEAM_403` · 404 `TEAM_404`·`TEAM_016`

### `PUT /api/teams/{id}/projects/{projectId}/ownership` (멤버, 내 담당 폴더)

- 요청 `{ "paths": ["frontend/src/views", "backend/src/main/java/com/demo/auth"] }`
- 응답 `200` `{ "paths": ["frontend/src/views", "backend/src/main/java/com/demo/auth"] }` (정리한 결과)
- 에러: 400 `COMMON_400`(`details.paths`) · 401 `AUTH_401` · 404 `TEAM_404`·`TEAM_016`

### `GET /api/analyses` (변경, #201)

- 항목에 `"hasQuiz": true` 추가 (`quizzes` 행이 있으면 `true`). 그 밖은 그대로.

### 새 에러 코드 (`docs/conventions.md` 3절 `TEAM`에 추가)

| 코드 | 상태 | 문구 |
|---|---|---|
| TEAM_014 | 409 | 이미 팀에 등록한 저장소입니다. |
| TEAM_015 | 409 | 팀 프로젝트는 최대 3개까지 등록할 수 있습니다. |
| TEAM_016 | 404 | 팀 프로젝트를 찾을 수 없습니다. |

## 4. DB 변경

- Flyway: `V22__team_projects.sql` (번호는 구현 시작 때 `node scripts/next-migration.mjs`로 다시 확인)

```sql
CREATE TABLE team_projects (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    team_id     BIGINT       NOT NULL,
    source_url  VARCHAR(500) NOT NULL COMMENT '정규화한 저장소 주소 (projects.source_url과 같은 규칙)',
    name        VARCHAR(100) NOT NULL,
    created_by  BIGINT       NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_team_projects_url (team_id, source_url),
    CONSTRAINT fk_team_projects_team    FOREIGN KEY (team_id)    REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_team_projects_creator FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE team_project_ownerships (
    team_project_id  BIGINT       NOT NULL,
    user_id          BIGINT       NOT NULL,
    position         INT          NOT NULL COMMENT '고른 순서 (응답 순서)',
    path             VARCHAR(300) NOT NULL,
    PRIMARY KEY (team_project_id, user_id, position),
    KEY idx_team_project_ownerships_user (user_id),
    CONSTRAINT fk_tpo_project FOREIGN KEY (team_project_id) REFERENCES team_projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpo_user    FOREIGN KEY (user_id)         REFERENCES users (id)         ON DELETE CASCADE
);
```

- 팀장이 회원 탈퇴하면 팀이 지워지므로(F-20a) `created_by` CASCADE는 팀 삭제와 결과가 같다.
- 사용 테이블 (읽기): `teams`·`team_members`·`users`·`projects`·`project_versions`·`analyses`·`analysis_files`·`analysis_concepts`·`quizzes`·`quiz_questions`·`quiz_attempts`·`quiz_answers`
- 주소 비교: `projects.source_url = team_projects.source_url` (둘 다 `RepositoryUrl.normalized()`, 열 콜레이션이 대소문자를 구분하지 않는다)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-23 `/teams/:id` → `TeamDetailView.vue` (팀 프로젝트 영역 추가, Tailwind 이전) · **새 SC-29** `/teams/:id(\d+)/projects/:projectId(\d+)` → `views/team/TeamProjectView.vue` (`routes/team.js`, 로그인 필요) · SC-05 `AnalysisRequestView.vue` (`?sourceUrl=`) · SC-07 `AnalysisDetailView.vue`·`AnalysisFilesTab.vue` (`?layer=`) · SC-13 챌린지 상세·참여 패널 (집계 기준 한 줄) |
| 컴포넌트 | 새 `components/team/TeamProjectList.vue`(SC-23 영역·등록 폼), `TeamProjectMembersTable.vue`(멤버 × 레이어·내 담당·안 만든 부분), `OwnershipPicker.vue`(폴더 트리 체크 목록). `ModuleUnderstandingBars.vue`는 `correct`·`total`과 "내 분석에서 보기" 링크를 받도록 넓히고 F-20b SC-24 동작은 그대로 둔다. `TeamAnalysisPicker.vue`(#201) |
| 유틸 | 새 `utils/folderTree.js` (`buildFolderTree(paths)` 파일 경로 → 폴더·파일 수, `isCovered(path, selected)`), 단위 테스트 |
| API 함수 | `src/api/teams.js`에 `createTeamProject`·`fetchTeamProjects`·`fetchTeamProject`·`deleteTeamProject`·`updateMyOwnership` |
| 상태별 UI | AC12~AC14의 로딩·빈 상태·에러. 요청 중 버튼 비활성 |
| 이전 | 바꾸는 팀 화면(`TeamDetailView`·`TeamAnalysisPicker`)과 새 화면은 Tailwind·토큰 + `useLatestRequest`로 쓰고 #250의 해당 칸을 체크한다. `TeamListView`·`TeamUnderstandingView`·`TeamAnalysisList`·`TeamChallengeList`와 챌린지 화면 스타일은 AM-1이 옮긴다 (#203은 문구만 더한다) |

## 6. LLM (AI 기능만)

없음. 분석은 기존 요청 API로 각 팀원이 하고, 면접 `NOT_MINE`은 T-1b에서 한다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2·AC3·AC4·AC11 | `TeamProjectApiTest#AC1_…`~`AC4_…`, `AC11_…` | MockMvc 통합 (Testcontainers MySQL) |
| AC5·AC6 | `TeamProjectApiTest#AC5_…`·`AC6_…`, `OwnershipPathsTest` | MockMvc 통합 + 단위 |
| AC7·AC8 | `TeamProjectApiTest#AC7_…`·`AC8_…`, `TeamProjectUnderstandingCalculatorTest` | MockMvc 통합 + 단위 |
| AC9 | `TeamProjectApiTest#AC9_…` (탈퇴·내보내기·팀 삭제·회원 탈퇴) | MockMvc 통합 |
| AC10 | `AnalysisControllerTest#T1a_AC10_…` | MockMvc 통합 |
| AC12 | `components/team/__tests__/TeamProjectList.spec.js`, `views/team/__tests__/TeamDetailView.spec.js` | Vitest |
| AC13·AC14 | `views/team/__tests__/TeamProjectView.spec.js`, `components/team/__tests__/OwnershipPicker.spec.js`, `utils/__tests__/folderTree.spec.js` | Vitest |
| AC15 | `components/analysis/__tests__/AnalysisFilesTab.spec.js` | Vitest |
| AC16 | `views/__tests__/AnalysisRequestView.spec.js` | Vitest |
| AC17 | `components/team/__tests__/TeamAnalysisPicker.spec.js` | Vitest |
| AC18 | `views/challenge/__tests__/ChallengeDetailView.spec.js#T-1a AC18`, `TeamDetailView.spec.js` (AC15 확인 취소 테스트의 팀 삭제 문구) | Vitest |
| AC19 | ui-verifier (SC-23·SC-29, 데스크톱·375px, 라이트·다크) | 화면 점검 |

## 8. 범위 밖

- 면접 "내가 안 만든 부분"(`NOT_MINE`) 질문 → **T-1b** (12/03~12/05로 당김, 면접 프롬프트에 담당 폴더 전달, `docs/specs/T-1b-interview-not-mine.md`)
- 같은 버전·수준 분석을 팀원이 함께 열기 (분석 권한 확장. 12-02 결정으로 하지 않음)
- 팀 프로젝트 화면에서 바로 분석 요청 (요청 화면에 주소만 채워 보낸다. 동의·한도 화면을 다시 만들지 않는다)
- F-20b 공유 분석·팀 목표를 팀 프로젝트로 바꾸기, 팀 목표의 팀 프로젝트 기준 집계
- 팀원이 다른 팀원의 담당 폴더를 대신 정하기, 담당 폴더 겹침 검사, git 작성자 기반 자동 담당
- 약한 레이어에서 카드 묶음 복습 담기·추천 (파일 설명에서 기존 카드·복습 버튼을 쓴다)
- 팀 활동 알림 (NT-2), 팀 프로젝트 새 커밋 배지 (각자 내 프로젝트 화면에서 P-1a 배지를 본다)
- `TeamListView`·`TeamUnderstandingView`·`TeamAnalysisList`·`TeamChallengeList`·챌린지 화면의 Tailwind 이전 (AM-1)
- DS-09 데모 데이터에 팀 프로젝트 넣기 (ST-1 시연 사전 분석 때 화면에서 만든다)

## 9. 결정 필요

- 없음 (12-02 사용자 결정: 각자 분석, F-20b 유지 + #201 수정, NOT_MINE은 T-1b·프롬프트 전달, T-1a·T-1b로 나눔. 등록은 팀장만·팀당 3개·담당 폴더 10개는 이 spec에서 정함)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/T-1a-team-project`
- [x] Flyway 마이그레이션 `V22__team_projects.sql`
- [x] AC별 실패 테스트 작성 (red 확인: BE 20개 실패 — 새 API 404·hasQuiz 없음)
- [x] BE 구현 (green: team·AnalysisControllerTest·OpenApiExportTest 119개 통과)
- [x] FE 구현 (green: verify fe 통과, 무관한 UserProfileView 타임아웃 1건은 단독 재실행 통과)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과 (불일치 없음, 약 45개)
- [x] ui-verifier 통과 (SC-23·SC-29·없는 프로젝트, 데스크톱·375px, 다크 데스크톱, 실질 문제 0)
- [x] reviewer 지적 사항 반영 (반드시 수정 1: AC17 안내 조건. 권장 7 모두: 담당 폴더 저장 때 팀 행 잠금, 등록 뒤 id 직접 조회, 06 SC-05·07·13, AC18 테스트 이름·7절 이름, 트리에 없는 담당 폴더 표시, JSDoc)
- [x] 산출물 반영: `03-ERD.md`(team_projects·team_project_ownerships), `06-화면설계서.md`(SC-23 팀 프로젝트 영역·새 SC-29·SC-05·SC-07·SC-13), `01` 요구사항 정의서(T-1), `conventions.md` 3절 `TEAM_014~016`, `.github/CODEOWNERS`(새 파일이 기존 team 경로 밖이면), #250 칸 체크
- [x] PR CI 초록 + Codex COMPLETE (7667795, 1차 실패 → P2 1건 수정 → 지적 없음)
- [x] 상태 DONE (PR #317)
