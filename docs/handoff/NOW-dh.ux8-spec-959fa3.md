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

1. `/lane`으로 UX-8a(`feature/UX-8a-flow-units-api`)·UX-8b(`feature/UX-8b-flow-units-ui`)·UX-8c(`feature/UX-8c-nav-copy`) 레인을 띄울지 사용자에게 묻기 (승인 없이 `lane.mjs new` 금지)
2. 레인 시작은 #561(UX-7) 머지 뒤 develop에서. 12/21 오전까지 안 되면 `feature/UX-7-beginner-ux`에서 갈라 시작, PR base는 develop
3. 각 레인 세션은 `/implement UX-8a`(또는 8b·8c)로 시작. 8.2절 파일 경계 밖은 고치지 않는다

## 막힌 점 · 주의

- #561이 로드맵 UX-7 행을 UX-6 뒤에 넣는다. 이 PR은 AX-1 뒤에 넣어 충돌을 피했다. 결정로그는 `merge=union`
- 새 에러 코드 ANALYSIS_035~037, 마이그레이션 V76은 A 레인이 커밋 직전 다시 확인
