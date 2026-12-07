# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 09:37 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-405-login-timing

## 현재 기능

**#405 로그인 응답 시간으로 가입 여부 노출** (공통 영역, 담당 없음 → B가 처리) · 브랜치 `feature/issue-405-login-timing` · **PR #413** (`Closes #405`) · BE만, API 변경 없음

## 진행
- ✅ PR #410 머지 (12/06 23:27 KST), #382 닫힘
- ✅ #405 수정 (71080439): `AuthService.login`이 회원이 없거나 탈퇴했어도 `timingDummyHash`(생성자에서 같은 인코더로 encode)와 `passwordEncoder.matches`를 한 번 부른다
- ✅ reviewer 반드시 0 · 권장 1 반영 (16b439fb): 탈퇴 회원 테스트가 실제 `'!WITHDRAWN'` 해시로 더미 해시 비교를 확인
- ✅ verify all·pre-push BE 전체 통과 (첫 verify에서 `WithdrawalTransactionTest` OOM 1건은 환경 문제, 재실행 통과)
- ✅ PR #413 열림 · **Codex ✅ 16b439f** (지적 없음) · CI Backend 진행 중이었음

## 바로 다음 할 일
1. `gh pr checks 413` 초록 확인 → 사람이 GitHub에서 머지 (spec·로드맵 변경 없음, 완료 표시 커밋 불필요). 머지 전 상대 PR이 먼저 들어오면 `git merge origin/develop` → push → CI
2. 머지 뒤 `/pickup`: #405 닫혔는지 확인, develop으로 switch
3. 그다음 빈 기간(12/07~12/14): **ST-1 미리 하기** — B 산출물 03·06·09를 지금 기능에 맞게 고치고 바뀐 B 화면 스크린샷 다시 찍기 (`docs/산출물/`, `node scripts/pr-screens.mjs`)
4. EV-3는 12/15~ (원격 `feature/EV-3-v3-eval`, 새 GMS 키 필요)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 커밋 범위에 `auth`는 쓸 수 없다 → 공통 수정은 `common`
- 레인 `final-v1` 작업 트리 detached로 남음 (사람 확인 대기)
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
