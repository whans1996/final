# F-27b v2 프롬프트: 수준 기준표·학습 필드·퀴즈 정답 유일 점검·수준별 mock

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #311) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | F-27b (로드맵 트랙 1, 계획 12/02~12/04 → 실제 12/01, 12/01 B에 넘김 → EV-2 v2 평가) |
| 우선순위 | T1 (2차 백로그, 12/14 동결 대상) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | ⑬ AI 활용 (설명 품질·퀴즈 신뢰성) |
| 의존 spec | F-06 개요·파일 설명 (DONE), F-07 실행 흐름 (DONE), F-14 코드 퀴즈 (DONE), F-27 GMS 공급자 (DONE, 구조화 출력·사용량 기록), E-1 평가 러너·채점기 (DONE, EV-1 기준선), P-1b 증분 재분석 (DONE, 바뀌지 않은 파일 설명 복사), L-1a 퀴즈 재생성 (DONE) |
| 관련 이슈 | 없음 |
| 승인 | whans1996 2026-12-01 |

## 1. 목적

EV-1 기준선(11-27, `docs/산출물/08-외부API-생성형AI-활용.md` 3차 평가)에서 수준 구분(96~98%)과 근거 유효율은 v2 하한을 넘었지만, **퀴즈 정답 유일은 세 그룹 모두 하한 100%에 못 미쳤다(94.1~97.8%)**. 또 senior 설명이 "설계 의도·포기한 것·대안"보다 주의점 나열에 가깝고, 파일 설명에는 학습자가 면접에서 "왜?"에 답할 소재가 없다.

이 spec은 EV-2(12/12)가 평가할 **v2 프롬프트**를 만든다: ① 네 단계(개요·파일·흐름·퀴즈)가 같은 **수준 기준표**를 쓰고(기획서 6.1절), ② 파일 설명에 `whyThisWay`·`commonMisconception`을 더해 저장·표시하며, ③ 흔한 오해를 퀴즈 오답 보기 소재로 넘기고, ④ 퀴즈를 만든 뒤 **2차 점검 호출**로 정답이 하나로 정해지지 않는 문항을 뺀다. ⑤ mock fixture를 수준별 3세트로 나눠 로컬·스크린샷·E2E에서도 수준 차이가 보이게 한다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트는 모두 mock·스텁 LLM으로 돈다. 실제 GMS 호출은 fixture를 만들 때 사람이 요청한 `prompt-evaluator` 실행뿐이다 (6.5절).

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 수준 기준표 `prompts/_levels/{beginner,junior,senior}.md`가 있고 overview·file·flow·quiz 템플릿 12개가 `{{levelGuide}}` 자리를 가질 때 | `PromptTemplates.render(stage, level, values)`를 호출부가 `levelGuide` 값 없이 부르면 | 그 수준의 기준표 본문으로 채운다. 렌더 결과에 다른 두 수준의 기준표 문장은 없다. 기준표 파일이 없으면 기동 때가 아니라 첫 렌더 때 `IllegalStateException`(지금 템플릿 누락과 같은 동작). `{{levelGuide}}`가 없는 템플릿(concept·recommend·interview)은 지금과 같다 |
| AC2 | 수준 기준표 3개는 | 기획서 6.1절 기준을 담는다 | beginner = 비유 하나·처음 나오는 용어 괄호 풀이·문법은 꼭 필요한 것만, junior = 실제 클래스·메서드 이름과 호출 순서·"왜 이 순서인가", senior = **기본 동작 설명 생략**, 설계 의도("왜 이렇게 나눴고 무엇을 포기했나")·다른 선택지 하나 이상·**이 코드에서 근거(클래스·메서드)가 보이는 위험만**. 세 파일 모두 "코드로 확인되지 않는 것은 단정하지 않는다"를 담는다. 테스트는 각 기준표의 필수 문구(위 굵은 글씨 포함)를 확인한다 |
| AC3 | file 단계 출력에 `whyThisWay`·`commonMisconception`이 있을 때 (스키마 strict, 둘 다 `["string","null"]`) | `FileExplainer.parse`가 읽으면 | 앞뒤 공백을 지우고 `whyThisWay`는 500자, `commonMisconception`은 300자에서 자른다. 빈 문자열·null·키 없음은 null. 두 필드가 문자열이 아니면(숫자·배열) 그 필드만 null로 두고 항목은 살린다. `explanation`이 비면 지금처럼 항목을 버린다 |
| AC4 | 파일 설명 묶음이 성공하면 | `AnalysisService.saveFileExplanations`가 저장할 때 | `analysis_files.why_this_way`·`common_misconception`에 함께 저장한다 (V21). P-1b가 바뀌지 않은 파일의 설명을 기준 분석에서 복사할 때(`explanation_reused`) 두 열도 복사한다 |
| AC5 | 로그인한 사용자가 볼 수 있는 분석의 파일에 대해 | `GET /api/analyses/{id}/files/{fileId}`를 부르면 | 응답에 `whyThisWay`·`commonMisconception`(nullable)이 더해진다. V21 전에 만든 분석·설명 실패 파일은 둘 다 null. 목록 `GET /api/analyses/{id}/files`는 바뀌지 않는다. 권한·404 규칙은 지금과 같다 |
| AC6 | 파일 탭(`AnalysisFilesTab`)에서 파일을 열면 | 상세에 두 필드가 있으면 | 설명 아래에 "왜 이렇게 썼나요"·"흔한 오해" 소제목과 본문을 순서대로 보인다. 값이 null이면 그 칸(소제목 포함)을 숨기고, 둘 다 null이면 지금 화면과 같다. 라이트·다크 모두 읽힌다 |
| AC7 | 퀴즈를 만들 때 선별 파일 중 프롬프트 코드에 들어간 파일에 흔한 오해가 있으면 | `QuizPrompts.input`이 입력을 만들면 | quiz 템플릿의 `{{misconceptions}}`에 `- <경로>: <오해 한 줄>`을 코드에 넣은 순서로 최대 10줄 넣는다 (줄바꿈은 공백으로, 구분자 이스케이프). 코드 상한에 걸려 빠진 파일의 오해는 넣지 않는다. 하나도 없으면 `(없음)`. 개념 목록 상한·코드 상한 계산은 이 조각 길이를 빼고 한다 |
| AC8 | 퀴즈 응답이 형식 검사(F-14)를 통과하면 | `QuizGenerator.generate`가 이어서 | `QUIZ_CHECK` 단계를 **1회** 부른다. 입력은 문항 번호·질문·보기(MCQ·CODE_BLANK 4개, O/X 2개)·정답 위치와 퀴즈 생성에 넣은 것과 같은 코드다. 응답 `checks[]`에서 `verdict`가 `UNIQUE`가 아닌 문항(`AMBIGUOUS` 정답이 둘 이상 / `WRONG` 표시된 정답이 틀림)을 빼고, 남은 문항의 순서를 유지해 돌려준다. 범위 밖 번호의 판정은 무시한다. 판정이 없거나 둘 이상인 문항은 뺀다(fail-closed, #464 AC3, 12-12 개정. 전에는 유지·무시). 범위 안 판정이 하나도 없으면 형식 오류로 보고 AC9처럼 다시 묻고 또 그러면 문항을 유지한다. O/X 문항은 입력에 `유형: OX (보기 2개)` 줄을 붙이고 프롬프트가 O/X 판정 규칙을 따로 준다(#464 AC4) |
| AC9 | 점검 호출이 형식 오류를 두 번 내거나 LLM이 응답하지 못하면 (`LlmJsonCall` 1회 재시도 규칙) | `generate`는 | 점검 없이 생성한 문항을 그대로 돌려주고 경고 로그를 남긴다. 분석은 지금처럼 DONE이다 |
| AC10 | 점검이 문항을 뺀 결과가 | 0개이면 / 1개 이상이면 | 0개면 퀴즈 생성 실패와 같게 빈 목록(퀴즈 없음, L-1a 재생성 버튼이 보임). 1개 이상이면 `min-questions`(5)보다 적어도 그대로 저장한다 (`min-questions`는 생성 응답 형식 검사에만 쓴다) |
| AC11 | 분석 파이프라인, L-1a 재생성(`QuizRegenerationRunner`), 평가 러너(`EvalPipeline` quiz 단계)가 | 퀴즈를 만들면 | 모두 같은 `QuizGenerator.generate`를 거쳐 점검이 적용된다. 평가 보고서 quiz 결과에는 점검으로 뺀 문항 수(`checkRemoved`)와 점검 실패 여부(`checkFailed`)가 남는다. 파일 결과 행에는 `whyThisWay`·`commonMisconception`이 더해진다. 수준 구분 판정(`LevelJudge`) 입력은 기준선과 비교할 수 있게 지금처럼 `role`+`explanation`만 쓴다 |
| AC12 | 점검 호출은 | `llm_usage_logs`에 | `stage = 'quiz_check'`로 한 행 남는다(성공·실패 모두, F-27 규칙). `llm-schemas/quiz_check.json`이 없으면 기동 실패(지금 단계들과 같다) |
| AC13 | mock 프로필에서 | `MockLlmClient`가 응답을 고를 때 | `llm-fixtures/<stage>/<level>.json`이 있으면 그것을, 없으면 `llm-fixtures/<stage>.json`을 돌려준다. overview·file·flow·quiz는 수준별 3개를 두고 공통 파일은 지운다. `quiz_check`는 공통 fixture 하나로 프롬프트의 문항 번호마다 `UNIQUE`를 돌려준다(문항이 빠지지 않는다). 기존 이름 → id 바꾸기(concept·quiz·recommend)는 수준별 fixture에도 그대로 적용된다 |
| AC14 | 수준별 fixture 12개는 | 단계 스키마·파서로 읽으면 | 모두 스키마(`LlmSchemasTest`)와 앱 파서를 통과하고, 같은 단계의 세 수준 출력은 서로 다르다. 파일 fixture의 senior 항목에는 `whyThisWay`가 있고 beginner 항목 하나 이상은 비유를 담는다. mock으로 끝까지 돈 분석(`AnalysisPipeline` 통합 테스트)은 수준마다 퀴즈 문항 수·파일 설명 수가 fixture대로 저장된다 |

## 3. API 계약

> Swagger Tag: `분석` (기존 API에 필드 추가만). 구현 후 `docs/api/openapi.json`을 다시 만든다.

### `GET /api/analyses/{id}/files/{fileId}` (필드 추가)

- 권한: 로그인 필요, 내 분석 또는 공개·완료된 남의 분석 (지금과 같음)
- 응답 `200`

```json
{
  "id": 101,
  "path": "src/main/java/io/spring/api/ArticlesApi.java",
  "layer": "controller",
  "role": "글 목록 조회와 새 글 작성 API를 제공하는 REST 컨트롤러",
  "summary": "/articles로 오는 요청을 받아 쓰기는 ArticleCommandService에, 읽기는 ArticleQueryService에 맡깁니다.",
  "whyThisWay": "쓰기와 읽기를 서로 다른 서비스로 나눠 조회 쪽은 화면에 맞는 형태(즐겨찾기 여부 등)를 MyBatis로 바로 만들고, 쓰기 쪽은 도메인 규칙에 집중하게 했습니다. 대신 같은 글을 다루는 서비스가 두 개라 변경할 곳이 늘어납니다.",
  "commonMisconception": "@AuthenticationPrincipal이 붙은 매개변수가 항상 채워진다고 생각하기 쉽지만, 로그인하지 않은 요청이면 null이 들어옵니다.",
  "content": "package io.spring.api;\n"
}
```

- `whyThisWay`: 이 파일이 왜 이렇게 쓰였나 (수준별 난이도), 설명을 만들지 못했거나 V21 이전 분석이면 null
- `commonMisconception`: 이 파일을 읽을 때 흔한 오해 한 가지, 근거가 없으면 null
- 에러: 지금과 같음 (404 `ANALYSIS_001` 그 분석의 파일이 아님 등)

## 4. DB 변경

- Flyway: `V21__file_learning_fields.sql` (번호는 구현 직전 `node scripts/next-migration.mjs`로 다시 확인)

```sql
ALTER TABLE analysis_files
    ADD COLUMN why_this_way         TEXT NULL COMMENT '왜 이렇게 썼나 (F-27b, LLM)' AFTER summary,
    ADD COLUMN common_misconception TEXT NULL COMMENT '흔한 오해 (F-27b, LLM, 퀴즈 오답 보기 소재)' AFTER why_this_way;
```

- 사용 테이블: `analysis_files`(쓰기·읽기), `llm_usage_logs`(`stage` VARCHAR(20)에 `quiz_check` 추가, 열 변경 없음)
- `VersionCompareMapper.xml` 설명 복사 UPDATE(`SET f.role = b.role, f.summary = b.summary, ...`)에 두 열을 더한다
- 산출물: ERD(`docs/산출물/03-ERD.md`)·`Schema.sql` 생성본에 두 열 반영

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 분석 결과 SC-07 → 파일 탭 (`AnalysisFilesTab.vue`, A 영역) |
| 컴포넌트 | 파일 상세 영역의 `summary` 문단 아래에 `<section>` 2개 (소제목 `h4` "왜 이렇게 썼나요" / "흔한 오해", 본문 `whitespace-pre-line`). 디자인 토큰(Tailwind 테마 색)만 쓰고 새 색을 만들지 않는다 |
| store | 없음 (기존 `fetchAnalysisFile` 응답 사용) |
| API 함수 | `src/api/analyses.js` `fetchAnalysisFile()` JSDoc 반환 타입에 두 필드 추가 |
| 상태별 UI | null인 칸은 숨김 · 둘 다 null이면 지금과 같음 · 로딩·에러는 지금과 같음 |
| 화면 설계서 | `docs/산출물/06-화면설계서.md` SC-07 파일 탭 설명에 두 칸 추가, 스크린샷 갱신(데스크톱·모바일) |

## 6. LLM

### 6.1 수준 기준표 (단일 출처)

| 항목 | 내용 |
|---|---|
| 파일 | `backend/src/main/resources/prompts/_levels/{beginner,junior,senior}.md` |
| 적용 | overview·file·flow·quiz 템플릿의 "## 독자" 절을 `{{levelGuide}}`로 바꾸고, 단계별로 다른 지시(예: 개요 `summary` 마지막 문장, 흐름 단계 주의점, 퀴즈 문항 유형)는 템플릿에 남긴다 |
| 주입 | `PromptTemplates.render`가 템플릿에 `{{levelGuide}}`가 있고 `values`에 없으면 그 수준 기준표를 넣는다 (호출부 수정 없음) |

기준표 요지 (본문은 구현 때 쓰고 AC2 테스트가 필수 문구를 확인):

| 수준 | 독자 | 쓰는 것 | 쓰지 않는 것 |
|---|---|---|---|
| beginner | 코딩을 막 배우기 시작한 사람 | 일상 비유 하나로 전체 그림 먼저, 처음 나오는 용어 괄호 풀이 | 어노테이션·제네릭 같은 문법 나열 |
| junior | Spring·Vue 기초 문법을 아는 사람 | 실제 클래스·메서드 이름, 호출 순서(controller → service → mapper), **왜 이 순서·이 레이어인가** | 비유 위주 설명 |
| senior | Spring으로 서비스를 만들어 본 사람 | **설계 의도(왜 이렇게 나눴고 무엇을 포기했나), 다른 선택지 하나 이상, 이 코드에서 근거가 보이는 위험** | **기본 동작 설명(DI·어노테이션이 하는 일), 근거 없는 성능·보안 추측** |

### 6.2 파일 설명 (`file` 단계, 스키마 변경)

| 항목 | 내용 |
|---|---|
| 프롬프트 | `prompts/file/<level>.md`: 출력 형식에 두 필드 추가, 길이 `explanation` 1,200자(1,500 → 줄임, 두 필드 몫), `whyThisWay` 400자, `commonMisconception` 250자 이내 지시(파서 상한은 AC3의 500·300으로 여유). 근거가 없으면 null로 두라고 지시 |
| 수준별 난이도 | `whyThisWay`: beginner = 비유로 "왜 나눴나", junior = "왜 이 레이어·이 순서인가", senior = 설계 의도·포기한 것·대안. `commonMisconception`: 이 파일 코드에서 근거가 보이는 오해만 |
| 스키마 | `llm-schemas/file.json` 항목에 `"whyThisWay": {"type":["string","null"]}`, `"commonMisconception": {"type":["string","null"]}`, `required`에 추가 (strict) |

```json
{
  "files": [
    { "no": 1, "role": "한 줄 역할", "explanation": "파일 설명", "whyThisWay": "왜 이렇게 썼나 또는 null", "commonMisconception": "흔한 오해 또는 null" }
  ]
}
```

- 출력 길이: 묶음 6개 × 세 필드라 출력이 늘어난다. EV-1 high 그룹 파일 묶음 1건 스키마 실패(원인은 eval 데이터라 보지 않는다)가 길이 때문일 수 있으므로 `explanation`을 줄여 묶음 출력 총량을 지금과 비슷하게 둔다. 6.5절 dev 실행에서 묶음별 출력 토큰을 기록하고, 지금보다 30% 넘게 늘면 `batch-size`를 5로 낮춘다 (결정 필요가 아니라 구현 규칙)
- **적용 (12-01 dev 실행)**: 파일 묶음 출력 토큰 v1 3,146 → v2 6,435(약 +105%, 수준별 +67~165%)로 규칙에 걸려 `batch-size`를 5로 낮췄다 (결정로그 12-01). 보고서 `.harness/prompt-eval/20261201-183647-DS-02-01-all.json`(로컬)

### 6.3 퀴즈 (`quiz` 단계, 입력·규칙 변경)

| 항목 | 내용 |
|---|---|
| 프롬프트 | `prompts/quiz/<level>.md`에 `## 흔한 오해 (오답 보기 소재)` 절과 `{{misconceptions}}` 추가. "오답 보기 소재로 쓸 수 있다. 정답의 근거는 코드여야 한다" |
| 정답 유일 규칙 (세 수준 공통) | 오답 보기는 **코드 근거로 분명히 틀린** 문장으로 쓴다 · 정답과 동시에 맞을 수 있는 보기(정답의 일부·상위 개념·다르게 말한 같은 내용)를 쓰지 않는다 · "가장 알맞은 것"처럼 정도로 가르는 질문을 내지 않는다 · 출력 전에 보기 4개를 하나씩 코드와 대조해 맞는 보기가 정확히 하나인지 확인한다 |
| 스키마 | 변경 없음 |

### 6.4 퀴즈 2차 점검 (`quiz_check` 단계, 신규)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | `LlmStage.QUIZ_CHECK` (분석 파이프라인·L-1a 재생성·평가 러너의 퀴즈 생성 직후, 퀴즈 1세트당 1회) |
| 프롬프트 파일 | `prompts/quiz_check/common.md` (수준 무관 1개. `PromptTemplates`에 수준 없는 템플릿 경로 `prompts/<stage>/common.md`를 쓰는 `render(stage, values)` 추가. 사용 로그의 수준은 분석 수준) |
| 입력 | 문항 목록(`no`·질문·보기 1~4·표시된 정답 번호)과 퀴즈 생성에 넣은 코드 (`QuizPrompts.Input.files()` 그대로). 판정 기준: 코드만 보고 표시된 정답이 맞고 다른 세 보기가 모두 틀리면 `UNIQUE`, 맞는 보기가 둘 이상이면 `AMBIGUOUS`, 표시된 정답이 틀리면 `WRONG` |
| 모델 | GMS `stage-models`에 키가 없으면 기본 모델(`gpt-4.1-mini`). 단계별 모델 배정은 범위 밖(8절) |
| Mock fixture | `llm-fixtures/quiz_check.json` 공통 1개. `MockLlmClient`가 프롬프트의 문항 번호마다 `UNIQUE`로 채운다 (recommend의 id 채우기와 같은 방식) |
| 비용 | 퀴즈 1세트당 호출 +1 (입력은 퀴즈 생성과 거의 같은 코드 + 문항이라 입력 토큰도 퀴즈 생성과 비슷). F-28 한도(분석 5회 등)는 기능 단위로 세므로 영향 없음 |

```json
{
  "checks": [
    { "no": 1, "verdict": "UNIQUE", "reason": "ArticleCommandService.createArticle()만 저장을 맡으므로 2번만 맞습니다." },
    { "no": 2, "verdict": "AMBIGUOUS", "reason": "1번과 3번 모두 ArticlesApi에서 확인됩니다." }
  ]
}
```

스키마: `checks[]` 항목 `no`(integer)·`verdict`(enum `UNIQUE`·`AMBIGUOUS`·`WRONG`)·`reason`(string), strict. `reason`은 로그·평가 보고서에만 쓰고 저장하지 않는다.

### 6.5 수준별 mock fixture (DS-06)

| 항목 | 내용 |
|---|---|
| 대상 | overview·file·flow·quiz × beginner·junior·senior = 12개 (`llm-fixtures/<stage>/<level>.json`). concept·recommend·interview·seed_source는 공통 1개 그대로 |
| 만드는 법 | 사용자 결정(12-01): v2 프롬프트로 **dev 저장소 DS-02-01**(realworld)을 `prompt-evaluator`로 실제 실행(GMS, 약 12회. 개요·파일 1묶음·흐름 1개·퀴즈+점검 × 3수준)하고, 그 출력을 지금 fixture와 같은 파일 묶음·흐름·개념 이름에 맞게 다듬는다. **eval 분할은 쓰지 않는다** (CLAUDE.md 11번) |
| 일관성 | 수준이 달라도 단계 사이 연결(파일 `no` 개수, 흐름 경로·심볼, 퀴즈 `conceptName`)은 지금 fixture와 같은 대상을 가리킨다. 수준 차이는 문장에만 둔다 |
| 문서 | `data/datasets.json`·`docs/산출물/09-데이터셋.md` DS-06 설명을 "4단계 수준별 3세트 + 나머지 공통"으로 고친다 |

### 6.6 캐시·재사용

- 파일 설명 두 필드는 설명과 함께 저장되고 P-1b 증분 재분석의 설명 복사 대상이다 (AC4). 재생성 API는 없다.
- 점검 결과는 저장하지 않는다 (뺀 문항은 남기지 않음).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `PromptTemplatesTest#AC1_*` (렌더에 그 수준 기준표만, levelGuide 없는 템플릿 그대로, 기준표 누락 예외) | 단위 |
| AC2 | `PromptTemplatesTest#AC2_*` 또는 `LevelGuideTest` (필수 문구) | 단위 |
| AC3 | `FileExplainerTest#AC3_*` (자르기·빈 값·타입 틀림) | 단위 |
| AC4 | `AnalysisPipelineTest#AC4_*` 저장 + `IncrementalPipelineTest#AC4_*` 설명 복사 | Testcontainers 통합 |
| AC5 | `AnalysisControllerTest#AC5_*` + `docs/api/openapi.json` | MockMvc 통합 |
| AC6 | `frontend/src/components/analysis/__tests__/AnalysisFilesTab.spec.js` (두 칸 표시·숨김) + ui-verifier 데스크톱·모바일·다크 | Vitest + 화면 |
| AC7 | `QuizPromptsTest#AC7_*` (10줄 상한, 코드에서 빠진 파일 제외, 없음) | 단위 |
| AC8 | `QuizGeneratorTest#AC8_*` (스텁 LLM: AMBIGUOUS·WRONG 제거, 범위 밖 무시), `#이슈464_AC3_*`(판정 누락·중복 제거), `QuizCheckFormatTest#이슈464_AC4_*`(O/X 유형 줄) | 단위 |
| AC9 | `QuizGeneratorTest#AC9_*` (점검 형식 오류 2회·LLM 실패 → 원래 문항) | 단위 |
| AC10 | `QuizGeneratorTest#AC10_*` (전부 제거 → 빈 목록, 3개 남음 → 3개) | 단위 |
| AC11 | `QuizRegenerationRunnerTest` 점검 호출 확인, `EvalPipelineTest#AC11_*` (`checkRemoved`·`checkFailed`, 파일 행 새 필드, `LevelJudge` 입력 불변) | 단위·통합 |
| AC12 | `UsageLoggingLlmClientTest` 또는 파이프라인 통합 테스트에서 `quiz_check` 행, `LlmSchemasTest` 스키마 로드 | 통합 |
| AC13 | `MockLlmClientTest#AC13_*` (수준별 우선, 공통 대체, quiz_check 번호 채우기, concept·quiz 이름 → id) | 단위 |
| AC14 | `LlmSchemasTest` 수준별 순회, `AnalysisPipelineTest` 수준별 mock 끝까지 | 단위·통합 |

## 8. 범위 밖

- **설명-코드 일치 2차 점검 호출** (기획서 F-27b 행): EV-1 근거 유효율이 95~100%로 하한을 넘어 이번에는 퀴즈 점검만 한다. EV-2 결과에서 하한을 못 넘으면 그때 follow-up 이슈로 연다.
- **단계별 모델 배정** (기획서 F-27b 행 "eval로 결정"): 코드는 F-27 `stage-models` 설정으로 이미 된다. 어떤 모델을 쓸지는 EV-2 점수(12/13) 뒤 ST-1 시연 사전 분석 전에 설정만 바꾼다. 이번 PR은 모두 `gpt-4.1-mini`.
- 점검에서 뺀 문항을 고쳐 다시 만들기·모자란 문항 채우기 (빼기만 한다)
- concept·recommend·interview 단계의 수준 기준표 적용 (interview는 I-1b·I-2 때 기준표를 쓸지 정한다)
- 수준 구분 판정(`LevelJudge`)·D·E 기준표 변경 (E-2)
- "다음에 볼 파일" 필드 (LLM이 쓰지 않고 구조 그래프·readingOrder로 계산, 기획서 6.1절. 화면은 이번에 만들지 않는다)
- 기존 분석의 두 필드 채우기 (V21 이전 분석은 null 그대로)
- 실제 LLM 품질 측정 (EV-2, B)

## 9. 결정 필요

- 없음 (12-01 사용자 선택: 퀴즈는 프롬프트 보강 + 2차 점검 호출, 흔한 오해를 퀴즈 프롬프트에 전달, 수준별 mock은 DS-02-01 GMS 실호출 출력을 다듬어 만듦, 두 필드를 파일 탭에 표시)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/F-27b-level-rubric`
- [x] Flyway `V21__file_learning_fields.sql` (번호 재확인)
- [x] AC별 실패 테스트 작성 (red 확인) — AC1~AC14
- [x] BE 구현 (green): 기준표·`PromptTemplates`, file 스키마·파서·저장·복사, quiz 입력·규칙, `QUIZ_CHECK` 단계·스키마·프롬프트·`QuizGenerator`, `MockLlmClient` 수준별, 평가 러너
- [x] 수준별 fixture 12개 (사람 요청 `prompt-evaluator` DS-02-01 실행 → 다듬기, 12-01. 코드 사실은 DS-02-01 원본과 대조)
- [x] FE 구현 (green): `AnalysisFilesTab` 두 칸
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과 (12-01, 불일치 0)
- [x] ui-verifier 통과 (데스크톱·모바일·다크, 12-01 로컬 분석 28)
- [x] reviewer 지적 사항 반영 (6건 확인, 5건 수정 ace93a5, Codex COMPLETE ace93a5)
- [x] 산출물 반영 (ERD·Schema.sql V21, 화면 설계서 SC-07 두 칸·스크린샷, 09 데이터셋 DS-06, 08 AI 활용 1.2·1.3절 퀴즈 점검·수준 기준표·묶음 5)
- [x] PR CI 초록
- [x] 상태 DONE (PR #311)
