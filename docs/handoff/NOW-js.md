# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-08 11:14 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-seed-cards

## 현재 기능

**WP-7b 끝 — PR #430 머지 대기** (`feature/WP-7b-seed-cards`) · Codex ✅ 9bbcf9c (P2 1건 → #431) · 완료 표시 커밋(spec DONE·로드맵 12/07~12/08·WBS·간트·결정로그) · spec `docs/specs/WP-7-learning-loop.md`

## 진행
- ✅ WP-7b [나중] AC 23개 모두: PR① #418·PR② #424·PR③ #430(AC32·AC33·AC37)
- ✅ PR③ reviewer 반드시 1·권장 7 반영, Codex P1 1·P2 2 반영(9bbcf9c), P2 1 → #431, jpa reference → #429
- CI: 1차 Backend는 Maven Central 429로 실패(일시적), 9bbcf9c push로 다시 돎. FE·하네스·E2E·Codex ✅

## 바로 다음 할 일
1. `gh pr checks 430` 모두 초록이면 사람이 GitHub에서 PR #430 머지 (상대 PR이 먼저 머지됐으면 `git merge origin/develop` → push → CI 재확인)
2. 머지 뒤 `/pickup`: #412 닫혔는지 확인, 다음 내 항목은 EV-3(12/15~, A 동결 뒤·새 GMS 키 필요). 그 사이 12/09~12/14는 내 이슈 #431(`SelfExplainPanel.remove` 삭제 대상 id 비교·`canSend`에 `!deleting`)·#429(jpa reference)·#416(오답 노트 코드 빈칸 코드 보이기)
3. BE :8080은 이 세션이 띄운 bootRun(새 코드), 점검 계정 uicheck-js@example.com(로컬)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- 실제 LLM 호출 금지(mock만)
- 레인 `final-v1` detached
