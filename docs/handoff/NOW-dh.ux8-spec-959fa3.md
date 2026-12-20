# NOW — 김동환 레인 ux8-spec 스냅샷

> 이 worktree 레인 전용. 덮어쓰는 파일이다. 30줄 이내. 다른 NOW 파일은 고치지 않는다.
갱신: 2026-12-20 20:44 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UX-8-interview-flow

## 현재 기능

**UX-8 면접 설명 중심 재설계 (흐름 단원)** · spec `docs/specs/UX-8-interview-flow-units.md` · **APPROVED (김동환 12-20), spec PR 머지 대기** · 로드맵 UX-8a·UX-8b·UX-8c (12/21~12/22)

## 진행

- [x] spec: AC1~AC50 (A BE 1~22, B 흐름 화면 23~40, C 메뉴·문구 41~50), 3절 API 계약, V76, 비용 추정, 레인 파일 경계(8.2절)
- [x] 결정 4개(스위치 켜짐·150파일/60만 토큰·백그라운드·한 줄 정의 개정) 반영, 결정로그 2행, 기획서 1절, 로드맵 행 3개·넘겨주기 4행
- [x] 승인(12-20) → `docs(UX-8): spec 승인` 커밋·push·PR(develop)
- [ ] 사람이 GitHub에서 spec PR 머지 (CI 초록 확인 `gh pr checks`)

## 바로 다음 할 일

1. 레인 셋 띄움 (12-20, 사용자 승인): ux-8a(`feature/UX-8a-flow-units-api`, BE :8081)·ux-8b(`feature/UX-8b-flow-units-ui`, :8084/:5177)·ux-8c(`feature/UX-8c-nav-copy`, :8085/:5178). 각 브랜치에 이 브랜치를 합쳐 spec이 있다(#562 머지 뒤 develop과 같아짐)
2. 각 레인 세션은 `/pickup` → `/implement UX-8a`(또는 8b·8c). 8.2절 파일 경계 밖은 고치지 않는다
3. 이 레인(ux8-spec)은 #562 머지 뒤 다른 세션에서 `node scripts/lane.mjs done ux8-spec-959fa3`로 정리

## 막힌 점 · 주의

- #561 머지 뒤 develop을 받아 로드맵·결정로그 충돌 없음 확인 (12/20)
- 세션 상한 3 → 8 (`chore(harness)`, 결정로그·기획서 7.8절 44). issue-537 레인 정리, ux7a는 세션 사용 중이라 잠겨 남김
- 새 에러 코드 ANALYSIS_035~037, 마이그레이션 V76은 A 레인이 커밋 직전 다시 확인
