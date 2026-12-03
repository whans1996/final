# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 21:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-28a-ai-usage-progress

## 현재 기능

**F-28a AI 하루 한도·남은 횟수·분석 단계별 진행 표시** · 브랜치 `feature/F-28a-ai-usage-progress` · spec APPROVED `docs/specs/F-28a-ai-usage-progress.md` · `/pr-review` 진행 중 (사용자: 머지 전까지 계속)

## 진행
- ✅ BE AC1~AC7 `bd00067`, FE AC8~AC13 `48e3faf`, contract-checker 2건 `4b79506`
- ✅ reviewer: 반드시 1(남은 횟수 캐시가 실패로 돌아온 횟수를 반영 못 해 버튼을 막음)·권장 5건 반영. 권장 1(전날 FAILED 답 다시 시도가 한도 밖) → 사용자 선택으로 V29 `interview_answers.requested_at` `8e6c008`, FE `2f29eab`(fresh 다시 부르기·FAILED 뒤 refresh·resetsAt·role=status·aria-describedby·aria-valuenow). Schema.sql·ERD·결정로그 반영
- 이슈 #343 (B, UserProfileView AC9 부하 중 5초 타임아웃 → pre-push 거부 1회)

## 바로 다음 할 일
1. push → 8080 이전 BE(PID 43972, I-2 코드)를 **사용자가 꺼 주면** `cd backend && ./gradlew bootRun --args='--spring.profiles.active=local'` (끄는 명령은 권한 분류기에 막힘) → ui-verifier: SC-04 "오늘 AI 사용량", SC-05 남은 횟수, SC-07 진행 단계·개요 미리 보기·완료 커버리지, 면접 탭 남은 피드백 (1280·375px, 라이트·다크) → 스크린샷 `docs/산출물/screens/SC-0x-…` + 06 화면설계서 `<img>`
2. PR 설명 `.harness/pr-F-28a.md` (`Roadmap: F-28a`, @JoonseobKim: `IntegrationTestBase`·InterviewTab/QuestionCard spec pinia) → `gh pr create --base develop` → Codex 루프

## 막힌 점 / 결정 필요
- 8080 이전 BE 종료를 사용자에게 요청함

## 주의
- 처음 FE 테스트는 구현 뒤에 썼다 (리뷰 반영분은 red 먼저). PR 본문에 적기
