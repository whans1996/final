# NOW — 김동환 레인 ux8-spec 스냅샷

> 이 worktree 레인 전용. 덮어쓰는 파일이다. 30줄 이내. 다른 NOW 파일은 고치지 않는다.
갱신: 2026-12-20 21:38 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UX-8-interview-flow

## 현재 기능

**UX-8 면접 설명 중심 재설계 (흐름 단원)** · spec `docs/specs/UX-8-interview-flow-units.md` · **APPROVED (김동환 12-20)** · **PR #562 사람 머지 대기** (CI 초록, Codex COMPLETE 47d4143) · 로드맵 UX-8a·UX-8b·UX-8c (12/21~12/22)

## 진행

- [x] spec AC1~AC50, 3절 API 계약, V76, 비용 추정, 8.2절 파일 경계, 결정 4개, 결정로그·기획서 1절·로드맵 행
- [x] 세션 상한 3 → 8 (`chore(harness)`, 결정로그·기획서 7.8절 44), issue-537 레인 정리
- [x] 레인 셋 띄우고 구현 시작 지시: ux-8a(`feature/UX-8a-flow-units-api`, BE :8081)·ux-8b(`feature/UX-8b-flow-units-ui`, :8084/:5177)·ux-8c(`feature/UX-8c-nav-copy`, :8085/:5178)
- [x] Codex 지적 2건 반영(3.5절 `selectedIndex`, AC41 `InterviewHomeView` tab 넘기기·쿼리 메뉴 aria-current), ux-8b·ux-8c에 알림
- [ ] 사람이 GitHub에서 PR #562 머지

## 바로 다음 할 일

1. PR #562 머지 (사람). 머지 전 develop이 앞서면 `git merge origin/develop` → push → `gh pr checks 562`
2. 각 레인은 자기 세션에서 `/implement UX-8a`·`UX-8b`·`UX-8c` 진행 중. spec을 바꾸면 3절 먼저 고치고 다른 레인에 알린다
3. 머지 뒤 다른 세션에서 `node scripts/lane.mjs done ux8-spec-959fa3`, 다음 브랜치에서 `node scripts/lane.mjs prune`

## 막힌 점 · 주의

- ux7a 레인은 세션 사용 중이라 잠겨 남김. issue-540(NOW 미커밋)·ux-7(미커밋 4천여 개)은 사람이 확인
- V76·ANALYSIS_035~037은 ux-8a가 커밋 직전 다시 확인
