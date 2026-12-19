# NU-3 UX 정리와 추가 기능

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #536) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | NU-3 (로드맵 `NU-3`, PR 본문 `Roadmap: NU-3`) |
| 우선순위 | 동결 뒤 예외 (12-16 시안 대조·UX 점검·앱 실측 뒤 사용자가 범위를 정함) |
| 영역 오너 | A 김동환. 공통(셸·라우터 메뉴 메타·`ConceptListView`·`ConceptDetailView`·`AdminLayout`)과 B 화면(`views/community/FeedView`·`PeopleView`·`routes/community.js`·`views/landing`)도 NU-1·NU-2처럼 A가 고치고 PR에서 김준섭을 @멘션한다 (9절 1) |
| 관련 필수 요구사항 | ⑬ (화면·UI), ⑦ 학습(퀴즈·복습) |
| 의존 spec | NU-1 (새 UI 물음길), NU-2 (실측 버그), F-14·L-1b·L-1c (퀴즈·오답 노트·복습), UC-2 (문항 근거 `evidence`), F-10 (개념 등장 위치), WP-7b (내 말로 설명), I-1b (면접 피드백), WP-10 (팀 현황), V-3·WP-14 (시연 6장면 선택자), AX-1 C6 (분석 결과 화면·코드 지도, 레인 `ax-1`) |
| 관련 이슈 | #532 (Q-Mobile 잔여 차이, 이 spec이 흡수. 파일 탭 항목만 AX-1) |
| 근거 자료 | `.harness/review/02-UX-사용자관점.md`(B1~B8·A1~A6·C1~C9, 5절 상위 5개), `04-앱-실측.md`(2절 API 실측, 8절 FE만/BE 필요 판정), `01-시안-구현-비교.md`(1·3절 근거 없는 차이, 2절 추가 기능 표) |
| 승인 | 김동환 2026-12-17 (9절 결정 1~7 추천안대로) |

## 1. 목적

새 UI는 "질문 → 코드 → 개념 → 퀴즈 → 복습 → 면접"을 다 갖췄지만 실측(04)과 페르소나 점검(02)에서 두 가지가 드러났다. ① **학습 루프가 내 코드로 돌아가지 않는다**: 퀴즈 해설·오답 노트·오늘 복습에 "내 코드의 이 줄" 링크가 없고, 복습 앞면에 답(정의)이 그대로 보인다. ② **메뉴·탭·글이 너무 많다**: 옆 메뉴 16개(시안 7개), 대시보드 9구역, 팀 화면의 0 지표가 위험 신호를 가린다.
NU-3은 이 둘을 고치고, 기존 API로 되는 추가 기능 4개(면접 리허설, 설명 기록 비교, Markdown 복사, 코드 지도 표 보기)와 시안과 근거 없이 다른 7곳(+ #532)을 시안대로 맞춘다. 성공 기준은 서비스 정의 그대로 "내 프로젝트를 코드 근거(파일:줄)로 설명"이다.

### 1.1 나누기 (커밋 묶음)

| 묶음 | 내용 | AC |
|---|---|---|
| C1 | 학습 루프 근거 링크 (BE DTO 3개 + FE 3화면, 복습 앞면 가리기) | AC1~AC6 |
| C2 | 메뉴 16→7, 복습 한 화면, 피드+사람 한 화면, 면접 입구 하나, 헤더 이동 경로, 옛 경로 redirect | AC7~AC13 |
| C3 | 대시보드 3구역 + 설명 준비도 (BE 집계 API 1개) | AC14~AC17 |
| C4 | 팀 "약한 곳 → 할 일", 팀 현황 요약 4칸·멤버 한 줄 | AC18~AC21 |
| C5 | 긴 글 줄이기 (도식·접기) + 시안 차이 나머지 + #532 | AC22~AC31 |
| C6 | 추가 기능 4개 | AC32~AC39 |
| 공통 | 시연 6장면 회귀·접근성·문서 | AC40~AC42 |

PR 하나로 올리되, 12/20까지 다 못 하면 C6부터 떼어 `NU-3b`로 미룬다 (9절 2).

### 1.2 일정과 머지 시점

- **O-1b 최종 배포(12/18~12/20)는 develop으로 이미지를 만든다.** NU-3은 그 배포가 끝난 뒤, REL-1 리허설(12/21) 전에 머지하고 **따로 한 번 더 배포**한다 (배포는 O-1b 절차 그대로, 시연 사전 분석·DB는 건드리지 않는다). 머지 시점은 사용자와 확인한다 (9절 3).
- AX-1(레인 `ax-1`)이 분석 결과 화면(`AnalysisDetailView`·탭 9→6·다음 할 일 하나)·코드 지도(`AnalysisStructureTab`)·분석 요청 동의 도식(`AnalysisRequestView`)을 고친다. NU-3은 **그 파일을 고치지 않는다**. 예외 두 곳(AC25 분석 요청 확인 체크리스트, AC39 코드 지도 표 보기 연결)은 AX-1이 develop에 머지된 뒤 `git merge origin/develop`로 받고 한두 줄만 더한다. 근거 링크가 가리키는 분석 결과 쿼리(`?tab=files&file=<fileId>&lines=a-b`)는 develop·AX-1이 유지하는 이름(AX-1 AC42)을 따른다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다 (`AC1_…`). 화면 측정 AC는 ui-verifier(레인 BE :8081 `local,demo` + FE :5174)의 Playwright 측정값을 PR 본문에 적는다. **시연 선택자**(`scripts/lib/demo/scenes.mjs`)는 바꾸지 않는다: `[data-part=explanation]`·`[data-message=score]`·`li[data-question]`·`label[data-choice]`·`[data-action=submit]`, `a[data-project-id]`, `a[data-team-card]`·`[data-action=open-status]`·h1 "팀 현황"·`section[data-section=ownership-map]`·`[data-member-row] [data-role=me]`, `section[data-section=today-panel]`, 개념 상세 `복습 평가` 그룹·`[data-review-due]`·`[data-action=add-review-plan]`.

### 2.1 학습 루프 근거 링크 (C1)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 근거(`quiz_questions.evidence`)가 있는 문항을 푼 회원 | `POST /api/quizzes/{id}/attempts`·`GET` 풀이 상세 응답을 보면 | 문항마다 `evidence: {path, quote, fileId, startLine, endLine}`가 온다. `fileId`는 그 분석의 같은 경로 파일, 줄은 원문에서 인용을 찾은 1-기준 범위다. 근거가 없거나(UC-2 전 문항) 경로가 분석 파일에 없으면 `evidence: null`, 인용을 원문에서 못 찾으면 `fileId`만 있고 줄은 null |
| AC2 | 같은 회원 | `GET /api/users/me/wrong-notes` 항목을 보면 | AC1과 같은 `evidence`가 항목마다 온다. 응답을 만들 때 파일 원문은 (분석, 경로) 묶음마다 한 번만 읽는다 (항목 수만큼 조회하지 않는다) |
| AC3 | 오늘 복습할 카드가 있는 회원 | `GET /api/review-plans/today` 항목을 보면 | `myCode: {analysisId, analysisTitle, fileId, filePath, startLine, endLine}`가 온다 = 이 개념이 **내 분석에** 나온 가장 최근 위치 (F-10 `appearances`와 같은 규칙, 줄이 파일 밖이면 줄만 null). 내 분석에 나온 적이 없으면 null |
| AC4 | 퀴즈 결과 화면 (`/analyses/:id/quiz` 제출 뒤) | 문항 해설(`[data-part=explanation]`)을 보면 | `evidence`가 있으면 해설 아래에 "내 코드에서 확인 · `파일이름:a–b`" 링크(`[data-action=open-evidence]`)가 있고, 누르면 `/analyses/:id?tab=files&file=<fileId>&lines=a-b`로 가 그 줄이 형광펜으로 보인다. 인용문은 링크 아래 코드 글꼴 1~5줄로 보인다. `evidence`가 없고 개념이 있으면 그 분석의 개념 등장 위치(`/api/analyses/{id}/concepts`)로 같은 링크를 만들고 "개념이 나온 줄"이라고 적는다. 둘 다 없으면 링크가 없다 |
| AC5 | 오답 노트 (`/review?tab=wrong`) | 틀린 문항을 펼치면 | AC4와 같은 근거 링크가 "이 문항 다시 풀기" 옆에 있다 (`evidence` 우선, 없으면 링크 없음). 빨간 "n번 틀림"은 회색 보조 글자 "틀린 횟수 n"으로 바꾼다 (02 L5) |
| AC6 | 오늘 복습 카드 (`TodayReviewView`, `article[data-card]`) | 앞면(`[data-face=front]`)을 보면 | 제목과 **"내 코드의 이 줄은 왜 이렇게 썼을까?"**(`myCode`가 있을 때, `파일이름:a–b` 표시) 또는 "이 개념을 내 말로 설명해 보세요"(없을 때)만 보이고, 지금 앞면에 있는 **개념 요약 문장(`concept.summary`)은 앞면에 없다** (뒷면으로 옮김). "답 보기"(`[data-action=reveal]`)를 누르면 뒷면 맨 위에 요약과 "내 코드에서 보기" 링크(`[data-action=open-my-code]`, AC4와 같은 주소)가 보인다. 카드 아래 "내 말로 설명하기"(`SelfExplainPanel compact`)와 평가 버튼 동작(WP-7 AC10 유지)은 그대로다 |

### 2.2 메뉴·화면 합치기 (C2)

| ID | Given | When | Then |
|---|---|---|---|
| AC7 | 로그인 회원 (1280) | 옆 메뉴를 보면 | 항목이 **7개**다: 대시보드 / 내 코드: **내 프로젝트**·**면접 준비** / 학습: **복습**·**개념 카드** / 함께: **팀**·**커뮤니티**. 관리자에게는 지금처럼 묶음 밖 "관리자"가 더 있다. 비회원 상단 메뉴(샘플 체험·개념 카드·커뮤니티·공개 분석·챌린지)는 그대로다 |
| AC8 | 옆 메뉴에서 빠진 화면 (분석 요청·내 분석·프로젝트·샘플 체험 / 공개 분석·챌린지·피드) | 그 화면에 있으면 | 해당 메뉴 항목(내 프로젝트 / 커뮤니티)이 현재 위치로 강조되고, 화면 머리에 **묶음 탭 줄**(`nav[data-section-tabs]`, 링크 탭: 내 프로젝트 = "분석 기록·프로젝트·샘플", 커뮤니티 = "글·공개 분석·소식·챌린지")이 있어 한 번에 옮겨 간다. "분석 요청"은 내 프로젝트 화면의 주 버튼으로 남는다 |
| AC9 | 복습 | `/review`를 열면 | 한 화면에 탭 3개(`오늘`·`이번 주 계획`·`틀린 문항`, `?tab=plans|wrong`, 기본 오늘은 쿼리 없음)가 있고 각각 지금의 오늘 복습·복습 계획·오답 노트 내용이다 (공용 `BaseTabs`, `ProjectInterviewView`의 쿼리 동기화 방식). 탭은 키보드(←/→)로 옮긴다. 탭을 바꾸면 주소 쿼리가 바뀌고 뒤로 가기로 돌아온다. 세 화면의 h1은 탭 안에서 h2가 된다 |
| AC10 | 옛 주소 | `/review-plans`(쿼리 포함)·`/wrong-notes`(쿼리 포함)·`/people`로 들어오면 | 각각 `/review?tab=plans&…`·`/review?tab=wrong&…`·`/feed?tab=people`로 **바꿔 보낸다**(쿼리 보존). 앱 안의 기존 링크(`"틀린 문항은 오답 노트에서"`, 퀴즈 결과의 "오답 노트", 알림 링크 등)는 새 주소를 직접 가리킨다 |
| AC11 | 피드 | `/feed`를 열면 | `BaseTabs` 탭 2개 `팔로우 중 소식`(기본)·`사람 찾기`(`?tab=people`, 지금 PeopleView 내용, 검색어 `?q=`도 그대로)가 있다. 소식이 비면 빈 상태에 "사람 찾기" 탭으로 가는 버튼이 있다 |
| AC12 | 면접 | 앱 안의 "면접 준비"·"면접 연습" 링크(대시보드 준비도, 퀴즈 결과, 프로젝트 상세)를 누르면 | 모두 `/interview` 또는 `/projects/:id/interview` **한 곳**으로 간다 (분석 결과의 면접 탭 제거·`?tab=interview` 바꿔 보내기는 AX-1 AC42). 면접 홈 카드는 그림 대신 준비도 한 줄("질문 12 · 답 3 · 잘 답함 1", AC16 API)을 보인다(C6). `a[data-project-id]`는 그대로다 |
| AC13 | 로그인 회원 (≥1024) | 셸 화면을 보면 | 헤더 왼쪽에 **이동 경로**(`nav[aria-label="이동 경로"]`, 예: "함께 / 챌린지", "학습 / 복습 / 틀린 문항")가 있다. 마지막 칸은 `aria-current="page"`. 헤더 검색(범위 선택·검색어·이동 Ctrl K)은 그대로 두고, 폭이 모자라면(<1280) 이동 경로를 묶음 이름 없이 화면 이름만 보인다. 모바일(<1024)에는 없다 |

### 2.3 대시보드 3구역 (C3)

| ID | Given | When | Then |
|---|---|---|---|
| AC14 | 로그인 회원 | `/dashboard`를 열면 | 구역이 **3개**다: ① **오늘의 길**(`section[data-section=today-panel]`) ② **내 프로젝트**(`section[data-section=my-projects]`) ③ **기록 더 보기**(`details[data-section=more-records]`, 기본 접힘: 학습 현황·AI 사용량·능력단위 진행·직무 지도·참여 중 챌린지·맞춤 추천). 이 밖의 구역은 없다 |
| AC15 | 분석이 0개인 새 회원 | 대시보드를 열면 | 오늘의 길이 **"처음 오셨네요" 체크리스트를 첫 상태로** 보이고(지금 `OnboardingSteps` 내용), 주 버튼은 "내 코드 분석 요청" 하나다. 0만 있는 카드(오늘 복습 0개·0/3·연속 0일·0 지표)는 보이지 않는다 (C3) |
| AC16 | 분석이 있는 회원 | 오늘의 길을 보면 | ① 오늘 복습 n개 → "복습 시작"(`/review`) ② 오늘 진행 막대 "오늘 N장 했어요 / 목표 M장"(#532, 목표는 지금 학습 목표 값) ③ 다음 개념 1개(학습 경로 다음) 순서의 한 줄 길이다. 오늘 복습이 0이면 ①은 "오늘 복습 끝" 표시로 바뀌고 카드는 따로 나오지 않는다 (02 2-2 "오늘 복습 2번" 제거) |
| AC17 | 면접 질문을 만든 프로젝트가 있는 회원 | 내 프로젝트 구역을 보면 | 최근 프로젝트 최대 3개가 행마다 최근 분석 상태와 **설명 준비도** "질문 n · 답한 질문 m · 잘 답한 질문 k"(막대 하나)와 "면접 연습 →"(`/projects/:id/interview`)를 보인다. 데이터는 `GET /api/users/me/interview-readiness`(3절) 한 번이다. 질문이 없으면 "면접 질문 만들기 →" |

### 2.4 팀 "약한 곳 → 할 일" (C4)

| ID | Given | When | Then |
|---|---|---|---|
| AC18 | 팀 현황 (`/teams/:id/status`) | 화면을 열면 | 순서가 h1 "팀 현황" → **약한 곳**(`section[data-section=weak-spots]`: 설명할 수 있는 팀원이 0명인 담당 폴더, 많을수록 위. 행마다 "담당자에게 질문하기"·"내 분석에서 이 폴더 보기") → 요약 4칸 → 멤버 → 담당 지도(`section[data-section=ownership-map]`) 다. 약한 곳이 없으면 "모든 담당 폴더를 누군가 설명할 수 있어요" 한 줄 |
| AC19 | 팀 현황 요약 | 기간(7·30일)을 바꾸면 | 시안처럼 숫자 **4칸 카드**(진행 중 목표·분석·퀴즈 풀이·복습 완료)다. 4개가 모두 0이면 카드 대신 한 줄 "이번 기간 기록이 없어요"(C8). 글꼴은 본문 글꼴(고정폭·넓은 자간 아님, 04 N6) |
| AC20 | 팀 현황 멤버 행 (`[data-member-row]`) | 1280에서 보면 | 시안처럼 **한 줄**(이름·활동 요약·"담당 2곳 모두 설명했어요" 류 한 문장)이고, 자세한 숫자는 "자세히"를 펼쳐야 보인다. `[data-role=me]`는 그대로다 |
| AC21 | 팀 프로젝트 (`/teams/:id/projects/:pid`) | 화면을 열면 | 맨 위에 **가장 약한 층 1줄**("서비스 층을 설명할 수 있는 팀원이 1/4명") + "담당자에게 묻기"·"내 분석에서 이 층 보기" 버튼이 있고, 레이어별·멤버별 표·능력단위별 이해도는 "전체 표 보기" 접힘 안에 있다 (02 T3). 팀 이해도 화면의 목표 진행 도식과 "3/4명 달성" 목록은 도식 하나에 숫자를 붙여 한 번만 보인다 (A5) |

### 2.5 긴 글 줄이기·시안 차이·#532 (C5)

| ID | Given | When | Then |
|---|---|---|---|
| AC22 | 랜딩 (`/`) | 히어로 아래를 보면 | 점 목록 한 줄("AI로 만든 프로젝트를 내 지식으로 · …")이 없고 학습 흐름은 길 위 정거장 4개(LandingSteps) 한 번만 나온다 (A6). 히어로의 "이미 계정이 있다면 로그인"이 없다 (C9, 헤더 로그인은 그대로). 장면 1 선택자(`region '샘플 코드 지도 둘러보기'`·`[data-tour-step]`)는 그대로다 |
| AC23 | 분석 요청 (`/analyses/new`), 팀이 없는 회원 | ZIP을 고르면 | "ZIP 분석은 팀 프로젝트에 연결되지 않아요"가 보이지 않는다. 팀이 있는 회원에게는 지금처럼 보인다 (C7). 팀 목록(`GET /api/users/me/teams`)을 불러오는 동안은 그리지 않고, 못 불러오면 보인다 (#537 리뷰) |
| AC24 | 개념 카드 목록 (`/concepts`) | 처음 열면 | 시안처럼 검색·능력단위·카테고리·정렬이 **한 줄**이고, "능력단위로 찾기" 칩 묶음은 **접혀** 있다(`details`, 펼치면 지금 칩·직무 탭 그대로). 상태 칩은 "내 카드" 탭 안에서만 보인다. 1280×900 첫 화면에 카드가 한 줄 이상 보인다 (L4·C4) |
| AC25 | 분석 요청 (AX-1 머지 뒤) | 오른쪽 "요청 전에 확인"(`ul#missing-list[data-section=missing]`)을 보면 | 지금 ■/□ 목록(입력 형식·범위·동의·막힘)에 시안의 **설명 수준** 행을 더해 시안 순서(저장소 주소 또는 ZIP · 설명 수준 · 코드 전송 동의)로 보이고, 모두 ■이면 목록 아래 "요청할 수 있어요"가 보인다. 390에서는 이 목록이 요청 버튼 바로 위에 온다 (R4). `aria-describedby`·`input[name=consent]`·AX-1 도식은 그대로다 |
| AC26 | 복습 계획 탭 (`ReviewPlanItem`) | 1280에서 보면 | 시안처럼 계획 한 건이 **한 줄 행**(체크·카드 이름 링크·사유 배지·"평가하기"·삭제)이다. 지금 행에 들어 있는 `ConceptCard` 전체(요약·평점·찜)는 빠진다. `data-plan-id`·`data-action=grade-plan|remove|undo-remove`는 그대로다. 1280×900에서 행이 8개 이상 보인다 (L6) |
| AC27 | 프로젝트 면접 질문 탭 | 질문이 여러 개이면 | 시안처럼 **첫 질문만 펼치고** 나머지는 한 줄 목록(번호·분류·질문 첫 줄·답 상태 모양)이다. 누르면 그 질문이 펼쳐진다(하나만 펼침이 아니라 여럿 펼칠 수 있음). 번호는 분류와 상관없이 **Q1부터 이어진다**. "다시 만들기"는 목록 **아래**에 있다 (#532) |
| AC28 | 면접 질문 근거 | 질문을 펼치면 | 근거가 `파일이름:a–b`로 짧게 보이고(전체 경로는 `title`), 근거 파일이 속한 **층 막대**(기존 `LayerStack`, 근거 층만 진하게)와 범례 한 줄 "근거 2곳 모두 서비스 층에 있어요"가 있다. 관련 개념이 있으면 "관련 카드" 링크가 있다 (#532) |
| AC29 | 면접 답 타이머 (`InterviewAnswerBox` `TIMER_OPTIONS`, 지금 끔·60초·120초) | 선택지를 보면 | 시안처럼 "끄기·1분·2분·3분"이다 (기본 끄기, `localStorage` `vibenote.interviewTimer`의 옛 값 60·120은 그대로 읽힌다). 기존 `elapsedSeconds` 전송은 그대로다 (#532) |
| AC30 | 퀴즈 풀이 화면 | 위쪽을 보면 | 뒤로 가기가 "`<분석 제목>` 분석으로 돌아가기"이고, 번호 원 손글씨 장식이 시안 위치(번호 왼쪽 위)에 있다 (#532) |
| AC31 | 관리자 (`/admin`) | 관리 메뉴를 보면 | 맨 위에 **"관리자 홈"** 항목(이미 있는 `admin-home` route에 `meta.adminNav` order 0, 아이콘 `LayoutDashboard`)이 있어 7개다. `/admin`에 있을 때만 강조되고 하위 화면에서는 각 항목이 강조된다 (01 1-7) |

> **UX-4(12-19)로 바뀜** (AU-1 AC55, 결정로그 12-19): AC31 "관리자 홈" 메뉴는 없어졌다. 관리자 화면은 앱 옆 메뉴 + 관리 탭 줄(개념 카드 · 챌린지 · 신고 처리 · 가입 초대)이고 `/admin`(`admin-home`)은 개념 카드로 보낸다.

### 2.6 추가 기능 4개 (C6, FE만)

| ID | Given | When | Then |
|---|---|---|---|
| AC32 | 프로젝트 면접 질문 탭, 질문이 2개 이상 | "리허설 시작"(`[data-action=start-rehearsal]`)을 누르면 | **리허설 모드**: 질문을 한 번에 하나씩(Q1→…) 보이고, 타이머(AC29 선택값)·답 칸·"제출하고 다음"이 있다. 제출은 기존 답 API(`POST /api/interview-questions/{id}/answers`)를 쓰고, 피드백이 오면 그 자리에서 보인다. 꼬리 질문이 있으면 "꼬리 질문 답하기"·"넘어가기"를 고른다. "그만하기"로 언제든 끝낸다 |
| AC33 | 리허설 | 마지막 질문을 끝내거나 그만하면 | **돌아보기**: 질문마다 등급(잘 답함·일부·부족·답 없음, 모양+글자)과 짚은 것·빠진 것 수, 총 걸린 시간이 표로 보이고, 빠진 것이 있는 질문은 "다시 답하기"로 그 질문에 돌아간다. 오늘 피드백 한도를 다 쓰면 리허설은 답만 저장하고 "피드백은 한도가 풀리면 받을 수 있어요"를 보인다 (지금 한도 규칙 그대로) |
| AC34 | 개념 상세 `SelfExplainPanel`(지금은 최근 1개만 보인다), 내 말로 설명 기록(`GET /api/concepts/{id}/self-explanations`, 최근 5개)이 DONE으로 2개 이상 | "지난 설명 보기"를 펼치고 "설명 기록 비교"(`[data-action=compare-explanations]`)를 열면 | 두 기록(기본 가장 오래된 것 ↔ 최근 것, 바꿀 수 있음)을 나란히 보이고, 단어 단위로 **더한 말**(밑줄)·**지운 말**(취소선)을 표시하고, 피드백 결과(짚은 점·빠진 점·틀린 점 수)의 변화를 "빠진 점 3 → 1"처럼 보인다. 기록이 1개면 버튼이 비활성이고 이유를 적는다 |
| AC35 | 설명 기록 비교 | 색을 구분하지 못하는 사용자 | 더한 말·지운 말은 색 말고도 밑줄·취소선과 화면 읽기용 글자("더함:", "지움:")로 구분된다 |
| AC36 | Markdown 내보내기 버튼 두 곳 (`PortfolioExportButton` = 프로젝트 면접 `/portfolio`, `AnalysisExportButton` = 분석 결과 "관리·공유" 안 `/export`. 둘 다 컴포넌트만 고치고 `AnalysisDetailView`는 고치지 않는다) | 옆의 "Markdown 복사"(`[data-action=copy-markdown]`)를 누르면 | 확인 칸이 열린다: "저장소 링크 넣기"(체크 칸, **`sourceType`이 ZIP이거나 `isPublic=false`면 기본 꺼짐**, 공개된 저장소 주소 분석이면 기본 켜짐). "복사"를 누르면 같은 API(`/portfolio`·`/export`)의 Markdown에서 링크를 끈 경우 저장소 주소 줄·링크를 빼고 클립보드에 넣고 "복사했어요. 노션에 붙여 넣으세요"를 `role=status`로 알린다 |
| AC37 | 클립보드를 쓸 수 없는 환경 (권한 거부·비보안 문맥) | 복사를 누르면 | 실패를 알리고 내려받기 버튼을 안내한다 (오류를 삼키지 않는다) |
| AC38 | 코드 지도 표 보기 컴포넌트 `CodeMapTable` | `/api/analyses/{id}/structure` 응답을 주면 | 표(`<table>`, 열: 파일·층·나가는 연결·들어오는 연결·미확인 연결)로 보이고, 열 머리를 눌러 정렬(`aria-sort`)하고, 파일 이름 검색으로 거른다. 파일 이름은 파일 탭 링크(`?tab=files&file=<id>`)다. 키보드로 행·정렬을 다룬다 |
| AC39 | 코드 지도 탭 (AX-1 머지 뒤) | "표로 보기" 토글을 누르면 | 그래프·층 지도 대신 `CodeMapTable`이 보이고, 선택은 `localStorage` `vibenote.mapView`에 남는다. 이 연결 한 곳 말고 AX-1 파일은 고치지 않는다 |

### 2.7 공통 (회귀·접근성·문서)

| ID | Given | When | Then |
|---|---|---|---|
| AC40 | 위 변경 뒤 | `node scripts/demo.mjs --ci`(레인 BE :8081·FE :5174)를 돌리면 | 6장면이 모두 통과한다. 시연 스크립트는 고치지 않는다 (선택자·주소 유지) |
| AC41 | 바뀐 화면 (대시보드·복습 3탭·피드·팀 현황·팀 프로젝트·개념 목록·면접 질문·리허설·설명 비교) | 1280·390, 라이트·다크로 보면 | 가로 스크롤이 없고(`scrollWidth` = 폭), 콘솔 에러가 없고(로그인 전 refresh 401 제외), 동작 줄이기에서 움직임이 끝 상태로 그려진다. 새 탭·접힘·토글은 키보드로 다룬다 |
| AC42 | 문서 | PR을 올리면 | 화면 설계서(06)의 바뀐 화면 행·메뉴 구조, 요구사항 정의서(01) 한 행(추가 기능 4개), 07 API 명세(`export-api-doc.mjs`)가 같은 PR에 있다. 스크린샷은 ST-1 재촬영 때 찍는다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. 새 엔드포인트 1개, 응답 필드 추가 3곳. 마이그레이션 없음.

### 응답 필드 추가: `QuizResultItem.evidence`, `WrongNoteItemResponse.evidence` (Tag `퀴즈`)

```json
"evidence": {
  "path": "src/main/java/com/studymate/study/StudyService.java",
  "quote": "studyMapper.insert(study);",
  "fileId": 412,
  "startLine": 31,
  "endLine": 31
}
```

- `QuizQuestionResponse`(풀기 전 문항)에는 넣지 않는다 (답을 보기 전 힌트가 된다).
- 근거 없음·경로가 분석 파일에 없음·푼 회원이 그 분석을 열 수 없음(퀴즈만 공유받은 팀 분석처럼 `content_open` 거짓, 누르면 `ANALYSIS_404`라 링크를 주지 않는다. 12-18 Codex 리뷰) → `evidence: null`. 원문에서 인용을 못 찾음 → `fileId`까지만, `startLine`·`endLine` null.
- 줄 계산: `QuizEvidence`의 비교 규칙(줄 앞 번호 떼기·공백 정규화)으로 파일 원문(`file_blobs`)에서 인용을 찾아, 찾은 첫 글자와 끝 글자가 있는 원문 줄을 범위로 잡는다(인용 사이 빈 줄도 원문 그대로). 같은 경로 파일이 여럿이면 id가 가장 작은 것. 새 클래스 `quiz.EvidenceLocator`가 (분석 ID, 경로) 묶음을 한 번에 읽는다.

### 응답 필드 추가: `TodayReviewItem.myCode` (Tag `복습 계획`)

```json
"myCode": {
  "analysisId": 31,
  "analysisTitle": "studymate",
  "fileId": 412,
  "filePath": "src/main/java/com/studymate/auth/JwtProvider.java",
  "startLine": 24,
  "endLine": 40
}
```

- 이 개념이 내 분석에 나온 위치 중 **가장 최근 분석의 첫 위치**(F-10 `appearances` 쿼리 재사용). 없으면 null. 줄이 파일 밖이면 줄만 null.

### `GET /api/users/me/interview-readiness` (새, Tag `회원`)

- 권한: 로그인 필요
- 쿼리: `limit` (기본 3, 1~10)
- 응답 `200`: 최근에 분석한 프로젝트 순, 프로젝트마다 그 최신 분석의 면접 질문 기준

```json
{
  "projects": [
    {
      "projectId": 5,
      "projectName": "studymate",
      "analysisId": 31,
      "analysisStatus": "DONE",
      "questionCount": 12,
      "answeredCount": 3,
      "goodCount": 1
    }
  ]
}
```

- `answeredCount` = 답이 하나라도 있는 질문 수, `goodCount` = 가장 최근 DONE 피드백 등급이 `GOOD`인 질문 수. **원래 질문에 단 답만 센다**(`follow_up_of IS NULL`, 꼬리 답의 등급은 꼬리 질문에 대한 것이라 뺀다, 구현 중 정함). 질문이 없으면 셋 다 0. 쿼리 하나(집계)로 만든다.
- `analysisId`·`analysisStatus`는 프로젝트의 가장 최근 분석(상태 무관)이지만, 세 수는 **면접 화면(SC-31)과 같은 기준 분석**(DONE 중 버전 번호가 가장 큰 것, 같으면 가장 나중에 요청한 것)의 질문으로 센다. 다시 분석이 실패·진행 중이어도 이미 만든 질문이 0으로 보이지 않게 한다 (12-17 reviewer 지적으로 정함)
- 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | `limit`가 1~10 밖 |
| 401 | AUTH_401 | 로그인 안 함 |

## 4. DB 변경

- Flyway: 없음
- 사용 테이블 (읽기): `quiz_questions.evidence`, `analysis_files`·`file_blobs`(원문), `analysis_concepts`·`analyses`(개념 위치), `projects`·`interview_questions`·`interview_answers`(준비도)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 라우트 | `routes/reviewplan.js`: `/review` = 새 `views/reviewplan/ReviewHubView.vue`(`BaseTabs` 3개가 `TodayReviewView`·`ReviewPlanView`·`WrongNoteView`를 `embedded` prop으로 품음, h1 → h2), `meta.nav` "복습". `/review-plans`·`/wrong-notes`는 redirect(쿼리 보존, `routes/analysis.js`의 오답 노트 행을 옮김). `routes/community.js`: `/people` → `/feed?tab=people`, 공개 분석·피드·챌린지·사람의 `meta.nav.group`를 빼고 `meta.navSection: 'community'`. `routes/analysis.js`·`project.js`: 분석 요청·내 분석·프로젝트·샘플은 `meta.navSection: 'projects'`, 메뉴 항목 "내 프로젝트" 하나(9절 4). 비회원 상단 메뉴용 `meta.nav`(show `all`)는 남긴다 |
| 메뉴 | `utils/navItems.js`: `NAV_GROUPS` = home · 내 코드 · 학습 · 함께, `activeNavPath`가 `route.meta.navSection`을 보고 묶음 대표 항목을 강조, 새 `breadcrumb(route, items)`. `components/shell/bottomTabs.js` 대시보드·프로젝트·복습·카드 + 더보기(드로어는 같은 7개) |
| 셸 | `components/shell/AppHeader.vue`: 로고와 `HeaderSearch` 사이에 이동 경로(AC13). 새 `components/common/SectionTabs.vue`(링크 탭 줄, AC8). 쿼리 탭은 기존 `components/common/BaseTabs.vue`를 쓴다 |
| C1 | 새 `components/quiz/EvidenceLink.vue`(근거 링크·인용 1~5줄. 주소는 `ConceptAppearances.target()`과 같은 규칙, `utils/flowEvidence.js` `linesQuery` 재사용). `components/quiz/QuizQuestion.vue` 결과 모드(`[data-part=explanation]` 아래), `components/quiz/WrongNoteItem.vue`("이 문항 다시 풀기" 옆, `wrong-count` 회색), `views/reviewplan/TodayReviewView.vue` 앞면·뒷면. 개념 등장 위치 대체 링크는 `QuizView`가 `/api/analyses/{id}/concepts`를 결과가 나온 뒤 한 번 부른다 |
| C2 | `views/community/FeedView.vue`(탭 2, `PeopleView` 품기), `views/interview/InterviewHomeView.vue`(카드 그림 → 준비도 한 줄), 앱 안 링크(`/review-plans`·`/wrong-notes`·`/people` grep)를 새 주소로 |
| C3 | `views/dashboard/DashboardView.vue` 3구역. 새 `components/dashboard/TodayPath.vue`(지금 `OnboardingSteps`·`TodayPanel`·`data-section=today` 카드 묶음을 흡수, 바깥 `section[data-section=today-panel]` 유지), 새 `MyProjectsPanel.vue`(`data-section=recent` 대체). `MyChallengeList`·`LearningSummaryPanel`·`AiUsagePanel`·`NcsProgressPanel`·`JobMapPanel`·`RecommendationList`는 `details[data-section=more-records]` 안(펼칠 때 불러오기). `api/users.js` `fetchInterviewReadiness()` |
| C4 | `views/team/TeamStatusView.vue`(상태 탭 순서), 새 `components/team/WeakSpots.vue`(`OwnershipMap`과 같은 `fetchTeamStatus` 응답 사용), `TeamStatusSummary`(FactLine → 4칸), `TeamMemberStatusList`(한 줄 + 자세히), `views/team/TeamProjectView.vue`(가장 약한 층 1줄, `layers`·`ncs-units` 접힘), `TeamUnderstandingView.vue`(A5) |
| C5 | `views/landing/LandingHero.vue`·`LandingView.vue`(A6·C9), `views/AnalysisRequestView.vue`(C7 지금, AC25는 AX-1 머지 뒤), `views/concept/ConceptListView.vue` + `components/concept/NcsUnitPicker.vue`(접힘)·`ConceptStatusChips`(내 카드 탭만), `components/reviewplan/ReviewPlanItem.vue`(한 줄), `components/interview/InterviewTab.vue`·`InterviewQuestionCard.vue`·`InterviewAnswerBox.vue`(접기·번호·다시 만들기 위치·근거 층 막대·타이머), `views/QuizView.vue` 머리(AC30), `routes/admin.js`·`layouts/AdminLayout.vue` ICONS(AC31) |
| C6 | 새 `components/interview/RehearsalMode.vue`·`RehearsalSummary.vue`(`ProjectInterviewView` 면접 질문 탭 안, 답 제출·폴링은 `api/interviews.js` 그대로), `components/concept/SelfExplainPanel.vue`에 "지난 설명 보기" 목록 + 새 `ExplanationDiff.vue`(단어 LCS diff 직접 구현, 새 의존성 없음), 새 `utils/clipboard.js`(지금 여덟 곳의 `navigator.clipboard?.writeText` 가드를 모은 함수, 기존 곳은 그대로 둠) + 새 `components/common/CopyMarkdownButton.vue`(`PortfolioExportButton`·`AnalysisExportButton` 옆), 새 `components/analysis/map/CodeMapTable.vue`(`structure.edges` `{from,to,type,line,grade}`를 파일별로 모음, `utils/structure.js` `edgeTypeLabel` 재사용) |
| 상태별 UI | 근거 없음(링크 숨김), 준비도 로딩·실패(그 구역만 실패 문구 + 다시 시도), 리허설 피드백 대기(기존 폴링)·실패·한도, 클립보드 실패(AC37), 지난 설명 1개 이하 |
| 디자인 | 물음길 규칙(NU-1 1.1절): 상태는 모양+글자, 길 선·형광펜 연출은 "들어올 때 한 번", 동작 줄이기면 끝 상태. 시안 보드 `149d4dc1-…`(Q-Home-Analyze·Q-Learn·Q-Career-Team·Q-Settings-Admin·Q-Mobile·Q-Rules 06 셸)와 대조 |

## 6. LLM

없음. 새 LLM 호출·프롬프트 변경 없음. 리허설·면접 피드백은 기존 `INTERVIEW_FEEDBACK` 단계를 그대로 부른다(테스트·로컬은 `mock`).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `QuizControllerTest#AC1_…`(근거 있음·없음·인용 못 찾음 3경우), `EvidenceLocatorTest`(줄 번호 뗀 인용·공백 차이·여러 줄) | MockMvc 통합 + 단위 |
| AC2 | `WrongNoteControllerTest#AC2_…` (+ 같은 분석·경로 원문 조회 1번: 매퍼 호출 수) | MockMvc 통합 |
| AC3 | `ReviewPlanControllerTest#AC3_…` (등장 있음·없음·줄 범위 밖) | MockMvc 통합 |
| AC4·AC5 | `EvidenceLink.spec.js`, `QuizView.spec.js#AC4_…`, `WrongNoteView.spec.js#AC5_…` | Vitest |
| AC6 | `TodayReviewView.spec.js#AC6_…` (앞면 정의 숨김·답 보기 뒤 링크) | Vitest |
| AC7·AC8·AC13 | `navItems.spec.js#AC7_…`(7개·navSection 강조·이동 경로), `AppSidebar.spec.js`, `AppHeader.spec.js#AC13_…`, `SectionTabs.spec.js` | Vitest |
| AC9·AC11 | `ReviewHubView.spec.js#AC9_…`(탭·쿼리·키보드), `FeedView.spec.js#AC11_…` | Vitest |
| AC10 | `router.spec.js#AC10_…` (redirect 3개·쿼리 보존) | Vitest |
| AC12 | `InterviewHomeView.spec.js#AC12_…` | Vitest |
| AC14~AC17 | `DashboardView.spec.js#AC14~16_…`, `MyProjectsPanel.spec.js#AC17_…`; BE `InterviewReadinessControllerTest`(집계·limit 400·401) | Vitest + MockMvc |
| AC18~AC21 | `TeamStatusView.spec.js#AC18~20_…`, `TeamProjectView.spec.js#AC21_…` | Vitest |
| AC22~AC31 | 각 화면 spec (`LandingView`·`AnalysisRequestView#AC23`·`ConceptListView#AC24`·`ReviewPlanView#AC26`·`InterviewTab#AC27~29`·`QuizView#AC30`·`AdminLayout#AC31`) | Vitest |
| AC32~AC33 | `RehearsalMode.spec.js`(순서·제출·꼬리 질문·그만하기·한도), `RehearsalSummary.spec.js` | Vitest |
| AC34~AC35 | `ExplanationDiff.spec.js`(단어 diff·글자 표시·기록 1개 비활성) | Vitest |
| AC36~AC37 | `CopyMarkdownButton.spec.js`(링크 빼기·기본값·클립보드 실패) | Vitest |
| AC38~AC39 | `CodeMapTable.spec.js`(정렬·검색·aria-sort), 연결은 AX-1 뒤 `AnalysisStructureTab.spec.js` 한 케이스 | Vitest |
| AC40 | `node scripts/demo.mjs --ci` 6장면 | E2E 스모크 |
| AC41 | ui-verifier 1280·390 라이트·다크 (scrollWidth·콘솔·키보드) | Playwright 측정 |

## 8. 범위 밖

- **AX-1 영역**: 분석 결과 머리 한 줄·탭 9→6·다음 할 일 하나·`?tab=interview` 바꿔 보내기(B3·C1·C2·U1~U3), 코드 지도 층 지도, 분석 요청 동의 도식(A1), 실행 흐름 층 판 강조·API 체크박스 정리(A3·A4: `AnalysisFlowsTab`이 AX-1 AC24에서 바뀌고 A4는 장면 3 선택자를 바꾼다), #532의 파일 탭 배치, 파일 단위 "내 말로 설명 쓰기"
- 랜딩 샘플 구역 하나로 줄이기(B6), "어떻게 골랐나요?" 층 판(A2)
- 받아쓰기(Web Speech API): Chrome이 소리를 외부 서버로 보내 이용 안내 개정이 필요하다
- 노션 API 연결(OAuth), GitHub 로그인, AI가 쓴 코드 줄 판정 (01 3-3 "하지 말 것")
- 팀 레이어별 "이 층 문항만 풀기": 풀기 전 문항(`QuizQuestionResponse`)에 근거 경로를 주지 않기로 해서(3절) 레이어별 문항 고르기는 하지 않는다. 대신 "담당자에게 묻기"·"이 층 보기"
- 기존 기능 빼기: 헤더 검색, 온보딩, NCS 찾기, 관리·공유는 남긴다 (새 UI 원칙 "기능·데이터 그대로")
- 스크린샷 재촬영 (ST-1)

## 9. 결정 필요

- 없음. 12-17 사용자가 아래 추천안을 모두 승인했다 ("승인하고 머지 전까지 진행해")
  1. B 영역(피드·사람·`routes/community.js`·랜딩)과 공통 파일(셸·`navItems.js`·`ConceptListView`·`ConceptDetailView`·`AdminLayout`)은 A가 고치고 PR에서 @JoonseobKim을 멘션한다
  2. PR 하나로 C1→C5 순서로 하고, 12/20까지 C6이 끝나지 않으면 C6만 `NU-3b`로 떼어 리허설 뒤로 미룬다
  3. O-1b 배포 완료(12/20) 뒤 ~ REL-1(12/21) 전에 머지하고 따로 배포한다. 머지는 사람이 GitHub에서 한다
  4. "내 프로젝트" 메뉴는 `/analyses`를 연다 (탭 줄 "분석 기록·프로젝트·샘플")
  5. 설명 준비도는 새 BE 집계 API `GET /api/users/me/interview-readiness`
  6. 근거 줄은 BE(`EvidenceLocator`)가 계산해 응답에 `fileId`·줄을 준다
  7. AX-1이 12/19까지 develop에 머지되지 않으면 AC25·AC39는 NU-3에서 빼고 AX-1 뒤 작은 PR로 한다

## 10. 구현 체크리스트

- [x] 브랜치 `feature/NU-3-ux-cleanup` (레인 `nu-3`, BE :8081 · FE :5174)
- [x] C1 BE (AC1~AC3, 테스트 먼저) + FE (AC4~AC6)
- [x] C2 메뉴·화면 합치기 (AC7~AC13)
- [x] C3 대시보드 (AC14~AC17, BE 준비도 API)
- [x] C4 팀 (AC18~AC21)
- [x] C5 긴 글·시안 차이·#532 (AC22~AC31, **AC23·AC25는 AX-1 머지 뒤 #537에서 완료**, 12-18 `feature/issue-537-nu3-after-ax1`)
- [x] C6 추가 기능 (AC32~AC39, **AC39와 분석 Markdown 복사 저장소 정보는 AX-1 머지 뒤 #537에서 완료**, 같은 브랜치)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과
- [x] ui-verifier 통과 (AC41, 2회: 이동 경로 묶음 xl 구간 없음 → min-[1280px])
- [x] 시연 6장면 E2E (AC40, 12-17 레인 :8081·:5174 통과)
- [x] reviewer 지적 사항 반영
- [x] 산출물 반영 (06 화면 설계서·01 요구사항·07 API 명세)
- [x] 로드맵·WBS(04)·간트(05) NU-3 행, 결정로그·작업로그
- [x] PR CI 초록 · Codex COMPLETE (`Closes #532`, @JoonseobKim 멘션, Codex ✅ 7af19bd 재리뷰 5회)
- [x] 상태 DONE (PR #536, 머지는 사람이 GitHub에서 O-1b 배포 뒤·REL-1 전)
