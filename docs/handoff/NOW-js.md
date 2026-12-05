# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 21:22 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12a-common-parts

## 현재 기능

**WP-12a 공통 부품·확인창·떠나기 경고** · spec `docs/specs/WP-12a-common-parts.md` **APPROVED** (12-05 김준섭) · 로드맵 12/05~12/07, B→A 넘겨주기 12/07 · Opus/high
(12-05 WP-12를 WP-12a/WP-12b로 나눔, 기획서 7.8절 37. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC21 금지 목록 소스 검사 `src/__tests__/uiBans.spec.js` (도우미는 `src/__tests__/sourceScan.js`로 빼서 `tokens.spec.js`와 같이 씀). 5곳 고침: BaseButton·AsyncState 스피너, UserMenu·NotificationBell 깜빡이 → "불러오는 중", A 파일 AnalysisChangesTab Sparkles → Link2
- ✅ AC19 BaseButton `loadingLabel`(기본 "처리 중…", 원래 글자 invisible로 폭 유지), AsyncState 로딩 한 줄
- ✅ AC20 BaseBadge 글자 배지(rounded-sm 1px 선, danger 빨강·highlight 형광펜만), AC18 BaseTabs 글자 탭, AC15 ConfirmDialog `initialFocus`(danger면 취소)·이중선 제거
- 이번 세션 목표: AC21·AC19 → AC20 BaseBadge → AC18 BaseTabs → AC15 ConfirmDialog → 새 부품(AC1~AC12)

## 바로 다음 할 일
1. AC1·AC2 `components/common/RowList.vue`·`RowItem.vue` + `__tests__/RowList.spec.js` (상태 클래스 bg-primary-soft·active:bg-border·selected 왼쪽 3px 줄·aria-current, loading/error/empty 한 줄)
2. AC3·AC4 `StepRail.vue` (■□ 모양, aria-current="step", ←→, 움직임 1 + useReducedMotion), AC5 `ScenarioTabs.vue`
3. AC6~AC8 `FactLine`·`EvidenceMark`·`Kbd`, AC9~AC11 `BasePopover`·`Disclosure`, AC12 `hl-sweep`, AC13·AC14 `useHotkeys`, AC16·AC17 `useLeaveGuard`

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (`~/.vibenote/.env`의 ADMIN_BOOTSTRAP_EMAIL). A 테스트의 환경 의존
- WP-12a PR 본문: `Roadmap: WP-12a`, `Closes #385`, 공통·A 파일(`AnalysisChangesTab`·`ChallengeJoinPanel`·`AdminChallengeListView`·`BaseTabs`·`BaseButton`·`AsyncState`·`ConfirmDialog.spec`·`sourceScan.js`·`uiBans.spec.js`) @whans1996 멘션
- `ConfirmDialog.spec` AC12 한 줄: loading 중 확인 버튼을 `[data-loading-label]`로 찾게 바꿈 (AC19로 글자가 바뀜)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
