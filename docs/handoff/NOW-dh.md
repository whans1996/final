# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 22:42 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-28a-ai-usage-progress

## 현재 기능

**F-28a AI 하루 한도·남은 횟수·분석 단계별 진행 표시** · 브랜치 `feature/F-28a-ai-usage-progress` · **PR #346** · spec **DONE (PR #346)** · **Codex ✅ f299e71** → CI 초록 확인 뒤 사용자 머지

## 진행
- ✅ AC1~AC13, contract-checker 2건, reviewer 반드시 1·권장 5 반영(V29 `interview_answers.requested_at`)
- ✅ Codex 4회: P1(실패 시 이전 소진 값)·P2(자정)·P2(탭 재진입)·P2(질문 다시 만들기 뒤) 반영 → COMPLETE `f299e71`. 3회째 같은 주제라 사용자에게 물어 이 PR에서 고침
- ✅ 완료 표시: 로드맵·WBS·간트 F-28a 12/03~12/03, **F-28b를 12/08~12/09 → 12/04~12/05로 당김**, 결정로그
- ⬜ 스크린샷: 8080 이전 BE(I-2 코드, PID 43972)를 사용자가 꺼야 이 브랜치 BE로 ui-verifier 가능 (종료 명령은 권한 분류기에 막힘)

## 바로 다음 할 일
1. 사용자가 8080 BE를 끄면 `cd backend && ./gradlew bootRun --args='--spring.profiles.active=local'` → ui-verifier(SC-04 AI 사용량, SC-05 남은 횟수, SC-07 진행 단계·개요 미리 보기·완료 커버리지, 면접 탭; 1280·375px) → `docs/산출물/screens/SC-04-ai-usage-*`·`SC-05-remaining-*`·`SC-07-progress-steps-*` + 06 `<img>` 커밋(docs만이라 Codex 재리뷰 없음) → `node scripts/pr-screens.mjs …` → `gh pr edit 346 --body-file .harness/pr-F-28a.md`
2. 사용자가 GitHub에서 PR #346 머지 (Merge commit). 그 전에 상대 PR이 먼저 머지되면 `git merge origin/develop` → push → CI 재확인 (V29 번호)
3. 머지 뒤 새 세션 `/pickup` → **F-28b** (12/04~12/05) `/spec F-28b`: 선별 밖 파일 목록 + 요청 시 파일 설명(새 LLM 호출, 하루 한도 종류 추가 — `AiLimitKind`·`AiUsageCounter` 구조 재사용, requested_at 방식)

## 막힌 점 / 결정 필요
- 8080 이전 BE 종료를 사용자에게 요청함

## 주의
- 처음 FE 테스트는 구현 뒤에 썼다 (PR 본문에 적음)
- 로컬 DB에 V29가 아직 없음 → 이 브랜치 BE를 띄우면 Flyway가 V29를 적용한다
