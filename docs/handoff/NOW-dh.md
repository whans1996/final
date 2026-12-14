# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 18:43 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-8-learning-path

## 현재 기능

UC-8 학습 경로 (#491) · `feature/UC-8-learning-path` (develop 8ef8c39에서) · spec APPROVED (`docs/specs/UC-8-learning-path.md`, 12-14 사용자 "uc-8도 진행해") · Opus/high

## 진행

- [x] UC-2 PR #508: CI 초록, Codex ✅, 완료 표시. **머지는 사람이**
- [x] UC-3 PR #511 생성 (#508 다음 머지), Codex 루프 진행 중 (`node scripts/codex-review.mjs 511 --request --wait --status`). 후속 #510
- [ ] UC-8: L2 BE(경로 계산·API) → L2 FE(개념 탭) → L3(learning-summary.nextConcept·대시보드) → L4(nextConcepts·카드 흐름 줄) → L5(직무 역 카드) → L6(퀴즈 다음 할 일) → C6(빈 직무 안내) → 문서 → PR

## 바로 다음 할 일

`backend/src/main/java/com/vibenote/analysis/path/LearningPathPlanner.java`(초안 scratchpad `LearningPathPlanner.java`)와 `LearningPathPlannerTest`(AC1·AC4)부터. 이어서 `LearningPathService`(개념 탭 항목 + `ConceptMapper.findPrerequisites` 깊이 3·10장 + `LearningQueryService.states`), `AnalysisController` `GET /{id}/learning-path`, `LearningPathApiTest`(AC2·AC3·AC5).

## 막힌 점

없음.

## 주의

- UC-3 Codex 지적이 오면 `feature/UC-3-analysis-input`로 돌아가 고친다. UC-8은 공통 파일(`concept/`·`views/concept/`·`components/concept/`·openapi) 고침 → PR에서 @JoonseobKim. LLM 호출 없음
