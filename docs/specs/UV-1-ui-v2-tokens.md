# UV-1 UI v2 토큰 교체 (종이·잉크·형광펜, IBM Plex, 반경·그림자)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #388) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | UV-1 (로드맵 `UV-1`, PR 본문 `Roadmap: UV-1`) |
| 우선순위 | T1 (12-04 확장 계획, 기획서 7.8절 36) |
| 영역 오너 | B 김준섭 (디자인 공통 F-29. 공통 파일·A 화면 클래스를 바꾸므로 PR에서 @whans1996) |
| 관련 필수 요구사항 | ⑬ (화면·UI) |
| 의존 spec | F-29a (토큰·폰트 구조), AM-1 (A 화면 Tailwind 이전·OS 다크 따르기) |
| 관련 이슈 | #354 (알림 배지 다크 대비) |
| 승인 | 김준섭 2026-12-05 |

> **12-15 NU-1a로 값이 바뀌었다.** 팔레트·글꼴(Noto Sans KR·Space Grotesk·JetBrains Mono)·반경(10·14)·그림자(라이트 한 단계)·글자 크기의 정본은 `docs/specs/NU-1-new-ui-question-path.md` 5.2·5.3절과 `frontend/src/assets/main.css`다. 이 문서의 값 표는 이력이며, 소스 검사(형광펜 위 `text-on-highlight`, 색 리터럴 금지, 코드 줄 `bg-highlight-line`)는 그대로 유지한다.

## 1. 목적

F-29a 토큰(크림 바탕 + 청록 + 코랄)이 2026년의 "AI 기본값" 조합이라 화면이 AI가 만든 것처럼 보인다 (점검 문서 `docs/점검/2026-12-04-확장계획.md` 2부 "UI 개편"). 12-04 #370 합의로 v2(흰 종이·검정 잉크·형광펜 노랑 하나, IBM Plex Sans KR·Mono, 상자 대신 1px 선)를 채택했다.
**토큰 값과 글꼴만 바꿔** Tailwind로 옮긴 모든 화면(AM-1·CD-1a·CD-1b 포함)이 한 번에 v2로 보이게 하고, 12/06 B→A 넘겨주기로 A 화면 WP(WP-4·WP-5·WP-7 등)가 새 토큰으로 만들게 한다.
토큰 **이름**(`bg-primary`·`text-text`·`rounded-md`·`shadow-1` …, 사용처 약 300곳)은 그대로 둔다. 화면 구조 개편(행 목록·선로·배지 모양)은 WP-12다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `it('UV1 AC3 ...')`

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 5.1절 글꼴 패키지로 바꾼 FE가 | `npm run build`·`lint:check`·`test:unit`을 돌리면 | 모두 통과한다. F-29a 테스트(`tokens.spec.js`·`fonts.spec.js`)는 기대값만 이 spec 5.2절 값으로 바꾸고 검사 항목은 줄이지 않는다 |
| AC2 | `main.css` `:root`·`.dark`에 5.2절 팔레트가 정의되어 있고 | 컴포넌트가 기존 토큰 클래스(`bg-primary`·`text-text`·`border-border`·`bg-highlight` …)를 쓰면 | 5.2절 값으로 그려진다. 새 토큰 `on-highlight`가 `@theme inline`에 연결되어 `text-on-highlight`를 쓸 수 있다. 기존 별칭 변수(`--color-primary`·`--color-background`·`--radius` …)도 새 값을 가리킨다 |
| AC3 | 5.2절 표의 글자/바탕 쌍(text·text-muted on bg·surface·primary-soft, on-solid on primary·danger, on-highlight on highlight, 상태 4쌍)이 | 라이트·다크 각각에서 대비를 계산하면 | 모두 WCAG AA 4.5:1 이상이다 (`tokens.spec.js`) |
| AC4 | 반경·그림자 토큰이 | `rounded-sm`·`rounded-md`·`shadow-1`·`shadow-2`로 쓰이면 | 반경은 둘 다 2px(`rounded-full`은 그대로), `shadow-1`은 없음(투명 `0 0 #0000`), `shadow-2`(팝오버·대화상자)는 그림자 대신 1px 잉크 선(`0 0 0 1px`)이다. 별칭 `--radius`도 2px |
| AC5 | 본문·코드 글꼴이 | 네트워크가 끊긴 상태에서 열어도 | IBM Plex Sans KR(400·600·700)·IBM Plex Mono(400·600)가 `dist/assets`에서 로드된다. `--font-sans` 첫 글꼴은 `'IBM Plex Sans KR'`, `--font-mono`는 `'IBM Plex Mono'`. Pretendard·JetBrains Mono import와 패키지는 없다. 외부 CDN 요청이 없다 (`fonts.spec.js` + 빌드 결과 woff2) |
| AC6 | 형광펜 바탕(`bg-highlight`) 위에 글자를 놓는 곳(BaseBadge `highlight` tone, ConceptLevelTabs·AnalysisFilesTab·ChallengeProgressNotice의 강조, 갤러리 `<mark>`, 랜딩 히어로 형광펜)이 | 다크 모드에서 보이면 | 글자가 `text-on-highlight`(#111111)라 노랑 위 검정 글자다 (라이트도 같다). 소스에 `bg-highlight`와 `text-text`가 같은 class 문자열에 함께 있는 곳이 없다 (`tokens.spec.js`가 `src/**/*.vue`를 훑어 확인) |
| AC7 | 코드 줄 형광펜(CodeViewer·ShikiCode의 `bg-highlight`·`replay-sweep`)이 | 다크 모드에서 보이면 | 구문 색 글자가 읽히도록 `--color-highlight-line`(라이트 = highlight, 다크 = 노랑 22% 투명)을 쓴다. 코드 줄 강조 class는 `bg-highlight-line`이다 |
| AC8 | 알림 종 안 읽은 수 배지(`NotificationBell.vue`)가 | 다크 모드에서 보이면 | `bg-danger` 위 글자가 `text-on-solid`라 대비 4.5:1 이상이다 (#354) |
| AC9 | FE 소스(`src/**/*.{vue,js}`, 테스트·`main.css`·`sample.json` 제외)에 | 색 리터럴(`#rrggbb`·`#rgb`·`rgb(`·`rgba(`·`hsl(`·Tailwind `[#…]`)을 찾으면 | 없다. 대화상자 덮개 `bg-black/40`과 `useTheme`·`index.html`의 `color-scheme`처럼 토큰 밖 예외는 테스트의 허용 목록에 이유와 함께 적는다 (`tokens.spec.js`) |
| AC10 | 라이트·다크 × 1280·375에서 | 랜딩(`/`)·대시보드·개념 카드 목록·분석 상세 코드 탭·커뮤니티 글·`/dev/components`를 열면 | 레이아웃이 깨지지 않고, 콘솔 에러·가로 스크롤이 없고, 다크에서 흰 바탕 덩어리나 읽을 수 없는 글자가 없다 (ui-verifier 스크린샷) |

## 3. API 계약

없음 (FE만).

## 4. DB 변경

없음.

## 5. 프론트엔드

### 5.1 글꼴 패키지

| 바꾸기 전 | 바꾼 뒤 | 가져오는 굵기 |
|---|---|---|
| `pretendard` | `@fontsource/ibm-plex-sans-kr` (OFL-1.1) | 400·600·700 (`/400.css`·`/600.css`·`/700.css`) |
| `@fontsource-variable/jetbrains-mono` | `@fontsource/ibm-plex-mono` (OFL-1.1) | 400·600 |

- 둘 다 가변 글꼴이 아니라 굵기별 CSS를 import한다. 한글은 fontsource가 unicode-range로 나눠 둔 조각을 쓰므로 화면에 나온 글자 조각만 받는다
- 루트 `NOTICE`의 Pretendard·JetBrains Mono 두 줄을 IBM Plex Sans KR·IBM Plex Mono(Copyright IBM Corp., OFL-1.1, https://github.com/IBM/plex)로 바꾼다. 화면 `/licenses`(LicensesView)에 글꼴 목록이 있으면 같이 바꾼다

### 5.2 팔레트 (`src/assets/main.css`. 이 표와 main.css가 정본)

v2 원칙: 종이(바탕)·잉크(글자·주 버튼)·형광펜 하나. 다크는 종이와 잉크를 뒤집고, 형광펜 위 글자는 어둡게 유지한다.

| 토큰 | 라이트 | 다크 | 비고 |
|---|---|---|---|
| `bg` (종이) | `#ffffff` | `#111111` | |
| `surface` | `#ffffff` | `#111111` | 상자 대신 선으로 나눈다 |
| `surface-raised` | `#ffffff` | `#1c1c1c` | 팝오버·대화상자 |
| `text` (잉크) | `#111111` | `#f5f5f5` | |
| `text-muted` | `#5c5c5c` | `#a3a3a3` | |
| `border` (1px 선) | `#e5e5e5` | `#2e2e2e` | |
| `primary` | `#111111` | `#f5f5f5` | = 잉크. 주 버튼은 잉크 바탕 |
| `primary-soft` | `#f5f5f5` | `#2a2a2a` | 마우스 올림·선택 바탕. 다크는 `#1f1f1f`이면 팝오버 바탕(`surface-raised` #1c1c1c)과 대비 1.03:1이라 메뉴 키보드 강조가 안 보여 PR 리뷰로 올림 (12-05) |
| `accent` | `#111111` | `#f5f5f5` | = 잉크 (색은 형광펜 하나) |
| `highlight` (형광펜) | `#ffe14d` | `#ffe14d` | |
| `on-highlight` (새 토큰) | `#111111` | `#111111` | 형광펜 위 글자 |
| `highlight-line` (새 토큰) | `#ffe14d` | `rgb(255 225 77 / 0.22)` | 코드 줄 강조 (AC7) |
| `code-bg` / `code-text` | `#f7f7f7` / `#111111` | `#0a0a0a` / `#e5e5e5` | |
| `on-solid` | `#ffffff` | `#111111` | primary·danger 바탕 위 글자 |
| success·warning·info·danger 글자/바탕 | F-29a 값 그대로 | F-29a 값 그대로 | 다크 바탕이 `#111111`로 바뀐 뒤 AC3 대비가 안 나오면 다크 값만 조정하고 이 표를 고친다 |

- 상태 색은 이번에 바꾸지 않는다 (사용자 선택 12-05). 원칙 4(오류 빨강만 예외)에 맞춘 배지 모양 정리는 WP-12 공통 부품에서 한다
- 버튼 마우스 올림 `#444`, 누름 `#e8e8e8`(점검 문서 인터랙션 표)은 토큰이 아니라 WP-12 공통 부품 상태에서 쓴다
- 이 표의 값은 Figma "개편안 v2"를 이 세션에서 열 수 없어 저장소에 적힌 값(`#F5F5F5`·`#E8E8E8`)과 원칙으로 정했다 (사용자 선택 12-05). Figma와 다르면 값만 고친다

### 5.3 반경·그림자

| 토큰 | 바꾸기 전 | 바꾼 뒤 |
|---|---|---|
| `--radius-sm` / `--radius-md` | 6px / 12px | 2px / 2px |
| `--radius` (별칭) | 6px | 2px |
| `--shadow-1` (카드) | 그림자 2겹 | 없음: `0 0 #0000` (Tailwind가 `box-shadow`를 ring·inset과 한 목록으로 합쳐 `none`이면 선언 전체가 무효가 된다. `shadow-none`과 같은 값, 구현 중 12-05) |
| `--shadow-2` (팝오버·대화상자) | 그림자 2겹 | `0 0 0 1px var(--vn-text)` (1px 잉크 선) |

### 5.4 파일

| 파일 | 바꾸는 것 |
|---|---|
| `src/assets/main.css` | 머리 주석(v2·IBM Plex), import 2줄, `:root`·`.dark` 팔레트, `@theme inline`에 `on-highlight`·`highlight-line`, 글꼴·반경·그림자 |
| `package.json`·`package-lock.json` | 5.1절 패키지 교체 |
| `NOTICE` | 글꼴 라이선스 두 줄 교체 |
| `src/assets/__tests__/tokens.spec.js` | 기대값 교체 + AC3 대비 쌍 추가 + AC6·AC9 소스 검사 |
| `src/__tests__/fonts.spec.js` | IBM Plex import, Pretendard·JetBrains 없음 |
| `components/common/BaseBadge.vue`, `views/dev/ComponentGalleryView.vue`, `views/landing/LandingHero.vue` | 형광펜 위 `text-on-highlight` (공통. 랜딩 히어로 형광펜 글자 `from-highlight`도 같은 경우라 구현 중 12-05 추가. 히어로는 연출이 켜지면 칠하기 전 상속 글자색이고 GSAP 트윈이 칠하면서 `--vn-on-highlight`로 옮긴다: 처음부터 on-highlight면 다크에서 #111 바탕에 #111 글자, PR 리뷰) |
| `components/concept/ConceptLevelTabs.vue` | 같음 (공통) |
| `components/analysis/AnalysisFilesTab.vue`, `components/challenge/ChallengeProgressNotice.vue` | 같음 (**A 파일**, class 한 단어만 바꿈) |
| `utils/structureGraph.js`·`components/graph/StructureGraph.vue` (B) | v2에서 primary·accent가 같은 잉크라 레이어 색이 겹쳐 service → `text-muted`, other → `border`(미니맵 `.layer-border`)로 나눈다 (PR 리뷰, 12-05) |
| `components/analysis/CodeViewer.vue` (**A**), `components/replay/ShikiCode.vue` (B) | 코드 줄 강조를 `highlight-line`으로. `StructureGraph.vue` 미니맵의 설정 레이어 채움은 글자가 없고 노드 띠(StructureNode)와 같은 색이어야 해 `--color-highlight`로 둔다 (구현 중 12-05) |
| `components/notification/NotificationBell.vue` | `text-white` → `text-on-solid` (#354) |
| `frontend/CLAUDE.md` | 스타일 규칙에 v2 한 줄(종이·잉크·형광펜, 형광펜 위 글자는 `text-on-highlight`, 코드 줄은 `bg-highlight-line`) |
| `docs/specs/F-29a-design-foundation.md` 5.2절 | 표 위에 "12-05 UV-1로 교체, 정본은 UV-1 spec 5.2·5.3절" 한 줄 (기존 표는 이력으로 둠) |
| 산출물 `06-화면설계서.md` 95행, `01-요구사항정의서.md` F-29a 행 | 토큰·글꼴 설명을 v2로 (화면 설계서) / 글꼴 이름 (요구사항 정의서) |

## 6. LLM

해당 없음.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `node scripts/verify.mjs fe` | 빌드·린트·전체 Vitest |
| AC2·AC3·AC4 | `src/assets/__tests__/tokens.spec.js` (PALETTE 기대값 교체, `on-highlight`·`highlight-line` 연결, 대비 쌍, 반경·그림자) | Vitest |
| AC5 | `src/__tests__/fonts.spec.js` + 빌드 뒤 `dist/assets/*ibm-plex*.woff2` 존재 | Vitest + 빌드 |
| AC6·AC9 | `tokens.spec.js`의 소스 검사 (`src/**/*.vue`·`*.js`를 읽어 금지 패턴, 허용 목록) | Vitest |
| AC7·AC8 | `tokens.spec.js` 소스 검사(CodeViewer·ShikiCode·NotificationBell class) + ui-verifier 다크 스크린샷 | Vitest + 화면 |
| AC10 | ui-verifier: 6개 화면 × 라이트·다크 × 1280·375 (develop 스크린샷과 비교) | 화면 |

## 8. 범위 밖

- 화면 구조 개편: 카드 격자 → 선으로 나눈 행 목록, 선로 단계 표시, ■□ 근거 표시, 키캡·팝오버·펼침, 공통 부품 상태(마우스 올림·누름·포커스), 금지 목록 → **WP-12**
- 배지 모양(색 점 알약 배지 금지)·상태 색을 잉크 계열로 줄이기 → WP-12 (상태 색 값은 이번에 그대로)
- 움직임 명세(선로·형광펜 칠하기 키프레임, 동작 줄이기 분기) → WP-12·A 화면 WP. RewardBurst 폭죽·랜딩 GSAP 다시 보기도 같다
- `<style scoped>`가 남은 화면의 구조 정리 (별칭 변수로 새 값만 받는다)
- Shiki 구문 색 테마 바꾸기

## 9. 결정 필요

- (없음. 12-05 질문 4개 반영: 제안값 사용, 반경·그림자 포함, 상태 색 유지, #354 흡수. 다크 코드 줄 형광펜을 투명 노랑으로 나눈 것(AC7)은 "형광펜 위 글자는 어둡게" 규칙을 구문 색 코드에 그대로 쓰면 구문 색이 사라져서 이 spec에서 정했다)

## 10. 구현 체크리스트

- [x] 브랜치 `feature/UV-1-ui-v2-tokens`
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] 글꼴 패키지 교체, `main.css` 팔레트·글꼴·반경·그림자, NOTICE
- [x] 형광펜 위 글자·코드 줄 강조·알림 배지 class 교체
- [x] `frontend/CLAUDE.md`, F-29a spec 한 줄, 산출물 06·01
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크. 12-05: 28장 콘솔 에러·가로 스크롤 0. 분석 상세 코드 탭은 점검 계정에 분석이 없어 랜딩 샘플 코드 줄 강조로 대신 확인, 알림 배지·대화상자 선은 화면 미확인이고 단위 테스트 대비·소스 검사로 확인)
- [x] reviewer 지적 사항 반영
- [x] PR CI 초록, PR에 `Closes #354`, @whans1996 (공통·A 파일)
- [x] 상태 DONE (PR #388)
