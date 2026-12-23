# WP-4 분석 요청·진행

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR① #406, PR② #423) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-4 (로드맵 트랙 `5 확장`, 12/06~12/07) |
| 우선순위 | 필수: N1·R18·N4·B5·B1·N17·U1·B3·P1 (PR①) / 나중: C3·C4·C6·C7·D2·D3·T6 (PR②). D3는 12/14까지 못 하면 T2로 넘기지 않고 뺀다 (2.3절) |
| 영역 오너 | A 김동환 (공통 파일 `SecurityConfig`·`application*.yml`·`frontend/src/composables/usePolling.js`·`frontend/src/router/`, B 파일 `frontend/src/views/landing/LandingSample.vue` 링크 1개를 고치므로 PR에서 @JoonseobKim 멘션) |
| 관련 필수 요구사항 | AI 분석 요청·진행, 맞춤 추천, 배포 |
| 의존 spec | F-05a·F-05b(분석 요청), F-28a(진행·한도), F-16(추천), P-1a·P-1b(프로젝트·버전), L-1a(재실행), WP-1 PR①(#374 머지, B9 비회원 공개 분석 GET — AC16이 기댄다), WP-2(#384, 멈춘 작업 감시·LLM 비용 가드), WP-6(#378·#381, 에러 코드 `ANALYSIS_014`~`019`), UV-1(#388 토큰)·WP-12a(#390 공통 부품)·WP-12b(#398 탭 제목·메뉴·지원 스택) |
| 관련 이슈 | #357 (PR②에 `Closes #357`, PR①은 `Refs #357`). 넘겨받은 #389(UV-1)·#392(WP-12a)·#399(WP-12b)는 PR①에 `Closes` (그 부품·토큰을 처음 쓰는 A 화면 PR). #327(NCS 동기화 마감)은 흡수하지 않는다 (8절) |
| 승인 | 김동환, 2026-12-06 (12-06 develop 합침 뒤 넘겨받은 부품·번호 반영본) |

## 1. 목적

12/12부터 배포 서버가 공개 주소로 열리고(초대 코드 가입, 비회원은 랜딩·샘플 공개 분석만, 기획서 7.8절 34), 시연 장면 2는 **실제 분석을 시작해 진행 기록을 보여 준다** (점검 문서 1.4절). 그 전에 분석을 요청하고 기다리는 경험의 구멍을 막는다.

- 대시보드 추천이 LLM을 요청 안에서 기다려 최악 360초가 걸리고 프록시에서 끊긴다 (N1). 추천 LLM 호출에 회원별 한도·실패 캐시·동시 요청 합치기가 없다 (R18).
- 실행기(2스레드)를 기다리는 분석도 "코드 수집 중"으로 보여 3번째 요청부터 멈춘 것처럼 보인다 (N4). 진행 화면은 단계 이름만 있고 취소·업로드 진행률이 없다 (B5). 다른 탭에 가 있으면 끝났는지 모른다 (B1). 숨긴 탭에서도 2초 폴링이 돈다 (N17).
- 요청 버튼이 왜 안 눌리는지 모른다 (U1). 비회원은 가입 전에 무엇을 얻는지 볼 수 없다 (B3·P1, 7.8절 20).
- 나중: 잘린 파일(C3)·지원 밖 파일(C4)·같은 커밋(C6) 안내, 예상 시간(C7), 브랜치·하위 폴더(D2), 스택 감지(D3), ZIP의 팀 연결 안내(T6).

정본 근거: 기획서 7.8절 결정 1·20·33·34, `docs/점검/2026-12-04-확장계획.md` 1.4절(장면 2)·1.11절 R18, 2부 "추가·수정 전체 목록"(B1·B3·B5·C3·C4·C6·C7·D2·D3)·"새로 찾은 보완점"(N1·N4·N17)·"팀·1인 프로젝트 점검"(T6)·"사용자 관점"(U1·P1)·"UI 개편 인터랙션"(분석 요청·분석 진행 행, 움직임 5).

### 1.1 PR 나누기 (12-04 사용자 결정)

spec은 하나, PR은 둘이다. 두 PR 본문 모두 `Roadmap: WP-4`를 쓰고, 로드맵 끝 날짜는 PR② 머지일이다.

| PR | 항목 | AC | 이유 |
|---|---|---|---|
| ① 필수 | N1·R18, N4·B5·B1·N17, U1, B3·P1 | AC1~AC17 | 높음 항목, 시연 장면 2(진행 기록), O-1a 비회원 접근(샘플). WP-1 PR①이 12/04 머지되어 AC16도 바로 한다 |
| ② 나중 | C3·C4·C6·C7·D2·D3·T6 | AC18~AC26 | 12-07 중간 점검: 12/08에 레인으로 WP-10과 함께 한다(기획서 7.8절 39). 12/14에 남으면 이 PR의 남은 항목만 T2로 간다 (7.8절 1). **D3는 예외**: 프롬프트 첫 줄을 바꾸므로 EV-3(12/15~16) 측정과 어긋나지 않게 12/14까지 못 하면 뺀다 |

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_...()`. "비회원"은 토큰 없는 요청이다. 시간 값(마감 25초, 실패 유예 10분 등)은 설정으로 두고 테스트는 짧은 값·고정 `Clock`으로 잰다.

### PR① 필수

**추천 응답 시간과 한도 (N1·R18)**

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 회원 U의 추천 카드 중 이유 캐시가 없는 카드가 있고, LLM 응답이 마감(`recommendation.reason-deadline`, 기본 25초)보다 늦을 때 | U가 `GET /api/recommendations`를 요청하면 | 마감 + 1초 안에 200을 받는다. 캐시 없는 카드는 `reasonSource: RULE`이고 응답의 `aiPending`이 `true`다. LLM 호출은 백그라운드에서 계속되고, 끝나면 그 이유가 `recommendation_reasons`에 저장되어 다음 요청에서 `reasonSource: AI`로 나온다. 마감 안에 끝나면 지금처럼 `AI`이고 `aiPending`은 `false`다 |
| AC2 | U의 추천 이유 생성이 백그라운드에서 진행 중일 때 | U가 다시 추천을 요청하면 (수준을 바꿔 신호 키가 달라져도) | LLM을 새로 부르지 않고 RULE 이유 + `aiPending: true`로 바로 답한다. 회원당 진행 중 생성은 1개다 (LLM 호출 수 1을 mock으로 확인). 다른 회원의 요청은 막히지 않는다 |
| AC3 | U가 오늘 추천 이유 LLM 호출을 하루 한도(`ai-limits.recommendation`, 기본 20, 시연 계정은 `exempt-limit`)만큼 했을 때 | 캐시 없는 카드가 있는 추천을 요청하면 | LLM을 부르지 않고 200 + RULE 이유 + `aiPending: false`다 (429가 아니다. 대시보드는 깨지지 않는다). 호출은 성공·형식 오류·실패를 모두 1회로 센다 (R18: 실패가 반복 호출의 원인). 비상 스위치·서비스 전체 하루 상한(WP-2 `LlmBudget.available()`이 false)이어도 같다: 503이 아니라 200 + RULE + `aiPending: false`이고 호출을 세지 않는다. `GET /api/users/me/ai-usage`에 `RECOMMENDATION` 종류가 사용량·한도와 함께 나온다. KST 자정에 다시 열린다 |
| AC4 | U의 추천 이유 LLM 호출이 실패했거나 형식 오류였을 때 | 실패 유예(`recommendation.failure-backoff`, 기본 10분) 안에 다시 요청하면 / 유예가 지난 뒤 요청하면 | 유예 안에는 LLM을 부르지 않고 RULE + `aiPending: false`다. 유예가 지나면 다시 부른다. 유예는 회원별이다 |
| AC5 | 대시보드·복습 계획 화면의 추천 목록 | 응답 `aiPending`이 `true`이면 / 화면을 떠나면 | 20초 뒤 **한 번만** 다시 불러 이유를 바꾼다 (그래도 `true`면 더 부르지 않는다). 화면을 떠나면 예약을 취소한다. 추천 요청의 시간 제한은 370초에서 35초(마감 + 여유)로 줄인다 |

**대기 순번·진행 기록·취소 (N4·B5)**

| ID | Given | When | Then |
|---|---|---|---|
| AC6 | 실행기 두 스레드가 모두 다른 분석을 처리 중일 때 | U가 분석을 요청하면 | 접수 응답과 `GET /status`의 `status`가 `QUEUED`, `progress` 0이고 `queuePosition`이 내 앞에서 기다리는 분석 수 + 1이다 (전체 회원의 `QUEUED` 중 id가 작은 것). 실행기가 그 분석을 시작하면 `FETCHING`이 되고 `queuePosition`은 `null`이다. 재실행(`POST /rerun`)도 `QUEUED`로 시작한다. 대기열이 가득 차 거절되면 지금처럼 FAILED다. 서버 재시작 복구(`AnalysisRecovery`)와 멈춘 작업 감시(WP-2 `StuckJobWatchdog`, `jobs.stuck.analysis` 30분 동안 `updated_at`이 그대로면)는 `QUEUED`도 FAILED로 표시한다. 대기에서 시작으로 바뀔 때 `updated_at`을 새로 쓴다 |
| AC7 | 분석이 EXPLAINING 중이고 선별 파일 30개 중 6개의 설명이 저장되었을 때 | 주인이 `GET /status`를 요청하면 | `recentFiles`가 설명이 저장된 파일 경로 6개를 저장된 순서(`analysis_files.explained_at`, 같으면 id)로 준다 (최대 30개). 기준 분석에서 재사용한 설명(P-1b)도 저장된 것으로 센다. EXPLAINING 전이면 `[]`다 |
| AC8 | 진행 화면(`/analyses/:id` 진행 중) | 폴링 응답이 올 때마다 | `QUEUED`면 "대기 중 · 앞에 n개"를 보여 준다. 진행 기록 목록은 `recentFiles` 중 처음 보는 경로만 한 줄씩 고정폭 글꼴로 아래에 더한다 (줄 추가 움직임 0.12초, 동작 줄이기면 즉시). 스피너·가짜 진행률은 없다 (점검 문서 움직임 5) |
| AC9 | 주인의 분석이 `QUEUED`~`QUIZ` 중일 때 | `POST /api/analyses/{id}/cancel`을 요청하면 | 200과 `status: FAILED`, `errorCode: ANALYSIS_021`("분석을 취소했습니다.")를 받는다. 파이프라인은 다음 단계 경계나 저장 시점에서 멈추고 그 뒤 결과를 저장하지 않는다 (ZIP 임시 파일은 지운다). 이미 DONE·FAILED면 409 `ANALYSIS_020`, 남의 것·없음·삭제면 404 `ANALYSIS_404`, 비회원 401이다. 하루 한도는 **EXPLAINING 전(진행률 40 미만)에 취소하면 세지 않고**, 그 뒤에 취소하면 센다 (LLM을 이미 썼다) |
| AC10 | 분석 요청 화면에서 ZIP을 올릴 때 / 진행 화면에서 | 업로드가 진행되면 / "분석 취소"를 누르면 | 버튼 자리에 업로드 진행률(%)을 글자로 보여 준다 (`BaseButton` `loading` + `loadingLabel` "올리는 중 45%", 스피너 없음). 취소는 확인 한 번(`ConfirmDialog danger`, "취소하면 되돌릴 수 없어요", 첫 포커스는 취소 쪽) 뒤 취소 API를 부르고, 실패 화면에 "분석을 취소했어요"와 다시 요청 링크를 보여 준다. 409면 최신 상태를 다시 불러온다 |

**탭 제목·완료 알림·폴링 (B1·N17)**

| ID | Given | When | Then |
|---|---|---|---|
| AC11 | 진행 화면이 열려 있을 때 | 상태가 바뀌면 / 화면을 떠나면 | 탭 제목이 `[45%] 분석 중 · {제목} · 왜이코드` → DONE이면 `✓ 분석 완료 · {제목} · 왜이코드`, FAILED면 `✕ 분석 실패 · {제목} · 왜이코드`이다 (WP-12b `usePageTitle(() => …)`에 앞부분만 넘긴다. QUEUED는 `대기 중 · {제목}`). 다른 화면으로 가면 router가 그 화면 제목으로 바꾼다. "끝나면 알림 받기" 버튼을 눌러 브라우저 알림 권한이 `granted`이면, 탭이 숨겨진 채 DONE·FAILED가 될 때 알림을 한 번 띄우고 누르면 그 탭으로 돌아온다. 권한 요청은 그 버튼을 누를 때만 하고, `denied`·미지원이면 버튼 대신 "브라우저 알림이 꺼져 있어요"를 보여 준다 |
| AC12 | `usePolling`으로 폴링하는 화면 | 탭이 숨겨지면 / 다시 보이면 | 숨겨진 동안 다음 실행을 하지 않고, 보이면 즉시 1회 실행한 뒤 원래 간격으로 이어 간다. 옵션 `hiddenInterval`(ms)을 주면 숨겨진 동안 그 간격으로 돈다 — 진행 화면은 알림을 켰을 때만 `hiddenInterval: 10000`을 쓴다 (AC11이 숨긴 탭에서 완료를 알아야 하므로). 기존 호출 화면은 옵션 없이 멈춤 동작을 받는다 |

**요청 버튼 안내 (U1)**

| ID | Given | When | Then |
|---|---|---|---|
| AC13 | 분석 요청 화면에서 요청 버튼이 비활성일 때 | 화면을 보면 | 버튼 아래에 빠진 것만 목록으로 보인다: "ZIP 파일을 고르거나 저장소 주소를 입력하세요" / "저장소 주소 형식이 아니에요 (예: https://github.com/owner/repo)" / "외부 AI 전송에 동의해 주세요" / "오늘 분석 횟수를 모두 썼어요 (KST 자정에 다시 열려요)" / "프로젝트를 불러오는 중이에요" / "프로젝트를 찾을 수 없어요" / "프로젝트를 불러오지 못했어요 (위에서 다시 시도)"(12-06 리뷰 반영: `?projectId=`가 404·오류라 버튼이 꺼진 이유). 버튼은 `aria-describedby`로 목록을 가리킨다. 모두 채우면 목록이 사라진다. 주소 형식 검사는 BE `RepositoryUrl`과 같은 규칙의 FE 함수이고, 최종 판정은 서버다. 요청 화면에는 `utils/supportedStacks.js`(WP-12b 공통, 랜딩·도움말과 같은 값)로 "분석할 수 있는 코드"(구조까지 보는 스택·요약만 하는 파일·`UNREAD_NOTE`·ZIP `MAX_ZIP_MB`MB·`REPO_HOSTS`·`PRIVATE_REPO_NOTE`)를 `BaseDisclosure` 한 줄로 보인다 (#399) |

**비회원 샘플 체험 (B3·P1, 결정 20)**

| ID | Given | When | Then |
|---|---|---|---|
| AC14 | 설정 `app.samples.analysis-ids`(환경변수 `SAMPLE_ANALYSIS_IDS`, 쉼표 구분)에 분석 a·b·c가 있고 c가 비공개일 때 | 비회원이 `GET /api/samples`를 요청하면 | 200과 설정 순서대로 a·b만 받는다: `analysisId`·`title`·`projectName`·`level`·`fileCount`·`conceptCount`·`quizQuestionCount`. 공개·DONE·삭제 안 됨·주인 활동 중인 것만 나오고 나머지는 조용히 빠진다. 설정이 비었으면 `[]`다. 로그인한 회원도 같다 |
| AC15 | 샘플 a의 퀴즈가 READY일 때 | 비회원이 `GET /api/samples/a/quiz`를 요청하면 | 200과 문항별 `question`·`choices`·`answerIndex`·`explanation`·`conceptId`·`type`(`MCQ`·`OX`·`CODE_BLANK`)·`code`(코드 빈칸만, 아니면 null)를 받는다 (화면에서 채점하므로 정답을 준다). 주인이 숨긴 문항(WP-7 AC19)은 빠지고 목록의 `quizQuestionCount`도 세지 않는다 (#415). 샘플 목록에 없는 분석(공개 분석이어도)·퀴즈 없음·조건 미달이면 404 `ANALYSIS_404`다. 이 API는 아무것도 저장하지 않고 LLM을 부르지 않는다. 일반 공개 분석의 `GET /api/analyses/{id}/quiz`는 지금처럼 로그인이 필요하다 (WP-1 AC5) |
| AC16 | 비회원이 | 랜딩 샘플 절(`LandingSample.vue`)의 "샘플 분석 둘러보기"나 `/samples`를 열고 샘플을 고르면 | `/samples`(`RowList` 행 목록, route `meta.title` "샘플 체험"·`meta.nav` `{ show: 'all', group: 'code' }`) → `/analyses/{id}?sample=1`로 간다. 상단에 3단계 띠 "1 설명 → 2 개념 카드 → 3 퀴즈"(WP-12a `StepRail`)가 있고 단계를 누르면 해당 탭으로 간다. 퀴즈 단계는 샘플 퀴즈를 풀고 **화면에서만** 채점해 정답·해설을 보여 주며 서버에 아무것도 보내지 않는다 (Vitest가 POST 호출이 없음을 확인). 끝에 "가입하고 내 코드로 분석하기"(가입 화면)와 "다른 샘플 보기"가 있다. 샘플이 없으면 `/samples`는 "준비된 샘플이 없어요"를 보여 준다 |
| AC17 | 로그인한 회원이 | `/samples`에서 샘플을 열면 | 같은 띠를 보되 마지막 버튼은 "내 코드로 분석하기"(분석 요청 화면)다. 샘플 퀴즈 결과는 회원의 퀴즈 기록·복습 계획에 들어가지 않는다 |

### PR② 나중

**파일 안내 (C3·C4)**

| ID | Given | When | Then |
|---|---|---|---|
| AC18 | 선별 파일 f의 원문이 `explain.max-file-chars`(6,000자)보다 길 때 | `GET /files`·`GET /files/{f}`를 요청하면 | `truncated: true`, `aiReadChars: 6000`이다. 짧으면 `false`·`null`이다. 파일 목록·코드 보기에 "앞부분만 읽음" 배지가 있고 설명은 "AI는 앞 6,000자만 읽고 설명했어요"다. 선별 밖 파일은 항상 `false`다 |
| AC19 | ZIP·저장소에 지원 확장자 13종·이름 3종 밖의 파일(`.py` 12개, `.go` 3개, 이미지 등)이 있을 때 | 분석이 FILTERING을 지나면 | `GET /api/analyses/{id}`의 `unsupportedFiles`가 `{ "count": 15, "extensions": [{"ext":"py","count":12},{"ext":"go","count":3}] }`이다 (무시 폴더·숨은 폴더·생성물·비밀 파일·이미지·글꼴·바이너리·점 파일·확장자 없는 파일은 세지 않고 — 12-07 `/implement`: `.gitignore`·`Dockerfile`·`gradle-wrapper.jar`가 늘 섞여 다른 언어 코드 안내가 흐려지지 않게 넓힘 —, 확장자는 개수 순 최대 5개, 목록에는 소문자·숫자 16자까지의 확장자만 보이고 그 밖은 전체 개수에만 넣는다 — PR #423 Codex). 개요 탭에 "지원하지 않는 파일 15개는 읽지 않았어요 (.py 12, .go 3)"가 보인다 (요청 화면의 지원 코드 안내는 PR① AC13). 0개면 안내가 없다 |

**같은 커밋·예상 시간 (C6·C7)**

| ID | Given | When | Then |
|---|---|---|---|
| AC20 | 프로젝트 P의 이전 DONE 분석 A(삭제 안 됨)가 커밋 s·수준 JUNIOR일 때 | 같은 P를 같은 수준으로 다시 분석해 FETCHING이 커밋 s를 받으면 | 그 분석의 상태·상세 응답에 `sameCommitAnalysisId: A`가 있고, 진행·결과 화면에 "이전 분석과 같은 커밋·같은 수준이에요. 바뀐 파일이 없어 설명은 재사용했어요"와 A 링크가 보인다. 분석은 막지 않는다. 수준이 다르거나 ZIP이면 `null`이다. 요청 화면에서 `?projectId=`로 들어왔고 그 프로젝트의 최신 커밋 조회(`GET /api/projects/{id}/latest-commit`)가 `status: UP_TO_DATE`이고 그 커밋의 마지막 분석 수준이 지금 고른 수준과 같으면 요청 전에 같은 안내를 보여 준다 |
| AC21 | 최근 DONE 분석 20개(전체 회원, 재실행 포함)의 소요 시간(완료 시각 − 접수 시각) 중앙값이 m초일 때 | 요청 화면을 열면 / 진행 중 `GET /status`를 요청하면 | `GET /api/analyses/estimate`가 `{ "typicalSeconds": m, "sampleSize": 20 }`을 주고 화면은 "보통 약 n분 걸려요"를 보여 준다. 상태 응답 `estimatedSecondsLeft`는 `m × (100 − progress) / 100`을 반올림한 값이고, 진행 화면은 "약 n분 남음"(60초 미만은 "1분 안에 끝나요")을 보여 준다. 표본이 3개 미만이거나 QUEUED면 `null`이고 화면에 표시가 없다 |

**브랜치·하위 폴더 (D2, 12-04 사용자 결정: 다른 프로젝트로 본다)**

| ID | Given | When | Then |
|---|---|---|---|
| AC22 | 로그인한 회원이 | 저장소 주소와 선택 필드 `branch`(`[A-Za-z0-9._/-]{1,100}`, `..`·앞 `/`·앞 `-`·끝 `.lock` 금지)·`subdir`(상대 경로, 조각 `[A-Za-z0-9._-]`, `..` 금지, 200자 이하, 앞뒤 `/` 제거)를 보내면 | 202이고 FETCHING이 그 브랜치의 최신 커밋 아카이브를 받으며, `subdir` 아래 파일만 인덱스에 담는다 (경로는 `subdir` 기준 상대 경로). 형식이 틀리면 400 `COMMON_400`(`details.branch`·`details.subdir`), ZIP에 `branch`를 보내면 400이다 (`subdir`는 ZIP에도 쓴다). 브랜치가 없으면 FAILED `ANALYSIS_022`("브랜치를 찾을 수 없습니다. 이름을 확인해 주세요."), 그 폴더에 코드 파일이 없으면 지금 코드 파일이 하나도 없을 때의 실패 처리와 같다. 무시 폴더·숨은 폴더(`node_modules`, `.github` 등)는 하위 폴더로 골라도 읽지 않고, 브랜치·폴더는 대소문자를 구분하며(V52), 브랜치 조각은 `.`으로 시작하거나 끝나지 않는다 (PR② 리뷰) |
| AC23 | 같은 저장소 주소를 | 기본 브랜치·전체로 한 번, `branch=dev`로 한 번, `subdir=backend`로 한 번 분석하면 | 프로젝트가 3개 생긴다 (주소 + 브랜치 + 폴더가 프로젝트를 구분, 빈 값 = 기본 브랜치·전체). 같은 조합으로 다시 분석하면 같은 프로젝트의 새 버전이고 버전 비교(P-1b)는 같은 조합끼리만 된다. 재실행은 같은 조합을 쓰고, 새 커밋 배지(`latest-commit`)는 그 브랜치 기준이다. 프로젝트 이름은 `repo (dev)`·`repo / backend`처럼 조합을 보여 준다. 팀 프로젝트 연결은 빈 조합(기본 브랜치·전체) 분석만 대상이다 (지금 규칙 유지) |
| AC24 | 분석 요청 화면 | 저장소 주소 방식에서 "고급: 브랜치·하위 폴더"를 펼치면 | 두 칸이 보이고 AC22 형식을 화면에서 먼저 검사한다. `?projectId=`로 들어왔으면 그 프로젝트의 조합을 고정해 보여 준다 |

**스택 감지 (D3)**

| ID | Given | When | Then |
|---|---|---|---|
| AC25 | 인덱스에 `build.gradle`(spring-boot·mybatis 의존성)과 `package.json`(react, typescript)이 있을 때 | SELECTING이 끝나면 | `analyses.stack_summary`가 "Spring Boot·MyBatis 백엔드와 React·TypeScript 프런트"이고 상세 응답 `stackSummary`로 나온다. 규칙은 `StackDetector` 표(5.2절)를 따르고, 아무것도 못 찾으면 "웹 프로젝트"다. 프롬프트 첫 줄의 "주로 Spring Boot·MyBatis 백엔드, 일부는 Vue 프런트" 고정 문구 25곳(12-07 `/implement`에서 다시 셈: 수준별 8단계 × 3 + `quiz_check/common.md`. `recommend/junior.md`는 분석이 아니라 카드 목록이 입력이라 그대로 둔다)을 `{{stack}}` 자리로 바꾸고(값은 `웹 프로젝트(감지한 스택)`, 못 찾았거나 이전 분석이면 `웹 프로젝트`, `ExplainPrompts.stack`), 렌더링 결과 첫 줄에 감지한 스택이 들어간다 (프롬프트 렌더링 테스트). 개요 탭에 "감지한 스택" 칩이 있다. mock fixture는 바꾸지 않는다 |

**ZIP과 팀 (T6)**

| ID | Given | When | Then |
|---|---|---|---|
| AC26 | 분석 요청 화면에서 ZIP 방식을 고를 때 / 팀 프로젝트 화면 | 화면을 보면 | 요청 화면에 "ZIP 분석은 팀 프로젝트에 연결되지 않아요. 팀과 함께 보려면 저장소 주소로 분석하세요."가 보이고, 팀 프로젝트 화면의 "내 분석 연결"(WP-1) 근처에 "저장소 주소로 분석한 것만 연결돼요"가 있다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. Swagger Tag: `분석`(분석·취소·예상 시간), `추천`, 새 Tag `샘플 체험`(`docs/conventions.md` 8절 목록에 추가).

### 바뀌는 기존 응답 (PR①)

`GET /api/recommendations` — 응답에 `aiPending` 추가 (AC1~AC4)

```json
{ "items": [ { "concept": { "id": 31, "title": "MyBatis 매퍼 XML" }, "score": 9, "signals": { "wrongCount": 2, "inMyCode": true, "wishedCategory": false, "levelFit": 0 }, "reason": "퀴즈에서 2번 틀린 개념이고 내 코드에도 나와요.", "reasonSource": "RULE" } ],
  "aiPending": true }
```

`POST /api/analyses`·`POST /rerun` 접수 응답 `status`가 `QUEUED` (AC6). `AnalysisStatus`에 `QUEUED`가 맨 앞에 더해진다.

`GET /api/analyses/{id}/status` — 필드 추가 (AC6·AC7, PR②에서 AC20·AC21)

```json
{ "analysisId": 42, "status": "EXPLAINING", "progress": 53, "errorCode": null, "errorMessage": null,
  "sourceUrl": "https://github.com/mybatis/spring-boot-starter", "updatedAt": "2026-12-06T14:20:01+09:00",
  "quizStatus": null, "overviewReady": true, "selectedFileCount": 30, "explainedFileCount": 6,
  "queuePosition": null,
  "recentFiles": [ "src/main/java/sample/mybatis/xml/SampleXmlApplication.java", "src/main/resources/sample/mybatis/xml/mapper/CityMapper.xml" ],
  "sameCommitAnalysisId": null, "estimatedSecondsLeft": 96 }
```

`errorCode` 허용 값에 `ANALYSIS_021`(취소), PR②에서 `ANALYSIS_022`(브랜치 없음)을 더한다.

`GET /api/users/me/ai-usage` — 종류에 `RECOMMENDATION`이 나온다 (AC3).

### `POST /api/analyses/{id}/cancel` (PR①, AC9)

- 권한: 로그인·주인. 요청 본문 없음
- 응답 `200`: `GET /status`와 같은 모양 (`status: FAILED`, `errorCode: ANALYSIS_021`, `errorMessage: "분석을 취소했습니다."`)

| 상태 | 코드 | 언제 |
|---|---|---|
| 401 | AUTH_401 | 비회원 |
| 404 | ANALYSIS_404 | 없음·삭제·남의 것 |
| 409 | ANALYSIS_020 (새) | 이미 DONE·FAILED — "진행 중인 분석만 취소할 수 있습니다." |

### `GET /api/samples` (PR①, AC14)

- 권한: 공개 (`PUBLIC_GET_PATHS` ANALYSIS 블록)
- 응답 `200`

```json
[ { "analysisId": 7, "title": "spring-boot-starter (MyBatis 샘플)", "projectName": "spring-boot-starter", "level": "BEGINNER", "fileCount": 24, "conceptCount": 9, "quizQuestionCount": 5 } ]
```

### `GET /api/samples/{analysisId}/quiz` (PR①, AC15)

- 권한: 공개
- 쿼리 `unitId`(선택, UX-17 AC41): 그 흐름 단원의 확인 문항만. 비회원에게 보이지 않는 파일(대표 흐름이 지나지 않는 선별 밖 파일, UX-17 AC42)이 단계나 문항 글에 든 것은 빼고, 남는 것이 없으면 분석 전체 문항
- 응답 `200`

```json
{ "analysisId": 7, "questions": [ { "id": 301, "question": "CityMapper.xml의 <select id=\"findByState\">는 어느 메서드와 연결되나요?", "choices": ["CityMapper.findByState", "CityService.find", "SampleXmlApplication.run", "CityDao.selectCity"], "answerIndex": 0, "explanation": "MyBatis는 namespace + id로 매퍼 인터페이스 메서드와 연결합니다.", "conceptId": 31 } ] }
```

| 상태 | 코드 | 언제 |
|---|---|---|
| 404 | ANALYSIS_404 | 샘플 목록에 없음, 비공개·DONE 아님·삭제·주인 탈퇴, 퀴즈 READY 아님 |

### PR② 추가

- `POST /api/analyses` multipart 선택 파트 `branch`·`subdir` (AC22). 400 `details.branch`·`details.subdir`. `projectId`의 조합과 다르면 400 `details.projectId` (AC23). 화면은 저장소 주소 방식에서만 고급 칸을 보이고(AC24), ZIP의 `subdir`는 API로만 받는다
- `GET /api/projects/{id}`: `sourceRef`·`sourceSubdir` (AC23, 빈 값이면 `null`). `latest-commit`은 프로젝트 브랜치 기준
- `GET /api/analyses/{id}`: `unsupportedFiles`(AC19)·`sameCommitAnalysisId`(AC20)·`stackSummary`(AC25, 없으면 `null`)·`sourceRef`·`sourceSubdir`(AC22, 빈 값이면 `null`)
- `GET /files`·`GET /files/{fileId}`: `truncated`·`aiReadChars` (AC18)
- `GET /api/analyses/estimate` — 로그인 → `{ "typicalSeconds": 210, "sampleSize": 20 }` (표본 3개 미만이면 `typicalSeconds: null`) (AC21)
- `ANALYSIS_022` (새, 상태 응답 `errorCode`로만): "브랜치를 찾을 수 없습니다. 이름을 확인해 주세요."

에러 코드 번호: WP-1이 `ANALYSIS_012`·`013`, WP-6이 `014`~`019`를 쓰므로 WP-4는 `ANALYSIS_020`(취소 409)·`021`(취소 사유)·`022`(PR② 브랜치 없음)를 쓴다 (12-06 develop 기준).

## 4. DB 변경

번호는 `/implement` 때 `node scripts/next-migration.mjs`로 다시 확인한다 (12-06: develop은 V39까지, B WP-13a가 V40 예정이라 지금 예정은 PR① V41·PR② 그다음. 먼저 머지된 쪽이 번호를 가지고, 겹치면 머지 전 내 파일 이름만 `git mv`, 절대 규칙 4).

- **PR①** `V45__analysis_queue_recent_files_recommend_calls.sql` (처음 V41로 만들었으나 B WP-13b V42·V43, A WP-7 V44가 먼저 머지돼 머지 전에 이름만 V45로 바꿈, 12-06~07)

```sql
ALTER TABLE analyses
    MODIFY status ENUM('QUEUED','FETCHING','FILTERING','SELECTING','EXPLAINING','EXTRACTING','QUIZ','DONE','FAILED') NOT NULL
        COMMENT 'WP-4 N4 QUEUED = 실행기 대기';

ALTER TABLE analysis_files
    ADD COLUMN explained_at DATETIME NULL COMMENT 'WP-4 B5 설명 저장 시각 (진행 기록 순서). 재사용 복사도 기록';

CREATE TABLE recommendation_llm_calls (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL,
    succeeded  BOOLEAN  NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_recommendation_llm_calls_user (user_id, created_at),
    CONSTRAINT fk_recommendation_llm_calls_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) COMMENT 'WP-4 R18 추천 이유 LLM 호출 (하루 한도·실패 유예)';
```

- **PR②** `V50__analysis_source_scope_stack_unsupported.sql`·`V51__analysis_completed_at.sql` (12-07 `/implement`: V50은 아래 그대로이되 브랜치·폴더 열을 `CHARACTER SET ascii`로 두고, AC21 완료 시각용 V51을 더함)

```sql
ALTER TABLE analyses
    ADD COLUMN source_ref     VARCHAR(100) NOT NULL DEFAULT '' COMMENT 'WP-4 D2 브랜치. 빈 값 = 기본 브랜치',
    ADD COLUMN source_subdir  VARCHAR(200) NOT NULL DEFAULT '' COMMENT 'WP-4 D2 하위 폴더. 빈 값 = 전체',
    ADD COLUMN stack_summary  VARCHAR(200) NULL COMMENT 'WP-4 D3 감지한 스택 (프롬프트 첫 줄)',
    ADD COLUMN unsupported_file_count INT NOT NULL DEFAULT 0 COMMENT 'WP-4 C4',
    ADD COLUMN unsupported_extensions VARCHAR(300) NULL COMMENT 'WP-4 C4 개수 순 최대 5개, JSON [{"ext","count"}]';

ALTER TABLE projects
    ADD COLUMN source_ref    VARCHAR(100) NOT NULL DEFAULT '',
    ADD COLUMN source_subdir VARCHAR(200) NOT NULL DEFAULT '',
    DROP INDEX uk_projects_user_url,
    ADD UNIQUE KEY uk_projects_user_scope (user_id, source_url, source_ref, source_subdir);
```

  `source_url`이 NULL인 ZIP 프로젝트는 지금처럼 유니크 판정에서 빠진다. 키 길이: 브랜치·폴더는 허용 문자가 ASCII뿐이라(AC22) 두 열을 `ascii`로 두어 8 + 2000 + 100 + 200 = 2,308바이트로 3072 안에 넣었다 (12-07, 접두 길이·해시 열 불필요).
- **PR② V51** `analyses.completed_at DATETIME NULL` + `idx_analyses_completed`: AC21의 "완료 시각". `updated_at`은 제목·메모 수정·공개 전환·삭제에도 바뀌어 쓸 수 없다. DONE이 될 때(`updateStage`)만 쓰고, 이미 DONE인 행은 `updated_at`으로 채운다 (중앙값이라 일부 어긋남은 버틴다).
- 사용 테이블: `analyses`·`analysis_files`·`projects`·`project_versions`(읽기·쓰기), `recommendation_reasons`(쓰기), `recommendation_llm_calls`(새), `quizzes`·`quiz_questions`(읽기)
- 산출물: ERD(03)에 테이블 1개·열(PR① 2개, PR② 8개 — V51 `completed_at` 더함), 요구사항 정의서(01) 분석 요청·진행·추천 행, API 명세는 `export-api-doc`가 만든다.

### 설정 (`application.yml`)

```yaml
recommendation:
  reason-deadline: 25s      # AC1
  failure-backoff: 10m      # AC4
ai-limits:
  recommendation: 20        # AC3
app:
  samples:
    analysis-ids: ${SAMPLE_ANALYSIS_IDS:}   # AC14, 배포 때 사전 분석 뒤 넣고 재기동
```

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/samples` → `SampleListView.vue` (새, 비회원 허용, `router/routes/analysis.js`, `meta.title`·`meta.nav.group` 필수 — `routes.spec.js`). `/analyses/:id?sample=1` 샘플 띠 (WP-1이 비회원 열람을 열었다). 랜딩 샘플 절(`LandingSample.vue`, B)에 "샘플 분석 둘러보기" 링크 1개 (@JoonseobKim 멘션) |
| 컴포넌트 | `AnalysisProgressSteps.vue`·진행 영역: 대기 순번, 진행 기록(`AnalysisProgressLog.vue` 새), 취소 버튼, 알림 버튼, 예상 시간(PR②), 같은 커밋 안내(PR②). `AnalysisRequestView.vue`: 빠진 것 목록(U1), 업로드 진행률, ZIP 팀 안내(T6), 지원 파일 안내·예상 시간·같은 커밋 사전 안내·고급 칸(PR②). `SampleTourBand.vue`·`SampleQuiz.vue` (새). `RecommendationList.vue`: `aiPending` 재조회. `AnalysisFilesTab.vue`·`CodeViewer.vue`: 잘림 배지(PR②). `AnalysisOverviewTab.vue`: 지원 밖 파일·스택 칩(PR②). 팀 프로젝트 화면 안내 문구(T6) |
| composable | `usePolling.js`: 숨김 탭 멈춤·`hiddenInterval` (AC12, 공통). 탭 제목은 WP-12b `usePageTitle`(새로 만들지 않는다), `useCompletionNotice.js`(새, Notification 권한·발송). 진행 기록 줄 추가 움직임은 `useReducedMotion()`으로 분기 |
| store | 없음 (진행 상태는 화면 로컬) |
| API 함수 | `src/api/analyses.js`: `cancelAnalysis(id)`, `requestAnalysis(form, { onUploadProgress })`, PR② `fetchAnalysisEstimate()`. `src/api/samples.js`(새): `fetchSamples()`, `fetchSampleQuiz(id)`. `src/api/recommendations.js`: 시간 제한 35초 |
| 상태별 UI | 대기 중(순번) / 진행 기록 비어 있음("파일을 고르고 있어요") / 취소 중·취소됨 / 알림 꺼짐 / 샘플 없음 / 샘플 퀴즈 로딩·오류 / 추천 이유 준비 중("AI 이유를 만드는 중이에요" 작은 글씨) |
| 토큰·부품 | UV-1(#388 머지) 새 토큰·글꼴과 WP-12a(#390) 공통 부품으로 만든다: 샘플 목록 `RowList`·`RowItem`, 샘플 띠 `StepRail`, 취소 확인 `ConfirmDialog danger`, 지원 코드 안내 `BaseDisclosure`, 배지는 글자가 상태를 말하는 `BaseBadge`. 금지 목록(스피너·`animate-*`·`Sparkles`) — 로딩은 "불러오는 중" 한 줄 (`uiBans.spec.js`·`tokens.spec.js`) |
| 접근성 | 진행 기록은 `aria-live="polite"`(새 줄만 읽음), 빠진 것 목록은 `aria-describedby`, 샘플 띠 단계는 탭 링크 |

### 5.1 진행 화면 기준 (점검 문서 2부 "UI 개편 인터랙션" 분석 진행 행)

읽은 파일 이름 기록(움직임 5), 대기 순번(N4), 탭 제목 진행률, 끝나면 알림(B1), 취소는 확인 한 번. **헤더(셸)의 진행 표시는 B 셸(WP-12) 범위라 이 spec에서 하지 않는다** (8절).

### 5.2 스택 감지 표 (PR② D3, `StackDetector`)

| 근거 파일 | 조건 (원문에 포함) | 이름 |
|---|---|---|
| `build.gradle`·`build.gradle.kts`·`pom.xml` | `spring-boot` | Spring Boot |
| 같음 | `mybatis` / `spring-boot-starter-data-jpa` | MyBatis / JPA |
| `package.json` dependencies·devDependencies | `vue` / `react` / `next` / `express` / `typescript` | Vue / React / Next.js / Express / TypeScript |

백엔드 이름 묶음과 프런트 이름 묶음을 "{백엔드} 백엔드와 {프런트} 프런트"로 잇고, 한쪽만 있으면 그쪽만 쓴다. 파일이 여럿이면(모노레포) 합친다.

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | RECOMMEND(호출 방식만 바뀜: 마감·백그라운드·회원당 1개·한도·실패 유예). PR② D3가 분석 단계 프롬프트 첫 줄을 바꾼다 |
| 프롬프트 파일 | PR①: 바꾸지 않는다. PR②: "주로 Spring Boot·MyBatis …" 문구가 있는 25개 파일(`prompts/{concept,file,flow,flow_level,interview,interview_feedback,overview,quiz}/{level}.md`와 `quiz_check/common.md`, 추천 제외)의 첫 줄을 `{{stack}}`로. 평가 러너(`EvalPipeline`)도 같은 감지 결과를 넣는다 |
| 입력 | PR②: 기존 입력 + `stack`(감지 결과, 없으면 "웹 프로젝트") |
| 출력 JSON 스키마 | 바뀌지 않는다 |
| Mock fixture | 바꾸지 않는다. 샘플 체험은 LLM을 부르지 않는다 (사전 분석 결과만 읽음, 결정 20) |
| 캐시·재사용 | 추천 이유 캐시(`recommendation_reasons`)는 그대로. 늦게 끝난 백그라운드 결과도 같은 캐시에 저장 |

- 백그라운드 생성은 별도 실행기(`recommendationExecutor`, core 2·max 2·queue 20, 꽉 차면 그 요청은 LLM 없이 RULE)에서 돌고 트랜잭션 밖이다 (`LlmClient` 주석). 회원당 진행 중 표시는 서버 메모리(`ConcurrentHashMap`)로 둔다 — 서버 1대 전제(배포 계획 1.5절).
- 실제 LLM 확인은 사람이 요청할 때 `prompt-evaluator`로만 한다. D3 프롬프트 변경은 EV-3(12/15~16)에서 함께 잰다. 샘플·fixture에 eval 데이터를 쓰지 않는다 (샘플 저장소는 `data/datasets.json` split `demo`, 절대 규칙 11).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `recommendation/RecommendationDeadlineTest#AC1_*·AC2_*` (느린 mock `LlmClient`·`CountDownLatch`, 마감 200ms 설정) | 서비스 통합 |
| AC3·AC4 | `recommendation/RecommendationLimitApiTest#AC3_*·AC4_*` (고정 `Clock`, `ai-usage` 응답 포함) | MockMvc 통합 |
| AC5 | `components/recommendation/__tests__/RecommendationList.spec.js#AC5` (fake timer), `api/__tests__/recommendations.spec.js` 시간 제한 | Vitest |
| AC6 | `analysis/AnalysisQueueApiTest#AC6_*` (실행기 스레드를 latch로 묶어 3번째 요청 확인, 재실행·복구) | MockMvc 통합 |
| AC7 | `analysis/AnalysisStatusRecentFilesTest#AC7_*` | MockMvc 통합 |
| AC8·AC10·AC11 | `views/__tests__/AnalysisDetailView.progress.spec.js`, `components/analysis/__tests__/AnalysisProgressLog.spec.js`, `views/__tests__/AnalysisRequestView.spec.js#AC10`, `composables/__tests__/useCompletionNotice.spec.js` (탭 제목은 진행 화면 spec에서 `document.title` 확인) | Vitest |
| AC9 | `analysis/AnalysisCancelApiTest#AC9_*` (단계별 취소, 한도 계산 40 경계, 취소 뒤 저장 없음) | MockMvc 통합 |
| AC12 | `composables/__tests__/usePolling.spec.js#AC12_*` (`document.visibilityState` 바꾸기) | Vitest |
| AC13 | `views/__tests__/AnalysisRequestView.spec.js#AC13_*`, `utils/__tests__/repositoryUrl.spec.js` (BE `RepositoryUrlTest`와 같은 예시) | Vitest |
| AC14·AC15 | `analysis/sample/SampleApiTest#AC14_*·AC15_*` (비회원, 설정 ID 목록) | MockMvc 통합 |
| AC16·AC17 | `views/__tests__/SampleListView.spec.js`, `components/analysis/__tests__/SampleQuiz.spec.js` (http.post 호출 없음), `SampleTourBand.spec.js` | Vitest |
| AC18 | `analysis/AnalysisFileTruncatedTest#AC18_*` + `AnalysisFilesTab.spec.js` | MockMvc 통합 + Vitest |
| AC19 | `analysis/pipeline/ZipArchiveReaderTest#AC19_*`, `analysis/AnalysisUnsupportedFilesApiTest` | 단위 + 통합 |
| AC20 | `analysis/AnalysisSameCommitTest#AC20_*` (fetcher mock 커밋), `AnalysisRequestView.spec.js#AC20` | 통합 + Vitest |
| AC21 | `analysis/AnalysisEstimateApiTest#AC21_*` | MockMvc 통합 |
| AC22·AC23 | `analysis/dto/CreateAnalysisRequestTest#AC22_*`, `analysis/fetch/RepositoryArchiveFetcherTest`(브랜치 URI), `analysis/AnalysisScopeApiTest#AC23_*` | 단위 + 통합 |
| AC24·AC26 | `views/__tests__/AnalysisRequestView.spec.js#AC24·AC26`, 팀 프로젝트 화면 spec | Vitest |
| AC25 | `analysis/stack/StackDetectorTest#AC25_*`, `analysis/explain/PromptTemplatesTest#AC25_*`(25개 렌더링 첫 줄) | 단위 |

화면 점검: PR①은 ui-verifier로 분석 요청(빠진 것 목록·업로드)·진행 화면(대기·기록·취소)·대시보드 추천·`/samples`→샘플 분석(비회원·회원), 데스크톱·모바일. PR②는 요청 고급 칸·개요 안내·파일 배지.

## 8. 범위 밖

- **헤더(셸)의 진행 표시**: B 셸 WP-12. 진행 화면 안의 표시와 탭 제목만 한다.
- **NCS 동기화 120초 (N1 끝 문장, #327)**: 관리자 기능이고 시연 경로가 아니며, 실측을 사람이 해야 한다. #327에 남긴다. Caddy는 100초 제한이 없다 (7.8절 6).
- **회원별 동시 처리 상한**(R19)·전체 하루 상한·비상 스위치(A7)·멈춘 분석 감시(N3): WP-2.
- **시스템 실패를 한도에서 빼기**(A7): WP-2. 이 spec의 취소 규칙(AC9)만 정한다.
- 샘플을 관리자 화면에서 지정하는 기능: 설정값으로만 정한다 (12-04 사용자 결정).
- 샘플 체험의 수준 전환·Q&A: WP-6·WP-11.
- 비회원이 샘플이 아닌 공개 분석의 퀴즈를 푸는 것.
- 같은 커밋이면 분석을 막거나 한도를 돌려주는 것 (안내만, AC20).
- 서버 푸시(SSE·WebSocket)로 진행 알리기: 폴링을 유지한다.
- GitLab 하위 그룹 저장소의 브랜치 이름에 `/`가 있을 때의 별도 처리: AC22 형식 안이면 그대로 API에 넘긴다.

## 9. 결정 필요

- 없음 (12-04 사용자 결정: 필수/나중은 시연·배포 기준 · N1은 마감 25초 + 늦은 결과 저장 · 샘플은 설정값 ID 목록 · D2는 주소 + 브랜치 + 폴더를 다른 프로젝트로 봄 · D3는 12/14 못 하면 뺌)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/WP-4-analysis-request` (레인 `wp4`, BE :8081·FE :5174)
- [x] PR① Flyway V45 (V41 → WP-13b V42·V43, WP-7 V44 머지 뒤 이름만 V45로)
- [x] PR① AC1~AC15 실패 테스트(red) → BE 구현(green)
- [x] PR① AC5·AC8·AC10~AC13·AC16·AC17 FE
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신, `docs/conventions.md` 8절 Tag `샘플 체험`
- [x] contract-checker, ui-verifier(데스크톱·모바일), reviewer (PR #406)
- [x] 산출물: ERD(03)·요구사항 정의서(01) 행, 화면 설계서(06) 진행 화면·샘플 화면 행
- [x] PR① CI 초록·머지 (PR #406, 12/07 KST 00:59 머지, Codex 4회 반영. `Refs #357`, `Closes #389 #392 #399`, @JoonseobKim 멘션)
- [x] PR② Flyway V50(범위·스택·지원 밖 열, ascii 키)·V51(`completed_at`), AC18~AC26 BE·FE (D3 AC25 포함, 12/07)
- [x] PR② CI 초록·머지 (#423, `Closes #357`), 상태 DONE
