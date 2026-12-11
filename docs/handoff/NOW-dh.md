# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-12 01:15 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-415-quiz-team

## 현재 기능
**남은 follow-up 앞당겨 처리** (12-11 사용자 지시 "남의 것까지 다 처리", 결정로그 12-11 끝 두 행). 다섯 PR 묶음을 순서대로.
- ① 학습 화면 FE **PR #475**: Codex ✅ dc570fc, CI 초록, 스크린샷 → **사람 머지 대기**
- ② 퀴즈·팀 **PR #476** (`feature/issue-415-quiz-team`, Closes #417 #415 #454 #422 #464): reviewer 반영 af33a29(V64 `review_plans.review_counted`), 스크린샷 cffd513(SC-41), Codex P1·P2 → 12ab135 수정, **Codex ✅ 12ab135** → CI 확인 뒤 사람 머지 대기
- ③ 분석 BE: #468·#432·#436·#470·#420 / ④ 견고성: #386·#473(1+2+3)·#376 / ⑤ 데이터: #429·#396
- 제외: #451·#416(B PR #437)·#419·#327·#251·#367·#306·#110~#115

## 진행 상태
- [x] ② 구현·문서·reviewer(반드시 2·권장 6)·verifier all·스크린샷·PR #476
- [x] Codex P1(같은 퀴즈 동시 제출이 하루 퀴즈 수를 두 번 셈 → `LearningDayService.recordFirstQuizAnswers`가 그날 행 잠근 뒤 셈) · P2(팀 잠금 뒤 프로젝트 재확인 `TeamProjectMapper.lockInTeam`)
- [ ] ② CI 초록 → 사람 머지 (Codex ✅ 12ab135)

## 바로 다음 할 일
1. PR #476 CI 확인(`gh pr checks 476`), 실패면 `gh run view --log-failed` 요약 후 수정
2. ③ 브랜치 `git switch -c feature/issue-468-analysis-be origin/develop` → #468·#432·#436·#470·#420 이슈 본문(`gh issue view`)대로 실패 테스트부터

## 막힌 점
- 없음

## 주의
- 로컬 DB에 WP-14 시드가 있어 BE는 `--spring.flyway.ignore-migration-patterns=*:missing`로 띄운다. 로컬 DB에 V64가 적용됐다
- python 편집은 `newline=''`. 같은 트랜잭션에서 같은 인자로 MyBatis select를 두 번 부르면 1차 캐시가 옛 값을 준다(잠금 뒤 재확인은 다른 statement로)
- #464 AC6로 쉬는 날 배정이 바뀌어 달력 표시가 달라진다. Schema.sql은 제출 전 `node scripts/export-schema.mjs`(Docker)로 다시 만든다
