# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 15:24 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-review-schedule

## 현재 기능

**WP-7b 학습 루프 [나중] PR②** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-review-schedule` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · PR① #418 머지됨(2.4·2.3) · 이번 PR: 2.1 ✅ → 2.5 ✅ → 2.2 → 2.7 → 2.6

## 진행
- ✅ 2.1 AC6~AC8 (c8cbc1f·780b551)
- ✅ 2.5 AC28 (8b9ec9a·aa91f8e), AC29 (2a4a379·2c92094), AC30 (2c92094), AC31 (6091566: 삭제 되돌리기 5초, 오늘·밀린 체크 = GOOD 평가, 평가하기 → /review?plan=)
- develop 병합 0945c3e (WP-10 #421, V49) — openapi 재생성 차이 없음
- 검증: 관련 BE 테스트 ✅, FE verify ✅ · spec 9절 2.1·2.5 묶음 결정 기록

## 바로 다음 할 일
1. push 결과 확인 (pre-push BE 전체, V49 병합 포함)
2. 2.2 오늘 복습 모드: spec 2.2절 AC12(G9 선수 개념: 시드 frontmatter `prereq` → `scripts/seed-build.mjs` → `concept_prerequisites`, 검사기 없는 이름·자기 자신·순환 오류, 카드 상세·오늘 복습 `prerequisites:[{id,name,learned}]`, "먼저 보면 좋은 카드" 줄)·AC13(I5 내 문항 `GET|POST /api/concepts/{id}/my-questions`, `PUT|DELETE …/{qid}`, `user_questions` 테이블은 V44에 있음) — 테스트 `ConceptPrerequisiteTest#WP7_AC12_*`, `scripts/test/seed-prereq.test.mjs`
3. 그다음 2.7(AC37 새 카드 20장, 시드는 A 관리 → 확인) → 2.6(AC32·AC33 내 말로 설명, LLM mock) · #416
4. 각 묶음 끝나면 ui-verifier(개념 탭·카드 상세·복습 계획·오늘 복습)는 `/pr-review` 때 한 번에

## 막힌 점 / 결정 필요
- 없음. spec 9절 WP-7b 결정(2.4·2.3·2.1·2.5)은 A 확인 대기 (PR 본문에 적는다)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- PR 공통 코드 변경 @whans1996: LearningMapper.xml `conceptStates`, ReviewPlan*·TodayReviewView·analysis/concept·AnalysisController·AnalysisDetailView·JobMapper(A 영역), ErrorCode, ConceptService·ConceptDetailResponse·ConceptDetailView(공통)
- 상대 PR #423(WP-4 PR②) 열림 · develop CI cdc6db28 BE 실패 원인 미확인
- 레인 `final-v1` detached
