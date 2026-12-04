# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 23:14 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-6-level-explain

## 현재 기능

**WP-6 수준 설명** · spec `docs/specs/WP-6-level-explain.md` **APPROVED** · 브랜치 `feature/WP-6-level-explain` · 이슈 #359 · PR① (F1·F3, AC1~AC14) 구현 중

## 진행
- ✅ AC1 F1: 템플릿 12개 `{{levelGuide}}` (커밋 1e3e371)
- ✅ AC2~AC12 F3 BE: V33(`analysis_level_runs`·`analysis_level_explanations`, `made_units` 추가는 spec 4절), `analysis/level/` 패키지(컨트롤러·`LevelRunService`·`LevelExplanationService`·`LevelRunJob`·`FlowLevelExplainer`·런처·실행기), `FLOW_LEVEL` 단계(프롬프트·스키마·fixture 3개, Mock 단계 채우기), 한도(`AnalysisUsageCounter`), 복구, `SecurityConfig` 공개 GET 2개. 테스트 `AnalysisLevelControllerTest` 13·`LevelRunJobTest` 9·`LevelRunLauncherTest` 2, BE 전체 통과
- ⬜ AC13·AC14 F3 FE

## 바로 다음 할 일
1. FE `frontend/src/api/analysisExplanations.js` (`fetchLevels`·`requestLevel`·`cancelLevel`·`fetchExplanations`) + `stores/analysisExplanations.js`(Pinia, 3초 폴링·화면 떠나면 멈춤) + `components/analysis/LevelSwitcher.vue`(탭 3개·진행 줄·취소·`[` `]`)
2. `AnalysisDetailView.vue`에 `?level=` 쿼리·LevelSwitcher, 개요·파일·흐름 탭이 store 설명을 읽게. 테스트 `LevelSwitcher.spec.js`·`analysisExplanations.spec.js`·`AnalysisDetailView.spec.js` (AC13·AC14)
3. contract-checker·ui-verifier → 산출물(ERD·요구사항·API 명세 표) → `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- PR①: 공통 파일 `SecurityConfig`(공개 GET 2개)·`V33` 마이그레이션 → PR 본문 "공통 코드 변경"에 적고 @JoonseobKim 멘션
- flow_level fixture는 직접 쓴 일반 문장 (eval 금지 R14)
- FE 작업 전 Docker Desktop 켜기 (oxlint)
