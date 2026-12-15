# UC-3 분석 입력·스택: 레이어 고루 넣기·import 줄 빼기·스택 감지 확장·개요 빌드 요약

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #511) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | UC-3 (로드맵 트랙 6 사용자점검, 12/16~12/17) |
| 우선순위 | 동결 예외 (12-13 사용자 점검, 기획서 7.9절) |
| 영역 오너 | A 김동환 (분석 파이프라인·프롬프트·면접. 공통 파일 없음) |
| 관련 필수 요구사항 | AI 코드 분석(F-05~F-07), 개념 추출(F-08), 퀴즈(F-14), 면접 질문(I-1) |
| 의존 spec | UC-2 퀴즈 신뢰(근거 인용·줄 번호, 같은 파일을 고쳐 UC-2 브랜치에서 갈라짐), F-26a·F-26b 선별, WP-4 AC25 스택 감지, WP-5 AC32 중점, I-1a 면접 입력, EV-3 v3 |
| 관련 이슈 | #486 (구현 PR `Closes #486`) |
| 승인 | 김동환 2026-12-14 ("uc-2, uc-3를 머지전까지 진행해" — 점검 문서 4절 UC-3 항목을 범위로 하고, 결정이 필요한 곳은 1.1절 기본값으로 진행. UC-2·UC-6 승인과 같은 방식) |

## 1. 목적

12-13 사용자 점검(`docs/점검/2026-12-13-사용자점검.md` 3.1절)에서 분석 입력 쪽 문제를 찾았다. 모델 탓이 아니라 입력 구성 탓이다.
- 개념 6개의 근거가 모두 `ArticleApi.java`, 퀴즈 7문항이 모두 컨트롤러, 면접도 컨트롤러 위주였다. 선별 파일이 layer 순(CONTROLLER 먼저)으로 저장되고, 개념·퀴즈 입력이 앞에서부터 파일당 3,000자씩 넣다가 예산이 차면 멈춘다. 면접은 개요 readingOrder(컨트롤러 위주)를 먼저 넣는다.
- 개요 기술 스택이 "MySQL"(실제 SQLite)이었고 GraphQL(DGS)·Flyway가 빠졌다. 스택 감지가 spring-boot·mybatis·data-jpa만 보고, `build.gradle`·`application.properties`가 30개 선별에 못 들며, 개요 프롬프트 예시와 "빌드 파일이 목록에 없으면" 규칙이 사전 지식 DB를 허용했다.

### 1.1 정한 것 (12-14 기본값)

1. **Q1 레이어 라운드로빈**: 개념·퀴즈 입력은 코드를 넣는 순서만 layer 라운드로빈(layer 선언 순서 CONTROLLER → SERVICE → MAPPER → VUE → JS → CONFIG → DOMAIN → OTHER, 각 layer 안은 원래 순서)으로 바꾼다. 파일 번호·파일 목록은 그대로(원래 순서의 번호). 예산을 넘는 파일은 건너뛰고 다음 파일을 본다(멈추지 않음). 코드 구획은 넣은 파일을 번호 순으로 둔다.
2. **Q2 import 줄 빼기**: 개념·퀴즈·면접 코드 구획에서 `package`·`import` 한 줄 문장(Java·Kotlin `package a.b;`/`import a.b.C;`/`import static …`, JS·TS 한 줄 `import … from '…'`·`import '…'`)을 뺀다. 줄 번호는 원문 번호를 그대로 둔다 (`numberLines` 뒤에 거른다). 여러 줄 import는 그대로 둔다. 파일 설명(FILE)·개요 코드는 바꾸지 않는다.
3. **Q3 파일당 상한**: 개념은 같은 파일(`fileNo`)에 연결 3개까지, 퀴즈는 같은 근거 파일(`evidence.fileNo`)에 2문항까지 (코드에 넣은 파일이 적어 그대로면 최대 개수를 채울 수 없으면 `⌈최대 개수 / 파일 수⌉`까지: 파일 1개면 상한 없음, 5개 이상이면 2개). mock은 근거를 코드 구획의 파일에 돌아가며 붙인다. 넘는 항목은 버린다(개념은 파일 없는 항목은 세지 않음). 퀴즈는 버린 뒤 최소 개수보다 적으면 기존처럼 형식 오류로 재시도한다. 프롬프트에 같은 규칙을 적는다 (퀴즈 프롬프트의 파일당 문항 수는 `{{perFileMax}}`로 파서 상한과 같은 값을 넣는다, PR #511 Codex 리뷰).
4. **Q4 스택 감지 확장**: 빌드 파일·`package.json`에 더해 `application*.yml|yaml|properties`를 본다.
   - DB: 빌드 의존성(`mysql-connector`·`postgresql`·`sqlite-jdbc`·`mariadb-java-client`·`h2database`·`ojdbc`·`mssql-jdbc`·`mongodb`), 설정 `jdbc:(\w+)`(mysql·postgresql·sqlite·mariadb·h2·oracle·sqlserver), `package.json`(`mysql2`·`mysql`·`pg`·`sqlite3`·`better-sqlite3`·`mongoose`·`mongodb`)
   - 도구: Flyway(`flyway`), Liquibase(`liquibase`), GraphQL(DGS)(`graphql-dgs`·`com.netflix.graphql.dgs`), GraphQL(`spring-boot-starter-graphql`·`spring-graphql`, `package.json` `graphql`), Spring Security(`spring-boot-starter-security`), JWT(`jjwt`·`java-jwt`·`nimbus-jose-jwt`, `package.json` `jsonwebtoken`)
   - 테스트 범위는 보지 않는다 (리뷰 반영): Gradle `test*`·`androidTest*` 설정 줄(여는 괄호 뒤 여러 줄에 걸친 것 포함, PR #511 Codex 리뷰), Maven `<scope>test</scope>` 의존성, 테스트 폴더의 설정 파일(`src/test/resources/application.yml` 등), 설정의 주석 줄(`#`·`!`)과 줄 끝 YAML 주석 (PR #511 Codex 리뷰). 테스트 전용 H2·Testcontainers를 프로젝트 DB로 잡지 않게 한다
   - 요약 문장은 "{백엔드 이름들} 백엔드와 {프런트} 프런트, DB {DB 이름들}" (없는 부분은 뺀다). `stack_summary` 열(200자)을 넘지 않게 200자에서 자른다.
5. **Q5 개요 빌드·설정 요약**: 개요 입력에 "빌드·설정 요약" 구획(1,500자 상한)을 고정으로 넣는다. 인덱스 전체(키를 가린 원문)에서 만든다.
   - 빌드 파일: 경로와 의존성 이름(Gradle `group:artifact` 따옴표 좌표의 artifact, Maven `<artifactId>`), `package.json`: 경로와 dependencies·devDependencies 이름
   - 설정 파일: 경로와 `jdbc:<종류>`(뒤 주소·계정은 버림), `driver-class-name`·`dialect`·`database-platform` 줄. 값에 `password`·`secret`·`key`·`token`·`credential`이 든 줄은 넣지 않는다
   - 감지한 스택 이름 줄, 읽지 않은 파일 확장자(`analyses.unsupported_extensions`, 예: `.graphqls 3개`) 줄 (Q8 뒷부분)
   - 하나도 없으면 "(빌드·설정 파일 없음)"
6. **Q6 techStack 병합**: 개요 응답의 `techStack` 앞에 감지 이름(백엔드·프런트·DB·도구 순)을 넣고 모델 항목을 대소문자 무시로 중복 제거해 이어 붙인다 (10개 상한 그대로). 감지된 DB가 있으면 모델이 쓴 다른 DB 이름(위 Q4 DB 목록과 Oracle·SQL Server·MongoDB·Redis 제외한 관계형 이름)을 뺀다. 감지된 DB가 없으면 모델 항목을 그대로 둔다.
7. **Q7 개요 프롬프트**: `techStack` 예시를 `["<빌드·설정 요약이나 코드에서 확인한 기술>"]` 자리표시자로 바꾸고, 규칙을 "빌드·설정 요약이나 코드에서 직접 확인한 것만. 요약에 DB가 없으면 DB 이름을 쓰지 않는다"로 바꾼다. 세 수준 모두.
8. **Q8 선별 고정석**: 선별에서 빌드 파일(`build.gradle`·`build.gradle.kts`·`pom.xml`) 1개와 설정 파일(`application*.yml|yaml|properties`) 1개를 점수와 상관없이 먼저 고른다 (있을 때, 각각 점수 높은 것·같으면 경로 순, 총 2석). config 상한(`maxConfig`)과 쪽별 몫(백엔드)에 센다.
9. **Q13 개념 근거 범위**: 개념 `lineHint`(`L12` 또는 `L12-L20`)가 그 파일에서 모델이 본 줄 번호 범위(잘린 뒤 보이는 마지막 줄 번호 이하, 시작 ≤ 끝)를 벗어나면 `lineHint`만 null로 둔다 (개념 연결은 유지). 면접 근거 검증과 같은 방식.
10. **Q14 면접 레이어 분산**: 면접 입력 파일 순서(`InterviewPrompts.order`)를 readingOrder 먼저가 아니라 layer 라운드로빈으로 바꾼다. 각 layer 안은 readingOrder 순 → 중요도 내림차순 → id 순. 면접 프롬프트에 "질문의 근거 파일이 한 레이어에 몰리지 않게 한다" 규칙을 넣는다.

## 2. 수용 기준

- [x] **AC1** (Q1) 개념 입력: CONTROLLER 3개(각 예산의 40%)·SERVICE 1개·MAPPER 1개가 id 순으로 있으면 코드 구획에 CONTROLLER 1·SERVICE·MAPPER가 들어가고, 파일 목록 번호는 원래 순서 그대로다
- [x] **AC2** (Q1) 퀴즈 입력도 AC1과 같다. 근거 원문(`sources`)의 키는 원래 파일 번호다
- [x] **AC3** (Q1) 예산을 넘는 큰 파일 뒤의 작은 파일도 들어간다 (멈추지 않음)
- [x] **AC4** (Q2) Java `package`·`import`·`import static` 줄과 JS 한 줄 import가 개념·퀴즈·면접 코드 구획에서 빠지고, 나머지 줄은 원문 줄 번호 그대로다 (`3: public class A`)
- [x] **AC5** (Q3) 개념 응답에서 같은 `fileNo` 4번째 연결은 버린다. 퀴즈 응답에서 같은 `evidence.fileNo` 3번째 문항은 버린다
- [x] **AC6** (Q4) `build.gradle`에 `org.xerial:sqlite-jdbc`·`com.netflix.graphql.dgs`·`flyway-core`·`spring-boot-starter-security`·`io.jsonwebtoken:jjwt-api`가 있으면 요약에 SQLite·GraphQL(DGS)·Flyway·Spring Security·JWT가 들어간다
- [x] **AC7** (Q4) `application.properties`의 `spring.datasource.url=jdbc:postgresql://…`이면 DB PostgreSQL. `package.json` `pg`·`jsonwebtoken`·`graphql`도 감지한다. 요약은 200자를 넘지 않는다
- [x] **AC8** (Q5) 개요 프롬프트에 빌드·설정 요약 구획이 있고, 의존성 이름·`jdbc:sqlite`·읽지 않은 확장자가 들어간다. 비밀번호 줄과 jdbc 주소 뒤쪽은 들어가지 않는다. 1,500자를 넘지 않는다
- [x] **AC9** (Q6) 감지 DB가 SQLite인데 모델 `techStack`이 `["Spring Boot","MySQL"]`이면 저장되는 값은 감지 이름 먼저, MySQL 없음. 감지 DB가 없으면 모델 DB 이름을 그대로 둔다
- [x] **AC10** (Q7) 세 수준 개요 프롬프트에 `["Spring Boot", "MyBatis"]` 예시와 "빌드·설정 파일이 목록에 없으면" 문구가 없고, 빌드·설정 요약 자리표시자가 채워진다
- [x] **AC11** (Q8) 점수가 낮은 `build.gradle`·`application.yml`이 선별 상한 안에 든다. 빌드·설정 파일이 없으면 기존 선별과 같다
- [x] **AC12** (Q13) 개념 `lineHint`가 보이는 마지막 줄 번호를 넘거나 시작 > 끝이면 null, 범위 안이면 그대로
- [x] **AC13** (Q14) readingOrder가 컨트롤러뿐이어도 면접 입력 파일 순서가 layer 라운드로빈이다. 면접 프롬프트에 레이어 분산 규칙이 있다
- [x] **AC14** (회귀) mock 전체 분석이 DONE이고 개념·퀴즈·면접이 저장된다 (`MainFixturesTest`, 파이프라인 통합 테스트), 프롬프트 인젝션 회귀 통과

## 3. API 계약

바뀌는 API 없음. `stack_summary`(분석 상세 `stackSummary`)의 문장에 DB·도구가 더 들어간다.

## 4. DB 변경

없음. 분석 조회 열(`AnalysisMapper.xml` `columns`)에 `unsupported_extensions AS unsupported_extensions_json`을 더해 `Analysis.unsupportedExtensionsJson`(JSON 원문)으로 개요에 넘기고, 개요용 인덱스 조회(`findIndexFiles`)가 README에 더해 빌드 파일·`package.json`·`application*` 설정의 원문(키를 가린 것)도 준다.

## 5. 화면

바뀌는 화면 없음. 개요 탭의 감지 스택 배지 글이 길어질 수 있다 (`AnalysisOverviewTab.vue` 그대로).

## 6. LLM

| 단계 | 바뀌는 것 |
|---|---|
| CONCEPT | 코드 순서(Q1)·import 줄(Q2)·파일당 3개 규칙(Q3)·근거 범위(Q13). 출력 스키마 그대로 |
| QUIZ | 코드 순서(Q1)·import 줄(Q2)·파일당 2문항 규칙(Q3). 출력 스키마 그대로 |
| INTERVIEW | 파일 순서(Q14)·import 줄(Q2)·레이어 분산 규칙 |
| OVERVIEW | 빌드·설정 요약 `{{buildSummary}}`(Q5), 예시·규칙(Q7), techStack 병합(Q6). 출력 스키마 그대로 |

Mock fixture는 바꾸지 않는 것을 목표로 한다 (파일당 상한에 걸리면 fixture를 고친다). eval 데이터는 쓰지 않는다.

## 7. 테스트 계획

| AC | 위치 |
|---|---|
| AC1·AC3·AC4·AC12 | `ConceptPromptsTest`, `ConceptResponseParserTest` |
| AC2·AC4·AC5 | `QuizPromptsTest`, `QuizEvidenceTest`(퀴즈 파일당 상한) |
| AC5 | `ConceptResponseParserTest` |
| AC6·AC7 | `StackDetectorTest` |
| AC8·AC10 | `OverviewExplainerTest`(빌드 요약·자리표시자·템플릿), `AnalysisPipelineTest`(인덱스 조회), `PromptTemplatesTest` |
| AC9 | `OverviewExplainerTest` |
| AC11 | `ImportanceRankerTest` |
| AC13·AC4 | `InterviewPromptsTest` |
| AC14 | `MainFixturesTest`, `AnalysisPipelineTest`, `PromptInjectionRegressionTest` |

## 8. 범위 밖

- 파일 설명(FILE)·흐름(FLOW) 입력 순서·import 줄
- 여러 줄 import·`require()` 제거
- 감지 스택을 FE에서 칩 여러 개로 나눠 보이기
- 실호출 확인 (머지 뒤 dev 저장소로 사람이 한 번, 결정로그 12-13)

## 9. 결정 필요

없음 (1.1절 기본값).

## 10. 구현 체크리스트

- [x] Q1·Q2 공통 도우미(`ExplainPrompts.layerRoundRobin`·`numberCodeLines`)와 개념·퀴즈 입력
- [x] Q3 파서 상한·프롬프트
- [x] Q4 StackDetector
- [x] Q5·Q7 개요 빌드 요약·프롬프트
- [x] Q6 techStack 병합
- [x] Q8 선별 고정석
- [x] Q13 개념 근거 범위
- [x] Q14 면접 순서·프롬프트
- [x] 결정로그·산출물 08
- [x] 검증: `verify.mjs be`
