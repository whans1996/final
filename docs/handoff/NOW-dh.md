# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 19:17 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/DM-1-auto-demo

## 현재 기능

**DM-1 자동 시연 실행기 (PR 올림)** · 브랜치 `feature/DM-1-auto-demo` · @dh-home · spec `docs/specs/DM-1-auto-demo.md` APPROVED · PR 1 #619(K-4·TR-1) Codex COMPLETE, CI 대기

## 진행

- [x] PR 1 #619: K-4 카드 350장·AC5 목록 상한, TR-1 AC1~AC5, DM-1 문서. Codex 지적 없음
- [x] DM-1 구현·로컬 실제 실행: 6장면 통과·합계 4:12·주소 대체 0, `--ci` 통과 (spec 7절). 커밋 2ed6d981·3ba0da9e
- [x] #618: 시연 방식·장면 구성은 김준섭(12/23 정오)·보존 목록 링크
- [ ] DM-1 PR → QA-1 → PR 2 → DOC-1 → PS-1

## 바로 다음 할 일

1. DM-1 PR 확인(`gh pr list --head feature/DM-1-auto-demo`), 없으면 `gh pr create --base develop` (본문 끝 `Roadmap: DM-1`), Codex `node scripts/codex-review.mjs <PR> --request --wait --status`
2. #619 CI 결과 확인 (`gh pr checks 619`), 초록이면 사람에게 머지 요청
3. QA-1: 로컬 BE(local,demo, DB vibenote_e2e, AUTH_SIGNUP_LIMIT=100)·FE로 FR-1 여정 점검(랜딩→체험→가입→3질문→분석→배우기→말하기→팀), 결과 `docs/점검/2026-12-22-QA-1.md`
4. PR 2 `feature/TR-1-trust-fixes`(develop에서): TR-1 AC6·AC7, AS-1 AC1~AC3

## 막힌 점 · 주의

- 로컬 BE·FE는 이 세션이 띄움(앱 재시작 시 꺼짐). 다시: `cd backend && DB_URL='jdbc:mysql://localhost:3306/vibenote_e2e?serverTimezone=Asia/Seoul&characterEncoding=UTF-8&createDatabaseIfNotExist=true' AUTH_SIGNUP_LIMIT=100 ./gradlew bootRun --args='--spring.profiles.active=local,demo'`, `cd frontend && npm run dev`. 로컬 사전 분석 = #14
- `scratchpad/doc1` worktree 삭제는 가드가 막음 → 사용자 PowerShell 명령. 머지·재배포·GitLab push는 사람
