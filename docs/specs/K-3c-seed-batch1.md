# K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #289) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | K-3c (로드맵 트랙 3 카드, 계획 12/01~12/03 → 실제 11/30, 넘겨주기 11/30 A→B 시드 1차 플래그 목록 → SF-1) |
| 우선순위 | T1 (기획서 7.4b, K-3 200장+) |
| 영역 오너 | A 김동환 (11-26 합의로 K-3 시드 생성·검수 전체가 A. B 김준섭은 플래그 확인·이해도 표본만) |
| 관련 필수 요구사항 | 산출물 09 데이터셋(DS-01 출처 추가, DS-05 시드 카드), 산출물 08 생성형 AI 활용(초안 Claude Code ↔ 판정 GMS) |
| 의존 spec | K-3a(카드 Markdown·①형식·②예제), K-3b(③출처 대조 러너·`source-check.json`), K-1(카테고리 12종·수준별 절 6칸) |
| 관련 이슈 | 없음 (#266 Gradle 러너 한글 출력은 공통 하네스라 흡수하지 않고 `iconv` 우회를 그대로 쓴다) |
| 승인 | 김동환 2026-11-30 |

## 1. 목적

K-3b 85장 실측(11-29)에서 77장이 플래그됐다. 근거 없음 539문장이 주원인이었는데, 대부분 reference가 개요 페이지라 근거를 찾을 단락이 없었거나, 문서에서 확인할 대상이 아닌 학습 조언 문장이었다. 이대로 ④로 넘기면 B가 사실을 직접 판단해야 해서 4단계 검수의 목적에 어긋난다 (결정로그 11-29).
이 spec은 다음을 한다.
- ③ 판정에 `ADVICE`를 더하고 개요 reference를 상세 페이지로 바꾼다.
- 시드를 새 6종 위주로 +60장(85 → 145장) 늘린다.
- 145장 모두에 수준별 요약 3개와 수준별 본문 3개를 쓴다 (K-1 6칸, 기획서 6.1절).
- 한 번 판정하고, A가 한 번 고친 뒤 다시 판정한다.
- 남은 플래그 목록과 이해도 표본 목록을 B에게 넘긴다 (계획 12/03 → 실제 11/30, PR #289 머지).

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다 (`AC1_…`, node:test는 `K3c_AC1_…`). 네트워크·LLM이 필요한 실행(AC10·AC11)은 사람 요청으로만 하고, CI·git hook 테스트는 K-3b처럼 가짜 LLM과 로컬 HTTP 서버로 돈다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 판정 스키마·프롬프트가 있을 때 | GMS로 판정하면 | `verdict`에 4번째 값 **`ADVICE`**가 있다. ADVICE는 공식 문서로 확인할 대상이 아닌 학습 조언·권장·비유 문장이다 (예: "보통 Service 계층에 붙인다", "택배 상자에 비유하면"). 프롬프트(`judge.md`)는 "동작·기본값·API·옵션처럼 사실을 주장하는 부분이 있으면 ADVICE가 아니라 SUPPORTED·CONTRADICTED·NOT_FOUND로 판정한다"를 적는다. ADVICE는 근거 단락이 없어도 되고, 근거 단락을 적어도 저장한다. 스키마 `seed_source.json` enum, `SourceJudge` 검증, `SEED_SOURCE` mock fixture가 4값으로 맞는다 |
| AC2 | 판정 결과가 있을 때 | 플래그를 정하면 | 근거 없음 비율의 분모는 **판정 문장 − ADVICE 문장**이다. `NOT_FOUND / (전체 − ADVICE) ≥ 30%`이면 플래그다 (예: 20문장 중 ADVICE 8, 근거 없음 4 → 4/12 = 33% → `근거 없음 4/12`). 분모가 0이면 이 규칙은 플래그를 내지 않는다. 어긋남 1개 이상, 열림 실패, 판정 실패 규칙은 그대로다. 경계 29%·30%와 분모 0을 테스트한다 |
| AC3 | 판정 방식을 바꿨을 때 | 러너를 다시 돌리면 | `PROMPT_VERSION`이 `seed-source-v2`(9절 결정으로 2회차부터 `seed-source-v3`)가 되어 v1 결과는 모두 다시 판정 대상이 된다 (K-3b AC8). Node `seed-check.mjs`는 v1 결과를 `③ 판정 낡음`으로 경고하고, 보고서 문장 분포 합계에 ADVICE 칸이 생긴다 |
| AC4 | 페이지를 받아 본문을 추출했을 때 | 결과를 저장하면 | `open`에 추출 단락 글자 수 합계 `chars`가 남는다 (`-Pjudge=none` 포함, 열림 실패면 `null`). `seed-check.mjs`는 `chars < 3000`이면 `③ 본문 짧음 (n자, 개요 페이지일 수 있음)` 경고를 낸다. 오류가 아니라서 CI 판정은 바뀌지 않는다. 기존 결과에 `chars`가 없으면 이 경고를 내지 않는다 |
| AC5 | reference의 본문이 3,000자 미만인 카드(K-3b 실측 15장)가 있을 때 | reference를 고치면 | 각 카드의 reference가 같은 주제의 상세 페이지(DS-01 호스트)로 바뀌고, 다시 받았을 때 `chars ≥ 3000`이다. 3,000자 이상인 상세 페이지가 공식 문서에 없는 카드는 9절 "예외 reference" 표에 카드·URL·글자 수·이유를 적는다 (예외 목록 밖에서 `③ 본문 짧음` 경고 0) |
| AC6 | 새 카테고리 공식 문서 | DS-01 출처를 더하면 | 새 카드의 reference 호스트가 `data/datasets.json` DS-01 `sources`에 라이선스·licenseUrl·사용 범위와 함께 먼저 등록되고, 산출물 09 DS-01 표도 같다. 후보: react.dev, typescriptlang.org, vite.dev, docs.docker.com, git-scm.com, docs.gradle.org, docs.npmjs.com, dev.mysql.com, rfc-editor.org. 라이선스는 구현 때 원문으로 확인하고, 확인 못 한 곳은 쓰지 않는다. 카드는 모두 우리가 직접 쓴 글이고 페이지 본문은 커밋하지 않는다 (K-3b AC7). 링크만 허용인 곳(Oracle 방식)은 `use: "링크만"`으로 둔다 |
| AC7 | 시드 85장(6종) | +60장을 더하면 | 145장이 되고 카테고리별 장수는 java 16 · spring 22 · web 15 · vue 14 · mybatis 12(+2) · security 12(+4) · database·javascript·tooling·typescript·react·cs 각 9(+54)다. 1차가 끝나면 모든 카테고리가 9장 이상이고, 12장 바닥과 빈도순 배분은 K-3d가 맡는다. 후보는 dev 저장소(DS-02-01~03)의 코드 등장 빈도(import·어노테이션·설정 키·빌드 파일)와 새 카테고리 공식 문서 목차로 고르고, PR 본문에 후보 표(이름·카테고리·근거)를 둔다. 기존 카드 이름과 겹치지 않는다(① 이름 중복·비슷한 요약 검사 통과). **eval 분할(DS-02-05~10·DS-03·DS-04)은 읽지 않는다** (절대 규칙 11) |
| AC8 | 145장 모두 | 수준별 절을 쓰면 | 카드마다 `summary-beginner`·`summary-junior`·`summary-senior`(각 300자 이하)와 `body-beginner`·`body-junior`·`body-senior`(각 10,000자 이하, K-1 AC13)가 비지 않는다. 내용은 기획서 6.1절 수준 기준표를 따른다: beginner = 비유·용어 풀이, junior = 실제 메서드·호출 순서·왜 이 순서인가, senior = 기본 동작 설명 없이 설계 의도·다른 선택지·실제로 생길 위험(근거 있는 것만). `seed-check`의 ① 검사가 6칸이 빠진 카드를 **경고**로 알리고(`① 수준별 절 없음: body-senior` 등), `R__seed_concepts.sql`을 다시 만들면 145장의 6칸이 채워진다. 공통 `summary`·`body`는 지우지 않는다 (수준 미설정 사용자·AI 초안 화면용) |
| AC9 | 새 카드의 예제 | ②예제 검사를 하면 | 145장 모두 ② 오류가 0이다. Dockerfile 예제용으로 `dockerfile`을 검사 안 함 언어(`UNCHECKED_LANGS`)에 더한다. React·TS 예제(`tsx`·`ts`)는 지금 FE 타입 검사(K-3a)를 그대로 쓰고, 모듈이 없어서 생기는 경고(`react` 타입 등)는 경고로 둔다 |
| AC10 | 145장 원고(AC5·AC7·AC8)가 다 썼을 때 | 사람이 요청해 GMS로 판정하면 | 1회차: 카테고리를 섞은 5장으로 시범 판정한 뒤 (K-3b는 java 앞 5장 시범이 평균보다 짧아 예상이 17% 낮았다) 예상 크레딧(20% 여유)을 보고하고, 사람이 승인하면 145장 전부를 `seed-source-v2`로 판정한다. 결과를 커밋하고, PR 본문에 합계를 남긴다: 열림 실패, 판정 실패, 플래그 수, 문장 판정 분포(ADVICE 포함), 호출 수, 입력·출력 토큰, 크레딧 |
| AC11 | 1회차 플래그 카드 | A가 한 번 고치면 | Claude Code가 어긋난 문장은 근거 단락에 맞게 고치거나 지운다. 근거 없는 사실 문장은 문서에 있는 내용으로 고치거나, 지우거나, reference를 더 맞는 페이지로 바꾼다. 수정은 **한 번만** 한다. 그다음 바뀐 카드만 다시 판정한다(2회차, 시작 때 예상 호출 수 출력). 2회차 뒤에도 남은 플래그는 고치지 않고 플래그 목록으로 넘긴다. PR 본문에 1회차 → 2회차 플래그 수 변화를 적는다 |
| AC12 | `source-check.json`과 카드 145장이 있을 때 | `node scripts/seed-check.mjs`를 실행하면 | `report.md`에 **"이해도 표본"** 절이 생긴다. 카테고리마다 `max(3, ceil(장수 × 0.2))`장을, 단 그 카테고리 장수를 넘지 않게 고른다. 카드 경로(`<category>/<slug>`)의 SHA-256 오름차순으로 고르므로 두 PC에서 같은 목록이 나온다. 각 줄에 경로, 이름, 난이도, 플래그 여부가 있다. `report.json`에도 같은 목록(`sample`)이 있다 |
| AC13 | 11/30 넘겨주기 (계획 12/03) | PR을 머지하면 | B가 자기 PC에서 다음 순서로 플래그 목록과 이해도 표본을 바로 본다: `node scripts/seed-check.mjs` → 근거 발췌가 필요하면 `./gradlew seedSource -Pjudge=none`(GMS 불필요) → 다시 `seed-check`. PR 본문 "B 확인 방법"에 이 순서와 SF-1이 볼 것(플래그 카드 확인, 이해도 표본 "주니어가 읽고 이해되나")을 적고 @JoonseobKim을 멘션한다 |

## 3. API 계약

없음 (API·openapi.json 변경 없음). 카드 6칸 API는 K-1에 이미 있다.

## 4. DB 변경

- Flyway: 없음 (V16에 6칸이 이미 있음). `R__seed_concepts.sql`만 생성기로 다시 만든다 (145장, 6칸 채움). 반복 마이그레이션이라 체크섬이 바뀌면 다시 적용된다.
- 사용 테이블: `concepts` (시드 upsert 규칙은 결정로그 11-18·11-20·11-23 그대로)

### `source-check.json` 변경

- `promptVersion`: `seed-source-v2` (9절 결정으로 2회차부터 `seed-source-v3`, 30문장씩 나눠 판정)
- `open.chars`: 추출 단락 글자 수 합계 (int 또는 null)
- `sentences[].verdict`: `ADVICE`를 더한다. `passages`는 빈 배열이어도 된다
- 형식 `version`은 1로 둔다 (필드 추가뿐이고, Node·Java 모두 없는 필드를 null로 읽는다)

## 5. 프론트엔드

화면 변경 없음 (카드 상세의 수준 탭은 K-1·CD-1a에 이미 있고, 이 spec은 내용만 채운다).

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 단계 | `SEED_SOURCE` (K-3b 그대로, 수동 러너 전용) |
| 공급자·모델 | GMS `gpt-4.1-mini` (초안을 쓴 Claude Code와 다른 계열) |
| 프롬프트 | `backend/src/test/resources/seedsource/judge.md` → `seed-source-v2` (9절 결정으로 2회차부터 `seed-source-v3`: passages에 단락 번호만 적는 줄 추가). 바꾸는 것: ADVICE 규칙(AC1)과 "비유·권장도 NOT_FOUND" 줄 삭제. 나머지(구분자, 지시 무시, 근거 단락 규칙)는 그대로 |
| 출력 스키마 | `llm-schemas/seed_source.json` enum에 `ADVICE` 추가 (strict) |
| Mock | `llm-fixtures/seed_source.json`에 ADVICE 문장 1개를 더한다 (mock 프로필 전체 단계 검사용) |
| 판정 단위 | 카드마다 1회로, 9절 절(summary·body·수준별 6칸)을 한 호출에서 판정한다. 문장은 K-3b 기준 카드당 평균 약 11개에서 약 40개로 늘어난다 |
| 비용 | 1회차 145장: 출력 토큰이 약 4배라 호출당 약 2배 → 약 145 × 38 ≈ 5,500 (+20% 여유 6,600). 2회차(플래그 카드의 약 40%): 약 2,200. **합계 약 9,000 이하**. 시범 5장 예상이 이 값을 넘으면 멈추고 사람에게 묻는다. 잔여 27,302(11-29, 12-09 만료). EV-1·EV-2·F-27b 몫은 사용자가 정한다 |
| 초안 | 카드·수준별 절은 Claude Code가 쓴다 (판정과 다른 모델). 프롬프트·few-shot·fixture에 eval 데이터를 쓰지 않는다 |
| 보안 | K-3b 그대로 (페이지 본문은 외부 입력, 구분자·지시 무시·스키마·번호 검증, 키 미출력) |

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `SourceJudgeTest#AC1_*` (ADVICE 정상, 근거 단락 없어도 통과, 모르는 값 재질문), 스키마 enum·fixture 일치 테스트(기존 `LlmSchema*`·`MockLlmClient` 테스트에 4값) | BE 단위 |
| AC2 | `SourceJudgeTest#AC2_*` (분모에서 ADVICE 제외, 29%/30% 경계, 분모 0, 어긋남 규칙 유지) | BE 단위 |
| AC3 | `SourceCheckJobTest#AC3_v1_결과는_다시_판정한다`, `scripts/test/seed-check.test.mjs#K3c_AC3_*` (v1 낡음 경고, ADVICE 분포) | BE 단위 + node:test |
| AC4 | `SourceCheckJobTest#AC4_*` (chars 저장, judge=none, 열림 실패 null), `seed-check.test.mjs#K3c_AC4_*` (3,000 경계, chars 없으면 경고 없음) | BE 단위 + node:test |
| AC5 | `-Pjudge=none` 실행 뒤 `seed-check` 보고서에 예외 목록 밖 `③ 본문 짧음` 0 | 수동 (네트워크, 크레딧 없음) |
| AC6 | `seed-check.test.mjs`·기존 `format` 검사(DS-01 호스트), 09 문서 대조 | node:test + 리뷰 |
| AC7·AC8 | `SeedConceptsTest`(145장, 카테고리별 장수, 6칸 NULL 없음), `seed-check.test.mjs#K3c_AC8_*` (6칸 누락 경고) | BE 통합 + node:test |
| AC9 | `seed-check.test.mjs#K3c_AC9_dockerfile`, `node scripts/seed-check.mjs` ② 오류 0 (CI) | node:test + CI |
| AC10·AC11 | 사람 요청 후 `prompt-evaluator`로 `seedSource` 1회차·2회차 → `source-check.json` 커밋, PR 본문 합계 | 수동 (GMS) |
| AC12 | `seed-check.test.mjs#K3c_AC12_*` (카테고리별 개수 공식, 장수 상한, 결정성, report.json `sample`) | node:test |
| AC13 | PR 본문 체크 | 리뷰 |

## 8. 범위 밖

- 200장+, 카테고리 12장 바닥, 빈도순 나머지 배분 → K-3d
- 플래그 카드를 사람이 고치는 일, 이해도 평가 → SF-1(B). A는 AC11의 한 번 수정만 한다
- 2회차 뒤 남은 플래그를 다시 고치는 일 (K-3d에서 2차 카드와 함께 판정할 때 다룬다)
- 문장 단위 다시 판정, 여러 reference, CI에서 판정 실행 (K-3b 범위 밖 그대로)
- 카드 상세·목록 화면 변경, 카탈로그 개편(K-2), 관리자 판정 표시(S-1) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)
- AI 초안 카드의 수준별 요약 생성 (F-08 경로, K-1에 있음)
- #266 Windows Git Bash 한글 출력 (공통 하네스, `iconv` 우회 유지)

## 9. 결정 필요

- (정함, 11-30 사용자 선택) ① 수준별 절은 **145장 모두 요약 3 + 본문 3** ② +60장은 **새 6종 각 9장 + mybatis +2·security +4** ③ 1회차 판정 뒤 **A가 한 번 고치고** 바뀐 카드만 다시 판정한 다음 남은 플래그만 넘긴다 ④ 이해도 표본은 **보고서가 결정적으로 고른다**. 결정로그 11-30 행.
- 순서 (11-29 결정의 "85장 먼저 다시 판정"을 바꿈): 85장에도 수준별 절이 붙으면 카드 해시가 바뀌어 한 번 더 판정해야 한다. 그래서 판정 보완(AC1~AC4) → reference 교체(AC5, `-Pjudge=none`만) → 원고 145장(AC7·AC8) → 1회차 판정 → 수정 → 2회차 순서로 해서, 크레딧이 드는 판정은 두 번만 한다.
- 위험 ① 분량: 수준별 절 870개(145 × 6)와 새 카드 60장을 3일 안에 써야 한다. 카테고리별 서브에이전트로 나눠 쓰고, 작은 세트를 판정에 먼저 넣는 식으로 순서를 짠다. 12/02 저녁까지 원고가 끝나지 않으면 사용자에게 알리고 다음 중에서 정한다: 12/03 넘겨주기를 하루 미루거나, 남은 카드의 수준별 본문을 K-3d로 넘긴다. (실제로는 11/30에 끝나 해당 없음)
- 위험 ② ADVICE 남용: GMS가 근거 없는 사실 문장을 ADVICE로 돌리면 플래그가 줄어든 것처럼 보인다. 보고서의 카드별 ADVICE 수를 보고, 1회차에서 ADVICE 비율이 높은 카드(50% 이상)는 PR 본문에 따로 적어 B의 이해도 표본과 함께 보게 한다.
- 예외 reference (AC5): **없음** (11-30 `-Pjudge=none` 실측: 15장 모두 상세 페이지로 바꿔 chars ≥ 3,000. 가장 짧은 것 spring/aop 4,774자 `core/aop/introduction-defn.html`. Oracle 튜토리얼 2장(generics·exception-custom)은 JLS 4·11장으로, rest-http-methods는 RFC 9110으로 바꿈). **11-30 갱신, 예외 1장**: AC11 reference 보완(사용자 선택)으로 바꾼 spring/transactional-event-listener `data-access/transaction/event.html` 2,259자. 이유: Spring Framework 레퍼런스에서 `@TransactionalEventListener`를 다루는 절이 이 페이지(Transaction-bound Events)이고, 원래 reference(`core/beans/context-introduction.html`)에는 이 어노테이션이 없다. 2회차 판정 플래그는 없음
- (정함, 11-30 사용자 선택) **database 9장 MySQL 403**: 새 database 카드 reference(dev.mysql.com)가 러너 요청을 HTTP 403으로 거절한다 (robots.txt는 `/doc/` 허용, 러너 UA 거절). UA 위장은 하지 않고, 9장은 ③ 판정 없이 열림 실패 플래그로 B에게 넘긴다. AC10 판정 대상은 136장이다. 대조 방법은 K-3d (#280). 결정로그 11-30.
- (정함, 11-30 사용자 선택) **1회차 실측과 2회차 방식**: 1회차 136장은 9,507 크레딧(시범 257 + 본 9,250, 예상 8,100 대비 +14%, 호출 173 = 재시도 42), 플래그 84 = 열림 실패 9 + **판정 실패 29** + 판정 플래그 46. 판정 실패는 카드 문장이 50~90개(K-3b 중앙값 11, 실패 0)로 늘자 모델이 문장 번호를 `passages`에 적은 것(없는 단락 번호)이 원인이다. 어긋남 13문장 중 약 11개는 이유가 문장을 지지하는 판정기 오판이다(use-context는 React 19 `<Ctx value>`를 `.Provider` 기준으로 반박). 그래서 2회차는 **카드를 나눠 판정**한다: 한 번에 최대 30문장, 문장 번호는 조각 안에서 1부터, 단락은 카드 단위로 고른 같은 목록(번호 그대로)을 조각마다 보내고, 프롬프트에 "passages에는 단락 [번호](1~n)만 적는다, 문장 번호가 아니다"를 적는다. 조각 응답을 합쳐 카드 판정 하나로 저장하고(호출 수·토큰 합산), 조각 하나라도 재시도 뒤 실패하면 카드 판정 실패다. 판정 방식 버전 `seed-source-v3`. 순서는 **A안**: 1회차 결과로 AC11 수정(판정 플래그 46장 + 단락 깨진 reference 4장 javascript/equality-truthy·cs/dns·web/async-await-promise·web/response-entity)을 먼저 하고, v3로 136장을 한 번 판정한 것을 2회차로 친다(약 11,400, 20% 여유. 잔여 17,225). 판정 실패 29장은 A 수정 없이 2회차 결과를 넘긴다. 오판으로 보이는 어긋남 문장은 고치지 않고 PR 본문 플래그 목록에 "판정기 오판 추정"으로 적는다. 결정로그 11-30. 기각: 검증 완화(없는 번호 버림·NOT_FOUND로 낮춤, 오판은 그대로), 나눠 1회차 재판정 → 수정 → 2회차(약 15,600), 재판정 없이 넘김
- (정함, 11-30 사용자 선택) **AC11 reference 보완 한 번 더**: 1회차 플래그 41장 수정 뒤 reference가 카드 주제를 다루지 않아 카드가 좁아진 5장의 reference를 2회차 판정 전에 바꾸고 새 페이지 기준으로 다시 쓴다 (transactional-event-listener → `data-access/transaction/event.html`, computed-watch → `guide/essentials/watchers`, array-methods → MDN Guide `Indexed_collections`, jwt → RFC 7519, paging → MySQL `select.html`. paging은 403 열림 실패라 1회차 수정 전 원고로 되돌리고 대조는 #280 뒤. 열림 실패 10장, 2회차 판정 대상 135장). package-lock·generics·flyway·unknown-never·filter-interceptor는 DS-01 안에 더 나은 페이지가 없어 그대로 둔다(filter-interceptor 후보 `handlermapping-interceptor.html`은 1,409자에 인터셉터만 다뤄 버림). 2회차 판정은 136장 한 번 그대로라 크레딧은 같다. 결정로그 11-30.
- (정함, 11-30 사용자 선택) **PR 리뷰 반영 (라이선스·정확성)**: reviewer 지적으로 ① database 9장(MySQL, 링크만)의 판정 절을 매뉴얼 순서·문장을 따르지 않는 구조("우리 코드에서 만나는 상황 → 고르는 기준 → 위험")로 다시 쓴다 (403이라 판정 대상 아님) ② tooling/git-rebase의 Git 매뉴얼 직역 3문장과 react/use-context(React 19 제공 문법만 → React 18 `.Provider` 안내 추가)를 고치고 이 2장만 GMS로 다시 판정한다 ③ 문서 예제를 따른 react 7장·typescript/narrowing 예제에 `Adapted from … (CC BY 4.0)` 주석 (예제는 판정 절이 아니라 cardHash 그대로). AC11 "한 번만"은 판정 결과에 맞춘 수정의 규칙이고 이 수정은 예외다. K-3d는 링크만 출처 카드를 근거 단락에 맞춰 고칠 때 단락 문장을 옮기지 않는다. 결정로그 11-30.
- 알림: 공통 파일은 없을 것으로 본다. `R__seed_concepts.sql`은 K-3 기간 동안 A 소유다 (11-26 합의 ③). `data/datasets.json`·산출물 09가 공통이면 PR에서 @JoonseobKim을 멘션한다 (`node scripts/owners.mjs --diff origin/develop`로 확인).

## 10. 구현 체크리스트

- [x] 브랜치 `feature/K-3c-seed-batch1`
- [ ] Flyway 마이그레이션 (없음)
- [x] AC1~AC4·AC8(① 6칸 경고)·AC9·AC12 실패 테스트 작성 (red)
- [x] ADVICE·플래그 분모·v2·chars·본문 짧음 경고·6칸 경고·dockerfile·이해도 표본 (green)
- [x] DS-01 출처 등록 (datasets.json·09, 라이선스 원문 확인 11-30: 9곳 모두 채택. 링크만 = Gradle·MySQL·Pro Git)
- [x] reference 15장 교체 (`-Pjudge=none`으로 chars 확인, 예외 없음)
- [x] +60장 원고·예제 (① ② 통과, --be 오류 0. 후보 표 부록 A)
- [x] 145장 수준별 절 6칸 (① 경고 0)
- [x] `R__seed_concepts.sql` 다시 생성, `SeedConceptsTest` (K3c_AC7·AC8)
- [x] 1회차 GMS 판정 (사람 요청, 시범 5장 → 승인 → 136장) → 커밋 (9,507 크레딧, 플래그 84, 판정 실패 29)
- [x] 나눠 판정(최대 30문장, `seed-source-v3`, 9절) 실패 테스트 → 구현
- [x] A 1회 수정 (판정 플래그 46장 + reference 4장, 49b60128) + reference 보완 5장 → v3 135장 판정(2회차) → 커밋
- [x] 플래그 목록 51장 정리 (부록 B: 어긋남 27문장 대조 = 모두 판정기 오판, 묶음별 B가 볼 것)
- [x] 산출물 09 DS-01·DS-05, 08(1.2·1.5 크레딧·3.5 사례) 갱신
- [x] reviewer 지적 사항 반영 (9d03fff3·5028fc63), Codex 3회 (aaae4764·14f0194d → COMPLETE)
- [x] PR CI 초록, B 확인 방법·@JoonseobKim 멘션
- [x] 상태 DONE (PR #289, 11/30)

## 부록 A. AC7 +60장 후보 표 (11-30)

> 근거: dev 저장소 DS-02-01(spring-boot-realworld)·DS-02-02(vue-realworld)·DS-02-03(mybatis-spring-boot-sample annotation·web)을 고정 커밋으로 받아 센 빈도(import·어노테이션·설정 키·빌드 파일·SQL 키워드)와, dev 저장소에 없는 스택(TS·React·CS)은 공식 문서 목차. eval 분할(DS-02-05~10·DS-03·DS-04)은 읽지 않았다. dev 빈도 요약: `@Param` 64 · `@AuthenticationPrincipal` 16 · `@MybatisTest` 5 · LEFT JOIN 18 · LIMIT 31 · VARCHAR 26 · TIMESTAMP 15 · PRIMARY KEY 7 · INDEX 6 · UNIQUE 3 · TRANSACTION 2 · `async`/`await` 20·23 · `export` 24 · `localStorage` 3 · `import.meta.env` 1 · `build.gradle`·`gradle-wrapper.properties`·`package.json`·`vite.config.js`·`.gitignore`·Dockerfile 없음(배포 yml). reference는 구현 중 `-Pjudge=none`으로 3,000자 이상을 확인하고, 미달이면 같은 주제의 상세 페이지로 바꾼다.

| 카테고리 | slug | 이름 | 난이도 | 근거 |
|---|---|---|---|---|
| mybatis | param-annotation | 여러 파라미터 전달 (@Param) | BEGINNER | DS-02-01·03 `@Param` 64 |
| mybatis | mybatis-test | 매퍼 슬라이스 테스트 (@MybatisTest) | JUNIOR | DS-02-01 `@MybatisTest` 5 |
| security | authentication-principal | 현재 사용자 꺼내기 (SecurityContext·@AuthenticationPrincipal) | JUNIOR | DS-02-01 `@AuthenticationPrincipal` 16 |
| security | exception-handling | 인증·인가 실패 응답 (AuthenticationEntryPoint·AccessDeniedHandler) | JUNIOR | DS-02-01 `api.security` 401·403 처리 |
| security | session-management | 세션 관리와 STATELESS | SENIOR | DS-02-01 JWT + `SessionCreationPolicy` |
| security | security-test | 보안 테스트 (@WithMockUser) | JUNIOR | DS-02-01 `@WebMvcTest` 8 + 인증 필요한 API 테스트 |
| database | datetime-types | 날짜·시간 타입 (DATETIME·TIMESTAMP) | BEGINNER | DS-02-01 TIMESTAMP 15 (schema·mapper) |
| database | primary-foreign-key | 기본 키와 외래 키 | BEGINNER | DS-02-01 PRIMARY KEY 7, 테이블 간 참조 |
| database | join | JOIN (INNER·LEFT) | BEGINNER | DS-02-01 LEFT JOIN 18 |
| database | group-by-aggregate | GROUP BY와 집계 함수 | BEGINNER | DS-02-01 COUNT 6·GROUP BY |
| database | upsert | 중복 키 처리 (UNIQUE·ON DUPLICATE KEY UPDATE) | JUNIOR | DS-02-01 UNIQUE 3 |
| database | index | 인덱스와 복합 인덱스 | JUNIOR | DS-02-01 INDEX 6 |
| database | explain | EXPLAIN 실행 계획 | JUNIOR | MySQL 8.4 최적화 목차 (인덱스 확인 수단) |
| database | isolation-level | 트랜잭션 격리 수준 (InnoDB) | SENIOR | DS-02-01 TRANSACTION, 스프링 `@Transactional`과 연결 |
| database | locking-read | 잠금 읽기 (SELECT … FOR UPDATE) | SENIOR | MySQL 8.4 InnoDB 잠금 목차 (재고·좌석 같은 동시 갱신) |
| javascript | es-modules | ES 모듈 (import·export) | BEGINNER | DS-02-02 `export` 24·import 106 |
| javascript | destructuring-spread | 구조 분해 할당과 전개 구문 | BEGINNER | DS-02-02 props·store 구조 분해 |
| javascript | optional-chaining-nullish | 옵셔널 체이닝과 널 병합 (?.·??) | BEGINNER | DS-02-02 API 응답 접근 |
| javascript | array-methods | 배열 메서드 (map·filter·reduce) | BEGINNER | DS-02-02 `.map`·`.filter` |
| javascript | equality-truthy | 동등 비교 (==·===)와 truthy·falsy | BEGINNER | MDN JS 가이드 목차 |
| javascript | web-storage | Web Storage (localStorage·sessionStorage) | BEGINNER | DS-02-02 `localStorage` 3 (토큰 저장) |
| javascript | closure | 클로저 | JUNIOR | MDN JS 가이드 목차 (컴포저블·콜백) |
| javascript | this-arrow-function | this와 화살표 함수 | JUNIOR | MDN JS 참고서 목차 |
| javascript | event-loop | 이벤트 루프와 마이크로태스크 | SENIOR | DS-02-02 `async` 20·`Promise.all` |
| tooling | git-branch-merge | Git 브랜치와 병합 (git merge) | BEGINNER | 모든 저장소 Git, 팀 프로젝트 협업 |
| tooling | git-rebase | git rebase와 merge 고르기 | JUNIOR | git-scm.com 매뉴얼 목차 |
| tooling | gitignore | .gitignore | BEGINNER | DS-02-01·02 `.gitignore` 2 |
| tooling | package-json | package.json과 의존성 버전 범위 | BEGINNER | DS-02-02 `package.json` (`^` 범위·scripts) |
| tooling | package-lock | package-lock.json과 npm ci | JUNIOR | DS-02-02 잠금 파일(`bun.lock`) |
| tooling | vite-env-mode | Vite 환경 변수와 모드 (import.meta.env) | JUNIOR | DS-02-02 `vite.config.js`·`import.meta.env` |
| tooling | gradle-dependencies | Gradle 의존성 구성 (implementation·testImplementation) | JUNIOR | DS-02-01 `build.gradle`·`gradle-wrapper.properties` |
| tooling | dockerfile | Dockerfile과 멀티 스테이지 빌드 | JUNIOR | Docker 문서 목차 (배포 이미지) |
| tooling | docker-compose | Docker Compose 서비스 정의 | JUNIOR | Docker 문서 목차 (로컬 MySQL·앱 함께 띄우기) |
| typescript | everyday-types | 기본 타입과 타입 추론 | BEGINNER | TS 핸드북 목차 |
| typescript | object-types-interface | 객체 타입 (interface·type 별칭) | BEGINNER | TS 핸드북 목차 |
| typescript | strict-mode | strict 모드 (noImplicitAny·strictNullChecks) | BEGINNER | TS 핸드북 목차 |
| typescript | narrowing | 타입 좁히기와 판별 유니언 | JUNIOR | TS 핸드북 목차 |
| typescript | ts-generics | TypeScript 제네릭 | JUNIOR | TS 핸드북 목차 |
| typescript | utility-types | 유틸리티 타입 (Partial·Pick·Omit) | JUNIOR | TS 핸드북 목차 |
| typescript | type-assertion | 타입 단언과 non-null 단언 (as·!) | JUNIOR | TS 핸드북 목차 (AI 코드의 `as` 남용) |
| typescript | unknown-never | any·unknown·never | JUNIOR | TS 핸드북 목차 |
| typescript | mapped-types | keyof와 매핑된 타입 | SENIOR | TS 핸드북 목차 |
| react | jsx-component | 컴포넌트와 JSX | BEGINNER | react.dev Learn 목차 |
| react | react-props | React props와 children | BEGINNER | react.dev Learn 목차 |
| react | use-state | useState 상태 | BEGINNER | react.dev Reference 목차 |
| react | list-key | React 리스트 렌더링과 key | BEGINNER | react.dev Learn 목차 |
| react | controlled-input | 이벤트 처리와 제어 입력 | BEGINNER | react.dev Reference 목차 |
| react | use-effect | useEffect와 정리 함수 | JUNIOR | react.dev Reference 목차 |
| react | use-context | Context로 깊이 전달 (useContext) | JUNIOR | react.dev Learn 목차 |
| react | custom-hook | 커스텀 훅과 Hook 규칙 | JUNIOR | react.dev Learn 목차 |
| react | use-memo-callback | useMemo·useCallback 메모이제이션 | SENIOR | react.dev Reference 목차 |
| cs | tcp-udp | TCP와 UDP | BEGINNER | RFC 9293·768 |
| cs | dns | DNS 이름 해석 | BEGINNER | RFC 1034 |
| cs | utf8-unicode | 문자 인코딩 (유니코드·UTF-8) | BEGINNER | RFC 3629 (MySQL `utf8mb4`와 연결) |
| cs | base64 | Base64 인코딩 | BEGINNER | RFC 4648 (JWT·Basic 인증과 연결) |
| cs | http-caching | HTTP 캐싱 (Cache-Control·ETag) | JUNIOR | MDN HTTP 가이드 목차 |
| cs | browser-rendering | 브라우저 렌더링 과정 | JUNIOR | MDN 성능 가이드 목차 |
| cs | hash-table | 해시 테이블과 equals·hashCode | JUNIOR | DS-02-01 `java.util` 130 (HashMap·Set) |
| cs | tls-https | HTTPS와 TLS 핸드셰이크 | SENIOR | RFC 8446 |
| cs | race-condition | 경쟁 상태와 동기화 | SENIOR | JLS 17장 (가상 스레드·@Async와 연결) |

## 부록 B. 플래그 목록 (2회차 뒤, 11-30 · 11/30 A→B 넘겨주기 → SF-1)

> 출처: `data/seed/source-check.json`(`seed-source-v3`, 135장 판정 + 열림 실패 10장)과 `node scripts/seed-check.mjs` 보고서 `③ 플래그 목록`(문장 옆에 근거 단락 원문이 있다). AC11에 따라 2회차 뒤에는 고치지 않았다. 플래그 1회차 84 → 2회차 51. ADVICE 비율 50% 이상 카드 0장(9절 위험 ② 해당 없음). 이해도 표본 39장 중 플래그 14장.

| 묶음 | 장수 | 카드 | B가 볼 것 |
|---|---|---|---|
| ① 어긋남 | 18장 (27문장) | cs/race-condition·tls-https, java/optional·record·sealed-class·text-block-var, javascript/equality-truthy·es-modules·optional-chaining-nullish, react/custom-hook·list-key·use-context·use-state, spring/logging, tooling/package-json, typescript/everyday-types, vue/pinia-store, web/cors | A가 25문장을 근거 단락과 대조해 보니 **모두 판정기(gpt-4.1-mini) 오판**이다 (아래 표). 보고서에서 문장과 단락을 나란히 보고 오판이 맞는지만 확인한다. 이 중 4장(race-condition·tls-https·optional-chaining-nullish·logging)은 근거 없음 30% 이상이므로 ②처럼도 본다 |
| ② 근거 없음만 | 19장 | 비율 높은 순: cs/utf8-unicode 36/58 · cs/tcp-udp 34/55 · security/method-security 31/56 · security/oauth2-login 24/50 · cs/base64 21/55 · security/session-management 19/46 · security/security-test 18/51 · security/csrf 17/53 · security/security-filter-chain 17/49 · security/authentication-authorization 16/42 · web/multipart-upload 16/46 · security/exception-handling 15/42 · spring/transactional 14/35 · spring/layered-architecture 14/46 · web/response-entity 14/45 · spring/configuration-properties 13/42 · web/jackson-json 13/42 · web/request-binding 13/43 · spring/testcontainers 12/40 | reference 한 페이지 밖의 사실(실무 함정, 다른 문서·RFC 내용, Java API)이라 근거가 없다. 근거 없음 문장이 사실인지 공식 문서로 확인하고, 틀린 것만 고친다 |
| ③ 판정 실패 | 4장 | spring/spring-boot-test · spring/transaction-propagation · typescript/type-assertion · web/rest-http-methods | GMS가 없는 단락·문장 번호를 내 조각 하나의 판정이 없다. 카드를 직접 읽는다. 재판정은 K-3d |
| ④ 열림 실패 | 10장 | database 9장(datetime-types·explain·group-by-aggregate·index·isolation-level·join·locking-read·primary-foreign-key·upsert) · mybatis/paging | dev.mysql.com이 러너 요청을 HTTP 403으로 거절한다(#280). 카드를 직접 읽는다. 대조 방법은 K-3d |

**① 어긋남 27문장 대조 (A, 11-30)**: 판정 이유가 카드 문장과 같은 말을 하거나(11문장), 근거 단락 원문이 카드 문장을 지지한다(16문장). PR 리뷰 반영으로 use-context·git-rebase 2장을 고쳐 다시 판정했다(156 크레딧): git-rebase는 플래그 없음, use-context는 어긋남 2 → 4 (같은 원인).

| 카드 | 문장 | 왜 오판인가 |
|---|---|---|
| java/optional | body-junior 41 `== Optional.empty()`로 비교하지 않는다 | 이유가 "== 비교를 권장하지 않는다" (같은 말) |
| java/record | body-junior 37 인스턴스 필드·초기화 블록은 컴파일 오류 | 이유가 같은 말 (단락 23) |
| java/text-block-var | body-junior 31 같은 줄에 쓰면 오류 | 이유가 "오류가 맞음" |
| javascript/es-modules | body-junior 47 네이티브 모듈은 확장자 생략 불가 | 이유가 같은 말 (단락 41) |
| javascript/optional-chaining-nullish | body 9 `obj?.name = "a"`는 SyntaxError | 이유가 같은 말 (단락 50) |
| react/custom-hook | body 11·summary-senior 21 생명주기 래퍼 훅을 만들지 않는다 | 이유가 "문제를 만든다고 경고" (단락 27·28) |
| react/list-key | body 8·10 인덱스·`Math.random()`을 key로 쓰지 않는다 | 이유가 같은 경고 (단락 142·143) |
| vue/pinia-store | body-senior 44·45 비공개 state 불가, 일부 반환·readonly면 SSR·devtools가 깨진다 | 이유가 같은 말 (단락 23) |
| cs/race-condition | body-beginner 28 `synchronized`가 차례 지키기 역할 | 단락 3·4가 synchronized = 모니터 잠금. 이유에 어긋나는 내용 없음 |
| cs/tls-https | body 4 핸드셰이크 = 키 교환 → 서버 매개변수 → 인증 세 단계 | RFC 8446 2절의 세 단계 그대로. 이유도 같은 순서를 말함 |
| java/sealed-class | body-junior 36 다른 패키지면 같은 이름 있는 모듈일 때만 컴파일 | 단락 35 "compile only if … in the same named module" |
| javascript/equality-truthy | body 11 `count \|\| 10`은 `0`·`""`도 기본값으로 바꾼다 | 단락 38 "`''`·`0`이 유효하면 `??`가 낫다" |
| javascript/equality-truthy | body-junior 38 `===`·`!==` 정의 | 단락 23과 같음. 이유도 "틀린 곳"을 들지 못함 |
| react/use-context | body 5·summary-junior 19·body-beginner 31·body-junior 36 `<ThemeContext value={…}>`로 제공 (재판정 뒤 번호) | 단락 28·51이 `<LevelContext value={level}>`·`<MyContext value={...}>` (React 19 문법). 판정기는 `.Provider`만 맞다고 보면서, 같은 카드의 "React 18 이하는 `.Provider`" 문장은 근거 있음으로 판정 |
| react/use-state | body-junior 37 `useState(createTodos())`는 매 렌더링 실행 | 단락 39 "함수 자체를 넘기면 초기화 때만 호출" = 같은 말의 반대쪽 |
| spring/logging | body-junior 37 레벨 값 TRACE~FATAL·OFF | 단락 20에 FATAL 포함 목록 그대로 (Logback은 FATAL을 ERROR로 매핑, 단락 6) |
| spring/logging | body-junior 43 기본은 ERROR·WARN·INFO만 | 단락 8·15 "By default, ERROR-level, WARN-level, and INFO-level messages are logged" |
| tooling/package-json | body 4·body-beginner 20 devDependencies는 패키지 루트 `npm install`·`npm link` 때 설치 | 단락 44 "installed when doing npm link or npm install from the root of a package" |
| typescript/everyday-types | body-junior 48 타입 없는 객체 속성은 `any` | 단락 19 "타입을 적지 않고 추론도 못 하면 any". 이유의 "객체 속성은 아님"은 단락에 없음 |
| web/cors | summary 2 프론트·백엔드를 따로 띄우면 바로 만난다 | "(CORS 문제를) 겪는다"를 판정기가 "요청이 닿는다"로 읽음. 문장 주어가 생략돼 모호하므로 K-3d에서 "CORS 오류를 바로 만난다"로 다듬을 후보 |

**플래그 밖 참고 (K-3d reference 재검토 후보, AC11 수정 메모)**: reference가 카드 주제의 일부만 다뤄 본문이 좁아진 카드. java/generics(JLS 4장, 경계 §4.4·소거 §4.6 본문 없음) · web/filter-interceptor(인터셉터 없음) · spring/flyway(Boot 초기화 페이지, Flyway 문서는 DS-01 밖) · typescript/unknown-never(Functions 페이지) · tooling/package-lock(`npm ci` 없음) · vue/computed-watch(watchers 기준이라 computed가 약함, 카드 분리 후보) · cs/dns(`dig` 예제의 레코드 타입·TTL이 본문에 없음) · security/jwt(RFC 7519 기준, Spring 리소스 서버·Refresh 토큰 빠짐) · spring/transactional-event-listener(2,259자, 9절 예외).
