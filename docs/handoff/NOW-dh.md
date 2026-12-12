# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-12 14:04 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-473-robustness

## 현재 기능
**남은 follow-up ④ 견고성** (`feature/issue-473-robustness`, ③ 브랜치 efdb548 위 — 머지 충돌 방지 사슬). Closes #473 #386 #376.
앞 PR: #475·#476·#477 Codex ✅·CI 초록 → 사람이 **#475 → #476 → #477 → (④ PR)** 순서로 머지.

## 진행 상태
- [x] #473 95d6f84: 다시 만들기 실패 → 이전 묶음 있으면 DONE+errorCode·횟수 반환, FAILED여도 답, 성공 시 retry_count 0, FE 안내
- [x] #386 ce1693f: V66 `attempt`(flows·interviews·pitches·answers)·`explain_attempt`(files), 다시 시도 때 +1, 생성기가 시작 때 값으로만 저장 (`StuckJobWatchdogTest#이슈386_*` 3건, 수정 없으면 RED 확인)
- [x] #376 3c642ec: `REJECT_INVALID_TOKEN_GET_PATHS` = 공개 GET 전체(og 제외), FE `http.js` 재발급 실패 시 GET만 토큰 없이 재요청. B 테스트 7건 기대 401로
- [x] reviewer 반드시 1·권장 5 반영 596c8cf (횟수 반환은 LLM_503·ANALYSIS_500만, 실패 안내는 지켜보던 화면에서만, soft unauthorized, spec 정리, 테스트 보강)
- [ ] push → PR(`.harness/pr-issue-473.md` 작성됨) → Codex
- [ ] ⑤ #429·#396 (④ 브랜치 위에서 땀)

## 바로 다음 할 일
1. `git push -u origin feature/issue-473-robustness`(background) → `gh pr create --base develop --title "fix(WP-2): 견고성 — 면접 다시 만들기 실패 복구·작업 실행 번호·공개 GET 깨진 토큰 401 (#473 #386 #376)" --body-file .harness/pr-issue-473.md` → `node scripts/codex-review.mjs <PR> --request --wait --status`
2. ⑤ #429·#396: 이 브랜치 위에서 `git switch -c feature/issue-429-data`

## 막힌 점
- 없음

## 주의
- 브랜치 오갈 때 FE node_modules를 그 브랜치 lock에 맞춘다(③ 이후 mermaid 없음)
- 결정로그는 맨 아래 추가(이 브랜치가 앞 PR을 다 품어 충돌 없음)
- 로컬 DB: BE 실행은 `--spring.flyway.ignore-migration-patterns=*:missing`
