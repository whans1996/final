# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-23 00:52 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/DOC-1-deliverables

## 현재 기능

**PR #621 (TR-1 AC6·AC7, AS-1 AC1~AC3) 마무리 + DOC-1 제출 산출물 PR** · @dh-home · 브랜치 `feature/DOC-1-deliverables`(#621 위에 쌓음) · spec `docs/specs/TR-1-trust-fixes.md`·`AS-1-analysis-depth.md`

## 진행

- [x] #619·#620 머지 (12-22), 자동 시연 6장면 4분 00초
- [x] #621 Codex 재리뷰 5회: 11건 고침(재현 테스트 먼저), 필수 CI 통과
- [ ] #621 남은 P2 2건(점검 규칙이 놓치는 드문 코드): 이슈로 남길지 지금 고칠지 **사용자 결정 대기**. 권고: 이슈
- [ ] DOC-1 PR Codex → 사람 머지 (#621 머지 뒤)

## 바로 다음 할 일

1. 사용자 답에 따라 #621: 이슈로 남기면 `gh issue create`(follow-up, area:analysis) 뒤 `node scripts/codex-review.mjs 621 --resolve`, 고치면 `PracticeCodeScan.JS_CHECK`(`expected` 변수)와 `transactionalSelfCalls`의 `joined`(NOT_SUPPORTED·NEVER)
2. DOC-1 PR: `node scripts/codex-review.mjs <번호>`. #621이 머지되면 `git merge origin/develop`
3. 김준섭 장면 계획(#618, 12/23 정오)이 오면 `scripts/lib/demo/plan.mjs` `HUMAN_PLAN` 교체 → develop에서 2회 연속 완주(DM-1 AC8)
4. 재배포(사람, `deploy/README.md` 9절 ⓪부터) 뒤 QA-1 문서 3절 점검표. 그다음 PS-1

## 막힌 점 · 주의

- **재배포 때 사전 분석 ①은 새로 만들고 실행 흐름도 하나 만든다**(`deploy/README.md` 9절 ③): UX-8 전 분석은 `/try`가 빈다. `preflight.sh`가 확인한다
- AS-1 AC4~AC6(PR 3)을 발표 배포에 넣을지는 12/23 아침 사용자 결정 (권고: 넣지 않음). 머지·재배포·GitLab push는 사람
