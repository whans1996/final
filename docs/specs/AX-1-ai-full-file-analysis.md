# AX-1 AI 전체 파일 분석 확장 (모든 파일 해설·층/모듈 지도·요청 경로·내 말로 설명·결과 화면 정리)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #539) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | AX-1 (트랙 `8 AI 확장`, 기획서 **F-34** AI 전체 파일 해설) |
| 우선순위 | 기능 동결(12/14) 예외 — 12-16 사용자 지시 ("비용·기간·동결은 무시", 결정로그 12-16) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프). 결과 화면·개념·Q&A 화면도 A가 처리하고, 공통 컴포넌트(F-29)를 바꾸면 PR에서 김준섭을 @멘션 |
| 관련 필수 요구사항 | ⑬ AI 활용 알고리즘 (⑦~⑨ 개념 카드 보강, ⑫ 학습 루프) |
| 의존 spec | F-06 개요·파일 설명, F-26a 인덱스·선별, F-21a 구조, WP-5 코드 지도, WP-6 수준 전환, WP-7b 내 말로 설명(카드), WP-11 코드 Q&A, P-1b 증분 재분석, O-1c OpenAI 공급자, NU-1 새 UI(NU-1e 분석 화면) |
| 관련 이슈 | 없음 (만들면서 생기는 후속은 `follow-up` + `area:analysis`) |
| 근거 자료 | `.harness/review/03-AI-전체파일-분석.md`(파이프라인·설계안 (c) 혼합), `02-UX-사용자관점.md` U1~U3·B3·C1·C2·A1, `04-앱-실측.md` 2번(모바일 탭 가림), `01-시안-구현-비교.md` 1번(V32-Explain) |
| 승인 | 김동환 2026-12-16 (결정 필요 5개 추천안대로) |

## 1. 목적

지금 분석은 인덱스(최대 2,000파일)를 모두 저장하고 구조 그래프도 전체로 그리지만, **LLM 설명은 중요도 상위 30개 파일에만** 붙는다. 코드 지도에서 나머지 파일은 이름만 있는 회색 점이고, 테스트·마이그레이션은 설명 대상이 아니며, 요청 흐름은 사용자가 고른 6개까지만 만든다. 그래서 페르소나 A는 "내 프로젝트 전체가 어떻게 생겼는지"를 근거를 들어 설명하지 못한다.

AX-1은 **구조는 코드로 확정하고 AI는 그 위에 설명만 붙이는** 혼합안((c), 근거 자료 03 2절)으로 저장소 **모든 코드 파일**을 해설한다. 지금 분석이 끝나면 결과 화면을 먼저 열고, 전체 파일 해설은 뒤에서 채워 지도에 차례로 나타난다. 그 위에서 ① 파일 요약 ② 모듈·층 요약 ③ 모든 API 요청 경로의 단계 문장 ④ 테스트·마이그레이션 설명 ⑤ 개념·퀴즈 보강·저장소 전체 임베딩 Q&A·변경 지도를 만들고, 파일 단위 **"내 말로 설명 쓰기"**로 사용자가 먼저 설명해 보고 줄 근거로 첨삭받게 한다. 분석 결과 화면은 머리를 한 줄로 줄이고 탭을 **이해 → 확인 → 묻기** 6개로 정리한다.

### 1.1 한 PR, 단계별 커밋 (사용자 결정 12-16)

PR 하나로 내고 커밋은 아래 단계로 나눈다. **각 단계는 설정 스위치(`analysis.full.*.enabled`)로 끌 수 있고, 어느 커밋에서 멈춰도 앞 단계까지는 동작한다** (밀리면 뒤 단계부터 끈다).

| 커밋 | 내용 | AC |
|---|---|---|
| C1 | ①② BE: 동의·스위치, 전체 실행 작업, 파일 요약(DIGEST)·지어내기 검사, 모듈·층 요약(MODULE), 캐시·속도·토큰 예산, `/map`·`/full-run` API | AC1~AC17 |
| C2 | 지도 화면: 층 → 모듈 → 파일 펼치기, 진행률, 추정 표시, 노드 패널 | AC18~AC21 |
| C3 | ③ 요청 경로(ROUTE)와 근거 줄 링크 | AC22~AC25 |
| C4 | ④ 테스트·마이그레이션 설명, ⑤ 개념·퀴즈 보강, 저장소 전체 임베딩 Q&A, 변경 지도 | AC26~AC33 |
| C5 | 파일 단위 내 말로 설명 쓰기 | AC34~AC39 |
| C6 | 분석 결과 화면 정리 (머리 한 줄·탭 6·다음 할 일 하나) | AC40~AC44 |
| 공통 | 평가 러너 항목, 문서·산출물 | AC45~AC46 |

### 1.2 반대 의견 (기록)

- **크기**: 이 spec은 PR 하나 기준(1~3일)보다 크다 (근거 자료 03 4절 추정 합계 BE L + FE L, 약 5~6일). 사용자가 기간·동결을 무시하라고 했으므로 그대로 쓰되, 위 1.1절처럼 **단계마다 스위치로 끌 수 있게** 해 일정이 모자라면 앞 단계만 배포할 수 있게 한다.
- **배포 시점**: O-1b 최종 배포(12/18~12/20)와 겹친다. 1.3절 3에서 정했다.
- **EV-3 채택 프롬프트**: 기존 `overview`·`file`·`concept`·`quiz`·`quiz_check`·`flow` 프롬프트 **본문은 고치지 않는다** (평가 결과 무효화 방지). AX-1은 새 단계(아래 6절)만 추가하고, 기존 단계는 입력 구성만 바꾸지 않는다. ⑤ 퀴즈 보강은 기존 `quiz`·`quiz_check` 프롬프트를 그대로 부르되 입력 파일만 보강 개념의 근거 파일로 준다.
- **시연 선택자**: 결과 화면 정리(C6)와 "먼저 써 보고 AI 설명 열기"(C5)는 `scripts/lib/demo/scenes.mjs`의 장면 2·3·4 선택자에 닿는다. 같은 PR에서 시연 스크립트를 고치고 `demo.mjs --ci` 6장면을 통과시킨다 (AC44).

### 1.3 확정된 결정 (12-16 사용자 "추천안대로 승인", 결정로그 12-16)

1. **상위 모델**: MODULE·ROUTE·CONCEPT_EXPAND는 `gpt-4.1`. 파일 요약(DIGEST)·파일 내 말로 설명은 `gpt-4.1-mini`. 모두 `stage-models` 설정값이라 나중에 바꿀 수 있다.
2. **하루 토큰 예산**: `llm.budget.daily-tokens` 기본 **20,000,000** (환경변수 `LLM_DAILY_TOKEN_LIMIT`). 근거 [추측]: 500파일 저장소 전체 실행 ≈ 입력 60만 + 출력 10만, 기존 분석 ≈ 15만 토큰. O-1b 사전 분석 실측 뒤 조정한다.
3. **배포 시점**: O-1b 최종 배포(12/18~12/20)의 사전 분석 **전에 머지**하는 것을 목표로 한다. **12/19 안에 머지하지 못하면** O-1b는 그대로 진행하고 AX-1은 **12/21 리허설 전 별도 배포**한다. 단계 스위치로 C1~C2만 먼저 넣을 수도 있다.
4. **기획서 매핑·산출물**: 기획서 기능 목록에 **F-34 AI 전체 파일 해설**(⑬) 행을 두고 F-06·F-21 행에 "AX-1에서 확장" 주를 단다. 같은 PR에서 `03-ERD`·`Schema.sql`, `07-API명세`(`export-api-doc.mjs`), `06-화면설계서`(분석 요청·결과·코드 지도·파일 탭 4화면, 스크린샷은 ST-1 재촬영 때), `08-외부API-생성형AI-활용`(새 단계·캐시·지어내기 검사·토큰 예산), `01-요구사항정의서` 한 행을 고친다.
5. **로드맵**: `AX-1 | A | 8 AI 확장 | 12/16 | 12/19 | NU-1h`. C6(결과 화면 정리)는 NU-2(모바일 탭 가림)가 머지된 뒤 `git merge origin/develop`으로 받고 시작한다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_모든_파일_해설을_켜면_분석_뒤_전체_실행을_시작한다()`. 모든 LLM은 mock 프로필로 시험한다.

### 2.1 동의·실행 (C1)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 로그인한 사용자가 분석 요청 화면에서 | "모든 파일 해설" 스위치를 건드리지 않고 동의 후 요청하면 | 요청 본문에 `fullAnalysis=true`가 가고 `analyses.full_analysis=1`로 저장된다. 화면에는 한 줄 도식 `내 코드 → 비밀·설정값 제거 → OpenAI → 설명`(12-18 #544에서 선별 파일은 비밀 가림만 한다는 실제 범위에 맞춰 `내 코드 → 비밀로 보이는 값 가림 → OpenAI → 설명`으로 고침)과 스위치(기본 켜짐)가 보이고, 기존 긴 안내 문단은 "자세히" 접힘 안으로 들어간다. `input[name=consent]`는 그대로다 |
| AC2 | 사용자가 스위치를 끄고 요청하면 | 분석이 DONE이 되어도 | 전체 실행을 시작하지 않는다 (`full_analysis=0`, 지금처럼 선별 30개만 LLM에 보낸다). `GET /full-run`은 `status=OFF`다. 필드를 빼고 보낸 예전 클라이언트도 `true`로 본다 |
| AC3 | `full_analysis=1`인 분석이 | DONE이 되면 (`AnalysisCompletedEvent`) | 결과 화면·`/status`는 기존 시간 그대로 DONE을 보이고, 뒤에서 전체 실행 작업이 `PENDING → RUNNING`으로 시작한다. 분석 DONE을 늦추지 않는다 (파이프라인 안 단계가 아니다) |
| AC4 | 전체 실행이 진행 중일 때 | `GET /api/analyses/{id}/full-run`을 부르면 | `status`, 현재 `phase`(DIGEST → MODULE → ROUTE → EXPAND → EMBED), 단계별 `done/total`, 사용 토큰을 받는다. 분석을 볼 수 있는 사람이면 누구나 보지만, 주인이 아니면 토큰 수는 `null`이다 |
| AC5 | 묶음 하나의 LLM 호출이 형식 오류·실패로 끝나면 | 작업이 계속될 때 | 그 묶음 파일만 요약 없이 두고(`failed_units` 증가) 다음 묶음을 계속한다. 끝나면 `DONE`(실패 0) 또는 `PARTIAL`(일부 실패)이다. 주인은 `POST /full-run`으로 빠진 것만 다시 채운다 |
| AC6 | 작업이 `jobs.stuck.full-run`(기본 60분)보다 오래 갱신되지 않으면 | watchdog이 돌 때 | `FAILED`(`error_code=STUCK`)로 바꾸고, 이미 저장한 요약은 남긴다 (`StuckJobWatchdog` 종류 추가) |
| AC7 | 비밀 마스킹 | 전체 실행이 어떤 파일을 LLM에 보낼 때 | 모든 파일에 `SecretRedactor`를 적용하고, 설정 파일(`yml`·`yaml`·`properties`·`*.config.*`·`application*.json`)은 **키는 남기고 값을 `«값 제거»`로 바꾼** 본문만 보낸다. 테스트 fixture의 `password: abc123`·`jwt.secret=...`가 프롬프트에 나타나지 않는다. YAML은 허용 목록으로 본다(Codex 리뷰 12-18): 키 줄은 키 이름(일반·따옴표 키)만, 목록 값은 `-`만 남기고 값에 이어지는 줄(여러 줄 값·따옴표 이어쓰기·흐름 모음)과 알아보지 못한 줄은 빈 줄로 둔다(줄 수 유지) JSON·JS 설정도 허용 목록이다(Codex 리뷰 12-18): 키(JSON 키, JS 객체 키 문자열)와 JS 모듈 이름(import·require)·주석만 두고 문자열·숫자·true/false/null(배열 원소 포함)은 모두 지운다. |

### 2.2 파일 요약 ①·지어내기 검사 (C1)

| ID | Given | When | Then |
|---|---|---|---|
| AC8 | 인덱스에 코드 파일 N개(test·migration 포함, doc 제외)가 있을 때 | DIGEST 단계가 끝나면 | 모든 코드 파일에 `role`(한 줄, 60자 이내)·`summary`(2~3문장)·`tags`(정해진 목록에서 1~3개)·`symbols`(요약에 쓴 클래스·메서드 이름)·`evidence`(줄 범위 0~3개)가 생긴다. 묶음 크기는 `analysis.full.digest.batch-size`(기본 10) |
| AC9 | 6,000자(`max-file-chars`)를 넘는 파일은 | 입력을 만들 때 | 앞부분 + `FileSymbols`의 메서드 목록(이름·줄 범위)으로 줄여 보내고, 잘린 사실을 입력에 적는다 |
| AC10 | 요약의 `symbols`나 본문의 백틱 이름(`` `TodoService` ``, `` `create()` ``)이 | 그 파일 본문(키 가린 원문)과 인덱스 심볼 목록에 없으면 | 그 파일만 단독으로 **한 번** 다시 생성한다. 다시 해도 없는 이름이 있으면 그 요약을 `grounded=false`로 저장하고 화면에 "추정" 배지를 단다. 없는 이름은 `symbols`에서 뺀다 |
| AC11 | `evidence` 줄 범위가 | 파일 줄 수를 넘거나 그 범위에 언급 심볼이 없으면 | 그 근거는 버린다 (화면에는 실존하는 근거 줄 링크만 단다) |
| AC12 | 태그가 | 정해진 목록(`digest-tags.json`) 밖이면 | 버리고, 남는 태그가 없으면 `[]`다 |

### 2.3 모듈·층 요약 ② (C1)

| ID | Given | When | Then |
|---|---|---|---|
| AC13 | DIGEST가 끝난 분석에서 | MODULE 단계가 돌면 | 모듈은 **코드가 정한다**: 파일의 층 묶음(5절 표) 안에서 폴더 경로로 묶고, 파일 2개 미만 폴더는 부모 폴더로 합친다 (LLM이 묶음을 바꾸지 않는다). 모듈마다 LLM이 `name`(15자 이내)·`summary`(한 줄)를 하위 파일 요약만 보고 쓴다. 층 묶음마다 `summary`(2문장)를 모듈 요약을 보고 쓴다 층 요약은 층의 모든 모듈을 본 응답에서만 받는다(Codex 리뷰 12-18): 모든 모듈을 한 번에 보낸 호출이면 그 응답, 캐시된 모듈이 있거나 여러 덩어리로 나눴으면 모듈 요약을 모두 모은 뒤 모듈 이름·요약으로 한 번 더 부른다. MODULE 진행의 `total`은 모듈 수 + 층 수이고 층 요약을 받지 못해도 `failed`에 세어 실행이 PARTIAL로 남는다(다시 채우기로 복구). 하위 파일 요약이 빠진 채 쓴 모듈·층 요약은 캐시 키 없이 저장해 다음 분석이 재사용하지 않는다(Codex 리뷰 12-18). |
| AC14 | 모듈 이름·요약에 | 하위 파일에 없는 클래스 이름이 나오면 | AC10과 같이 한 번 다시 쓰고, 그래도 틀리면 `grounded=false`("추정")다 |

### 2.4 캐시·속도·예산 (C1)

| ID | Given | When | Then |
|---|---|---|---|
| AC15 | 같은 `(content_hash, prompt_version, model)` 요약이 `file_digests`에 있으면 | 어느 분석이든 DIGEST가 돌 때 | LLM을 부르지 않고 재사용한다 (같은 저장소 재분석에서 바뀌지 않은 파일은 호출 0회). 모듈 요약은 `(하위 파일 (path, content_hash) 정렬 해시, prompt_version, model)` 키로 재사용한다 |
| AC16 | 공급자가 429(또는 `Retry-After`)를 돌려주면 | 작업이 그 묶음을 보낼 때 | `Retry-After`가 있으면 그만큼, 없으면 지수 백오프(2·4·8·16·32초, 상한 `max-retries` 5)로 다시 보내고, 동시 호출 수(`concurrency`, 기본 4)와 분당 토큰(`tokens-per-minute`)을 넘지 않게 보낸다. 5번 다 실패하면 그 묶음만 AC5처럼 처리한다 |
| AC17 | 오늘(Asia/Seoul) 유료 공급자 토큰 합(`llm_usage_logs.input_tokens + output_tokens`)이 `llm.budget.daily-tokens`에 이르면 | 새 LLM 호출을 하려 할 때 | 호출하지 않는다. 진행 중 전체 실행은 `PARTIAL`(`error_code=LLM_BUDGET`)로 멈추고 이미 만든 것은 남긴다. AI 요청 접수는 지금처럼 503 `LLM_001`이다. **`llm.budget.daily-calls`는 없앤다** (설정 키가 남아 있으면 기동 때 경고만). 사람당 하루 분석 5회(`ANALYSIS_429`)는 그대로이고, 전체 실행은 분석 1회에 포함되어 따로 세지 않는다 토큰 수를 돌려주지 않는 Gemini 일괄 임베딩은 두 글자에 1토큰으로 보수적으로 추정해 `input_tokens`에 남긴다(저장소 전체 임베딩도 예산에 든다, Codex 리뷰 12-18) 예산 소진은 어느 단계(DIGEST·MODULE·ROUTE·EXPAND·EMBED)에서 나도 `PARTIAL`·`LLM_BUDGET`이고, 모듈·경로 단계는 그때까지 만든 요약·문장을 저장한다(Codex 리뷰 12-18). |

### 2.5 지도 화면 (C2)

| ID | Given | When | Then |
|---|---|---|---|
| AC18 | 결과 화면 코드 지도 탭을 열면 | 처음 그릴 때 | **층 상자**(5절 층 묶음)와 그 안의 **모듈 상자**, 각 상자의 AI 한 줄 요약만 보인다. 층을 누르면 모듈이, 모듈을 누르면 파일 노드가 펼쳐진다 (지금 정적 간선은 펼친 파일 사이에만 그린다). 키보드(Enter·Space)로도 펼친다 |
| AC19 | 전체 실행이 RUNNING이면 | 지도 탭에서 | 상단에 "파일 212개 중 148개 해설" 진행 줄이 보이고 3초마다 `/full-run`을 폴링한다. 새로 채워진 모듈·파일 요약은 다시 불러온 `/map`으로 그 자리에 나타난다 (화면을 새로 고치지 않는다). DONE이면 폴링을 멈춘다 |
| AC20 | 파일 노드를 누르면 | 패널이 열릴 때 | 역할·요약·태그·근거 줄 링크(실존 근거만, 누르면 파일 탭 `?tab=files&file=..&lines=a-b`)가 보인다. 선별 밖 파일이면 "간단 해설" 배지, `grounded=false`면 "추정" 배지와 "코드에서 이름을 확인하지 못한 부분이 있어요" 안내가 붙는다 |
| AC21 | 주인이 아닌 사람이 공개 분석을 보면 | `/map`을 부를 때 | 선별 파일과 그 파일이 속한 모듈·층만 받는다 (`scope=all`·Q&A와 같은 규칙, `StructureService.java:78`). 모듈 요약은 보이지만 선별 밖 파일 요약은 없다 |

### 2.6 요청 경로 ③ (C3)

| ID | Given | When | Then |
|---|---|---|---|
| AC22 | `ApiDetector`가 찾은 엔드포인트마다 | ROUTE 단계가 돌면 | **코드가** 정적 경로를 만든다: FE 호출 파일(HttpLinker) → 컨트롤러 메서드 → 서비스 → 매퍼(인터페이스 ↔ XML) 순서의 단계와 각 단계의 파일·메서드 줄 범위. 간선이 끊기면 거기서 멈춘다 (단계를 지어내지 않는다) |
| AC23 | 정적 경로가 2단계 이상이면 | LLM(상위 모델)이 | 경로 5개씩 묶어 단계마다 한 문장("`TodoController.create()`가 요청 본문을 검증하고 서비스로 넘깁니다")을 쓴다. 문장 속 이름은 AC10 검사를 하고 틀리면 그 경로만 한 번 다시, 그래도 틀리면 그 단계 `grounded=false` |
| AC24 | 실행 흐름 탭에서 | "모든 요청 경로" 목록을 열면 | 엔드포인트별로 단계 문장과 근거 줄 링크(실존하는 것만)를 본다. 기존 "실행 흐름 만들기"(F-21, 분석당 6개·LLM 흐름)는 그대로 두고, 목록 항목에서 "자세한 흐름 만들기"로 이어진다. `GET /api/analyses/{id}/routes` |
| AC25 | 엔드포인트가 0개인 저장소(FE만, 라이브러리)면 | ROUTE 단계가 | 건너뛰고(`total=0`) 다음 단계로 간다. 화면은 "찾은 API 요청이 없어요"다 |

### 2.7 테스트·마이그레이션 ④, 개념·퀴즈 보강·임베딩 Q&A·변경 지도 ⑤ (C4)

| ID | Given | When | Then |
|---|---|---|---|
| AC26 | test 층 파일이면 | DIGEST가 | `kind=TEST`로 요약하고 `verifies`(무엇을 검증하나, 한 줄)와 `targets`(검증 대상 파일 경로, 인덱스에 실존하는 것만)를 더 채운다. 지도에서 대상 파일 패널에 "이 파일을 확인하는 테스트 N개"가 보인다 |
| AC27 | migration 층 파일이면 | DIGEST가 | `kind=MIGRATION`으로 요약하고 `schemaChange`(만들거나 바꾼 테이블·열 목록, SQL 본문에 실존하는 이름만)를 채운다. 지도 데이터 층 패널에서 버전 순서로 본다 |
| AC28 | DIGEST·MODULE이 끝난 주인 분석에서 | EXPAND 단계(개념 보강)가 돌면 | LLM(`concept_expand`)이 모듈 요약·파일 요약·기존 개념 목록을 보고 **선별 밖 파일에서만 쓰인 개념**을 최대 `max-concepts`(기본 8)개 제안한다. 제안마다 근거 `파일:줄`이 실존하고 그 줄에 근거 심볼이 있어야 저장한다(없으면 버림). 기존 개념 매칭은 지금 `ConceptExtractor` 규칙(이름·별칭)을 쓰고, 분석-개념 연결에 `origin=EXPANDED`로 남긴다 |
| AC29 | 보강 개념이 1개 이상이면 | 이어서 | 기존 `quiz`·`quiz_check` 단계로 보강 개념 문항을 개념당 최대 2개 만들어 그 분석 퀴즈에 덧붙인다(`quiz_questions.origin=EXPANDED`, 근거 `{path, quote}` 저장). 기존 문항·풀이 기록은 바뀌지 않는다. 퀴즈 탭은 "전체 파일에서 더 찾은 문항" 묶음으로 보인다. 문항 생성 호출이 실패(LLM 실패·형식 오류 2회)하면 EXPAND가 PARTIAL이고, 다음 실행(다시 채우기)은 새 보강 개념이 없어도 보강 문항이 0개인 보강 연결(숨긴 카드·숨긴 연결 제외)의 문항을 다시 만든다. 검수에서 모두 빠진 것은 실패가 아니다 (#540) |
| AC30 | EMBED 단계가 | 주인 분석에서 돌면 | 인덱스 전체 코드 조각(60줄)과 파일 요약 문장을 **미리** 임베딩한다 (`code_chunk_embeddings(chunk_hash, model)` 재사용, 있는 것은 다시 부르지 않음). mock·키 없음이면 해시 기반 결정적 가짜 임베딩(테스트)·건너뛰기(운영)다 |
| AC31 | EMBED가 DONE인 분석에서 묻기 탭 질문이 들어오면 | 후보를 고를 때 | 키워드 BM25 후보 + **전체 조각 벡터 검색** 상위 후보를 합쳐 재정렬하고, 파일 요약 문장이 걸린 파일의 조각을 후보에 더한다. 응답 형식·출처(`파일:줄`)·한도(`qa` 20회)는 그대로다. EMBED 전이면 지금 방식이다 |
| AC32 | 기준 분석이 있는 재분석(P-1b `baseVersionNumber` 또는 `canCompare`)이면 | 지도 탭에서 "바뀐 파일만" 필터를 켜면 | 추가·변경 파일과 그 모듈·층이 강조되고, 변경 파일 패널에 "이전 요약 → 지금 요약"이 보인다 (이전 요약은 기준 분석의 `content_hash`로 캐시에서 찾는다, 새 LLM 호출 없음). 바뀐 파일만 DIGEST를 부르고 나머지는 AC15로 재사용한다 |
| AC33 | 삭제된 파일은 | 변경 지도에서 | 기준 분석 쪽 모듈 아래 "지워진 파일" 목록으로 보인다. 지금 "바뀐 부분" 탭의 줄 비교(`/changes/diff`)는 파일 패널의 "줄 비교 보기"로 그대로 이어진다 |

### 2.8 파일 단위 내 말로 설명 쓰기 (C5)

| ID | Given | When | Then |
|---|---|---|---|
| AC34 | 주인이 파일 탭에서 선별 파일을 열면 | 처음 볼 때 | "먼저 내 말로 설명해 보기" 칸이 위에 있고 AI 설명은 접혀 있다("AI 설명 열기"). 한 번 열면 그 분석·파일은 다음에도 열린 채다(브라우저 저장). 저장소 읽기·쓰기가 막혀도(사생활 모드·용량 초과) 이번 화면에서는 열리고 첨삭 뒤 자동 펼침도 된다 (#540). 선별 밖 파일은 간단 해설 아래에 같은 칸이 있다. 주인이 아니면 칸이 없고 AI 설명이 바로 보인다 선별 밖 파일의 간단 해설은 전체 실행 요약(`GET /files/{fileId}/digest`)을 "간단 해설" 배지와 함께 보인다(Codex 리뷰 12-18). |
| AC35 | 30~1,000자 글과 근거 줄 칩(코드 줄을 칠해 "근거로 넣기", 0~5개)을 넣고 | `POST /api/analyses/{id}/files/{fileId}/self-explanations`를 보내면 | 202와 `PENDING` id를 받고, 비동기로 첨삭한다. 결과 항목마다 `verdict`(`CORRECT` 맞음·`PARTIAL` 부분·`MISSING` 빠짐·`WRONG` 틀린 말), 한 문장, 근거 줄 범위가 온다. 근거 줄은 파일 안에 실존하는 범위만 남긴다 |
| AC36 | 첨삭 결과가 오면 | 화면에서 | 내 글의 해당 구절에 빨간 펜(`RedPen`) 표시, 근거 줄 링크(`EvidenceLink`), "짚은 것 n · 빠진 것 n · 틀린 말 n" 줄이 보인다. 그 뒤 AI 설명이 저절로 펼쳐진다 |
| AC37 | 글이 30자 미만·1,000자 초과, 근거 칩 6개 이상, 파일 줄 수를 넘는 칩이면 | 요청할 때 | 400 `COMMON_400`(필드 오류)이다 |
| AC38 | 비회원이면 / 다른 회원의 분석(공개·팀 공유여도)이면 / 분석이 DONE이 아니면 | 요청할 때 | 401 `AUTH_401` / 404 `ANALYSIS_404`(기존 주인 전용 요청과 같은 규칙) / 409 `ANALYSIS_033`이다 |
| AC39 | 오늘 내 말로 설명하기 요청이 카드·파일 합해 `ai-limits.self-explanation`(20)에 이르면 | 다시 요청할 때 | 429와 기존 카드 단위와 같은 코드다 (FAILED 제외·지운 것 포함, WP-7b와 같은 세기). `GET .../self-explanations`는 최근 5개, `DELETE /api/self-explanations/{id}`는 카드 단위와 같다 |

### 2.9 분석 결과 화면 정리 (C6)

| ID | Given | When | Then |
|---|---|---|---|
| AC40 | DONE 분석 결과 화면을 열면 | 머리에 | 한 줄 바 `분석 완료 · 주니어 ▾ · 다음: 확인 퀴즈 풀기 →`가 보인다. 수준 3칸·남은 횟수 안내·"어떻게 골랐나요?"는 ▾를 눌러야 펼쳐지고, "관리·공유"는 제목 옆 ⋯ 메뉴로 간다. 펼친 안의 `button[data-level]`·`[aria-pressed]`·`[data-mark=just-made]`·`[data-state=level-pending]`, 바의 `[data-status=badge]`는 지금 속성을 유지한다 |
| AC41 | 탭 줄은 | 주인이 볼 때 | **6개**다: 이해(코드 지도·파일·실행 흐름) → 확인(개념·퀴즈) → 묻기. 세 묶음 사이에 얇은 길 선과 묶음 이름이 보인다. 개요 내용은 코드 지도 탭 맨 위 "프로젝트 한눈에" 접힘 카드로 옮긴다. 비주인·비회원은 지금처럼 퀴즈·묻기가 빠진다 |
| AC42 | 예전 주소로 들어오면 | `?tab=overview` / `?tab=changes&base=..` / `?tab=interview` | 각각 코드 지도(한눈에 카드 펼침) / 코드 지도 "바뀐 파일만" 필터 켬(기준 유지) / 프로젝트 면접 화면(`/projects/:id/interview`)으로 바꿔 보낸다. `?tab=structure|files|flows|concepts|quiz|qa|map`은 그대로다 |
| AC43 | "다음 할 일"은 | 1280·390 모두에서 | 화면에 **한 곳**(머리 바)만 있다 (오른쪽 카드·탭 줄 알약 중복 제거, 근거 02 U3) |
| AC44 | 위 변경 뒤 | `node scripts/demo.mjs --ci`를 돌리면 | 6장면이 모두 통과한다 (장면 3에 ▾ 펼치기·"AI 설명 열기" 단계를 더한 스크립트로). 모바일 탭 가림(04 2번)은 NU-2가 먼저 고친 것을 받아(`git merge origin/develop`) 깨뜨리지 않는다 |

### 2.10 평가·문서 (공통)

| ID | Given | When | Then |
|---|---|---|---|
| AC45 | `PromptEvalRunner`에 | `digest`·`module`·`route`·`concept_expand`·`file_self_explain` 단계를 더하면 | 코드로 재는 항목이 보고서에 나온다: 이름 실존률(요약 속 이름 중 실존 비율), 근거 줄 유효율, 층 분류 일치율(요약의 `layerGuess` vs `FileSelector.layer`), 태그 목록 준수율, 스키마 적합률, 추정 비율, 파일당 토큰. CI는 mock으로만 러너가 끝까지 도는지 본다. 실제 호출 평가는 사람이 요청할 때 `prompt-evaluator`(dev split)로 한다 |
| AC46 | 새 프롬프트·few-shot·mock fixture·태그 목록은 | 만들 때 | dev 데이터(DS-02-01)와 저장소 자신만 쓴다. eval(DS-02-05~10, DS-03·04)은 쓰지 않는다 (`data/datasets.json` `split` 확인, CLAUDE.md 11번). 테스트가 fixture 출처 주석을 검사한다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. Swagger Tag: `분석`(전체 실행·지도·경로·파일 단위 내 말로 설명. 구현 대조 12-18: 파일 단위는 분석 하위 경로라 `분석` 태그로 두었다). 새 에러 코드는 `ANALYSIS_033`(분석이 끝나야 함)·`ANALYSIS_034`(전체 실행이 이미 진행 중)이다.

### `POST /api/analyses` (기존, 필드 추가)

- 지금 요청처럼 multipart 한 형식(ZIP 파일 또는 `url` 파트)에 `fullAnalysis` 파트(`"true"`·`"false"`, 선택, 기본 `true`)를 더한다 (구현 대조 12-18: 요청 API가 처음부터 multipart 하나라 JSON 형식은 없다).

```json
{ "sourceUrl": "https://github.com/example/todo-app", "level": "JUNIOR", "consent": true, "fullAnalysis": true }
```

### `GET /api/analyses/{id}/full-run`

- 권한: 분석을 볼 수 있는 사람 (공개·비밀 링크·주인). `tokensUsed`는 주인에게만.
- 응답 `200`

```json
{
  "status": "RUNNING",
  "phase": "DIGEST",
  "phases": [
    { "phase": "DIGEST", "status": "RUNNING", "done": 148, "total": 212, "failed": 0 },
    { "phase": "MODULE", "status": "PENDING", "done": 0, "total": 0, "failed": 0 },
    { "phase": "ROUTE", "status": "PENDING", "done": 0, "total": 0, "failed": 0 },
    { "phase": "EXPAND", "status": "PENDING", "done": 0, "total": 0, "failed": 0 },
    { "phase": "EMBED", "status": "PENDING", "done": 0, "total": 0, "failed": 0 }
  ],
  "tokensUsed": 183420,
  "errorCode": null,
  "startedAt": "2026-12-17T10:02:11",
  "updatedAt": "2026-12-17T10:04:40"
}
```

- `status`: `OFF | PENDING | RUNNING | DONE | PARTIAL | FAILED`

| 상태 | 코드 | 언제 |
|---|---|---|
| 404 | ANALYSIS_404 | 없거나 볼 수 없음 |

### `POST /api/analyses/{id}/full-run`

- 권한: 주인. 끈 분석을 켜거나(`OFF`), `PARTIAL`·`FAILED`에서 빠진 단위만 다시 채운다.
- 응답 `202` — `GET /full-run`과 같은 본문 (`status=PENDING`)

| 상태 | 코드 | 언제 |
|---|---|---|
| 404 | ANALYSIS_404 | 없거나 다른 회원의 분석 (공개여도, 기존 주인 전용 요청과 같은 규칙) |
| 409 | ANALYSIS_033 | 분석이 DONE이 아님 |
| 409 | ANALYSIS_034 | 이미 PENDING·RUNNING |
| 503 | LLM_001 | 비상 스위치·하루 토큰 예산 소진 |

### `GET /api/analyses/{id}/map`

- 권한: 분석을 볼 수 있는 사람. 주인이 아니면 AC21 규칙. `?changed=true`면 변경 파일과 그 조상만 (`change` 필드는 언제나 온다). 화면은 전체를 한 번 받고 "바뀐 파일만"을 화면에서 거른다(켜고 끌 때 다시 부르지 않게, 구현 대조 12-18). 기준 분석(`base`)이 없으면 거르지 않는다.
- 12-23 자체 점검: 다시 채우기는 끝난 실행이면 `ANALYSIS_039`(409), 한 분석에서 10번을 넘으면 `ANALYSIS_040`(429). 유료 파일 해설 상한은 실행이 아니라 **분석당**으로 센다. 다시 채우기가 못 만든 층은 이전 요약을 그대로 둔다
- `?base={분석 ID}`(선택, Codex 리뷰 12-18): 예전 `?tab=changes&base=` 주소의 기준을 유지한다(AC42). 주인이고 같은 회원·같은 프로젝트의 다른 미삭제 DONE 분석일 때만 그 분석과 비교하고, 아니면 기본 기준(저장한 기준 → 가장 최근 이전 분석)을 쓴다. 화면의 줄 비교도 응답 `base`를 쓰므로 같은 기준이다.
- 응답 `200`

```json
{
  "fullRunStatus": "RUNNING",
  "base": { "analysisId": 41, "versionNumber": 2 },
  "layers": [
    {
      "group": "API",
      "label": "API 입구",
      "summary": "할 일·회원 요청을 받는 컨트롤러 4개가 있습니다. 모두 JSON을 주고받습니다.",
      "grounded": true,
      "fileCount": 4,
      "modules": [
        {
          "key": "backend/src/main/java/com/example/todo/web",
          "name": "할 일 API",
          "summary": "할 일 목록·생성·완료 요청을 받아 TodoService로 넘깁니다",
          "grounded": true,
          "fileCount": 2,
          "changed": "MODIFIED",
          "files": [
            {
              "fileId": 101,
              "path": "backend/src/main/java/com/example/todo/web/TodoController.java",
              "name": "TodoController.java",
              "layer": "controller",
              "kind": "CODE",
              "selected": true,
              "role": "할 일 API 요청을 받아 서비스로 넘깁니다",
              "summarySource": "EXPLANATION",
              "tags": ["API", "검증"],
              "grounded": true,
              "change": "MODIFIED"
            }
          ]
        }
      ]
    }
  ],
  "deletedFiles": [ { "path": "backend/src/main/java/com/example/todo/web/LegacyController.java", "moduleKey": "backend/src/main/java/com/example/todo/web" } ]
}
```

- 층 묶음 `group`: `SCREEN`(vue·js) · `API`(controller) · `SERVICE`(service) · `DATA`(mapper·domain·migration) · `CONFIG`(config) · `TEST`(test) · `OTHER`(other). doc은 지도에 없다.
- `summarySource`: `EXPLANATION`(선별 파일 F-06 설명) · `DIGEST`(간단 해설) · `null`(아직 없음). `change`: `ADDED | MODIFIED | null`.

### `GET /api/analyses/{id}/files/{fileId}/digest`

- 권한: 주인, 또는 선별 파일이면 분석을 볼 수 있는 사람.
- 응답 `200`

```json
{
  "fileId": 203,
  "kind": "TEST",
  "role": "할 일 서비스의 생성·완료 규칙을 확인하는 테스트",
  "summary": "TodoServiceTest는 제목이 비면 예외가 나는지와 complete()가 완료 시각을 남기는지 확인합니다.",
  "tags": ["테스트", "비즈니스 로직"],
  "symbols": ["TodoServiceTest", "create", "complete"],
  "evidence": [ { "startLine": 18, "endLine": 31, "symbol": "complete" } ],
  "grounded": true,
  "verifies": "할 일 생성 검증과 완료 처리",
  "targets": ["backend/src/main/java/com/example/todo/service/TodoService.java"],
  "schemaChange": null,
  "testedBy": [],
  "previous": { "summary": "TodoServiceTest는 생성 검증만 확인합니다.", "analysisId": 41 }
}
```

| 상태 | 코드 | 언제 |
|---|---|---|
| 404 | ANALYSIS_001 | 파일 없음·아직 요약 없음 (`summarySource=null`) |

### `GET /api/analyses/{id}/routes`

- 권한: 분석을 볼 수 있는 사람 (비주인은 단계 파일이 모두 선별 파일인 경로만).
- 응답 `200`

```json
{
  "status": "DONE",
  "routes": [
    {
      "method": "POST",
      "path": "/api/todos",
      "grounded": true,
      "steps": [
        { "order": 1, "layer": "vue", "fileId": 310, "path": "frontend/src/views/TodoView.vue", "symbol": "addTodo", "startLine": 42, "endLine": 55, "sentence": "`addTodo()`가 입력한 제목을 POST /api/todos로 보냅니다.", "grounded": true },
        { "order": 2, "layer": "controller", "fileId": 101, "path": "backend/src/main/java/com/example/todo/web/TodoController.java", "symbol": "create", "startLine": 30, "endLine": 38, "sentence": "`TodoController.create()`가 본문을 @Valid로 검증하고 서비스로 넘깁니다.", "grounded": true }
      ]
    }
  ]
}
```

### `POST /api/analyses/{id}/files/{fileId}/self-explanations`

- 권한: 주인.
- 요청

```json
{ "text": "이 컨트롤러는 할 일 생성 요청을 받아서 검증한 다음 서비스에 넘기고, 만든 할 일을 201로 돌려줘요.", "citedLines": [ { "startLine": 30, "endLine": 38 } ] }
```

- 응답 `202` — `{ "id": 912, "status": "PENDING" }` (카드 단위 `SelfExplanationAcceptedResponse`와 같은 모양)
- 결과 (`GET /api/analyses/{id}/files/{fileId}/self-explanations` — 그 파일에 내가 쓴 설명 최근 5개, 지운 것 제외. 화면은 PENDING이면 2초마다 다시 부른다. 카드 단건 조회 `GET /api/self-explanations/{id}`는 파일 행을 보이지 않는다. 구현 대조 12-18: 파일 패널은 목록 하나로 충분해 카드 조회 응답을 넓히지 않았다)

```json
{
  "items": [
    {
      "id": 912,
      "fileId": 101,
      "status": "DONE",
      "text": "이 컨트롤러는 …",
      "citedLines": [ { "startLine": 30, "endLine": 38 } ],
      "result": {
        "items": [
          { "verdict": "CORRECT", "quote": "검증한 다음", "comment": "요청 본문을 @Valid로 검증한다는 점을 맞게 짚었어요.", "startLine": 31, "endLine": 31 },
          { "verdict": "WRONG", "quote": "201로 돌려줘요", "comment": "201이 아니라 200을 돌려줍니다 (ResponseEntity.ok).", "startLine": 37, "endLine": 37 },
          { "verdict": "MISSING", "quote": null, "comment": "로그인한 사용자 ID를 @AuthenticationPrincipal로 받는 부분이 빠졌어요.", "startLine": 30, "endLine": 30 }
        ],
        "feedback": "흐름은 맞게 잡았어요. 응답 코드와 사용자 식별 부분을 코드에서 다시 확인해 보세요."
      },
      "errorCode": null,
      "requestedAt": "2026-12-17T11:20:03+09:00"
    }
  ]
}
```

- `result`는 DONE일 때만, `errorCode`는 FAILED일 때만 온다. 지우기는 카드 단위 `DELETE /api/self-explanations/{id}`.

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | 글 30자 미만·1,000자 초과, 근거 칩 6개 이상, 파일 줄 수를 넘는 범위 |
| 401 | AUTH_401 | 비회원 |
| 404 | ANALYSIS_404 / ANALYSIS_001 | 분석 없음·다른 회원의 분석 / 파일 없음 |
| 409 | ANALYSIS_033 | 분석이 DONE이 아님 |
| 429 | (카드 단위와 같은 코드) | 하루 20회 (카드·파일 합산) |

### `GET /api/analyses/{id}/files/{fileId}/self-explanations`

- 권한: 주인. 내 최근 5개 (`SelfExplanationListResponse`와 같은 모양).

## 4. DB 변경

- Flyway: `V69__ax1_full_analysis.sql` (번호는 커밋 직전 `node scripts/next-migration.mjs`로 다시 확인. nu-2 레인은 FE만이라 겹치지 않을 것으로 본다)
  - `analyses` + `full_analysis TINYINT(1) NOT NULL DEFAULT 0` (기존 행은 0 = OFF, 새 요청은 API 기본 true)
  - `file_digests(content_hash CHAR(64), prompt_version VARCHAR(20), model VARCHAR(60), kind ENUM('CODE','TEST','MIGRATION','CONFIG'), role VARCHAR(200), summary TEXT, tags JSON, symbols JSON, evidence JSON, extra JSON /* verifies·targets·schemaChange·layerGuess */, grounded TINYINT(1), input_tokens INT, output_tokens INT, created_at DATETIME, PRIMARY KEY(content_hash, prompt_version, model))`. 참조하는 `analysis_files`가 없어지면 `file_blobs` 정리(WP-2 AC29)와 같은 작업이 지운다
  - `analysis_full_runs(analysis_id PK FK ON DELETE CASCADE, status VARCHAR(12), phase VARCHAR(10), phases JSON /* 단계별 done·total·failed */, tokens_used BIGINT, error_code VARCHAR(40), attempts INT, started_at DATETIME, updated_at DATETIME)`
  - `analysis_modules(analysis_id FK CASCADE, module_key VARCHAR(500), layer_group VARCHAR(10), name VARCHAR(60), summary VARCHAR(300), file_count INT, grounded TINYINT(1), cache_key CHAR(64), prompt_version, model, PRIMARY KEY(analysis_id, module_key), KEY(cache_key, prompt_version, model))` — 층 요약은 `module_key = '#layer:<group>'` 행으로 둔다
  - `analysis_routes(id PK, analysis_id FK CASCADE, method VARCHAR(10), path VARCHAR(500), steps JSON, grounded TINYINT(1), cache_key CHAR(64), created_at, KEY(analysis_id))`
  - `analysis_files` + `digest_hash CHAR(64) NULL`·`module_key VARCHAR(500) NULL` (어느 요약·모듈을 쓰는지, 지도 조회 조인용)
  - `analysis_concepts` + `origin VARCHAR(10) NOT NULL DEFAULT 'PIPELINE'`(PIPELINE|EXPANDED, 구현 때 이름 변경: `source`는 V44의 AI|MANUAL 연결 출처), `quiz_questions` + `origin` 같은 꼴
  - `self_explanations`: `concept_id` NULL 허용, + `analysis_id BIGINT NULL`·`analysis_file_id BIGINT NULL`(FK CASCADE)·`cited_lines JSON NULL`, CHECK(`concept_id`와 `analysis_file_id` 중 정확히 하나)
- 사용 테이블: `analysis_files`, `file_blobs`, `code_chunk_embeddings`(재사용), `llm_usage_logs`(토큰 예산), `analyses`, `project_versions`
- 산출물 `03-ERD`·`Schema.sql`(`export-schema.mjs`)을 같은 PR에서 고친다 (1.3절 4)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/analyses/new` → `AnalysisRequestView.vue`(도식·스위치), `/analyses/:id` → `AnalysisDetailView.vue`(머리 한 줄·탭 6·예전 탭 주소 바꿔 보내기) |
| 컴포넌트 | 새: `analysis/map/LayerMap.vue`(층 → 모듈 → 파일 펼치기), `analysis/map/MapNodePanel.vue`, `analysis/FullRunProgress.vue`(`JobBadge` 재사용), `analysis/RouteList.vue`(실행 흐름 탭 "모든 요청 경로"), `analysis/FileSelfExplain.vue`(글·근거 칩·첨삭, `RedPen`·`EvidenceLink` 재사용), `analysis/ResultHeaderBar.vue`(한 줄 바), `analysis/ProjectGlance.vue`(옛 개요 카드). 고침: `AnalysisStructureTab.vue`(위 지도를 기본 보기로, 기존 그래프는 "파일 관계 보기"), `AnalysisFilesTab.vue`(먼저 쓰기·AI 설명 접힘), `AnalysisFlowsTab.vue`, `AnalysisQuizTab.vue`(보강 문항 묶음), `scripts/lib/demo/scenes.mjs` |
| store | 새 store 없음. 지도·진행은 탭 컴포넌트 지역 상태, "AI 설명 열림"은 `localStorage` 키 `vibenote.explainOpen.<analysisId>`(기존 `vibenote.*` 키 관례) |
| API 함수 | `src/api/analyses.js`: `fetchFullRun()`, `startFullRun()`, `fetchAnalysisMap()`, `fetchFileDigest()`, `fetchRoutes()`; `requestFileSelfExplanation()`, `fetchFileSelfExplanations()` (파일 단위 내 말로 설명도 분석 하위 경로라 `analyses.js`에 둔다) |
| 상태별 UI | 지도: 로딩 골격 / 전체 실행 OFF("모든 파일 해설을 켜면 …" + 주인에게 켜기 버튼) / RUNNING 진행 줄 / PARTIAL·FAILED 안내 + 주인 "빠진 것 다시 채우기" / 요약 없는 노드는 이름만. 경로: 0개 빈 상태. 내 말로 설명: PENDING 점 애니메이션(동작 줄이기면 정지) / FAILED 다시 시도 / 한도 429 문구 |
| 디자인 | 물음길 규칙(NU-1): 층 상자·길 선, 추정 배지는 점선 테두리, 모바일 390에서 층 상자는 세로 쌓기. 모바일 탭 가림은 NU-2 결과를 따른다 |

## 6. LLM

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | 분석 DONE 뒤 별도 작업 `FullAnalysisJob`(실행기 `jobs.executors.full-run`, 스레드 2). 단계 DIGEST → MODULE → ROUTE → EXPAND(concept_expand + 기존 quiz·quiz_check) → EMBED. 내 말로 설명(파일)은 요청 시 `SelfExplanationLauncher` 재사용 |
| 새 `LlmStage` | `DIGEST`(digest), `MODULE`(module), `ROUTE`(route), `CONCEPT_EXPAND`(concept_expand), `FILE_SELF_EXPLAIN`(file_self_explain) |
| 프롬프트 파일 | 수준 무관 `prompts/digest/common.md`, `module/common.md`, `route/common.md`, `concept_expand/common.md`. `file_self_explain/common.md` 하나에 회원 수준을 `{{level}}`로 넣는다(구현 대조 12-18, Mock fixture도 `llm-fixtures/file_self_explain.json` 하나). 구분자 이스케이프·인젝션 방어 문구는 기존 템플릿과 같게. 기존 단계 프롬프트는 고치지 않는다 |
| 모델 | 설정값 `llm.openai.stage-models`(gms도 같은 키): `digest: gpt-4.1-mini`, `module`·`route`·`concept_expand`: **`gpt-4.1`**, `file_self_explain`: `gpt-4.1-mini`. 새 키는 `stage-models` 키 검증 목록에 더한다 |
| 입력 | DIGEST: 파일 10개씩 키 가린 원문(설정 파일은 값 제거, 6,000자 넘으면 앞부분 + 메서드 목록) + 파일 경로·층·종류(구현 때 정적 이웃 입력은 뺌: 경로 목록으로 테스트 대상만 고른다). MODULE: 하위 파일 요약만. ROUTE: 경로 5개씩, 단계별 파일·메서드 본문(메서드 줄 범위만, 단계당 2,000자). CONCEPT_EXPAND: 모듈 요약 + 파일 요약(선별 밖) + 기존 개념 이름 목록. FILE_SELF_EXPLAIN: 파일 원문(번호 붙은 줄) + 내 글 + 근거 칩 |
| 출력 JSON 스키마 | `llm-schemas/{digest,module,route,concept_expand,file_self_explain}.json` (아래 요지) |
| Mock fixture | `llm-fixtures/{digest,module,route,concept_expand}.json`, `llm-fixtures/file_self_explain.json`(수준 공통). DIGEST·MODULE·ROUTE는 묶음 `no`마다 항목이 있어야 하므로 `MockLlmClient`가 **프롬프트의 번호·경로마다 결정적 항목을 만든다**(`fillQuizChecks`와 같은 방식, 경로 기반 문구, 심볼은 입력에 실제로 있는 첫 메서드 이름). 원본 문구는 dev(DS-02-01)·저장소 자신에서만 |
| 캐시·재사용 | 파일 요약 `(content_hash, prompt_version, model)`, 모듈 `(하위 해시, prompt_version, model)`, 경로 `(단계 파일 해시들, prompt_version, model)`, 임베딩 `(chunk_hash, model)`. `prompt_version`은 각 `common.md` 첫 줄 `<!-- v1 -->`에서 읽는다 |
| 속도·예산 | `analysis.full.concurrency`(4), `analysis.full.tokens-per-minute`(설정, 기본 200000 — OpenAI 등급을 모르므로 보수적으로), `max-retries`(5), 429 백오프. `llm.budget.daily-tokens`(기본 20,000,000, 환경변수 `LLM_DAILY_TOKEN_LIMIT`) |

```json
// digest.json 요지 (묶음 응답)
{ "files": [ { "no": 1, "role": "…", "summary": "…", "tags": ["비즈니스 로직"], "symbols": ["TodoService", "create"],
    "evidence": [ { "startLine": 18, "endLine": 31, "symbol": "create" } ], "layerGuess": "service",
    "verifies": null, "targets": [], "schemaChange": null } ] }
// module.json: { "modules": [ { "no": 1, "name": "할 일 API", "summary": "…", "symbols": ["TodoController"] } ], "layer": { "summary": "…" } }
// route.json: { "routes": [ { "no": 1, "steps": [ { "order": 1, "sentence": "…", "symbols": ["addTodo"] } ] } ] }
// concept_expand.json: { "concepts": [ { "name": "트랜잭션 전파", "reason": "…", "evidence": { "path": "…", "startLine": 12, "endLine": 20, "symbol": "transfer" } } ] }
// file_self_explain.json: { "items": [ { "verdict": "CORRECT|PARTIAL|MISSING|WRONG", "quote": "…", "comment": "…", "startLine": 31, "endLine": 31 } ], "feedback": "…" }
```

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `AnalysisControllerTest#AC1_…`, `AC2_…`, `AnalysisRequestView.spec.js` | MockMvc 통합 / Vitest |
| AC3·AC4·AC5·AC6 | `FullAnalysisJobTest`(Testcontainers), `FullRunControllerTest`, `StuckJobWatchdogTest#AC6_…` | 통합 |
| AC7 | `ConfigValueStripperTest`, `FullAnalysisJobTest#AC7_비밀이_프롬프트에_없다` | 단위 / 통합 |
| AC8·AC9·AC12 | `DigestPromptsTest`, `DigestResponseParserTest` | 단위 |
| AC10·AC11·AC14·AC23 | `GroundingCheckerTest`(이름 실존·근거 줄), `DigestGeneratorTest#AC10_한_번_다시_생성_후_추정` | 단위 |
| AC13 | `ModuleGrouperTest`(폴더 묶음·2개 미만 합치기·층 묶음) | 단위 |
| AC15·AC32 | `DigestCacheTest`(LLM 호출 0회, mock 호출 수 세기), `ChangeMapTest` | 통합 |
| AC16 | `RateLimitedLlmCallerTest`(429·Retry-After·동시 수·분당 토큰, 가짜 시계) | 단위 |
| AC17 | `LlmBudgetTest#AC17_토큰_예산`, `FullAnalysisJobTest#AC17_PARTIAL` | 단위 / 통합 |
| AC18~AC21 | `AnalysisMapControllerTest#AC21_비주인`, `LayerMap.spec.js`, `MapNodePanel.spec.js`, `FullRunProgress.spec.js` | 통합 / Vitest |
| AC22·AC24·AC25 | `StaticRouteBuilderTest`(fixture 저장소), `RouteControllerTest`, `RouteList.spec.js` | 단위 / 통합 / Vitest |
| AC26·AC27 | `ChangeMapIntegrationTest#AC26_…`·`#AC27_…` (mock이 테스트 대상·스키마 변경을 채움) | 통합 |
| AC28·AC29 | `ExpandIntegrationTest`(스파이로 보강 응답을 바꿔 근거 줄 실존·이름 매칭·연결 제외를 검사, 문항 생성 실패 → 다시 채우기 복구 #540), `QuizGeneratorTest#AC29_보강_문항…`, `AnalysisQuizTab.spec.js`·`QuizQuestionManager`(보강 문항 수·표시) | 통합 / Vitest |
| AC30·AC31 | `FullEmbedderTest`(해시 낱말 가짜 임베딩, `#AC31_벡터_후보_…` 포함) | 통합 |
| AC32·AC33 | `ChangeMapIntegrationTest#AC32_…`·`#AC33_…`, `LayerMap.spec.js`·`MapNodePanel.spec.js`·`FullRunMap.spec.js` | 통합 / Vitest |
| AC34·AC36 | `FileSelfExplain.spec.js`, `AnalysisFilesTab.spec.js#AC34_AI_설명_접힘`·`브라우저 저장소를 쓸 수 없을 때 (#540)` | Vitest |
| AC35·AC37~AC39 | `FileSelfExplanationControllerTest`(`#AC39_카드_파일_합산_…` 포함) | MockMvc 통합 |
| AC40~AC43 | `AnalysisDetailView.spec.js`, `ResultHeaderBar.spec.js` | Vitest |
| AC44 | `node scripts/demo.mjs --ci`, `ui-verifier`(1280·390, 밝음·어두움) | E2E |
| AC45 | `PromptEvalRunnerTest`(mock으로 새 단계 보고서 항목) | 단위 |
| AC46 | `FixtureProvenanceTest`(새 fixture·태그 목록 출처 주석이 dev인지) | 단위 |
| (실호출) | `DigestLiveTest` `@Tag("live")` — 사람만 `liveTest` | live |

## 8. 범위 밖

- 수준 3종 × 모든 파일의 수준별 설명 (선별 파일만 지금처럼. 선별 밖은 간단 해설 + 기존 F-28b "AI 설명 받기")
- 간선마다 "왜 부르나" 문장 (근거 자료 03 (c)-3, 선택이었다)
- LLM이 모듈 묶음을 정하는 것·의미 군집 지도 (묶음은 코드로 정한다)
- 지원 밖 확장자(py·kt·go·html·css 등) 해설, 인덱스 상한(2,000파일·30MB) 변경
- 3D 층 지도(`QCodeMap3D`)를 전체 지도로 쓰는 것
- 옆 메뉴 16 → 7, 복습 3화면 합치기 등 결과 화면 밖 UX (근거 02 B1·B2)
- 모바일 탭 가림 수정 (NU-2가 한다)
- 팀 약점 겹치기, 설명 기록 비교, 동료 첨삭 (근거 01 3·8·9번)
- 기존 단계 프롬프트(EV-3 채택본) 개선과 그 재평가

## 9. 결정 필요

- 없음 (12-16 다섯 항목을 추천안대로 확정, 1.3절)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/AX-1-ai-full-file-analysis` (레인 `ax-1`, BE :8082 · FE :5175, DB `vibenote_ax_1`)
- [x] Flyway `V69__ax1_full_analysis.sql`, `V70__ax1_self_explanation_keep_on_delete.sql`(PR 리뷰: 파일 단위 내 말로 설명 FK를 SET NULL로, 분석 삭제 뒤에도 하루 한도 유지)
- [x] C1 ①② BE (AC1~AC17): AC별 실패 테스트(red) → 구현(green) (`0c46a692`)
- [x] C2 지도 화면 (AC18~AC21) + 요청 화면 스위치·도식 (AC1 FE). 간선은 펼친 파일 줄의 "이어진 파일"로 적는다 (상자 안 선 그리기 대신, 층 상자가 세로로 쌓이는 모바일에서도 읽힌다)
- [x] C3 요청 경로 (AC22~AC25). 컨트롤러 메서드는 매핑 어노테이션 뒤 첫 메서드 이름으로 찾고(`ApiDetector.handlers`), 다음 단계는 앞 메서드 본문의 `x.메서드(` 호출 중 IMPORT 간선으로 이어진 다음 층 파일에 선언된 메서드만 잇는다 (인터페이스면 본문 있는 구현). 경로 캐시 키는 프롬프트 버전·모델을 해시에 넣어 `analysis_routes.cache_key` 하나로 둔다. 목록은 실행 흐름 탭 맨 위 "모든 요청 경로" 접힘(열 때 불러옴)
- [x] C4 테스트·마이그레이션·보강·임베딩·변경 지도 (AC26~AC33). 보강(EXPAND)은 초안 카드를 만들지 않고 카드 목록에 없는 이름은 버린다(이름·별칭 매칭만). 보강 문항이 검수에서 모두 빠져도 단계 실패가 아니다. 요약(DIGEST·MODULE)만 캐시하고 EXPAND는 분석마다 부른다. EMBED는 mock·키 없음이면 SKIPPED(테스트는 해시 낱말 가짜 임베딩으로 `FullEmbedder`·벡터 후보를 직접 검사), 요약 문장은 `digest-summary` 접두를 붙인 해시로 같은 `code_chunk_embeddings`에 둔다. 후보 점수는 조각 유사도와 그 파일 요약 유사도 중 큰 값
- [x] C5 내 말로 설명 쓰기 (AC34~AC39). 파일 단위 행은 `self_explanations`의 `concept_id` NULL 행이고 하루 한도·지우기·탈퇴 정리·멈춘 작업 실패 처리는 카드 단위 SQL이 표 전체로 한다. 카드 단건 조회(`GET /api/self-explanations/{id}`)는 파일 행을 보이지 않고, 화면은 파일 목록 API를 2초마다 부른다. 근거 칩은 코드에 칠한 줄(주소의 lines) 넣기와 줄 번호 입력 두 가지. 없는 파일은 404 `ANALYSIS_001`. AI 설명 펼침은 `localStorage` `vibenote.fileAiOpen`(분석:파일 최근 500개)
- [x] C6 결과 화면 정리 (AC40~AC43, AC44는 아래 `demo.mjs --ci` 항목). 머리 바는 `ResultHeaderBar`(상태·"분석 완료"·수준 ▾·다음 할 일 링크 하나), ▾ 안에 커버리지 문구·"어떻게 골랐나요?"·수준 3칸. 관리·공유는 제목 옆 ⋯. 탭 묶음 이름은 탭 글에 섞이지 않게 묶음 첫 탭의 `::before`(대체 글 "")로 그린다(`data-group-label`). 개요는 `ProjectGlance` 접힘 카드(?glance=1·샘플이면 펼침), 옛 "바뀐 부분" 탭 컴포넌트(`AnalysisChangesTab`)는 지웠다(줄 비교는 지도 파일 패널 AC33). 샘플 띠 1단계는 코드 지도 탭
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] 평가 러너·fixture 출처 (AC45·AC46). 러너는 `-Pstage=digest`(수준 없이 한 번, `DigestEvalProbe`가 앱의 `DigestGenerator`로 모든 파일을 요약하고 검사 전 초안으로 이름 실존률·근거 줄 유효율·층 일치율·태그 준수율·스키마 적합률·추정 비율·파일당 토큰을 잰다). module·route·concept_expand·file_self_explain 단계 지표는 이 PR에 넣지 않고 follow-up 이슈로 남겼다(실호출 평가 때 같이). 출처는 `prompt-eval/fixture-provenance.json` + `FixtureProvenanceTest`(출처가 self·dev인지, 새 단계 프롬프트·fixture·스키마·태그 목록에 eval 저장소 이름이 없는지)
- [x] contract-checker 통과
- [x] ui-verifier 통과 (데스크톱·모바일, 밝음·어두움)
- [x] `demo.mjs --ci` 6장면 통과 (12-18 로컬 local,demo + 임시 MySQL. 장면 3은 C2부터 코드 지도 기본 보기가 층 지도라 "파일 관계" 보기로 바꾼 뒤 흐름을 겹친다)
- [x] reviewer 지적 사항 반영 (반드시 수정 4건, 권장 7건 반영·3건 #538)
- [x] 산출물 반영 (1.3절 4): 01·03·06·07·08·Schema.sql. 전체 관계도 `diagrams/erd.png`는 ST-1 재생성 때
- [x] PR CI 초록 + Codex COMPLETE (재리뷰 10회, head `e4fcc4f`. 5회 상한은 12-18 사용자 지시로 넘김, 남은 P2는 #540)
- [x] 상태 DONE (PR 머지 후)
