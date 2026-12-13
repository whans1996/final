# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-13 14:38 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-14-demo-mode

## 현재 기능
**WP-14 시연 자동화** (`feature/WP-14-demo-mode`). spec APPROVED(12-13), AC1~AC12 구현·로컬 확인 완료. 남은 것은 `/pr-review`(reviewer·Codex)와 PR CI.

## 진행 상태
- [x] spec 승인(29971b0), AC1~AC5 테스트·구현(5440d8a)
- [x] 로컬 `--ci` 6장면 통과, `--demo` A(현장 URL 분석·녹화)·B(사전 분석 전환·확인 기록·같은 계정 팀) 확인 — spec 9.1절
- [x] 문서: CLAUDE.md 표, 환경설정 발표 시연 절, V-3 AC15 주석, 로드맵 WP-14·O-1b 행
- [ ] `/pr-review` → PR(`Roadmap: WP-14`, `Closes #367`) → Codex COMPLETE·CI 초록 → 사람 머지

## 바로 다음 할 일
1. `/pr-review`: verifier(harness)·reviewer, 지적 반영, PR 본문에 로컬 확인 결과(spec 9.1)와 ST-1에서 볼 것(장면 4 개념 줄·장면 7 단계 배지 실제 LLM) 적기
2. #367에 ST-1 리허설 확인 항목 댓글
3. 머지 뒤: O-1b(12/18~)에서 시연 계정 팀 가입·사전 분석 2개·자소서 확인 기록 1개 만들고 ID를 `--fallback`·`--finale`로

## 막힌 점
- 없음

## 주의
- mock에서 임의 저장소로 `--demo`를 돌리면 장면 4(개념 줄 이동)·장면 7(단계 배지) 실패가 정상
- 로컬 BE·FE(8080·5173)는 이 세션이 띄운 것(`.harness/wp14-*.log`)
- 하네스 session-start 15초 테스트가 부하 때 불안정(단독 13초)
- PC 메모리: push 전체 검증 중 다른 큰 작업 금지
