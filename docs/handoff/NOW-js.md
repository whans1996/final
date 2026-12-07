# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 15:47 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-review-schedule

## 현재 기능

**WP-7b 학습 루프 [나중] PR②** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-review-schedule` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · PR① #418 머지됨(2.4·2.3) · 이번 PR: 2.1 ✅ → 2.5 ✅ → 2.2 ✅ → 2.7 → 2.6

## 진행
- ✅ 2.1 AC6~AC8, 2.5 AC28~AC31 (push됨)
- ✅ 2.2 AC12·AC13 (f432234): 시드 `prereq:` → `scripts/lib/seed/prereq.mjs` → `R__seed_prereqs.sql`(위험군 42장), `ConceptPrerequisiteService`, 카드 상세·오늘 복습 `prerequisites`, `PrerequisiteLine` / 내 문항 `concept/myquestion/*` API·`MyQuestionsPanel`·`MyQuestionTry`, `CONCEPT_005`
- 454f897: seed-build 테스트가 진짜 `R__seed_prereqs.sql`을 덮어쓰던 것 고침(`--prereq-out`)
- 검증: 관련 BE(reviewplan·concept·seed·flyway) ✅, FE verify ✅, 하네스 seed 76+1 ✅ · spec 9절 2.1·2.5·2.2 결정 기록

## 바로 다음 할 일
1. push 결과 확인 (pre-push 전체, 시드가 바뀌어 seed 예제 검사 포함)
2. 2.7 AC37 새 카드 20장 (G7, `html`·`css`·`jpa` 카테고리 신설): spec 2.7절·#412 주의 먼저 읽기. eval 데이터 금지(절대 규칙 11), reference는 DS-01 도메인만, `node scripts/seed-check.mjs --card <slug>` ④ 원문 인용 검사 통과, 쓴 에이전트와 **다른 에이전트**가 reference 원문 대조 검수(결정로그 12-06 R22 방식). 카테고리 추가는 BE `ConceptCategories.ORDERED`·FE `utils/conceptCategories.js`·`category-defaults.json`(NCS) 함께. 새 카드에 `prereq:`도 단다(AC12)
3. 2.6 AC32·AC33 내 말로 설명(LLM mock, `self_explanations`는 V44에 있음, `CONCEPT_004` 429) · #416
4. 끝나면 `/pr-review` (ui-verifier: 개념 탭·카드 상세·복습 계획·오늘 복습)

## 막힌 점 / 결정 필요
- 없음. spec 9절 WP-7b 결정(2.4·2.3·2.1·2.5·2.2)은 A 확인 대기 (PR 본문에 적는다)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기, `git stash`도 하지 않기(검증이 작업 트리를 읽음)
- PR 공통 코드 변경 @whans1996: LearningMapper.xml `conceptStates`, ReviewPlan*·TodayReviewView·analysis/concept·AnalysisController·AnalysisDetailView·JobMapper·시드 하네스(`scripts/lib/seed`)·`data/seed/concepts`(A 영역), ErrorCode, ConceptService·ConceptDetailResponse·ConceptDetailView(공통)
- 상대 PR #423(WP-4 PR②) 열림 · develop CI cdc6db28 BE 실패 원인 미확인
- 레인 `final-v1` detached
