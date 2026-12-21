# Frontend 규칙

> Vue 3 (Composition API, `<script setup>`), Vite 8, Pinia 4, Vue Router 5, Axios, JavaScript, Tailwind CSS v4, Reka UI, lucide-vue-next. 린트는 oxlint + ESLint, 포맷은 Prettier(세미콜론 없음, 작은따옴표, 100자).
> 공통 API 규칙(URL, 필드 이름, 에러 형식)은 `../docs/conventions.md`를 따른다.
> create-vue로 생성했다 (F-00). 이미 있는 것: `api/http.js`(`errorMessage`·`errorCode` 포함), `stores/auth.js`, `router/index.js`의 `authGuard`, `NotFoundView`, `assets/main.css` 변수.

## 폴더 구조

```
src/
├─ api/          모든 HTTP 호출. 도메인별 파일 (auth.js, concepts.js, analyses.js ...)
│  └─ http.js    Axios 인스턴스, 인터셉터 (토큰 첨부, 401 → refresh → 1회 재시도)
├─ stores/       Pinia (지금은 auth.js 하나뿐. user.js는 없다)
├─ router/       index.js(합치기·인증 가드), routes/<도메인>.js (route 배열)
├─ layouts/      AppShell.vue(회원 셸)·GuestShell.vue(비회원 셸)·SkipLink.vue (F-29b), AdminLayout.vue (/admin 공통 레이아웃)
├─ views/        화면 단위 컴포넌트 XxxView.vue (라우트와 1:1)
├─ components/   재사용 컴포넌트 (도메인별 하위 폴더, 공통 UI common/, 앱 셸 조각 shell/)
├─ composables/  useXxx.js (폴링, 페이지네이션, 최신 요청만 반영 useLatestRequest 등 재사용 로직)
└─ utils/
```

## 규칙

- **HTTP 호출은 `src/api/`에서만** 한다. 컴포넌트와 store에서 axios를 직접 import하지 않는다. `contract-checker`가 이 폴더를 기준으로 BE와 비교한다.
- API 함수는 spec의 API 계약과 **URL, 메서드, 필드 이름이 정확히 같아야** 한다. 응답을 가공하는 변환은 store나 composable에서 한다.
- 에러는 `error.response.data.message`를 사용자에게 보여 준다 (BE가 한국어 메시지를 보낸다). 코드 분기는 `error.response.data.code`로 한다.
- 모든 목록 화면은 **로딩 / 빈 목록 / 에러** 세 가지 상태를 처리한다.
- 로그인 상태, Access 토큰, 사용자 수준(level)은 `useAuthStore`에서 관리한다. Access 토큰은 **메모리에만** 두고(localStorage 금지), Refresh 토큰은 HttpOnly 쿠키라 JS가 다루지 않는다. 앱 시작 시 `restore()`가 refresh로 세션을 복원한다. `http.js`는 401 `AUTH_401`이면 `auth.refresh()`(동시 호출 1회) 후 1회 재시도하고, 실패하면 `setUnauthorizedHandler`로 등록한 로그인 화면 이동을 부른다 (F-02). 재발급이 실패한 요청이 GET이면 로그인 상태를 지우고 토큰 없이 한 번 더 요청해 공개 화면을 비회원으로 보인다(이슈 376, 로그인이 필요한 화면이면 로그인 화면으로).
- **라우트는 `router/routes/<도메인>.js`에 둔다** (F-00b). `index.js`는 합치기만 하고, 기능 PR은 자기 도메인 파일만 고친다 (`analysis.js`·`challenge.js`·`dashboard.js`·`project.js`·`reviewplan.js`·`team.js` A, `community.js` B, `concept.js`·`user.js`·`auth.js`·`admin.js` 공통. 영역 정본은 `.github/CODEOWNERS`). `not-found`는 항상 마지막이다.
- **메뉴는 route의 `meta.nav = { label, order, show: 'all' | 'guest' | 'user' | 'admin', group?, guestGroup?, icon? }`**로 정한다 (`utils/navItems.js`, `user`는 ADMIN에게도 보인다). `group`(`home`·`project`·`review`·`interview`·`explore`, `NAV_GROUPS`: 맨 위 제목 없는 대시보드 한 줄 · 내 프로젝트 · 복습 · 면접 준비 · 둘러보기. 목록에 없는 키는 `groupOf`가 조용히 버려 메뉴에서 사라진다)이 있으면 회원 옆 메뉴·드로어·비회원 윗쪽 메뉴에 그룹으로 나오고(`navGroups()`), `guestGroup`은 비회원 윗쪽 메뉴에만 넣는다(샘플 체험은 `home`). 같은 route의 쿼리 탭을 메뉴 항목으로 하나 더 두려면 `meta.nav.extra = [{ label, order, query, icon? }]`(UX-8 AC41 오답 노트 `/review?tab=wrong`·포트폴리오·자소서 `/interview?tab=cover-letter`, 주소의 쿼리가 같을 때만 지금 위치). **회원 옆 메뉴는 UX-8 AC41의 네 묶음으로 고정**(대시보드 / 내 프로젝트·분석 요청·팀·개념 카드 / 오늘 복습·오답 노트 / 면접 질문·포트폴리오·자소서 / 커뮤니티·공개 분석·소식·챌린지)이라 새 화면은 `group`을 달지 않고 `meta.navSection`(`NAV_SECTIONS`: `projects`·`interview`·`review`·`community`, 그 화면에서 묶음 대표 메뉴를 강조)과 필요하면 `meta.sectionTabs`(`SECTION_TABS`, 회원 셸이 본문 머리에 `SectionTabs` 링크 탭 줄을 그림)를 단다. 쿼리 탭이 있는 화면은 `meta.tabs = { <tab 값>: '탭 이름' }`이면 헤더 이동 경로(`breadcrumb`, AC13)에 탭 이름이 붙는다. 옆 메뉴에서 빠진 묶음 화면은 명령창 화면 목록에 남는다(`sectionScreens`). `icon`은 `utils/navIcons.js`의 Lucide 이름(새 아이콘은 맵에 한 줄). `group` 없는 항목(로그인·회원가입·관리자)은 계정 자리에 나온다. 셸·헤더에 링크를 직접 추가하지 않는다.
- **앱 셸** (F-29b, `layouts/AppShell.vue`·`GuestShell.vue`, 조각은 `components/shell/`): `App.vue`가 로그인이면 AppShell(헤더 + 옆 메뉴 640~1024 아이콘만·1024 이상 224px 접기(64px 레일, `vibenote.sidebar`, 저장값이 없으면 분석 상세만 접힘. NU-1c) + 640 미만 하단 탭 `bottomTabs.js`·더보기 드로어. 지금 위치는 `aria-current` + evidence 막대(옆 메뉴 왼쪽, 하단 탭 위쪽. 관리 탭 줄은 잉크 밑줄, UX-4), 헤더 로고 묶음은 회원이면 `/dashboard`), 아니면 GuestShell을 고른다. route `meta.layout: 'bare'`면 셸 없음, `meta.wide: true`면 본문 최대 폭 1440px(기본 1080px). 헤더 검색 대상은 `utils/searchTargets.js` 배열(keyword API가 생기면 한 줄), 알림은 `AppHeader` `#notifications` 슬롯. 본문은 셸의 `<main id="main">`이고 셸이 "본문으로 건너뛰기" 링크를 단다. 화면(View)은 `<main>`을 쓰지 않는다 (랜드마크 중복).
- **관리자 화면은 `/admin` 자식 route**다. 각 도메인 파일이 `export const adminChildren = [...]`로 내보내면 `admin.js`가 합친다. 자식에 `name`과 `meta.adminNav = { label, order, group? }`를 달면 `AdminLayout` 본문 머리 관리 탭 줄에 나온다 (UX-4: 관리 메뉴 판·관리자 홈 카드 없음, `/admin`은 첫 탭으로. `group`이 같은 화면은 `ADMIN_TAB_GROUPS` 이름의 탭 하나로 묶임, 예 신고 3종 `reports` → "신고 처리", `utils/navItems.js` `adminTabs`). `requiresAuth`·`requiresAdmin`은 부모에서 상속되므로 다시 달지 않는다.
- 공용 컴포넌트: 화면 맨 위 뒤로 링크 `components/common/BackLink.vue`(UX-5, `to`면 링크·없으면 버튼 `@click`, 글에 `←`·`‹`를 넣지 않는다. 화면마다 RouterLink로 따로 그리지 않는다), 카드 요약 `components/concept/ConceptCard.vue`(BE `ConceptSummaryResponse` 그대로), 페이지 이동 `components/common/PageNav.vue`(`page`·`size`·`total`, `@change`), 빈 목록 `components/common/EmptyState.vue`(`message`, `#action` 슬롯).
- **탭 제목·이동 뒤 포커스** (WP-12b AC14·AC15, `router/navigation.js`): 새 route에는 `meta.title`을 단다(`routes.spec.js`가 빠진 route를 잡는다). 탭 제목은 `{meta.title} · 왜이코드`, 데이터 이름을 쓰는 상세 화면은 `usePageTitle(() => item.value?.name)`(`composables/usePageTitle.js`). 다른 경로로 가면 포커스가 `#main`으로 간다(새 화면이 자동 포커스를 `#main` 안에 두면 그대로)
- **명령창·단축키 도움말** (WP-12b, `components/shell/CommandPalette.vue`·`HotkeyHelpDialog.vue`, App.vue가 셸 밖에 한 번 마운트): Mod+K(⌘K / Ctrl K)·헤더 버튼으로 열고 `?`(입력창 밖)로 도움말. 항목은 `utils/commandItems.js`가 `navGroups`·`SEARCH_TARGETS`에서 만들므로 새 메뉴·검색 대상은 route `meta.nav`·`SEARCH_TARGETS`에 한 줄이면 명령창에도 나온다. 화면 단축키를 도움말에 보이려면 `useHotkeys(…, { label })`. 코드에서 열 때는 `openPalette()`·`openHotkeyHelp()`(`composables/useShellDialogs.js`)
- 공통 UI 컴포넌트 (F-29a, `components/common/`, 미리보기는 개발 서버 `/dev/components`): `BaseButton`(`variant` primary·secondary·ghost·danger·danger-outline(UX-1: 페이지의 되돌릴 수 없는 버튼, 꽉 찬 빨강은 확인 창에만), 꺼진 primary는 회색(처리 중은 흐리게), `size` sm·md, `loading`(스피너 없이 글자만 `loadingLabel` 기본 "처리 중…", 폭 그대로), `disabled`, `to`면 RouterLink), `FormField`(`label`·`error`·`hint`·`required`, 기본 슬롯이 `{ id, describedBy, invalid, required }`를 받아 입력에 단다), `AsyncState`(`loading`·`error` 문구·`empty`·`emptyMessage`, `#skeleton`·`#empty-action` 슬롯, `@retry`), `BaseBadge`(`tone`. 글자 배지: `rounded-sm`(NU-1a부터 10px) 1px 선, `danger`만 빨간 글자·`highlight`만 형광펜 바탕, 나머지는 잉크 선이라 글자가 상태를 말해야 한다), `BaseCard`(`as`, `interactive`, `#header`·`#footer`), `BaseTabs`(Reka Tabs, `v-model`, `items=[{value,label,attrs?}]`(`attrs`는 탭 버튼에 붙음, 예 `data-board`), 탭별 슬롯, 탭 이름 `#trigger="{ item }"` 슬롯(기본 label, CD-1a). v2 글자 탭: 지금 탭은 잉크 글자·2px 밑줄·굵게. `bar`(NU-1e 분석 상세): 탭 줄이 헤더 아래에 붙고(sticky `top-14`) 지금 탭은 파란 3px 밑줄, `#end` 슬롯이 줄 오른쪽(640 이상)에 온다), `FilterTabs`(UC-9 U7: 패널 없이 목록 쿼리·보기만 바꾸는 거르기 탭. `items=[{value,label,attrs?}]`·`v-model`·`label`, `#item="{ item }"` 슬롯. BaseTabs와 같은 모양, roving tabindex, ←→·Home·End로 옮기며 고름. 직접 `role="tab"` 버튼을 만들지 않는다), `ConfirmDialog`(Reka Dialog, `v-model:open`, `title`·`message`·`confirmLabel`·`cancelLabel`·`danger`·`loading`·`initialFocus`(`danger`면 기본 `cancel`: 되돌릴 수 없는 동작을 Enter로 바로 실행하지 않게), `@confirm`은 닫지 않음·`@cancel`은 닫음). 아이콘은 `lucide-vue-next`에서 하나씩 import한다.
- **v2 공통 부품** (WP-12a, `components/common/`, 예시는 `/dev/components`. A·B 화면이 같은 모양·같은 키로 만든다. 상태 값은 `docs/점검/2026-12-04-확장계획.md` 2부 "공통 부품 상태"):
  - `RowList`(`loading`·`error`·`empty`·`emptyMessage`, `@retry`. 모두 한 줄. `framed`(UX-9)면 흰 틀(테두리·그림자) 안에 넣는다: 화면 본문에 바로 놓인 목록에 쓰고, 카드·패널 안 목록은 틀 없이) + `RowItem`(`as`·`to`·`selected`·`disabled`·`disabledReason`): 카드 격자 대신 1px 선으로 나눈 행. 올림 `bg-primary-soft`, 누름 `bg-border`, 선택은 왼쪽 3px 잉크 줄·굵게·`bg-primary-soft`
  - `StepRail`(`steps=[{key,label}]`, `v-model`, `label`): 선로 단계 표시(지나옴 작은 ■·지금 큰 ■·남음 □), 누르기·←→, 움직임 1
  - `ScenarioTabs`(`items=[{value,label,meta?}]`, `v-model`): 세로 시나리오 목록, ↑↓·Home·End로 포커스, Enter·Space로 고름
  - `FactLine`(`items=[{label,value,attrs?}]`, `attrs`는 그 항목 줄에 붙음 예 `data-stat`): 숫자 타일 대신 고정폭 사실 한 줄 `<dl>`
  - `StateIcon`(`state` done·partial·todo·wrong, UX-1: 화면의 상태 글자 ■◧□ 대신 lucide 체크·점선 원·빈 원·X, `aria-hidden`이라 상태는 옆 글자가 말한다)
  - `EvidenceMark`(`kind` code ■·partial ◧(NU-1g, 이전 ◩)·ai □·guess ?·none –, `label`로 글자만 바꿈): 기호와 글자를 늘 함께, 색 없이
  - `BaseKbd`(`keys=['Ctrl','K']`): 키캡. 맥은 `Ctrl`·`Mod`가 ⌘
  - `BasePopover`(`title`, `#trigger`·기본 슬롯, `v-model:open`): 640 이상은 트리거 근처 1px 선 상자(Esc는 트리거로 포커스 복귀, 바깥 클릭은 누른 곳으로), 미만은 아래 시트(버튼·링크 44px)
  - `BaseDisclosure`(`label`, `v-model:open`): 바로 아래에 펼침 (▸/▾, `aria-expanded`)
  - 형광펜 칠하기(움직임 2): 코드 줄에 `bg-highlight-line` 대신 `class="hl-sweep"` + `:style="{ '--hl-delay': i * 0.08 + 's' }"` (줄마다 0.08초씩 늦게). 움직임 1은 `motion-rail-fill`·`motion-rail-pop`(StepRail 안). 모두 `main.css`에 있고 동작 줄이기면 최종 상태로 바로 보인다. 새 움직임은 JS에서 `useReducedMotion()`으로 분기한다
  - 단축키 `useHotkeys({ '[': prev, ']': next, 'Mod+k': open }, { label: '이전·다음 단계' })`(`composables/useHotkeys.js`): 입력창 포커스 중에는 조합 키(`Mod`·`Ctrl`·`Alt`)와 Esc만, IME 조합 중에는 모두 무시한다. 이미 처리된 키(`defaultPrevented`: StepRail·ScenarioTabs·BaseTabs의 화살표)와 열린 대화상자·메뉴·목록 상자 안의 키는 받지 않는다(대화상자 Esc가 먼저). 글자·숫자는 `event.code`로도 맞춘다. 같은 키는 나중에 등록한 화면이 받고, 화면을 떠나면 해제된다. `registeredHotkeys()`가 label 있는 목록(WP-12b `?` 도움말), `isMac()`
  - 떠나기 경고 `const { open, stay, leave, dialog } = useLeaveGuard(dirty)`(`composables/useLeaveGuard.js`) + `<ConfirmDialog v-model:open="open" v-bind="dialog" @confirm="leave" @cancel="stay" />`: `dirty`(ref·getter)가 참이면 경로가 바뀌는 앱 안 이동은 모두 확인창(같은 화면 안 params 변경 포함, 쿼리·해시만 바뀌면 묻지 않음. 머물기면 이동 취소), 새로고침·탭 닫기는 `beforeunload`. 저장 성공 뒤에는 `dirty`를 거짓으로 만든 다음 이동한다 (예: `PostWriteView`)
- **물음길 연출 부품** (NU-1b, `components/motion/`, 예시는 `/dev/components` 맨 아래. NU-1d~h 화면이 같은 부품을 쓴다). 모두 `useReducedMotion()`으로 분기해 동작 줄이기면 끝 상태이고, 장식 SVG는 `aria-hidden`이라 읽을 글은 쓰는 쪽이 따로 둔다. 색은 `colorClass` prop으로 바꾼다(class로 덧붙이면 기본 색과 생성 CSS 순서로 다툰다)
  - `QLogo`(`size` 높이 px, `decorative`면 `aria-hidden`, 아니면 `role=img` "왜이코드"): 한 획 + 떼어 둔 끝점
  - `QPath`(`d`·`viewBox`·`drawMs`·`glow`·`threshold`): 들어오면 한 번 그리고 `glow`면 빛 점 반복(화면 밖 멈춤). 다시 보기는 쓰는 쪽이 `key`를 바꾼다. 화면보다 긴 길은 `threshold=0`
  - `QCodeMap3D`(`layers=[{name, files}]`·`current={layer: 이름|번호, file}`·`maxFiles`): CSS 3D 층 판, current 타일 떠오름·요청 점 0.5초. 판 전체가 `aria-hidden`이라 단계·파일 목록 글은 옆에 둔다
  - `EvidenceLine`(`from` 요소·`to` 요소 또는 [첫 줄, 끝 줄]·`container`, `@done`): container를 `relative`로 두고 그 안에 넣는다. 요소가 바뀔 때만 0.42초 그리고 `done`(형광펜은 `done`에서 칠한다). 잴 수 없으면 `done`이 없다. 좁은 화면 세로 배치에서는 선이 코드를 가로지르므로 숨기는 쪽을 권한다
  - `RedPen`(`variant` circle(UX-1부터 손그림 대신 반듯한 둥근 테두리)·strike·underline·slash, `play`, `instant`(처음부터 그려져 있어야 할 때 끝 상태로), `tone` pen·ok, `label`): ○·／ 글자나 `label`을 꼭 함께 둔다(`label`은 `play`일 때만 읽힌다). circle·slash는 선 그리기(`vn-draw`)라 짧은 글에만 감싸고, strike·underline은 clip 와이프(`vn-wipe`, 왼→오)라 긴 문장에도 끊기지 않는다(non-scaling-stroke dash가 화면 좌표로 계산돼 넓은 상자에서 끊기던 문제, NU-1f). 그리는 시간은 `import { PEN_MS } from '@/components/motion/RedPen.vue'`
  - `TextHighlighter`(`delay` ms·`threshold`·`as`): 들어오면 형광펜(`highlight` + `text-on-highlight`)을 늦춰 칠한다. 코드 줄은 기존 `hl-sweep` 클래스
  - 화면 쪽 조합 (NU-1e): 파일 탭 근거 목록 `components/analysis/CodeEvidenceList.vue`(`evidenceForFile(fileId, 개념 위치, 흐름)`으로 지금 파일의 개념·흐름 단계만, 항목은 `EvidenceLink`)에 포인터·포커스를 두면 `EvidenceLine` → `done`에서 `CodeViewer`의 `preview` 범위를 칠한다(`reveal`·`lineEls`, `boxed`면 상자가 세로로도 스크롤). 흐름 재생 층 쌓기는 `components/replay/LayerStack.vue`(판 4장, `index`만 받음. `FlowReplay`가 `@container`라 재생 칸이 56rem(`@4xl`) 이상일 때만 설명 옆, 좁으면 위에 쌓는다)
  - composable `useInView(el, { threshold })`(IO 없으면 true)·`usePointerTilt(el)`(`style`의 `--tilt-x`·`--tilt-y`, 재는 요소는 바깥 래퍼)·`useSeenOnce(el, { threshold })`(NU-1g: `{ seen, reduced, replay }`. 한 번 들어오면 `seen`이 계속 true, 동작 줄이기면 처음부터 true. `replay()`는 두 그림 틀 뒤 다시 켠다. 다시 보기가 처음부터 돌게 transition 클래스는 `seen`일 때만 붙인다)
- **금지 목록** (WP-12a, 12-15 NU-1a 물음길로 개정, `docs/specs/NU-1-new-ui-question-path.md` 5.4절). 🤖 = `src/__tests__/uiBans.spec.js`가 소스에서 자동으로 막는다 (class 토큰 단위, 주석·문구 속 단어는 걸리지 않음). 나머지는 리뷰로 본다
  - 🤖 스피너·깜빡이·맥박(`animate-spin`·`animate-pulse`·`animate-ping`·`animate-bounce`): 로딩은 "불러오는 중" 글자 한 줄, 버튼은 `loadingLabel`
  - 🤖 그라데이션 글자(`bg-clip-text`, CSS `background-clip: text`), 🤖 발광(`drop-shadow-*`, CSS `drop-shadow(`), 🤖 hover 들어 올림(`hover:-translate-*`·`hover:scale-*`), 🤖 lucide 반짝이 아이콘(`Sparkles`·`Sparkle`), 🤖 스크롤 연출 라이브러리 `gsap` import
  - 🤖 무한 반복(`infinite`, Web Animations `iterations: Infinity`)은 빛 점 keyframes(`vn-glow-dot`·`vn-ring`) 밖에서 쓰지 않는다 (NU-1a AC-A8. CSS 규칙·`animate-[…]`·인라인 style을 본다)
  - 🤖(`tokens.spec.js`) 색 리터럴, 형광펜 바탕 위 `text-text`, 장식·선 색을 글자에 쓰기(`text-path-glow`·`text-border`·`text-border-input`)
  - 리뷰로 보는 것: 화면마다 대표 연출 하나, "들어올 때 한 번"·"누를 때"만 돌고 읽는 동안 조용할 것. 구역마다 떠오르는 등장(fade-up)·스크롤 패럴랙스·올라가는 숫자 카운터·퀴즈 흔들림·폭죽을 쓰지 않는다(랜딩 스크롤 펴짐 `--p` 하나는 예외). 형광펜은 "지금"과 근거 줄에만 쓰고 상태 표시에 쓰지 않는다. 상태는 색이 아니라 모양·글자로 (■□ ○／ ◐, "달성"). 숫자 타일 줄 → `FactLine`, 색 점이 붙은 알약 배지 → `BaseBadge`, 같은 크기의 이전·다음 버튼 두 개 → 검정 "다음" 하나 + 밑줄 글자 "이전", 아이콘 카드 3개 줄, 곳곳의 AI·반짝이 배지, 장식 일러스트·마스코트도 쓰지 않는다 (시안 보드가 따로 정한 곳은 보드를 따른다)
  - 허용으로 바뀐 것 (NU-1a): CSS 3D transform(층 판·카드 뒤집기), 포인터 기울기 ±6°(`usePointerTilt`, NU-1b), 빛 점 하나 반복, 반경 10·14, 라이트 그림자 한 단계, 카드 2·3열(시안 보드가 정한 곳). 이전 규칙의 "같은 반경 카드 반복 → RowList"는 시안 보드(캔버스 slug `149d4dc1-…`)를 따르는 것으로 바꿨다 (spec 5.4). 연출 부품은 `useReducedMotion()`으로 분기해 동작 줄이기면 끝 상태로 바로 보인다
- 테마는 `composables/useTheme.js`(`theme`·`resolved`·`setTheme('light'|'dark'|'system')`, `localStorage` `vibenote.theme`). 다크는 `<html class="dark">`이고 `index.html` 인라인 스크립트가 같은 규칙으로 먼저 붙인다. `system`(저장값 없음 포함)은 OS 다크 설정을 따르고 토글은 라이트 → 다크 → OS 3단계다 (`FOLLOW_SYSTEM=true`, 11-27에 껐다가 AM-1에서 화면 이전을 끝내고 다시 켬, #243). 바꿀 때는 `useTheme.js`와 `index.html`을 같이 바꾼다. `index.html` 인라인 스크립트를 바꾸면 배포 CSP 해시(`deploy/Caddyfile` `script-src`의 `sha256-…`)도 같이 바꾼다 (하네스 `scripts/test/deploy.test.mjs`가 새 해시를 알려 준다, WP-2 AC5). 하드코딩 색이 다시 들어오지 않게 `src/__tests__/tailwindMigration.spec.js` 배열에 새 화면을 넣는다.
- 로그인이 필요한 화면은 라우트에 `meta.requiresAuth`, 로그인·가입·랜딩(`/`, SC-01 `views/landing/LandingView.vue`, bare)처럼 비로그인 전용은 `meta.guestOnly`를 붙인다. 로그인 상태로 guestOnly 화면에 오거나 관리자 권한이 없으면 가드가 `/dashboard`로 보낸다 (LP-1 AC2). 돌아갈 주소는 `redirectTarget(route.query)`로 꺼낸다 (외부 주소 차단).
- 폼 검증 실패는 서버 `details`를 `errorDetails(error)`로 꺼내 필드 아래에 보여 준다.
- 에러 메시지는 `errorMessage(error)`, 분기는 `errorCode(error)`(`@/api/http`)로 꺼낸다.
- **대상(id·검색어·쪽)이 바뀌거나 화면을 떠날 수 있는 조회는 `composables/useLatestRequest.js`로** 한다 (V-4): `const req = latest.begin()` → 응답·에러·finally에서 `if (!req.isCurrent()) return`. 이전 요청은 취소(abort)되고 컴포넌트가 사라지면 무효가 된다. `signal`은 받는 api(`fetchConcepts`·`fetchAdminConcepts`·`fetchPosts`)에만 넘긴다. `let lastRequest = 0` 같은 순번 가드를 직접 쓰지 않는다 (`latestRequestAdoption.spec.js`가 검사).
- 분석 진행 상태는 `composables/usePolling.js`로 2~3초 간격 폴링하고, `DONE`/`FAILED`이거나 화면을 떠나면 멈춘다. 숨겨 두는 탭 패널은 `components/common/TabActiveScope.vue`(`active`)로 감싸면 그 안의 `usePolling`이 패널이 숨겨진 동안 멈추고 다시 보이면 이어 간다 (UC-5 D4, 분석 상세 탭).
- mermaid 렌더링(F-21)은 해당 화면에서만 동적 import한다. 구조 탭 그래프(U-1b, `components/graph/StructureGraph.vue`, Vue Flow)도 `StructureGraphLoader.vue`의 `defineAsyncComponent` 동적 import라(준비 중·실패·다시 시도도 Loader) 진입 청크에 `@vue-flow/*`가 들어가지 않는다.
- 참고 문서와 라이선스 화면(`/licenses`, #291)은 API 없이 `import sources from 'virtual:reference-sources'`로 루트 `data/datasets.json` DS-01 `sources`의 표시 필드만 받는다 (Vite 플러그인 `scripts/referenceSources.mjs`, 테스트도 같은 플러그인). `data/datasets.json`을 `src`에서 직접 import하지 않는다 (다른 데이터셋의 eval 보관 위치 등이 번들에 들어간다).
- **스타일은 Tailwind 클래스 + 토큰**으로 쓴다 (F-29a). 토큰 정본은 `src/assets/main.css`(`@theme inline`)와 `docs/specs/NU-1-new-ui-question-path.md` 5.2·5.3절(12-15 NU-1a 물음길 값, 구조는 F-29a): 색 `primary`(= `evidence`)·`primary-pressed`·`primary-soft`·`accent`·`path-glow`(장식만)·`highlight`·`on-highlight`·`highlight-line`·`bg`·`surface`·`surface-raised`·`surface-2`(= `code-bg`)·`text`·`text-muted`·`border`·`border-input`·`code-bg`·`code-text`·`on-solid`·`success`(= `ok`)·`danger`(= `pen`)·`success|warning|info|danger`(+`-soft`), 글자 `text-xs|sm|base|lg|xl|2xl|hero`(13·15·17·20·28·40·48→80), 굵기 `font-normal|medium|semibold|bold|black`(400·500·700·800·900), 숫자·영문 강조 `font-num`(Space Grotesk, 고정폭 숫자), 반경 `rounded-sm|md|full`(10·14·999), 그림자 `shadow-1|2`(라이트만, 다크는 `border-input` 선), 움직임 변수 `--vn-ease`·`--vn-dur-enter|ui|draw`, 반응형 `sm:`(640)·`lg:`(1024)만 (예외: 이전 전 배치를 지키는 `min-[481px]:`처럼 임의 기준은 이유 주석과 함께 허용, CD-1b·AM-1). Tailwind 기본 팔레트(`indigo-500` 등)는 지웠다. 다크는 토큰이 바꾸므로 대개 `dark:`가 필요 없다.
- **물음길 (NU-1a, UV-1 v2를 대체)**: 종이 바탕(`bg`)·잉크 글자(`text`)·파란 길(`primary` = `evidence`: 근거 링크·길 선·주 버튼)·형광펜(`highlight`)·빨간 펜(`danger` = `pen`: 첨삭·오답)·초록(`success` = `ok`). 글꼴은 본문 Noto Sans KR, 숫자 Space Grotesk, 코드 JetBrains Mono(합자 끔, `@fontsource` 직접 포함 — 배포 CSP가 외부 글꼴을 막는다). 형광펜 바탕 위 글자는 `text-on-highlight`(라이트 잉크·다크 밝은 노랑. 형광펜(`highlight`)은 UX-1부터 연한 노랑(라이트 #fcf1bc·다크 #34311d, 코드 줄 `highlight-line`은 그대로), `text-text` 금지), 코드 줄 강조는 `bg-highlight-line`(다크는 투명 노랑이라 구문 색이 읽힌다). 색 리터럴(`#…`·`rgb(`·`[#…]`·`text-white`)은 쓰지 않는다 (`tokens.spec.js`가 막는다. 예외 `bg-black/40` 덮개)
- **새 화면·컴포넌트에 `<style scoped>`를 쓰지 않는다.** 예외: 토큰으로 안 되는 애니메이션·mermaid·코드 하이라이트·그래프 라이브러리(Vue Flow `.vue-flow__*`를 토큰 색으로 덮기). 아직 옮기지 않은 화면의 scoped 스타일과 별칭 변수(`--color-primary`·`--color-background`·`--space-*`·`--radius`)는 각자 개편 PR에서 Tailwind로 옮길 때 지운다.
- preflight가 켜져 있고 `main.css` `@layer base`가 h1~h3 크기·h1~h6 굵기, 링크 색·밑줄, 목록 들여쓰기·불릿, **클래스 없는 `<button>`의 브라우저 기본 모양**을 되돌린다 (Tailwind로 그리는 버튼은 클래스가 있어 영향 없음). 새 코드에서 필요 없으면 `no-underline`·`list-none`·`ps-0`처럼 클래스로 끈다.

## 테스트

- Vitest + Vue Test Utils. 테스트 파일은 대상 옆이나 `src/**/__tests__/`에 `xxx.spec.js`로 둔다.
- API는 `vi.mock('@/api/xxx')`로 대체한다. 실제 백엔드에 의존하는 단위 테스트를 쓰지 않는다.
- **테스트 이름에 spec의 AC 번호를 넣는다**: `it('AC3 빈 목록이면 안내 문구를 보여 준다', ...)`
- 실제 화면 렌더링 확인은 `ui-verifier` 에이전트(`node scripts/ui-check.mjs`, Playwright)로 한다. PC마다 1회 `npx playwright install chromium`이 필요하다.
- `vitest.config.js`는 테스트에서만 `reka-ui`를 미리 한 파일로 묶는다 (#267, 배럴 588개 파일 때문에 느린 디스크에서 첫 import가 타임아웃). include에 넣은 패키지는 `vue`를 뺀 의존성이 번들 안에 복사되므로, `@vue/*` 하위 패키지를 끌고 오는 패키지(예: `@vue/test-utils`)는 넣지 않는다. `src`에서 reka-ui가 품은 `@vueuse/*`·`@floating-ui/vue`를 직접 import하면 번들 안 복사본과 갈린다.
- 테스트 하나의 시간 제한은 15초다 (`vitest.config.js` `testTimeout`, #278). 같은 PC에서 BE·하네스·다른 worktree 검증이 함께 돌 때 셸을 마운트하는 테스트가 기본 5초를 넘었다. 무거운 테스트는 필요한 부분만 마운트한다 (#343).
- API 모킹 예: `http.spec.js`처럼 `http.defaults.adapter`를 바꾸거나 `vi.mock('@/api/xxx')`를 쓴다.

## 명령어 (frontend 폴더에서)

| 목적        | 명령                                                                                                                                                                                                                        |
| ----------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 개발 서버   | `npm run dev` (http://localhost:5173, `/api`는 8080으로 프록시)                                                                                                                                                             |
| 단위 테스트 | `npm run test:unit -- --run`                                                                                                                                                                                                |
| 린트        | `npm run lint` (자동 수정) / `npm run lint:check` (검사만, CI·verify가 사용). oxlint는 `scripts/run-oxlint.mjs`로 부른다: 스마트 앱 컨트롤이 네이티브를 막는 PC는 Docker로, Docker도 없으면 건너뜀 (`docs/환경설정.md` 5절) |
| 빌드        | `npm run build`                                                                                                                                                                                                             |

루트에서 `node scripts/verify.mjs fe`를 쓰면 린트, 테스트, 빌드를 돌리고 실패만 요약해 준다.
Edit/Write 후에는 hook이 해당 파일에 Prettier를 자동 적용한다.
