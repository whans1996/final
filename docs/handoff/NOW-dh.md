# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-13 19:09 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-1-demo-stability

## 현재 기능
**UC-1 시연 안정성** (`feature/UC-1-demo-stability`, #484, spec APPROVED). 커밋 307952bf(구현) + 527e3ce7(reviewer 반영). push 중(pre-push 전체 검증, 백그라운드). 사용자 지시 "가능한 이슈 전부 머지 전까지": 다음 UC-6 → UC-7 → UC-4 → UC-5 → UC-9.

## 진행 상태
- [x] 구현·테스트, BE·FE 전체 검증 통과(커버리지 95.9%)
- [x] reviewer 반영: 런처 markStarted try/catch, FE 429 동안 갱신 멈춤·restore 다시 시도, 검색 MAX_FILES+1, ERD·Schema·07 V67, 결정로그, attempt 가드는 #494
- [ ] push 완료 → `gh pr create --base develop --title "feat(UC-1): 시연 안정성" --body-file <scratchpad>/pr-uc1.md` → `node scripts/codex-review.mjs <PR> --request --wait --status`
- [ ] 완료 표시 커밋 (spec DONE·로드맵·WBS·간트 UC-1 끝 날짜)

## 바로 다음 할 일
1. push 결과 확인 → PR 생성(본문 초안 `C:/Users/whans/AppData/Local/Temp/claude/s/330558054507/scratchpad/pr-uc1.md`) → CI·Codex
2. UC-6 (#489): `git switch develop && git pull && git switch -c feature/UC-6-card-data`. scratchpad `uc6/apply.mjs`의 COPY를 저장소 `data/seed/concepts`로 바꿔 적용(prereq 126장·NCS 38개), `security/refresh-token.md`의 2001020610_25v6 제거, `html/form-label-input.md` prereq 제거 → `node scripts/seed-build.mjs` → `node scripts/verify.mjs seed`
3. UC-7 (#490): scratchpad `uc7/new/**` 20장을 `data/seed/concepts/`로 복사

## 막힌 점
- 없음

## 주의
- 메모리: BE 전체 검증·push는 `GRADLE_OPTS=-Dorg.gradle.workers.max=2`
- 초안: `C:/Users/whans/AppData/Local/Temp/claude/s/330558054507/scratchpad/uc6`, `uc7/new`
