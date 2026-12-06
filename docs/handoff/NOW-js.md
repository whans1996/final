# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 10:58 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12b-shell

## 현재 기능

**WP-12b 셸·화면 개편 ✅ 완료** · PR **#398** (CI 초록·Codex ✅ `0f7ee69`, 머지 대기) · spec `docs/specs/WP-12b-shell.md` **DONE** · 다음은 새 브랜치에서
(EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ AC1~AC30, reviewer 반드시 2·권장 8, Codex P1(sessionStorage getter)·P2(검색어 50자) 반영
- ✅ 완료 표시: 로드맵 WP-12b 12/06 끝, **WP-13 12/07~12/11로 이틀 당김**, WBS·간트·기획서 7.8절 37·결정로그
- ✅ 넘겨주기 12/06 B→A `handoff` #399 (탭 제목·메뉴 묶음·지원 스택)

## 바로 다음 할 일
1. 사람이 GitHub에서 PR #398 머지 (상대 PR이 먼저 머지됐으면 `git merge origin/develop` → push → CI 재확인)
2. `/clear` → `/pickup` → `git switch develop && git pull` → `/spec WP-13` (로드맵 12/07~12/11, 넘어온 것: #394 WP-3 가입·설정 화면, K-3d 시드 플래그)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 회원 셸 ui-verifier는 인증 파일 만료로 비회원만 봄 (다음 화면 점검 때 인증 파일 갱신)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
