# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 13:02 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-26b-ts-react-structure

## 현재 기능

**F-26b ① TS·React 구조** · spec `docs/specs/F-26b-ts-react-structure.md` APPROVED · 브랜치 `feature/F-26b-ts-react-structure` · 로드맵 12/02~12/08 · `/implement` 진행 중 (AC 14개 모두 green, 마무리 검증 단계)

## 진행
- ✅ AC1~AC7·AC12·AC14 (커밋 43d7b5f·20d965c 등), 하네스 seed 영역 분리 (41b804f)
- ✅ AC8~AC10 (028c7f0, BE 1768개 통과, openapi.json 갱신). `ApiDetector`·`FlowGenerator`·`StructureService`·`HttpLinker`, 세부는 spec 5.5절
- ✅ AC11 #156: 파일 목록 선별 줄 ` *`(`ExplainPrompts.SELECTED_MARK`), 개요 프롬프트 3종 지시, `OverviewExplainer` 버린 개수 INFO (8ef1fa8). develop 20커밋 병합(504f20e)
- ✅ AC13 FE: `AnalysisOverviewTab.vue` `fileSelected === false` → "설명 대상 아님", `analyses.js` JSDoc. FE 검증 통과 (2ba771b). contract-checker 불일치 0, ui-verifier 통과(분석 26), 산출물 08 메모

## 바로 다음 할 일
1. `/pr-review` 진행 중: verifier·reviewer·contract-checker → 지적 반영 → PR 본문(`Closes #283`·`Closes #156`, AC7 수동 결과: DS-09 v1 선별 30개에 `JwtAuthenticationFilter.java`, 스크린샷 `.harness/screens/f26b_{desktop,mobile}.png`) → gh PR 생성
- 완료: AC7 수동(분석 27), #121 본문 남은 6개로 수정, 산출물 09·`data/demo/README.md` 메모

## 막힌 점 / 결정 필요
- 없음

## 주의
- PR 본문: 공통 파일 `backend/build.gradle`·`.github/workflows/ci.yml`·`CLAUDE.md`·`data/demo/README.md` 변경 → @JoonseobKim 멘션, 하네스 변경 섞임 명시, `Closes #283`·`Closes #156`
