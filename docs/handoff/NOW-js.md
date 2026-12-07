# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 12:56 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-learning-loop-later

## 현재 기능

**WP-7b 학습 루프 [나중] AC 23개** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-learning-loop-later` (원격 c06a695 까지) · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · **`/pr-review` 진행 중 (PR① = 2.4 + 2.3, 아직 PR 없음)**

## 진행
- ✅ 2.4 (AC22~AC25·AC27, AC24), 2.3 (AC16~AC21) 구현·산출물·push. `backend/build.gradle` test `maxHeapSize = '1536m'`(공통, OOM 해결)
- /pr-review 2단계: verifier BE·FE·seed ✅, harness 레인 테스트 4개 실패(`scripts/test/lanes*.test.mjs`, 이 브랜치는 scripts 안 바꿈 → 이 PC의 detached 레인 `final-v1` 탓 추정, CI로 확인) · contract-checker 불일치 6건 → 수정(미커밋): `QuizRegenerationResponse.mode`(APPEND|CREATE, `QuizRegenerationMode`), `QuizResultItem.choices` 설명, spec 3절(숨김 응답·문항 예시 conceptId·summary milestone), FE `api/quizzes.js` JSDoc · reviewer 실행 중 · ui-verifier 실행 중 (BE 8080은 어제 프로세스 PID 23512를 사용자 승인으로 종료하고 새 코드로 재시작, FE 5173은 기존 vite)

## 바로 다음 할 일
1. reviewer "반드시 수정" 반영 → 계약 수정과 함께 `fix(WP-7b): … (contract-checker·reviewer)` 커밋
2. ui-verifier 스크린샷을 `docs/산출물/screens/WP-7b-SC-04-today-*.png` 등으로 복사 → `06-화면설계서.md`에 img → push → `node scripts/pr-screens.mjs`
3. `.harness/pr-WP-7b.md` 작성(Roadmap: WP-7b (일부), 공통 코드 변경 @whans1996: build.gradle·users/me·ConceptService·AnalysisService.isOwned·quiz·reviewplan·learning·prompts) → `node scripts/roadmap.mjs --check-body` → 사용자 확인 → `gh pr create --base develop`
4. Codex 루프 `node scripts/codex-review.mjs <PR> --request --wait --status` (background)

## 막힌 점 / 결정 필요
- 없음. develop CI BE 빨간 것은 heap 커밋이 머지되면 풀릴 것으로 기대 → PR 본문에 적기

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- G11(849961c)은 12/14까지 머지 못 하면 revert · 레인 `final-v1` detached 남음
