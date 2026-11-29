# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-29 10:40 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3b-seed-source

## 현재 기능

**K-3b 시드 검수 ③출처 대조 (GMS 판정)** `docs/specs/K-3b-seed-source.md` (**APPROVED** 11-29, 구현 중) · 브랜치 `feature/K-3b-seed-source` · 로드맵 K-3b 11/28~12/02

## 진행

- ✅ AC1 문장 나누기·AC3 본문 추출(jsoup)·AC4 단락 고르기 (d3fe150)
- ✅ AC2 페이지 받기·AC5 GMS 판정(`LlmStage.SEED_SOURCE`, 스키마·fixture·`seedsource/judge.md`)·AC6 플래그 (9b2ac03)
- 사용자 지시: 머지 직전까지 진행 (PR·CI·Codex). AC12 GMS 85장 실행만 확인받기

## 바로 다음 할 일

1. AC7·AC8·AC11: `backend/src/test/java/com/vibenote/seedsource/SourceCheckStore.java` (`data/seed/source-check.json` 읽기·쓰기, 카드 해시 SHA-256 앞 16자, 그대로 두기 조건) + `SourceCheckStoreTest`
2. AC9: `SeedSourceSettings`(공급자 gms만)·`SeedSourceRunner`(@Tag seed-source)·`build.gradle` `seedSource` 태스크, 판정 단락은 `.harness/seed-source/pages/<category>/<slug>.json`
3. AC10·AC11: `scripts/seed-check.mjs` ③ 경고·플래그 목록 + `scripts/test/seed-check.test.mjs`
4. prompt-evaluator 에이전트 seedSource 실행법, 산출물 09·08, spec 9절 구현 보완(0점 단락 제외, 조각이 제목 아닌 요소, 단락 3,000자 상한)

## 막힌 점 / 결정 필요
- 위험: 영어 문서 약 60장은 단락 고르기가 약할 수 있음 → 85장 판정 뒤 NOT_FOUND 원인 보고 (spec 9절)
- 사람: 노션 초대, F-05b liveTest + #226 실제 LLM 점검(12/08 전), #251 js PC `--move-env`

## 주의
- LlmStage·llm-schemas·llm-fixtures·application.yml·build.gradle·prompt-evaluator.md는 공통 → PR에서 @JoonseobKim
