# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 14:49 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-review-schedule

## 현재 기능

**WP-7b 학습 루프 [나중] PR②** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-review-schedule` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] · PR① #418 머지됨(12/07 14:27, 2.4·2.3) · 이번 PR: 2.1 AC6~AC8 ✅ → 2.5 진행 중 → 2.2 → 2.7 → 2.6

## 진행
- ✅ 2.1 AC6~AC8: c8cbc1f(BE), 780b551(FE), c64f69c(NOW) · push(pre-push BE 전체) 백그라운드 진행 중
- 🟡 2.5 AC28 BE 구현 완료·미커밋·미실행: `AnalysisConceptService.setHidden`·`link`, `AnalysisController` `PATCH /api/analyses/{id}/concepts/{conceptId}` `{hidden}`·`POST /api/analyses/{id}/concepts` `{conceptId,fileId}`(201), `AnalysisConceptMapper.updateHidden`·`insertManual`·LinkRow `source`·`hidden`, 응답 `items[].source`·`hiddenConcepts[{conceptId,name}]`(주인만), 숨김 필터 `ConceptMapper.findAppearances`·`JobMapper.findMyAnalysisConceptLinks`·`findAnalysisConceptLinks`, ErrorCode `ANALYSIS_022`(이미 연결, spec의 ANALYSIS_012는 비밀 링크가 써서 번호 바꿈)·`ANALYSIS_023`(끝나지 않은 분석)
- 테스트 작성: `analysis/AnalysisConceptLinkApiTest` (WP7_AC28_* 6개)

## 바로 다음 할 일
1. push 끝난 뒤 `cd backend && ./gradlew spotlessApply` → `./gradlew test --tests "*AnalysisConceptLinkApiTest" --tests "*AnalysisConceptApiTest" --tests "*Job*" --tests "*OpenApiExportTest"` 초록 확인 (기존 `AnalysisConceptApiTest`의 `items` 순서·필드 영향 확인)
2. spec 3절 새 에러 코드 표 `ANALYSIS_012` → `ANALYSIS_022`·`ANALYSIS_023` 추가, 9절 "2.5 묶음" 결정(파일 다른 분석 404 ANALYSIS_001, 숨긴 연결 재연결 409, 퀴즈 프롬프트·추천·팀 모듈은 숨김 안 거름) 기록 → 커밋 `feat(WP-7b): AC28 …`
3. FE AC28: 분석 개념 탭 주인 "숨기기"·"숨긴 연결 n개" 되살리기·카드 직접 연결 (api/analyses.js `hideConceptLink`·`linkConcept`) → AC29 `POST /api/review-plans/bulk` → AC30·AC31

## 막힌 점 / 결정 필요
- 없음. spec 9절 WP-7b 결정(2.4·2.3·2.1 묶음)은 A 확인 대기 (PR 본문에 적는다)

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- PR 공통 코드 변경 @whans1996: LearningMapper.xml `conceptStates`, ReviewPlan*·analysis/concept·AnalysisController·JobMapper(A 영역), ErrorCode, ConceptService·ConceptDetailResponse·ConceptDetailView(공통)
- 상대 PR #421(WP-10, V46·build.gradle heap)이 먼저 머지되면 `git merge origin/develop`
- 레인 `final-v1` detached
