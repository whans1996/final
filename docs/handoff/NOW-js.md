# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 21:37 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12a-common-parts

## 현재 기능

**WP-12a 공통 부품·확인창·떠나기 경고** · spec `docs/specs/WP-12a-common-parts.md` **APPROVED** (12-05 김준섭) · 로드맵 12/05~12/07, B→A 넘겨주기 12/07 · Opus/high
(12-05 WP-12를 WP-12a/WP-12b로 나눔, 기획서 7.8절 37. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC21 금지 목록 `src/__tests__/uiBans.spec.js`(도우미 `sourceScan.js`), AC19 스피너 없는 로딩, AC20 글자 배지, AC18 글자 탭, AC15 확인창 첫 포커스
- ✅ AC1~AC12 새 부품 `RowList`·`RowItem`·`StepRail`·`ScenarioTabs`·`FactLine`·`EvidenceMark`·`BaseKbd`·`BasePopover`·`BaseDisclosure` + main.css `motion-rail-*`·`hl-sweep`(동작 줄이기 분기), `/dev/components` 예시
- ✅ AC13·AC14 `composables/useHotkeys.js`(`registeredHotkeys`·`isMac`), AC16·AC17 `composables/useLeaveGuard.js` + `PostWriteView` 적용 (window.confirm 대체)
- 이름 바꿈: `Kbd`→`BaseKbd`, `Disclosure`→`BaseDisclosure` (ESLint 한 단어 규칙, spec 9절에 적음)

## 바로 다음 할 일
1. AC22 `frontend/CLAUDE.md`: "금지 목록"(확장 계획 2부 "피할 것" + 움직임 "넣지 않는 것", `uiBans.spec.js`가 막는 것 표시)·새 부품 9개·`useHotkeys`·`useLeaveGuard`·`hl-sweep` 쓰는 법 한 줄씩, 공통 UI 컴포넌트 줄의 BaseButton `loadingLabel`·ConfirmDialog `initialFocus` 반영
2. AC23(나중) `PostAttachment` 칩·`UserMenu` 메뉴 상자 이중선, AC24(나중) `ChallengeJoinPanel`·`AdminChallengeListView` → ConfirmDialog
3. 화면 설계서 2-1절 공통 부품, ui-verifier(`/dev/components` 라이트·다크·375px, `/community/write` 떠나기), `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`. push 검증 중에는 작업 트리를 고치지 않는다 (작업 트리를 검사한다)
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (`~/.vibenote/.env`의 ADMIN_BOOTSTRAP_EMAIL). A 테스트의 환경 의존
- WP-12a PR 본문: `Roadmap: WP-12a`, `Closes #385`, 공통·A 파일(`AnalysisChangesTab`·`BaseTabs`·`BaseButton`·`AsyncState`·`ConfirmDialog`·`BaseBadge`·새 common 부품·composable·`sourceScan.js`·`uiBans.spec.js`, AC24면 `ChallengeJoinPanel`·`AdminChallengeListView`) @whans1996 멘션
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
