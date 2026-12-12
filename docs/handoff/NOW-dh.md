# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-12 14:30 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-473-robustness

## 현재 기능
**남은 follow-up ④ 견고성** (`feature/issue-473-robustness`, ③ 브랜치 efdb548 위 — 머지 충돌 방지 사슬). Closes #473 #386 #376.
앞 PR: #475·#476·#477 Codex ✅·CI 초록 → 사람이 **#475 → #476 → #477 → (④ PR)** 순서로 머지.

## 진행 상태
- [x] #473 95d6f84 · #386 ce1693f · #376 3c642ec · reviewer 반영 596c8cf (횟수 반환은 LLM_503·ANALYSIS_500만, 실패 안내는 지켜보던 화면에서만, soft unauthorized, spec 정리, 테스트 보강)
- [x] pre-push 실패 수정: `StuckJobWatchdogTest#이슈386_다시_요청한_*`의 테스트 카드를 source 'AI'로(시드 검사 `SeedConceptsTest`·`NcsUnitSeedTest`와 섞임)
- [ ] push(진행 중) → PR(`.harness/pr-issue-473.md` 작성됨) → Codex
- [ ] ⑤ #429·#396 (④ 브랜치 위에서 `feature/issue-429-data`)

## 바로 다음 할 일
1. push 확인(`git rev-parse --short refs/remotes/origin/feature/issue-473-robustness`), 안 됐으면 NOW 커밋 뒤 `git push -u origin feature/issue-473-robustness`
2. `gh pr create --base develop --title "fix(WP-2): 견고성 — 면접 다시 만들기 실패 복구·작업 실행 번호·공개 GET 깨진 토큰 401 (#473 #386 #376)" --body-file .harness/pr-issue-473.md` → `node scripts/codex-review.mjs <PR> --request --wait --status`
3. ⑤ #429: `data/datasets.json` DS-01에 Hibernate ORM 7 User Guide(Apache-2.0, https://hibernate.org/community/license/) 등록, `data/seed/concepts/jpa/{association-mapping,persistence-context}.md` reference를 User Guide `#associations`·`#pc`로, `node scripts/seed-build.mjs`·seed-check, 09-데이터셋 변경 이력. #396: `JobPostingService.select`에서 제목에 직무 키워드가 있는 공고를 먼저(순서만), `JobPostingServiceTest`

## 막힌 점
- 없음 (PC 메모리 부족으로 백그라운드 push가 두 번 중단됨 → OP.GG·Discord·ChatGPT 종료로 여유 확보)

## 주의
- 브랜치 오갈 때 FE node_modules를 그 브랜치 lock에 맞춘다(③ 이후 mermaid 없음)
- 테스트에서 concepts를 넣을 때 source 'SEED'는 쓰지 않는다(시드 검사 테스트와 DB 공유)
