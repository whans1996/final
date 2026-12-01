# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 19:18 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** (수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock) · 브랜치 `feature/F-27b-level-rubric` · spec `docs/specs/F-27b-level-rubric.md` APPROVED (12-01) · 로드맵 12/02~12/04, 넘겨주기 A→B 12/04

## 진행
- ✅ AC1~AC14 모두 커밋·push (마지막 1ec9053 AC13·AC14, 58d0c23 작업로그). pre-push 전체 검증 통과
- AC13·AC14: `MockLlmClient.fixture()`가 `llm-fixtures/<stage>/<level>.json` → `<stage>.json` 순. main fixture는 overview·file·flow·quiz 수준별 12개(파일 5항목, 퀴즈 6/6/5), 공통 4개 삭제. 테스트 전용 overview는 `src/test/resources/llm-fixtures/overview/<level>.json`
- ✅ AC6 ui-verifier 통과, DS-06 문서(datasets.json·09) 갱신

## 바로 다음 할 일
1. 산출물: ERD·Schema.sql(`node scripts/export-schema.mjs`, V21 `analysis_files.why_this_way`·`common_misconception`), `docs/산출물/06` 화면 설계서 SC-07 파일 탭 두 칸("왜 이렇게 썼나요"·"흔한 오해"), `docs/산출물/08` AI 활용 1절에 퀴즈 정답 유일 점검(`quiz_check`)·수준 기준표(`prompts/_levels/`)
2. contract-checker (파일 상세 API `whyThisWay`·`commonMisconception` ↔ FE `src/api`) → spec 체크리스트 체크
3. `/pr-review` (PR 본문 `Roadmap: F-27b`, 넘겨주기 A→B 12/04)

## 막힌 점 / 결정 필요
- 없음

## 주의
- GMS 실호출은 끝(사용자 승인 12-01, dev DS-02-01만). 더 부르지 않는다. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(AC11)
- Windows python으로 파일을 쓰면 CRLF → `sed -i 's/\r$//'`
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검
