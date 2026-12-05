# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 22:16 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편** · 브랜치 `feature/WP-12b-shell` · spec 아직 없음 (`/spec WP-12b`부터) · 로드맵 **12/06~12/08** (12-05 WP-12a 조기 완료로 이틀 당김) · Opus/high
(WP-12a는 PR #390 12-05 머지 ✅ · B→A 넘겨주기 `handoff` #392. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ WP-12a PR #390 머지 (AC1~AC24, reviewer 반드시 3·권장 8 반영, CI 초록, Codex ✅ 2e1b18f)
- ✅ 완료 표시는 머지 뒤라 이 브랜치 첫 커밋으로: spec DONE, 로드맵 WP-12a 12/05·WP-12b 12/06~12/08·넘겨주기 12/05, WBS·간트, 기획서 7.8절 37, 결정로그, `handoff` #392(A에게)

## 바로 다음 할 일
1. `/clear` → `/spec WP-12b` (로드맵 WP-12b 행, `docs/specs/WP-12a-common-parts.md` 8절 "범위 밖"이 WP-12b 범위: B2 메뉴 3묶음·⌘K 명령창, `?` 단축키 도움말(`registeredHotkeys()`), N6, N15, U5, U7, U13(`RowList` 상태 적용 4곳), U19 `BoardTabs`→`BaseTabs`, U20 375px 헤더 검색, B4 지원 스택 + 랜딩 히어로 자동 투어(시연 장면 1 필수), R11 OG)
2. 관련 이슈 #368(WP-12)은 WP-12b PR에서 `Closes #368`
3. 그 외 없음

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`. push 검증 중에는 작업 트리를 고치지 않는다
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (`~/.vibenote/.env`의 ADMIN_BOOTSTRAP_EMAIL). A 테스트의 환경 의존
- 이 브랜치는 `origin/develop`을 추적하게 만들어졌다 → 첫 push는 `git push -u origin feature/WP-12b-shell`
- local DB에 ui-verifier가 만든 임시 계정(`ui12a…@example.com`)이 남아 있다
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
