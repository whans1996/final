# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-06 22:10 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-7-learning-loop

## 현재 기능

**WP-7 학습 루프** (#361) · 브랜치 `feature/WP-7-learning-loop` · spec **APPROVED**(12-06) · 로드맵 12/07~12/08 · Opus/high · 사용자 지시: 머지 전(PR·CI·Codex COMPLETE)까지 진행

## 진행
- ✅ 필수 구현·R22 65장·산출물·계약·화면 점검 끝, develop(WP-13a) 병합 7e47f23a (V40→**V44**, SC-36→**SC-37**)
- 🟡 reviewer(높음1·중간2·낮음11) 반영 중 — **미커밋**: 퀴즈 재풀이로 미래 회차 끝내지 않음(`completeByQuiz` source_plan_id·날짜 조건), `grade` 미래 날짜 409 `REVIEW_PLAN_003`, `gradePreview` readOnly·`findOwnedNoLock`, `updateStatus` grade=NULL, `useHotkeys` 버튼·링크 포커스면 Space·Enter 비킴(공통), 오늘 복습 Space는 펼칠 카드 있을 때만·409 002면 다음 카드·status 영역 상시, GradeButtons aria-keyshortcuts, ReviewPlanAddButton 늦은 응답 무시, RESET 밀린 날짜 문구, `/licenses` 문구 실제에 맞춤(spec AC36·06), conventions 002·003, FE 테스트 이름 WP-7 접두, 이슈 #403(오늘 복습 가벼운 조회)
- 🟡 사용자 결정(12-06): **R22 검수는 AI가 65장 전부** (결정로그·spec AC34·09 반영). 검수 에이전트: MySQL 끝(4장 고침, 결과 scratchpad review-mysql.json), Oracle·MDN 진행 중, 위험군 밖 5장 다시 쓰기 진행 중
- FE 관련 테스트 804 통과. BE는 verify all(병합 직후 시작) 끝난 뒤 `ReviewGradeTest`·`QuizConfidenceTest`·`QuizSubmitConcurrencyTest` + spotless + `OpenApiExportTest`(409 설명 바뀜)

## 바로 다음 할 일
1. BE: `cd backend && ./gradlew spotlessApply test --tests "*ReviewGradeTest" --tests "*QuizConfidenceTest" --tests "*QuizSubmitConcurrencyTest" --tests "*OpenApiExportTest" --tests "*ReviewPlan*"` → openapi.json 포함 `fix(WP-7): reviewer 반영 …` 커밋
2. 에이전트 끝나면 seed-build → seed-check(+--be) → `rewrite-r22.json` `review`(검수자 AI 에이전트, 카드별 통과·고침, 확인 못 한 주장) → `fix(WP-7): R22 AI 검수 반영` 커밋 → push
3. `/pr-review` (본문: Roadmap WP-7, Closes #361, @JoonseobKim 공통 useHotkeys·ErrorCode·V44·R__seed·메뉴·LicensesView, AI 검수 결정, 확인 못 한 주장 목록)

## 막힌 점 / 결정 필요
- spec 9절 나중 항목 → 12/08 중간 점검. PR 리뷰로 더한 규칙(AC2 미래 평가 409, AC5 다음 회차 조건)은 PR에서 사용자 확인

## 주의
- 로컬 `vibenote` DB에는 옛 번호 V40(=지금 V44 내용)이 적용돼 지금 브랜치 BE가 validate 실패. 로컬 실행 시 별도 DB나 flyway_schema_history V40 행 정리
