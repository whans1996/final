# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 21:45 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12a-common-parts

## 현재 기능

**WP-12a 공통 부품·확인창·떠나기 경고** · spec `docs/specs/WP-12a-common-parts.md` **APPROVED** (12-05 김준섭) · 로드맵 12/05~12/07, B→A 넘겨주기 12/07 · Opus/high
(12-05 WP-12를 WP-12a/WP-12b로 나눔, 기획서 7.8절 37. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC1~AC24 전부 green (필수 22 + 나중 2). FE 테스트 전체·린트·빌드 통과
- ✅ 새 부품 9개·`useHotkeys`·`useLeaveGuard`·`hl-sweep`, `PostWriteView` 떠나기 경고, AC24 `ChallengeJoinPanel`·`AdminChallengeListView` → ConfirmDialog
- ✅ AC22 `frontend/CLAUDE.md` 금지 목록·쓰는 법, 화면 설계서 2-1절·SC-13·SC-16·관리자 챌린지 반영
- 이름 바꿈: `Kbd`→`BaseKbd`, `Disclosure`→`BaseDisclosure` (ESLint 한 단어 규칙, spec 9절)

## 바로 다음 할 일
1. ui-verifier: FE dev 서버(`cd frontend && npm run dev`) + BE(local) 띄우고 `/dev/components` 라이트·다크·375px, `/community/write` 떠나기 확인창, 커뮤니티 상세(첨부 칩), 챌린지 상세(참여 취소) → 스크린샷을 `docs/산출물/screens/WP-12a-*.png`로 화면 설계서 2-1절에
2. `/pr-review` (reviewer·contract-checker는 API 변경 없음), PR 본문 아래 주의 참고
3. 로드맵 WP-12a 끝 날짜(머지일)·WBS·간트는 `/pr-review` 완료 표시 커밋에서

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`. push 검증 중에는 작업 트리를 고치지 않는다 (작업 트리를 검사한다)
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (`~/.vibenote/.env`의 ADMIN_BOOTSTRAP_EMAIL). A 테스트의 환경 의존
- WP-12a PR 본문: `Roadmap: WP-12a`, `Closes #385`, 공통·A 파일 @whans1996 멘션 — A 파일 `AnalysisChangesTab`(Sparkles→Link2)·`ChallengeJoinPanel`·`AdminChallengeListView`(N16), 공통 `BaseButton`·`AsyncState`·`BaseBadge`·`BaseTabs`·`ConfirmDialog`·`UserMenu`·`NotificationBell`·main.css·새 common 부품·composable·`sourceScan.js`·`uiBans.spec.js`. BaseBadge가 잉크 선으로 바뀌어 A 화면 상태 배지 색이 사라짐(글자로 상태를 말하는지 확인함)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
