# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 14:05 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-learning-loop-later

## 현재 기능

**WP-7b 학습 루프 [나중] AC 23개** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-learning-loop-later` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · **PR #418 열림 (PR① = 2.4 + 2.3, `Roadmap: WP-7b (일부)`)** · CI 하네스 ✅(레인 테스트 실패는 로컬 탓 확인), BE·FE 진행 중 · Codex 1차 FINDINGS(P1 1·P2 5) → P1 같은 주소 재풀이, P2 코드 빈칸 점검 입력·보존 키 회원별·재시작 복구 READY 고침, 샘플 P2는 #415로 이관 답글 → push 후 재리뷰

## 진행
- ✅ 2.4·2.3 구현·산출물 + 리뷰 반영 커밋: 75cc764(잠금 순서·숨김 READ_COMMITTED·지난 면접일·mode·권장 6건), 335b70e(V48 `quiz_attempts.partial`, 지난 풀이·팀 최근 풀이 제외), d415d71(화면 설계서 스크린샷 15장)
- 후속 이슈 #415(샘플 숨김·유형, A) #416(오답 노트 코드 빈칸, B) #417(팀 숨긴 문항, A)
- contract-checker 6건·reviewer 반드시 4건 반영 · ui-verifier 5화면 × 2폭 문제 0 · verifier be·fe·seed ✅ (harness 레인 테스트 4개는 이 PC 레인 탓 추정)
- push(d415d71까지) pre-push 검증 진행 중이었음

## 바로 다음 할 일
1. `node scripts/codex-review.mjs 418 --request --wait --status` 결과 → FINDINGS면 spec·보안 깨는 것만 고치고 나머지 P2는 follow-up 이슈로 (`/pr-review` 8단계), COMPLETE면 NOW에 `Codex ✅ <sha>`
2. `gh pr checks 418` BE·FE 초록 확인 → 완료 표시 커밋은 PR 마지막(WP-7b 전체)에서만 (이 PR은 일부라 spec DONE·로드맵 날짜는 건드리지 않음)
3. 머지는 사람이 GitHub에서. 상대 WP-10·WP-4 PR②가 먼저 머지되면 `git merge origin/develop`(V46·V47 뒤 V48 OK, build.gradle heap 같은 줄)
4. 다음 PR: 2.1 AC6~AC8 (`ReviewScheduleTest#WP7_AC6_*`, `PATCH /api/review-plans/{id}` planDate, `myLearning.learnedAt`) → 2.5(12/10까지) → 2.2 → 2.7 → 2.6 · #416

## 막힌 점 / 결정 필요
- 없음. spec 9절 WP-7b 결정은 A 확인 대기 (PR 본문에 적음)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- V48은 A의 V46(WP-10)·V46·V47(WP-4 PR②)보다 뒤. 먼저 머지된 쪽에 맞춰 필요하면 `git mv`
- G11(849961c) 12/14까지 머지 못 하면 revert · BE dev 서버(8080)는 이 세션이 띄운 새 코드 · 레인 `final-v1` detached
