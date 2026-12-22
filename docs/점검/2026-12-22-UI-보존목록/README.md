# UI 보존 목록 (전체 화면 다시 만들기용, 12-22)

김준섭(B)이 앱의 **모든 화면을 새 디자인으로 다시 구현**할 때, 기능·연결·테스트·발표 시연이 빠지지 않게 하려고 만든 체크리스트다. 조율 이슈는 #618, 원칙은 `docs/기획서.md` 7.14절.

- 기준 코드: develop `7e818a81` (12-22 #617 머지 시점). A의 PR 1(K-4·TR-1 AC1~AC5)이 바꾸는 요소는 아래 "A가 PR 1에서 바꾸는 것", PR 2에서 바꾸는 것은 #618 댓글로 덧붙인다
- 모양(색·배치·글꼴)은 적지 않았다. **무엇이 있어야 하나**(기능·상태·선택자·API·정책 문구)만 적었다
- 선택자 뒤 `★시연`은 `scripts/lib/demo/scenes.mjs`(발표 시연 6장면 E2E)가 쓰는 것, 표시가 없으면 단위 테스트가 쓰는 것

| 파일 | 범위 | 화면 수 |
|---|---|---|
| [1-분석-프로젝트-팀.md](1-분석-프로젝트-팀.md) | 분석 목록·요청·상세(방 4개·지도·배우기·말하기·퀴즈·서랍), 프로젝트, 팀. 0절 = 분석 방 주소 규칙 | 21 |
| [2-학습-면접-진입.md](2-학습-면접-진입.md) | 랜딩·체험·welcome·대시보드·복습·오답 노트·면접·포트폴리오·자소서·챌린지·뉴스·개념 카드·도움말·404 | 27 |
| [3-커뮤니티-계정-공통-시연.md](3-커뮤니티-계정-공통-시연.md) | 커뮤니티·프로필·설정·알림·로그인·가입·관리자 (A부), 셸·메뉴·말풍선·테마·동작 줄이기·금지 목록 (B부), **시연 E2E 장면별 표 (C부)** | 26 + 공통 |

## 다시 만들 때 반드시 지킬 것 (요약)

1. **시연 E2E 선택자는 그대로 둔다** (3번 파일 C부). 하나라도 바뀌면 발표 시연 자동화(`node scripts/demo.mjs --ci`)가 멈춘다. 선택자뿐 아니라 다음도 기댄다
   - 입력 이름 `input[name=file|consent|source|sourceUrl]`, ZIP 입력은 버튼 위에 투명하게 겹친 구조(`setInputFiles`)
   - 버튼·링크의 접근성 이름: "분석 요청"·"흐름 재생 열기"·"다음 단계"·"범례 자세히", 로그인 화면의 "이메일"·"비밀번호" 라벨과 이름이 정확히 "로그인"인 버튼 하나(비밀번호 보기 버튼을 두면 이름이 겹친다)
   - 태그: 오늘 할 일 패널은 `section[data-section=today-panel]`, 자소서 입력은 `textarea#cover-letter-text`, 문장 목록은 `ol[aria-label="자소서 문장"]`, 팀 현황 h1 "팀 현황"
   - 장면마다 콘솔 error 하나나 우리 API 5xx 하나만 나와도 실패. CI 화면 1280×860
2. **소스 원문을 검사하는 테스트**가 있다. 화면을 다시 만들면 같은 PR에서 함께 고친다
   - `src/__tests__/tailwindMigration.spec.js`: 파일 233개를 개수까지 본다(지우거나 이름을 바꾸면 목록도 고친다), scoped 스타일·16진 색 금지
   - `latestRequestAdoption.spec.js`: 목록의 파일은 `useLatestRequest`의 `.begin()`·`.isCurrent()`를 계속 쓴다
   - `moreTextAdoption.spec.js`, `views/__tests__/levelCards.spec.js`(분석 요청 수준 카드 클래스 문자열), `__tests__/jargon.spec.js`(분석 화면에 "인덱스·선별·GMS" 금지), `uiBans.spec.js`, `tokens.spec.js`
   - `coachSpots.spec.js`: 말풍선 자리 `data-coach`를 정규식으로 찾는다. 대시보드의 `:data-coach-ready` 식은 원문 그대로
   - 셸 테스트 일부는 모양(노란 알약·1.5px 선·44px)까지 본다
3. **주소 규칙**: 분석 방 주소·방을 옮겨도 남는 쿼리(`ROOM_KEEP_QUERY`)·옛 주소 별칭(`legacyRoomTarget`)·서랍 쿼리(`?drawer=&conversation=&card=`)는 1번 파일 0절. 옛 주소 redirect(`analysis-detail`, `/review-plans`, `/wrong-notes`, `/people`, `admin-home`)는 이름 있는 route로 남긴다 (팀 `layerLink`가 아직 `/analyses/<id>?tab=files&layer=`를 만든다). 비밀 링크 토큰은 주소 조각(`#`)에 둔다(보안 요건)
4. **정책 문구는 원문 그대로**: 외부 AI 전송 동의(OpenAI·Gemini·"교육용 AI 게이트웨이"), 간이 모드 안내, 팀 가입 공개 안내, 내 분석 연결 확인창, 프로젝트 삭제 경고 (각 파일에 원문)
5. **`frontend/index.html` 테마 스크립트**를 한 글자라도 바꾸면 `deploy/Caddyfile` CSP sha256이 어긋난다 (`deploy.test.mjs`·`indexHtml.spec.js`가 막는다)
6. 모든 목록 화면의 로딩·빈 목록·에러, 각 화면의 비회원·권한 없음·실패/다시 시도 상태는 파일마다 "상태" 줄에 있다
7. 테스트가 없는 부품(1번 파일 부록 약 40개: RoomLayout·JourneyRail·SideDrawer·흐름 단계 부품 등)은 단위 테스트가 지켜 주지 않으니 이 목록으로 확인한다. 흐름 읽기·확인·설명 단계는 시연 E2E가 쓴다

## A가 PR 1에서 바꾸는 것 (TR-1 AC1~AC5, 새 디자인에도 남아야 함)

| 화면·파일 | 바뀌는 것 | 테스트가 보는 것 |
|---|---|---|
| 대시보드 `CareerReadinessPanel.vue`, `job/careerRoles.js` | 상태 이름 "증명됨" → **"내 코드에 있음"** | 문구 |
| 대시보드 `CareerReadinessPanel.vue` | 카드가 없는 공고 기술 한 줄 **"아직 다루지 않는 기술: …"** (준비도 수에 넣지 않음, API `posting.uncovered`) | `data-testid="posting-uncovered"`·문구 |
| 분석 개념 탭 `AnalysisConceptsTab.vue` | 묶음 이름 → **"코드 위치를 확인하지 못한 개념"** | 문구 |
| 면접 답 근거 `AnswerMatch.vue` | CONTRADICTED 이름 → **"코드와 다를 수 있음"** | 문구 |
| 체험 `TrialView.vue` | 저장 버튼 → **"가입하고 이어 하기"** | 문구 |
| 가입 3질문 `WelcomeView.vue` | 프로젝트가 없다고 하면 분석 요청 대신 **/try**로 | 이동 주소 |
| 여정 "다음 할 일" `utils/journeyNext.js` (JourneyRail·대시보드) | 퀴즈 생성 실패면 **"퀴즈를 만들지 못했어요 · 다시 만들기"** (API `next.kind=QUIZ_FAILED`, `solve.failed`·`solve.retryLeft`) | 문구·이동 주소 |
| 개념 카드 학습 상태 (BE) | 퀴즈 없는 카드도 마지막 복습 평가가 "다시"면 학습함이 아님 | API |

## 머지 순서와 확인 (#618)

- A의 PR 1·PR 2가 먼저 머지되고, B의 구현 PR이 develop을 합쳐 충돌을 푼다 (12/23 정오 전 머지)
- A가 새로 넣는 요소는 `data-testid`를 달고 테스트가 testid와 문구를 함께 본다 → B가 빠뜨리면 CI가 잡는다
- B의 PR도 시연 6장면(`node scripts/demo.mjs --ci`), 1440·375·다크, 콘솔 에러 0을 통과해야 머지한다

## 정해야 할 차이 (B 판단)

- 관리자 편집 두 화면의 주소 처리: 챌린지 편집은 주소가 바뀌면 다시 불러오고, 개념 카드 편집은 처음 id를 그대로 쓴다
- 시연 계정의 3질문(welcome) 완료 여부는 확인하지 못했다. 끝내지 않았으면 말풍선 도움말이 뜨지 않는다
