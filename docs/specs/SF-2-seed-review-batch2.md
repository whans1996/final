# SF-2 시드 2차 플래그 확인·이해도 표본

| 항목 | 값 |
|---|---|
| 상태 | APPROVED <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | SF-2 (로드맵 B, 12/10~12/11, 의존 K-3d. 넘겨주기 12/10 A→B K-3d 시드 2차 플래그 목록 → 이 항목) |
| 우선순위 | T1 (기획서 7.4b "시드 플래그 확인", K-3 200장+) |
| 영역 오너 | B 김준섭 (시드 원본 `data/seed/`는 K-3 기간 A 김동환 영역. SF-1과 같이 이 항목만 B가 카드 Markdown을 고치고 PR에서 @whans1996를 멘션한다, 결정로그 11-30) |
| 관련 필수 요구사항 | 산출물 09 데이터셋(DS-05 시드 카드 검수 결과), 기획서 6.1절 시드 검수 4단계 중 ④ |
| 의존 spec | K-3d(2차 카드·재판정·플래그 목록, spec은 A가 12/09 전에 쓴다), SF-1(확인 방식·부록 형식·작성 지침), K-3c(`seed-check` 이해도 표본 규칙), K-3a·K-3b(①②③ 검사) |
| 관련 이슈 | 없음 (#280 MySQL 403 대조 방법은 K-3d, A) |
| 승인 | 김준섭 2026-12-02 |

## 1. 목적

시드 검수 4단계의 ④ "플래그된 카드만 사람이 문서 발췌와 나란히 보고 고침 + 표본 20% 이해도"를 K-3d 머지본(200장+)에 대해 한다 (기획서 6.1절). SF-1 방식(결정로그 11-30)과 부록 형식을 그대로 쓰고, 두 가지가 SF-1과 다르다.

- **확인 대상**: K-3d가 새로 쓴 2차 카드의 플래그·이해도 표본에 더해, K-3d 재판정에서 다시 플래그된 **SF-1 고친 카드**와 K-3d가 다시 쓴 **SF-1 ✕ 4장**도 본다 (1차 수정의 결과를 닫을 기회가 SF-2뿐이다). ✕ 4장은 A가 K-3d AC9로 다시 쓰므로 B는 다시 쓰지 않고 이해도만 판정한다 (12-03).
- **넘길 곳이 없다**: SF-2 뒤에는 시드 작성 항목이 없고 12/14가 기능 동결이다. 그래서 `✕ 다시 써야 함`은 B가 공식 문서 근거를 직접 보고 다시 쓰고, 시간 안에 못 본 것은 09 산출물에 알려진 한계로 적는다.

## 2. 수용 기준 (Acceptance Criteria)

> 이 항목은 코드를 바꾸지 않는다. 확인은 부록 표(사람 판단 기록)와 기존 검사(`seed-check` ①② · `seed-build --check` · `SeedConceptsTest` · CI)로 한다. 실제 LLM은 부르지 않는다 (절대 규칙 6, GMS 크레딧 0).

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | K-3d 머지 뒤 develop | B가 자기 PC에서 `node scripts/seed-check.mjs --be`를 돌리면 | 부록 머리에 대상 장수가 있다: 전체 카드 수, ③ 판정·플래그 묶음별 장수(①②③④), **2차 새 카드 / SF-1 고친 카드 / SF-1 ✕ 4장**으로 나눈 플래그 수, 이해도 표본 수(플래그와 겹침·표본만), K-3d PR 본문 숫자와의 차이. 근거 단락이 필요하면 `cd backend && ./gradlew seedSource -Pjudge=none`(GMS 없음) 뒤 다시 `seed-check`한다 |
| AC2 | ③ 판정이 없는 카드 (K-3d 크레딧 부족·판정 실패·열림 실패·판정 낡음) | 보고서에서 그런 카드가 있으면 | 그 카드는 모두 **B가 직접 읽는 묶음**(부록 A-3)에 넣는다. 또 그런 카드가 있는 카테고리는 이해도 표본을 `max(3, ceil(장수 × 0.3))`장까지 늘린다. 늘린 카드는 보고서와 같은 규칙(카드 경로 `<category>/<slug>`의 SHA-256 오름차순)으로 보고서 표본 다음 순서에서 고르고, 고른 명령과 결과를 부록 머리에 적는다. `seed-check` 코드는 바꾸지 않는다 |
| AC3 | 작업표 | Claude Code가 확인 대상 카드마다 작업표를 만들면 | 작업표는 `.harness/sf2/<category>__<slug>.md`(커밋하지 않음, 문서 발췌가 들어가므로)에 둔다. 판정 문장마다 **DS-01 호스트**의 공식 문서에서 찾은 근거 위치(URL·절 제목)와 AI 제안(`근거 찾음` / `못 찾음` / `틀린 듯` / `사실 주장 아님`)이 있다. 부록 결과는 B가 근거 위치를 직접 열어 보고 정한 것만 `근거 확인`·`오판 확인`으로 적는다 (SF-1 AC2·9절 위험 ②) |
| AC4 | ① 어긋남 문장 | B가 확인하면 | 부록 A-1에 어긋남 문장 **모두** 한 줄씩 있다: 카드, 절·문장 번호, 결과(`오판 확인` / `고침` / `지움`), 근거(단락 번호 또는 URL·절). SF-1 부록 C "판정기 오판 참고" 유형(금지문 반대로 읽기, React 19 문법 등)에 해당하면 결과 옆에 유형을 적는다 |
| AC5 | ② 근거 없음 문장 | B가 확인하면 | 부록 A-2에 카드마다 근거 없음 문장 수와 결과별 수(`근거 확인` · `고침` · `지움` · `사실 주장 아님` · `미확인`)가 있고 합이 맞는다. 틀린 문장은 고치거나 지우고, 근거를 찾지 못한 사실 문장은 지우거나 사실을 주장하지 않는 문장으로 바꾼다 (SF-1 AC4 규칙). 고친·지운 문장은 "전 → 후" 요지와 근거 URL을 적는다. AI `근거 찾음` 문장은 카드마다 1문장 이상 B가 열어 확인한다 |
| AC6 | ③ 판정 실패 · ④ 열림 실패 · AC2의 ③ 없음 카드 | B가 카드를 직접 읽으면 | 부록 A-3에 카드마다 결과(`이상 없음` / `고침` + 고친 문장 요지·근거 URL)가 있다. 링크만 출처(MySQL·Gradle·Pro Git)와 CC-BY-SA(MDN) 문장은 그대로 옮기지 않고 우리 말로 쓴다 |
| AC7 | 이해도 표본 (AC2로 늘린 것 포함) + **SF-1 ✕ 4장**(web/filter-interceptor·cs/dns·mybatis/n-plus-one·vue/composables, 표본이 아니어도. **A가 K-3d AC9로 다시 쓴 뒤의 카드**) | B가 SF-1 3절 체크리스트로 읽으면 | 부록 B에 카드마다 수준 3칸과 종합(`○` / `△` / `✕`)이 있다. SF-1 ✕ 4장은 B가 다시 쓰지 않고 판정만 하며 구분 칸에 `SF-1 ✕ (K-3d AC9)`를 적는다. `△`는 B가 고치고 고친 절을 적는다. **`✕`(SF-1 ✕ 4장이 A가 다시 쓴 뒤에도 `✕`인 것 포함)는 B가 DS-01 근거를 직접 열어 보고 그 절을 다시 쓴다** (근거 URL을 적는다). 부록 B 끝에 카테고리별 ○·△·✕ 수, 표본 이해됨 비율(고치기 전·후), SF-1 ✕ 4장이 풀렸는지를 적는다 |
| AC8 | SF-1 부록 C (3) 작성 지침 8유형 | 2차 카드를 확인하면 | 부록 C-1에 유형마다 2차 카드에서 다시 나온 수와 예시 카드가 있다 (0이면 0). K-3d가 지침을 적용했는지 보는 지표다 |
| AC9 | B가 카드를 고쳤을 때 | 커밋 전 검사를 하면 | 고친 카드의 `name`·`category`·`difficulty`·파일 경로(slug)는 그대로이고 카드 수는 K-3d 머지본 그대로다. 각 절 길이 제한을 지킨다. `node scripts/seed-build.mjs`로 `R__seed_concepts.sql`을 다시 만들고 `seed-build --check`·`seed-check --be` ①② **오류 0**, `SeedConceptsTest` 통과, CI 초록이다. 고칠 때 eval 분할 데이터(DS-02-05~10·DS-03·DS-04)를 열지 않는다 (절대 규칙 11) |
| AC10 | 고친 카드 | 다시 `seed-check`를 돌리면 | 고친 카드는 ③ `판정 낡음` 경고가 되고, 낡음 수 = 부록 C-2 고친 카드 수 − (③ 판정 결과가 없던 카드 수) − (예제 코드만 바꾼 카드 수)다. 이 항목에서 GMS로 다시 판정하지 않는다 |
| AC11 | 12/11 오후까지 못 본 것 | PR을 올리면 | 부록 C-3에 `미확인`(② AI `근거 찾음`만 있고 B가 열지 않은 문장 수, 못 읽은 카드)과 `판정 낡음` 카드 목록이 있고, 같은 요약이 09 DS-05 절에 **알려진 한계**로 들어간다. 넘길 항목이 없으므로 "K-3d로 넘김"을 쓰지 않는다 |
| AC12 | 산출물·PR | PR을 올리면 | `docs/산출물/09-데이터셋.md` DS-05 절에 SF-2 ④ 사람 검수 결과 한 단락(확인 장수, 묶음별 결과 수, 판정기 오판 확인 수, 표본 이해됨 비율, ③ 없이 직접 읽은 장수, 알려진 한계)과 변경 이력 행이 있다. 작업로그 `AI 활용` 줄에 작업표·오판 사례를 적는다. PR 본문에 @whans1996 멘션(시드 원본 A 영역)과 `Roadmap: SF-2`가 있다. NOW·작업로그·PR에 eval 라벨 내용을 적지 않는다 |

## 3. 이해도 체크리스트

SF-1 spec 3절을 그대로 쓴다 (beginner 용어 풀이·비유·필요성 / junior 실제 이름·순서·이유 / senior 되풀이 없음·설계 의도·근거 있는 위험 / 공통 예제=본문·수준 간 모순 없음).

## 4. API 계약

없음.

## 5. DB 변경

- Flyway: 없음. `R__seed_concepts.sql`만 `seed-build`로 다시 만든다 (반복 마이그레이션).
- 사용 테이블: `concepts` (이름·카테고리를 바꾸지 않으므로 새 행이 생기지 않는다)

## 6. 프론트엔드

없음.

## 7. LLM

| 항목 | 내용 |
|---|---|
| 실제 호출 | 없음 (GMS 크레딧 0). 고친 카드는 다시 판정하지 않는다 (AC10, 다음 판정 항목 없음) |
| Claude Code 사용 | 작업표 준비만(AC3): 문장별 공식 문서 근거 위치 찾기와 제안. 판단·수정 결정은 B가 하고, `✕` 다시 쓰기(AC7)도 B가 연 근거에 맞춰 B가 확인한 문장만 넣는다. 카드 초안과 같은 계열 모델이라 AI `근거 찾음`을 사람 확인으로 적지 않는다 |
| 데이터 | DS-01 공식 문서만. eval 분할은 열지 않는다 (절대 규칙 11) |

## 8. 테스트 계획

| AC | 확인 위치 | 종류 |
|---|---|---|
| AC1·AC2 | 부록 머리 대상 장수 ↔ `report.md` ③ 플래그 목록·이해도 표본, 늘린 표본 명령·결과 | 리뷰 |
| AC3 | `.harness/sf2/` 작업표 존재 (커밋 안 함), `git status`에 `.harness` 없음 | 수동 |
| AC4~AC8 | 부록 A-1~A-3·B·C-1 행 수 = 대상 문장·카드 수, 결과별 합계 | 리뷰 (`reviewer`) |
| AC9 | `node scripts/seed-build.mjs --check`, `node scripts/seed-check.mjs --be` ①② 오류 0, `SeedConceptsTest`, pre-push·CI | 기존 node:test·BE 통합·CI |
| AC10 | `seed-check` 요약 줄 `낡음 n` ↔ 부록 C-2 | 수동 |
| AC11·AC12 | 부록 C-3, 09 DS-05 절, PR 본문 | 리뷰 |

## 9. 결정

- (정함, 12-02 사용자 선택) ① **확인 범위 = 2차 새 카드 + K-3d 재판정에서 다시 플래그된 SF-1 고친 카드 + SF-1 ✕ 4장** (SF-1 spec 9절 "SF-2는 2차 카드만"을 바꿈) ② **`✕`는 B가 DS-01 근거를 직접 보고 다시 쓴다** (SF-2 뒤에 넘길 시드 항목이 없음. 12-03: SF-1 ✕ 4장의 첫 다시 쓰기는 A가 K-3d AC9로 하고 B는 판정만, 그래도 `✕`면 B가 다시 쓴다) ③ **③ 판정이 없는 카드는 B가 직접 읽고, 그 카테고리 표본을 30%로 늘린다** (크레딧 0). 결정로그 12-02.
- SF-1 결정을 그대로 쓴다: B가 카드 Markdown을 직접 고침(K-3 기간 A 영역 예외, @whans1996 멘션), 확인 결과는 spec 부록, Claude Code는 작업표만 (결정로그 11-30).
- 위험 ① **K-3d ③ 판정 크레딧**: K-3c 1회차 136장에 9,507 크레딧이 들었다. K-3d 판정 대상(2차 새 카드 55장+ · SF-1 고친 카드 36장)은 같은 비율이면 약 6,000 크레딧인데, 12-02 기준 GMS 키 잔여는 약 400이고 12/09 18:00에 만료된다. 새 키 없이는 K-3d가 ③을 못 하거나 일부만 할 수 있다. 그 경우 이 spec은 AC2로 대체하고 분량이 늘어난다 (위험 ②). K-3d 계획은 A가 정한다 (12-02 B가 A에게 알림).
- 위험 ② 분량: 이틀(12/10~12/11). SF-1은 76장·458문장을 하루에 봤다 (Sonnet 서브에이전트 8개로 작업표). 순서는 SF-1 ✕ 4장(K-3d AC9로 A가 다시 쓴 것) 판정 → ① 어긋남 → ③④·③ 없음 직접 읽기 → ② 근거 없음 → 표본만. 12/11 오후까지 남은 것은 AC11로 한계에 적는다.
- 위험 ③ 같은 계열 확인·라이선스: SF-1 9절 위험 ②·③과 같다.
- 위험 ④ 기능 동결(12/14) 전 머지: K-3d 머지가 늦어지면 SF-2도 밀린다. 12/13까지 머지하지 못하면 ST-1(12/15~)로 넘기지 않고 그때까지 본 결과로 머지한다 (카드 Markdown 수정은 기능 변경이 아니지만 시연 데이터가 12/15부터 고정되므로).

## 10. 범위 밖

- GMS 재판정, ③ 판정 방식 변경, `seed-check`·`seedSource` 러너 변경 (A)
- 카드 추가·삭제·이름 변경, 카테고리 배분 (K-3d)
- MySQL 403 대조 방법 (#280, K-3d)
- 카드 화면·API 변경
- SF-1이 `미확인`으로 넘긴 ② 244문장 중 K-3d 재판정에서 플래그되지 않은 것 (재판정 결과로 닫힌 것으로 본다)

## 11. 구현 체크리스트

- [x] 브랜치 `feature/SF-2-seed-review-batch2` (12-02, spec)
- [x] K-3d 머지 확인 → `git merge origin/develop` (12-03, #334)
- [x] `seed-check --be`로 대상 확정 (AC1), ③ 없는 카드·표본 30% (AC2), `-Pjudge=none`으로 근거 단락 받기 (12-03, 부록 A 머리)
- [x] 작업표 `.harness/sf2/` (AC3, 12-03 41장, Sonnet 에이전트 8개, 순서표 `.harness/sf2/README.md`)
- [x] SF-1 ✕ 4장 → ① 어긋남 (AC4) → ③④·③ 없음 (AC6) → ② 근거 없음 (AC5) → 표본 (AC7) → 지침 재발 (AC8) (12-03)
- [x] `seed-build` → `seed-build --check`·`seed-check --be`·`SeedConceptsTest` (AC9), 낡음 수 대조 (AC10) (12-03: 오류 0, SeedConceptsTest 10/10, 낡음 39 = 고친 39)
- [x] 부록 C-3 미확인, 09 DS-05 절 (AC11·AC12), 작업로그 AI 활용 (12-03, DS-01에 Spring for GraphQL 추가)
- [ ] /pr-review (본문 `Roadmap: SF-2`, @whans1996)

## 부록 A. 플래그 확인 (K-3d 머지본 기준)

> 대상 (AC1, 12-03 js-home): develop `ed66990`(K-3d PR #334 머지 뒤)을 합친 브랜치에서 `node scripts/seed-check.mjs --be` → 카드 **200장** · 오류 0 · ③ 판정 200(Gemini `gemini-3.5-flash-lite` 110 · K-3c `gpt-4.1-mini` 90) · **플래그 28** · 낡음 0 · 판정 없음 0 · 저장본 14.
>
> - 묶음별 플래그: ① 어긋남 **11장(18문장)** · ② 근거 없음 **14장** · ③ 판정 실패 **3장** · ④ 열림 실패 **0**. ①②가 겹치는 cs/tls-https(어긋남 1 · 근거 없음 17)는 ①에 센다. ② 문장 = 14장 249 + tls-https 17 = **266문장**.
> - 구분별 (K-3d 부록 C-0·C-1과 같다):
>
> | 구분 | 플래그 | ① 장(문장) | ② 장(문장) | ③ | 카드 |
> |---|---|---|---|---|---|
> | 2차 새 카드 | 7 | 0 | 6 (95) | 1 | security/refresh-token 26 · cs/uri-url 22 · tooling/eslint 15 · cs/process-thread 12 · security/authorize-http-requests 11 · database/subquery 9 · ③ react/lifting-state-up |
> | SF-1 고친 카드 | 2 | 0 | 1 (18) | 1 | database/group-by-aggregate 18 · ③ cs/utf8-unicode |
> | SF-1 ✕ 4장 | 2 | 0 | 2 (48) | 0 | web/filter-interceptor 27 · cs/dns 21 (n-plus-one·composables는 플래그 없음, 부록 B에서 판정) |
> | 그 밖 (K-3c 카드) | 17 | 11 (18, + tls-https ② 17) | 5 (88) | 1 | ① cs/tls-https · java/optional·record·sealed-class·text-block-var · javascript/equality-truthy · react/list-key·use-context·use-state · tooling/package-json · vue/pinia-store / ② cs/tcp-udp 34 · security/security-test 18 · web/response-entity 14 (gpt, K-3c 판정 그대로) · database/join 13 · database/index 9 (Gemini 저장본) / ③ java/switch-expression-instanceof |
>
> - 이해도 표본 (보고서): **44장** (카테고리마다 max(3, ceil(20%))). java 5 · spring 6 · web 4 · security 4 · mybatis 3 · vue 4 · database 3 · javascript 3 · tooling 3 · typescript 3 · react 3 · cs 3.
> - **AC2 표본 늘리기**: ③ 판정 결과가 없는 카드(판정 실패 3장)가 있는 java·react·cs를 `max(3, ceil(장수 × 0.3))`로 늘린다 → java 23장 5 → 7 · react 14장 3 → 5 · cs 14장 3 → 5, **+6장**: java/text-block-var · java/lambda-functional-interface · react/lazy-suspense · react/conditional-rendering · cs/http-caching · cs/uri-url. 명령 (보고서와 같은 경로 SHA-256 오름차순, 20% 표본 다음 순서. 첫 5·3·3장이 보고서 표본과 같음을 확인):
>   `node -e 'const{createHash}=require("crypto"),fs=require("fs");for(const c of ["java","react","cs"]){const k=fs.readdirSync("data/seed/concepts/"+c).filter(f=>f.endsWith(".md")).map(f=>c+"/"+f.slice(0,-3)).sort((a,b)=>{const h=s=>createHash("sha256").update(s).digest("hex");return h(a)<h(b)?-1:1});const n=k.length,s20=Math.min(n,Math.max(3,Math.ceil(n/5))),s30=Math.min(n,Math.max(3,Math.ceil(n*3/10)));console.log(c,n,s20,s30,k.slice(s20,s30).join(", "))}'`
> - 표본 **50장** = 플래그와 겹침 6장(web/filter-interceptor · security/security-test · database/subquery · cs/dns · java/text-block-var · cs/uri-url) + **표본만 44장**. SF-1 ✕ 4장은 모두 표본 안에 있다.
> - 확인 대상 = 플래그 28 ∪ 표본 50 = **72장**.
> - K-3d PR 본문(#334)·부록 C와의 차이: **없음** (플래그 28, 판정 없음 = 판정 실패 3장).
> - **SF-1 결과를 이어 쓴다** (12-03 사용자 선택. SF-1 머지 `3dcade2` 뒤 본문이 그대로이고 ③ 판정도 K-3c 그대로인 것. 바뀐 것은 머리말 `ncs:` 한 줄뿐): ① 11장 18문장(SF-1 A-1에 같은 절의 문장이 모두 있음, 전부 `오판 확인`) · ② gpt 4장(cs/tls-https 17·cs/tcp-udp 34·security/security-test 18·web/response-entity 14 = 83문장, SF-1 A-2) · 표본 19장(SF-1 부록 B 뒤 본문 변경 없음: java/completable-future·exception-custom·pattern-matching-switch·virtual-thread · spring/logging·component-scan·spring-boot-test·testcontainers · web/sse · security/session-management·security-filter-chain·security-test · mybatis/generated-keys · database/locking-read · typescript/strict-mode · tooling/git-branch-merge · react/use-memo-callback · cs/hash-table·http-caching). **새로 볼 것**: ② 11장 183문장(2차 6장 95 · group-by-aggregate 18 · ✕ 2장 48 · database/join·index 22), ③ 3장, 표본 31장(2차 새 카드 19 · SF-1 뒤 본문이 바뀐 9 · SF-1 표본 밖 3) = 작업표 41장.
> - 근거 단락: `cd backend && ./gradlew seedSource -Pjudge=none`(LLM 호출 0) 뒤 플래그 23장에 발췌가 붙었다. 빠진 5장 = database 4장(MySQL 저장본이 이 PC에 없음 → 브라우저로 직접 연다) + cs/tcp-udp. **주의**: 저장본 없이 돌리면 `data/seed/source-check.json`의 database 14장이 `HTTP 403`·플래그로 덮어써진다(판정 200 → 186, 플래그 28 → 38) → `git checkout data/seed/source-check.json`으로 되돌렸다 (커밋하지 않음).

### A-1. ① 어긋남

> 18문장 모두 K-3c `gpt-4.1-mini` 판정 그대로이고 카드 본문도 SF-1 때와 같아 SF-1 A-1 결과를 이어 쓴다 (12-03 사용자 선택, 문장 번호 대조함). K-3d Gemini 판정에서 새로 나온 어긋남은 0.

| 카드 | 절·문장 | 결과 | 근거 |
|---|---|---|---|
| cs/tls-https | body #4 | 오판 확인 · SF-1 이어 씀 | https://www.rfc-editor.org/rfc/rfc8446#section-2 · 2. Protocol Overview |
| java/optional | body-junior #41 | 오판 확인 · SF-1 이어 씀 | https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html#empty() · empty() API Note |
| java/record | body-junior #37 | 오판 확인 · SF-1 이어 씀 | https://docs.oracle.com/en/java/javase/17/language/records.html · 예제 주석 (instance initializer) |
| java/sealed-class | body-junior #36 | 오판 확인 · SF-1 이어 씀 | https://docs.oracle.com/en/java/javase/17/language/sealed-classes-and-interfaces.html · same named module |
| java/text-block-var | body-junior #31 | 오판 확인 · SF-1 이어 씀 | https://docs.oracle.com/en/java/javase/17/text-blocks/index.html#text-block-syntax · Text Block Syntax |
| javascript/equality-truthy | body #11 | 오판 확인 · SF-1 이어 씀 | https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Expressions_and_operators#logical_operators · Logical operators |
| javascript/equality-truthy | body-junior #38 | 오판 확인 · SF-1 이어 씀 | https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Expressions_and_operators#comparison_operators · 비교 연산자 표 |
| react/list-key | body #8 | 오판 확인 · SF-1 이어 씀 | https://react.dev/learn/rendering-lists#why-does-react-need-keys · Pitfall (index as a key) |
| react/list-key | body #10 | 오판 확인 · SF-1 이어 씀 | https://react.dev/learn/rendering-lists#why-does-react-need-keys · Pitfall (keys on the fly) |
| react/use-context | body #5 | 오판 확인 (React 19 `<Context value>` 문법) · SF-1 이어 씀 | https://react.dev/learn/passing-data-deeply-with-context#step-3-provide-the-context · React 19 `<Context value>` (판정기가 옛 `.Provider` 기준) |
| react/use-context | summary-junior #19 | 오판 확인 (React 19 `<Context value>` 문법) · SF-1 이어 씀 | 같은 페이지 #recap |
| react/use-context | body-beginner #31 | 오판 확인 (React 19 `<Context value>` 문법) · SF-1 이어 씀 | 같은 페이지 #recap |
| react/use-context | body-junior #36 | 오판 확인 (React 19 `<Context value>` 문법) · SF-1 이어 씀 | 같은 페이지 #step-3-provide-the-context |
| react/use-state | body-junior #37 | 오판 확인 · SF-1 이어 씀 | https://react.dev/reference/react/useState#avoiding-recreating-the-initial-state |
| tooling/package-json | body #4 | 오판 확인 · SF-1 이어 씀 | https://docs.npmjs.com/cli/v11/configuring-npm/package-json#devdependencies · devDependencies |
| tooling/package-json | body-beginner #20 | 오판 확인 · SF-1 이어 씀 | 같은 절 |
| vue/pinia-store | body-senior #44 | 오판 확인 · SF-1 이어 씀 | https://pinia.vuejs.org/core-concepts/#Setup-Stores · private state |
| vue/pinia-store | body-senior #45 | 오판 확인 · SF-1 이어 씀 | 같은 절 (readonly → SSR·devtools·plugins) |

> A-1 합계 (12-03): 18문장 · 오판 확인 18 (SF-1 이어 씀) · 고침 0 · 지움 0.

### A-2. ② 근거 없음

> gpt 4장(아래 첫 4행)은 K-3c 판정·본문이 SF-1 때와 같아 SF-1 A-2 결과를 이어 쓴다. 그 `미확인`은 C-3 알려진 한계로 넘긴다.

| 카드 | 근거 없음 | 근거 확인 | 고침 | 지움 | 사실 주장 아님 | 미확인 | 고친 문장 (전 → 후 · 근거 URL) |
|---|---|---|---|---|---|---|---|
| cs/tcp-udp | 34 | 1 | 0 | 0 | 8 | 25 | SF-1 이어 씀 |
| cs/tls-https | 17 | 1 | 0 | 0 | 4 | 12 | SF-1 이어 씀 |
| security/security-test | 18 | 1 | 0 | 0 | 8 | 9 | SF-1 이어 씀 |
| web/response-entity | 14 | 1 | 0 | 0 | 4 | 9 | SF-1 이어 씀 |
| cs/dns | 21 | 1 | 5 | 3 | 0 | 12 | 지움: summary-junior #18 "이 과정은 `dig`로 확인" · body-junior #39 `+noall +answer`·#41 `+short` 설명 (예제 주석으로 옮김. dig는 DS-01 문서 없음)<br>body-junior #40 "한 줄의 열은 …" → "레코드 한 줄은 보통 이름·TTL·클래스·타입·값 순서로 적는다" · https://www.rfc-editor.org/rfc/rfc1034#section-3.6.1<br>#48 "TTL이 끝나야 새로 받아 온다" → "TTL이 끝나면 캐시가 그 답을 버리고 … 새로 받아 온다" · https://www.rfc-editor.org/rfc/rfc1034#section-5.3.2<br>#50 "`dig` 출력의 TTL 열과 값으로" → "질의한 답의 값과 남은 TTL로" · https://www.rfc-editor.org/rfc/rfc1034#section-6.2.1<br>#51·#52 "`dig`는 DNS 레코드를 보여 준다" → "DNS 레코드는 DNS 질의로 확인한다" · https://www.rfc-editor.org/rfc/rfc3912#section-1<br>근거 확인: body-senior #57 TTL 미리 낮추기 · https://www.rfc-editor.org/rfc/rfc1034#section-3.6 |
| web/filter-interceptor | 27 | 1 | 4 | 0 | 1 | 21 | reference(filters.html)에 인터셉터 설명이 없어(#332) 근거는 같은 docs.spring.io의 Interception 절·HandlerInterceptor javadoc<br>summary-senior #18 "스프링 시큐리티보다 앞선 처리까지 … 핸들러를 알지만" → "`DispatcherServlet`보다 앞에서 … 인터셉터는 핸들러가 정해진 뒤" · https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/HandlerInterceptor.html<br>body-junior #44 "거꾸로 된 차례로" → "안쪽 필터부터 차례로" · https://docs.spring.io/spring-framework/reference/web/webmvc/filters.html<br>#49 "`postHandle`은 예외가 나면 불리지 않는다" → "컨트롤러가 정상 종료했을 때만 불린다" · https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/HandlerInterceptor.html<br>#42 뒤에 "그 인터셉터의 `preHandle`이 `true`를 돌려준 경우에만 불린다" 덧붙임 · https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/HandlerInterceptor.html<br>사실 주장 아님: body #10 "꼭 부르기를 권한다" → "부르는 편이 좋다"<br>ADVICE body-junior #47 "인코딩·보안·CORS … 필터에" → "요청·응답 내용·모든 요청·보안처럼 일찍 적용할 일은 필터, 핸들러와 엮인 세밀한 전처리는 인터셉터" (인코딩은 근거 없음) · https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/HandlerInterceptor.html<br>근거 확인: body #11 `preHandle` false면 컨트롤러 안 불림 · https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet/handlermapping-interceptor.html |
| security/refresh-token | 26 | 2 | 3 | 0 | 0 | 21 | 판정 단락이 빗나감(RFC 6749 16만 자). AI 대조로 23문장 근거 찾음 · 일부 3<br>summary-senior #14 "…역할을 나눴다" → "짧은 수명·적은 권한으로 발급할 수 있고, 재발급 요청은 인가 서버에만 보낸다"(원문 may) · https://www.rfc-editor.org/rfc/rfc6749#section-1.5<br>body-senior #44 "대가로 … 묶음을 유지" → "발급받은 클라이언트에 묶여 있으므로 …"(원문 이유는 오래 쓰는 자격 증명) · https://www.rfc-editor.org/rfc/rfc6749#section-6<br>body-senior #47·summary-senior "두어야 한다" → "두는 것이 권장된다"(SHOULD) · https://www.rfc-editor.org/rfc/rfc6749#section-10.4<br>C-1: summary-junior·body-junior 5단계 "(기밀 클라이언트라면) 클라이언트를 인증하고" · https://www.rfc-editor.org/rfc/rfc6749#section-6, beginner 용어 "자격 증명" 추가<br>근거 확인: summary #2·body #6 인가 서버 전용, 리소스 서버로 보내지 않음 · https://www.rfc-editor.org/rfc/rfc6749#section-1.5 |
| cs/uri-url | 22 | 1 | 4 | 0 | 1 | 16 | summary-junior #20 "경로 변수 `/posts/{id}`는 …"(Spring 표기) → "경로(`/posts/42`의 세그먼트 `42`)와 쿼리는 각각 3.3절·3.4절의 구성 요소다 …" · https://www.rfc-editor.org/rfc/rfc3986#section-2.5<br>summary-senior #22 "정규화가 필요하다" → "정규화하면 같은 URI로 판단할 수 있다"(may) · https://www.rfc-editor.org/rfc/rfc3986#section-6.2.2<br>body-beginner #28 "적기 때문에 … 보이는 거예요" → "적을 수 있어서 … 보이기도 해요"(브라우저 동작은 RFC 밖) · https://www.rfc-editor.org/rfc/rfc3986#section-2.5<br>body-senior #52 "포기한 것은 표현의 유일성" → "그 결과 표현의 유일성은 보장되지 않아" · https://www.rfc-editor.org/rfc/rfc3986#section-6.2.2.2<br>사실 주장 아님: body-senior #62 리다이렉트 검증 권고<br>근거 확인: body #15 `%` → `%25` · https://www.rfc-editor.org/rfc/rfc3986#section-2.4 |
| tooling/eslint | 15 | 1 | 3 | 0 | 0 | 11 | 근거는 같은 eslint.org의 rules·CLI 페이지 포함. A가 고친 `files` 없는 객체 문장 이상 없음<br>body-beginner #33 "AI가 만든 프로젝트에서 … `lint` 스크립트가 보이면 이 도구" → "`eslint.config.js`가 보이면 … `lint` 스크립트가 `eslint`를 실행하는지도 확인" · https://eslint.org/docs/latest/use/configure/configuration-files#configuration-files<br>body-senior #51 "CI … 쓰기를 권한다"(문서에 없는 권고) → "쓸 수 있다" · https://eslint.org/docs/latest/use/configure/configuration-files#configuration-file-resolution<br>body-junior #35 탐색 시작점에 "(ESLint v10 기준. v9는 현재 작업 디렉터리부터)" · https://eslint.org/docs/v9.x/use/configure/configuration-files#configuration-file-resolution<br>근거 확인: body #10 뒤 객체가 덮음 · https://eslint.org/docs/latest/use/configure/configuration-files#cascading-configuration-objects |
| cs/process-thread | 12 | 0 | 1 | 1 | 3 | 7 | reference가 Oracle 튜토리얼(링크만, DS-01 경로와 다름 → C-3)<br>body #3 "요청을 여러 스레드로 나눠 처리하는 서버나" 지움 (DS-01 근거 없음, `@Async` 부분만 남김) · https://docs.spring.io/spring-framework/reference/integration/scheduling.html#scheduling-annotation-support-async<br>지움: body-beginner #15 "여러 사람의 요청을 함께 처리하는 서버는 보통 …"<br>C-1: senior 고르는 기준 단정형 3곳 → "…편이 좋다", junior 주의에 "(지역 변수는 스레드마다 따로 있다)", beginner 용어 thread-safe·`@Async` 추가<br>근거 확인: 없음 (body-junior #36 `join()` 확인 대기 · https://docs.oracle.com/javase/tutorial/essential/concurrency/join.html) |
| security/authorize-http-requests | 11 | 0 | 1 | 0 | 0 | 10 | summary-senior #16 "첫 일치만 적용하게 해 … 알 수 있게 했다"(설계 의도 해석) → "처음 맞는 규칙만 적용하므로 … 알 수 있다" · https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html#authorizing-endpoints<br>C-1: body-junior 주의 "좁은 규칙을 먼저 둔다" → "두는 편이 좋다"<br>근거 확인: 없음 (summary #2 첫 일치 확인 대기 · https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html#authorizing-endpoints) |
| database/subquery | 9 | 0 | 2 | 0 | 5 | 2 | reference는 서브쿼리 개요 페이지(링크만). 근거는 같은 매뉴얼 15.2.15 하위 절<br>body #12 "`NOT EXISTS`를 쓰는 편이 안전하다"(비교 근거 없음) → "`NOT IN`은 … NULL이 있으면 행이 하나도 안 남을 수 있으니 … `NOT EXISTS`로도 써 보고 비교" · https://dev.mysql.com/doc/refman/8.4/en/all-subqueries.html<br>summary-senior #18 "조인과 서브쿼리 … 행 수와 NULL 처리가 달라지므로"(두 현상을 한 인과로) → "1:N 조인은 행이 반복될 수 있고, `NOT IN` 서브쿼리는 … NULL이면 결과가 달라질 수 있다" · https://dev.mysql.com/doc/refman/8.4/en/semijoins.html<br>사실 주장 아님(권고·상황): body #7·#8·#10·#13·body-junior #30. #10 "한 행만 나오게 쓴다" → 이유(두 행 이상이면 오류)를 붙임 · https://dev.mysql.com/doc/refman/8.4/en/subquery-errors.html<br>C-1 ① body #6 "보통" 지움<br>근거 확인: 없음 (body #11 NOT IN·NULL 확인 대기 · https://dev.mysql.com/doc/refman/8.4/en/all-subqueries.html) |
| database/group-by-aggregate | 18 | 0 | 1 | 0 | 0 | 17 | Gemini 저장본 판정 단락 밖 근거(같은 매뉴얼 하위 절)로 AI 근거 찾음 13 · 일부 5<br>body #12 "행이 곱해져 합계가 부풀려진다" → "글 한 줄이 (댓글 수 × 좋아요 수)번 나타나, 그 위에서 센 값과 합계가 실제보다 커진다" · https://dev.mysql.com/doc/refman/8.4/en/semijoins.html<br>근거 확인: 없음 (body #7 ONLY_FULL_GROUP_BY 기본 켜짐 확인 대기 · https://dev.mysql.com/doc/refman/8.4/en/group-by-handling.html) |
| database/join | 13 | 0 | 1 | 1 | 1 | 10 | 지움(빈도 주장): body #11 "AI가 반복된 행을 `DISTINCT`로 가리는 경우가 있다" → "`DISTINCT`로 가릴 수 있지만 조인 조건이 틀린 원인이 숨는다 …" · https://dev.mysql.com/doc/refman/8.4/en/semijoins.html<br>body-junior #33 "AI는 보통 … 조인한 SQL을 쓰고" → "MyBatis에서는 … 묶는 방식이 있다" · https://mybatis.org/mybatis-3/sqlmap-xml.html<br>사실 주장 아님: body-junior #32<br>근거 확인: 없음 (body #9 행 반복 확인 대기 · https://dev.mysql.com/doc/refman/8.4/en/semijoins.html) |
| database/index | 9 | 0 | 1 | 1 | 0 | 7 | body #10 "함수를 씌운 조건 … 보통 인덱스로 범위를 좁히지 못한다" → 함수 쪽은 "쓰지 못할 수 있으니 `EXPLAIN`으로 확인"(근거 못 찾음), LIKE 쪽은 근거 있음 · https://dev.mysql.com/doc/refman/8.4/en/index-btree-hash.html<br>지움(빈도 주장): body #11 "AI는 … 단일 인덱스를 따로 만드는 경우가 많다" → "따로 만들었다면 …" · https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html<br>근거 확인: 없음 (body #8 쓰기 비용 확인 대기 · https://dev.mysql.com/doc/refman/8.4/en/optimization-indexes.html) |

> A-2 합계 (12-03): 15장 266문장 = 근거 확인 10 · 고침 26 · 지움 6 · 사실 주장 아님 35 · 미확인 189 (SF-1 이어 쓴 gpt 4장 83문장 중 미확인 55 포함). 새로 본 11장 183문장은 AI 작업표의 `못 찾음`·`일부`·`틀린 듯`을 B가 모두 판단했고, 판정기 근거 없음의 주원인은 긴 reference(RFC 6749·3986, MySQL 개요 페이지)에서 판정 단락이 빗나간 것과 reference 한 페이지 밖 근거(#332)였다. B가 근거를 직접 연 카드는 11장 중 5장(dns·filter-interceptor·refresh-token·uri-url·eslint)이고, 나머지 6장은 C-3에 적는다.

### A-3. ③ 판정 실패 · ④ 열림 실패 · ③ 없음

| 카드 | 묶음 | 결과 | 고친 문장 · 근거 URL |
|---|---|---|---|
| react/lifting-state-up | ③ (2차 새 카드) | 고침 | body-junior 순서 "왜 이 순서인가: 먼저 자식이 props만으로 … 값의 주인이 부모 하나라는 점이 분명해진다"(카드가 만든 이유) → "하드코딩한 값을 먼저 내려 보면 `Accordion`이 … 진실의 근원이 된다는 점이 보인다" · https://react.dev/learn/sharing-state-between-components#step-2-pass-hardcoded-data-from-the-common-parent<br>주의 1 "`setIsActive(true)` 호출이 남아 있으면 정의되지 않은 함수를 부르게 된다" → "`useState`를 지웠다면 … 호출도 `onShow` prop으로 바꾼다" · https://react.dev/learn/sharing-state-between-components#step-1-remove-state-from-the-child-components<br>주의 2 "복제하면 둘이 어긋날 수 있다" 지움 (body 주의 1과 같은 내용) · https://react.dev/learn/sharing-state-between-components#a-single-source-of-truth-for-each-state<br>beginner 용어에 형제 컴포넌트·아코디언 추가 (C-1 ⑦) |
| cs/utf8-unicode | ③ (SF-1 고친 카드) | 고침 | beginner "이모지는 4바이트" → "대부분 4바이트"(U+2764 등은 3바이트) · https://www.rfc-editor.org/rfc/rfc3629#section-3<br>senior "그래서 BOM도 필요 없다" → "BOM이 바이트 순서를 알려 주는 구실은 필요 없다"(같은 카드 위험의 서명 용도와 어긋남) · https://www.rfc-editor.org/rfc/rfc3629#section-6<br>junior 핵심 BOM "파싱 오류를 내기도 한다" → "처리에 영향을 줄 수 있다. RFC는 … 이유 없이 지우지 말고 무시하기를 권한다" · https://www.rfc-editor.org/rfc/rfc3629#section-6<br>junior 주의 "실행 환경 기본값에 따라" → "JVM 기본 charset에 기댐 (JDK 18부터 UTF-8 기본)" · https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/nio/charset/Charset.html#defaultCharset()<br>권고 단정형 3곳(charset 명시·utf8mb4·처음부터 맞춤) → "…기를 권한다", beginner "비밀 암호표" → "글자와 번호를 짝지은 표" |
| java/switch-expression-instanceof | ③ (그 밖) | 고침 | body "AI 코드에서 보이는 모습" "자주 보인다" → "만날 수 있다" (K-3d가 beginner만 고친 빈도 주장, 지침 ①) <br>body 핵심 "상수가 새로 추가되면 컴파일 오류로 알려 준다" → "이때 컴파일러가 암묵적인 `default`를 넣는다" · https://docs.oracle.com/en/java/javase/17/language/switch-expressions-and-statements.html (Exhaustiveness)<br>body 주의 "화살표와 콜론 스타일을 섞을 수 없다" 지움 (reference 밖)<br>body 주의·senior "`default`를 습관처럼 넣으면" → "넣으면 새 상수가 `default`로 흘러가므로, 넣을지 의도를 정하는 편이 좋다"<br>summary Java 14·16 버전은 그대로 (https://docs.oracle.com/en/java/javase/17/language/java-language-changes.html) |

## 부록 B. 이해도 표본 (+ SF-1 ✕ 4장)

> SF-1 이어 씀 19장: SF-1 부록 B 판정 뒤 본문이 바뀌지 않은 카드. 종합은 SF-1 판정 그대로(△는 SF-1에서 고쳤다).

| 카드 | 구분 | 플래그 | beginner | junior | senior | 종합 | 고친 절 / 다시 쓴 근거 |
|---|---|---|---|---|---|---|---|
| java/completable-future | SF-1 이어 씀 | - | ○ | △ | ○ | △ | SF-1에서 고침: junior 핵심(공통 body 핵심도 같이): `handle`·`whenComplete`·`exceptionally` 이름 추가 → 고친 뒤 ○ |
| java/exception-custom | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| java/pattern-matching-switch | SF-1 이어 씀 | - | ○ | △ | ○ | △ | SF-1에서 고침: junior 순서: 4. 위에서부터 첫 일치 case 하나만 실행 추가 → 고친 뒤 ○ |
| java/virtual-thread | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| spring/logging | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| spring/component-scan | SF-1 이어 씀 | - | ○ | △ | ○ | △ | SF-1에서 고침: junior: 순서 절(훑기 → 후보 → 빈 등록·주입)과 이유 추가 → 고친 뒤 ○ |
| spring/spring-boot-test | SF-1 이어 씀 | - | ○ | △ | ○ | △ | SF-1에서 고침: junior 순서: 요청 전에 대답을 정해야 하는 이유 한 문장 추가 → 고친 뒤 ○ |
| spring/testcontainers | SF-1 이어 씀 | - | △ | ○ | ○ | △ | SF-1에서 고침: beginner 용어: 이미지 예시 `neo4j:5` → `mysql:8.4`. junior의 neo4j 코드(공식 문서 예)와 MySQL 예제 불일치는 SF-1 부록 C로 넘겼고 K-3d 뒤에도 그대로 → **남음, B 확인** |
| web/sse | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| security/session-management | SF-1 이어 씀 | - | △ | ○ | ○ | △ | SF-1에서 고침: beginner 용어: JWT 풀이 추가 → 고친 뒤 ○ |
| security/security-filter-chain | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| security/security-test | SF-1 이어 씀 | ② (gpt) | ○ | ○ | ○ | ○ | - |
| mybatis/generated-keys | SF-1 이어 씀 | - | ○ | ○ | △ | △ | SF-1에서 고침: senior 위험: junior와 겹치는 keyColumn 항목 삭제 → 고친 뒤 ○ |
| database/locking-read | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| typescript/strict-mode | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| tooling/git-branch-merge | SF-1 이어 씀 | - | ○ | ○ | △ | △ | SF-1에서 고침: senior 위험: 근거 없고 모호한 3방향 병합 항목 삭제 → 고친 뒤 ○ |
| react/use-memo-callback | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| cs/hash-table | SF-1 이어 씀 | - | ○ | ○ | ○ | ○ | - |
| cs/http-caching | SF-1 이어 씀 (표본 늘림) | - | ○ | ○ | ○ | ○ | - |
| cs/dns | SF-1 ✕ (K-3d AC9) | ② | ○ | ○ | △ | △ | **SF-1 ✕ 풀림** (junior A·CNAME·TTL 순서, senior TTL 길이·A 대 CNAME 선택지, 예제 = 본문). senior 설계 의도 마지막 문장(junior 주의 되풀이) 지움 → 고친 뒤 ○ |
| web/filter-interceptor | SF-1 ✕ (K-3d AC9) | ② | ○ | ○ | △ | △ | **SF-1 ✕ 풀림** (junior 필터·인터셉터 구분과 호출 순서 7단계, 예제 = 본문). senior에 필터 대 인터셉터 선택 기준(다른 선택지)과 인터셉터 위험 2개(보안 계층으로 맞지 않음, `@ResponseBody` 응답은 `postHandle` 전에 커밋) 추가 → 고친 뒤 ○ · https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/HandlerInterceptor.html · https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet/handlermapping-interceptor.html |
| mybatis/n-plus-one | SF-1 ✕ (K-3d AC9) | - | ○ | ○ | ○ | ○ | **SF-1 ✕ 풀림** (예제 = 내포된 select 문제 + 조인·`columnPrefix` 해결, 본문 해법과 같음). 손질: junior 순서 2 "목록의 Blog마다", junior `<id>` "빠뜨리면 안 된다" → "지정하는 편이 좋다", senior 설계 의도 "작고 재사용 가능"·"resultMap이 커지고" → "구문은 단순하지만"·"조인 칼럼 별칭을 맞추고" · https://mybatis.org/mybatis-3/ko/sqlmap-xml.html |
| vue/composables | SF-1 ✕ (K-3d AC9) | - | ○ | ○ | ○ | △ | **SF-1 ✕ 풀림** (예제 = `useFetch(url)`·`watchEffect` 안 `toValue(url)`·`{ data, error }`, 본문·beginner와 같음). 공통: body 핵심 3 "ref를 그대로 돌려주면" → "여러 ref를 담은 평범한 객체로 돌려주면", 핵심 2 "Pinia 스토어가 더 적합" → "상태 관리(Pinia 같은 스토어)로 따로 다룬다", beginner 언제 보게 되나 "`composables/` 폴더에 있다면 거의" → "`use`로 시작하는 함수는 … 경우가 많아요" → 고친 뒤 ○ · https://ko.vuejs.org/guide/reusability/composables |
| cs/uri-url | 2차 새 카드 (표본 늘림) | ② | △ | ○ | △ | △ | beginner 용어에 리소스·호스트·경로 추가 · senior 첫 문장(junior 되풀이) → "구성 요소의 경계를 예약 문자로 정해 두고, 각 스킴·구현이 그 문자를 다시 구분자로 쓰게 남겨 둔다" · 공통: body-junior 핵심에 UTF-8 옥텟 인코딩 한 줄(summary-junior와 맞춤), 예제 구성 요소 눈금자 쿼리·프래그먼트 한 칸 밀림 정렬 → 고친 뒤 ○ · https://www.rfc-editor.org/rfc/rfc3986#section-2.2 |
| tooling/eslint | 2차 새 카드 (표본 아님, 작업표에서 함께 봄) | ② | △ | ○ | △ | △ | beginner 용어 글롭 패턴 추가 · senior 설계 의도 첫 문장(핵심·junior 순서 되풀이) 지움 → 고친 뒤 ○ · https://eslint.org/docs/latest/use/configure/configuration-files |
| database/subquery | 2차 새 카드 | ② | ○ | △ | △ | △ | junior: 상관 서브쿼리 읽는 순서 한 문장, `NOT IN`과 NULL 이유 추가 · senior: ANY·ALL → `MAX()`·`MIN()` 대체에 "안쪽 결과가 비었거나 NULL이면 결과가 달라질 수 있다" 단서(빈 테이블에서 `> ALL`은 TRUE, MAX 비교는 NULL) → 고친 뒤 ○ · https://dev.mysql.com/doc/refman/8.4/en/all-subqueries.html · https://dev.mysql.com/doc/refman/8.4/en/correlated-subqueries.html |
| web/problem-detail | 2차 새 카드 | - | △ | △ | △ | △ | **junior 주의 틀림**: 메시지 코드 "type·detail도 같은 방식" → detail은 `problemDetail.` 뒤에 클래스 이름(+접미사) · beginner 비유 "심각도" → "처리 결과 번호", 용어 `@RestControllerAdvice` 추가, "`ProblemDetail`을 쓰는 서버예요" → "…일 수 있어요" · senior 공통 되풀이(부트 자동 구성 선택지·구현 정보 위험) 지움 · junior 주의 `instance`에 "그 이전 버전에서는 요청 경로가 들어가 예제 응답과 다를 수 있다" → 고친 뒤 ○ · https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html |
| cs/websocket | 2차 새 카드 | - | △ | △ | △ | △ | **본문 ≠ 예제**: 닫기 "처음 보낸 쪽이 연결을 닫는다" ↔ 예제 "서버가 TCP를 닫는다" → "처음 쪽이 닫힘으로 처리, 실제 TCP는 보통 서버가 먼저 닫는다"(body 핵심·junior 순서) · beginner 용어 HTTP·클라이언트·서버 추가 · senior 첫 문단 HTTP Upgrade·한 포트 문장(junior 되풀이) → 최소 프레이밍 위에 애플리케이션이 얹을 것 → 고친 뒤 ○ · https://www.rfc-editor.org/rfc/rfc6455#section-7.1.1 · #section-1.5 |
| react/conditional-rendering | 2차 새 카드 (표본 늘림) | - | △ | △ | △ | △ | **본문 안 모순**: junior 순서 "거짓이면 식 전체가 `false`" ↔ "`0`이면 `0`" → 예외를 같은 줄에 · beginner 용어 `&&` "왼쪽이 참이면 오른쪽, 아니면 왼쪽 값 그대로" · senior null 반환·JSX 인스턴스 문단(junior 되풀이) 지움 → 고친 뒤 ○ · https://react.dev/learn/conditional-rendering |
| react/use-reducer | 2차 새 카드 | - | △ | △ | △ | △ | **본문 ≠ 예제**: junior 2단계 `changed_name`·`nextName` → 예제와 같은 `changed_draft`·`nextDraft` · beginner 용어 Hook·이벤트 핸들러 추가 · senior Strict Mode 두 번 호출(junior 되풀이)·"단순하면 useState로 충분"(판단) 지움 → 고친 뒤 ○ · https://react.dev/reference/react/useReducer |
| typescript/declaration-files | 2차 새 카드 | - | △ | ○ | △ | △ | **예제 오류**: `.d.ts` 예제에 `export function useLibrary` 구현이 섞여 파일이 모듈이 됨(전역 선언이 아니게 됨) → `export`를 빼고 주석으로 전역 선언이 되는 이유를 적음 (seed-check가 블록마다 따로 컴파일해 블록 분리는 안 됨). **본문 ≠ 예제**: `showGreeting(setting)` → 본문과 같은 `greet(setting: GreetingSettings)`, `type GreetingLike = … \| Greeter` 추가(본문 `MyGreeter` → `Greeter`). `tsc --strict` 통과 · beginner 용어 라이브러리·타입 · senior 설계 의도 "대가는 …"·위험 2개(공통 되풀이·근거 없음) → 버전 확인 권고 한 줄 → 고친 뒤 ○ · https://www.typescriptlang.org/docs/handbook/declaration-files/by-example.html |
| java/lambda-functional-interface | 그 밖 (표본 늘림) | - | △ | △ | △ | △ | **본문 ≠ 예제**: junior 순서 3단계·senior가 카드에 없는 `CheckPerson`·`tester.test(p)`·`Person`(튜토리얼 예) → 카드 예제 `longName.test(name)`·`upper.apply(name)`로, 핵심 메서드 참조 `String::length` → 예제의 `String::toUpperCase` · summary "메서드 하나짜리" → "추상 메서드 하나짜리" · 빈도 2곳("자주 나온다"·"거의 항상") · beginner 용어 인터페이스·스트림·콜백 · senior 되풀이 → 람다는 새 스코프를 만들지 않아 shadowing이 없다 → 고친 뒤 ○ · https://docs.oracle.com/javase/tutorial/java/javaOO/lambdaexpressions.html |
| spring/transactional | 그 밖 (SF-1 이어 봄) | - | △ | ○ | △ | △ | SF-1 △(junior `rollbackFor`) 풀림. **예제 주석 ↔ 본문**: "예외가 나면 insert도 롤백" → "RuntimeException이면 롤백, checked는 `rollbackFor` 없으면 커밋" · beginner 용어 "선언적 = 자바 코드가 아니라 설정"(본문 어노테이션과 어긋남)·"롤백" 쉬운 풀이로 · junior 순서 unchecked에 `RuntimeException`·`Error` · senior 위험 2(세 번째 되풀이·"흔하다") 한 줄로 → 고친 뒤 ○ · https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html |
| java/text-block-var | 그 밖 (표본 늘림, ① 플래그) | ① | △ | ○ | △ | △ | 이름·summary·예제에 var가 있는데 수준 절에 없음. 이름 유지(AC9)라 카드를 좁히지 않고 수준마다 var 추가: beginner summary·용어, junior 핵심(컴파일 시점 추론·지역 변수만), senior(타입이 안 보이는 곳의 읽기 비용) · senior "람다 안에 넣기보다" → 가이드 G6 "복잡한 식 안에 넣기보다 지역 변수나 `static final` 필드로" · beginner 빈도 "자주" 지움 → 고친 뒤 ○ · https://docs.oracle.com/en/java/javase/17/text-blocks/index.html · https://docs.oracle.com/en/java/javase/17/language/local-variable-type-inference.html |
| vue/v-html-sanitize | 2차 새 카드 | - | △ | △ | △ | △ | **senior가 문서 취지와 어긋남**: 다른 선택지 "다른 사용자에게 보이면 정화를 거친 문자열만" → 문서의 두 안전 경우(작성자 본인만·샌드박스 iframe)대로, summary-senior 정화와 100% 안전 경고 분리 · junior DOMPurify 권고에 "(MDN XSS 문서가 권한다)", 예제 `marked` 설명 한 줄 · beginner 용어 디렉티브 풀이·Markdown, "걸러도 100% 안전 보장은 없다" → 고친 뒤 ○ · https://ko.vuejs.org/guide/best-practices/security · https://developer.mozilla.org/en-US/docs/Web/Security/Attacks/XSS |
| vue/lazy-route | 2차 새 카드 | - | △ | △ | △ | △ | **예제**: `manualChunks` 경로에 `.vue` 추가(Vite `resolve.extensions` 기본값에 `.vue` 없음) · beginner 용어 라우트 · junior 주의 "정적 import로 섞이면 나눈 의미가 줄어든다"(문서 밖 인과) → "문서는 정적 import를 동적 import로 바꾸라고 안내한다" · senior 다른 선택지 1·2(되풀이) → 정적·동적 import 선택과 문서 권고 한 줄, 위험 "원인을 찾기 어렵다" 지움 → 고친 뒤 ○ · https://router.vuejs.org/guide/advanced/lazy-loading.html · https://vite.dev/config/shared-options.html#resolve-extensions |
| mybatis/association-collection | 2차 새 카드 | - | △ | ○ | △ | △ | **과장**: summary-senior·senior "매핑 선언만으로·속성 하나로 바꾼다" → "`select`↔`resultMap`으로 고르지만 중첩 결과는 SQL(조인·별칭)도 바꿔야 한다" · **본문 ≠ 예제**: 예제에 중첩 select 형태를 주석 한 줄로, 비유·summary 게시글·댓글 → 예제와 같은 블로그·글 · beginner 용어 resultMap · senior 되풀이(ofType, 목록 권고, columnPrefix 위험) 지움 → 고친 뒤 ○ · https://mybatis.org/mybatis-3/ko/sqlmap-xml.html |
| java/junit5 | 2차 새 카드 | - | △ | ○ | △ | △ | summary-junior "void로 선언한다" → "값을 반환하지 않는다(`@TestFactory`만 예외)" · 예제 `assertThrows`를 junior 핵심에 한 줄 · beginner 용어 void·public·private · summary-senior "선언을 간결하게 했다"(의도 추정) 지움 → 고친 뒤 ○ · https://docs.junit.org/current/user-guide/#writing-tests |
| typescript/ts-functions | 2차 새 카드 | - | △ | △ | △ | △ | junior 오버로드 2번 "그래서 … 두 개 이상 둔다"(인과 바뀜) → 시그니처로 적는 이유와 두 개 이상 권고를 나눔 · senior 설계 의도 "화살표 함수와 모양을 맞춰"(의도 추정)·위험 2(공통 주의 되풀이) 지움 · 예제 `as const` 주석 · beginner 용어 타입·props → 고친 뒤 ○ · https://www.typescriptlang.org/docs/handbook/2/functions.html |
| spring/graphql-controller | 2차 새 카드 | - | △ | ○ | △ | △ | senior "생략과 null 구분 … `@Arguments` 전체 맵" → 문서가 드는 `ArgumentValue` · 위험 1.2 `@Argument Map` 변화(공통 주의 되풀이) 지움 · beginner 용어 애너테이션 → 고친 뒤 ○. reference(spring-graphql)가 DS-01 목록 밖 → DS-01 등록(이 PR) · https://docs.spring.io/spring-graphql/reference/controllers.html |
| tooling/vite-dev-proxy | 2차 새 카드 | - | △ | ○ | △ | △ | **본문 ≠ 예제**: 키 `'/api'` → 예제와 같은 `'/api/'`(junior 순서·언제 보나요) · `changeOrigin` "Host 헤더"(Vite 문서 밖) 단정 약화 · beginner 용어 Vite·localhost·포트·fetch · senior 설계 의도 앞 두 문장·WS Origin 위험(되풀이) 지움 → 고친 뒤 ○ · https://vite.dev/config/server-options.html#server-proxy |
| database/charset-collation | 2차 새 카드 | - | △ | ○ | △ | △ | beginner "é의 점 같은 표시" → "위쪽 부호", COLLATE 풀이 · senior 위험 2(junior·공통 되풀이) → "콜레이션은 스키마에 고정된 '같다'의 정의라 나중에 바꾸면 다시 판단된다" 한 줄 → 고친 뒤 ○ · https://dev.mysql.com/doc/refman/8.4/en/charset-unicode-sets.html |
| javascript/map-set | 2차 새 카드 | - | △ | ○ | △ | △ | beginner 용어 배열·객체·전개 구문 · senior 설계 의도(주의 되풀이) → 전용 타입·SameValueZero, 다른 선택지 "객체" 지움 → 고친 뒤 ○ · https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Global_Objects/Map |
| javascript/template-literals | 2차 새 카드 | - | ○ | ○ | △ | △ | summary "백틱으로 감싼 문자열"(태그드 템플릿은 문자열이 아닐 수 있음) → "리터럴로 … 문자열을 만들고" · senior "조각을 안전하게 기준으로" → 문서 이유 "이 배열을 키로 결과를 캐시", 다른 선택지 `+`·`String.raw`(되풀이) 지움 → 고친 뒤 ○ · https://developer.mozilla.org/ko/docs/Web/JavaScript/Reference/Template_literals |
| react/use-ref | 2차 새 카드 | - | △ | ○ | △ | △ | beginner 용어 state · senior 인과 "React가 모른다 → 그래서 금지" → 금지 이유는 순수 함수 기대로 분리, 초기화 예외 문단 되풀이 줄임 → 고친 뒤 ○ · https://react.dev/reference/react/useRef |
| react/lazy-suspense | 2차 새 카드 (표본 늘림) | - | △ | ○ | △ | △ | beginner 용어 Suspense · senior 셋째·넷째 문단(junior 되풀이) 지움 · summary-junior "Promise의 `.default`" → "Promise가 이행된 값의 `.default`" → 고친 뒤 ○ · https://react.dev/reference/react/lazy |
| security/authentication-principal | 그 밖 | - | △ | ○ | △ | △ | body 주의 "AI 코드에서 … 흔하다"(빈도) → "이미 있는 컨텍스트를 고치는 코드를 볼 수 있다" · beginner 용어 JWT, 빠진 `## 언제 보게 되나` 제목 · senior 근거 없는 평가("테스트에서 대체하기 쉽다", "웹 계층에 대한 숨은 의존") 약화 → 고친 뒤 ○ · https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html#servlet-authentication-securitycontextholder |
| javascript/es-modules | 그 밖 (SF-1 이어 봄) | - | ○ | ○ | ○ | △ | SF-1 △(예제 경로) 풀림. 공통: summary-senior 대가("최상위 export·웹 서버") ↔ body-senior(콘솔 접근·엄격 모드) → body-senior에 맞춤 · 예제 `import("./chart.js")`에 "views/chart.js (이 예제에는 없음)" 주석 → 고친 뒤 ○ · https://developer.mozilla.org/ko/docs/Web/JavaScript/Guide/Modules |
| tooling/gradle-dependencies | 그 밖 (SF-1 이어 봄) | - | ○ | ○ | △ | △ | senior 위험 "전이 의존성을 직접 쓰면 버전이 바뀔 때 깨진다"(Gradle 문서에 근거 없음) 지움 · summary-senior "클래스패스가 가벼워지고"(평가) → 사실 문장 → 고친 뒤 ○ · https://docs.gradle.org/current/userguide/declaring_dependencies.html |
| web/request-binding | 그 밖 (SF-1 이어 봄) | - | ○ | ○ | ○ | ○ | SF-1 뒤 빈도 문장 1곳이 권고형으로 바뀜(개선). 고칠 것 없음 |
| vue/provide-inject | 그 밖 (SF-1 이어 봄) | - | ○ | ○ | ○ | ○ | SF-1 뒤 "AI가 자주 써요" 한 줄 지움(개선). 고칠 것 없음 |

> 카테고리별 (12-03, 표본 50장 = SF-1 이어 씀 19 + 새로 읽음 31): java ○2△5✕0 · spring ○1△5✕0 · web ○2△2✕0 · security ○2△2✕0 · mybatis ○1△2✕0 · vue ○1△3✕0 · database ○1△2✕0 · javascript ○0△3✕0 · tooling ○0△3✕0 · typescript ○1△2✕0 · react ○1△4✕0 · cs ○2△3✕0
> 표본 전체 50장: ○ 14 · △ 36 · ✕ 0 → 이해됨 비율 14/50 = 28% (△를 고친 뒤 49/50 = 98%. 남은 1장은 spring/testcontainers의 junior neo4j 코드 ↔ MySQL 예제, SF-1 이어 씀). 새로 읽은 31장만 보면 ○ 2 · △ 29 (고친 뒤 31/31). △의 대부분은 beginner 용어 누락·senior 되풀이·본문 ↔ 예제 이름 불일치였고, 사실 오류는 web/problem-detail(메시지 코드 규칙)·database/subquery(ANY·ALL → MAX·MIN 대체)·vue/v-html-sanitize(정화를 안전한 경우로 끼움)·cs/websocket(TCP 닫는 쪽)·typescript/declaration-files(예제가 모듈이 됨)였다.
> **SF-1 ✕ 4장: 모두 풀림** (K-3d AC9로 A가 다시 쓴 뒤 B 판정 ✕ 없음). dns·filter-interceptor·composables는 △를 B가 고쳐 ○, n-plus-one은 ○. 수준 칸은 작업표 AI 메모를 B가 읽고 받아들인 것이다 (9절 위험 ③).

## 부록 C. 결과 요약

### C-1. SF-1 작성 지침 재발

| 문제 유형 (SF-1 부록 C (3)) | 2차 새 카드 재발 수 | 예시 카드 |
|---|---|---|
| ① 근거 없는 빈도 주장 | 1 (1장) | database/subquery ("보통"). 그 밖 카드에서는 java/switch-expression-instanceof·lambda-functional-interface·text-block-var·database/join·index·security/authentication-principal에 남아 있었다 (모두 고침) |
| ② 권고를 단정형으로 | 21 (12장) | cs/process-thread, database/subquery, vue/v-html-sanitize |
| ③ reference(DS-01) 밖 라이브러리 사실 | 17 (8장) | cs/uri-url(Spring `{id}` 표기), cs/process-thread(서버 스레드), vue/v-html-sanitize(DOMPurify) |
| ④ 이유·주어를 바꿔 쓴 인과 | 16 (11장) | security/refresh-token(RFC 6749 §6 이유), typescript/ts-functions(오버로드 두 개 이상), react/use-ref(렌더링 중 금지 이유) |
| ⑤ 일반화 정의가 뒤 예외와 어긋남 | 16 (12장) | react/conditional-rendering(`&&` 거짓 ↔ 0), web/problem-detail(메시지 코드), database/subquery(ANY·ALL ↔ MAX·MIN) |
| ⑥ senior가 junior·공통 되풀이 | 43 (23장) | typescript/ts-functions, tooling/eslint, web/problem-detail |
| ⑦ beginner 용어 풀이 누락 | 31 (21장) | vue/v-html-sanitize, tooling/vite-dev-proxy, react/lifting-state-up |
| ⑧ 예제와 본문 불일치 | 15 (13장) | typescript/declaration-files(`showGreeting`·모듈), react/use-reducer(`changed_name`), cs/websocket(TCP 닫는 쪽), tooling/vite-dev-proxy(`'/api'` 키) |

> C-1 (12-03): 2차 새 카드 중 B가 읽은 24장(② 6장 + ③ 1장 + 표본 19장 − 겹침 2) 기준. ① 빈도 주장은 K-3d 지침과 `seed-check` 빈도 경고(K-3d AC3)로 1건만 남았고, ⑥ senior 되풀이(24장 중 23장)와 ⑦ beginner 용어 누락(21장)이 가장 많았다. 이 두 유형은 `seed-check`가 잡지 못하고 ③ 판정도 사실 문장만 보므로 사람 표본에서만 드러난다.

### C-2. 고친 카드

| 카드 | 묶음 | 바뀐 절 (부록) |
|---|---|---|
| cs/dns | ② · 표본 (SF-1 ✕) | summary-junior, body-junior 핵심·왜 이 순서인가·주의, body-senior 설계 의도, example 주석 (A-2, B) |
| web/filter-interceptor | ② · 표본 (SF-1 ✕) | body 주의, summary-senior, body-junior 순서·왜 이 순서인가·주의, body-senior 다른 선택지·위험 (A-2, B) |
| mybatis/n-plus-one | 표본 (SF-1 ✕) | body-junior 순서·왜 이 순서인가, body-senior 설계 의도 (B) |
| vue/composables | 표본 (SF-1 ✕) | body 핵심, body-beginner 언제 보게 되나 (B) |
| react/lifting-state-up | ③ | body-junior 순서·주의, body-beginner 용어 (A-3) |
| cs/utf8-unicode | ③ | body 핵심·주의, body-beginner, body-junior 핵심·주의, body-senior (A-3) |
| java/switch-expression-instanceof | ③ | body 핵심·AI 코드에서 보이는 모습·주의, body-senior (A-3) |
| security/refresh-token | ② | summary-junior, summary-senior, body-beginner 용어, body-junior 순서, body-senior 설계 의도·위험 (A-2) |
| cs/uri-url | ② · 표본 | summary-junior, summary-senior, body-beginner·용어, body-junior 핵심, body-senior, example 눈금자 (A-2, B) |
| tooling/eslint | ② · 표본 | body-beginner·용어, body-junior 순서, body-senior 설계 의도·다른 선택지 (A-2, B) |
| cs/process-thread | ② | body 핵심, body-beginner·용어, body-junior 주의, body-senior 고르는 기준 (A-2) |
| security/authorize-http-requests | ② | summary-senior, body-junior 주의 (A-2) |
| database/subquery | ② · 표본 | body 핵심·주의, summary-senior, body-junior 고르는 기준·중첩과 바깥 별칭, body-senior 다른 선택지 (A-2, B) |
| database/group-by-aggregate | ② | body 주의 (A-2) |
| database/join | ② | body 주의, body-junior 언제 보나 (A-2) |
| database/index | ② | body 주의 (A-2) |
| web/problem-detail | 표본 | body-beginner·용어·언제 보게 되나, body-junior 주의, body-senior (B) |
| cs/websocket | 표본 | body 핵심, body-beginner 용어, body-junior 순서, body-senior (B) |
| react/conditional-rendering | 표본 | body-beginner 용어, body-junior 순서, body-senior (B) |
| react/use-reducer | 표본 | body-beginner 용어, body-junior 순서, body-senior (B) |
| typescript/declaration-files | 표본 | body-beginner 용어, body-junior 핵심, body-senior 설계 의도·위험, example (B) |
| java/lambda-functional-interface | 표본 | summary, body 핵심·AI 코드에서 보이는 모습, body-beginner 용어·언제 보게 되나, body-junior 순서, body-senior (B) |
| spring/transactional | 표본 | body-beginner 용어, body-junior 순서, body-senior 위험, example 주석 (B) |
| java/text-block-var | 표본 | summary-beginner, body-beginner 용어·언제 보게 되나, body-junior 핵심, body-senior (B) |
| vue/v-html-sanitize | 표본 | summary-senior, body-beginner·용어, body-junior 핵심, body-senior 다른 선택지 (B) |
| vue/lazy-route | 표본 | body-beginner 용어, body-junior 주의, body-senior, example 경로 (B) |
| mybatis/association-collection | 표본 | summary, summary-beginner, summary-senior, body-beginner·용어, body-senior, example 주석 (B) |
| java/junit5 | 표본 | summary-junior, summary-senior, body-beginner 용어, body-junior 핵심 (B) |
| typescript/ts-functions | 표본 | body-beginner 용어, body-junior 순서, body-senior, example 주석 (B) |
| spring/graphql-controller | 표본 | body-beginner 용어, body-senior 다른 선택지·위험 (B) |
| tooling/vite-dev-proxy | 표본 | summary-junior, body-beginner 용어·언제 보나요, body-junior 순서·주의, body-senior (B) |
| database/charset-collation | 표본 | body-beginner 용어·언제 보게 되나, body-senior 위험 (B) |
| javascript/map-set | 표본 | body-beginner 용어, body-senior (B) |
| javascript/template-literals | 표본 | summary, body-senior (B) |
| react/use-ref | 표본 | body-beginner 용어, body-senior (B) |
| react/lazy-suspense | 표본 | summary-junior, body-beginner 용어, body-senior (B) |
| security/authentication-principal | 표본 | body 주의, body-beginner 용어·언제 보게 되나, body-senior (B) |
| javascript/es-modules | 표본 | summary-senior, example 주석 (B) |
| tooling/gradle-dependencies | 표본 | summary-senior, body-senior 위험 (B) |

### C-3. 알려진 한계 (미확인·판정 낡음)

- **② 미확인 189문장**: 판정기가 근거 없음으로 본 문장 중 AI 작업표가 `근거 찾음`으로 보고 B가 직접 열지 않은 것 (새로 본 11장 134 + SF-1 이어 쓴 gpt 4장 55). 같은 계열 모델이 찾은 근거라 사람 확인으로 적지 않는다.
- **AC5 미충족 6장**: cs/process-thread(join.html)·security/authorize-http-requests(#authorizing-endpoints)·database/subquery(all-subqueries.html)·database/group-by-aggregate(group-by-handling.html)·database/join(semijoins.html)·database/index(optimization-indexes.html)는 B가 `근거 찾음` 문장을 열어 보지 않았다. 확인할 문장과 위치는 A-2 각 행의 "근거 확인: 없음 (… 확인 대기)"에 있다.
- **판정 낡음 39장**: C-2의 39장 (SF-2가 고친 카드 39 = `seed-check` 낡음 39, ③ 판정 결과가 없던 카드 0, 예제만 바꾼 카드 0 → AC10 일치). SF-2 뒤 판정 항목이 없어 다시 판정하지 않는다.
- **reference 한계**: cs/dns의 `dig` 사용법은 DS-01 어디에도 문서가 없어 본문에서 지우고 예제 주석으로만 남겼다. cs/dns·web/filter-interceptor는 reference 한 페이지에 핵심 내용이 없어(#332) 근거를 같은 호스트의 다른 페이지(RFC 1034·1035, Spring MVC Interception)에서 찾았다.
- **남은 표본 △ 1장**: spring/testcontainers의 junior neo4j 코드(공식 문서 예) ↔ MySQL 예제 (SF-1 부록 C (2)에서 넘긴 것. SF-2는 SF-1 판정을 이어 씀).
- 못 읽은 카드: 없음 (확인 대상 72장 모두 판정).
