# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 17:13 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/F-27b-level-rubric

## 현재 기능

**F-27b v2 프롬프트** (수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock) · 브랜치 `feature/F-27b-level-rubric` · spec `docs/specs/F-27b-level-rubric.md` APPROVED (12-01) · 로드맵 12/02~12/04, 넘겨주기 A→B 12/04

## 진행
- ✅ AC1·AC2 수준 기준표: `prompts/_levels/{beginner,junior,senior}.md`, overview·file·flow·quiz 12개 템플릿 "독자" 절 → `{{levelGuide}}` + "이 단계에서 수준에 맞게 쓰는 법" 절. `PromptTemplates`가 값이 없으면 기준표 주입(첫 렌더 때 읽음). `PromptTemplatesTest#AC1_*·AC2_*`, BE 전체 통과
- 흐름 senior 머리 줄이 "시니어"→"숙련 개발자"로 통일되어 `FlowGeneratorTest` 확인 문구만 바꿈
- 이번 세션 목표: AC1~AC5 (기준표 + 파일 두 필드 파싱·저장·응답)

## 바로 다음 할 일
1. AC3: `FileExplanation` record에 `whyThisWay`·`commonMisconception` 추가(3인자 생성자 유지), `FileExplainer.parse`에 선택 문자열 읽기(500·300자 자르기, 비문자열·빈 값 null). `FileExplainerTest#AC3_*` 먼저. `llm-schemas/file.json`·`prompts/file/*.md` 출력 형식·`llm-fixtures/file.json`도 함께 (LlmSchemasTest)
2. AC4: `V21__file_learning_fields.sql`, `AnalysisMapper.updateFileExplanation`(XML 250행)에 두 열, `VersionCompareMapper.xml` `copyExplanations` SET에 두 열, `AnalysisFile` 도메인 필드
3. AC5: `AnalysisFileResponse`에 두 필드 + `@Schema`, `AnalysisControllerTest#AC5_*`, openapi.json 재생성
4. 그 뒤 AC6 FE → AC7~AC12 퀴즈·`QUIZ_CHECK` → AC13·AC14 mock(fixture는 사람에게 `prompt-evaluator` DS-02-01 요청)

## 막힌 점 / 결정 필요
- 없음

## 주의
- fixture용 GMS 실호출은 사용자 승인(12-01)을 받았지만 실행은 `prompt-evaluator`로만, dev(DS-02-01)만. eval 금지
- 평가 러너 `LevelJudge` 입력은 바꾸지 않는다(기준선 비교용, AC11)
- 이번 주 A 항목 6개(F-27b·E-2·T-1·I-1b·I-2·K-2). 12/08 중간 점검
