# NOW — 김동환 동시 세션 레인 `ux-18`

> 레인 `ux-18`(worktree `.claude/worktrees/ux-18`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-23 22:08 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/UX-18-way-map-ui

## 현재 기능
UX-18 새 UI "왜?를 따라 걷는 길" 앱 전체 적용 (`docs/specs/UX-18-way-map-ui.md`, 브랜치 `feature/UX-18-way-map-ui`)

## 진행

- ✅ 모든 화면·공통 부품, 시안에서 빠졌던 것(지도의 실패하는 길 AC22, 힌트로 되묻기 AC23, 끊어진 길·표지판·도착 문 AC24)까지 끝
- ✅ 화면 62개 × 폭 7가지 넘침·콘솔 오류 없음 (비회원·회원·관리자). 시연 8장면 mock으로 두 번 연속 통과
- ✅ 발표 자료 DEMO 장 → 실제 창 시연(장면 1만) → 다음 장으로 돌아옴 확인. 창이 맨 앞에 오는지는 발표 PC에서 눈으로 볼 것

## 바로 다음 할 일

1. PR의 CI와 Codex COMPLETE까지 반영 (`node scripts/codex-review.mjs <PR> --request --wait`)
2. 사람: 머지 → 새 태그로 재배포 (`deploy/README.md` 9절)
3. 재배포 뒤 배포 사이트에서 새 화면·실제 AI 분석 결과·시연 8장면 확인 (로그인 비밀번호는 사람이 넣는다), 화면 설계서 UX-18 그림을 실제 결과로 다시 찍기
4. 발표 PC에서 `scripts/demo-setup.cmd` 한 번, "시연 녹화"로 예비 영상

## 막힌 점

- 없음

## 주의

- 시연 장면 7은 면접 피드백 하루 한도를 쓴다. 배포 시연 계정은 `AI_LIMITS_EXEMPT_USER_IDS`로 100회. 다 쓰면 대본이 예전 결과를 연다
- 발표 HTML은 `docs/산출물/발표/src/`에서 고치고 `build.mjs`로 만든다. PR 632도 발표 자료를 바꾸니 충돌하면 이 브랜치 것을 남긴다
