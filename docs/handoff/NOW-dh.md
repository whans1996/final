# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 18:44 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** (수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock) · 브랜치 `feature/F-27b-level-rubric` · spec `docs/specs/F-27b-level-rubric.md` APPROVED (12-01) · 로드맵 12/02~12/04, 넘겨주기 A→B 12/04

## 진행
- ✅ AC1~AC12 커밋·push (spec 체크리스트 참고): 기준표 `prompts/_levels/`+`{{levelGuide}}`, 파일 두 필드 파싱·V21·증분 복사·상세 API·파일 탭, 퀴즈 오해 입력·정답 유일 규칙, `QUIZ_CHECK`(`QuizCheck`·`QuizGenerator.generateChecked`·`prompts/quiz_check/common.md`), 평가 러너 `quizCheck`·파일 행 두 필드
- 기존 테스트 수정: 흐름 senior 머리 줄 "숙련 개발자", 점검 호출로 단계·사용 로그 목록에 quiz_check, 묶음 5개 기대값
- ✅ dev DS-02-01 v2 GMS 실행(사용자 승인, 18회, 오류 0, 세 수준 두 필드 6/6, 점검 제거 0, 퀴즈 10/9/5). 보고서 `.harness/prompt-eval/20261201-183647-DS-02-01-all.json`(로컬)
- ✅ 파일 묶음 출력 +105% → `batch-size` 6→5 (결정로그 12-01, de6b2bb)
- ✅ AC6 ui-verifier 통과(데스크톱·모바일·다크, 로컬 분석 28 파일 889·890·891, 스크린샷 `.harness/screens/f27b_*.png`, 임시 계정 `.harness/f27b-ui-cred.txt`). 서버는 내림

## 바로 다음 할 일
1. AC13·AC14: 위 보고서 `results.<level>.{overview,files,flows,concepts,quiz}` 원문으로 `llm-fixtures/<stage>/<level>.json` 12개 작성(지금 공통 fixture와 같은 파일 묶음·흐름 경로·`conceptName`에 맞춰 문장만 수준별로, 파일 fixture는 batch 5에 맞게 항목 수 확인), 공통 overview·file·flow·quiz.json 삭제. `MockLlmClient`가 `llm-fixtures/<stage>/<level>.json` 우선·없으면 공통. 테스트 `MockLlmClientTest#AC13_*`, `LlmSchemasTest` 수준별 순회, `AnalysisPipelineTest` 수준별 끝까지(AC14)
2. 마무리: 산출물(ERD·Schema.sql, 06 화면설계서 SC-07, 09 데이터셋 DS-06, 08 AI 활용), contract-checker, `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- fixture용 GMS 실호출은 사용자 승인(12-01)을 받았지만 실행은 `prompt-evaluator`로만, dev(DS-02-01)만. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(기준선 비교용, AC11)
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검
