# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 22:49 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-6-level-explain

## 현재 기능

**WP-6 수준 설명** · spec `docs/specs/WP-6-level-explain.md` **APPROVED** · 브랜치 `feature/WP-6-level-explain` · 이슈 #359 · PR① (F1·F3, AC1~AC14) 구현 중

## 진행
- ✅ spec 승인 (H3 → WP-8 등 결정 4개 반영)
- ✅ AC1 F1: concept·interview·interview_feedback·recommend 템플릿 12개 `{{levelGuide}}` + "이 단계에서 수준에 맞게 쓰는 법", recommend `{{level}}` 제거 (`PromptTemplatesTest` WP6_AC1)
- ⬜ AC2~AC12 F3 BE: `V33__analysis_level_runs.sql`, 수준 전환 API·실행기·한도
- ⬜ AC13·AC14 F3 FE: `LevelSwitcher.vue`, `stores/analysisExplanations.js`

## 바로 다음 할 일
1. `backend/src/main/resources/db/migration/V33__analysis_level_runs.sql` (spec 4절 SQL 그대로) — WP-4 레인은 spec 단계라 V33 사용 가능, 구현 전 `node scripts/next-migration.mjs` 다시 확인
2. AC2·AC5·AC10 `AnalysisLevelControllerTest`(IntegrationTestBase) red → `analysis/level/` 패키지(컨트롤러·서비스·매퍼), F-28b 요청 시 설명 실행기(`FileExplainRequest*`) 방식 참고
3. AC3·AC4·AC7~AC9 `LevelRunJobTest`, `flow_level` 프롬프트·fixture 3개

## 막힌 점 / 결정 필요
- 없음

## 주의
- 마이그레이션 V33 (WP-4 레인이 먼저 쓰면 번호 바꾸기)
- PR①·② 공통 파일(`SecurityConfig` 공개 GET 2개, `views/admin/`) → @JoonseobKim 멘션
- flow_level mock fixture는 dev·demo 데이터만 (절대 규칙 11·R14)
- 📥 EV-2 v2 점수(B→A): F1은 4단계만 바꾸고 개요·파일·흐름 D 하락 대응은 EV-3 (spec 8절)
