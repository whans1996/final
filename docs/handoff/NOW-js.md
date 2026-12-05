# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 21:01 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UV-1-ui-v2-tokens

## 현재 기능

**UV-1 UI v2 토큰 교체** · 브랜치 `feature/UV-1-ui-v2-tokens` · spec `docs/specs/UV-1-ui-v2-tokens.md` **DONE (PR #388)** · 로드맵 12/05~12/05 (하루 당김), B→A 넘겨주기 12/05 `handoff` #389
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3 끝나 push됨, AC4는 12/14 동결 뒤. 그 브랜치 NOW에 상세)

## 진행
- ✅ AC1~AC10, reviewer 반드시 1 + 권장 3 반영 (7707121)
- ✅ PR #388: CI 초록(BE는 변경 없어 건너뜀), Codex ✅ eefa993 (재리뷰 0회)
- ✅ 완료 표시: spec DONE, 로드맵·WBS·간트 UV-1 12/05, 넘겨주는 시점 12/06 → 12/05, 결정로그·기획서 7.8절 36, A에게 `handoff` #389

## 바로 다음 할 일
1. **사람이 GitHub에서 PR #388 머지** (CI 초록 + Codex ✅). 머지 전 상대 PR이 develop에 먼저 들어가면 `git merge origin/develop` → push(아래 TMPDIR)로 CI 재확인
2. 머지 뒤 `/clear` → `/pickup`: 다음 항목 WP-12 셸·화면 개편(12/05~12/10) `/spec WP-12`. WP-12 spec에 넣을 것: `bg-surface` 칩이 `bg-bg` 상자 안에서 바탕이 사라짐(PostAttachment 언어·수준 칩), `shadow-2` 잉크 선 + `border` 이중선(UserMenu·ConfirmDialog), 배지 모양·상태 색

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` (하네스 레인 테스트가 /var → /private/var 링크로 실패, 하네스는 A 영역)
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (`application.yml`이 `~/.vibenote/.env`를 읽어 ADMIN_BOOTSTRAP_EMAIL이 prod 테스트에 들어감). A 테스트의 환경 의존
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다. 과금 LLM 호출은 사용자 승인 뒤에만
