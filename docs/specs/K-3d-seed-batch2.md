# K-3d 시드 2차: 200장 + MySQL 저장본 대조 + Gemini 판정(이번만) + 플래그 목록

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #334) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | K-3d (로드맵 트랙 3 카드, 계획 12/03~12/04 (12-02 K-2b가 일찍 끝나 12/09~12/10에서 당김) → 실제 12/03, 넘겨주기 A→B K-3d 시드 2차 플래그 목록 → SF-2 12/10 → 12/03) |
| 우선순위 | T1 (기획서 7.4b, K-3 200장+) |
| 영역 오너 | A 김동환 (11-26 합의로 K-3 시드 생성·검수 전체가 A. B 김준섭은 플래그 확인·이해도 표본만, SF-2) |
| 관련 필수 요구사항 | 산출물 09 데이터셋(DS-01 출처, DS-05 시드 카드), 산출물 08 생성형 AI 활용(초안 Claude Code ↔ 판정 Gemini, 이번 배치만. K-3b·K-3c는 GMS) |
| 의존 spec | K-3a(①형식·②예제), K-3b·K-3c(③ 출처 대조 러너 `seed-source-v3`·이해도 표본), SF-1(고친 카드 36장·작성 지침, 부록 C), K-2a(카드 frontmatter `ncs:`·카테고리 기본 연결). 받는 쪽: SF-2(`docs/specs/SF-2-seed-review-batch2.md`, B 브랜치, APPROVED 12-02) |
| 관련 이슈 | #280 MySQL 매뉴얼 403 대조 방법 (이 spec에서 닫는다, AC5) |
| 승인 | 김동환 2026-12-03 |

## 1. 목적

K-3의 마지막 시드 배치다. 시드를 145장에서 200장으로 늘리고, 새 6종(database·javascript·tooling·typescript·react·cs)을 12장 바닥까지 채운다. SF-1이 넘긴 것(고친 카드 36장, ✕ 다시 쓰기 4장, 작성 지침 8유형)도 반영한다.
판정 대상은 약 104장이다. GMS로 하면 약 7,500 크레딧(20% 여유를 두면 9,000)이 드는데, A 키 잔여는 약 7,129(11-30 기준)이고 12/09 18:00에 만료된다. 그래서 **이번 배치만 판정 공급자를 Gemini**(김동환 결제 Tier 1, `gemini-3.5-flash-lite`)로 바꾼다. 비용은 몇 달러 이하로 예상한다. 판정기는 초안을 쓴 Claude와 다른 계열이어야 한다는 원칙(11-26)은 그대로 지킨다. 크레딧 제약이 없으므로 대상 104장을 모두 판정하고, A가 한 번 고친 카드만 다시 판정하는 K-3c 방식을 쓴다. 남은 플래그는 SF-2에 넘긴다 (12-03 사용자 선택, 9절).

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다 (`K3d_AC1_…`, node:test는 `K3d_AC1_…`). 네트워크·LLM이 필요한 실행(AC7)은 사람이 요청할 때만 `prompt-evaluator`로 한다. CI·git hook 테스트는 K-3b·K-3c처럼 가짜 LLM, 로컬 HTTP 서버, 임시 폴더로 돈다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 시드 145장 | 55장을 더하면 | 200장이 된다. database·javascript·tooling·typescript·react·cs는 각 12장(+3씩, 18장)이고, 나머지 37장은 dev 저장소(DS-02-01~03)에서 코드 등장 빈도(import·어노테이션·설정 키·빌드 파일·SQL 키워드)가 높은 순으로 고른다. 빈도가 비슷하면 **카드가 0건인 개발 NCS 능력단위**(부록 B)를 채우는 주제를 먼저 고른다. 모든 카테고리가 12장 이상이다. 부록 A 후보 표에는 이름·카테고리·난이도·빈도 근거·NCS 연결이 있다. 기존 카드와 이름이 겹치지 않고 ① 이름 중복·비슷한 요약 검사를 통과한다. **eval 분할(DS-02-05~10·DS-03·DS-04)은 읽지 않는다** (절대 규칙 11) |
| AC2 | 새 55장 | 원고를 쓰면 | 카드마다 공통 `summary`·`body`와 수준별 6칸(`summary-*` 300자 이하, `body-*` 10,000자 이하)이 비지 않는다 (K-3c AC8 기준, 기획서 6.1절 수준 기준표). 200장 모두 ① 오류·6칸 경고가 0이고 ② 예제 오류도 0이다. SF-1 부록 C (3) 작성 지침 8유형을 따른다: 빈도 주장 금지, 권고형 표현, reference 밖 라이브러리 사실 금지, 문서가 드는 이유 그대로 쓰기·주어 생략 금지, 일반화에 예외 함께 적기, senior 되풀이 금지, beginner 용어 풀이, 예제 = 본문 |
| AC3 | 작성 지침 1유형 (근거 없는 빈도 주장) | `seed-check`를 실행하면 | ① 형식 검사가 "AI 코드에 흔하다"류 표현, 즉 AI를 주어로 한 빈도 주장(`AI[^.\n]{0,40}(흔하|흔한|흔히|자주|습관)`, 한 문장·한 줄 안)이 있는 절을 **경고** `① 빈도 주장: <절>`로 알린다. "자주 쓰인다"처럼 AI와 상관없는 사용 빈도 표현과 예제 코드는 잡지 않는다. 오류가 아니므로 CI 판정은 바뀌지 않는다. 200장 모두 이 경고가 0이다 (12-03 구현 때 기존 카드 4장이 걸려 고친다: mybatis/mybatis-test·mybatis/dynamic-sql·typescript/type-assertion·web/bean-validation, 1회차 판정 대상에 넣는다. 범위를 넓히면 기존 카드 beginner 절 약 17장이 더 걸리는데 판정이 최신이라 #333으로 넘김) (12-04 K-3e #333: 같은 문장 120자로 넓히고 인라인 코드 안 마침표는 경계로 보지 않으며 영어 단어 속 AI는 빼고, AI가 든 소제목(`## AI 코드에서 보이는 모습`) 아래 본문의 빈도 낱말도 잡는다. `scripts/lib/seed/format.mjs` `hasFrequencyClaim`) |
| AC4 | 새 카드의 NCS 연결 | `seed-build`로 생성본을 만들면 | 새 카드는 frontmatter `ncs:`나 카테고리 기본 연결로 능력단위가 1개 이상 연결되고, `seed-build --check`를 통과한다 (K-2a AC2). PR 본문에 개발 NCS 세분류 4종(응용SW·DB·보안·IT테스트)에서 카드가 0건인 능력단위 수를 전·후로 적는다 (12-03 기준 43, 부록 B). 목표는 8개 이상 줄이는 것이다 |
| AC5 | reference가 HTTP **403**을 주는 카드 (dev.mysql.com, #280) | 러너가 페이지를 받을 때 사람이 브라우저로 저장한 파일 `.harness/seed-source/saved/<host>/<URL 경로>`가 있으면 (예: `saved/dev.mysql.com/doc/refman/8.4/en/join.html`) | 그 파일을 원래 URL 기준으로 같은 방식(jsoup 본문 추출, 단락 고르기)으로 읽고 `open.via = "saved"`를 남긴다 (`-Pjudge=none` 포함). 403이 아닌 실패(404·네트워크·허용 목록 밖)이거나 저장본이 없으면 지금처럼 열림 실패다. UA는 바꾸지 않는다. `seed-check`는 저장본으로 연 카드 수를 요약에 보이고, 플래그 목록에 `(저장본)`을 붙인다. `.harness/`는 커밋하지 않는다. 사람이 할 일(저장할 URL 목록과 저장 방법 "웹페이지, HTML만")은 PR 본문과 9절에 있다 |
| AC6 | 판정 공급자·카드 순서 | `-Pjudge=gemini`, `-Pcards=<category/slug,…>`를 주면 | ① `-Pjudge`는 `gms`(기본)·`gemini`·`none`을 받는다. `gemini`이면 `LLM_PROVIDER` 검사 대신 `GEMINI_API_KEY`가 있는지 보고(없으면 건너뜀), `llm.gemini.model`로 판정하며, 결과의 `model`·`respondedModel`에 Gemini 모델이 남는다. GMS `key-info`는 부르지 않는다. 프롬프트·나눠 판정(최대 30문장)·검증·재질문은 GMS와 같다. Gemini는 출력 스키마를 강제하지 않으므로(JSON 형식만 지정) 스키마 검증 실패도 기존 재질문 경로로 간다 ② `-Pcards`를 주면 그 목록만 **주어진 순서대로** 판정하고, `-Plimit=N`과 함께 주면 앞에서부터 N장만 판정한다. 목록에 없는 경로는 시작 전에 오류로 멈춘다. `-Pjudge=gemini`는 거르기(`-Pcards`·`-Pcard`·`-Pcategory`) 없는 전체 실행을 시작 전에 막는다 (러너는 저장된 판정 모델이 다르면 다시 판정하므로, 거르지 않으면 200장 전부를 결제 키로 판정한다) ③ 다 끝나면 장수·호출 수·입력/출력 토큰 합계를 출력한다. 기존 `-Pcard`·`-Pcategory`는 그대로 동작한다 |
| AC7 | 원고(AC1~AC4)와 SF-1 ✕·△ 수정(AC9)이 끝났을 때 | 사람이 요청해 Gemini로 판정하면 (1회차) | ① **보정**: K-3c에서 gpt-4.1-mini가 판정한 카드 5장(플래그 2·통과 3, 카테고리 섞음)을 Gemini로 판정해 문장 판정 일치율과 플래그 일치를 보고한다. 결과는 커밋하지 않고(`-Pforce`로 덮인 파일은 되돌림) PR 본문에만 적는다. 판정 실패가 2장 이상이거나 일치율이 70% 미만이면 멈추고 사람에게 묻는다 ② **시범**: 대상 중 5장(저장본 MySQL 카드 1장 포함)으로 토큰을 재고 1회차 전체 예상 토큰·비용을 보고한다 ③ 사람이 승인하면 **대상 약 104장**을 판정한다 (9절 표). 대상은 새 55장, ✕ 다시 쓴 4장, △ 3장, paging, 저장본 database 9장, 핸드북이 바뀐 TS 2장, SF-1이 고친 나머지 30장이다. 결과(`source-check.json`)를 커밋한다. PR 본문에 열림 실패(저장본 수 포함), 판정 실패, 플래그 수, 문장 분포(ADVICE 포함), 호출 수, 토큰, 비용(요금표 단가 × 토큰)을 적는다 |
| AC8 | 1회차 플래그 카드 | A가 한 번 고치면 | 어긋난 문장 중 판정기 오판(SF-1 부록 C "판정기 오판 참고" 유형, 판정 이유가 카드와 같은 말을 함, 근거 단락이 카드를 지지함)은 고치지 않고 "오판 추정"으로 적는다. 실제로 어긋난 문장은 근거 단락에 맞게 고치거나 지운다. 근거 없는 사실 문장은 문서에 있는 내용으로 고치거나, 지우거나, 권고형으로 바꾼다. 링크만 출처(MySQL·Gradle·Pro Git)는 단락 문장을 옮기지 않는다. 수정은 **한 번만** 한다. 그다음 **고친 카드만 Gemini로 다시 판정**한다(2회차, `-Pcards`). 2회차 뒤 남은 플래그는 고치지 않고 넘긴다. 고친 문장은 부록 C-2에 카드·절·문장 번호·"전 → 후" 요지·근거 단락 번호(또는 URL)로 남기고, PR 본문에 1회차 → 2회차 플래그 수 변화를 적는다 |
| AC9 | SF-1 부록 C (2) | 넘겨받은 것을 반영하면 | ① ✕ 4장을 다시 쓴다: web/filter-interceptor(필터·인터셉터 구분과 호출 순서 Filter → DispatcherServlet → preHandle → postHandle → afterCompletion, 예제 짝 맞추기), cs/dns(junior 실제 이름 A·CNAME·TTL·`dig`, senior 되풀이 제거, 예제와 본문 맞추기), mybatis/n-plus-one(예제 해법과 본문 해법 일치), vue/composables(예제를 본문 `useFetch(url)`·`toValue`·`watchEffect`에 맞춤). ② △ 3절을 고친다: javascript/es-modules·react/react-props body-senior 되풀이 제거, spring/testcontainers body-junior neo4j 코드를 MySQL 예제와 맞춤. ③ mybatis/paging reference를 `https://mybatis.org/mybatis-3/ko/sqlmap-xml.html`로 바꾸고 새 페이지 기준으로 맞춘다 (403에서 빠짐). 다시 쓴 절은 reference 근거 안에서만 쓴다 |
| AC10 | 200장과 판정 결과 | `seed-build`·`seed-check --be`·`SeedConceptsTest`를 돌리면 | `R__seed_concepts.sql`·`R__seed_ncs_units.sql`이 200장으로 다시 만들어지고 `seed-build --check` 통과, ①② 오류 0, `SeedConceptsTest`(200장, 카테고리별 12장 이상, 6칸 NULL 없음)가 통과한다. 2회차 뒤 `seed-check` 낡음은 0이다 (남으면 카드와 이유를 부록 C-3에 적는다) |
| AC11 | K-3d 머지 (넘겨주기 A→B → SF-2) | PR을 올리면 | 부록 C에 SF-2 AC1이 쓰는 숫자가 있다: **2차 새 카드 / SF-1 고친 카드 / SF-1 ✕ 4장**으로 나눈 플래그 묶음(①어긋남 ②근거 없음 ③판정 실패 ④열림 실패)별 장수, C-1 남은 플래그 목록(오판 추정 표시, 판정 모델 표시: 145장 중 K-3d가 다시 판정하지 않은 카드는 gpt-4.1-mini, 나머지는 Gemini), C-2 A가 고친 문장, C-3 판정 결과가 없는 카드와 이유, 이해도 표본 수(`seed-check` 보고서). PR 본문 "B 확인 방법"에 `node scripts/seed-check.mjs --be` → (근거 발췌가 필요하면) `./gradlew seedSource -Pjudge=none` → 다시 `seed-check` 순서가 있고, MySQL 근거를 보려면 같은 저장본이 필요하다는 것도 적는다. @JoonseobKim을 멘션한다. 산출물 09 DS-01(저장본 대조 방식)·DS-05(200장, 판정 결과, 판정 모델 두 종류), 08(출처 대조 판정 공급자 Gemini 임시 전환·토큰·비용·보정 결과·AI 활용 사례)을 고친다 |

## 3. API 계약

없음 (API·openapi.json 변경 없음).

## 4. DB 변경

- Flyway: 없음. `R__seed_concepts.sql`·`R__seed_ncs_units.sql`만 생성기로 다시 만든다 (반복 마이그레이션, 200장).
- 사용 테이블: `concepts`, `concept_ncs_units` (시드 upsert 규칙은 결정로그 11-18·11-20·11-23 그대로)

### `source-check.json` 변경

- `open.via`: `"saved"`(사람 저장본으로 읽음) 또는 없음(직접 받음). 형식 `version` 1과 `promptVersion` `seed-source-v3`은 그대로다 (필드 추가뿐이고 프롬프트·나눠 판정이 같아 기존 gpt-4.1-mini 결과도 유효하다)
- `model`·`respondedModel`: K-3d가 판정한 카드는 Gemini 모델 이름 (기존 필드, 값만 다름). BE 러너는 저장된 모델이 실행 모델과 다르면 다시 판정 대상으로 보므로(K-3b), K-3d의 Gemini 실행은 `-Pcards`로 대상만 넘긴다(AC6 가드). 같은 이유로 K-3d 뒤 GMS 전체 실행은 Gemini 판정 110장을 모두 다시 판정하므로(가드 없음) GMS도 `-Pcards`로 실행한다 (리뷰 지적, backend/CLAUDE.md·prompt-evaluator에 적음). `seed-check`(Node)는 모델을 보지 않으므로 gpt-4.1-mini 결과가 낡음으로 보이지 않는다

## 5. 프론트엔드

화면 변경 없음 (카드 목록·상세·NCS 화면은 내용만 늘어난다).

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 단계 | `SEED_SOURCE` (K-3b 그대로, 수동 러너 전용) |
| 공급자·모델 | **이번 배치만 Gemini** `gemini-3.5-flash-lite` (`llm.gemini.model`, 김동환 결제 Tier 1, 결정로그 12-01·12-03). 초안을 쓴 Claude Code와 다른 계열. 기본값은 GMS `gpt-4.1-mini` 그대로이고, 다음 판정 항목이 생기면 그때 공급자를 다시 정한다 |
| 프롬프트 | `backend/src/test/resources/seedsource/judge.md` `seed-source-v3` **그대로** (나눠 판정, 최대 30문장). 바꾸지 않으므로 기존 판정 결과는 다시 판정 대상이 아니다 |
| 출력 스키마·Mock | 스키마·Mock 변경 없음. Gemini 호출은 `responseMimeType: application/json`만 지정하고 스키마는 강제하지 않는다. 형식 오류는 `SourceJudge` 검증·재질문이 받는다 (AC7 ① 보정에서 실패율 확인) |
| 비용 | K-3c 2회차 실측 장당 입력 약 9,150·출력 약 2,290 토큰. 1회차 약 104장 ≈ 입력 0.95M·출력 0.24M, 2회차(고친 카드, 1회차 플래그의 약 40%로 가정) ≈ 그 40%. 보정·시범 10장 포함 **몇 달러 이하로 예상**한다 (정확한 단가는 구현 때 AI Studio 요금표로 확인해 PR에 적는다). 시범 예상이 10달러를 넘으면 멈추고 묻는다. Tier 1 한도(RPM 4K·TPM 4M)는 문제가 되지 않는다. GMS 크레딧은 쓰지 않는다 |
| 초안 | 카드·수준별 절은 Claude Code가 쓴다 (판정과 다른 모델). 카테고리별 서브에이전트로 나눠 쓰고 SF-1 작성 지침을 프롬프트에 넣는다. eval 데이터를 쓰지 않는다 |
| 보안 | K-3b 그대로 (페이지 본문은 외부 입력, 구분자·지시 무시·스키마·번호 검증, 키 미출력). 저장본도 같은 외부 입력으로 다룬다 |

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `SeedConceptsTest#K3d_AC1_*` (200장, 카테고리별 12장 이상, 6칸 NULL 없음), `node scripts/seed-check.mjs` ①② 오류·6칸 경고 0 | BE 통합 + CI |
| AC3 | `scripts/test/seed-check.test.mjs#K3d_AC3_*` (빈도 주장 패턴 경고, 비슷하지만 걸리면 안 되는 문장, 오류 아님) | node:test |
| AC4 | `seed-ncs.test.mjs`·`seed-build --check` (기존), PR 본문 0건 능력단위 전·후 | node:test + 리뷰 |
| AC5 | `PageFetcherTest`·`SourceCheckJobTest#K3d_AC5_*` (403이면 저장본, 404는 저장본을 쓰지 않음, 저장본 없음 = 열림 실패, `via` 저장, judge=none), `seed-check.test.mjs#K3d_AC5_*` (저장본 수, `(저장본)` 표시) | BE 단위 + node:test |
| AC6 | `SeedSourceSettingsTest#K3d_AC6_*` (`judge=gemini` 허용·공급자 검사 건너뜀·모르는 값 오류, `cards` 파싱·없는 경로 오류), `SourceCheckJobTest#K3d_AC6_*` (순서, limit, 토큰 합계, 가짜 LLM의 모델 이름이 결과에 남음) | BE 단위 |
| AC7·AC8 | 사람 요청 후 `prompt-evaluator`로 보정 5장 → 시범 5장 → 1회차 약 104장 → A 수정 → 2회차(고친 카드), `source-check.json` 커밋, PR 본문 합계·보정 결과 | 수동 (Gemini) |
| AC8·AC9 | 부록 C-2 행 수 = 고친 문장 수, ✕·△ 절 대조 | 리뷰 (`reviewer`) |
| AC10 | `seed-build --check`, `seed-check --be`, `SeedConceptsTest`, CI | node:test + BE 통합 + CI |
| AC11 | 부록 C, PR 본문 "B 확인 방법", 09·08 | 리뷰 |

## 8. 범위 밖

- 2회차 뒤 남은 플래그를 다시 고치는 일 (SF-2)
- 판정 방식(`seed-source-v3`)·프롬프트 변경, 문장 단위 재판정, CI에서 판정 실행
- K-3d가 다시 판정하지 않는 기존 카드(약 41장, gpt-4.1-mini 결과)를 Gemini로 다시 판정해 판정기를 하나로 맞추는 일
- 사람 확인·이해도 평가 (SF-2, B)
- K-3c "플래그 밖 참고" reference 재검토 9장 (java/generics·web/filter-interceptor(✕ 다시 쓰기는 AC9에서 함)·spring/flyway·typescript/unknown-never·tooling/package-lock·vue/computed-watch·cs/dns(AC9)·security/jwt·spring/transactional-event-listener). reference를 바꾸면 다시 판정해야 해서 크레딧 밖이다. follow-up #332 (12-03, dns·filter-interceptor는 AC9로 다시 썼지만 reference 한계가 남아 함께 넣음)
- SW아키텍처·UI/UX 기획 능력단위용 카드 (코드 개념 카드 주제가 아님)
- 카드 화면·API 변경, 관리자 판정 표시(S-1) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)
- 200장을 넘는 추가 (기능 동결 전 T1은 200장+이고, 200에서 멈춘다)

## 9. 결정 필요

- (정함, 12-02·12-03 사용자 선택) ① **이번 배치만 판정을 Gemini로**: GMS 크레딧(잔여 약 7,129, 12/09 만료)이 대상 약 104장(예상 약 7,500, 여유 포함 9,000)에 모자라다. 처음에는 GMS 안에서 우선순위대로 판정하고 남는 카드는 판정 낡음으로 넘기기로 했다가, 12-03에 Gemini(김동환 결제, 몇 달러)로 바꿨다. 기본 공급자는 GMS 그대로다 ② **A가 한 번 고친 뒤 고친 카드만 다시 판정**한다 (K-3c 방식. 12-02에 "재판정 안 함"을 고른 이유는 크레딧이었다) ③ **#280은 사람이 저장한 HTML**: 403일 때만 저장본을 읽는다. UA는 위장하지 않는다. paging은 reference를 MyBatis로 바꿔 403에서 뺀다 ④ **37장 = 빈도순 + NCS 빈칸**. 결정로그 12-03 행. 기각: GMS 먼저 쓰고 모자란 것만 Gemini(한 배치에 판정기 두 개), GMS만(2군 일부 미판정), Ollama(이 PC 구동 미확인, 로컬 모델 품질)
- 판정기가 둘이 된다: 145장 중 K-3d가 다시 판정하지 않는 약 41장은 gpt-4.1-mini 결과로 남는다. 보정(AC7 ①)으로 두 판정기의 일치 정도를 PR과 09에 적고, SF-2·발표 자료는 플래그 목록의 판정 모델 표시(AC11)로 구분한다.
- 1회차 판정 대상 (약 104장):

| 묶음 | 카드 | 장수 |
|---|---|---|
| 이 PR이 쓰거나 바꾼 카드 | 새 55장 · ✕ 다시 쓰기 4장(filter-interceptor·dns·n-plus-one·composables) · △ 3장(es-modules·react-props·testcontainers) · mybatis/paging(reference 교체) | 63 |
| 저장본 MySQL | database 기존 9장 (SF-1이 고친 isolation-level·group-by-aggregate 포함. 새 3장은 위에 포함) | 9 |
| 핸드북 단락이 바뀐 카드 | typescript/everyday-types·type-assertion (SF-1 부록 C (2)) | 2 |
| SF-1이 고친 나머지 | custom-hook · cors · race-condition · utf8-unicode · optional-chaining-nullish · logging · transaction-propagation · rest-http-methods · base64 · authentication-authorization · csrf · exception-handling · method-security · oauth2-login · security-filter-chain · session-management · configuration-properties · layered-architecture · transactional · jackson-json · multipart-upload · spring-boot-test · completable-future · pattern-matching-switch · generated-keys · component-scan · git-branch-merge · mapped-types · ts-generics · computed-watch | 30 |

- **SF-2와의 관계**: SF-2 spec(B, APPROVED 12-02) 9절 위험 ①은 "GMS 키 잔여 약 400이라 K-3d가 ③을 못 할 수 있다"를 전제로 AC2(③ 없는 카드는 직접 읽기·표본 30%)를 두었다. 400은 EV-1r·EV-2에 쓴 B 키다. Gemini로 바꿔 판정 결과가 없는 카드는 열림 실패·판정 실패만 남으므로 SF-2 AC2의 대상이 줄어든다. PR에서 @JoonseobKim에게 알린다.
- **저장본 (#280)**: database 14장(기존 9 + 새 5)의 reference URL을 `.harness/seed-source/saved/dev.mysql.com/<URL 경로>`에 저장한다. 계획은 사람이 브라우저로 저장하는 것이었으나, **12-03 사용자 지시로 Claude가 curl 기본 UA(`curl/8.22.0`, 브라우저 흉내 없음)로 2초 간격 저장**했다 (14페이지, robots.txt는 `/doc/` 허용, 이 UA에는 200). 러너 UA(`VibeNote-seed-source-check/1.0`)는 여전히 403이고 러너는 바꾸지 않는다. 목록은 `.harness/k3d/mysql-urls.txt`. B도 근거 발췌를 보려면 같은 저장이 필요하다 (AC11, 브라우저 저장 또는 같은 curl 명령).
- **넘겨주는 시점**: 로드맵은 12/10 A→B(SF-2 12/10~12/11, B 행)다. K-3d가 12/04에 머지되면 `/pr-review` 10단계에서 넘겨주는 시점 행을 머지일로 고치고, SF-2 행은 B가 정한다 (PR에서 @JoonseobKim).
- 위험 ① 분량: 새 55장 × (공통 2 + 6칸)과 ✕ 4장을 12/03 하루에 써야 12/04에 판정·수정·재판정·PR을 할 수 있다. 카테고리별 서브에이전트로 나눠 쓴다. 12/03 밤까지 원고가 끝나지 않으면 사용자에게 알린다. 그때는 12/05로 하루 미루거나(GMS 만료와 무관해짐) 남은 카드의 수준별 본문을 요약만으로 줄인다 (기획서 7.4b "동결 때 남은 건 요약만").
- 위험 ② Gemini 판정 품질: 스키마를 강제하지 않고, gpt-4.1-mini와 기준이 다를 수 있다. AC7 ① 보정이 기준(판정 실패 2장 이상 또는 일치율 70% 미만)에 걸리면 멈추고 묻는다. 그때는 프롬프트를 바꾸지 않고(판정 방식 버전이 올라 전부 다시 판정해야 함) 모델(`GEMINI_MODEL`)을 바꾸거나 GMS 우선순위안으로 되돌리는 것 중에서 고른다.
- 알림: `data/datasets.json`·산출물 09가 공통이면 PR에서 @JoonseobKim을 멘션한다 (`node scripts/owners.mjs --diff origin/develop`).

## 10. 구현 체크리스트

- [x] 브랜치 `feature/K-3d-seed-batch2`
- [x] spec 승인 (12-03)
- [ ] Flyway 마이그레이션 (없음)
- [x] AC3·AC5·AC6 실패 테스트 (red) → 구현 (green) (12-03, PageFetcherTest AC2는 전체 동시 실행 때만 500ms 초과로 실패 → #278 사례)
- [x] 후보 55장 표 (부록 A, dev 빈도·NCS 0건 능력단위, 새 DS-01 호스트는 라이선스 원문 확인 후 등록)
- [x] 새 55장 원고·예제·`ncs:` (①② 오류 0, 6칸·빈도 주장 경고 0, seedExampleTest 통과. 빈도 주장 기존 9장도 고침)
- [x] SF-1 ✕ 4장·△ 3절·paging reference (AC9)
- [x] `seed-build` 200장, `SeedConceptsTest` (AC1·AC10)
- [x] database 14장 저장본 (12-03 사용자 지시로 Claude가 curl 기본 UA로 저장, 9절) → `-Pjudge=none` 14장 via=saved·chars ≥ 4,068
- [x] Gemini 판정 (12-03 사용자 승인): 보정 5장(일치 78.8%) → 시범 5장 → 1회차 110장 + 판정 실패 재판정 (`6b20cff`)
- [x] A 1회 수정 19장 → 2회차 19장 → 플래그 4 (`6b20cff`), 부록 C
- [x] 산출물 09 DS-01·DS-05, 08 (비용·보정·사례), follow-up #332 reference 재검토 · #333 빈도 표현 기존 카드, #278 사례 댓글
- [x] reviewer 반영 (`84bc9b3`, 반드시 수정 2·권장 6), Codex COMPLETE `84bc9b3`, PR CI 초록, B 확인 방법·@JoonseobKim (PR #334)
- [x] 상태 DONE (PR #334, 12/03)

## 부록 A. AC1 후보 표

> 근거: dev 저장소 DS-02-01(spring-boot-realworld)·DS-02-02(vue-realworld)·DS-02-03(mybatis-spring-boot-sample annotation·web)을 고정 커밋으로 받아 센 빈도(어노테이션·import·매퍼 XML 태그·SQL 키워드·JS 토큰)와, dev 저장소에 없는 스택은 공식 문서 목차. 빈도가 비슷하면 카드가 0건인 개발 NCS 능력단위(부록 B)를 채우는 주제를 먼저 골랐다. eval 분할은 읽지 않았다. 카테고리별 장수(200장): java 23 · spring 26 · web 19 · vue 18 · mybatis 15 · security 16 · database 14 · javascript 15 · tooling 13 · typescript 13 · react 14 · cs 14. 개발 NCS 4종의 0건 능력단위 43 → 31 (12개 채움). DS-01 새 출처 4곳(Lombok·JUnit·ESLint·GitHub Docs, 12-03 라이선스 원문 확인), Playwright 문서는 라이선스를 확인하지 못해 쓰지 않음.

| 카테고리 | slug | 이름 | 난이도 | 빈도 근거 | NCS 연결 |
|---|---|---|---|---|---|
| cs | http-status-codes | HTTP 상태 코드 (2xx·4xx·5xx) | BEGINNER | RFC 9110 15절. DS-02-01 `@ResponseStatus` 3·ResponseEntity 9 | 기본 |
| cs | uri-url | URI 구조 (스킴·호스트·경로·쿼리) | BEGINNER | RFC 3986. DS-02-01 `@PathVariable` 13·`@RequestParam` 7 | 기본 |
| cs | http-message | HTTP 메시지 구조 (요청 줄·헤더·본문) | JUNIOR | RFC 9112. DS-02-01 `@RequestHeader` 3·`@RequestBody` 6 | 기본 |
| cs | websocket | WebSocket 양방향 통신 | JUNIOR | RFC 6455. web/sse(단방향)와 비교할 양방향 연결 | 기본 |
| cs | process-thread | 프로세스와 스레드 | JUNIOR | Oracle Java 튜토리얼 동시성 목차 (java/virtual-thread·cs/race-condition 앞 개념) | 기본 |
| database | subquery | 서브쿼리 (IN·EXISTS·스칼라) | BEGINNER | DS-02-01 매퍼 EXISTS 7·IN 2. NCS SQL작성(0건) | 기본 + SQL작성 (0건 → 채움) |
| database | constraints-default-check | 제약 조건 (NOT NULL·DEFAULT·CHECK) | BEGINNER | DS-02-01 schema NOT NULL 11·DEFAULT 다수. NCS 데이터 품질관리(0건) | 기본 + 데이터 품질관리 (0건 → 채움) |
| database | transaction-commit-rollback | 트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK) | BEGINNER | DS-02-01 TRANSACTION·`@Transactional`. database/isolation-level 앞 개념 | 기본 |
| database | charset-collation | 문자 집합과 콜레이션 (utf8mb4) | JUNIOR | DS-02-01 utf8 5. cs/utf8-unicode와 연결. NCS 데이터 표준화(0건) | 기본 + 데이터 표준화 (0건 → 채움) |
| database | user-privileges | DB 계정과 최소 권한 (GRANT) | JUNIOR | 앱 DB 계정 분리 (K-3a 예제 검사도 권한 제한 계정). NCS DB보안 구축(0건) | 기본 + DB보안 구축 (0건 → 채움) |
| javascript | error-handling | 예외 처리 (try·catch·throw) | BEGINNER | DS-02-02 try 8·catch 18 | 기본 |
| javascript | json | JSON.parse와 JSON.stringify | BEGINNER | DS-02-02 JSON.stringify·localStorage 3 | 기본 |
| javascript | template-literals | 템플릿 리터럴 | BEGINNER | DS-02-02 API 경로 문자열 조합 | 기본 |
| javascript | map-set | Map과 Set | BEGINNER | MDN JS 가이드 목차 (객체를 사전으로 쓸 때와 비교) | 기본 |
| javascript | class-syntax | JavaScript 클래스 문법 | JUNIOR | MDN JS 가이드 목차 (TS·Java 클래스와 비교) | 기본 |
| javascript | regex | 정규 표현식 | BEGINNER | MDN JS 가이드 목차 (입력 검증) | 기본 |
| react | conditional-rendering | 조건부 렌더링 | BEGINNER | react.dev Learn 목차 | 기본 |
| react | lifting-state-up | 상태 끌어올리기 (컴포넌트 간 상태 공유) | BEGINNER | react.dev Learn 목차 | 기본 |
| react | use-ref | useRef (값 기억·DOM 접근) | JUNIOR | react.dev Reference 목차 | 기본 |
| react | use-reducer | useReducer 상태 관리 | JUNIOR | react.dev Reference 목차 | 기본 |
| react | lazy-suspense | lazy와 Suspense 코드 분할 | JUNIOR | react.dev Reference 목차 (vue/lazy-route와 대응) | 기본 |
| tooling | eslint | ESLint 설정과 규칙 | BEGINNER | DS-02-02 eslint.config.mjs·lint 스크립트. NCS 애플리케이션 리팩토링(0건) | 기본 + 애플리케이션 리팩토링 (0건 → 채움) |
| tooling | github-actions | GitHub Actions CI 워크플로 | JUNIOR | DS-02-01 .github/workflows/gradle.yml. NCS 통합 구현(0건) | 기본 + 통합 구현 (0건 → 채움) |
| tooling | vite-dev-proxy | Vite 개발 서버 프록시 (server.proxy) | JUNIOR | DS-02-02 vite.config.js. web/cors와 연결 | 기본 |
| tooling | git-pull-request | 풀 리퀘스트와 코드 리뷰 | BEGINNER | 팀 프로젝트 협업 흐름 (tooling/git-branch-merge 다음). NCS 소프트웨어개발 방법론 활용(0건) | 기본 + 소프트웨어개발 방법론 활용 (0건 → 채움) |
| typescript | ts-functions | 함수 타입 (매개변수·반환·선택 인자) | BEGINNER | TS 핸드북 목차 | 기본 |
| typescript | enum-literal-union | enum과 리터럴 유니언 | JUNIOR | TS 핸드북 목차 (상태 값 표현) | 기본 |
| typescript | declaration-files | 선언 파일 (.d.ts) | JUNIOR | TS 핸드북 목차 (타입 없는 라이브러리 쓰기) | 기본 |
| typescript | tsconfig | tsconfig.json 기본 | JUNIOR | TS 핸드북 목차 (typescript/strict-mode 앞) | 기본 |
| java | lombok | Lombok (@Getter·@Data·생성자 애너테이션) | JUNIOR | DS-02-01 @AllArgsConstructor 33·@NoArgsConstructor 18·@Getter 15·@Data 8·@Builder 7·@EqualsAndHashCode 5 | 기본 |
| java | collection-framework | 컬렉션 프레임워크 (List·Set·Map) | BEGINNER | DS-02-01 List 23·HashMap 19·Map 16·Arrays 15·ArrayList 7 | 기본 |
| java | custom-annotation | 애너테이션 만들기 (@Retention·@Target) | JUNIOR | DS-02-01 @Retention 5·@Constraint 4 (커스텀 검증 애너테이션) | 기본 |
| java | junit5 | JUnit 테스트 기본 (@Test·@BeforeEach·단언) | BEGINNER | DS-02-01 @Test 75·@BeforeEach 16·Assertions 10. NCS 테스트 케이스 설계(0건) | 기본 + 테스트 케이스 설계 (0건 → 채움) |
| java | string-stringbuilder | String과 StringBuilder | BEGINNER | 문자열 조합 (반복문 안 += ) | 기본 |
| java | access-modifiers | 접근 제어자 (public·protected·private) | BEGINNER | JLS 6.6. DS-02-01 private 필드·getter | 기본 |
| java | try-with-resources | try-with-resources | JUNIOR | JLS 14.20.3 (파일·스트림·DB 자원 닫기) | 기본 |
| spring | mockito-bean | @MockitoBean으로 빈 바꿔치기 | JUNIOR | DS-02-01 @MockBean 23·Mockito 15·ArgumentMatchers 17. NCS 테스트 설계(0건) | 기본 + 테스트 설계 (0건 → 채움) |
| spring | value-annotation | @Value로 설정 값 주입 | BEGINNER | DS-02-01 @Value 4 (JWT 비밀 키·만료 시간) | 기본 |
| spring | graphql-controller | Spring for GraphQL 컨트롤러 (@QueryMapping) | JUNIOR | DS-02-01 GraphQL(DGS) @DgsData 22·@InputArgument 46·@DgsComponent 9 | 기본 |
| spring | bean-lifecycle | 빈 생명주기 콜백 (@PostConstruct·@PreDestroy) | JUNIOR | Spring Framework 핵심 목차 (초기화·정리 시점) | 기본 |
| web | mock-mvc | MockMvc로 컨트롤러 테스트 (@WebMvcTest) | JUNIOR | DS-02-01 @WebMvcTest 8·MockMvc 8·RestAssuredMockMvc 16. NCS 테스트 자동화(0건) | 기본 + 테스트 자동화 (0건 → 채움) |
| web | custom-validator | 커스텀 검증 애너테이션 (ConstraintValidator) | JUNIOR | DS-02-01 @Constraint 4·@Valid 10·@NotBlank 9 | 기본 |
| web | dispatcher-servlet | DispatcherServlet 요청 처리 흐름 | JUNIOR | Spring MVC 목차 (@RestController 9·@RequestMapping 11이 어떻게 불리는가) | 기본 |
| web | problem-detail | ProblemDetail 오류 응답 (RFC 9457) | JUNIOR | DS-02-01 @ExceptionHandler 3·ResourceNotFoundException 10 | 기본 |
| vue | router-link | RouterLink와 이름 있는 라우트 | BEGINNER | DS-02-02 router-link 44 | 기본 |
| vue | v-html-sanitize | v-html과 XSS (HTML 정화) | JUNIOR | DS-02-02 marked 3·dompurify (Markdown을 HTML로) | 기본 |
| vue | lazy-route | 라우트 지연 로딩 (동적 import) | JUNIOR | DS-02-02 vue-router·vite 빌드 | 기본 |
| vue | event-modifiers | 이벤트 처리와 수식어 (@submit.prevent) | BEGINNER | DS-02-02 로그인·글쓰기 폼 제출 | 기본 |
| mybatis | sql-include | SQL 조각 재사용 (<sql>·<include>) | JUNIOR | DS-02-01 매퍼 <sql> 5·<include> 14 | 기본 |
| mybatis | association-collection | 연관 매핑 (<association>·<collection>) | JUNIOR | DS-02-01 매퍼 <association> 2·<collection> 2·<resultMap> 11 | 기본 |
| mybatis | foreach-batch | <foreach>로 IN 목록·여러 행 넣기 | JUNIOR | DS-02-01 매퍼 <foreach> 7 | 기본 |
| security | secret-management | 비밀 값 관리 (환경 변수로 키 받기) | JUNIOR | DS-02-01 @Value jwt.secret. NCS 시스템 보안 구축(0건) | 기본 + 시스템 보안 구축 (0건 → 채움) |
| security | security-headers | 보안 응답 헤더 (HSTS·X-Frame-Options·CSP) | JUNIOR | DS-02-01 WebSecurityConfig 8. NCS 시스템 보안 구축(0건) | 기본 + 시스템 보안 구축 (0건 → 채움) |
| security | refresh-token | Refresh 토큰과 Access 토큰 재발급 | JUNIOR | security/jwt에 빠진 재발급 (K-3c 부록 B 메모). NCS 보안인증 관리(0건) | 기본 + 보안인증 관리 (0건 → 채움) |
| security | authorize-http-requests | URL별 인가 규칙 (authorizeHttpRequests) | JUNIOR | DS-02-01 WebSecurityConfig 8 (permitAll·authenticated 규칙) | 기본 |

## 부록 B. 카드가 0건인 개발 NCS 능력단위 (12-03, 145장 기준)

> 계산: 카드 frontmatter `ncs:`, 없으면 `backend/src/main/resources/ncs/category-defaults.json`. SW아키텍처 13건·UI/UX 12건은 코드 개념 카드 주제가 아니라 제외한다(8절).

| 세분류 | 0건 능력단위 (코드) |
|---|---|
| 응용SW엔지니어링 (13) | 요구사항 확인(2001020201_23v5), 통합 구현(2001020206_23v6), 정보시스템 이행(2001020208_23v5), 애플리케이션 리팩토링(2001020217_23v6), 애플리케이션 요구사항 분석(2001020219_23v6), 기능 모델링(2001020220_23v3), 정적모델 설계(2001020222_23v6), 동적모델 설계(2001020223_23v6), 화면 설계(2001020224_23v6), 애플리케이션 테스트 관리(2001020226_23v6), 애플리케이션 테스트 수행(2001020227_23v6), 소프트웨어공학 활용(2001020228_23v6), 소프트웨어개발 방법론 활용(2001020229_23v6) |
| DB엔지니어링 (8) | 데이터베이스 요구사항 분석(2001020401_19v4), 개념데이터 모델링(2001020402_19v4), 논리 데이터베이스 설계(2001020403_19v4), 데이터 품질관리(2001020406_16v3), 데이터 표준화(2001020409_16v3), 데이터 전환 설계(2001020411_19v4), 데이터 전환(2001020412_19v4), SQL작성(2001020415_19v1) |
| 보안엔지니어링 (8) | 보안 구축 계획 수립(2001020601_25v6), 보안 구축 요구사항 분석(2001020603_25v6), 관리적 보안 구축(2001020604_25v6), 물리적 보안 구축(2001020605_25v5), 보안인증 관리(2001020610_25v6), DB보안 구축(2001020612_25v6), 시스템 보안 구축(2001020613_25v6), 네트워크 보안 구축(2001020614_25v6) |
| IT테스트 (14) | 테스트 기획(2001040301_19v4), 테스트 진단 컨설팅(2001040302_19v4), 테스트 계획(2001040303_21v5), 테스트 완료(2001040309_21v5), 테스트 자동화(2001040310_21v5), 테스트 분석(2001040311_21v5), 테스트 요구사항 분석(2001040312_21v5), 테스트 설계(2001040313_21v5), 테스트 케이스 설계(2001040314_21v5), 시스템테스트 실행(2001040317_21v5), 인수테스트 실행(2001040318_21v5), 테스트 결과 관리(2001040319_21v5), 테스트 관리(2001040320_21v5), 테스트 환경 점검(2001040322_21v5) |

코드 개념 카드로 채우기 쉬운 후보: 통합 구현, 애플리케이션 리팩토링, 애플리케이션 테스트 수행, 정적모델 설계, 논리 데이터베이스 설계, 데이터 표준화, SQL작성, DB보안 구축, 시스템 보안 구축, 테스트 자동화, 테스트 케이스 설계, 테스트 설계.

## 부록 C. SF-2에 넘기는 것

> 12-03 A 작성. 출처: `data/seed/source-check.json`(K-3d 판정 결과)과 `node scripts/seed-check.mjs` 보고서 `③ 플래그 목록`. 판정 모델: K-3d가 판정한 카드는 `gemini-3.5-flash-lite`, 나머지는 K-3c `gpt-4.1-mini` 그대로. 근거 발췌를 보려면 `cd backend && ./gradlew seedSource -Pjudge=none`(LLM 없음) 뒤 다시 `seed-check`. database 14장은 저장본이 필요하다: `.harness/k3d/mysql-urls.txt`의 URL을 `.harness/seed-source/saved/dev.mysql.com/doc/refman/8.4/en/`에 저장한다 (브라우저 "웹페이지, HTML만" 또는 `curl -s -o <파일> <URL>`, 9절).

### C-0. 묶음별 장수 (200장, 판정 낡음 0 · 판정 없음 0 · 저장본 14)

| 구분 | 장수 | K-3d 판정 (Gemini) | ① 어긋남 | ② 근거 없음 | ③ 판정 실패 | ④ 열림 실패 |
|---|---|---|---|---|---|---|
| 2차 새 카드 | 55 | 55 | 0 | 6 | 1 | 0 |
| SF-1 고친 카드 (부록 C (1) 36장) | 36 | 36 | 0 | 1 | 1 | 0 |
| SF-1 ✕ 4장 | 4 | 2 (n-plus-one·composables는 예제만 바꿔 판정 그대로) | 0 | 2 | 0 | 0 |
| 그 밖 (K-3c 카드) | 105 | 17 (빈도 주장·△·database 저장본·핸드북 TS) | 11 (K-3c gpt 오판 추정, K-3c 부록 B) | 5 | 1 | 0 |
| 합계 | 200 | 110 | 11 | 14 | 3 | 0 |

- 판정 흐름: 보정 5장(K-3c 카드, gpt-4.1-mini 대비 문장 판정 일치 205/260 = 78.8%, 판정 실패 0, 카드 플래그 일치 2/5, 결과는 되돌림) → 시범 5장 → 1회차 110장 (플래그 33, 판정 실패 12) → 판정 실패 재판정 2번 (판정 실패 4) → 대상 110장의 플래그 26 중 A 한 번 수정 19장 → 2회차 19장 (플래그 4) → **PR 리뷰 반영**(process-thread 라이선스 다시 쓰기, 영어 구절 과다 9장 정리, 정확성 2장) 11장 재판정 (플래그 5, 판정 실패 0).
- 리뷰 반영 재판정에서 uri-url·authorize-http-requests·eslint는 2회차에 풀린 플래그가 다시 생겼다. 판정 단락을 맞추려고 넣었던 영어 구절을 학습자 가독성 때문에 줄이자 단락 고르기가 다시 빗나간 것으로 본다 (근거 없음만, 어긋남 0). AC8에 따라 판정 결과에 맞춰 다시 고치지 않고 SF-2로 넘긴다.
- 비용(러너가 기록한 토큰 × 단가 $0.30/$2.50 per 1M, 생각 토큰이 빠졌으면 실제는 더 큼): 보정·시범 약 $0.10, 1회차 $1.19, 재판정 $0.26, 2회차 $0.23, 리뷰 반영 재판정 $0.12 → **약 $1.90**. GMS 크레딧은 쓰지 않았다.
- 판정기가 바뀌면 플래그 카드도 달라진다 (보정 5장 중 3장 플래그가 엇갈림, 어긋난 판정 대부분이 ADVICE ↔ SUPPORTED·NOT_FOUND 경계). SF-2는 판정 모델을 보고 읽는다.

### C-1. 남은 플래그 28장

| 카드 | 구분 | 묶음 | 판정 모델 | 이유 | B가 볼 것 |
|---|---|---|---|---|---|
| security/refresh-token | 2차 새 카드 | ② | Gemini | 근거 없음 26/38 | RFC 6749(16만 자)에서 판정 단락이 빗나감 (1회차 35/41, 2회차는 판정 실패). 리뷰로 영어 구절을 줄인 뒤 처음 판정됨. 근거 없음 문장이 RFC 1.4·1.5·6·10.4절과 맞는지 본다 |
| cs/uri-url | 2차 새 카드 | ② | Gemini | 근거 없음 22/48 | 2회차 7 → 리뷰 정리 뒤 22 (단락 고르기, C-0). RFC 3986 2·3절 |
| tooling/eslint | 2차 새 카드 | ② | Gemini | 근거 없음 15/45 | 2회차 3 → 리뷰 정리 뒤 15. 리뷰가 고친 `files` 문장 포함 |
| security/authorize-http-requests | 2차 새 카드 | ② | Gemini | 근거 없음 11/34 | 2회차 2 → 리뷰 정리 뒤 11 |
| cs/process-thread | 2차 새 카드 | ② | Gemini | 근거 없음 12/36 | 리뷰 지적(Oracle 튜토리얼 번역에 가까움)으로 다시 씀, 처음 판정됨. `@Async`·서버 스레드 예시 문장은 reference(링크만) 밖 |
| database/subquery | 2차 새 카드 | ② | Gemini | 근거 없음 9/24 | reference가 서브쿼리 **개요** 페이지(링크만 허용)라 IN·EXISTS 세부가 없다. 세부 사실은 A 수정에서 권고형으로 바꿨다 |
| react/lifting-state-up | 2차 새 카드 | ③ | Gemini | 판정 실패 (sentences 배열 없음, 3번 시도) | 직접 읽기 (SF-2 AC2) |
| database/group-by-aggregate | SF-1 고친 카드 | ② | Gemini (저장본) | 근거 없음 18/34 | SF-1에서 B가 브라우저로 "이상 없음" 확인 → A 수정 안 함 |
| cs/utf8-unicode | SF-1 고친 카드 | ③ | Gemini | 판정 실패 (없는 단락 번호 12, 3번 시도) | 직접 읽기 |
| cs/dns | SF-1 ✕ 4장 | ② | Gemini | 근거 없음 21/59 | **reference 한계 (#332)**: MDN 페이지에 A·CNAME·TTL·`dig`가 없다. SF-1이 요구한 핵심 문장이라 지우지 않았다 (유지 16). ✕ 다시 쓰기가 풀렸는지 본다 |
| web/filter-interceptor | SF-1 ✕ 4장 | ② | Gemini | 근거 없음 27/45 | **reference 한계 (#332)**: filters.html에 인터셉터 설명이 없다 (유지 24). 예제 주석은 리뷰 반영으로 "`ex`는 처리되지 않은 예외만" |
| java/switch-expression-instanceof | 그 밖 | ③ | Gemini | 판정 실패 (sentences 배열 없음, 3번 시도) | 직접 읽기 (빈도 주장 한 문장만 바꿨다) |
| database/index · database/join | 그 밖 | ② | Gemini (저장본) | 근거 없음 9/25 · 13/29 | SF-1 "이상 없음" 확인 카드 → A 수정 안 함 |
| cs/tcp-udp · security/security-test · web/response-entity | 그 밖 | ② | gpt-4.1-mini | K-3c 그대로 (34/55 · 18/51 · 14/45) | SF-1에서 확인함 (K-3c 부록 B ②). K-3d는 다시 판정하지 않음 |
| cs/tls-https · java/optional·record·sealed-class·text-block-var · javascript/equality-truthy · react/list-key·use-context·use-state · tooling/package-json · vue/pinia-store | 그 밖 | ① | gpt-4.1-mini | K-3c 그대로 | K-3c 부록 B·SF-1 A-1에서 **판정기 오판 확인**. K-3d는 다시 판정하지 않음 |

### C-2. A가 고친 카드 (1회차 뒤 한 번, 19장)

> 문장별 "전 → 후"는 커밋 `6b20cfff`(feat(K-3d): AC7·AC8 …)의 diff에 있다 (`git show 6b20cfff -- data/seed/concepts/<category>/<slug>.md`). 아래는 카드별 요약이다. 수정 원칙은 `.harness/k3d/fix-guide.md`와 같다: 단락에 있는 사실로 고침 / 지움 / 권고형으로 바로잡음 / 그대로 둠(SF-1 사람 확인, reference 한계).

| 카드 | 1회차 | 고침 · 지움 · 권고형 · 유지 | 2회차 | 메모 |
|---|---|---|---|---|
| cs/http-status-codes | 근거 없음 49/55 | 36 · 6 · 3 · 4 | 근거 없음 4, 플래그 없음 | reference를 `rfc9110.html#section-15`로 (15절 단락이 먼저 들어감). 401·403·404·409 문장은 15.5절이 단락 예산 밖이라 근거 없이 유지 |
| web/rest-http-methods | 근거 없음 20/44 | 20 · 0 · 0 · 0 | 9, 없음 | reference `rfc9110.html#section-9`. SF-1이 고친 "POST는 안전하지 않은 메서드라"는 그대로 |
| cs/uri-url | 근거 없음 36/54 | 27 · 2 · 4 · 3 | 7, 없음 | RFC 영어 용어 백틱으로 단락 맞춤 |
| cs/websocket | 근거 없음 34/44 | 26 · 7 · 0 · 1 | 2, 없음 | 기본 포트·종료 코드 1000·125바이트 등 단락 밖 세부는 지움 |
| cs/base64 | 근거 없음 30/49 | 20 · 3 · 6 · 1 (SF-1) | 7, 없음 | 자바 API 문장은 권고형 |
| security/refresh-token | 근거 없음 35/41 | 31 · 4 · 0 · 0 | 판정 실패 | RFC 6749 1.4·1.5·6·10.4절 용어 |
| security/security-headers | 근거 없음 10/27 | 10 · 0 · 0 · 0 | 1, 없음 | |
| security/authorize-http-requests | 근거 없음 17/41 | 16 · 1 · 0 · 0 | 2, 없음 | |
| security/method-security | 근거 없음 23/43 | 21 · 0 · 1 · 1 (SF-1) | 7, 없음 | "같은 클래스 내부 호출 미적용"(reference 밖) → 문서의 "애너테이션 없는 메서드는 보호되지 않는다"로 |
| security/oauth2-login | 근거 없음 18/37 | 13 · 1 · 0 · 4 (SF-1) | 6, 없음 | 카카오·네이버 예는 CommonOAuth2Provider에 없어 provider 설정 설명으로 |
| database/subquery | 근거 없음 19/29 | 4 · 3 · 12 · 0 | 9/24, **플래그** | 개요 페이지라 세부 사실(NOT IN + NULL 등)을 권고형으로 |
| tooling/eslint | 근거 없음 18/41 | 16 · 0 · 2 · 0 | 3, 없음 | A가 23행 "`ignores`만 있는 객체는 모든 파일에 적용"(틀림)을 "`files`를 적지 않은 객체는 기본 대상 전체에 적용"으로 고침 |
| typescript/tsconfig | 근거 없음 29/48 | 22 · 7 · 0 · 0 | 3, 없음 | 페이지에 없는 tsc 단독 실행·`--project`·jsconfig 문장 지움 |
| java/access-modifiers | 근거 없음 10/27 | 8 · 2 · 0 · 0 | 1, 없음 | protected 생성자 문장에 익명 클래스 예외를 같은 문장에 (오판 추정이던 과일반화) |
| cs/race-condition | 근거 없음 34/49 | 14 · 11 · 7 · 2 (SF-1) | 2, 없음 | JLS 17장 happens-before 기준으로 다시 씀 |
| javascript/optional-chaining-nullish | 어긋남 1 | 1 · 3 · 2 · 1 (오판 추정) | 어긋남 0, 없음 | body 10 "`fn?.()`" 어긋남은 단락 9·35가 지지 → 오판 추정, 고치지 않음 |
| spring/transactional | 근거 없음 13/35 | 6 · 4 · 3 · 0 | 2, 없음 | beginner "AI가 만든 서비스 클래스에서 … 자주 봐요"도 빈도 없이 (#333) |
| cs/dns | 근거 없음 19/60 | 2 · 1 · 0 · 16 (reference 한계) | 21/59, **플래그** | #332 |
| web/filter-interceptor | 근거 없음 25/44 | 0 · 0 · 1 · 24 (reference 한계) | 27/45, **플래그** | #332 |

- 판정 단락 맞추기: 1회차 근거 없음의 주원인은 판정에 보낼 단락(`PassageSelector`, 12,000자, 카드와 겹치는 영어 낱말 수 순)이 긴 페이지에서 주제를 놓친 것이었다 (숫자만인 낱말은 세지 않아 상태 코드가 단락을 못 끌어옴). 수정 에이전트가 선택 로직을 흉내 내 근거 단락에 있는 영어 용어를 문장에 백틱·괄호로 넣었다. 학습자가 읽기에 영어가 과하면 리뷰에서 줄인다.
- **PR 리뷰 반영 (12-03, 판정 결과에 맞춘 수정이 아님)**: reviewer가 ① cs/process-thread가 Oracle 튜토리얼(링크만) 단락을 순서대로 번역에 가깝다 ② A 수정에서 판정 단락을 맞추려고 넣은 영어 구절(동사·문장 조각 괄호)이 과해 beginner·junior가 읽기 어렵다(refresh-token·method-security·authorize-http-requests·http-status-codes·rest-http-methods·eslint·tsconfig·websocket·uri-url)를 반드시 수정으로 짚었다. process-thread는 튜토리얼 구조 없이 다시 쓰고, 9장은 용어(명사) 첫 등장 한 번만 남기고 괄호를 지웠다 (method-security summary-senior는 수정 전 문장으로 되돌림). 정확성: eslint `files` 없는 객체(다른 객체가 고른 파일 전체에 적용), transaction-commit-rollback 교착 상태면 전체 롤백, filter-interceptor 예제 `ex`는 처리되지 않은 예외만, http-status-codes 204 권고형. 고친 11장만 다시 판정했다 (K-3c 리뷰 반영 재판정과 같은 예외).
- 옛 RFC(3986·6455·6749·4648)의 `rfcN.html` 판은 단락이 2,600자 덩어리로 뭉개지고 절 조각도 동작하지 않아 reference를 바꾸지 않았다 (RFC 9110만 xml2rfc v3 HTML).

### C-3. 판정 결과가 없는 카드 (판정 실패 3장, 판정 낡음 0)

| 카드 | 이유 | SF-2 |
|---|---|---|
| react/lifting-state-up · java/switch-expression-instanceof | Gemini 응답에 `sentences` 배열이 없음 (JSON 형식만 지정, 스키마 강제 없음). 3번 시도 | AC2 직접 읽기 |
| cs/utf8-unicode | 없는 단락 번호를 근거로 적음 (검증 실패). 3번 시도 | AC2 직접 읽기 |

- cs/process-thread·security/refresh-token은 판정 실패였다가 리뷰 반영 재판정에서 판정을 받았다 (C-1 ②).
