# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 16:20 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-review-schedule

## 현재 기능

**WP-7b 학습 루프 [나중] PR②** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-review-schedule` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · `/pr-review` 진행 중 · 이 PR = 2.1 AC6~8 · 2.5 AC28~31 · 2.2 AC12·13 (`Roadmap: WP-7b (일부)`), 남은 2.7·2.6은 다음 PR

## 진행
- ✅ 구현·커밋: c8cbc1f…f432234 (AC), 454f897(seed-build `--prereq-out`), 01a4e52(CI fe 필터 `prereq.mjs`), 08d93f8(리뷰 반영)
- ✅ 검증: pre-push 전체(be·fe·harness·seed) 01a4e52 통과 · reviewer 반드시 1(탈퇴 시 내 문항 삭제)·권장 5 모두 반영(사용자 결정) · contract-checker 불일치 0, 문서 낡음 4 고침
- PR 설명 `.harness/pr-WP-7b-2.md` 작성(`roadmap --check-body` ✅), PR은 아직 안 열림
- 08d93f8 push(pre-push 전체) 백그라운드 진행 중

## 바로 다음 할 일
1. push 통과 확인 → `gh pr create --base develop --title "feat(WP-7b): 학습 루프 2부 PR② — 날짜 바꾸기·학습 시각·개념 연결·여러 장 담기·삭제 되돌리기·선수 개념·내 문항" --body-file .harness/pr-WP-7b-2.md` (사용자 승인됨)
2. `node scripts/codex-review.mjs <PR> --request --wait --status` (run_in_background) → Codex 루프
3. 스크린샷: 8080 옛 BE(PID 84859) 종료(사용자 허용, 권한 판정 일시 오류로 미실행) → `cd backend && ./gradlew bootRun --args='--spring.profiles.active=local'` → ui-verifier로 개념 탭(숨기기·직접 연결·고르기)·카드 상세(내 문항·선수 개념·날짜 바꾸기·학습함)·복습 계획(삭제 되돌리기·평가하기)·오늘 복습(내 문항 풀기) 데스크톱·375 → `docs/산출물/screens/` + `06-화면설계서.md` SC-07·SC-10·SC-11·오늘 복습 → push → `node scripts/pr-screens.mjs …` → `gh pr edit --body-file`
4. 그다음 2.7 AC37 새 카드 20장 → 2.6 AC32·33 (새 브랜치·다음 PR)

## 막힌 점 / 결정 필요
- 없음. spec 9절 WP-7b 결정(2.4·2.3·2.1·2.5·2.2)은 A 확인 대기 (PR 본문에 적음)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle·`git stash` 금지(검증이 작업 트리를 읽음)
- PR 본문 "공통 코드 변경"에 @whans1996 멘션 있음
- 상대 PR #423(WP-4 PR②) Codex ✅, 곧 머지될 수 있음 → 머지되면 `git merge origin/develop` 후 push
- 레인 `final-v1` detached · 하네스 레인 테스트 4개는 이 PC 레인 탓 로컬 실패(CI는 통과)
