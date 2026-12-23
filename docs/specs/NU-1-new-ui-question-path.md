# NU-1 새 UI "물음길" (토큰·글꼴·연출 부품·셸·화면 30곳)

| 항목 | 값 |
|---|---|
| 상태 | APPROVED <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | NU-1 (로드맵 `NU-1a`~`NU-1h`, PR 본문 `Roadmap: NU-1a` …) |
| 우선순위 | 동결 뒤 예외 (12-15 사용자 요청, 결정로그 12-15) |
| 영역 오너 | A 김동환. 디자인 공통(`main.css`·`components/shell`·`views/landing`)과 B 화면도 A가 처리하고, PR마다 김준섭을 @멘션한다 (UC-9 선례, 12-15 사용자 "A가 알아서 다 한다") |
| 관련 필수 요구사항 | ⑬ (화면·UI) |
| 의존 spec | UV-1 (토큰 구조), WP-12a (움직임·금지 목록), V-3·WP-14 (시연 6장면 선택자) |
| 관련 이슈 | 없음 |
| 승인 | 김동환 2026-12-15 |

## 1. 목적

UI v2(종이·잉크·형광펜, UV-1)는 조용하지만 첫인상이 약하다. 이름 뜻("왜 이 코드?" + 코드의 길)을 그대로 그림으로 옮긴 새 UI "물음길"로 바꾼다. **"?"가 풀려 길이 되고, 그 한 줄이 질문 → 코드 → 개념 → 퀴즈 → 복습을 잇는다.**
목표는 **첫 3초는 우와**(평가하는 교육생), **그 뒤 3분은 편하게**(페르소나 A 비전공 지망생, B 주니어)다. 큰 연출은 들어올 때와 누를 때만 쓰고, 읽는 동안에는 조용하다.
**새 기능·새 API는 없다.** 지금 API 데이터만 쓰고, 시연 6장면 선택자(`scripts/lib/demo/scenes.mjs`)를 지킨다. 12/17까지 머지해 스크린샷 재촬영(ST-1, 12/19)과 O-1b 최종 배포(12/18~12/20)에 맞춘다.

- 시안 정본: 캔버스 "왜이코드 새 UI 시안" (artifact slug `149d4dc1-1cf5-4f11-8c0d-19ce1ce2430f`, 소유자 전용). 보드는 `project/<이름>.dc.html`이고 artifacts MCP `read_file`로 읽는다. 보드마다 맨 아래 "구현 메모"(바뀌는 Vue 파일·지킬 선택자)가 있으며, 이 spec 5절은 그 메모를 옮긴 것이다
- 구현 계획: `docs/점검/2026-12-15-새UI-물음길-구현계획.md`

### 1.1 기본값 (구현 계획 6절 "결정 필요" 7개, 12-15 정함)

| # | 질문 | 정한 값 |
|---|---|---|
| 1 | 옆 메뉴 | 모든 화면에서 224px 펼친 메뉴를 쓴다. 접기 버튼을 누르면 64px 아이콘 레일이 되고, 펼침 여부는 `localStorage` `vibenote.sidebar`에 저장한다. 저장값이 없으면 분석 상세(`/analyses/:id`)만 접힌 채로 연다 |
| 2 | 지금 앱에 없는 표시 상호작용 (팀 담당 지도 폴더 떠오르기, 면접 준비 3D 코드 층, 오늘 복습 "복습 순서" 목록) | 넣는다. 표시만 바뀌고 이미 받은 데이터만 쓴다 |
| 3 | 관리자 신고 3종 | 한 탭 머리(RouterLink 3개)로 묶는다. 라우트 3개는 유지한다 |
| 4 | 랜딩 투어 위치·기존 절 | 투어를 히어로 아래 절로 옮긴다. LandingSample·SupportedStacks·PopularConcepts·LandingQuiz 절은 남기고 모양만 바꾼다 |
| 5 | 로고가 "2."로 읽힐 위험 | 헤더 24px에서 ui-verifier 스크린샷으로 확인한다 (AC-C1). 읽히면 획 굵기만 조정하고, 모양은 바꾸지 않는다 |
| 6 | 글꼴 공급 | 직접 올린다(npm `@fontsource`). 배포 CSP가 `font-src 'self' data:`라서 Google Fonts는 막힌다 |
| 7 | 3D 히어로가 노트북 첫 화면에 드는지 | 1366×768에서 히어로 제목과 가입 버튼이 스크롤 없이 보여야 한다 (AC-D3) |

### 1.2 PR 나누기와 순서

| 로드맵 | PR 내용 | 보드 | 의존 |
|---|---|---|---|
| NU-1a | 토큰·글꼴·금지 목록 개정 | Q-Rules 02·03·05 | - |
| NU-1b | 연출 공통 부품과 composable, `/dev/components` | Q-Rules 01·04·05 | NU-1a |
| NU-1c | 앱 셸 (헤더·옆 메뉴·하단 탭·로고·파비콘·관리자 레이아웃) | Q-Rules 06 | NU-1a (AC-C1 로고는 NU-1b `QLogo` 머지 뒤) |
| NU-1d | 랜딩 `/` (연출 1·2) | Q-Landing | NU-1b |
| NU-1e | 분석 결과(연출 3·4)와 홈·분석 화면 | Q-Analysis, Q-Home-Analyze (퀴즈 제외) | NU-1b, NU-1c |
| NU-1f | 학습 (개념·복습·오답·퀴즈) | Q-Learn, Q-Home-Analyze 퀴즈 | NU-1b, NU-1c |
| NU-1g | 면접·프로젝트·팀 | Q-Career-Team | NU-1b, NU-1c |
| NU-1h | 함께·계정·설정·관리자, 모바일 5화면 점검 | Q-Social, Q-Account, Q-Settings-Admin, Q-Mobile | NU-1b, NU-1c |

- 동시 세션 레인은 2개를 쓴다 (구현 계획 4절). ① NU-1a → NU-1c → NU-1d → NU-1g, ② NU-1a 머지 뒤 NU-1b → NU-1e → NU-1f → NU-1h. NU-1b가 머지되기 전에는 화면 PR을 시작하지 않는다
- **밀릴 때 줄이는 순서**: NU-1h의 함께·계정·설정·관리자 화면 → NU-1g의 목록·폼 화면은 토큰·셸만 적용된 채로 두고 연출을 뺀다. NU-1a~NU-1f와 시연 장면 화면(장면 5 자소서, 장면 6 팀 현황)은 줄이지 않는다

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 PR 기호와 AC 번호를 넣는다: `it('NU1a AC-A3 …')`. AC-G는 화면 PR(NU-1c~NU-1h) 모두에 적용한다.

### NU-1a 토큰·글꼴·금지 목록

| ID | Given | When | Then |
|---|---|---|---|
| AC-A1 | 5.1절 글꼴 패키지로 바꾼 FE가 | `npm run build`·`lint:check`·`test:unit`을 돌리면 | 모두 통과한다. `tokens.spec.js`·`fonts.spec.js`·`uiBans.spec.js`는 기대값과 규칙만 이 spec 값으로 바꾸고, 검사 항목은 줄이지 않는다 |
| AC-A2 | `main.css` `:root`·`.dark`에 5.2절 팔레트가 있고 | 기존 토큰 클래스(`bg-primary`·`text-text`·`border-border`·`bg-code-bg`·`text-danger`·`text-success` …)를 쓰면 | 5.2절 새 값으로 그려진다. 새 이름 `evidence`·`path-glow`·`pen`·`ok`·`surface-2`·`primary-pressed`·`border-input`이 `@theme inline`에 연결된다. 같은 뜻의 짝(`evidence`=`primary`, `pen`=`danger`, `ok`=`success`, `surface-2`=`code-bg`)은 `var()` 별칭이라 값이 늘 같다 |
| AC-A3 | 5.2절 글자/바탕 쌍이 | 라이트·다크 각각에서 대비를 계산하면 | 글자는 WCAG AA 4.5:1 이상이다 (text·text-muted on bg·surface·surface-2, on-solid on primary·danger, on-highlight on highlight, evidence·pen·ok on bg, 상태 4쌍). `path-glow`·`border`·`border-input`은 글자 색으로 쓰이지 않는다 (`text-path-glow`·`text-border`·`text-border-input`이 src에 없다, 소스 검사) |
| AC-A4 | 반경·그림자 토큰이 | `rounded-sm`·`rounded-md`·`rounded-full`·`shadow-1`·`shadow-2`로 쓰이면 | 반경은 sm 10px(버튼·입력), md 14px(카드), full 999px다. `shadow-1`은 라이트에서 한 단계(`0 10px 30px -8px` 잉크 12%, 12-21 UX-9부터 `0 1px 2px` 잉크 5% + `0 6px 20px -8px` 잉크 12%), 다크에서 없음이다. `shadow-2`(팝오버·대화상자)는 라이트 그림자, 다크 `0 0 0 1px var(--vn-border-input)`이다. 별칭 `--radius`는 10px다 |
| AC-A5 | 글꼴이 | 네트워크를 끊고 열어도 | Noto Sans KR(400·500·700·800·900), Space Grotesk(500·700), JetBrains Mono(400·700)가 `dist/assets`에서 로드된다. `--font-sans` 첫 글꼴은 `'Noto Sans KR'`, `--font-num`은 `'Space Grotesk'`, `--font-mono`는 `'JetBrains Mono'`다. IBM Plex import와 패키지가 없고, 외부 CDN 요청이 없다. 코드 블록은 합자를 끈다(`font-variant-ligatures: none`) |
| AC-A6 | 글자·굵기·움직임 토큰이 | 쓰이면 | 5.3절 값이다: 글자 `xs` 13·`sm` 15·`base` 17(줄 1.65)·`lg` 20·`xl` 28·`2xl` 40·`hero` 48(640 이상 80), 굵기 `font-medium` 500·`font-semibold` 700·`font-bold` 800·`font-black` 900, `font-num`(Space Grotesk + `tabular-nums`), 움직임 `--vn-ease`·`--vn-dur-enter`·`--vn-dur-ui`·`--vn-dur-draw` |
| AC-A7 | 라이선스 표기가 | `/licenses`와 루트 `NOTICE`에서 보이면 | IBM Plex 두 줄 대신 Noto Sans KR·Space Grotesk·JetBrains Mono 세 줄(SIL OFL 1.1, 저작권자·저장소 주소)이 있다 (`ossLicenses.js`) |
| AC-A8 | 개정한 금지 목록이 | `uiBans.spec.js`로 src를 훑으면 | 그대로 막는 것: 스피너·깜빡이(`animate-spin|pulse|ping|bounce`), 그라데이션 글자, `drop-shadow` 발광, hover 들어 올림(`hover:-translate-*`·`hover:scale-*`), 반짝이 아이콘, `gsap` import. 새로 막는 것: 무한 반복 애니메이션(`infinite`)은 허용 목록의 빛 점 keyframes(`vn-glow-dot`·`vn-ring`) 밖에서 쓰지 않는다. 검사기 자체 테스트가 새 규칙의 위반 예시를 잡는다 |
| AC-A9 | `frontend/CLAUDE.md` "금지 목록"·"v2" 문단과 UV-1·WP-12a의 반경·그림자·움직임 규칙이 | 이 PR에서 | 물음길 규칙(5.4절)으로 바뀐다. 기존 UV-1 소스 검사(형광펜 위 `text-on-highlight`, 색 리터럴 금지, 코드 줄 `bg-highlight-line`)는 그대로 통과한다 |

### NU-1b 연출 공통 부품

| ID | Given | When | Then |
|---|---|---|---|
| AC-B1 | `/dev/components`를 열면 | | 새 부품 6개(QLogo·QPath·QCodeMap3D·EvidenceLine·RedPen·TextHighlighter)의 예시가 라이트·다크로 보이고 "다시 보기" 버튼으로 연출을 다시 튼다. 콘솔 에러가 없다 |
| AC-B2 | `useInView(target)`가 | 요소가 화면에 들어오고 나가면 | `inView`가 true/false로 바뀐다. 언마운트하면 관찰을 끊는다. `IntersectionObserver`가 없는 환경(jsdom)은 true다 |
| AC-B3 | `usePointerTilt(target)`가 | 마우스(`pointer: fine`)를 움직이면 | 요소 중심 기준 회전이 ±6° 안으로 제한된다. 터치(`pointer: coarse`)나 동작 줄이기면 0°로 고정된다 |
| AC-B4 | `QLogo`가 | `size` 16·24·32·64로 그려지면 | SVG 한 획(`currentColor`, 기본 `text-evidence`)과 떼어 둔 끝점이 그려진다. 획 굵기는 높이의 1/10이고, 32px 이하는 1/7.5, 16px은 1/6.7이다. 그라데이션·그림자·윤곽선이 없다. 장식이면 `aria-hidden`, 단독이면 `role="img"` + `aria-label="왜이코드"`다 |
| AC-B5 | `QPath`(props `d`·`drawMs`·`glow`)가 | 화면에 들어오면 | 선이 `stroke-dashoffset`으로 `drawMs`(기본 1200ms) 동안 한 번 그려지고, `glow`면 그 뒤 빛 점 하나가 `offset-path`로 길을 따라 반복한다. 화면 밖이면 빛 점이 멈춘다(`animation-play-state: paused`). 동작 줄이기면 선이 다 그려진 채로 보이고 빛 점이 없다 |
| AC-B6 | `QCodeMap3D`(props `layers: [{ name, files[] }]`, `current: { layer, file }`)가 | 그려지면 | 층 판이 CSS 3D(`rotateX(60deg) rotateZ(-38deg)`)로 쌓이고, `current` 타일이 떠오르고 요청 점이 그 층으로 0.5초에 옮겨 간다. 판 전체는 `aria-hidden`이고, 읽기용 글은 부모가 따로 둔다. 동작 줄이기면 점이 바로 그 층에 있고 타일은 색만 바뀐다 |
| AC-B7 | `EvidenceLine`(props `from`·`to` 요소, `container`)이 | `from`이 바뀌면 | `from` 오른쪽 끝에서 `to` 범위 가운데까지 모서리가 둥근 꺾인 선(SVG)을 0.42초에 그리고, 빛 점을 한 번 흘린 뒤 `done`을 낸다. 컨테이너 스크롤·크기가 바뀌면 다시 잰다(`ResizeObserver`·scroll). 동작 줄이기면 선이 바로 보이고 `done`을 같은 틱에 낸다 |
| AC-B8 | `RedPen`(variant `circle`·`strike`·`underline`·`slash`)이 | `play`가 true가 되면 | `text-pen`(정답 쓰임이면 `text-ok`) 획이 0.3~0.6초에 그려진다. 표시는 늘 `○`·`／` 글자나 `aria-label`과 함께 써서 색만으로 구분하지 않는다. 동작 줄이기면 끝 상태다 |
| AC-B9 | `TextHighlighter`가 | 감싼 글을 보이면 | 기존 `hl-sweep`(형광펜 바탕 + `text-on-highlight`)를 `delay` prop만큼 늦춰 칠한다. 동작 줄이기면 칠해진 채로 보인다 |

### NU-1c 앱 셸

| ID | Given | When | Then |
|---|---|---|---|
| AC-C1 | 로그인한 화면의 헤더가 | 보이면 | `QLogo` 24px + 워드마크 "왜이코드"(18px·900) + "WayCode"(13px)가 한 묶음이고 `/dashboard` 링크다. 1280 스크린샷에서 로고가 "?"→길로 읽힌다(1.1절 5). `public/favicon.ico`(32·16)와 `favicon.svg`가 새 로고다 |
| AC-C2 | 1024 이상에서 옆 메뉴가 | 보이면 | `NAV_GROUPS`의 3묶음(내 코드·오늘 할 학습·함께) 이름·순서·경로가 지금과 같다. 지금 위치는 왼쪽 `evidence` 막대 + 굵은 글자 + `aria-current="page"`다. 폭은 224px이고, 접기 버튼(`aria-expanded`)을 누르면 64px 아이콘 레일이 된다(이름은 `aria-label`·툴팁). 펼침 여부는 `localStorage` `vibenote.sidebar`에 남는다. 저장값이 없으면 `/analyses/:id`에서만 접힌 채로 연다 |
| AC-C3 | 640 미만에서 | 화면을 열면 | 하단 탭 5칸(`bottomTabs.js` 그대로)이 보이고, 지금 탭은 위쪽 `evidence` 막대 + `aria-current`다. 터치 목표는 44px 이상이다 |
| AC-C4 | 테마 토글·`useTheme`·`index.html` 인라인 스크립트가 | | 모양만 바뀌고 동작·저장 키·스크립트 내용은 그대로라 배포 CSP 해시가 바뀌지 않는다 (`scripts/test/deploy.test.mjs` 통과) |
| AC-C5 | 관리자 레이아웃(`AdminLayout.vue`)이 | 보이면 | 같은 셸 규칙(옆 메뉴 지금 위치 막대, 토큰)을 쓰고 `meta.adminNav` 메뉴는 그대로다 |

### NU-1d 랜딩 `/`

| ID | Given | When | Then |
|---|---|---|---|
| AC-D1 | 비로그인으로 `/`를 열면 | | 새 `LandingHeroStage`가 "?" 한 획을 그린 뒤 꼬리가 길이 되어 층 4장(필터·설정, 컨트롤러, 서비스, 저장소·DB)을 관통해 끝점에 닿는다(2.4초 한 번). 그 뒤에는 빛 점만 반복한다. 층의 파일 이름은 DS-09(demo 분할) 시연 저장소 studymate의 실제 파일이다. 포인터를 움직이면 지도가 ±6° 기운다 |
| AC-D2 | 투어 절이 | 히어로 아래로 옮겨진 뒤 | `role=region` 이름 "샘플 코드 지도 둘러보기", `data-tour-step` 1~3, `data-tour-state` playing·paused가 지금과 같다. 불러오자마자 1단계 playing이고 3.1초 뒤 2단계다. 스크롤 진행값은 CSS 변수 `--p` 하나로만 전하고, 전역 keydown 듣기는 없다. 수준 탭과 개념 요약은 같은 패널에 있다 |
| AC-D3 | 1366×768과 390×844에서 | `/`를 열면 | 1366×768은 히어로 제목과 `data-action=hero-signup` 버튼이 스크롤 없이 보인다. 390은 가로 스크롤이 없다 |
| AC-D4 | 지금 랜딩의 선택자(`data-action` hero-signup·show-sample·tour-toggle·topbar-signup·closing-signup, `data-map-node`·`data-station`·`data-line`·`data-role=tour-path|tour-note|hero-*`)와 기존 절(Steps·Sample·SupportedStacks·PopularConcepts·Quiz·Footer)이 | 새 모양에서 | 모두 남아 있다 (기존 랜딩 테스트 통과) |
| AC-D5 | 동작 줄이기면 | `/`를 열면 | 길이 다 그려진 끝 상태이고, 기울기·빛 점이 없고, 투어는 펴진 상태다 |

### NU-1e 분석 결과·홈·분석 화면

| ID | Given | When | Then |
|---|---|---|---|
| AC-E1 | 분석 상세가 | 열리면 | 머리 2단(저장소·상태 배지 / 수준 전환), 다음 할 일 카드, 위에 붙는 탭 바가 있다. 탭 9개 이름·순서가 같다. `LevelSwitcher`는 3칸 분할 버튼(`button[data-level=BEGINNER|JUNIOR|SENIOR][aria-pressed]`)이고, 바뀐 쪽으로 표시 막대가 0.35초 밀려 가며, 아래에 설명 한 줄이 있다 |
| AC-E2 | 파일 탭에서 파일을 고르면 | | 새 `CodeEvidenceList`가 "코드 줄로 확인한 설명" 목록을 보인다. 항목은 기존 개념 위치와 흐름 단계(`fileId`·`startLine`·`endLine`·`grade`) 중 지금 파일의 것만 모은 것이다(새 API 없음, 문장별 근거 없음). 등급은 `■ 코드로 확인`(CODE)·`□ AI 해석`(AI)으로 모양과 실선·점선 테두리로도 갈린다 |
| AC-E3 | 근거 항목에 포인터·포커스를 두거나 누르면 | | `EvidenceLine`이 코드 범위까지 선을 그리고, 0.42초 뒤 그 줄들에 형광펜이 칠해진다(`[data-section=file-detail] [data-highlighted=true]`). 코드 상자를 스크롤하면 선이 따라간다. "이 줄에 대해 묻기"는 기존 묻기 탭에 `attach {fileId, startLine, endLine}`을 넘긴다. 모바일(640 미만)은 요약 → 근거 목록 → 코드 → 왜·오해 순이다 |
| AC-E4 | 실행 흐름 탭에서 흐름 재생을 열면 | | 새 `LayerStack`이 `utils/layers` 라벨의 판 4장을 3D로 쌓는다. 칩·"이전 단계"·"다음 단계"·←→·자동 재생(4초)이 같은 `stepNo`를 바꾸고, 판이 아니라 옆 평면 단계 목록이 읽기를 맡는다(판은 `aria-hidden`). 동작 줄이기면 자동 재생 버튼이 숨는다. `button[data-step-chip][aria-current=step]`·`[data-replay-progress]` "n / N"·`section[data-replay]`가 같다 |
| AC-E5 | 대시보드를 열면 | | 오늘 할 일 길(`TodayPanel` 4칸)이 들어올 때 그려지고 빛 점이 한 번 지나간다. `section[data-section=today-panel]`과 `data-action=start-today|start-review|next-concept|wrong-notes`가 같다. 달력은 그림(`aria-hidden`) + 문장 요약이다 |
| AC-E6 | 내 분석·분석 요청·분석 진행·공유·샘플 화면이 | 열리면 | Q-Home-Analyze 보드 모양이다: 내 분석 진행 중 막대 위 빛 흐름(`role=progressbar`), 분석 요청 선택 카드형 라디오 + 오른쪽 "요청 전에 확인", 진행 7단계 길(`[data-section=progress-steps] li[data-step][data-state]`)과 개요 판 내려앉기, 공유 여는 중 "?"→길, 샘플 미니 코드 지도. 장면 2 선택자(`input[name=file][type=file]`·`input[name=consent]`·버튼 "분석 요청"·`[data-message=done]`)가 같다 |

### NU-1f 학습 (개념·복습·오답·퀴즈)

| ID | Given | When | Then |
|---|---|---|---|
| AC-F1 | 개념 목록·상세가 | 열리면 | 목록은 범위 탭·필터 한 줄·학습 상태 칩, 카드 왼쪽 길 막대(포인터·포커스 때 끝까지 자람)다. 상세는 본문 2열(왼쪽 학습, 오른쪽 복습·등장 위치·관련)이고, `ConceptFlowLine`(선수 → 지금 → 다음)이 들어올 때 그려진다. 등장 위치는 `ConceptLocation.grade`의 ■/□다 |
| AC-F2 | 오늘 복습에서 | "답 보기"(Space)를 누르면 | 카드가 3D로 뒤집힌다(동작 줄이기면 바로 바뀐다). 보이지 않는 면은 `aria-hidden`이고, 평가 버튼은 카드 밖에 있다. Space·1~4는 화면 루트에서만 듣고, 입력·버튼에 포커스가 있으면 무시한다. 오른쪽 "오늘 복습 순서"는 이미 받은 오늘 목록이다 |
| AC-F3 | 복습 계획·오답 노트가 | 열리면 | 복습 계획 항목을 체크하면 ○가 그려지고 줄이 그어진다. 오답 노트는 들어올 때 내 답에 빨간 줄, 정답에 ○ 고리가 그려진다(`RedPen`) |
| AC-F4 | 퀴즈에서 | 답을 고르고 제출하면 | 문항마다 ○(맞음)·／(틀림) 빨간 펜과 내 답 줄긋기가 그려지고, "정답·오답·내 답" 글자가 함께 있다. 장면 4 선택자(`li[data-question]`·`label[data-choice]`·`[data-action=submit]`·`[data-message=score]`·`[data-part=explanation]`·`[data-e2e=grade-mark]`)가 같다 |
| AC-F5 | 장면 4의 개념·복습 선택자가 | | 같다: `a[data-concept-id] [data-field=name]`, 상세 `h1`=카드 이름, `[data-review-due]`·`[data-review-planned]`·`[data-action=add-review-plan|change-plan-date|save-plan-date]`·`input[data-role=plan-date]`·`[data-message=review-plan-added]`, `role=group[aria-label="복습 평가"] button[data-grade=AGAIN|HARD|GOOD|EASY]`(버튼 글자에 다음 날짜) |

### NU-1g 면접·프로젝트·팀

> AC-G는 공통 기준에 쓰므로 이 묶음은 AC-T(Team)로 적는다.

| ID | Given | When | Then |
|---|---|---|---|
| AC-T1 | 면접 준비·프로젝트 상세가 | 열리면 | 면접 준비 카드는 포인터·포커스 때 작은 코드 층(`QCodeMap3D`, 질문 `evidence[].path` 폴더로 층을 고름)이 펼쳐진다. 프로젝트 상세는 버전 길이 그려진다 |
| AC-T2 | 프로젝트 면접에서 피드백을 받으면 | | 빨간 펜 채점을 그린다: 짚은 점 ○, 빠진 점 ／ (`points.covered`), 틀린 말 긋기(`conceptErrors.quote`), 등급 밑줄(`grade`). "채점 다시 보기" 버튼이 있다. 근거는 `■ 코드로 확인 / □ AI 해석`이다 |
| AC-T3 | 자소서 탭(장면 5)이 | | 선택자가 같다: `a[data-project-id]` → `/projects/:id/interview?tab=cover-letter`, `textarea#cover-letter-text`, `[data-input=consent]`, `[data-action=submit]` "확인하기", `[data-state=done]`, `ol[aria-label="자소서 문장"] > li[data-sentence] [data-kind]`, `[data-section=questions] [data-question]`. 라벨은 ■ 확인됨 · ◧ 일부 · □ 못 찾음 · – 코드로 확인 불가이고, 문장별 근거는 기존 `evidence`만 쓴다 |
| AC-T4 | 팀 현황(장면 6)이 | 열리면 | `OwnershipMap`이 이미 받는 폴더·담당자 데이터를 층(레이어 라벨)에 놓는 3D 담당 지도가 되고, 폴더를 누르면 떠오른다(표시만). 읽기는 옆 평면 목록이 맡는다. `a[data-team-card]` "스터디메이트", `[data-action=open-status]`, `h1` "팀 현황", `section[data-section=ownership-map]`, `[data-member-row] [data-role=me]`가 같다 |
| AC-T5 | 팀 프로젝트·팀 분석·나머지 목록·폼 화면(프로젝트·내 팀·팀 상세·공개 분석·피치·자소서 입력)이 | 열리면 | 팀 프로젝트 이해도 막대에 빛, 팀 분석 팀 목표 길만 연출하고, 목록·폼은 조용히 새 토큰·모양만 쓴다. 보드 "그 밖에" 선택자(`[data-question]`·`[data-section=evidence|answer|points|errors|advice|feedback-actions]`·`[data-point][data-covered]`·`[data-version-id]`·`[data-folder] [data-role=owner]`·`[data-module] [data-role=weakest]`·`[data-message=copied]` 등)가 같다 |

### NU-1h 함께·계정·설정·관리자·모바일

| ID | Given | When | Then |
|---|---|---|---|
| AC-H1 | 함께 화면 10곳(챌린지·상세·커뮤니티·글쓰기·글 상세·피드·사람·프로필·팔로우·알림)이 | 열리면 | Q-Social 보드 모양이다. 연출은 화면마다 하나(챌린지 카드 진행 막대 빛, 상세 진행 길, 글 상세 알림 댓글 형광펜, 피드 시간 줄, 사람 팔로우 체크, 프로필 통계 3칸 잇기, 알림 모두 읽음 빛 쓸기)이고, 글 목록·글쓰기·팔로우 목록은 조용하다. 문구는 리드 한 줄과 "n번 남았어요"(목표−진행)만 새로 쓰고, 나머지는 앱 상수 그대로다. 보드 선택자가 같다 |
| AC-H2 | 로그인·가입·이용 안내·라이선스·도움말·404가 | 열리면 | 셸 없는 2단(로그인·가입)과 Q-Account 모양이다. 로그인은 `getByLabel('이메일')`·`getByLabel('비밀번호')`·버튼 이름 정확히 "로그인"이 같고 비밀번호 보기 버튼이 없다. 연출은 화면마다 하나(로그인 "?"→길, 가입 지금 칸을 따라가는 길, 이용 안내 4절 빛 흐름, 라이선스 카드 만드는 길, 도움말 펼친 답 선, 404 끊긴 길)다 |
| AC-H3 | 설정·관리자 화면이 | 열리면 | Q-Settings-Admin 모양이다. 신고 3종(`/admin/explanation-reports`·`quiz-reports`·`community-reports`)은 세 뷰가 같은 탭 머리(RouterLink)를 공유하고, 관리 메뉴 지금 항목도 함께 바뀐다. 개념 카드 기본 탭은 "검수 대기"(`DEFAULT_TAB = DRAFT`)다. 대화상자는 Esc로 닫히고 누른 버튼으로 초점이 돌아간다. 보드 선택자(`data-form`·`data-field`·`data-action`…, 알림 스위치 `role=switch`)가 같다 |
| AC-H4 | 390×844에서 | 대시보드·파일 탭·오늘 복습·퀴즈·면접 질문을 열면 | Q-Mobile 보드 모양이고 가로 스크롤이 없다. 연출은 화면마다 하나(진행 선 1.5초, 근거 빛 선, 다음 날짜 빛 흐름, 빨간 펜 채점, 근거 층 3D)다 |

### 공통 (화면 PR NU-1c~NU-1h 모두)

| ID | Given | When | Then |
|---|---|---|---|
| AC-G1 | 각 PR을 머지하기 전 | `node scripts/demo.mjs --ci`(BE `local,demo`)를 돌리면 | 6장면이 모두 통과한다. demo.mjs는 시연과 같은 `reducedMotion: 'no-preference'`로 돌므로, 연출이 선택자 클릭을 가리거나 늦추지 않는다 |
| AC-G2 | 바뀐 화면을 | ui-verifier로 라이트·다크 × 1280·390에서 열면 | 콘솔 에러·실패한 요청·가로 스크롤이 없다. 다크에서 흰 바탕 덩어리나 읽을 수 없는 글자가 없다. 시안 보드와 나란히 본 스크린샷을 PR에 붙인다 (`node scripts/pr-screens.mjs`) |
| AC-G3 | 연출이 있는 부품·화면이 | 동작 줄이기(`prefers-reduced-motion: reduce`)면 | 끝 상태로 바로 보인다 (부품마다 `matchMedia` 모의로 단위 테스트) |
| AC-G4 | 각 PR의 diff가 | | `backend/`·`frontend/src/api/`·`docs/api/openapi.json`을 바꾸지 않는다 (새 API 없음) |
| AC-G5 | 연출이 | 화면마다 | 대표 연출은 하나이고 "들어올 때 한 번" 또는 "누를 때"만 돈다. 반복은 빛 점 하나뿐이며, 화면 밖에서는 멈춘다 (리뷰와 AC-A8 검사) |

## 3. API 계약

없음 (FE만). `docs/api/openapi.json`을 바꾸지 않는다 (AC-G4).

## 4. DB 변경

없음.

## 5. 프론트엔드

### 5.1 글꼴 패키지 (NU-1a)

| 바꾸기 전 | 바꾼 뒤 (모두 SIL OFL 1.1) | 굵기 |
|---|---|---|
| `@fontsource/ibm-plex-sans-kr` | `@fontsource/noto-sans-kr` | 400·500·700·800·900 |
| (없음) | `@fontsource/space-grotesk` | 500·700 |
| `@fontsource/ibm-plex-mono` | `@fontsource/jetbrains-mono` | 400·700 |

- 굵기별 CSS를 import한다. 한글은 unicode-range 조각이라 화면에 나온 글자의 조각만 받는다
- 레인에서는 `npm install`을 하지 않는다 (CLAUDE.md 동시 세션 규칙). 패키지 교체는 메인 작업 트리의 NU-1a에서만 한다

### 5.2 팔레트 (`src/assets/main.css`. 이 표와 main.css가 정본)

> **12-23 UX-17이 이 표의 값을 바꿨다.** 지금 값은 `docs/specs/UX-17-way-ui.md`와 `src/assets/main.css`가 정본이다. 아래 표는 NU-1 때의 기록이다 (토큰 이름은 그대로 쓴다). 5.3절의 반경·그림자와 5.4절의 "형광펜은 지금과 근거 줄에만"도 UX-17 값을 따른다.

| 토큰 (기존 이름 / 새 이름) | 라이트 | 다크 | 쓰임 |
|---|---|---|---|
| `bg` | #FBFAF7 | #0D0F14 | 바탕 |
| `surface` · `surface-raised` | #FFFFFF | #161922 | 카드·패널 |
| `code-bg` / `surface-2` | #F3F1EC | #1E2230 | 코드 바탕, 눌린 탭, 스켈레톤 |
| `text` (ink) · `code-text` | #14161B | #EEF0F5 | 본문 |
| `text-muted` | #5A5F6B | #A3A9B8 | 보조 글 |
| `border` (line) | #E4E2DC | #2A2F3D | 구분선. 글자 금지 |
| 새 `border-input` | #E4E2DC | #353B4D | 입력 테두리 |
| `primary` · `accent` / `evidence` (path) | #2347FF | #8FA2FF | 근거 링크, 길 선, 주 버튼 |
| 새 `primary-pressed` | #1A36D6 | #A9B8FF | 주 버튼 눌림 |
| `primary-soft` | #E9EDFF (evidence 10%를 surface에 섞음) | #25293D (12%) | 선택된 행 바탕 |
| 새 `path-glow` | #6E8BFF | #B7C4FF | 선 위를 흐르는 빛. 장식만, 글자 금지 |
| `highlight` (mark) · `on-highlight` | #FCF1BC · #14161B (UX-1 12-18, 전 #FFE14D) | #34311D · #FFE98A (UX-1 12-18, 전 #FFE14D · #14161B) | 형광펜 바탕과 그 위 글자. UX-1(AU-1 AC51)에서 꽉 찬 노랑이 튀어 연하게 바꿈 |
| `highlight-line` | #FFE14D | 노랑 22% 투명 | 코드 줄 강조 (UV-1 AC7 유지, UX-1에서도 그대로) |
| `danger` / `pen` | #C0262D | #FF8A80 | 첨삭·오답·오류 |
| `success` / `ok` | #157A4A | #5FD39A | 정답·완료 (모양 ○ 함께) |
| `on-solid` | #FFFFFF | #0D0F14 | primary·danger 위 글자 |
| `success-soft` | #E4F3EA | #132A20 | 상태 알림 (success 글자 4.68·8.17:1) |
| `warning` · `warning-soft` | #8F5300 · #FCF0D9 | #F2B65C · #2F2513 | 상태 알림 (5.46·8.33:1) |
| `info` · `info-soft` | #1D5F8A · #E2EEF7 | #8CC4EA · #14263A | 상태 알림 (5.83·8.19:1) |
| `danger-soft` | #FCE7E5 | #3B1B1D | 상태 알림 (danger 글자 4.98·6.76:1) |

- "NU-1a에서 정함"이던 값(primary-soft·상태 색)은 NU-1a에서 AC-A3 대비 검사를 통과하는 값으로 정해 위 표에 적었다 (괄호는 라이트·다크 대비)
- 그림자는 라이트만 쓴다 (`shadow-1` `0 10px 30px -8px` 잉크 12% → 12-21 UX-9부터 `0 1px 2px` 잉크 5% + `0 6px 20px -8px` 잉크 12%, `shadow-2` `0 18px 48px -12px` 잉크 18%). 다크는 `shadow-1` 없음, `shadow-2`는 테두리(`0 0 0 1px border-input`)로 층을 나눈다

### 5.3 글자·간격·움직임 (NU-1a)

- 글자: 5.2와 같은 이유로 이름은 유지한다. `xs` 13/1.5, `sm` 15/1.55, `base` 17/1.65, `lg` 20/1.4, `xl` 28/1.3(섹션 제목, 800), 새 `2xl` 40/1.25(화면 제목, 800), `hero` 48 → 640 이상 80 (/1.08, 900, 자간 −0.03em). 제목 자간은 −0.02em이다. 본문 한 줄은 70자 안팎(`max-w-[70ch]`)
- 숫자·영문 강조는 `font-num`(Space Grotesk 700, `tabular-nums`)
- 간격은 4의 배수(Tailwind 기본). 부품 안 8–16, 카드 안 20–24, 절 사이 64
- 움직임 토큰: `--vn-ease: cubic-bezier(.16,1,.3,1)`, `--vn-dur-enter: 1.2s`(들어올 때 1.2–2.4초), `--vn-dur-ui: 0.35s`(상호작용 0.3–0.6초), `--vn-dur-draw: 0.42s`(근거선)
- 기존 `hl-sweep`·`motion-rail-*`는 유지한다

### 5.4 금지 목록 개정 (NU-1a, `frontend/CLAUDE.md`)

- **그대로 막는 것** 🤖: 스피너·깜빡이·맥박, 그라데이션 글자, `drop-shadow` 발광, hover 들어 올림, 반짝이 아이콘, `gsap`, 색 리터럴, 형광펜 위 `text-text`
- **새로 막는 것** 🤖: `infinite` 반복은 빛 점 keyframes(`vn-glow-dot`·`vn-ring`) 밖에서 쓰지 않는다
- **리뷰로 보는 것**: 화면마다 대표 연출 하나, "들어올 때 한 번"·"누를 때"만 돌 것, 읽는 동안 조용할 것, 구역마다 떠오르는 등장·패럴랙스·숫자 카운터·폭죽을 쓰지 않을 것(랜딩 스크롤 펴짐 `--p` 하나는 예외), 형광펜은 "지금"과 근거 줄에만, 상태는 모양·글자로 (■□ ○／ ◐)
- **허용으로 바뀌는 것**: CSS 3D transform(층 판·카드 뒤집기), 포인터 기울기 ±6°(`usePointerTilt`), 빛 점 하나 반복, 반경 10·14, 라이트 그림자 한 단계, 카드 2·3열(시안 보드가 정한 곳). 이전 규칙의 "같은 반경 카드 반복 → RowList"는 시안 보드를 따르는 것으로 바꾼다

### 5.5 새 파일

| 파일 | PR |
|---|---|
| `src/composables/useInView.js`, `usePointerTilt.js` (`useReducedMotion.js`는 기존 것을 쓴다) | NU-1b |
| `src/components/motion/QLogo.vue`·`QPath.vue`·`QCodeMap3D.vue`·`EvidenceLine.vue`·`RedPen.vue`·`TextHighlighter.vue` (이름은 eslint `vue/multi-word-component-names` 때문에 두 단어, NU-1b) | NU-1b |
| `public/favicon.svg`, `public/favicon.ico` 교체 | NU-1c |
| `src/views/landing/LandingHeroStage.vue` | NU-1d |
| `src/components/analysis/CodeEvidenceList.vue`·`EvidenceLink.vue`, `src/components/replay/LayerStack.vue` | NU-1e |
| 신고 3종 공유 탭 머리 `src/components/admin/ReportTabs.vue` | NU-1h |

### 5.6 바뀌는 화면 (보드 구현 메모 요약, 선택자는 2절 AC)

| PR | 파일 |
|---|---|
| NU-1c | `layouts/AppShell.vue`, `components/shell/AppHeader·AppSidebar·AppBottomTabs·ThemeToggle.vue`, `layouts/AdminLayout.vue` |
| NU-1d | `views/landing/LandingHero·LandingHeroTour·LandingSteps·LandingTopBar·LandingFooter.vue` (+ 나머지 절 토큰) |
| NU-1e | `AnalysisDetailView`, `LevelSwitcher`, `AnalysisNextAction`, `AnalysisFilesTab`, `CodeViewer`(형광펜 0.42초 지연), `FlowReplay`, `DashboardView`, `TodayPanel`, `AnalysisListView`, `AnalysisRequestView`, `AnalysisProgressSteps`, `SharedLinkView`, `SampleListView` |
| NU-1f | `ConceptListView`, `ConceptCard`, `ConceptDetailView`, `ConceptFlowLine`, `ConceptLevelTabs`, `ReviewPlanAddButton`, `GradeButtons`, `TodayReviewView`, `ReviewPlanView`·`ReviewPlanItem`, `WrongNoteView`·`WrongNoteItem`, `QuizView`·`QuizQuestion` |
| NU-1g | `InterviewHomeView`, `ProjectListView`, `ProjectDetailView`·`ProjectVersionList`·`LatestCommitBadge`, `ProjectInterviewView`·`InterviewTab`·`InterviewQuestionCard`·`EvidenceLinks`·`InterviewAnswerBox`·`InterviewFeedback`, `PitchTab`·`PitchScriptCard`·`TechChoiceList`, `CoverLetter*`, `TeamListView`·`TeamCard`·`TeamForm`, `TeamDetailView`, `TeamStatusView`·`TeamStatusSummary`·`TeamMemberStatusList`·`OwnershipMap`, `TeamProjectView`·`ModuleUnderstandingBars`·`TeamProjectMembersTable`·`NcsUnderstandingBars`·`TeamJobDistribution`, `TeamUnderstandingView`·`TeamChallengeProgress`·`MemberUnderstandingTable`, `ShowcaseView`·`PublicAnalysisRow` |
| NU-1h | 챌린지·커뮤니티·피드·사람·프로필·팔로우·알림 뷰와 부품(Q-Social 메모), `LoginView`·`SignupView`·`TermsView`·`LicensesView`·`HelpView`·`NotFoundView`·`FormField`·`PasswordInput`·`BaseDisclosure`, `MySettingsView`·`components/settings/*`·`DesiredJobForm`, `views/admin/*`·`components/concept/admin/*`·`components/challenge/admin/*`, 모바일 5화면 확인 |

## 6. LLM

해당 없음.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC-A1~A6, A9 | `src/assets/__tests__/tokens.spec.js`, `src/__tests__/fonts.spec.js` (기대값 교체 + 새 토큰·별칭·대비·텍스트 금지 검사) | Vitest 소스 검사 |
| AC-A7 | `src/content/__tests__/ossLicenses.spec.js` (없으면 추가) | Vitest |
| AC-A8 | `src/__tests__/uiBans.spec.js` (infinite 허용 목록 규칙 + 검사기 예시) | Vitest |
| AC-B2·B3 | `src/composables/__tests__/useInView.spec.js`, `usePointerTilt.spec.js` | Vitest |
| AC-B4~B9 | `src/components/motion/__tests__/*.spec.js` (props → SVG·style, 동작 줄이기 끝 상태, `done` 이벤트) | Vitest |
| AC-B1, C1, D3, G2 | ui-verifier (`node scripts/ui-check.mjs`) 스크린샷 + 브라우저 MCP로 보드와 비교 | 화면 |
| AC-C2·C3·C5 | `src/components/shell/__tests__/*.spec.js` (묶음·순서·`aria-current`·접기 저장) | Vitest |
| AC-C4 | `node --test scripts/test/deploy.test.mjs` | 하네스 |
| AC-D1·D2·D4·D5 | `src/views/landing/__tests__/*.spec.js` (기존 선택자 유지 + 새 히어로 단계) | Vitest |
| AC-E1~E6 | `views/__tests__/AnalysisDetailView.spec.js`, `components/analysis/__tests__/CodeEvidenceList.spec.js`(파일별 거르기·등급 모양), `LayerStack.spec.js`(stepNo 공유) 등 기존 spec 확장 | Vitest |
| AC-F1~F5 | 개념·복습·오답·퀴즈 기존 spec 확장 (`TodayReviewView` 키보드 루트 듣기·뒤집기 aria) | Vitest |
| AC-T1~T5 | 면접·팀 기존 spec 확장 (`OwnershipMap` 평면 목록 유지, `InterviewFeedback` 빨간 펜 표시) | Vitest |
| AC-H1~H4 | 함께·계정·설정·관리자 기존 spec 확장 (`ReportTabs` 3라우트 링크) | Vitest |
| AC-G1 | `node scripts/demo.mjs --ci` (PR마다) | E2E |
| AC-G3 | 부품·화면 spec에서 `matchMedia` 모의 | Vitest |
| AC-G4 | reviewer·contract-checker (diff에 BE·api·openapi 없음) | 리뷰 |

## 8. 범위 밖

- 새 기능·새 API·BE 변경, 문구 다시 쓰기(보드가 새로 쓴 몇 줄 말고)
- WebGL·Three.js·애니메이션 라이브러리 추가 (CSS 3D + SVG + 가벼운 JS만)
- 시안에 없는 화면의 새 배치. 보드에 없는 화면은 토큰·셸만 적용된 채로 둔다
- 스크린샷 재촬영과 산출물 06 화면 설계서 교체는 ST-1(12/19)에서 한다
- 이전 캔버스(v3~v8) 모양

## 9. 결정 필요

- (없음. 구현 계획 6절의 7개는 1.1절 기본값으로 정했다. 구현 중 생기면 여기에 적는다)
- 12-15 NU-1g **(12-16 사람 승인, 결정로그)**: AC-T1 면접 준비 홈(`InterviewHomeView`)은 프로젝트 목록만 받고 질문·근거 경로를 받지 않는다. 카드마다 질문을 더 부르면 새 요청이 늘어서(1.1절 2 "이미 받은 데이터만") AC-T1 글("`QCodeMap3D`, 질문 `evidence[].path` 폴더로 층을 고름")과 달리 보드 모양대로 장식 층 4장이 포인터·포커스 때 벌어지는 것으로 했다(맨 위 판 길 색, 질문 데이터 없음). 근거 경로로 층을 고르는 3D는 팀 담당 지도(AC-T4)가 같은 `QCodeMap3D`로 맡는다. 12-16 이대로 승인(PR #526)
- 12-15 NU-1g: 자소서 "일부" 기호는 AC-T3대로 `EvidenceMark` partial을 ◩→◧로 바꿨다(공통 부품, `frontend/CLAUDE.md`·화면 설계서 같이). AC-T2 근거 칩의 `■ 코드로 확인`은 면접 질문 카드에만 붙인다(`EvidenceLinks` `mark`). 면접 근거는 늘 파일·줄 범위가 있는 코드 근거라 □는 나오지 않는다
- 12-16 NU-1g **(사람 승인, 결정로그)**: AC-T5 팀 프로젝트의 빛은 모듈 이해도 막대에만 둔다(화면마다 대표 연출 하나, 5.4절). 같은 화면의 NCS 능력단위 막대는 조용히 둔다
- 12-15 NU-1c: 1.1절 5 확인 결과, 헤더 24px·파비콘 16·32px 모두 로고가 "2."에 가깝게 읽힌다. 1.1절대로 모양은 두고 굵기만 QLogo 작은 크기 규칙을 따랐다(끝점 앞 틈 포함). 모양을 바꿀지는 사람이 정한다 (PR #521) → **12-16 결정: 1.1절 5대로 모양은 유지한다** (사용자가 추천안 승인)
- 12-16 NU-1h: 시안 보드가 포인터·포커스를 계기로 정한 연출 두 곳은 보드를 따랐다 — 챌린지 카드 진행 막대 빛(카드마다 처음 한 번만), 관리자 홈 카드 아래 길(포인터가 머무는 동안 그려지고 떠나면 돌아감, 반복 없음). 로그인·가입은 Q-Account대로 셸 없는 2단(`meta.layout: 'bare'`)이 되어 비회원 헤더가 없다.  → **12-16 결정: 지금대로 둔다** (포인터 연출 두 곳·셸 없는 로그인·가입·보드에서 옮긴 문구 모두. 사용자가 추천안 승인). 같은 승인으로 챌린지 "방금 달성!"의 튀기(RewardPop)·형광펜 배지를 초록 펜 동그라미(RedPen ok, 들어올 때 한 번)로 바꿨다(`ChallengeProgressNotice`)
- 12-16 NU-1d: 샘플 투어(#sample)는 AC-D2·시연 장면 1대로 3.1초마다 저절로 다음 파일로 넘어가며, 화면 밖에서도 멈추지 않는다. AC-G5 "화면 밖에서는 멈춘다"는 빛 점에만 적용하고 투어 자동 넘김은 예외로 두었다(기존 LP-1 동작 유지, 시연 장면 1이 페이지 로드 직후 재생을 기다림). 화면 밖에서 멈추게 할지는 사람이 정한다 → **12-16 결정: 지금대로 둔다** (시연 장면 1 때문, 사용자가 추천안 승인)
- 12-16 NU-1f (사용자 승인, 추천안): ① 오늘 복습 평가 버튼은 시안(답을 펼친 뒤에만)과 달리 WP-7 AC10대로 답을 펼치기 전에도 보인다. 다음 날짜를 미리 보고 1~4로 바로 평가하는 기존 흐름을 지킨다 ② `ChallengeProgressNotice`의 튀기(`RewardPop`)는 NU-1h(PR #527)에서 고치고 NU-1f는 손대지 않는다

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다. PR마다 브랜치 `feature/NU-1<x>-slug`, PR 본문 `Roadmap: NU-1<x>`, 김준섭 @멘션.

- [x] NU-1a 토큰·글꼴·금지 목록 (AC-A1~A9)
- [x] NU-1b 연출 부품 (AC-B1~B9)
- [x] NU-1c 앱 셸 (AC-C1~C5, AC-G) — PR #521
- [x] NU-1d 랜딩 (AC-D1~D5, AC-G) — PR #524
- [x] NU-1e 분석 결과·홈·분석 (AC-E1~E6, AC-G) — PR #525
- [x] NU-1f 학습 (AC-F1~F5, AC-G) — PR #528
- [x] NU-1g 면접·프로젝트·팀 (AC-T1~T5, AC-G) — PR #526
- [x] NU-1h 함께·계정·설정·관리자·모바일 (AC-H1~H4, AC-G) — PR #527 (AC-H4 보드 모양은 NU-1e~g 머지 뒤 다시 확인)
- [ ] PR마다 AC별 실패 테스트 작성(red) → 구현(green)
- [ ] PR마다 ui-verifier·demo `--ci`·reviewer
- [ ] 상태 DONE (NU-1h 머지 후)

> **UX-4(12-19)로 바뀜** (AU-1 AC55, 결정로그 12-19): AC-H3 관리 메뉴 판(220px·아이콘)과 관리자 홈 카드(포인터·포커스 때 길)는 뺐다. 관리자 화면은 앱 옆 메뉴 + 관리 탭 줄이고, 신고 3종은 관리 탭 "신고 처리" 하나에 들어가 종류 탭(ReportTabs)만 바뀐다.

> **UX-1 (12-18) 이후 변경**: AC-H1 프로필 학습 통계 3칸을 잇는 길(연출)은 뺐다(AU-1 AC55 "통계 사이 장식 선 제거"). 5.2절 `highlight`·`on-highlight`를 연한 노랑으로 바꿨다(AU-1 AC51, 표에 적음). `RedPen` circle은 손그림 대신 반듯한 둥근 테두리다. 결정로그 12-18.
