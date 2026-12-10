# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 21:57 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-15-spring-ai-chat

## 현재 기능
**WP-15 Spring AI·RAG 챗봇** — 리뷰 반영 끝, PR 열기 직전 (`docs/specs/WP-15-spring-ai-chat.md` APPROVED, 이슈 #447, 브랜치 `feature/WP-15-spring-ai-chat`)

## 진행 상태
- [x] AC1~AC16 구현·테스트 (BE 101dcd8까지, FE 1c92966), 문서·산출물 712b760
- [x] contract-checker 불일치 0, reviewer 반드시 1·권장 5 반영 (db10cd5: 삭제 409·회원 잠금, 비밀 링크 삭제 토큰, 보내는 중 전환, 대화 더 보기)
- [x] PR #452 열림. Codex P2 1회차 3건·2회차 1건·3회차 3건 고침(3회차는 사람 결정: 이번 PR에서 고치기, 4회차도 같은 경합이면 follow-up 이슈 + --resolve)
- [ ] CI 초록 + `node scripts/codex-review.mjs 452 --request --wait --status` COMPLETE (머지는 사람)
- [ ] ui-verifier + 스크린샷 (SC-07 묻기 탭 데스크톱·모바일)

## 바로 다음 할 일
1. PR #452 `gh pr checks 452`, 실패면 `gh run view --log-failed`
2. Codex 루프: `node scripts/codex-review.mjs 452 --request --wait --status` (run_in_background)
3. BE를 이 브랜치로 다시 띄우면 `node scripts/ui-check.mjs "/analyses/<완료 분석 id>?tab=qa" --storage .harness/auth.json --mobile` → `docs/산출물/screens/SC-07-qa-chat-{desktop,mobile}.png` 복사·06 SC-07 `<img>` → `node scripts/pr-screens.mjs SC-07` → `gh pr edit --body-file`
4. CI·Codex 완료 뒤 `/pr-review` 10단계 완료 표시 (spec DONE, 로드맵·WBS·간트 WP-15 행)

## 막힌 점
- :8080 BE가 이전 코드인데 끄는 것이 자동 모드에서 막힘 → 사람에게 재시작 요청함 (ui-verifier 대기)

## 주의
- CI E2E 스모크 1회차 실패는 Maven Central 429(일시 장애, 필수 아님)
- bootJar +90.6MB (`openai-java-core` 74.9MB, 뺄 수 없음) — PR 본문에 적음
- 공통 파일(build.gradle·ErrorCode·compose·conventions·tailwindMigration.spec) → PR 본문 @JoonseobKim
