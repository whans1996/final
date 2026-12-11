# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-12 00:41 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-415-quiz-team

## 현재 기능
**남은 follow-up 앞당겨 처리** (12-11 사용자 지시 "남의 것까지 다 처리", 결정로그 12-11 끝 두 행). 다섯 PR 묶음을 순서대로.
- ① 학습 화면 FE **PR #475** (`feature/issue-453-learning-fe`): Codex ✅ dc570fc, CI 초록, 스크린샷 505ea2d → **사람 머지 대기**. 로컬에 NOW 커밋 1개 미push (안 올려도 됨)
- ② 퀴즈·팀 (`feature/issue-415-quiz-team`): #417 · #415 · #454 · #422 · #464 AC1~7 · 문서 · reviewer 반영 af33a29(V64 `review_plans.review_counted`). **push(pre-push 전체 검증) 중 → PR**
- ③ 분석 BE: #468·#432·#436·#470·#420 / ④ 견고성: #386·#473(1+2+3)·#376 / ⑤ 데이터: #429·#396
- 제외: #451·#416(B PR #437)·#419·#327·#251·#367·#306·#110~#115

## 진행 상태
- [x] ② 구현: #417 #415 #454(`TeamTotals`) #422 #464(RECHECK 새 action, 쉬는 날 거꾸로, 숨긴 오답, 점검 fail-closed)
- [x] ② 문서: spec WP-1·WP-10·WP-4·F-20b·F-27b·L-1c·WP-7, 06(SC-24·SC-41·SC-07·퀴즈 결과), 결정로그 12-12 두 행, 07 재생성
- [x] ② reviewer 반드시 2·권장 6 반영, verifier all의 EvalPipelineTest F27b_AC11 스텁 수정
- [ ] ② push → PR(`.harness/pr-issue-415.md` 준비됨) → Codex → 스크린샷(SC-41 합계 숨김, 샘플 퀴즈 O/X)

## 바로 다음 할 일
1. push 끝나면 PR 본문 `.harness/pr-issue-415.md`: Closes #417 #415 #454 #422 #464, `Roadmap: ST-1 (일부)`, @JoonseobKim(SampleQuiz.vue·PeerQuestionPanel.vue·공통) → `git push -u origin feature/issue-415-quiz-team` → `gh pr create --base develop` → `node scripts/codex-review.mjs <PR> --request --wait --status` (background)
2. 그다음 ③ 브랜치 `feature/issue-468-analysis-be` (origin/develop에서): #468·#432·#436·#470·#420

## 막힌 점
- 없음

## 주의
- 로컬 DB에 WP-14 시드 마이그레이션이 적용돼 있어 BE는 `--spring.flyway.ignore-migration-patterns=*:missing`로 띄운다
- 파일 편집 python은 `newline=''`로 (Windows CRLF 방지). 같은 트랜잭션 테스트에서 jdbc로 바꾼 뒤 다시 요청하면 MyBatis 1차 캐시가 옛 값을 준다
- #464 AC6로 쉬는 날 배정이 바뀌어 대시보드 달력 표시가 달라진다(옛 공백이 "쉼" 대신 빈칸)
