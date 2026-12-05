# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 22:08 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12a-common-parts

## 현재 기능

**WP-12a 공통 부품·확인창·떠나기 경고** · spec `docs/specs/WP-12a-common-parts.md` **APPROVED** (12-05 김준섭) · 로드맵 12/05~12/07, B→A 넘겨주기 12/07 · Opus/high
(12-05 WP-12를 WP-12a/WP-12b로 나눔, 기획서 7.8절 37. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC1~AC24 전부 green (필수 22 + 나중 2). FE 테스트 전체·린트·빌드 통과
- ✅ 새 부품 9개·`useHotkeys`·`useLeaveGuard`·`hl-sweep`, `PostWriteView` 떠나기 경고, AC24 `ChallengeJoinPanel`·`AdminChallengeListView` → ConfirmDialog
- ✅ AC22 `frontend/CLAUDE.md` 금지 목록·쓰는 법, 화면 설계서 2-1절·SC-13·SC-16·관리자 챌린지 반영
- ✅ ui-verifier 문제 0건 (스크린샷 `docs/산출물/screens/WP-12a-*.png` 6장, 커밋 cbdfe4c, 아직 push 안 함)
- ✅ `/pr-review`: verify all 통과(알려진 ProdProfileApiTest만), reviewer 반드시 3(useHotkeys 겹침·시트 링크 44px·BaseKbd 접근 이름)·권장 8 반영
- 🔨 PR 만들기: 설명 `.harness/pr-WP-12a.md`(스크린샷 자리 `SCREENSHOTS_PLACEHOLDER`)

## 바로 다음 할 일
1. (끝남) 리뷰 반영 커밋 `fix(WP-12a): … (리뷰)`
2. push → `node scripts/pr-screens.mjs`로 스크린샷 Markdown을 만들어 `.harness/pr-WP-12a.md`의 `SCREENSHOTS_PLACEHOLDER` 자리에 넣고 `node scripts/roadmap.mjs --check-body .harness/pr-WP-12a.md`
3. 사용자 확인 뒤 `gh pr create --base develop --title "feat(WP-12a): 공통 부품·확인창·떠나기 경고" --body-file .harness/pr-WP-12a.md` → `gh pr checks` → Codex 루프(`node scripts/codex-review.mjs <PR> --request --wait --status`, 백그라운드)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`. push 검증 중에는 작업 트리를 고치지 않는다 (작업 트리를 검사한다)
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (`~/.vibenote/.env`의 ADMIN_BOOTSTRAP_EMAIL). A 테스트의 환경 의존
- WP-12a PR 본문: `Roadmap: WP-12a`, `Closes #385`, 공통·A 파일 @whans1996 멘션 — A 파일 `AnalysisChangesTab`(Sparkles→Link2)·`ChallengeJoinPanel`·`AdminChallengeListView`(N16), 공통 `BaseButton`·`AsyncState`·`BaseBadge`·`BaseTabs`·`ConfirmDialog`·`UserMenu`·`NotificationBell`·main.css·새 common 부품·composable·`sourceScan.js`·`uiBans.spec.js`. BaseBadge가 잉크 선으로 바뀌어 A 화면 상태 배지 색이 사라짐(글자로 상태를 말하는지 확인함)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
