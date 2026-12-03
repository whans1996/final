# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 20:28 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-2-seed-review-batch2

## 현재 기능

**SF-2 시드 2차 플래그 확인·이해도 표본** · 브랜치 `feature/SF-2-seed-review-batch2` · spec `docs/specs/SF-2-seed-review-batch2.md` **DONE (PR #344)** · **PR #344 머지 대기** (CI 초록 · Codex ✅ f9373cd) · 로드맵 SF-2 실제 12/03~12/03
## 진행
- ✅ 확인 대상 72장(SF-1 이어 씀 31장 + 작업표 41장), 카드 39장 수정 = seed-check 낡음 39, SF-1 ✕ 4장 모두 풀림
- ✅ /pr-review: verifier all 통과, reviewer 반드시 수정 2(vite-dev-proxy changeOrigin, AC5 남은 6장 B 직접 근거 확인)·권장 10 모두 반영
- ✅ PR #344 생성 → CI 9개 초록, Codex COMPLETE f9373cd (지적 없음)
- ✅ 완료 표시 커밋: spec DONE, `docs/로드맵.md`·04 WBS·05 간트·기획서 4절 SF-2 12/03, 결정로그 12-03 행 (docs만 → Codex 재리뷰 없음)
## 바로 다음 할 일
1. 사람이 GitHub에서 PR #344 머지 (CI 초록·Codex ✅ 확인. 상대 PR이 먼저 머지됐으면 `git merge origin/develop` → push → CI 다시 초록 확인 뒤)
2. 머지 뒤 `/clear` → `/pickup`: develop으로 전환, 다음 B 항목 확인 (`node scripts/roadmap.mjs`). 12/04~12/14 빈 기간은 ST-1 산출물(B 03·06·09)과 내 영역 이슈 #343(UserProfileView AC9 테스트 타임아웃)
## 막힌 점 / 결정 필요
- 없음
## 주의
- `seedSource -Pjudge=none`을 MySQL 저장본 없이 돌리면 `data/seed/source-check.json` database 14장이 403으로 덮어써진다 → `git checkout data/seed/source-check.json`
- `.harness/sf2/` 작업표는 이 PC(js-home)에만 있다 (커밋 안 함)
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지. Gradle 한 번에 하나. stash pop 금지
