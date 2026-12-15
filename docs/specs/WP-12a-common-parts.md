# WP-12a 공통 부품·확인창·떠나기 경고 (UI v2)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #390, 12-05 머지) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-12a (WP-12를 둘로 나눈 앞쪽, 뒤쪽 셸은 WP-12b) |
| 우선순위 | T1 (트랙 B, 12-04 확장 계획) |
| 영역 오너 | B 김준섭 |
| 관련 필수 요구사항 | ⑬ (화면 품질·접근성) |
| 의존 spec | UV-1 (v2 토큰, DONE), F-29a (공통 컴포넌트·토큰 구조) |
| 관련 이슈 | #368 (WP-12, WP-12b PR에서 닫음), #385 (WP-2 넘겨받기, 이 PR에 `Closes #385`) |
| 승인 | 김준섭 2026-12-05 |

> **12-15 NU-1a로 금지 목록이 개정되었다.** 반경·그림자·움직임 규칙과 "허용으로 바뀐 것"(CSS 3D, 포인터 기울기, 빛 점 하나 반복, 카드 2·3열)은 `docs/specs/NU-1-new-ui-question-path.md` 5.4절과 `frontend/CLAUDE.md` "금지 목록"이 정본이다. 새로 막는 것: 빛 점 keyframes(`vn-glow-dot`·`vn-ring`) 밖의 무한 반복 (`uiBans.spec.js`).

## 1. 목적

UI v2 토큰(UV-1)만으로는 화면 구조가 그대로다. A의 화면 WP(WP-4 12/06~, WP-7 12/09~, WP-5·WP-9 12/11~)가 같은 모양·같은 키로 화면을 만들 수 있도록 **공통 부품 8개, 단축키 composable, 확인창·떠나기 경고, 금지 목록**을 먼저 만들어 12/07에 넘긴다 (12-05 PR #390 머지로 12/05에 넘김, `handoff` #392) (기획서 7.8절 36 "공통 FE 부품 B", 확장 계획 2부 "UI 개편 · 인터랙션").
근거: `docs/점검/2026-12-04-확장계획.md` 2부 "UI 개편"(8원칙·피할 것·움직임·인터랙션·공통 부품 상태·키보드 지도), 로드맵 WP-12 행, UV-1 spec 8절(넘어온 일).

**필수/나중** (기획서 7.8절 1. 필수 = 시연 6장면에 나오는 것·O-1a에 필요한 것): 시연 장면 3(선로·■□·사실 한 줄·팝오버·수준 탭)·4(퀴즈 1~4 키·키캡)·5(자소서 ■◩□ 라벨·떠나기 경고)에 쓰이는 부품은 **필수**, 낮음 항목(N16)과 넘어온 시각 정리 일부는 **나중**이다. 12/14에 남은 나중 항목만 T2로 간다. 각 AC 끝에 표시한다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `it('AC3 지나온 정거장은 ■, 지금은 큰 ■, 남은 곳은 □로 그린다', …)`
> 공통: 모든 새 부품은 `components/common/`에 두고, 토큰 클래스만 쓰며(`tokens.spec.js`), 라이트·다크 모두 `/dev/components`에 예시가 있다. 동작 줄이기(`useReducedMotion`)가 켜지면 움직임 없이 최종 상태로 바로 바뀐다.

### 2.1 공통 부품

| ID | Given | When | Then | 구분 |
|---|---|---|---|---|
| AC1 | `RowList` + `RowItem`(선으로 나눈 행 목록, `as`·`to`·`selected`·`disabled`·`disabledReason`) | 항목을 그리면 | 각 행은 아래 1px `border` 선으로만 나뉘고 반경 0·그림자 없음이다. 상태: 마우스 올림 바탕 `bg-primary-soft`(#F5F5F5), 누름 `bg-border`(#E5E5E5, 위치·크기 그대로), `:focus-visible`만 2px 잉크 테두리, `selected`는 왼쪽 3px 잉크 줄 + 굵게 + `aria-current="true"`, `disabled`는 글자 40% + `disabledReason` 한 줄(클릭·이동 안 함). `to`가 있으면 RouterLink다 | 필수 |
| AC2 | `RowList`에 `loading`·`error`·`empty` 상태가 주어지면 | 그리면 | 로딩은 "불러오는 중" 한 줄(스피너·깜빡이 없음), 오류는 빨간 글자 한 줄 + "다시 시도" 버튼(`@retry`), 빈 목록은 `emptyMessage` 한 줄이다 (U13의 모양을 여기서 정하고, 화면 적용은 WP-12b) | 필수 |
| AC3 | `StepRail`(선로 단계 표시, `steps=[{ key, label }]`, `v-model` 지금 단계) | 그리면 | 정거장이 선 하나로 이어지고 지나온 곳 ■(작게), 지금 큰 ■, 남은 곳 □이다. 지금 정거장은 `aria-current="step"`, 각 정거장의 접근 이름은 "단계 3/6 매퍼(지금)"처럼 순서·이름·상태를 읽는다. 색이 아니라 모양으로 구분한다 | 필수 |
| AC4 | `StepRail`에 포커스가 있을 때 | 정거장을 누르거나 ←·→를 누르면 | `update:modelValue`로 그 단계(첫·끝에서 멈춤)를 내보낸다. 움직임 1: 지나온 선이 왼→오로 0.2초 칠해지고 새 정거장 ■가 0.75→1배로 0.18~0.3초에 커진다 (ease-out). 동작 줄이기면 바로 바뀐다 | 필수 |
| AC5 | `ScenarioTabs`(시나리오 목록, `items=[{ value, label, meta? }]`, `v-model`) | 그리면·↑↓를 누르면 | 세로 목록이고 지금 것은 왼쪽 3px 잉크 세로줄 + 굵게 + `aria-selected`다. ↑↓·Home·End로 포커스가 옮겨 가고 Enter·Space(또는 클릭)로 고른다. `meta`(예: "파일 4")는 고정폭 글꼴 흐린 글자다 | 필수 |
| AC6 | `FactLine`(사실 한 줄, `items=[{ label, value }]`) | 그리면 | `<dl>` 한 줄에 `파일 4  SQL 1회  응답 201 Created  단계 3/6`처럼 고정폭 글꼴(`font-mono`)로 나열하고 좁은 화면에서는 줄을 바꾼다. 숫자 타일·상자·아이콘이 없다 | 필수 |
| AC7 | `EvidenceMark`(`kind` = `code` ■ 코드로 확인 · `partial` ◩ 일부 · `ai` □ AI 해석 · `guess` 추정 · `none` – 코드로 확인 불가, `label`로 글자만 바꿈) | 그리면 | 기호와 글자가 늘 함께 나오고(기호만 쓰지 않음) 기호는 `aria-hidden`, 글자가 읽힌다. 색을 쓰지 않는다(잉크·흐린 글자만). 자소서는 `label`로 "확인됨·일부·못 찾음"을 쓴다 | 필수 |
| AC8 | `BaseKbd`(키캡, `keys=['Ctrl','K']`) | 맥(`navigator.platform`·`userAgentData`가 Mac)에서·그 밖에서 그리면 | `<kbd>` 고정폭 글꼴 1px 선 상자로 그리고, `Ctrl`은 맥에서 `⌘`, 그 밖에서 `Ctrl`로 보인다. 접근 이름은 "Command K"·"Ctrl K"다 | 필수 |
| AC9 | `BasePopover`(Reka Popover, `#trigger`·기본 슬롯) | 640px 이상에서 열고 Esc·바깥 클릭하면 | 트리거 근처에 1px 잉크 선 상자로 뜨고(그림자 없음) 닫히면 포커스가 트리거로 돌아간다 | 필수 |
| AC10 | `BasePopover` | 640px 미만에서 열면 | 아래에서 올라오는 시트(Reka Dialog, 포커스 가둠·Esc·덮개 클릭으로 닫힘)로 열리고 시트 안 누를 수 있는 요소는 44px 이상이다 | 필수 |
| AC11 | `BaseDisclosure`(펼침, Reka Collapsible, `label`·`v-model:open`) | 버튼을 누르면 | 바로 아래에 내용이 펼쳐지고 버튼은 `aria-expanded`와 ▸/▾ 모양으로 상태를 알린다. 페이지 이동·덮개가 없다 | 필수 |
| AC12 | 형광펜 칠하기 클래스(`main.css`의 `hl-sweep`, 줄마다 `--hl-delay`) | 코드 줄에 붙이면 | 움직임 2: `highlight-line` 바탕이 왼→오로 0.25초 칠해지고 줄마다 0.08초씩 늦는다. 동작 줄이기면 칠해진 채로 나온다. A의 WP-5 워크스페이스가 이 클래스를 쓴다 | 필수 |

### 2.2 단축키·확인창·떠나기 경고 (B8)

| ID | Given | When | Then | 구분 |
|---|---|---|---|---|
| AC13 | `useHotkeys({ '[': fn, 'ArrowRight': fn, 'Mod+k': fn }, { label })`를 쓴 화면 | 키를 누르면 | 그 처리기를 부른다. 입력창(`input`·`textarea`·`select`·`contenteditable`)에 포커스가 있으면 한 글자·화살표 단축키는 무시하고 `Mod+` 조합과 Esc만 받는다. IME 조합 중(`isComposing`)이면 무시한다. 화면을 떠나면 해제된다 | 필수 |
| AC14 | 여러 화면이 `useHotkeys`에 `label`(예: "이전·다음 단계")을 주면 | 등록 목록을 읽으면 | `registeredHotkeys()`가 지금 살아 있는 키·설명 목록을 준다 (WP-12b의 `?` 도움말이 이 목록을 그린다) | 필수 |
| AC15 | `ConfirmDialog`에 `danger`(또는 새 prop `initialFocus="cancel"`)를 주면 | 열면 | 처음 포커스가 취소 버튼이다 (되돌릴 수 없는 동작을 Enter로 바로 실행하지 않게). 그 밖에는 지금처럼 확인 버튼이다. 테두리는 1px 잉크 선 하나이고 `shadow-2`와 `border`가 겹친 이중선이 없다 | 필수 |
| AC16 | `useLeaveGuard(dirty)`를 쓴 화면에서 `dirty`가 참일 때 | 앱 안 다른 화면으로 가면 | `ConfirmDialog`("작성 중인 내용이 사라져요" · 머물기 / 떠나기)가 뜨고, 머물기면 이동이 취소되어 화면·입력이 그대로이고(셸도 그대로, `App.vue` aborted 처리), 떠나기면 이동한다. `dirty`가 거짓이면 묻지 않는다 | 필수 |
| AC17 | 같은 상태에서 | 새로고침·탭 닫기를 하면 | `beforeunload`로 브라우저 기본 경고가 뜬다. 저장 성공 뒤(`dirty` 거짓) 이동·새로고침에는 묻지 않는다. 적용: 커뮤니티 글쓰기·수정(`PostWriteView`). A의 자소서(WP-9)가 같은 composable을 쓴다 | 필수 |
| AC18 | `BaseTabs` | 그리면 | v2 글자 탭이다: 지금 탭은 잉크 글자 + 2px 잉크 밑줄 + 굵게, 나머지는 흐린 글자, 상자·바탕색 없음. ←→ 키 이동은 지금처럼 Reka가 맡는다 | 필수 |

### 2.3 v2 정리·금지 목록

| ID | Given | When | Then | 구분 |
|---|---|---|---|---|
| AC19 | `BaseButton loading` | 그리면 | 스피너 없이 글자만 `loadingLabel`(기본 "처리 중…")로 바뀌고 버튼 폭은 그대로다(`aria-busy`). `AsyncState` 로딩도 스피너 없이 "불러오는 중" 한 줄이다 | 필수 |
| AC20 | `BaseBadge` | 그리면 | 알약(`rounded-full`)·색 점 없이 반경 2px 1px 선 글자 배지다. `neutral`·`primary`는 잉크 선, `danger`만 빨간 글자, `highlight`는 형광펜 바탕 + `on-highlight` 글자. `success`·`warning`·`info`는 잉크 선 + 글자로만 구분한다(색 바탕 없음). 상태 배지를 쓰는 화면이 글자로 상태를 이미 말하는지 확인한다 | 필수 |
| AC21 | 금지 목록 소스 검사 `src/__tests__/uiBans.spec.js` | `src`(테스트 제외)를 읽으면 | 다음이 하나도 없다: `animate-pulse`·`animate-bounce`·`animate-ping`·`animate-spin`(스피너·깜빡이), `bg-clip-text`(그라데이션 글자), `hover:-translate-*`·`hover:scale-*`(들어 올림), `drop-shadow`(발광), lucide `Sparkles`(반짝이 아이콘). 지금 있는 6곳(`AsyncState`·`BaseButton` 스피너, `UserMenu`·`NotificationBell` 깜빡이, `AnalysisChangesTab` Sparkles)을 고친다. 문자열·주석 속 단어로 거짓 통과·실패하지 않는다 | 필수 |
| AC22 | `frontend/CLAUDE.md` | 읽으면 | "금지 목록"(확장 계획 2부 "피할 것" + 움직임 "넣지 않는 것")과 새 공통 부품 8개·`useHotkeys`·`useLeaveGuard`의 쓰는 법 한 줄씩이 있고, 어느 것을 `uiBans.spec.js`가 자동으로 막는지 표시한다 | 필수 |
| AC23 | `PostAttachment` 언어·수준 칩, `UserMenu` 메뉴 상자 | 그리면 | 칩은 `bg-bg` 상자 안에서도 보이게 1px 선 칩이고, 메뉴 상자는 1px 잉크 선 하나다(이중선 없음) (UV-1에서 넘어온 일) | 나중 |
| AC24 | `ChallengeJoinPanel` 참여 취소, `AdminChallengeListView` 삭제의 직접 만든 대화상자 (N16) | 열면 | `ConfirmDialog`(AC15 취소에 처음 포커스)로 바뀌어 포커스가 대화상자 안에 갇히고 Esc로 닫히며 닫힌 뒤 연 버튼으로 돌아간다. 기존 테스트의 동작(제목·문구·버튼 이름)은 그대로다 | 나중 |

## 3. API 계약

없음 (FE만). `docs/api/openapi.json` 변경 없음.

## 4. DB 변경

- Flyway: 없음

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 새 화면 없음. `/dev/components`(개발 서버 전용 갤러리)에 새 부품 예시 |
| 새 컴포넌트 | `components/common/`: `RowList.vue`·`RowItem.vue`·`StepRail.vue`·`ScenarioTabs.vue`·`FactLine.vue`·`EvidenceMark.vue`·`BaseKbd.vue`·`BasePopover.vue`·`BaseDisclosure.vue` |
| 새 composable | `composables/useHotkeys.js`(`useHotkeys`·`registeredHotkeys`·`isMac`), `composables/useLeaveGuard.js` |
| 바꾸는 공통 | `BaseButton`·`AsyncState`·`BaseBadge`·`BaseTabs`·`ConfirmDialog`, `assets/main.css`(`hl-sweep`·움직임 1 키프레임, 동작 줄이기 분기) |
| 바꾸는 화면 | `PostWriteView`(떠나기 경고), `UserMenu`·`NotificationBell`(깜빡이 → "불러오는 중"), `PostAttachment`(칩), A 파일 `AnalysisChangesTab`(Sparkles 아이콘 교체)·`ChallengeJoinPanel`·`AdminChallengeListView`(N16) — A 파일·공통 파일은 PR "공통 코드 변경"에 이유를 적고 @whans1996 멘션 |
| store·API | 없음 |
| 상태별 UI | `RowList` 로딩·빈 목록·오류(AC2), `BaseButton`·`AsyncState` 로딩(AC19) |
| 배포 CSP | `index.html` 인라인 스크립트를 바꾸지 않는다 (바꾸면 `deploy/Caddyfile` 해시, #385) |

부품 상태 값은 확장 계획 2부 "공통 부품 상태" 표를 따른다. 마우스 올림 #F5F5F5는 토큰 `primary-soft`(다크 #2a2a2a)와 같고, 누름 #E8E8E8은 맞는 토큰이 없어 가장 가까운 `border`(#E5E5E5, 다크 #2E2E2E)를 쓴다. 새 토큰·리터럴 색은 만들지 않는다. 형광펜은 상태 표시에 쓰지 않는다 (8원칙 4).

## 6. LLM (AI 기능만)

해당 없음.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `components/common/__tests__/RowList.spec.js` | Vitest |
| AC3·AC4 | `components/common/__tests__/StepRail.spec.js` (동작 줄이기 분기 포함) | Vitest |
| AC5 | `components/common/__tests__/ScenarioTabs.spec.js` | Vitest |
| AC6·AC7·AC8 | `FactLine.spec.js`·`EvidenceMark.spec.js`·`BaseKbd.spec.js` (맥/그 밖 플랫폼 바꿔 끼움) | Vitest |
| AC9·AC10 | `BasePopover.spec.js` (`matchMedia` 640 바꿔 끼움) | Vitest |
| AC11 | `BaseDisclosure.spec.js` | Vitest |
| AC12 | `assets/__tests__/tokens.spec.js`에 `hl-sweep`·`prefers-reduced-motion` 분기 검사 추가 | Vitest (CSS 소스) |
| AC13·AC14 | `composables/__tests__/useHotkeys.spec.js` | Vitest |
| AC15 | `ConfirmDialog.spec.js` (기존에 추가) | Vitest |
| AC16·AC17 | `composables/__tests__/useLeaveGuard.spec.js`(라우터 + 머물기·떠나기·beforeunload), `PostWriteView.spec.js` | Vitest |
| AC18·AC19·AC20 | `BaseTabs`·`BaseButton`·`AsyncState`·`BaseBadge` 기존 spec에 추가 | Vitest |
| AC21 | `src/__tests__/uiBans.spec.js` | Vitest (소스 검사) |
| AC22 | 리뷰 확인 (문서) | - |
| AC23·AC24 | `PostAttachment`·`UserMenu`·`ChallengeJoinPanel`·`AdminChallengeListView` 기존 spec | Vitest |
| 화면 | `ui-verifier`: `/dev/components` 라이트·다크·375px, `/community/write` 떠나기 경고, 커뮤니티·챌린지 상세 | Playwright |

## 8. 범위 밖

- 셸 개편 → **WP-12b** (12/08~12/10): B2 메뉴 3묶음·⌘K 명령창, `?` 단축키 도움말(AC14 목록을 그림), N6 화면 조각 로드 실패, N15 탭 제목·포커스·scrollBehavior, U5 "← 돌아가기", U7 도움말·FAQ(문의는 커뮤니티 자유 게시판 글쓰기로), U13 목록 화면 4곳에 AC2 적용, U19 `BoardTabs` → `BaseTabs`, U20 375px 헤더 검색 줄, B4 지원 스택 + 랜딩 히어로 샘플 코드 지도 자동 투어(시연 장면 1, 필수), R11 OG 미리보기
- **A WP로 넘김** (12-05 사용자 결정): U19 분석 결과 탭 화살표 키 → WP-5 E1(탭을 선로 하나로 합침), U20 퀴즈 점수 `aria-live` → WP-7(퀴즈 예측 → 공개 개편)
- 워크스페이스·퀴즈·복습·자소서·대시보드 화면 자체 (A WP-4·5·7·9·10). 이 spec은 부품만 준다
- 되돌리기 알림(삭제 뒤 5초, 원칙 3)은 처음 쓰는 WP-7 U9가 만든다. 두 곳 이상에서 쓰면 공통으로 옮긴다
- 상태 색 값 자체(UV-1 5.2절 그대로), Shiki 구문 색, `<style scoped>`가 남은 화면의 구조 정리
- RewardBurst 폭죽·랜딩 GSAP 연출 다시 보기 (WP-12b 랜딩 투어에서 판단)
- `rounded-full`은 아바타·진행 막대에 정당하게 쓰여 소스 검사로 막지 않는다 (배지만 AC20)

## 9. 결정 필요

- (없음. 12-05 질문 4개 반영: WP-12를 WP-12a/WP-12b로 나눔, U19 분석 탭·U20 퀴즈는 A WP로, 랜딩 자동 투어는 WP-12b 필수, U7 문의는 커뮤니티 글쓰기)
- 구현 중 정함 (12-05 `/implement`): `Kbd`·`Disclosure`는 ESLint `vue/multi-word-component-names`(한 단어 이름은 HTML `<kbd>`와 겹친다)에 걸려 기존 `Base*` 관례대로 **`BaseKbd`·`BaseDisclosure`**로 이름만 바꿨다. `EvidenceMark` `guess`(추정)의 기호는 표에 없어 `?`로 정했다. `useLeaveGuard`는 화면이 RouterView 밖에서 떠도(테스트) 동작하게 `onBeforeRouteLeave` 대신 `router.beforeEach`(경로가 바뀌는 이동만)를 쓴다. `RowItem`·`ScenarioTabs`의 선택 상태는 5절대로 확장 계획 "공통 부품 상태" 표의 바탕 #F5F5F5(`bg-primary-soft`)도 더했다. PR 리뷰: AC9의 "바깥 클릭하면 포커스가 트리거로"는 Reka 비모달 팝오버 기본대로 **Esc는 트리거로, 바깥 클릭은 누른 곳으로** 간다(누른 곳에서 포커스를 빼앗지 않는 쪽이 접근성에 맞다). `useHotkeys`는 이미 처리된 키·열린 대화상자·메뉴 안의 키를 받지 않고 글자 키를 `event.code`로도 맞춘다. `BaseKbd`의 접근 이름은 `aria-label` 대신 sr-only 글자다

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/WP-12a-common-parts`
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] FE 구현 (green)
- [x] `frontend/CLAUDE.md` 금지 목록·부품 사용법 (AC22)
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크. 12-05 문제 0건, `/community/write` 머물기·떠나기 확인)
- [x] reviewer 지적 사항 반영 (반드시 3·권장 8, Codex ✅ 2e1b18f)
- [x] 산출물 반영 (화면 설계서 2-1절 공통 부품, SC-16 떠나기 경고. 스크린샷은 ui-verifier 뒤)
- [x] PR 본문 `Roadmap: WP-12a`, `Closes #385`, 공통·A 파일 @whans1996 멘션
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 후)
