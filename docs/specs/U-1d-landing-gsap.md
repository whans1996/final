# U-1d 랜딩 스크롤 연출 (GSAP)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #282) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | U-1d (U-1을 a 흐름 재생 / b 구조 그래프 Vue Flow / c 퀴즈·복습 보상 / d 랜딩 GSAP로 나눔, 11-29) · 화면 SC-01 |
| 우선순위 | T1 (기획서 7.4b, U-1 원래 범위 7.5절) |
| 영역 오너 | B 김준섭 |
| 관련 필수 요구사항 | 명세서 "확장"(재미 요소). 기획서 6절 U-1, 결정로그 11-25 UI(랜딩 = 세련, 모션은 학습 순간 집중, reduced-motion 준수) |
| 의존 spec | LP-1 랜딩 (DONE, PR #281: `LandingView`·절 컴포넌트), U-1a `useReducedMotion` |
| 관련 이슈 | 없음 |
| 승인 | 김준섭, 2026-11-30 |

## 1. 목적

LP-1 랜딩(SC-01)에 GSAP로 **세련된 스크롤 연출**을 더한다. 첫 화면에서는 히어로 제목의 핵심 구절에 형광펜이 칠해져 시그니처(형광펜)를 바로 보여 주고, 아래로 내리면 각 절이 한 번씩 떠오른다. 연출은 **얹는 것**이다: 글·버튼·샘플 조작은 연출이 없을 때(동작 줄이기, GSAP 로드 실패)도 LP-1과 똑같이 보이고 동작한다.

랜딩은 진입 청크에 정적으로 묶여 있다 (`router/index.js`가 `LandingView`를 바로 import). 그래서 GSAP는 랜딩이 마운트된 뒤 **동적 import**로 받고, 진입 청크에는 넣지 않는다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `it('AC3 첫 화면 안에 있는 절은 숨기지 않는다')`
>
> **연출 꺼짐** = `useReducedMotion()`이 true이거나 주소에 `?motion=off`가 있을 때. 이때는 GSAP를 import하지 않고, 모든 요소가 처음부터 최종 모습(형광펜 칠해짐, 절 보임)이다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 연출 켜짐, 로그아웃 | `/`를 열면 | 랜딩이 마운트된 뒤 `gsap`·`gsap/ScrollTrigger`를 **동적 import**로 한 번 받는다. `src`의 어느 파일도 `gsap`을 정적 import하지 않는다 (빌드 결과 진입 청크에 GSAP가 없다) |
| AC2 | 연출 켜짐 | 히어로가 그려지면 | 제목의 "내가 설명할 수 있게"에 형광펜(`highlight` 색 linear-gradient 배경, inline)이 **칠해지지 않은 상태로 시작**하고, GSAP를 받은 뒤 왼쪽 → 오른쪽으로 칠해진다 (`backgroundSize` `0% 100%` → `100% 100%`, 0.8초, 0.3초 지연. 줄바꿈되면 줄마다 칠해진다. inline 요소에는 `transform`이 먹지 않아 U-1a `replay-sweep`과 같은 방식, 11-30 사용자 선택). 배지·제목·보조 문구·버튼·특징 목록은 처음부터 보이고 움직이지 않는다 (한 번 그려진 뒤 사라지지 않음) |
| AC3 | 연출 켜짐 | 랜딩이 마운트되면 | 연출 대상 절(샘플 절 머리·샘플 본문, 학습 흐름, 공개 카드, 마무리, `data-reveal`)은 **첫 화면(뷰포트) 아래에 있는 것만** 숨긴다(`opacity` 0, `y` 24px). 이미 첫 화면 안에 있는 절은 숨기지 않고 그대로 둔다 |
| AC4 | AC3에서 숨긴 절 | 스크롤해 그 절이 화면 아래쪽 85% 선에 닿으면 | 한 번 떠오른다 (`opacity` 1, `y` 0, 0.6초, `power2.out`). 다시 올렸다 내려도 되풀이하지 않는다 (`once`). 학습 흐름 3단계는 단계마다 0.12초씩 차례로 떠오른다. 움직이는 속성은 `opacity`·`transform`(`y`)뿐이다 (예외: AC2 형광펜의 `backgroundSize`, 한 번만 도는 짧은 paint) |
| AC5 | 숨긴 절 안의 요소 | 키보드 Tab으로 포커스가 들어가거나, 히어로 "샘플 분석 보기"를 누르면 | 그 절(샘플 보기는 샘플 절)을 기다리지 않고 바로 다 보이게 한다 (LP-1 AC3의 스크롤·포커스 이동은 그대로). 포커스가 보이지 않는 요소에 머무르지 않는다 |
| AC6 | 공개 카드 절 | 카드 조회가 끝나면(성공·실패·0장으로 절 숨김) | 절 높이가 바뀌므로 `ScrollTrigger.refresh()`를 한 번 불러 아래 절(마무리)이 맞는 위치에서 떠오르게 한다. `LandingPopularConcepts`는 조회가 끝날 때 `settled` 이벤트를 낸다 (LP-1 AC13 동작은 그대로) |
| AC7 | 연출 꺼짐 (reduced-motion 또는 `?motion=off`) | `/`를 열면 | GSAP를 import하지 않는다. 형광펜은 처음부터 칠해져 있고 모든 절이 보이며 아무것도 움직이지 않는다. 열려 있는 동안 OS 동작 줄이기를 켜면 진행 중인 연출을 되돌려(`revert`) 모든 요소를 최종 모습으로 둔다 |
| AC8 | 연출 켜짐 | GSAP 동적 import가 실패하면 | 형광펜이 칠해지고 숨긴 절이 없다 (모두 보임). `console.error`를 남기지 않는다 (ui-check가 콘솔 에러로 센다). 샘플 조작·공개 카드 등 LP-1 기능은 그대로 동작한다 |
| AC9 | 연출 중 | 다른 화면으로 이동(랜딩 언마운트)하면 | 만든 트윈·ScrollTrigger를 모두 정리한다 (`gsap.context().revert()`). 언마운트 뒤 import가 늦게 끝나도 아무것도 만들지 않는다. 다시 `/`로 오면 처음부터 다시 연출한다 |
| AC10 | 1280px·375px, 라이트·다크 | `/?motion=off`를 열면 | LP-1 AC14와 같은 모습에 히어로 형광펜만 더해져 있다: 다크에서 형광펜 위 제목 글자가 읽히고, 375px에서 형광펜이 줄바꿈된 구절을 줄마다 따라 칠한다(`box-decoration-clone`), 페이지 가로 스크롤이 없다. `/`(연출 켜짐)도 콘솔 에러 0이다 (ui-verifier) |

## 3. API 계약

새 API·변경 없음. 서버를 부르지 않는다 (공개 카드 조회는 LP-1 그대로).

## 4. DB 변경

- Flyway: 없음
- 사용 테이블: 없음

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/` (`LandingView`, LP-1 그대로). 라우트·가드 변경 없음 |
| 새 의존성 (공통 파일, PR에 @whans1996 멘션) | `gsap` **3.15.1** (정확한 버전 고정, 다른 그래프·코드 라이브러리와 같은 방식) → `frontend/package.json`·`package-lock.json`. 라이선스는 GSAP Standard "no charge" license(상업 사용 포함 무료, ScrollTrigger 포함. https://gsap.com/standard-license) — 루트 `README.md` 기술 스택 줄에 `GSAP(랜딩 스크롤 연출)` 추가 |
| 새 파일 (B, `views/landing/`) | `useLandingMotion.js`: `useLandingMotion(rootRef, { enabled })` → `{ revealNow(el), refresh() }`. 마운트 뒤 `enabled`면 `Promise.all([import('gsap'), import('gsap/ScrollTrigger')])` → `gsap.registerPlugin` → `gsap.context`로 AC2~AC4 트윈을 만든다. 대상은 `rootRef` 안의 `[data-reveal]`(절)·`[data-reveal-item]`(차례 등장 항목)·`[data-highlight]`(형광펜). `focusin` 위임으로 AC5. `enabled`가 false로 바뀌면 `revert`(AC7), 언마운트 때 `revert`·늦은 import 무시(AC9), import 실패 시 최종 모습(AC8) |
| 고치는 B 컴포넌트 | `LandingView.vue`: `useReducedMotion()` + `route.query.motion === 'off'`로 `enabled` 계산, `useLandingMotion` 연결, 절 래퍼에 `data-reveal`, `showSample()`에서 `revealNow(샘플 절)`, `LandingPopularConcepts @settled` → `refresh()` · `LandingHero.vue`: 제목 핵심 구절을 형광펜(`data-highlight`, 연출 켜짐이면 `bg-size-[0%_100%]` 시작·꺼짐이면 칠해짐)으로 감싼다. `motion` prop(Boolean)을 받는다 · `LandingSteps.vue`: 단계 `li`에 `data-reveal-item` · `LandingPopularConcepts.vue`: 조회가 끝날 때(`finally`, 최신 요청일 때만) `settled` emit |
| A 파일 | 고치지 않는다 (`sample.json`·`QuizQuestion.vue`·`CodeViewer.vue`). 샘플 절 **안쪽**(코드 상자·탭·개념·퀴즈·코드 지도)은 연출 대상이 아니다. 절 단위로만 떠오른다 |
| 공통 컴포넌트·store | 변경 없음 |
| 형광펜 스타일 | inline `span`에 `bg-linear-to-r from-highlight to-highlight bg-no-repeat`, `rounded-sm`, `box-decoration-clone`(줄마다 둥근 모서리·배경). 칠해짐 `bg-size-[100%_100%]`, 연출 켜짐 시작 `bg-size-[0%_100%]`(GSAP가 inline 스타일로 덮어 칠한다). 모두 Tailwind 유틸리티 (`<style scoped>` 쓰지 않음) |
| 화면 점검 | ui-check는 전체 페이지 스크린샷을 스크롤 없이 찍어 연출 켜짐이면 아래 절이 숨은 채로 찍힌다. 그래서 모습 확인·산출물 스크린샷은 `/?motion=off`로, 콘솔 에러 확인은 `/`로 한다 (하네스 변경 없음) |

## 6. LLM (AI 기능만)

해당 없음.

## 7. 테스트 계획

GSAP는 `vi.mock('gsap')`·`vi.mock('gsap/ScrollTrigger')`로 대체해 `set`·`to`·`fromTo`·`context`·`ScrollTrigger.create`/`batch`·`refresh` 호출과 인자를 확인한다. 뷰포트 위치는 `getBoundingClientRect`·`innerHeight` 모의로 정한다. `matchMedia`는 U-1a·U-1c처럼 모의한다.

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `views/landing/__tests__/useLandingMotion.spec.js`(import 호출 1회) · `views/landing/__tests__/gsapImport.spec.js`(`src/**/*.{js,vue}`에 `from 'gsap'` 정적 import 없음, `latestRequestAdoption.spec.js` 방식의 소스 검사) · 구현 중 `npm run build` 결과에서 GSAP가 별도 청크인지 확인 | Vitest · 빌드 확인 |
| AC2 | `views/landing/__tests__/LandingHero.spec.js`(motion true면 `bg-size-[0%_100%]`·false면 칠해짐) · `useLandingMotion.spec.js`(형광펜 트윈 인자) | Vitest |
| AC3, AC4 | `useLandingMotion.spec.js` (첫 화면 안·아래 대상 구분, 트윈 인자 `once`·`start: 'top 85%'`·stagger 0.12, 속성이 opacity·transform뿐) | Vitest |
| AC5 | `useLandingMotion.spec.js`(`focusin` → 바로 보임, `revealNow`) · `LandingView.spec.js`(샘플 보기 → `revealNow(샘플 절)`) | Vitest |
| AC6 | `LandingPopularConcepts.spec.js`(성공·실패·0장에서 `settled` 1회, 늦은 응답은 내지 않음) · `LandingView.spec.js`(`settled` → `refresh`) | Vitest |
| AC7 | `useLandingMotion.spec.js`(enabled false면 import 없음, 켜짐 → 꺼짐 전환 시 `revert`) · `LandingView.spec.js`(reduced-motion·`?motion=off`면 꺼짐) | Vitest |
| AC8 | `useLandingMotion.spec.js` (import reject → 형광펜 칠해짐·숨김 없음, `console.error` 호출 없음) | Vitest |
| AC9 | `useLandingMotion.spec.js` (언마운트 → `revert`, 언마운트 뒤 resolve되는 import는 트윈을 만들지 않음) | Vitest |
| AC10 | ui-verifier `/?motion=off` 1280·375 × 라이트·다크 (형광펜·가로 스크롤), `/` 콘솔 에러 0 | ui-verifier |

LP-1 기존 테스트(`LandingView`·`landingSample`·`LandingQuiz`·`LandingPopularConcepts`·`sampleContract`)는 그대로 통과해야 한다 (jsdom은 `matchMedia`가 없어 연출 켜짐이지만 GSAP는 모의라 화면은 같다).

## 8. 범위 밖

- 샘플 절 고정(pin) 스크롤 스토리(스크롤에 따라 개념 1→3 형광펜) → 넣지 않는다 (11-30 사용자 선택, 샘플 상자 안 조작·모바일과 충돌)
- 히어로 글자 차례 등장 → 넣지 않는다 (11-30 사용자 선택, 첫 화면 깜빡임·스크립트 실패 시 빈 화면 위험)
- 샘플 절 안쪽 요소(코드 상자·탭·개념·퀴즈·코드 지도)의 개별 연출, 시차(parallax), 스크롤에 묶인 진행(scrub)
- 다른 화면(대시보드 등)의 GSAP 연출, 앱 전역 모션 토큰
- 라우트를 지연 로딩으로 바꾸는 것 (`router/index.js` 공통 파일, 이번엔 동적 import로 충분)
- 하네스(ui-check)에 reduced-motion 옵션 추가

## 9. 결정 필요

- 없음 (11-30 사용자 선택: 범위 = 히어로 형광펜 + 절 등장 + 학습 흐름 차례 등장, 히어로 글은 처음부터 보이고 형광펜만. 동적 import·`?motion=off`·지속 시간 값은 이 선택에서 따라 나온 기본값)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/U-1d-landing-gsap`
- [x] `gsap@3.15.1` 설치 (package.json·lock), README 기술 스택
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] FE 구현 (green)
- [x] 빌드 결과 GSAP 별도 청크 확인 (AC1)
- [x] ui-verifier 통과 (`/?motion=off` 데스크톱·모바일, 라이트·다크 + `/` 콘솔 에러 0)
- [x] reviewer 지적 사항 반영
- [x] 산출물 반영: 06 화면 설계서 SC-01 "현재 구현"에 연출 한 줄·스크린샷 교체(형광펜)
- [x] PR 본문 `Roadmap: U-1d`, 공통 파일(package.json·lock) @whans1996 멘션
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 후)
