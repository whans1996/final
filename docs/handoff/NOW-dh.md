# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-17 20:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1b-final-deploy

## 현재 기능

**O-1b 최종 배포** · 브랜치 `feature/O-1b-final-deploy` · spec `docs/specs/O-1b-final-deploy.md` **APPROVED (12-17)** · 로드맵 O-1b (12/18~12/20, REL-1 12/21 전) · Opus/high
PR 둘: PR① 절차·`deploy/preflight.sh`·#506(12/18 오전 머지 목표) → 사람 배포·확인 → PR② 기록.

## 진행

- [x] spec 승인: 9절 ②~⑥ 추천안 (①VM LLM 상태는 AC5 때 사람 확인), 결정로그 12-17 행
- [x] AC11 #506: `frontend/src/api/analyses.js` `QA_TIMEOUT_MS = 300_000`, `analyses.spec.js` `O1b AC11` (커밋 fb477d9c)
- [x] AC2·AC3: `deploy/preflight.sh`(읽기 전용, backend env는 exec 한 번, 비밀 키는 컨테이너 안에서 있음/없음) + `scripts/test/deploy.test.mjs` `O1b AC2`·`O1b AC3` (가짜 docker stub로 실제 실행)
- [x] AC1: `deploy/README.md` 9절 ①~⑧·8절 정리, spec AC7 `--wait 10`(최소값)으로 고침, WP-11 spec 180초 기록에 #506 덧붙임
- [ ] PR① 열기 → CI 초록 + Codex COMPLETE → 사람 머지
- [ ] 사람: 태그 → VM → OpenAI 전환(AC5) → AX-1 머지 뒤 사전 분석(AC6~AC9) → PR②

## 바로 다음 할 일

1. `/pr-review`로 PR① (본문 `Roadmap: O-1b`, `Closes #506`, 공통 파일 `deploy/preflight.sh`라 @JoonseobKim 멘션)
2. `node scripts/codex-review.mjs <PR> --request --wait --status`가 COMPLETE일 때까지 지적 반영
3. 머지 뒤 사람이 README 9절 ①부터 (VM에서 `git pull` 뒤 `deploy/preflight.sh`)

## 막힌 점 · 주의

- 실제 LLM 호출·VM 작업·`.env`·GitLab push는 모두 사람이 한다 (spec 6절)
- 이 PC(dh-home)는 bash 프로세스 하나에 ~1초라 `deploy.test.mjs` O1b 테스트가 1~3분 걸린다 (CI ubuntu는 빠름)
- AX-1(레인 ax-1) 머지 목표 12/19. 늦으면 사전 분석을 두 번 만든다 (README 9절 ⑧, spec AC10)
