# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 20:07 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/DM-1-auto-demo

## 현재 기능

**DM-1 자동 시연 실행기 PR #620 + QA-1 로컬 점검** · 브랜치 `feature/DM-1-auto-demo` · @dh-home · spec `docs/specs/DM-1-auto-demo.md` APPROVED · #619(K-4·TR-1)는 CI·Codex 통과, 사람 머지 대기

## 진행

- [x] #620 Codex 지적 6건 반영(3c617250), #619 브랜치를 합쳐 spec·NOW 충돌 해결(000c424b)
- [x] QA-1 로컬: 새 회원 여정 14단계·화면 153개 문제 0, 시연 장면 3·4 결함과 시간 초과 고침(a641b74e), 자동 시연 4분 00초. 기록 `docs/점검/2026-12-22-QA-1.md`
- [ ] #620 CI·Codex 재확인 → 사람 머지 → PR 2 → DOC-1 → PS-1

## 바로 다음 할 일

1. `node scripts/codex-review.mjs 620`·`gh pr checks 620`. COMPLETE·초록이면 사람에게 #619 → #620 순서로 머지 요청
2. PR 2 `feature/TR-1-trust-fixes`(두 PR 머지 뒤 develop에서): TR-1 AC6·AC7, AS-1 AC1~AC3, QA-1 찾은 것 1 = `deploy/preflight.sh` 5)에 첫 샘플 흐름 단원 검사(`analysis_flow_units`에 `JSON_LENGTH(steps) > 0` 1개 이상), `deploy/README.md` 9절 ③에 "①에도 흐름 하나"
3. 김준섭 장면 계획(#618, 12/23 정오)이 오면 `scripts/lib/demo/plan.mjs` `HUMAN_PLAN` 교체 → develop에서 2회 연속 완주(AC8)
4. 재배포(사람) 뒤 QA-1 문서 3절 점검표

## 막힌 점 · 주의

- **재배포 때 사전 분석 ①은 새로 만든다**: UX-8 전 분석은 흐름 상태가 OFF라 `/try`가 빈다
- 로컬 BE: `cd backend && DB_URL='jdbc:mysql://localhost:3306/vibenote_e2e?serverTimezone=Asia/Seoul&characterEncoding=UTF-8&createDatabaseIfNotExist=true' AUTH_SIGNUP_LIMIT=100 AUTH_REFRESH_LIMIT=10000 SAMPLE_ANALYSIS_IDS=35 AI_LIMITS_EXEMPT_USER_IDS=7 ./gradlew bootRun --args='--spring.profiles.active=local,demo'`. 로컬 사전 분석 = #35(흐름 있음), 서버는 내려 둠
- `scratchpad/doc1` worktree 삭제는 가드가 막음 → 사용자 PowerShell 명령. 머지·재배포·GitLab push는 사람
