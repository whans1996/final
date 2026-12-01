# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 18:12 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** (수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock) · 브랜치 `feature/F-27b-level-rubric` · spec `docs/specs/F-27b-level-rubric.md` APPROVED (12-01) · 로드맵 12/02~12/04, 넘겨주기 A→B 12/04

## 진행
- ✅ AC1·AC2 수준 기준표: `prompts/_levels/{beginner,junior,senior}.md`, overview·file·flow·quiz 12개 템플릿 "독자" 절 → `{{levelGuide}}` + "이 단계에서 수준에 맞게 쓰는 법" 절. `PromptTemplates`가 값이 없으면 기준표 주입(첫 렌더 때 읽음). `PromptTemplatesTest#AC1_*·AC2_*`, BE 전체 통과. 커밋 2203b9d, push(pre-push 전체 검증) 진행 중
- 흐름 senior 머리 줄이 "시니어"→"숙련 개발자"로 통일되어 `FlowGeneratorTest` 확인 문구만 바꿈
- ✅ AC3 파일 학습 필드 파싱: `FileExplanation` 5필드(3인자 생성자 유지), `FileExplainer.learningField`(strip·500/300자·비문자열 null), `llm-schemas/file.json` strict 두 필드, `prompts/file/*.md` 출력 형식·길이(설명 1,200/400/250)·수준별 whyThisWay 지시. `FileExplainerTest#AC3_*`, `PromptTemplatesTest#F27b_AC3_*`
- ✅ AC4 저장·복사: V21(`why_this_way`·`common_misconception`), `AnalysisMapper.updateFileExplanation` 두 열, `VersionCompareMapper.copyExplanations` 두 열 복사, `AnalysisFile` 필드. `AnalysisExplainingPipelineTest#F27b_AC4_*`, `IncrementalPipelineTest#F27b_AC4_*`
- ✅ AC5 `GET /api/analyses/{id}/files/{fileId}` 두 필드(`findFile` SELECT, `AnalysisFileResponse` `@Schema`), openapi.json 갱신. 테스트는 파일 상세 테스트가 모인 `AnalysisResultApiTest#F27b_AC5_*`(spec 7절 위치와 다름)
- ✅ AC6 FE: `AnalysisFilesTab.vue` 설명 아래 `data-section="why-this-way"`·`"common-misconception"` 섹션(null이면 숨김), `fetchAnalysisFile` JSDoc. Vitest `AnalysisFilesTab 학습 필드 (F-27b AC6)` 3개. ui-verifier는 아직(서버 띄워야 함)
- ✅ AC7 퀴즈 입력 흔한 오해: `QuizPrompts.Input.misconceptions`(코드에 넣은 파일만·최대 10줄·코드 상한에서 후보 길이 선차감), quiz 템플릿 `## 흔한 오해 (오답 보기 소재)`·정답 유일 규칙 3줄, `findFiles`가 `common_misconception` 읽음. `QuizPromptsTest#F27b_AC7_*`
- develop 자동 병합(상대 #308·#309) 뒤 BE 전체 통과, openapi.json 변화 없음
- ✅ AC8~AC10·AC12 `QUIZ_CHECK`: `LlmStage.QUIZ_CHECK`, `quiz/QuizCheck`(문항 조각 `<<<QUESTION no=n>>>`·판정 해석: 범위 밖·중복 번호 무시), `QuizGenerator.generateChecked`→`Result(questions, checkRemoved, checkFailed)`, `prompts/quiz_check/common.md`·`llm-schemas/quiz_check.json`·`llm-fixtures/quiz_check.json`, `PromptTemplates.render(stage, values)`, `MockLlmClient.fillQuizChecks`. 파이프라인 사용 로그에 `quiz_check` 행
- ✅ AC11: `EvalPipeline` quiz → `generateChecked`, 레벨 결과에 `quizCheck{checkRemoved,checkFailed}`, 파일 행 `whyThisWay`·`commonMisconception`, 예상 호출 수 퀴즈 +1, `RecordingLlmClient.unitCalls`는 QUIZ_CHECK 제외(퀴즈 단위 첫 통과 판단). `EvalPipelineTest#F27b_AC11_*`, `QuizRegenerationRunnerTest#F27b_AC11_*`
- 이번 세션: AC1~AC12 완료. 남음: AC6 화면 점검, AC13·AC14 수준별 fixture, 산출물

## 바로 다음 할 일
1. AC6 화면 점검: BE `bootRun`(local) + FE `npm run dev`, 로컬 DB 분석 파일 하나에 `UPDATE analysis_files SET why_this_way=…, common_misconception=…`로 값을 넣고 ui-verifier(데스크톱·모바일·다크)
2. AC13·AC14: 사람에게 `prompt-evaluator`로 DS-02-01(dev) v2 프롬프트 실행 요청(약 12회 GMS, 개요·파일 1묶음·흐름 1개·퀴즈+점검 × 3수준) → 출력으로 `llm-fixtures/<stage>/<level>.json` 12개 작성(지금 fixture와 같은 파일 묶음·흐름·개념 이름), 공통 overview·file·flow·quiz.json 삭제. `MockLlmClient`가 `llm-fixtures/<stage>/<level>.json` 우선·없으면 공통. 테스트 `MockLlmClientTest#AC13_*`, `LlmSchemasTest` 수준별 순회, `AnalysisPipelineTest` 수준별 끝까지(AC14)
3. 마무리: 산출물(ERD·Schema.sql, 06 화면설계서 SC-07, 09 데이터셋 DS-06, 08 AI 활용), contract-checker, `/pr-review`

## 막힌 점 / 결정 필요
- 없음

## 주의
- fixture용 GMS 실호출은 사용자 승인(12-01)을 받았지만 실행은 `prompt-evaluator`로만, dev(DS-02-01)만. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(기준선 비교용, AC11)
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검
