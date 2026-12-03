# SF-1 시드 1차 플래그 확인·이해도 표본

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #298) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | SF-1 (로드맵 B, 계획 12/04~12/05 → 12/02~12/03으로 당김(결정로그 12-01, A 결정) → 실제 12/01 (PR #298), 의존 K-3c. 넘겨주기 11/30 A→B 시드 1차 플래그 목록 → 이 항목, 12/03 → 실제 12/01 B→A 고친 카드·작성 지침 → K-3d) |
| 우선순위 | T1 (기획서 7.4b "시드 플래그 확인", K-3 200장+) |
| 영역 오너 | B 김준섭 (시드 원본 `data/seed/`는 K-3 기간 A 김동환 영역. 이 항목만 B가 카드 Markdown을 고치고 PR에서 @whans1996를 멘션한다, 9절) |
| 관련 필수 요구사항 | 산출물 09 데이터셋(DS-05 시드 카드 검수 결과), 기획서 6.1절 시드 검수 4단계 중 ④ |
| 의존 spec | K-3c(플래그 목록·이해도 표본·`seed-check` 보고서), K-3a(카드 Markdown·`seed-build`·①②검사), K-3b(③ 판정·`source-check.json`), K-1(수준별 절 6칸) |
| 관련 이슈 | 없음 (#280 MySQL 403 대조 방법은 K-3d, A) |
| 승인 | 김준섭 2026-11-30 |

## 1. 목적

시드 검수 4단계의 ④ "플래그된 카드만 사람이 문서 발췌와 나란히 보고 고침 + 표본 20% 이해도"를 시드 1차 145장에 대해 한다 (기획서 6.1절, 결정로그 11-26).
K-3c가 넘긴 플래그 51장(① 어긋남 18 · ② 근거 없음 19 · ③ 판정 실패 4 · ④ 열림 실패 10)과 이해도 표본 39장(그중 플래그 14장, 표본만 25장)을 B가 확인한다. 틀린 사실과 주니어가 이해하기 어려운 절은 B가 고친다. 결과를 이 spec 부록에 남기고, 고친 카드 목록과 반복된 문제(작성 지침)를 12/03에 A의 K-3d로 넘긴다.

> 장수는 K-3c spec 부록 B(11-30, PR #289 머지 전)의 값이다. 머지본의 `node scripts/seed-check.mjs` 보고서와 다르면 **머지본을 따르고** 부록 머리에 차이를 적는다.

## 2. 수용 기준 (Acceptance Criteria)

> 이 항목은 코드를 바꾸지 않는다. 확인은 부록 표(사람 판단 기록)와 기존 검사(`seed-check` ①② · `seed-build --check` · `SeedConceptsTest` · CI)로 한다. 실제 LLM은 부르지 않는다 (절대 규칙 6, 재판정은 K-3d).

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | K-3c 머지 뒤 develop | B가 자기 PC에서 `node scripts/seed-check.mjs --be`를 돌리면 | `.harness/seed-check/report.md`의 ③ 플래그 목록·이해도 표본으로 확인 대상(플래그 ∪ 표본)이 정해지고, 부록 머리에 대상 장수(묶음별·표본만)와 K-3c 부록 B와의 차이를 적는다. 근거 단락 원문이 필요하면 `cd backend && ./gradlew seedSource -Pjudge=none`(GMS 없음) 뒤 다시 `seed-check`한다 |
| AC2 | 작업표 | Claude Code가 확인 대상 카드마다 작업표를 만들면 | 작업표는 `.harness/sf1/<category>__<slug>.md`(커밋하지 않음, 문서 발췌가 들어가므로)에 둔다. 판정 문장(어긋남·근거 없음)마다 **DS-01 호스트**(`data/datasets.json` DS-01 `sources`)의 공식 문서에서 찾은 근거 위치(URL·절 제목)와 AI 제안(`근거 찾음` / `못 찾음` / `틀린 듯`)이 있다. AI 제안은 참고일 뿐이고, 부록에 적는 결과는 B가 근거 위치를 직접 열어 보고 정한 것이다. 열 수 없는 페이지(④ dev.mysql.com 403)는 B가 브라우저로 본다 |
| AC3 | ① 어긋남 18장 (27문장) | B가 확인하면 | 부록 A-1에 **27문장 모두** 한 줄씩 있다: 카드, 절·문장 번호, 결과(`오판 확인` / `고침` / `지움`), 근거(단락 번호 또는 URL·절). `오판 확인`은 근거 단락이 카드 문장을 지지하는 경우만 쓴다. ①의 4장(race-condition·tls-https·optional-chaining-nullish·logging)은 AC4 규칙으로도 본다 |
| AC4 | ② 근거 없음 19장 (+ ①의 4장) | B가 근거 없음 문장을 확인하면 | 부록 A-2에 카드마다 근거 없음 문장 수와 결과별 수(`근거 확인` · `고침` · `지움` · `사실 주장 아님으로 바꿈`)가 있고 합이 맞는다. **틀린 문장은 고치거나 지우고, 공식 문서에서 근거를 찾지 못한 사실 문장은 지우거나 사실을 주장하지 않는 문장으로 바꾼다** (senior "근거 있는 것만", 기획서 6.1절). 고친·지운 문장은 "전 → 후" 요지와 근거 URL을 한 줄씩 적는다 |
| AC5 | ③ 판정 실패 4장 · ④ 열림 실패 10장 | B가 카드를 직접 읽으면 | 부록 A-3에 카드마다 결과(`이상 없음` / `고침` + 고친 문장 요지·근거 URL)가 있다. ④ database 9장·mybatis/paging의 reference(MySQL 매뉴얼)는 **링크만** 출처라 매뉴얼 문장을 옮기지 않고 우리 말로 고친다 (K-3c 9절 리뷰 반영) |
| AC6 | 이해도 표본 39장 | B가 "주니어가 읽고 이해되나" 관점으로 읽으면 | 부록 B에 카드마다 수준 3칸(beginner·junior·senior)과 종합(`○` 이해됨 / `△` 고침 / `✕` 다시 써야 함 → K-3d)이 있다. 판정 기준은 3절 체크리스트다. `△`는 B가 고치고 고친 절을 적는다. `✕`는 고치지 않고 이유와 함께 K-3d로 넘긴다. 부록 B 끝에 카테고리별 ○·△·✕ 수와 표본 전체 이해됨 비율을 적는다 |
| AC7 | B가 카드를 고쳤을 때 | 커밋 전 검사를 하면 | 고친 카드의 `name`·`category`·`difficulty`·파일 경로(slug)는 그대로이고 카드는 145장 그대로다. 각 절 길이 제한(summary 300자·body 10,000자 등)을 지킨다. `node scripts/seed-build.mjs`로 `R__seed_concepts.sql`을 다시 만들고 `seed-build --check`·`seed-check --be` ①② **오류 0**, `SeedConceptsTest` 통과, CI 초록이다. 고칠 때 eval 분할 데이터(DS-02-05~10·DS-03·DS-04)를 열지 않는다 (절대 규칙 11) |
| AC8 | 고친 카드 | 다시 `seed-check`를 돌리면 | 고친 카드는 ③ `판정 낡음`(카드 문장이 바뀜) 경고가 되고, 낡음 수 = 부록 C 고친 카드 수다. 이 항목에서 GMS로 다시 판정하지 않는다 (9절). reference를 바꾼 카드는 DS-01 호스트 안에서만 바꾸고 부록 C에 전·후 URL을 적는다 |
| AC9 | 12/03 넘겨주기 B→A | PR을 올리면 | 부록 C에 (1) 고친 카드 목록(경로·묶음·바뀐 절) = K-3d 재판정 대상, (2) `✕`·고치지 않고 넘긴 카드와 이유, (3) **K-3d 작성 지침**: 두 번 이상 나온 문제 유형마다 예시 카드와 고친 방향이 있다. PR 본문 "K-3d에 넘기는 것"에 같은 요약과 @whans1996 멘션을 둔다 |
| AC10 | 산출물 | PR을 올리면 | `docs/산출물/09-데이터셋.md` DS-05 절에 ④ 사람 검수 결과 한 단락(확인 장수, 묶음별 결과 수, 판정기 오판 확인 수, 표본 이해됨 비율, 재판정은 K-3d)이 있고, 작업로그 `AI 활용` 줄에 판정기(gpt-4.1-mini) 오판·AI 작업표 사례를 적는다. NOW·작업로그·PR에 eval 라벨 내용을 적지 않는다 |

## 3. 이해도 체크리스트 (AC6)

기획서 6.1절 수준 기준표를 읽는 사람 기준으로 바꾼 것이다. 칸마다 셋 다 맞으면 `○`, 하나라도 어긋나 고칠 수 있으면 `△`, 절 전체를 다시 써야 하면 `✕`.

| 수준 | 확인할 것 |
|---|---|
| beginner | ① 처음 나오는 용어를 그 자리에서 풀이한다 ② 비유가 실제 동작과 어긋나는 오해를 만들지 않는다 ③ 코드를 몰라도 "이게 왜 필요한지"가 남는다 |
| junior | ① 실제 메서드·어노테이션·설정 이름이 나온다 ② 호출·실행 순서가 있다 ③ "왜 이 순서·이 방식인가"가 한 문장 이상 있다 |
| senior | ① 기본 동작 설명을 되풀이하지 않는다 ② 설계 의도·다른 선택지 중 하나 이상 ③ 위험은 근거가 있는 것만 (AC4 규칙) |
| 공통 | 예제 코드가 본문 설명과 맞는다 · 같은 카드의 세 수준이 서로 모순되지 않는다 · 공통 `summary`·`body`가 수준 절과 모순되지 않는다 |

## 4. API 계약

없음.

## 5. DB 변경

- Flyway: 없음. `R__seed_concepts.sql`만 `seed-build`로 다시 만든다 (반복 마이그레이션, 체크섬이 바뀌면 다시 적용).
- 사용 테이블: `concepts` (시드 upsert 규칙 그대로, 이름·카테고리를 바꾸지 않으므로 새 행이 생기지 않는다)

## 6. 프론트엔드

없음 (카드 상세 수준 탭은 K-1·CD-1a에 있다).

## 7. LLM

| 항목 | 내용 |
|---|---|
| 실제 호출 | 없음 (GMS 크레딧 0). 고친 카드 재판정은 K-3d가 2차 카드와 함께 한다 |
| Claude Code 사용 | 작업표 준비만(AC2): 문장별 공식 문서 근거 위치 찾기와 제안. 판단·수정 결정은 B가 하고, 수정 문장은 B가 확인한 근거에 맞춘다. 카드 초안을 쓴 것도 Claude Code라 같은 계열이므로, 작업표의 `근거 찾음`도 B가 원문을 열어 확인하기 전에는 부록에 `근거 확인`으로 적지 않는다 |
| 데이터 | DS-01 공식 문서만. eval 분할은 열지 않는다 (절대 규칙 11) |

## 8. 테스트 계획

| AC | 확인 위치 | 종류 |
|---|---|---|
| AC1 | 부록 머리 대상 장수 ↔ `report.md` ③ 플래그 목록·이해도 표본 | 리뷰 |
| AC2 | `.harness/sf1/` 작업표 존재 (커밋 안 함), `git status`에 `.harness` 없음 | 수동 |
| AC3~AC6 | 부록 A-1~A-3·B 행 수 = 대상 문장·카드 수, 결과별 합계 | 리뷰 (`reviewer`) |
| AC7 | `node scripts/seed-build.mjs --check`, `node scripts/seed-check.mjs --be` ①② 오류 0, `SeedConceptsTest`, pre-push·CI | 기존 node:test·BE 통합·CI |
| AC8 | `seed-check` 요약 줄 `낡음 n` = 부록 C 고친 카드 수 | 수동 |
| AC9·AC10 | PR 본문·부록 C·09 DS-05 절 | 리뷰 |

## 9. 결정

- (정함, 11-30 사용자 선택) ① **B가 카드 Markdown을 직접 고친다** (기획서 6.1절 ④ "사람이 고침", K-3c 범위 밖 "플래그 카드를 사람이 고치는 일 → SF-1(B)"). `data/seed/`·`R__seed_concepts.sql`은 K-3 기간 A 영역이지만 SF-1·SF-2 PR만 예외로 B가 고치고 @whans1996를 멘션한다. K-3d(12/09~) 전에 머지하므로 겹치지 않는다. ② **재판정은 하지 않고 K-3d가 2차 카드와 함께 판정**한다 (SF-1 크레딧 0, 잔여 크레딧은 12-09 만료 전 EV-2·F-27b 몫). ③ 확인 결과는 **이 spec 부록**에 남기고 SF-2가 같은 형식을 쓴다. ④ **Claude Code는 작업표 준비만** 하고 판단·수정은 사람이 한다. 결정로그 11-30.
- 새 넘겨주기: **12/03 B→A SF-1 → K-3d** (처음 12/05 → B가 12/02로 당겼다가 A가 12/02~12/03 일정에 맞춰 12/03으로 정함, 결정로그 12-01) (고친 카드 목록·작성 지침 → 재판정 대상·2차 카드 작성). 로드맵 넘겨주는 시점 표에 있다. K-3d가 SF-1 고친 카드를 2차 카드와 함께 ③ 다시 판정한다 (**A 확인됨**, 결정로그 12-01 A 행, K-3d 의존에 SF-1 추가).
- 위험 ① 분량: 확인 대상 약 76장(플래그 51 + 표본만 25), 판정 문장 458개(어긋남 27 + 근거 없음 431)를 이틀에 본다. 순서는 ① 어긋남(A 대조가 있어 빠름) → ③④ 직접 읽기 → ② 근거 없음 → 표본만 25장. 12/03 오후까지 남은 것은 부록에 `미확인`으로 적고 K-3d로 넘긴다 (SF-2 기간에 같이 보지 않는다. SF-2는 2차 카드만 → 12-02 SF-2 spec에서 K-3d 재판정에 다시 플래그된 SF-1 고친 카드와 ✕ 4장도 SF-2가 보기로 바꿈, 결정로그 12-02).
- 위험 ② 같은 계열 확인: 작업표를 만드는 Claude Code가 초안을 쓴 모델과 같은 계열이라 같은 오류를 놓칠 수 있다. 그래서 `근거 확인`은 B가 원문을 연 경우만 적는다 (AC2·7절).
- 위험 ③ 라이선스: 링크만 출처(MySQL·Gradle·Pro Git)와 CC-BY-SA(MDN) 문장을 그대로 옮기지 않는다. 카드는 우리가 쓴 글이다 (K-3c AC6·9절).

## 10. 범위 밖

- GMS 재판정, ③ 판정 방식 변경, `seed-check`·`seedSource` 러너 변경 (A, K-3d)
- 카드 추가·삭제·이름 변경, 카테고리 배분, 200장+ (K-3d)
- MySQL 403 대조 방법 (#280, K-3d)
- 2차 카드 확인 (SF-2)
- 카드 화면·API 변경

## 11. 구현 체크리스트

- [x] 브랜치 `feature/SF-1-seed-review-batch1` (11-30, spec 승인)
- [x] K-3c(PR #289) 머지 확인 → `git merge origin/develop`
- [x] `seed-check --be` 보고서로 대상 확정 (AC1), `-Pjudge=none`으로 근거 단락 받기
- [x] 작업표 `.harness/sf1/` (AC2, 12-01: 76장·AI 칸 전부, ①③④는 Claude 직접, ②·표본은 Sonnet 서브에이전트 8개)
- [x] ① 어긋남 27문장 (AC3) → ③④ 14장 (AC5) → ② 근거 없음 (AC4) → 표본 (AC6) (12-01)
- [x] `seed-build` → `seed-build --check`·`seed-check --be`·`SeedConceptsTest` (AC7, 커밋 hook 관련 테스트 통과. CI는 PR에서)
- [x] 낡음 수 대조 (AC8, 낡음 32 = 고친 36 − ④ 3 − 예제만 1), 부록 C·작성 지침 (AC9)
- [x] 09 DS-05 절, 작업로그 AI 활용 (AC10)
- [x] /pr-review (PR #298, 본문 `Roadmap: SF-1`, @whans1996, reviewer 반영 `24c492d`, Codex ✅ `24c492d`), 상태 DONE (12-01)

## 부록 A. 플래그 확인 (K-3c 머지본 기준)

> 대상 (AC1, 12-01 js-home): develop `2ac2e2e`(K-3c PR #289 머지본)에서 `node scripts/seed-check.mjs --be` → 카드 145장 · 오류 0 · ③ 판정 135 · 플래그 51 · 낡음 0.
>
> - 플래그 51장: ① 어긋남 **18장(27문장)** · ② 근거 없음 **19장** · ③ 판정 실패 **4장** · ④ 열림 실패 **10장**(dev.mysql.com HTTP 403: database 9 · mybatis/paging). ①②가 겹치는 4장(race-condition·tls-https·optional-chaining-nullish·logging)은 ①에 센다.
> - ② 근거 없음 문장: ② 19장 357문장 + ①의 4장 74문장 = **431문장**. 확인할 판정 문장은 27 + 431 = 458개.
> - 이해도 표본 **39장**(카테고리마다 max(3, ceil(20%)), 경로 해시순): 플래그 14장 · **표본만 25장**. 카테고리별 java 4 · spring 5 · web 3 · security 3 · mybatis 3 · vue 3 · database 3 · javascript 3 · tooling 3 · typescript 3 · react 3 · cs 3.
> - 확인 대상 = 플래그 ∪ 표본 = **76장**.
> - K-3c 부록 B와의 차이: **없음** (묶음별 장수·문장 수·표본 모두 같다).
> - 근거 단락: `./gradlew seedSource -Pjudge=none`(12-01, GMS 호출 0, `source-check.json` 변경 없음) 뒤 플래그 39장에 발췌가 붙었다. 빠진 12장 = ④ 10장 + typescript 2장(everyday-types·type-assertion: 판정 뒤 TypeScript 핸드북 페이지가 바뀌어 단락 번호가 맞지 않음 → 페이지를 직접 연다).
> - ② java 경고(`cannot find symbol`, 사용자 클래스를 참조하는 예제)는 기존 경고이고 이 항목 범위 밖이다.

### A-1. ① 어긋남

| 카드 | 절·문장 | 결과 | 근거 |
|---|---|---|---|
| cs/race-condition | body-beginner #28 | 오판 확인 | https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html#jls-17.1 · 17.1 Synchronization |
| cs/tls-https | body #4 | 오판 확인 | https://www.rfc-editor.org/rfc/rfc8446#section-2 · 2. Protocol Overview |
| java/optional | body-junior #41 | 오판 확인 | https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html#empty() · empty() API Note |
| java/record | body-junior #37 | 오판 확인 | https://docs.oracle.com/en/java/javase/17/language/records.html · 예제 주석 (instance initializer) |
| java/sealed-class | body-junior #36 | 오판 확인 | https://docs.oracle.com/en/java/javase/17/language/sealed-classes-and-interfaces.html · same named module |
| java/text-block-var | body-junior #31 | 오판 확인 | https://docs.oracle.com/en/java/javase/17/text-blocks/index.html#text-block-syntax · Text Block Syntax |
| javascript/equality-truthy | body #11 | 오판 확인 | https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Expressions_and_operators#logical_operators · Logical operators |
| javascript/equality-truthy | body-junior #38 | 오판 확인 | https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Expressions_and_operators#comparison_operators · 비교 연산자 표 |
| javascript/es-modules | body-junior #47 | 오판 확인 | https://developer.mozilla.org/ko/docs/Web/JavaScript/Guide/Modules#importing_features_into_your_script · 기능 가져오기 |
| javascript/optional-chaining-nullish | body #9 | 오판 확인 | https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Operators/Optional_chaining · 할당자 왼쪽에서 유효하지 않음 |
| react/custom-hook | body #11 | 오판 확인 | https://react.dev/learn/reusing-logic-with-custom-hooks#keep-your-custom-hooks-focused-on-concrete-high-level-use-cases · lifecycle Hooks |
| react/custom-hook | summary-senior #21 | 고침 | 같은 절 "the linter only checks direct useEffect calls". "지나치게 추상적이거나 … 의존성 검사를 무력화" → "생명주기를 흉내 내는 훅은 린터가 의존성을 검사하지 못하게 해" (추상화 부분은 근거 없음) |
| react/list-key | body #8 | 오판 확인 | https://react.dev/learn/rendering-lists#why-does-react-need-keys · Pitfall (index as a key) |
| react/list-key | body #10 | 오판 확인 | https://react.dev/learn/rendering-lists#why-does-react-need-keys · Pitfall (keys on the fly) |
| react/use-context | body #5 | 오판 확인 | https://react.dev/learn/passing-data-deeply-with-context#step-3-provide-the-context · React 19 `<Context value>` (판정기가 옛 `.Provider` 기준) |
| react/use-context | summary-junior #19 | 오판 확인 | 같은 페이지 #recap |
| react/use-context | body-beginner #31 | 오판 확인 | 같은 페이지 #recap |
| react/use-context | body-junior #36 | 오판 확인 | 같은 페이지 #step-3-provide-the-context |
| react/use-state | body-junior #37 | 오판 확인 | https://react.dev/reference/react/useState#avoiding-recreating-the-initial-state |
| spring/logging | body-junior #37 | 오판 확인 | https://docs.spring.io/spring-boot/reference/features/logging.html#features.logging.log-levels · Log Levels |
| spring/logging | body-junior #43 | 오판 확인 | https://docs.spring.io/spring-boot/reference/features/logging.html#features.logging.console-output · Console Output |
| tooling/package-json | body #4 | 오판 확인 | https://docs.npmjs.com/cli/v11/configuring-npm/package-json#devdependencies · devDependencies |
| tooling/package-json | body-beginner #20 | 오판 확인 | 같은 절 |
| typescript/everyday-types | body-junior #48 | 오판 확인 | https://www.typescriptlang.org/docs/handbook/2/everyday-types.html#object-types · Object Types |
| vue/pinia-store | body-senior #44 | 오판 확인 | https://pinia.vuejs.org/core-concepts/#Setup-Stores · private state |
| vue/pinia-store | body-senior #45 | 오판 확인 | 같은 절 (readonly → SSR·devtools·plugins) |
| web/cors | summary #2 | 고침 | https://docs.spring.io/spring-framework/reference/web/webmvc-cors.html#mvc-cors-intro · 뜻은 맞으나 목적어 생략: "바로 만난다" → "바로 CORS 오류를 만난다" |

> A-1 합계 (12-01): 27문장 · 오판 확인 25 · 고침 2(react/custom-hook·web/cors) · 지움 0. 판정기 어긋남 27문장 모두 근거 단락이 카드 내용을 지지했다 (금지문을 반대로 읽기, React 19 `<Context value>` 문법 4문장, 판정기 이유가 카드와 같은 말을 하면서 어긋남 판정 등). 고침 2건은 사실 오류가 아니라 근거 밖 표현·주어 생략.

### A-2. ② 근거 없음

> 결과 (12-01): ② 23장 431문장. 작업표 AI가 `못 찾음`·`틀린 듯`으로 본 69문장은 B가 모두 판단했고, AI가 `사실 주장 아님`으로 본 95문장은 B가 목록을 훑어 확인했다. AI가 `근거 찾음`으로 본 267문장은 카드마다 1문장(23문장)을 B가 근거 위치를 열어 확인했고, 나머지 244문장은 `미확인`으로 K-3d 재판정에 넘긴다 (9절 위험 ①·②: 같은 계열 모델이 찾은 근거를 사람 확인으로 적지 않는다). `사실 주장 아님` = 권고·조건형으로 바꾼 문장 + 원래 사실 주장이 아닌 문장.

| 카드 | 근거 없음 | 근거 확인 | 고침 | 지움 | 사실 주장 아님 | 미확인 | 고친 문장 (전 → 후 · 근거 URL) |
|---|---|---|---|---|---|---|---|
| cs/base64 | 21 | 1 | 0 | 0 | 4 | 16 | 그 밖 권고·조건형으로 바꿈 1 |
| cs/race-condition | 22 | 1 | 0 | 0 | 7 | 14 | 그 밖 권고·조건형으로 바꿈 2 |
| cs/tcp-udp | 34 | 1 | 0 | 0 | 8 | 25 | - |
| cs/tls-https | 17 | 1 | 0 | 0 | 4 | 12 | - |
| cs/utf8-unicode | 36 | 2 | 0 | 0 | 11 | 23 | 그 밖 권고·조건형으로 바꿈 1 |
| javascript/optional-chaining-nullish | 19 | 1 | 0 | 0 | 7 | 11 | 그 밖 권고·조건형으로 바꿈 1 |
| security/authentication-authorization | 16 | 1 | 1 | 0 | 7 | 7 | beginner #18 Role 정의 → "사용자 종류를 나타내는 권한, `ROLE_` 접두어" · https://docs.spring.io/spring-security/reference/servlet/authorization/architecture.html#authz-authorities |
| security/csrf | 17 | 1 | 3 | 0 | 2 | 11 | body #9 "경로 제한(Path)" 삭제 (Path는 보안 수단 아님) · https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Set-Cookie<br>body #8 "인증을 `Authorization: Bearer` 헤더로만 하는 API(…" → "브라우저가 쿠키로 자동 인증하지 않는 API(예: `Authorization: Bearer` 헤더만 쓰고 J…" · https://docs.spring.io/spring-security/reference/features/exploits/csrf.html#csrf-when<br>body-senior #46 "보호를 기본값으로 켜고 끄는 쪽을 명시적으로 만든 것이 핵심이다.…" → "보호가 기본으로 켜져 있어 끄려면 코드로 명시해야 한다.…" · https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html#disable-csrf<br>그 밖 권고·조건형으로 바꿈 1 |
| security/exception-handling | 15 | 1 | 0 | 0 | 10 | 4 | 그 밖 권고·조건형으로 바꿈 2 |
| security/method-security | 31 | 1 | 0 | 0 | 8 | 22 | 그 밖 권고·조건형으로 바꿈 2 |
| security/oauth2-login | 24 | 1 | 2 | 0 | 11 | 10 | body #7 "처음 로그인한 사용자는 `OAuth2UserService`를 구현해 우리…" → "`OAuth2UserService`는 제공자에게서 사용자 정보를 받아 오는 단계다. 처음 로그인한 사용자를 …" · https://docs.spring.io/spring-security/reference/servlet/oauth2/login/advanced.html#oauth2login-advanced-map-authorities-oauth2userservice<br>body-senior #52 "`user-name-attribute`를 잘못 지정하면 사용자 식별 기준…" → "`user-name-attribute`는 사용자 정보에서 사용자 이름(식별자)으로 쓸 속성을 정한다.…" · https://docs.spring.io/spring-security/reference/servlet/oauth2/login/core.html#oauth2login-boot-property-mappings<br>그 밖 권고·조건형으로 바꿈 7 |
| security/security-filter-chain | 17 | 4 | 0 | 0 | 3 | 10 | 그 밖 권고·조건형으로 바꿈 3 |
| security/security-test | 18 | 1 | 0 | 0 | 8 | 9 | - |
| security/session-management | 19 | 1 | 0 | 1 | 6 | 11 | body #9 지움 "세션 기반 설정을 그대로 두는 AI 코드가 흔하다."<br>그 밖 권고·조건형으로 바꿈 1 |
| spring/configuration-properties | 13 | 2 | 2 | 0 | 1 | 8 | body #7 "환경변수로" → "환경변수나 configtree처럼 파일 밖에서" · https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.files.configtree<br>senior #48 "빈 `Optional`이 바인딩" → "빈 `Optional`이 아니라 `null`이 바인딩" (사실 오류) · https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.typesafe-configuration-properties.constructor-binding<br>그 밖 권고·조건형으로 바꿈 1 |
| spring/layered-architecture | 14 | 1 | 1 | 0 | 8 | 4 | body-junior #39 "스캔이 먼저 끝나야 어떤 구현(예: `@Repository`가 붙은 `J…" → "스캔이 후보 클래스(예: `@Repository`가 붙은 `JpaMovieFinder`)를 빈으로 등록해야 …" · https://docs.spring.io/spring-framework/reference/core/beans/classpath-scanning.html#beans-scanning-autodetection<br>그 밖 권고·조건형으로 바꿈 6 |
| spring/logging | 16 | 1 | 3 | 0 | 9 | 3 | body #11·#12 "`System.out.println`은 레벨·시간·스레드 정보가 없고 끌…" → "로거를 쓰면 시간·레벨·스레드 정보가 붙고 레벨로 출력을 조절할 수 있으니, 서버 코드에서는 `System.…" · https://docs.spring.io/spring-boot/reference/features/logging.html#features.logging.log-format<br>body-junior #42 "2. 그 로거에 설정된 레벨과 비교한다.…" → "2. 그 로거에 설정한 레벨(`logging.level.<이름>`)보다 낮은 메시지는 걸러진다.…" · https://docs.spring.io/spring-boot/reference/features/logging.html#features.logging.log-levels<br>그 밖 권고·조건형으로 바꿈 9 (body-junior #46 설계 이유 문장 포함) |
| spring/testcontainers | 12 | 1 | 0 | 0 | 3 | 8 | 그 밖 권고·조건형으로 바꿈 3 |
| spring/transactional | 14 | 1 | 0 | 0 | 4 | 9 | 그 밖 권고·조건형으로 바꿈 2 |
| web/jackson-json | 13 | 1 | 1 | 1 | 5 | 5 | body #4 지움 "날짜(`LocalDateTime`)는 ISO-8601 문자열로 나간다." (Boot 문서에 기본 형식 근거 없음. 형식을 바꾸는 속성은 Jackson 버전마다 달라 쓰지 않음)<br>body #5 "`@JsonProperty`, `@JsonIgnore`로 이름과 포함 여…" → "Jackson 애너테이션(`@JsonProperty`, `@JsonIgnore` 등)으로 이름과 포함 여부를…" · https://docs.spring.io/spring-framework/reference/web/webmvc/message-converters.html<br>그 밖 권고·조건형으로 바꿈 3 |
| web/multipart-upload | 16 | 1 | 1 | 0 | 6 | 8 | body #11 "확장자와 `Content-Type`은 클라이언트가 바꿀 수 있다." → "파일 이름은 클라이언트가 보낸 값이라 그대로 믿지 않고, `Content-Type`도 마찬가지로 본다." · https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/multipart/MultipartFile.html#getOriginalFilename() ("as supplied by the client")<br>그 밖 권고·조건형으로 바꿈 3 (body #12 허용 목록·매직 바이트 포함) |
| web/request-binding | 13 | 1 | 0 | 0 | 7 | 5 | - |
| web/response-entity | 14 | 1 | 0 | 0 | 4 | 9 | - |
| **합계** | **431** | 28 | 14 | 2 | 143 | 244 | |

### A-3. ③ 판정 실패 · ④ 열림 실패

| 카드 | 묶음 | 결과 | 고친 문장 · 근거 URL |
|---|---|---|---|
| spring/spring-boot-test | ③ | 이상 없음 | `@WebMvcTest` + `@AutoConfigureRestTestClient` 문장은 같은 reference 페이지 Auto-configured Spring MVC Tests 절("A RestTestClient that uses the Mock MVC infrastructure will then be auto-configured")과 예제에 있다 |
| spring/transaction-propagation | ③ | 고침 | body 주의: "안쪽 REQUIRED 메서드에서 예외를 잡아 삼켜도" → "안쪽 REQUIRED 메서드가 던진 예외를 바깥에서 잡아 삼켜도" (안쪽 메서드 안에서 잡으면 프록시까지 예외가 오지 않아 rollback-only가 표시되지 않음) · https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/tx-propagation.html#tx-propagation-required |
| typescript/type-assertion | ③ | 이상 없음 | 판정 실패는 판정 뒤 핸드북 페이지가 바뀐 단락 번호 문제. 내용은 https://www.typescriptlang.org/docs/handbook/2/everyday-types.html#type-assertions 와 맞음 |
| web/rest-http-methods | ③ | 고침 | body-junior 멱등과 안전: "POST는 멱등이 아니다. 그래서" → "POST는 안전하지 않은 메서드라" (캐시 재사용 불가 이유는 unsafe) · https://www.rfc-editor.org/rfc/rfc9110#section-9.3.3 |
| database/datetime-types | ④ | 이상 없음 | https://dev.mysql.com/doc/refman/8.4/en/datetime.html (브라우저) · TIMESTAMP 범위·time_zone 변환 |
| database/explain | ④ | 이상 없음 | https://dev.mysql.com/doc/refman/8.4/en/explain-output.html (브라우저) · type·Extra 표 |
| database/group-by-aggregate | ④ | 이상 없음 | https://dev.mysql.com/doc/refman/8.4/en/aggregate-functions.html (브라우저) · 행이 없으면 SUM() NULL. MyBatis 기본형 NULL 반환 실패는 실제 동작이나 DS-01 근거 없음(② 대상 아님) |
| database/index | ④ | 이상 없음 | https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html (브라우저) · leftmost prefix |
| database/isolation-level | ④ | 고침 | body 핵심 첫 줄: "다른 트랜잭션의 커밋된 변경을 언제부터 보느냐" → "다른 트랜잭션의 변경을 언제부터, 커밋 전 값까지 볼지" (바로 뒤 READ UNCOMMITTED와 어긋남) · https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html |
| database/join | ④ | 이상 없음 | https://dev.mysql.com/doc/refman/8.4/en/join.html (브라우저) · LEFT JOIN NULL 채움 |
| database/locking-read | ④ | 이상 없음 | https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html (브라우저) · NOWAIT·SKIP LOCKED |
| database/primary-foreign-key | ④ | 이상 없음 | https://dev.mysql.com/doc/refman/8.4/en/create-table-foreign-keys.html (브라우저) · 정수 FK 크기·부호 |
| database/upsert | ④ | 이상 없음 | https://dev.mysql.com/doc/refman/8.4/en/insert-on-duplicate.html (브라우저) · 영향 행 수 1·2·0 |
| mybatis/paging | ④ | 고침 | body-senior 포기한 것: "databaseId가 있는 것과 없는 것이 함께 있으면 뒤쪽은 무시된다" → "databaseId가 없는 쪽이 무시된다" · https://mybatis.org/mybatis-3/ko/configuration.html#databaseIdProvider ("the latter will be discarded"). reference(MySQL select.html, 결정로그 236)는 바꾸지 않고 sqlmap-xml.html 제안을 부록 C로 넘긴다. flushInterval 문장은 MyBatis 문서 표현과 같아 그대로 |

> A-3 합계 (12-01): 14장 · 이상 없음 10 · 고침 4 (transaction-propagation·rest-http-methods·isolation-level·paging). 고친 4건은 판정기가 못 본(③ 실패·④ 403) 사실 오류다. ④ 카드는 판정 결과가 없어(열림 실패) 고쳐도 `판정 낡음`이 되지 않는다 → AC8 대조는 "낡음 수 = 고친 카드 수 − 고친 ④ 카드 수"로 한다 (12-01: 낡음 4 = 고친 6 − ④ 2).

## 부록 B. 이해도 표본

| 카드 | 플래그 | beginner | junior | senior | 종합 | 고친 절 / 넘기는 이유 |
|---|---|---|---|---|---|---|
| cs/dns | - | ○ | △ | △ | ✕ | K-3d로 넘김: junior 순서에 실제 이름(A·CNAME·TTL·dig)이 없고 senior 첫 문단이 junior 되풀이, 예제의 레코드·TTL·옵션이 본문에 없음 → junior·senior·예제 다시 맞추기 |
| cs/hash-table | - | ○ | ○ | ○ | ○ | - |
| cs/http-caching | - | ○ | ○ | ○ | ○ | - |
| database/group-by-aggregate | ④ | ○ | ○ | △ | △ | senior: "빈 입력에 NULL" 일반화에 "(`COUNT`는 0)" 추가 |
| database/locking-read | ④ | ○ | ○ | ○ | ○ | - |
| database/primary-foreign-key | ④ | ○ | ○ | ○ | ○ | - |
| java/completable-future | - | ○ | △ | ○ | △ | junior 핵심(공통 body 핵심도 같이): `handle`·`whenComplete`·`exceptionally` 이름 추가 |
| java/exception-custom | - | ○ | ○ | ○ | ○ | - |
| java/pattern-matching-switch | - | ○ | △ | ○ | △ | junior 순서: 4. 위에서부터 첫 일치 case 하나만 실행 추가 |
| java/virtual-thread | - | ○ | ○ | ○ | ○ | - |
| javascript/array-methods | - | ○ | ○ | ○ | ○ | - |
| javascript/es-modules | ① | ○ | ○ | △ | △ | 예제: import 경로 `./api/user.js` → `../api/user.js` (views 기준 오류). senior 되풀이(대가·위험)는 부록 C |
| javascript/optional-chaining-nullish | ① | ○ | ○ | ○ | ○ | - |
| mybatis/dynamic-sql | - | ○ | ○ | ○ | ○ | - |
| mybatis/generated-keys | - | ○ | ○ | △ | △ | senior 위험: junior와 겹치는 keyColumn 항목 삭제 |
| mybatis/n-plus-one | - | ○ | ○ | ○ | ✕ | 공통(예제 ≠ 본문) → K-3d로 넘김: 예제는 IN 일괄 조회인데 본문은 조인+resultMap 해법만 설명 → 예제나 본문 다시 쓰기 |
| react/list-key | ① | ○ | ○ | ○ | ○ | - |
| react/react-props | - | △ | ○ | △ | △ | beginner 용어: JSX 풀이 추가. senior 마지막 문단 되풀이는 부록 C |
| react/use-memo-callback | - | ○ | ○ | ○ | ○ | - |
| security/security-filter-chain | ② | ○ | ○ | ○ | ○ | - |
| security/security-test | ② | ○ | ○ | ○ | ○ | - |
| security/session-management | ② | △ | ○ | ○ | △ | beginner 용어: JWT 풀이 추가 |
| spring/component-scan | - | ○ | △ | ○ | △ | junior: 순서 절(훑기 → 후보 → 빈 등록·주입)과 이유 추가 |
| spring/logging | ① | ○ | ○ | ○ | ○ | - |
| spring/spring-boot-test | ③ | ○ | △ | ○ | △ | junior 순서: 요청 전에 대답을 정해야 하는 이유 한 문장 추가 |
| spring/testcontainers | ② | △ | ○ | ○ | △ | beginner 용어: 이미지 예시 `neo4j:5` → `mysql:8.4`. junior의 neo4j 코드(공식 문서 예)와 MySQL 예제 불일치는 부록 C |
| spring/transactional | ② | ○ | △ | ○ | △ | junior 주의: 롤백 규칙에 `@Transactional(rollbackFor = ...)` 추가 |
| tooling/git-branch-merge | - | ○ | ○ | △ | △ | senior 위험: 근거 없고 모호한 3방향 병합 항목 삭제 |
| tooling/gitignore | - | ○ | ○ | ○ | ○ | - |
| tooling/gradle-dependencies | - | ○ | ○ | ○ | ○ | - |
| typescript/mapped-types | - | ○ | ○ | △ | △ | senior: junior와 겹치는 TS 4.1 문장 삭제, 예제에 없는 이름(RemoveKindField·ExtractPII)을 예제 `RemoveKind`·설명으로 맞춤 |
| typescript/strict-mode | - | ○ | ○ | ○ | ○ | - |
| typescript/ts-generics | - | ○ | ○ | △ | △ | summary-senior: "제약과 기본값으로 균형" → "제약(`extends`)으로 균형" |
| vue/composables | - | ○ | ○ | ○ | ✕ | 공통(예제 ≠ 본문) → K-3d로 넘김: 본문·beginner는 `useFetch(url)`·`toValue`·`watchEffect`인데 예제는 loader·run 방식 → 예제 다시 쓰기 |
| vue/computed-watch | - | △ | ○ | ○ | △ | beginner 용어: "선언적" 풀이 추가 |
| vue/provide-inject | - | ○ | ○ | ○ | ○ | - |
| web/filter-interceptor | - | ○ | ✕ | △ | ✕ | K-3d로 넘김: junior에 필터·인터셉터 구분과 호출 순서(Filter → DispatcherServlet → preHandle → postHandle → afterCompletion)가 없고 CORS·UrlHandlerFilter로 치우침. 예제(HandlerInterceptor)와 본문 짝이 안 맞음 → 절 다시 쓰기 |
| web/request-binding | ② | ○ | ○ | ○ | ○ | - |
| web/sse | - | ○ | ○ | ○ | ○ | - |

> 카테고리별 (12-01): cs ○2△0✕1 · database ○2△1✕0 · java ○2△2✕0 · javascript ○2△1✕0 · mybatis ○1△1✕1 · react ○2△1✕0 · security ○2△1✕0 · spring ○1△4✕0 · tooling ○2△1✕0 · typescript ○1△2✕0 · vue ○1△1✕1 · web ○2△0✕1
> 표본 전체 39장: ○ 20 · △ 15 · ✕ 4 → 이해됨 비율 20/39 = 51% (△를 고친 뒤 기준 35/39 = 90%). 수준 칸은 작업표 AI 메모를 B가 읽고 받아들인 것이고, ○ 카드는 AI 메모 기준이다 (9절 위험 ②). 다시 써야 하는 절은 근거 없는 새 문장을 만들지 않으려고 고치지 않고 K-3d로 넘겼다.
> AC8 대조 (12-01): 고친 카드 36장 · 낡음 32 = 36 − ④ 3장(판정 결과 없음: isolation-level·paging·group-by-aggregate) − es-modules 1장(예제 코드만 바꿈, ③은 본문 문장만 판정).

## 부록 C. K-3d에 넘기는 것 (12/03)

> 12-01 B 작성. K-3d는 아래 (1)을 2차 카드와 함께 ③ 다시 판정하고, (3) 지침을 2차 카드 작성에 쓴다. 이 PR에서 GMS 재판정은 하지 않았다 (9절).

### (1) 고친 카드 36장 = K-3d 재판정 대상

| 카드 | 묶음 | 바뀐 절 (부록) |
|---|---|---|
| react/custom-hook | ① | summary-senior (A-1) |
| web/cors | ① | summary (A-1) |
| cs/race-condition | ①② | body-beginner·body-junior 순서 (A-2) |
| cs/utf8-unicode | ② | body-senior (A-2) |
| javascript/optional-chaining-nullish | ①② | body-beginner (A-2) |
| spring/logging | ①② | body·body-junior 순서 (A-2) |
| javascript/es-modules | ① 표본 | example (B, 코드만이라 낡음 경고 없음) |
| spring/transaction-propagation | ③ | body 주의 (A-3) |
| web/rest-http-methods | ③ | body-junior (A-3) |
| spring/spring-boot-test | ③ 표본 | body-junior 순서 (B) |
| database/isolation-level | ④ | body 핵심 (A-3, 판정 결과 없음 → #280 뒤 판정) |
| mybatis/paging | ④ | body-senior (A-3, 판정 결과 없음) |
| database/group-by-aggregate | ④ 표본 | summary-senior (B, 판정 결과 없음) |
| cs/base64 | ② | body-junior (A-2) |
| security/authentication-authorization | ② | body-beginner 용어 (A-2) |
| security/csrf | ② | body·body-senior (A-2) |
| security/exception-handling | ② | body·body-junior (A-2) |
| security/method-security | ② | body (A-2) |
| security/oauth2-login | ② | summary·body·body-senior (A-2) |
| security/security-filter-chain | ② 표본 | body (A-2) |
| security/session-management | ② 표본 | body·body-beginner (A-2·B) |
| spring/configuration-properties | ② | body·body-senior (A-2) |
| spring/layered-architecture | ② | summary·body·body-junior (A-2) |
| spring/testcontainers | ② 표본 | body·body-beginner 용어 (A-2·B) |
| spring/transactional | ② 표본 | body·body-junior (A-2·B) |
| web/jackson-json | ② | body (A-2) |
| web/multipart-upload | ② | body (A-2) |
| java/completable-future | 표본 | body·body-junior (B) |
| java/pattern-matching-switch | 표본 | body-junior 순서 (B) |
| mybatis/generated-keys | 표본 | body-senior 위험 (B) |
| react/react-props | 표본 | body-beginner 용어 (B) |
| spring/component-scan | 표본 | body-junior 순서 (B) |
| tooling/git-branch-merge | 표본 | body-senior 위험 (B) |
| typescript/mapped-types | 표본 | body-senior (B) |
| typescript/ts-generics | 표본 | summary-senior (B) |
| vue/computed-watch | 표본 | body-beginner 용어 (B) |

`seed-check` 낡음 32 = 36 − ④ 3장 − es-modules(예제만) 1장 (AC8).

### (2) 고치지 않고 넘기는 것

- **✕ 다시 써야 함 4장**: web/filter-interceptor(필터·인터셉터 구분·호출 순서 없음), cs/dns(junior·senior·예제 불일치), mybatis/n-plus-one(예제 해법 ≠ 본문 해법), vue/composables(예제 ≠ `useFetch(url)` 본문). 이유는 부록 B.
- **△ 카드에 남긴 절**: javascript/es-modules·react/react-props body-senior가 공통 주의·junior 되풀이 / spring/testcontainers body-junior의 neo4j 코드(공식 문서 예)와 MySQL 예제 불일치.
- **reference 제안**: mybatis/paging 본문 대부분이 MyBatis `<sql>`·`<include>`·`#{}`·`${}`라 reference를 https://mybatis.org/mybatis-3/ko/sqlmap-xml.html (DS-01 안)로 바꾸면 ④ 403을 벗어나 ③ 판정이 된다. 11-30 A 결정(결정로그 236)이라 SF-1에서 바꾸지 않았다.
- **② 미확인 244문장** (부록 A-2): 작업표 AI가 근거 위치를 찾았으나 B가 열지 않은 문장. K-3d 재판정 결과로 확인한다.
- **판정 뒤 페이지가 바뀐 카드**: typescript/everyday-types·type-assertion은 핸드북 단락 번호가 판정 때와 달라 발췌가 붙지 않는다 → K-3d 재판정 때 새 페이지로.

### (3) K-3d 작성 지침 (두 번 이상 나온 문제)

| 문제 유형 | 예시 카드 | 고친 방향 |
|---|---|---|
| 근거 없는 빈도 주장 ("AI 코드에 흔하다", "AI 예제는 습관처럼") | csrf, exception-handling, session-management, layered-architecture | 빈도를 말하지 않는다. "~하기 쉽다", "~이면 조심해서 본다"로 쓰거나 지운다 |
| 권고를 단정형("~한다", "~된다")으로 써서 사실 주장으로 판정됨 | logging, oauth2-login, testcontainers, multipart-upload | 권고는 "~하기를 권한다", "~하는 편이 좋다", 관례는 "보통 ~"으로 쓴다 |
| reference(DS-01) 밖 라이브러리 사실 (SLF4J·Lombok·Jackson 기본값) | logging, jackson-json | reference 범위의 사실로 바꾸거나(예: `spring.jackson.*` 속성) 권고형으로. 꼭 필요하면 DS-01 등록부터 |
| 이유·주어를 바꿔 쓴 인과 문장 | rest-http-methods(멱등 → 안전), transaction-propagation(예외를 잡는 위치), paging("뒤쪽" → databaseId 없는 쪽), cors(목적어 생략) | 문서가 드는 이유를 그대로 쓰고, 주어·목적어를 생략하지 않는다 |
| 일반화한 정의가 바로 뒤 예외와 어긋남 | isolation-level("커밋된 변경" ↔ READ UNCOMMITTED), group-by-aggregate(빈 입력 NULL ↔ COUNT 0), configuration-properties(빈 Optional ↔ null) | 일반화할 때 예외를 같은 문장에 적는다 |
| senior가 junior·공통 주의를 되풀이 | mapped-types, generated-keys, es-modules, react-props, dns | senior는 설계 의도·다른 선택지·근거 있는 위험만 (3절) |
| beginner 용어 풀이 누락 | session-management(JWT), computed-watch(선언적), react-props(JSX) | 본문에 처음 나오는 용어는 `용어` 목록에 한 줄씩 |
| 예제와 본문 불일치 | es-modules(경로), n-plus-one, composables, testcontainers(neo4j), filter-interceptor, mapped-types(이름) | 예제에 쓰는 이름·해법·경로를 본문에서 설명하고, 예제 파일 경로를 실제로 따라가 본다 |

- **판정기 오판 참고** (부록 A-1, 27문장 중 25개가 근거와 맞음): 금지문("~하지 않는다")을 반대로 읽음, React 19 `<Context value>` 문법을 옛 `.Provider` 기준으로 판정, 판정 이유가 카드와 같은 말을 하면서 어긋남 판정. K-3d 판정 결과를 볼 때 이런 어긋남은 오판일 수 있다.
