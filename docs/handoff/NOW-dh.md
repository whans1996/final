# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-11 23:06 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-453-learning-fe

## 현재 기능
**남은 follow-up 앞당겨 처리** (12-11 사용자 지시 "남의 것까지 다 처리", 결정로그 12-11 마지막 행). 다섯 PR 묶음으로 순서대로 한다.
- ① 학습 화면 FE `feature/issue-453-learning-fe` (develop에서 땀): #453·#445(WP-15로 이미 해결)·#380·#461·#463·#403·#466 코드·리뷰 반영(반드시 2·권장 8) 끝, push·PR 생성 중
- ② 퀴즈·팀 BE: #415·#417·#454·#422·#464 (아직 브랜치 없음)
- ③ 분석 BE: #468·#432·#436·#470·#420
- ④ 견고성: #386·#473(1+2+3 모두)·#376(전체 공개 GET 401, Refresh 실패 시 공개 화면은 비회원으로 재요청)
- ⑤ 데이터: #429·#396
- 제외: #451·#416(B PR #437)·#419·#327·#251·#367·#306·#110~#115

## 진행 상태
- [x] ① 코드·테스트·문서 (spec CD-1a·U-1b·F-21a·F-29b·WP-5·WP-7, 06, 결정로그, 로드맵 ST-1)
- [x] ① verifier·reviewer 반영
- [ ] ① PR(Closes #453 #445 #380 #461 #463 #403 #466, @JoonseobKim 멘션: StructureGraph·bottomTabs·conceptLevels) → Codex 루프
- [ ] ②~⑤

## 바로 다음 할 일
1. ① reviewer 지적 반영 → `.harness/pr-issue-453.md` → push → `gh pr create --base develop` → `node scripts/codex-review.mjs <PR> --request --wait --status` (background)
2. ② 브랜치 `feature/issue-415-quiz-team` (origin/develop에서): #417 `TeamMapper.xml` question_count·`findQuestionLayers`에 `q.hidden_at IS NULL` → #415 `SampleMapper.xml` hidden_at·type·code + `SampleQuestion`·`SampleQuizResponse.Question` type·code + `SampleQuiz.vue` OX·CodeBlock → #454 `TeamStatusService.summary` 역산 가능하면 null → #422 락 순서·`box=sent`·초안 보존 → #464

## 막힌 점
- 없음

## 주의
- 로컬 DB에 WP-14 시드 마이그레이션이 적용돼 있어 develop 계열 BE는 `--spring.flyway.ignore-migration-patterns=*:missing`로 띄운다
