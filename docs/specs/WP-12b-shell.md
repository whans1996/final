# WP-12b 셸·화면 개편 (UI v2)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #398) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-12b (WP-12를 둘로 나눈 뒤쪽, 앞쪽 공통 부품은 WP-12a DONE) |
| 우선순위 | T1 (트랙 B, 12-04 확장 계획) |
| 영역 오너 | B 김준섭 |
| 관련 필수 요구사항 | ⑬ (화면 품질·접근성) |
| 의존 spec | WP-12a (공통 부품·`useHotkeys`·`registeredHotkeys`, DONE), F-29b (앱 셸·메뉴 meta), LP-1·U-1d (랜딩), WP-2 (Caddy·compose, DONE), WP-1 (공개 분석 읽기 규칙) |
| 관련 이슈 | #368 (WP-12, 이 PR에 `Closes #368`) |
| 승인 | 김준섭 2026-12-05 |

## 1. 목적

UI v2 토큰(UV-1)과 공통 부품(WP-12a)은 들어왔지만 셸은 메뉴 12개·4묶음 그대로이고, 랜딩 첫 화면은 글자뿐이라 시연 장면 1("AI가 쓴 코드를 설명하지 못한다" + 샘플 코드 지도 자동 투어)을 보여 줄 수 없다. 이 spec은 **랜딩 히어로 자동 투어·지원 스택**, **메뉴 3묶음·⌘K 명령창·`?` 단축키 도움말**, **화면 이동의 기본기(스크롤·탭 제목·포커스·조각 로드 실패)**, 남은 화면 정리(U5·U7·U13·U19·U20), **공유 미리보기(R11 OG)**를 한 PR로 끝낸다.
근거: `docs/점검/2026-12-04-확장계획.md` 1부 1.4절(시연 장면 1)·1.11절 R11, 2부 "추가·수정 전체 목록"(B2·B4·B8·B11)·"새로 찾은 보완점"(N6·N15)·"사용자 관점"(U5·U7·U13·U19·U20)·"UI 개편"(8원칙·피할 것·움직임·인터랙션 셸 행·키보드 지도·화면별 계획 2·6), 기획서 7.8절 37, 로드맵 WP-12b 행, WP-12a spec 8절.

**필수/나중** (기획서 7.8절 1. 필수 = 시연 6장면에 나오는 것·O-1a에 필요한 것): 랜딩 히어로 투어·지원 스택·랜딩 움직임 정리(장면 1), 메뉴 3묶음(장면 2~6 내내 보이는 셸), 스크롤 위치(장면 넘김), 조각 로드 실패·`index.html` 캐시(O-1a 재배포)는 **필수**다. 나머지(⌘K·`?`·탭 제목·포커스·U5·U7·U13·U19·U20·R11)는 **나중**이고 12/14에 남으면 T2로 간다. 각 AC 끝에 표시한다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `it('AC3 3초마다 다음 단계로 넘어가고 마지막 뒤에는 처음으로 돌아간다', …)`
> 공통: 토큰 클래스만 쓴다(`tokens.spec.js`), 금지 목록(`uiBans.spec.js`)을 지킨다, 라이트·다크·375px에서 ui-verifier로 본다. 동작 줄이기(`useReducedMotion`)면 움직임 없이 최종 상태로 바로 바뀐다.

### 2.1 랜딩 히어로 자동 투어·지원 스택 (시연 장면 1)

| ID | Given | When | Then | 구분 |
|---|---|---|---|---|
| AC1 | 비회원이 `/`에 오면 | 히어로를 그리면 | 1024px 이상은 왼쪽 글(지금 h1·보조 문구·"무료로 시작하기"·"샘플 분석 보기")과 오른쪽 투어 패널 두 칸, 1024px 미만은 글 → 투어 순서 한 칸이다. 알약 배지("AI로 만든 프로젝트를 내 지식으로")와 아이콘 3개 줄은 없애고(금지 목록: 알약 배지·아이콘 줄) 같은 내용을 흐린 글자 한 줄로 둔다. h1 형광펜 구절은 칠해진 상태로 나온다 | 필수 |
| AC2 | 투어 패널 (`LandingHeroTour.vue`) | 그리면 | `sample.json`만 쓰고 서버를 부르지 않는다. 단계는 `concepts.items` 순서의 개념 3개다. 패널은 위에서부터 ① 미니 코드 지도: 샘플 파일 3개(`files`)를 고정폭 이름의 노드로 그리고 `structure.edges` 중 이 세 파일 사이 선(7→12 MYBATIS)을 1px 선으로 잇고, 지금 단계 개념의 파일 노드는 잉크 바탕·흰 글자(나머지는 흐린 선) ② `StepRail` 3정거장(이름 = 개념 이름) ③ 지금 파일 경로 한 줄 + 코드 창(그 개념 `lineHint` 줄 앞뒤 포함 최대 8줄, 줄 번호, 근거 줄에 `hl-sweep`) ④ 설명 한 줄(개념 이름 + `contextNote`)이다. `sample.json`(A 파일)은 바꾸지 않는다 | 필수 |
| AC3 | 투어 패널이 마운트되면 | 시간이 흐르면 | 자동 재생: 단계마다 움직임 1(선로)·2(형광펜)·3(설명 교체)이 끝난 뒤 2.5초 쉬고(단계당 약 3초) 다음 단계로 간다. 마지막 뒤에는 첫 단계로 돌아간다. 패널 루트에 `data-tour-step`(1~3)과 `data-tour-state`(`playing`·`paused`)를 단다 (WP-14 시연 스크립트가 고정 시간 대신 이 값을 기다린다) | 필수 |
| AC4 | 자동 재생 중에 | "일시정지" 버튼을 누르면 / 마우스를 올리거나 패널 안으로 포커스가 오면 / 정거장을 누르거나 ←→를 누르면 / 탭이 숨겨지면 | 버튼: 멈추고 글자가 "재생"으로 바뀐다(다시 누르면 이어 감, WCAG 2.2.2). 마우스·포커스: 잠시 멈추고 벗어나면 이어 간다(버튼으로 멈춘 상태면 그대로 멈춤). 정거장·←→: 그 단계로 가고 멈춘다. 탭 숨김(`visibilitychange`): 멈추고 다시 보이면 이어 간다. 화면을 떠나면 타이머가 남지 않는다. **(12-22 UX-16 AC7로 대체: 멈춤 버튼과 마우스·포커스 멈춤을 없애고 계속 반복, 정거장을 누르면 그 단계부터 이어 간다. 탭 숨김 멈춤은 유지)** | 필수 |
| AC5 | 동작 줄이기가 켜져 있거나 `?motion=off`(ui-check 스크린샷용)면 | 그리면 | 동작 줄이기: 선로·형광펜·설명이 움직임 없이 바로 바뀌고 자동 재생은 단계만 넘긴다(확장 계획 "움직임"). `?motion=off`: 자동 재생 없이 1단계에서 멈춘 채(형광펜 칠해짐, `data-tour-state="paused"`) 나온다 | 필수 |
| AC6 | 랜딩의 스크롤 연출(U-1d) | 소스·의존성을 보면 | 절 떠오름(`data-reveal`)·`useLandingMotion.js`·`gsap` 의존성(package.json·lock)과 그 테스트(`gsapImport`·`useLandingMotion`)가 없다 (금지 목록 "모든 구역의 fade-up", 12-05 사용자 결정). "샘플 분석 보기"는 지금처럼 샘플 절로 스크롤하고 제목에 포커스한다. `uiBans.spec.js`에 `gsap` import 금지를 더한다. `README.md`·`frontend/CLAUDE.md`의 GSAP 언급을 고친다 | 필수 |
| AC7 | 랜딩 (B4) | 지원 스택 절을 그리면 | 히어로 아래 "분석할 수 있는 코드" 절이 `RowList` 행으로 보인다: 구조·흐름까지 보는 스택(고정폭 이름), 그 밖 언어는 요약만, 받는 방법(공개 GitHub·GitLab 주소 또는 ZIP 10MB), 비공개 저장소는 안 됨. 값은 `utils/supportedStacks.js` 한 곳에서 오고, 구현 때 분석기(`FileSelector`·`ConceptCatalogFilter`·`structure/js`·`AnalysisProperties`)와 대조해 실제와 다르면 코드가 정본이다 (기획서 2절 88행·6절 607행) | 필수 |

### 2.2 셸: 메뉴 3묶음·명령창·단축키 도움말 (B2)

| ID | Given | When | Then | 구분 |
|---|---|---|---|---|
| AC8 | 회원 옆 메뉴·더보기 드로어 | 그리면 | 맨 위 묶음 제목 없는 "대시보드" 한 줄, 그 아래 **내 코드**(분석 요청·내 분석·프로젝트·면접 준비) · **오늘 할 학습**(복습·오답 노트·개념 카드) · **함께**(커뮤니티·피드·팀·챌린지) 순이다 (12-05 사용자 결정). `NAV_GROUPS` 키는 `home`·`code`·`learn`·`together`이고 각 route `meta.nav.group`만 바꾼다(A 파일 `analysis.js`·`project.js`·`interview.js`·`dashboard.js`는 group 값 한 단어). 640 미만 하단 탭 4개는 그대로다. 앞으로 생길 자소서(WP-9) 등은 `code` 묶음에 group만 달면 된다(`navItems.js` 주석) | 필수 |
| AC9 | 어느 화면에서나(랜딩·비회원·회원 셸, 입력창 포커스 포함) | `Mod+K`를 누르거나 헤더의 명령창 버튼(640 이상, 키캡 `⌘K`/`Ctrl K`)을 누르면 | 명령창(`CommandPalette.vue`, 포커스 가둠 대화상자)이 열리고 검색 입력에 포커스가 간다. Esc·덮개 클릭으로 닫히고 포커스가 연 자리로 돌아간다. 다시 `Mod+K`면 닫힌다 | 나중 |
| AC10 | 명령창이 열려 있을 때 | 글자를 입력하면 | **화면** 묶음: 지금 사용자에게 보이는 메뉴(`navGroups`·`navItems`와 같은 출처)와 프로필·설정(회원)·도움말이 이름 포함 검색(대소문자 무시)으로 걸러진다. **검색** 묶음: 입력이 비어 있지 않으면 `SEARCH_TARGETS`마다 "개념 카드에서 '…' 검색"·"커뮤니티에서 '…' 검색"이 나오고 `searchLocation()`으로 이동한다 (WP-11 U6이 `SEARCH_TARGETS`에 "내 분석"을 더하면 저절로 나온다). **동작**: "단축키 보기"(AC12). 결과가 없으면 "찾는 화면이 없어요" 한 줄 | 나중 |
| AC11 | 명령창 결과 목록 | ↑↓·Home·End·Enter를 누르거나 항목을 누르면 | 포커스는 입력에 둔 채 활성 항목이 옮겨 가고(`aria-activedescendant`, 선택 상태 = 왼쪽 3px 잉크 줄), Enter·클릭이면 그 항목을 실행하고 닫힌다. 화면 항목은 `router.push`, 지금 화면과 같으면 닫기만 한다 | 나중 |
| AC12 | 어느 화면에서나(입력창 밖) | `?`를 누르거나 명령창 "단축키 보기"·도움말 화면 링크를 누르면 | 단축키 도움말 대화상자가 열린다: 늘 있는 키(`Ctrl K`·`?`·`Esc`)와 `registeredHotkeys()`가 주는 지금 화면의 키·설명을 `BaseKbd`로 표 한 장에 그린다. 지금 화면에 등록된 키가 없으면 늘 있는 키만 보인다. Esc로 닫힌다 | 나중 |

### 2.3 화면 이동 기본기 (B8·N6·N15)

| ID | Given | When | Then | 구분 |
|---|---|---|---|---|
| AC13 | 라우터 `scrollBehavior` | 다른 경로로 가면 / 뒤로·앞으로 가면 / 같은 경로에서 쿼리·해시만 바뀌면 / 해시가 있는 주소로 가면 | 새 경로: 맨 위. 뒤로·앞으로: 저장된 위치(`savedPosition`). 쿼리만 바뀜(`?tab=`·`?page=`·워크스페이스 `?scenario=&step=`): 움직이지 않는다. 해시: 그 요소(헤더 높이만큼 띄움) | 필수 |
| AC14 | 화면을 옮기면 | 이동이 끝나면 | 탭 제목이 `{화면 제목} · 왜이코드`로 바뀐다. 제목은 각 route 파일의 `meta.title`이고(없으면 `meta.nav.label`, 그것도 없으면 `왜이코드`), 상세 화면은 `usePageTitle(() => 이름)`으로 데이터 제목을 쓴다(B 화면 적용: 개념 카드 상세·글 상세·프로필. A 화면은 각 WP가 같은 composable을 쓴다). 모든 route에 `meta.title`이 있다(라우트 목록을 도는 테스트) | 나중 |
| AC15 | 앱 안에서 다른 경로로 옮기면 | 이동이 끝나면 | 포커스가 `#main`으로 간다(`preventScroll`). 첫 진입·쿼리만 바뀐 이동·새 화면이 이미 `#main` 안으로 포커스를 옮긴 경우(자동 포커스 입력)에는 옮기지 않는다 (N15) | 나중 |
| AC16 | 재배포 뒤 열려 있던 탭에서 | 화면 조각(동적 import) 로드가 실패하면 (`router.onError`·`vite:preloadError`, 메시지 `Failed to fetch dynamically imported module`·`Importing a module script failed`·`error loading dynamically imported module`) | 가려던 주소로 전체 새로고침(`location.assign(to.fullPath)`)한다. 같은 주소에서 10초 안에 다시 실패하면 새로고침하지 않고(무한 반복 방지, `sessionStorage`) 지금 화면에 "새 버전을 불러오지 못했어요. 새로고침해 주세요" 한 줄과 새로고침 버튼을 보인다. 조각 로드가 아닌 오류는 지금처럼 둔다 (N6) | 필수 |
| AC17 | Caddy (`deploy/Caddyfile`) | SPA 주소(`/`·`/concepts/1`)와 `/assets/*`를 받으면 | SPA 주소(실제로는 `index.html`)는 `Cache-Control: no-cache`, 해시가 붙은 `/assets/*`는 `public, max-age=31536000, immutable`이다 (N6 "index.html no-cache"). `scripts/test/deploy.test.mjs`가 Caddyfile을 읽어 확인하고, 로컬 compose에서 `curl -I`로 한 번 본다 | 필수 |

### 2.4 남은 화면 정리 (U5·U7·U13·U19·U20)

| ID | Given | When | Then | 구분 |
|---|---|---|---|---|
| AC18 | 개념 카드 상세 (U5) | 분석·복습·오답 노트·면접 준비 등 앱 안 다른 화면에서 왔을 때 / 주소를 직접 열었을 때 | 앱 안에서 왔으면 위 버튼이 "← 돌아가기"이고 누르거나 Esc(`useHotkeys`, 대화상자·팝오버가 열려 있으면 그쪽이 받음)면 직전 화면으로 돌아간다(`router.back()`, 검색 조건·스크롤 복원). 직접 열었으면(`history.state.back` 없음) "← 개념 카드 목록"이고 `/concepts`로 간다. 지금 AC12(목록 쿼리 복원) 테스트는 그대로 통과한다 | 나중 |
| AC19 | 도움말 (U7) | `/help`(공개, SC-35 `HelpView.vue`)를 열면 | 짧은 FAQ 6개 안팎(`BaseDisclosure` 펼침: 어떤 코드를 분석하나요(AC7 상수 재사용)·얼마나 걸리나요·내 코드는 어디로 가나요(WP-3 고지 화면과 같은 말, 고지 화면이 있으면 링크)·수준은 무엇이 다른가요·복습 날짜는 어떻게 정해지나요·공개 분석은 누가 보나요), 단축키 보기(AC12), "문의·피드백 남기기" 버튼이 있다. 문구는 구현 때 코드·고지와 대조한다 | 나중 |
| AC20 | "문의·피드백 남기기" (U7) | 누르면 | 회원은 커뮤니티 글쓰기(`/community/write?board=FREE`)로 가고 게시판이 "자유"로 골라져 있다(`PostWriteView`가 `board` 쿼리를 받음, 허용 값만). 비회원은 로그인 뒤 같은 곳으로 돌아온다. 새 API는 없다 (기획서 7.8절 37) | 나중 |
| AC21 | 도움말 진입점 (U7) | 셸을 보면 | 회원 닉네임 메뉴·더보기 드로어에 "도움말·문의", 랜딩 푸터에 "도움말", 명령창 화면 목록에 "도움말"이 있다 | 나중 |
| AC22 | 목록 불러오기 실패 (U13): 내 분석(`AnalysisListView`, A 파일)·개념 카드(`ConceptListView`)·커뮤니티(`PostListView`)·피드(`FeedView`) | 목록 API가 실패하면 | WP-12a `RowList` 오류 상태와 같은 모양으로 빨간 글자 한 줄(서버 `message`) + "다시 시도" 버튼이 나오고, 누르면 같은 조건(검색어·필터·쪽)으로 다시 부르며 성공하면 목록이 나온다. 피드 "더 보기" 실패는 지금 자리에서 다시 시도한다 | 나중 |
| AC23 | 커뮤니티 게시판 탭 (U19) | 그리면·←→를 누르면 | `BoardTabs`가 `BaseTabs`(v2 글자 탭)를 쓴다: ←→·Home·End로 게시판이 옮겨 가며 목록이 바뀌고(`?boardType=` 유지, 늦게 온 응답은 버림), 좁은 화면은 가로 스크롤이다. 지금 탭의 `aria-controls`는 실제 패널(검색 줄·글 목록)을 가리킨다(비지 않음. 패널은 지금 탭 것만 그리므로 다른 탭은 비워 두고 없는 요소를 가리키지 않는다, 12-06 구현). 알약 칩 모양은 없다 | 나중 |
| AC24 | 375px 회원·비회원 헤더 (U20) | 🔍로 검색 줄을 펼치면 | 대상·카테고리 선택은 윗줄, 검색어 입력과 검색 버튼은 아랫줄 전체 폭이고 가로로 넘치지 않는다(`scrollWidth ≤ clientWidth`). 누를 수 있는 요소는 높이 44px 이상이다. 640 이상 한 줄 검색은 그대로다 | 나중 |

### 2.5 공유 미리보기 (B11·R11)

| ID | Given | When | Then | 구분 |
|---|---|---|---|---|
| AC25 | 미리보기 봇(아래 목록)이 | 공개 분석 `/analyses/{id}`를 요청하면 | Caddy가 `GET /api/og/analyses/{id}`로 보내고 BE는 OG 메타만 담은 HTML을 준다: `og:title` "{분석 제목(없으면 프로젝트 이름)} 분석 · 왜이코드", `og:description` 그 분석 개요 요약 앞 120자, `og:url` `{PUBLIC_BASE_URL}/analyses/{id}`, `og:image` 대표 이미지, `og:type` `website`, `twitter:card` `summary_large_image`. 공개 여부는 WP-1의 공개 분석 읽기 규칙(`AnalysisService.checkViewable`에 비회원 viewer)을 그대로 쓴다 — 비밀 링크 토큰·주인 로그인은 보지 않는다 | 나중 |
| AC26 | 같은 봇이 | 비공개·삭제·없는·DONE이 아닌 분석, 탈퇴·없는 회원 주소를 요청하면 | 모두 같은 **사이트 기본 OG** HTML(200)을 준다. 응답에 프로젝트 이름·닉네임·요약이 없고 상태 코드·본문으로 존재 여부를 구분할 수 없다 | 나중 |
| AC27 | 같은 봇이 | 프로필 `/users/{id}`를 요청하면 | `GET /api/og/users/{id}`: `og:title` "{닉네임} · 왜이코드", `og:description` 소개(bio) 앞 120자(없으면 기본 문구). 이메일·역할은 넣지 않는다 | 나중 |
| AC28 | 닉네임·프로젝트 이름·요약에 `<script>`·`"`·`&`가 있으면 | OG HTML을 만들면 | 모든 값이 HTML 이스케이프되어 속성 밖으로 나가지 않는다. 응답은 `text/html; charset=UTF-8`, 스크립트가 없다 | 나중 |
| AC29 | 그 밖 주소를 봇이 요청하거나 일반 브라우저가 어느 주소든 요청하면 | | 봇: `GET /api/og/site`(사이트 기본 OG). 일반 브라우저(봇 목록에 없는 User-Agent): 지금처럼 SPA `index.html`이다. `index.html`에도 `description`·`og:title`·`og:description`·`og:type`(이미지 없음, 주소를 모르므로)이 있다. 인라인 스크립트는 바꾸지 않는다(CSP 해시 그대로) | 나중 |
| AC30 | Caddy 봇 판정 | Caddyfile을 읽으면 | User-Agent 대소문자 무시 정규식이 `facebookexternalhit`·`Facebot`·`Twitterbot`·`Slackbot`·`Discordbot`·`kakaotalk-scrap`·`LinkedInBot`·`TelegramBot`·`WhatsApp`·`Mattermost`·`Yeti`·`Googlebot`·`bingbot`을 잡고, `/api/*`·`/assets/*`·`/uploads/*`는 봇이어도 그대로다. `deploy.test.mjs`가 확인하고, 로컬 compose에서 `curl -A Slackbot`으로 세 주소(공개 분석·비공개 분석·`/`)를 본다 | 나중 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. Swagger Tag: 새 태그 **`공유 미리보기`** (`docs/conventions.md` 8절 목록에 같은 PR에서 더한다. 분석·회원 두 도메인에 걸쳐 한 컨트롤러로 둔다).
> 이 세 엔드포인트는 봇용 HTML이라 공통 응답 형식(`ApiResponse` JSON)을 쓰지 않는다. conventions 응답 형식 절에 예외로 한 줄 적는다.

### `GET /api/og/analyses/{id}`

- 권한: 공개 (`SecurityConfig` permitAll, 토큰을 보지 않는다 — 비밀 링크 토큰·로그인 주인 여부와 상관없이 "모두에게 공개된 분석"만 메타를 채운다)
- 응답 `200` `text/html; charset=UTF-8`, `Cache-Control: public, max-age=300`

```html
<!doctype html>
<html lang="ko"><head>
<meta charset="utf-8">
<title>todo-api 분석 · 왜이코드</title>
<meta name="description" content="Spring Boot와 MyBatis로 할 일 목록을 저장·조회하는 REST API입니다. 컨트롤러가 요청을 받아 서비스에 넘기고…">
<meta property="og:site_name" content="왜이코드">
<meta property="og:type" content="website">
<meta property="og:title" content="todo-api 분석 · 왜이코드">
<meta property="og:description" content="Spring Boot와 MyBatis로 할 일 목록을 저장·조회하는 REST API입니다. 컨트롤러가 요청을 받아 서비스에 넘기고…">
<meta property="og:url" content="https://vibenote.duckdns.org/analyses/12">
<meta property="og:image" content="https://vibenote.duckdns.org/og-image.png">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta name="twitter:card" content="summary_large_image">
<link rel="canonical" href="https://vibenote.duckdns.org/analyses/12">
</head><body></body></html>
```

- 비공개·삭제·없음·DONE 아님: 같은 `200`에 사이트 기본 값(`og:title` "왜이코드 — AI가 쓴 코드를 내 지식으로", `og:url` `{PUBLIC_BASE_URL}/`). 에러 응답 없음 (AC26)
- `{id}`가 숫자가 아니면: Caddy가 보내지 않는다(정규식 `^/analyses/\d+$`). BE에 직접 오면 사이트 기본 값

### `GET /api/og/users/{id}`

- 권한·응답 형식: 위와 같다. `og:title` "{닉네임} · 왜이코드", `og:description` bio 앞 120자 또는 "왜이코드에서 내 프로젝트를 설명할 수 있게 공부하고 있어요.", `og:url` `{PUBLIC_BASE_URL}/users/{id}`. 탈퇴·없음은 사이트 기본 값

### `GET /api/og/site`

- 권한·응답 형식: 위와 같다. 사이트 기본 값만

### 설정

- `app.public-base-url` (`PUBLIC_BASE_URL`, 기본 `http://localhost:5173`). `deploy/compose.yml` backend에 `PUBLIC_BASE_URL: https://${SITE_ADDRESS}`를 넘기고 `.env.example`에 이름만 적는다. 끝의 `/`는 떼어 쓴다
- 대표 이미지 `frontend/public/og-image.png` (1200×630, v2 토큰: 흰 종이·잉크 글자 "왜이코드"·형광펜 한 구절, 장식 없음). 저장소의 HTML 틀(`frontend/scripts/og-image.html`)을 Playwright로 찍어 만든다

## 4. DB 변경

- Flyway: 없음
- 사용 테이블: 읽기만 — `analyses`(공개·상태·프로젝트 이름·개요 요약, WP-1 규칙의 기존 조회 재사용), `users`(닉네임·bio·탈퇴 여부)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/help` → `views/help/HelpView.vue` (SC-35, 공개, `meta.title: '도움말'`). 그 밖 새 화면 없음 |
| 새 컴포넌트 | `views/landing/LandingHeroTour.vue`·`LandingSupportedStacks.vue`, `components/shell/CommandPalette.vue`·`HotkeyHelpDialog.vue`·`CommandPaletteButton.vue`, `components/common/ChunkReloadNotice.vue`(AC16 한 줄 안내) |
| 새 composable·유틸 | `composables/usePageTitle.js`, `router/navigation.js`(`scrollBehavior`·제목·포커스·조각 로드 실패 처리, `router/index.js`는 붙이기만), `utils/supportedStacks.js`, `utils/commandItems.js`(명령창 항목 = `navGroups`·`navItems`·`SEARCH_TARGETS`에서 만듦) |
| 바꾸는 공통 | `router/index.js`·각 route 파일 `meta.title`(+ AC8 `meta.nav.group`), `utils/navItems.js`(`NAV_GROUPS`), `App.vue`(명령창·도움말 대화상자·안내를 셸 밖에 한 번 마운트해 랜딩에서도 동작), `AppHeader.vue`(명령창 버튼·U20), `HeaderSearch.vue`(U20), `AppSidebar.vue`·`NavDrawer.vue`(제목 없는 첫 묶음), `UserMenu.vue`·`AppShell.vue`(도움말), `ConceptDetailView.vue`(U5·제목), `BaseTabs.vue`(필요하면 패널 슬롯 확장, 기존 사용처 동작 그대로) |
| 바꾸는 화면 | 랜딩(`LandingView`·`LandingHero`·`LandingFooter`), `BoardTabs`·`PostListView`(U19·U13), `ConceptListView`·`FeedView`(U13), `PostWriteView`(`board` 쿼리), `PostDetailView`·`UserProfileView`(제목), A 파일 `AnalysisListView`(U13)·`routes/analysis.js`·`project.js`·`interview.js`·`dashboard.js`·`reviewplan.js`·`team.js`·`challenge.js`(`meta.title`·group 한 줄씩) — A·공통 파일은 PR "공통 코드 변경"에 이유를 적고 @whans1996 멘션 |
| BE·배포 (R11·N6) | `backend/.../common/og/`(`OgController`·`OgPageService`, 공개 판정은 분석·회원 서비스의 기존 메서드 호출), `SecurityConfig` permitAll `/api/og/**`(공통), `application.yml` `app.public-base-url`, `deploy/Caddyfile`(봇 판정·캐시 헤더), `deploy/compose.yml`(`PUBLIC_BASE_URL`), `.env.example`, `frontend/index.html`(메타만, 인라인 스크립트 그대로), `frontend/public/og-image.png` |
| store·API | 새 store·API 함수 없음 (FE는 OG를 부르지 않는다) |
| 상태별 UI | 명령창 결과 없음(AC10), 목록 오류 + 다시 시도(AC22), 조각 로드 실패 안내(AC16). 투어는 고정 JSON이라 로딩·오류가 없다 |
| 배포 CSP | `index.html` 인라인 테마 스크립트를 바꾸지 않는다 (바꾸면 `deploy/Caddyfile` 해시, `deploy.test.mjs` AC5) |

움직임은 WP-12a 부품을 그대로 쓴다: 선로 `StepRail`(움직임 1), 형광펜 `hl-sweep`(움직임 2), 설명 교체는 opacity 0→1 0.05~0.25초(움직임 3, 위치 고정). 새 키프레임·리터럴 색을 만들지 않는다. 미니 코드 지도는 SVG 없이 행·선(`border`)으로 그려도 되고, 노드는 반경 0~2px·그림자 없음이다 (8원칙 3).

## 6. LLM (AI 기능만)

해당 없음. 투어는 `sample.json`(SD-1 사전 생성 결과)만 쓰고, OG 설명은 저장된 분석 개요를 잘라 쓴다(새 LLM 호출 없음).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC6 | `views/landing/__tests__/LandingHero.spec.js`·`LandingView.spec.js` (기존 고침), `src/__tests__/uiBans.spec.js`(`gsap` import 금지 추가), `gsapImport`·`useLandingMotion` spec 삭제 | Vitest |
| AC2~AC5 | `views/landing/__tests__/LandingHeroTour.spec.js` (가짜 타이머, `visibilitychange`, `useReducedMotion`·`?motion=off` 바꿔 끼움, 서버 호출 없음) | Vitest |
| AC7 | `LandingSupportedStacks.spec.js` (상수와 화면 글자 일치) | Vitest |
| AC8 | `utils/__tests__/navItems.spec.js`(묶음 순서·소속), `AppSidebar`·`NavDrawer` 기존 spec | Vitest |
| AC9~AC11 | `components/shell/__tests__/CommandPalette.spec.js`, `utils/__tests__/commandItems.spec.js` | Vitest |
| AC12 | `components/shell/__tests__/HotkeyHelpDialog.spec.js` (`registeredHotkeys` 바꿔 끼움) | Vitest |
| AC13~AC16 | `router/__tests__/navigation.spec.js` (`scrollBehavior` 경우 4가지, 제목·`usePageTitle`, 포커스, 조각 로드 실패·10초 반복 방지), 라우트 목록 `meta.title` 검사 | Vitest |
| AC17·AC30 | `scripts/test/deploy.test.mjs` (Caddyfile 캐시 헤더·봇 정규식·제외 경로), 로컬 compose `curl -I`·`curl -A Slackbot` 수동 확인 결과를 PR 본문에 | node --test + 수동 |
| AC18 | `views/concept/__tests__/ConceptDetailView.spec.js` (직전 화면 있음·없음·Esc) | Vitest |
| AC19~AC21 | `views/help/__tests__/HelpView.spec.js`, `PostWriteView.spec.js`(`board` 쿼리), `UserMenu`·`LandingFooter` 기존 spec | Vitest |
| AC22 | `AnalysisListView`·`ConceptListView`·`PostListView`·`FeedView` 기존 spec에 실패 → 다시 시도 → 성공 | Vitest |
| AC23 | `components/community/__tests__/BoardTabs.spec.js`·`PostListView.spec.js` | Vitest |
| AC24 | `HeaderSearch.spec.js`(구조·클래스), ui-verifier 375px 넘침 측정 | Vitest + Playwright |
| AC25~AC29 | `backend/.../common/og/OgControllerTest` (공개·비공개·삭제·없음·DONE 아님·탈퇴·이스케이프·Content-Type·사이트 기본, 비공개와 없음의 응답 본문이 같음) | MockMvc 통합 |
| 화면 | `ui-verifier`: `/` 투어(데스크톱·375·다크, 자동 재생 한 바퀴·일시정지), 회원 셸 메뉴 3묶음, ⌘K·`?`, `/help`, `/community` 탭 ←→, 375px 헤더 검색 | Playwright |

## 8. 범위 밖

- **A WP로 넘긴 것** (12-05 결정): U19 분석 결과 탭 화살표 키 → WP-5 E1, U20 퀴즈 점수 `aria-live` → WP-7
- 명령창의 "내 분석 검색"·"최근 본 것" (12-05 사용자 결정: 화면 이동 + 검색만). 내 분석 검색은 WP-11 U6이 `SEARCH_TARGETS`에 한 줄 더하면 따라온다
- 분석 진행 탭 제목 진행률·완료 알림(B1, WP-4 A). 이 spec의 `usePageTitle`을 쓰면 된다
- 분석 요청 화면의 지원 스택 표시(WP-4 A의 U1). `utils/supportedStacks.js`를 같이 쓰면 된다
- 개념 카드·커뮤니티 글 주소별 OG (12-05 사용자 결정: 공개 분석·프로필 2종만). 필요하면 같은 컨트롤러에 엔드포인트를 더한다
- OG 이미지를 주소마다 그리기(동적 이미지). 대표 이미지 1장만
- 시연 스크립트 자체(`scripts/demo.mjs`, WP-14 A). 이 spec은 `data-tour-step`·`data-tour-state`만 준다
- 문의 전용 API·관리자 문의함·FAQ 관리 화면 (U7은 커뮤니티 글쓰기와 정적 FAQ, 7.8절 37)
- OS 다크 따르기(B11 앞쪽): AM-1에서 이미 끝남(`FOLLOW_SYSTEM = true`)
- 대시보드·워크스페이스·퀴즈·복습·자소서 화면 자체 (A WP-4·5·7·9·10)

## 9. 결정 필요

- (없음. 12-05 질문 4개 반영: 메뉴는 대시보드를 맨 위 한 줄 + 3묶음, OG는 사이트 기본 + 공개 분석·프로필, 명령창은 화면 이동 + 검색, 랜딩 절 떠오름과 GSAP 제거)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/WP-12b-shell`
- [x] AC별 실패 테스트 작성 (red 확인) — AC1~AC30
- [x] FE 구현 (green)
- [x] BE 구현 (green) — `OgController`·permitAll·설정
- [x] Swagger 어노테이션(새 태그 `공유 미리보기`) + `docs/api/openapi.json` 갱신, `docs/conventions.md` 8절 태그·응답 형식 예외
- [x] `deploy/Caddyfile`·`compose.yml`·`.env.example`, `deploy.test.mjs`(AC17 캐시·AC30 봇 판정·경로), 로컬 caddy `curl -I`·`curl -A Slackbot` 확인
- [x] contract-checker 통과 (불일치 0)
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크. 회원 셸은 인증 파일 만료로 비회원만)
- [x] reviewer 지적 사항 반영 (반드시 2·권장 8, Codex P1·P2)
- [x] 산출물 반영 (화면 설계서 SC-01 랜딩·2-1절 셸(메뉴 3묶음·명령창·단축키 도움말)·SC-35 도움말·SC-14 게시판 탭, 요구사항 정의서 영향 확인, `frontend/CLAUDE.md` 명령창·`usePageTitle`·메뉴 묶음 쓰는 법)
- [x] PR 본문 `Roadmap: WP-12b`, `Closes #368`, 공통·A 파일 @whans1996 멘션
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 후)

> **UX-1 (12-18) 이후 변경**: AC23의 커뮤니티 게시판은 `BaseTabs` 글자 탭이 아니라 켜짐·꺼짐 칩 필터(`BoardTabs`, `role=group` + `aria-pressed`, 누르면 바로 다시 조회)다. 묶음 탭 줄 아래 두 번째 탭 줄이 되던 문제를 AU-1 AC54로 바꿨다 (결정로그 12-18).
