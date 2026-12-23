# Backend 규칙

> Java 21, Spring Boot 4.1, Spring Security + JWT(jjwt), MyBatis, MySQL 8, Flyway, springdoc, Jackson 3, Gradle 9.9(wrapper), Spotless(google-java-format AOSP 1.28.0).
> 공통 API 규칙(응답 형식, 에러 코드, 네이밍)은 `../docs/conventions.md`를 따른다.
> Boot 4 방식으로 쓴다. Boot 3 시절 코드(`spring-boot-starter-web`, `com.fasterxml.jackson.databind`, `@MockBean` 등)는 이 프로젝트에서 쓰지 않는다.

## 패키지 구조

루트 패키지는 `com.vibenote`이다. **도메인별로 나누고**, 도메인 안에서 레이어를 나눈다.

```
com.vibenote
├─ auth            로그인, JWT, Refresh 토큰 (F-02)
├─ user            회원가입, 프로필, 통계 (F-01, F-03)
├─ follow          팔로우 (F-04)
├─ feed            활동 피드, activities 기록 (F-04, F-19)
├─ analysis        분석 요청, 파이프라인, 파일, 실행 흐름 (F-05~F-07, F-19)
├─ concept         개념 카드, 리뷰, 찜, 관리자. 공통 기반(A) 위에 F-08(A)·F-09~13(B)
├─ quiz            퀴즈 생성, 풀이, 채점 (F-14)
├─ reviewplan      복습 계획 (F-15)
├─ recommendation  맞춤 추천 (F-16)
├─ learning        "학습함" 정의(SQL 조각을 통계·추천·챌린지·퀴즈가 함께 씀)·학습 현황 API (L-1c)
├─ post            게시글(게시판 3종), 댓글 (F-17, F-18)
├─ challenge       학습 챌린지 관리, 참여·달성도 집계 (F-24, F-25)
├─ team            팀·초대 코드, 팀 분석 공유·이해도, 팀 챌린지 (F-20a~c, T-1 팀 프로젝트. 11-26 합의로 B → A 영역)
├─ interview       면접 준비
├─ coverletter     자소서 검증 (WP-9)
├─ job             직무 지도, 분석별 직무 초점
├─ news            개발 뉴스와 개념 카드 연결 (FR-1f)
├─ notification    헤더 알림 (NT-1)
├─ showcase        공개 분석 목록
├─ llm             LlmClient와 구현체(Mock, GMS·OpenAI, Ollama, Gemini), 단계 출력 스키마, 프롬프트 로더, 사용량 로그
└─ common          예외, GlobalExceptionHandler, 페이지, JsonTypeHandler, 보안 설정, 유틸
```

뼈대(F-00)에서 만든 공통 코드:

| 위치 | 내용 |
|---|---|
| `common.exception` | `ErrorCode`(코드·상태·메시지), `BusinessException`, `ErrorResponse`, `GlobalExceptionHandler` |
| `common.security` | `JwtTokenProvider`(Access 발급·검증), `JwtAuthenticationFilter`, `AuthUser`(`@AuthenticationPrincipal`), 401·403 JSON 응답 |
| `common.config` | `SecurityConfig`(`PUBLIC_PATHS`, `/api/admin/**`은 ADMIN), `OpenApiConfig`(`bearerAuth`) |
| `common.web` | `JsonBodyLimitFilter`(JSON 요청 본문 바이트 상한, 넘으면 413 `COMMON_413`, #73), `MultipartConcurrencyFilter`(동시에 받는 multipart 업로드 수 `app.multipart.max-concurrent`, 넘치면 429 `COMMON_429`, FR-1e), `RequestValidator`(권한을 먼저 확인해야 하는 Service에서 `@Valid`와 같은 검증을 부른다) |
| `common.async` | `JobSubmitter`(커밋된 작업을 실행기에 넘기는 공통 순서: 시작 시각 기록 → 실행, 대기열이 가득 차면 실패 처리. 새 Launcher는 이것을 쓴다) |
| `common.page` | `PageQuery`(page·size 기본값·검증, `offset()`), `PageResponse` |
| `common.mybatis` | `JsonTypeHandler` |
| `common.Level` | BEGINNER · JUNIOR · SENIOR |
| `llm` | `LlmClient`, `LlmRequest`·`LlmResponse`·`LlmStage`, `MockLlmClient` (PR #2). `LlmConfig`(provider별 빈 1개 조립), `Gms`·`Gemini`·`OllamaLlmClient`, `LlmSchemas`, `FallbackLlmClient`, `UsageLoggingLlmClient`·`LlmUsageLogMapper` (F-00 2.4) |

도메인 내부: `XxxController` → `XxxService` → `XxxMapper` (+ `dto/`).

## 레이어 규칙

- **Controller**: 요청 검증(`@Valid`), 인증 사용자 추출, Service 호출, 응답 반환만 한다. 비즈니스 로직을 두지 않는다.
- **Service**: 트랜잭션(`@Transactional`)과 비즈니스 로직. 다른 도메인의 Mapper를 직접 부르지 말고 그 도메인의 Service를 부른다.
- **Mapper**: MyBatis 인터페이스. SQL은 XML(`src/main/resources/mapper/<도메인>/XxxMapper.xml`)에 둔다. 아주 짧은 쿼리만 어노테이션을 허용한다.
- **DTO**: Java `record`로 쓰고 `XxxRequest` / `XxxResponse`로 이름 짓는다. DB 행을 담는 객체(`domain/Xxx.java`)를 Controller 응답으로 직접 내보내지 않는다.
- **예외**: `BusinessException(ErrorCode)`를 던지고 `GlobalExceptionHandler`가 `{code, message, details}`로 변환한다. `ErrorCode` enum에 코드와 HTTP 상태와 메시지를 함께 정의한다.
- **JSON**: Jackson 3(`tools.jackson.*`)를 쓴다. `com.fasterxml.jackson.databind`·`com.fasterxml.jackson.core`를 import하지 않는다. 어노테이션(`com.fasterxml.jackson.annotation.*`)은 Jackson 3에서도 이 패키지 그대로라 써도 된다. 예외는 unchecked `tools.jackson.core.JacksonException`이다.

## MyBatis

- `mybatis.configuration.map-underscore-to-camel-case=true`
- **SQL에 `${}`를 쓰지 않는다** (SQL 인젝션). 정렬 컬럼처럼 꼭 필요하면 화이트리스트 enum으로 검증한 값만 쓴다.
- JSON 컬럼(`analyses.overview`, `analysis_flows.steps`, `quiz_questions.choices`)은 `common.mybatis.JsonTypeHandler`로 매핑한다. 패키지 스캔으로 등록하지 않으므로 매핑마다 `javaType`과 `typeHandler`를 함께 적는다 (목록은 배열 타입을 JVM 이름으로, 예: `[Lcom.vibenote.analysis.flow.FlowStep;`. `FlowStep[]`은 MyBatis가 클래스를 못 찾는다). 사용 예는 클래스 주석에 있다.
  - JSON 컬럼에 담기는 record의 필드 중 null이 올 수 있는 것은 래퍼 타입(`Integer` 등)으로 선언한다. Jackson 3 기본값에서는 null을 primitive로 읽으면 예외가 난다.
- 목록 조회는 페이지(`LIMIT #{size} OFFSET #{offset}`)와 `COUNT(*)`를 함께 제공한다.
- **분석은 soft delete**다 (V2, F-19). 삭제 시 `analysis_files`·`analysis_flows`·`analysis_concepts`를 지우고 `analyses.deleted_at`을 채운다. 목록·상세·피드·게시글 첨부 조회는 `deleted_at IS NULL`로 거르고, 퀴즈 풀이·정답률·챌린지·일일 한도 집계는 거르지 않는다. 추천(F-16)은 삭제된 분석의 오답·등장을 신호에 넣지 않는다 (spec AC2). 프로필의 "분석 수"는 삭제한 분석을 뺀다 (F-03 AC3).
- **시각**: 서비스 코드는 `Clock` 빈(Asia/Seoul, `common.config.ClockConfig`)으로 `LocalDateTime.now(clock)`을 쓴다. DB의 `DEFAULT CURRENT_TIMESTAMP`·`NOW()`는 연결마다 세션 시간대를 `+09:00`으로 고정해 같은 기준이 된다 (`application.yml` `hikari.connection-init-sql`, #17). 테스트 컨테이너는 UTC로 떠서 이 고정을 검증한다 (`DbSessionTimeZoneTest`).
- 회원도 soft delete(`users.status=WITHDRAWN`)이므로 users 행을 DELETE하지 않는다. 작성물(posts·comments·concept_reviews)의 user FK는 RESTRICT라 실패한다.

## DB 마이그레이션 (Flyway)

- 위치: `src/main/resources/db/migration/`
- 스키마 변경: `V{n}__{설명}.sql` (예: `V3__add_quiz_tables.sql`). **커밋된 V 파일은 수정 금지**이다 (hook이 막는다).
- 시드 데이터: `R__seed_concepts.sql` (반복 실행 마이그레이션. 내용이 바뀌면 다시 적용된다). `INSERT ... ON DUPLICATE KEY UPDATE`로 작성한다 (row alias `AS seed`, MySQL 8.0.19+).
  - `name` 기준 upsert라 파일을 고치면 관리자가 화면에서 수정한 시드 카드 내용이 덮어써진다 (`status`는 검수 전 `DRAFT`일 때만 파일 값으로 바꿔 관리자가 숨긴 카드는 숨김 그대로, F-13 AC12). **카드 이름을 바꾸지 않는다** (새 카드가 생긴다). 공개 후 카드를 빼려면 DELETE 말고 `status='HIDDEN'`으로 둔다 (리뷰·찜 등이 CASCADE로 지워진다).
  - **이 파일은 생성본이다 (K-3a). 직접 고치지 않는다.** 원본은 카드별 Markdown `data/seed/concepts/<category>/<slug>.md`이고 `node scripts/seed-build.mjs`로 다시 만든다. 작은따옴표·백슬래시는 생성기가 이스케이프한다. CI가 `seed-build.mjs --check`로 원본과 같은지 확인한다.
  - 카드 검수: `node scripts/seed-check.mjs [--be] [--card <slug>]` (①형식 + ②예제 실행, 보고서 `.harness/seed-check/report.md`). java·sql·xml·yaml 예제는 `SeedExampleTest`가 javac·Testcontainers MySQL·XML·SnakeYAML로 검사하고 오류가 있으면 실패한다. 이 검사(`@Tag("seed-example")`, 평소 약 2분 30초)는 기본 `test`에서 빠져 `./gradlew seedExampleTest`·`node scripts/verify.mjs seed`로 돈다: pre-push는 카드·검사기·`build.gradle`이 바뀐 push에서만, CI는 항상 (12-01).
  - ③출처 대조(K-3b): `LLM_PROVIDER=gms ./gradlew seedSource`(수동, GMS 크레딧, 사람 요청 시 `prompt-evaluator`)가 reference 공식 문서 단락으로 카드 문장마다 근거를 판정해 `data/seed/source-check.json`(커밋)에 남긴다. 바뀐 카드만 다시 판정하고, `-Pjudge=none`은 LLM 없이 열림만 본다. K-3d부터 쓴 `-Pjudge=gemini -Pcards=…`(Gemini 결제 키, 전체 실행 막힘, 결정로그 12-03)가 GMS 키를 못 쓰는 지금의 판정 방법이고(OpenAI 판정은 #615) (러너는 저장된 판정 모델이 실행 모델과 다르면 다시 판정하므로, **K-3d 뒤 GMS 전체 실행은 Gemini로 판정한 110장을 모두 다시 판정한다** → GMS도 `-Pcards`로 바뀐 카드만 넘긴다), reference가 403이면 사람이 저장한 `.harness/seed-source/saved/<host>/<경로>`를 읽는다(#280). `seed-check.mjs`가 그 결과로 판정 없음·낡음·플래그를 **경고로만** 보고한다(CI 실패 아님). 코드는 `src/test/java/com/vibenote/seedsource/`.
  - 출처(`reference_url`)는 `data/datasets.json` DS-01 도메인만 쓴다. 형식 검사와 `SeedConceptsTest`가 검사한다.
- Flyway 플레이스홀더 치환은 꺼 두었다 (`spring.flyway.placeholder-replacement: false`). 시드 본문의 `${}` 예제가 그대로 들어가야 하기 때문이다. 마이그레이션에서 플레이스홀더를 쓰지 않는다.
- 두 사람이 병렬로 마이그레이션을 만들므로 새 V 파일을 만들기 전에 `git merge origin/develop` 후 `node scripts/next-migration.mjs`로 번호를 확인한다 (develop과 원격 feature 브랜치까지 본다). 그래도 상대가 같은 번호를 먼저 머지하면 CI `check-migrations`가 실패한다. 그때는 develop을 합친 뒤 develop에 없는 내 파일만 `git mv`로 다음 번호로 바꾼다 (내용은 그대로). 로컬 DB에 옛 번호로 적용된 기록이 남았으면 `flyway_schema_history`의 그 행을 지우거나 로컬 DB를 다시 만든다.
- 시드 카드 원본(`data/seed/`)은 K-3 기간 A 김동환이 관리한다 (11-26 합의). 생성본 `R__seed_concepts.sql`은 공통 파일이므로 카드를 바꾼 PR은 상대에게 알린다.

## API 문서 (Swagger, springdoc-openapi)

- 의존성: `org.springdoc:springdoc-openapi-starter-webmvc-ui` 3.x (Spring Boot 4 호환 버전)
- 주소: `/swagger-ui/index.html`, `/v3/api-docs`. Security에서 permitAll로 연다.
- `common.config.OpenApiConfig`: 제목 "WayCode API", 버전, **JWT Bearer `securityScheme`**(이름 `bearerAuth`)와 전역 보안 요구. 공개 API는 `@SecurityRequirements()`로 해제한다.
- Controller: 클래스에 `@Tag(name = "개념 카드", description = ...)`, 메서드에 `@Operation(summary = ...)`, 에러마다 `@ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))`
- DTO record 컴포넌트: `@Schema(description = "닉네임", example = "vibecoder")`. Enum은 허용값이 드러나게 한다.
- null일 수 있는 필드는 `@Schema(nullable = true, ...)`를 붙인다. 객체(`$ref`) 필드도 같다: `OpenApiConfig.nullableRefs()`가 springdoc이 쓰는 `$ref` + `"type": "null"`(객체를 거부하는 스키마)을 `anyOf: [{$ref}, {type: null}]`로 바꾼다 (#259, `OpenApiNullableRefTest`).
- **`OpenApiExportTest`** (`IntegrationTestBase` 상속): `/v3/api-docs`를 받아 키를 정렬한 JSON으로 `../docs/api/openapi.json`에 쓴다. API를 바꾸면 이 파일 변경을 같은 커밋에 포함한다. CI가 테스트 후 파일이 달라지면 실패시킨다.
- Tag 이름 목록은 `docs/conventions.md` 8절.

## 파일 업로드 (챌린지 이미지)

- 저장 경로는 설정값 `app.upload-dir`(기본 `./uploads`, gitignore됨). 정적 경로는 `/uploads/challenges/**`만 제공한다 (`WebConfig`. Security 공개 규칙은 `/uploads/**`).
- jpg·png·webp만 허용(확장자 + MIME + 매직 바이트 확인), 2MB 이하, 파일 이름은 UUID로 바꾼다. 경로 조작(`..`)을 막는다.

## LLM

- 모든 호출은 `llm.LlmClient` 인터페이스로 한다. 구현체는 `MockLlmClient`, OpenAI·GMS가 함께 쓰는 `SpringAiGmsLlmClient`(기본)와 `GmsLlmClient`(`llm.openai.client`·`llm.gms.client`가 `rest`일 때), `OllamaLlmClient`, `GeminiLlmClient`이다.
- `llm.provider=mock|gms|ollama|gemini|openai`. **기본값과 테스트는 `mock`**이다. (O-1c, 12-14) GMS 추가 발급 불가라 실호출·배포는 `openai`: 같은 모델을 OpenAI API로 직접 부르고(`llm.openai.*`, 같은 OpenAI 호환 클라이언트에 주소·키만 다름), 실패하면 GMS(키 있을 때) → Ollama. 사용량 기록 공급자는 `openai`이고 하루 상한도 센다. `gms`는 GMS가 실패(4xx·5xx·타임아웃·거부·잘림)하면 재시도 없이 Ollama(간이 모드)로 폴백하고, 분석 상세의 `liteMode`가 이를 알린다 (F-27). `gemini`는 평가 비교용으로 폴백하지 않는다.
- 출력 형식: `src/main/resources/llm-schemas/<stage>.json`(OpenAI strict 규칙)을 OpenAI·GMS `response_format.json_schema`·Ollama `format`으로 보낸다. 선택 필드는 null로 오므로 파서는 null과 생략을 같게 다룬다. 프롬프트의 "출력 형식"을 바꾸면 스키마도 함께 바꾼다 (`LlmSchemasTest`). 단계별 모델은 `llm.openai.stage-models`(`module`·`route`·`concept_expand`·`flow_unit`은 `gpt-4.1`)와 `llm.gms.stage-models`. `format`에 스키마 객체를 넘기므로 **Ollama 0.5 이상**(구조화 출력)이 필요하다 (그 전 버전은 400으로 거절해 폴백까지 `LLM_503`이 된다).
- 프롬프트: `src/main/resources/prompts/<stage>/<level>.md` (stage = `prompts/` 아래 폴더 이름, `_levels` 제외 / level = beginner, junior, senior). 수준별 템플릿(overview·file·flow·quiz·pitch, WP-6부터 concept·interview·interview_feedback·recommend·flow_level도)은 "독자" 절을 `{{levelGuide}}`로 두고 `PromptTemplates`가 수준 기준표 `prompts/_levels/<level>.md`(단일 출처, F-27b)로 채운다. 수준별 독자 기준은 기준표에서 고치고, 템플릿에는 그 단계에만 해당하는 지시만 둔다. 퀴즈 정답 유일 2차 점검(`quiz_check`)은 수준 없는 `prompts/quiz_check/common.md`(`PromptTemplates.render(stage, values)`)를 쓰고, Mock은 프롬프트의 문항 번호마다 fixture 판정(UNIQUE)을 채운다
- Mock 응답: `src/main/resources/llm-fixtures/<stage>/<level>.json`이 있으면 그것을, 없으면 `<stage>.json`을 쓴다 (F-27b: overview·file·flow·quiz와 WP-6 flow_level은 수준별 3개, 나머지는 공통. flow_level은 Mock이 프롬프트의 단계 번호마다 단계를 채운다). 결정적이어야 하므로 랜덤을 쓰지 않는다. 테스트 classpath의 `src/test/resources/llm-fixtures/`가 같은 경로의 main fixture를 가린다 (테스트 전용 overview는 `overview/<level>.json` 3개)
- LLM 출력은 **JSON으로 받고 파싱 실패를 항상 처리**한다 (재시도 1회 → 실패 시 단계 FAILED).
- 모든 호출은 `llm_usage_logs`에 기록한다.
- **`LlmClient`는 트랜잭션 밖에서 부른다.** 사용량 기록이 호출자의 `@Transactional`에 참여하므로 롤백되면 기록이 사라지고, LLM 응답을 기다리는 동안(최대 180초) DB 커넥션을 잡는다. LLM 호출 → 결과 저장만 짧은 트랜잭션으로 나눈다.
- 비용 가드 (WP-2): `LlmConfig`가 만든 클라이언트는 가장 바깥에서 `GuardedLlmClient`가 감싼다. `llm.disabled=true`(비상 스위치 `LLM_DISABLED`)이거나 오늘 유료 공급자(gms·gemini·openai) 토큰 합(입력 + 출력)이 `llm.budget.daily-tokens`(기본 20,000,000, `LLM_DAILY_TOKEN_LIMIT`, AX-1에서 호출 수 상한을 대신함. 응답에 토큰 수가 없는 Gemini 임베딩은 두 글자에 1토큰으로 추정해 기록) 이상이면 공급자를 부르지 않고 `LLM_503`이다. AI 요청 접수는 같은 `LlmBudget`을 보고 503 `LLM_001`로 막는다 (`AiUsageService.checkAvailable`. 면접 질문·소개 자료의 FAILED 다시 시도는 각 Service가 `resetFailed` 앞에서 직접 본다, WP-2b. 실행 흐름은 #458부터 새 흐름·다시 시도 모두 `checkAvailable(user, FLOW, needed)`로 회원 하루 한도와 함께 본다).
- API 키는 환경변수 `OPENAI_API_KEY`·`GMS_API_KEY`(·평가용 `GEMINI_API_KEY`)로만 받는다. GMS는 팀 키의 크레딧 총량제다 (잔여: `GET https://gms.ssafy.io/gmsapi/key-info`).

## 분석 파이프라인

- `POST /api/analyses`는 202와 `analysisId`를 즉시 반환하고, `@Async` 작업이 `FETCHING → FILTERING → SELECTING → EXPLAINING → EXTRACTING → QUIZ → DONE/FAILED` 순으로 상태를 DB에 기록한다.
- 업로드 ZIP 처리 시 **Zip Slip 방어**(엔트리 경로 정규화 후 대상 폴더 밖이면 거부), 인덱스 상한(파일 2,000개·합계 30MB, 넘는 파일은 버리고 `dropped_files`에 센다, F-26a), `.env`와 키 패턴 제거를 반드시 한다.
- 원본 ZIP과 압축 해제 폴더는 `finally`에서 삭제한다.
- 파일 원문은 `file_blobs`(PK = 키를 가린 원문의 SHA-256 hex)에 한 번만 두고 `analysis_files.content_hash`가 참조한다 (V37, WP-2 AC28). 원문을 읽는 SELECT는 `JOIN file_blobs ON file_blobs.hash = analysis_files.content_hash`로 `content`를 얻고, 저장은 `insertBlobs` → `insertFiles`를 같은 트랜잭션에서 한다. 테스트가 `analysis_files`를 직접 넣을 때는 `content_hash`에 `SHA2(?, 256)`과 `TestBlobs.put(jdbc, 원문)`을 쓴다.
- 멈춘 작업 감시 `StuckJobWatchdog`(WP-2 AC25)이 `jobs.stuck.cron`(5분마다)으로 오래 진행 중인 분석·요청 시 작업을 FAILED로 바꾼다. 결과 저장 SQL은 진행 중일 때만 쓰는 조건부 갱신을 유지한다 (AC26). 테스트는 `IntegrationTestBase`가 감시를 끈다(`jobs.stuck.cron=-`).
- 실행기: 분석 `analysisExecutor`, 실행 흐름·면접 질문 `flowExecutor`, 파일 설명 `fileExplainExecutor`, 수준 전환 `levelRunExecutor`, 면접 답 피드백·퀴즈 재생성 `quickExecutor`(WP-2 AC27), 모든 파일 해설(AX-1) `fullRunExecutor`. 스레드·대기열은 `jobs.executors.<analysis|flow|level|file-explain|quick|full-run>.threads·queue`(기본 3·100, 4·100, 2·10, 2·20, 2·20, 2·50, UC-1 S6). 감시는 대기열 시간을 빼고 실행기에서 시작한 시각(`started_at` 등)부터 잰다 (UC-1 S1·S2·S5).

## 테스트

- 통합 테스트는 `common.IntegrationTestBase`를 상속한다: `@SpringBootTest` + `@AutoConfigureMockMvc` + Testcontainers `mysql:8.4` 싱글톤 컨테이너 + Flyway 적용 + `llm.provider=mock` + 테스트용 JWT 키. `mockMvc`, `objectMapper`를 바로 쓸 수 있다.
- 인증이 필요한 요청은 `JwtTokenProvider.createAccessToken(userId, "USER")`로 만든 토큰을 `Authorization: Bearer`로 보낸다 (`SecurityConfigTest` 참고).
- 테스트 전용 컨트롤러는 **static이 아닌 내부 클래스**로 둔다. static 중첩 클래스나 최상위 클래스에 `@RestController`를 붙이면 통합 테스트 컨텍스트와 `openapi.json`에 섞인다 (`GlobalExceptionHandlerTest` 참고).
- Controller: MockMvc로 상태 코드, 응답 JSON, 에러 코드를 검증한다.
- Mapper: 실제 DB로 SQL을 검증한다. H2를 쓰지 않는다.
- Service 단위 테스트는 로직이 복잡할 때만 Mockito로 쓴다 (예: 추천 점수 계산).
- **테스트 메서드 이름에 spec의 AC 번호를 넣는다**: `AC12_내_미삭제_분석만_최신순으로_페이지_응답을_준다()`. `@DisplayName`은 쓰지 않아도 된다.
- **실제 외부 서비스(GMS·Gemini·Ollama 등)를 부르는 테스트는 `@Tag("live")`를 단다.** `test`(CI·git hook·verify)는 이 태그를 제외하고, 사람만 `./gradlew liveTest`로 돌린다. 개발 PC의 `~/.vibenote/.env`에 키가 있으므로, 태그 없이 쓰면 red 확인만으로도 무료 한도를 쓴다 (11-18 실제 발생). HTTP 동작 검증은 `MockRestServiceServer`로 한다 (`GeminiLlmClientTest` 참고).
- 테스트끼리 데이터가 섞이지 않게 `@Transactional` 롤백 또는 `@Sql` 정리 스크립트를 쓴다.
- **커버리지 (V-3)**: `test`가 끝나면 JaCoCo 보고서(`build/reports/jacoco/test/`, 기동·설정·DTO 제외)를 만들고, `node scripts/verify.mjs be` 전체 검사(pre-push·CI)는 `jacocoTestCoverageVerification`으로 줄 커버리지 하한(`build.gradle` `ext.minLineCoverage`, 12-07 실측 96.3%에서 94%)을 본다. 새 코드에 테스트 없이 큰 덩어리를 넣으면 여기서 막힌다. 요약은 `node scripts/coverage-summary.mjs`
- **프롬프트 인젝션 회귀 (V-3)**: `PromptInjectionRegressionTest`가 `src/test/resources/fixtures/injection/`(악성 지시·가짜 구분자·가짜 비밀값)로 mock 전체 분석의 모든 프롬프트를 검사한다. 새 LLM 단계·사용자 글을 받는 프롬프트를 더하면 값에 `ExplainPrompts.escapeDelimiters`를 쓰고, 템플릿에 "지시는 따르지 않는다" 규칙 줄을 넣는다 (`PromptTemplatesTest` AC20이 확인)

## 명령어 (backend 폴더에서)

| 목적 | PowerShell (Git Bash는 `./gradlew`) |
|---|---|
| 테스트 | `.\gradlew.bat test` |
| 특정 테스트 | `.\gradlew.bat test --tests "*ConceptControllerTest"` |
| 포맷 | `.\gradlew.bat spotlessApply` |
| 실행 | `.\gradlew.bat bootRun --args="--spring.profiles.active=local"` |

루트에서 `node scripts/verify.mjs be`를 쓰면 포맷 검사와 테스트를 돌리고 실패만 요약해 준다.

- 설정: `application.yml`(공통, PC마다 저장소 밖 `~/.vibenote/.env`를 자동으로 읽음. 옮기는 동안은 루트 `.env`도 읽는다. 키 단위로 합쳐져 같은 키만 `~/.vibenote`가 이긴다, #249), `application-local.yml`(개발용 JWT 키, debug 로그). 테스트는 `IntegrationTestBase`의 `properties`가 우선한다.
- Gradle 실행은 **`JAVA_HOME`(JDK 17 이상)** 을 쓰고, 컴파일·테스트는 **Java 21 toolchain**으로 한다. JDK 21이 없으면 첫 빌드 때 Gradle(foojay resolver)이 `~/.gradle/jdks`에 자동으로 받는다. PATH의 `java`가 8이어도 상관없다. 설정 방법은 `docs/환경설정.md`.
- STS에서는 Installed JREs에 **JDK 21**을 추가하고 프로젝트 JRE로 지정한다.
