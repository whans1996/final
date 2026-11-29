# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-29 10:26 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3b-seed-source

## 현재 기능

**K-3b 시드 검수 ③출처 대조 (GMS 판정)** `docs/specs/K-3b-seed-source.md` (**APPROVED** 11-29) · 브랜치 `feature/K-3b-seed-source` · 로드맵 K-3b 11/28~12/02

## 진행

- ✅ 다음 순서 합의: K-3b → L-1c → SD-1 → K-3c → P-1b (P-1b 날짜는 11/28~12/03 그대로, 사용자 "미루지 말자")
- ✅ K-3b spec 초안 AC1~AC12, 결정 3개(문장별 3단계·source-check.json 커밋·관련 단락 12k자) 결정로그 11-29

## 바로 다음 할 일

1. `/clear` → `/implement K-3b` (Opus/high). 순서: BE 테스트 소스 `com.vibenote.seedsource` 패키지에 SentenceSplitterTest(AC1)·PageExtractorTest(AC3, jsoup testImplementation)·PassageSelectorTest(AC4)부터 red → green
2. 그다음 LlmStage.SEED_SOURCE + `llm-schemas/seed_source.json`, SourceJudge(AC5·6), SourceCheckStore(AC7·8·11), `seedSource` Gradle 태스크(AC9), `scripts/seed-check.mjs` ③(AC10)
3. AC12 85장 GMS 판정은 사람이 요청할 때만 (절대 규칙 6)

## 막힌 점 / 결정 필요
- 위험: 영어 문서 약 60장은 한국어 카드와 단어가 덜 겹쳐 단락 고르기가 약할 수 있음 → 85장 판정 뒤 NOT_FOUND 원인 보고 (spec 9절)
- 사람: 노션 초대, F-05b liveTest + #226 실제 LLM 점검(12/08 전), #251 js PC `--move-env`

## 주의
- LlmStage·llm-schemas·build.gradle·prompt-evaluator.md는 공통 → PR에서 @JoonseobKim 멘션
- 유스케이스 PNG는 PlantUML jar 없음 (I-1a·L-1b `.puml`만 반영)
