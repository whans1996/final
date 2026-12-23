# K-2a NCS 공공데이터 바탕 데이터 + 카탈로그 개편

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #328) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | K-2a (로드맵 K-2를 12-02에 K-2a·K-2b로 나눔) |
| 우선순위 | T1 (로드맵 K-2) · 공식 명세서 대응 (바탕 도메인 = 공공데이터) |
| 영역 오너 | A 김동환. 카드 목록·상세·관리자 화면(`frontend/src/components/concept/`·`views/concept/`·관리자 카드)은 B 김준섭 파일이라 PR에서 @JoonseobKim 멘션 |
| 관련 필수 요구사항 | ⑦ 콘텐츠 데이터 관리 · ⑧ 목록/검색 · ⑨ 상세 · 명세서 1.2 2) 사용 데이터(제공 데이터·외부 API JSON) |
| 의존 spec | K-1 (카테고리 12종·카드 수준 칸), F-09·F-10 (카드 목록·상세), F-13 (관리자 카드), DS-09 (데모 데이터) |
| 관련 이슈 | 없음 |
| 승인 | 김동환 2026-12-02 |

## 1. 목적

관통 프로젝트 가이드(12-02): **근본 도메인이 창작 데이터가 아니어야 한다.** 오픈데이터에서 가져온 정보를 바탕으로 사용자의 리뷰·찜·평점 같은 파생 데이터를 쌓는 형태여야 한다. 지금 바탕 콘텐츠인 개념 카드 145장은 팀이 공식 문서를 근거로 작성한 것이라 창작 데이터로 읽힐 수 있다.

그래서 **공공데이터포털의 NCS(국가직무능력표준) 능력단위**(한국산업인력공단, 이용허락범위 제한 없음)를 바탕 데이터로 들인다. 개념 카드는 능력단위에 연결된 **파생 학습 콘텐츠**로 자리를 바꾼다. 냠냠코치에서는 식약처 음식 DB → 식단 기록 → 분석·리뷰로 이어지는데, 왜이코드에서는 이것이 NCS 능력단위 → 개념 카드 → 분석·퀴즈·리뷰·찜이 된다. 카드 목록은 "어떤 직무 능력을 위한 카드인가"(능력단위)로도 거를 수 있게 하고, 내 수준의 카드를 앞에 보여 준다.

**K-2 원래 범위(2차 점검 11-26)도 함께 한다.** 개념 추출(F-08)이 LLM에 보내는 기존 카드 목록(카탈로그)은 지금 숨긴 카드만 빼고 전체를 보내며, 6,000자에서 자른다(`ConceptPrompts.input`). 카드가 200장 이상(K-3d)으로 늘면 뒤쪽 카드가 조용히 빠져서 기존 카드에 연결되지 못하고 중복 초안이 생긴다. 그래서 분석에서 탐지한 스택에 맞는 카테고리의 카드만 먼저 거르고, 그래도 상한을 넘으면 로그를 남긴다. 이 변경은 AI 입력을 바꾼다. 기준선(EV-1)은 이미 끝났으므로 머지 조건은 충족한다.

시연에서도 우리가 만든 데이터만 보이지 않게 한다. 공개 오픈소스 저장소(DS-02-04)를 분석하는 장면을 넣고, DS-09는 "사용자 입력 예시"로 고쳐 적는다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_...()`

### 데이터 (BE·스크립트)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 저장소의 스냅샷 `data/ncs/ncs-units.json`(아래 4절)이 있을 때 | Flyway가 실행되면 | `ncs_units`에 세분류 6종(응용SW엔지니어링·DB엔지니어링·보안엔지니어링·UI/UX엔지니어링·SW아키텍처·IT테스트)의 능력단위가 스냅샷과 같은 건수로 들어 있다. 이름에 `(구버전)`이 붙은 능력단위는 없다 (12-02 응답 기준 103건 중 12건 제외 → 91건). 다시 실행해도 중복되지 않는다 |
| AC2 | 시드 카드 145장이 있을 때 | Flyway가 실행되면 | `PUBLISHED`이고 `source=SEED`인 카드는 모두 능력단위가 1개 이상 연결된다. 카드 파일 frontmatter에 `ncs:`(코드 목록)가 있으면 그것을, 없으면 카테고리 기본 연결(4절 표)을 쓴다. 스냅샷에 없는 코드를 적으면 `seed-build.mjs --check`가 실패한다 |
| AC3 | 분석 중 AI 초안 카드(F-08, `source=AI`)가 새로 생길 때 | 카드가 저장되면 | 그 카테고리의 기본 능력단위가 같은 트랜잭션에서 연결된다 |
| AC4 | `node scripts/ncs-fetch.mjs`를 `DATA_GO_KR_SERVICE_KEY` 환경변수와 함께 실행하면 | 공통 NCS 정보 상세 API(15150267)의 모든 쪽을 받은 뒤 | 6종 세분류·구버전 제외로 거른 스냅샷 JSON(코드 순 정렬, 출처 메타 포함)을 쓴다. 키가 없으면 키 값을 출력하지 않고 종료 코드 1로 끝난다. 테스트는 저장된 응답 fixture로 돈다 (실제 호출 없음) |

### API

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | 누구나 | `GET /api/ncs-units`를 부르면 | 200과 능력단위 목록(세분류·코드 순)을 받는다. 각 항목에 `conceptCount`(연결된 PUBLISHED 카드 수)가 있다. `subClass`로 세분류를 거를 수 있다 |
| AC6 | 누구나 | `GET /api/ncs-units/{code}`를 부르면 | 200과 능력단위 상세(정의·수준·분류 4단계·출처)를 받는다. 없는 코드면 404 `NCS_404` |
| AC7 | 누구나 | `GET /api/concepts?ncsUnit={code}`를 부르면 | 그 능력단위에 연결된 PUBLISHED 카드만 받는다. 기존 `keyword`·`category`·`difficulty`와 함께 쓸 수 있다. 없는 코드면 빈 목록이다 |
| AC8 | 로그인한 사용자(수준 JUNIOR)가 | `sort`를 주지 않고 `GET /api/concepts`를 부르면 | 기본 정렬 `LEVEL_FIRST`가 적용되어, 내 수준 난이도(JUNIOR) 카드가 먼저 오고 그 안에서는 POPULAR 순이다. 비로그인 기본값은 지금처럼 POPULAR이다. `sort=POPULAR`·`LATEST`를 주면 그대로 따른다 |
| AC9 | 누구나 | `GET /api/concepts/{id}`를 부르면 | 응답에 `ncsUnits`(코드·이름·수준·세분류)가 들어 있다 |
| AC10 | ADMIN이 서버에 `DATA_GO_KR_SERVICE_KEY`가 설정된 상태에서 | `POST /api/admin/ncs-units/sync`를 부르면 | 서버가 공공데이터 API(JSON)를 쪽마다 불러 6종 세분류·구버전 제외로 거른 뒤 `ncs_units`에 upsert하고 `{fetched, created, updated, unchanged}`를 돌려준다. 스냅샷에 없던 능력단위도 들어간다. 기존 능력단위는 지우지 않는다 (카드 연결 보존) |
| AC11 | 위 동기화에서 | 키가 없으면 / 공공데이터 API가 오류·시간 초과면 | 각각 503 `NCS_001` / 502 `NCS_002`이고 DB는 바뀌지 않는다. 응답·로그 어디에도 키 값이 나오지 않는다 |
| AC12 | 일반 회원·비로그인 | `POST /api/admin/ncs-units/sync`를 부르면 | 403 / 401 |

### FE

| ID | Given | When | Then |
|---|---|---|---|
| AC13 | 카드 목록 `/concepts`에서 | 처음 열면 | 위에 "능력단위로 찾기"가 있다. 세분류 탭을 고르면 그 세분류의 능력단위 칩(카드 수 함께)이 보이고, 칩을 누르면 `?ncsUnit=` 쿼리로 목록이 걸러진다. 기존 키워드·카테고리·난이도 필터와 함께 쓸 수 있다. 걸러진 상태는 URL 쿼리에 남아 새로 고침·뒤로 가기에도 유지된다 |
| AC14 | 로그인한 사용자가 카드 목록을 열면 | 정렬 선택이 없을 때 | 정렬 표시가 "내 수준 먼저"이고 첫 카드들이 내 수준 난이도다 |
| AC15 | 카드 상세에서 | 연결된 능력단위가 있으면 | "NCS 능력단위" 절에 능력단위 칩(이름·수준)과 "출처: 한국산업인력공단 NCS, 공공데이터포털" 표기가 보이고, 칩을 누르면 그 능력단위로 거른 카드 목록으로 간다 |
| AC16 | `/licenses` 화면에서 | 열면 | DS-01 출처 목록과 함께 DS-10(NCS, 한국산업인력공단, 이용허락범위 제한 없음, 공공데이터포털 주소)이 보인다 (`datasets.json`을 빌드 때 읽는 기존 방식) |
| AC17 | ADMIN이 관리자 카드 화면에서 | "NCS 동기화" 버튼을 누르면 | 진행 중 표시 뒤 결과(받은 수·새로·바뀜·그대로)나 에러 메시지(`NCS_001`·`NCS_002`)가 보이고, 누르는 동안 버튼이 비활성이다 |

### AI 개념 추출 카탈로그 (K-2 원래 범위)

| ID | Given | When | Then |
|---|---|---|---|
| AC18 | 선별 파일이 `.java` 3개·`*Mapper.xml` 1개·`.vue` 2개인 분석에서 | 개념 추출 프롬프트를 만들면 | 카탈로그에는 탐지된 스택 카테고리(java·spring·mybatis·vue·javascript, `.vue`는 4절 표대로 javascript도 넣는다)와 항상 넣는 공통 카테고리(web·security·tooling·cs·database)의 카드만 들어가고, react·typescript 카드는 빠진다. 순서는 지금처럼 PUBLISHED 먼저, 그다음 id. 탐지 규칙(확장자·경로 → 카테고리)은 4절 표를 따른다 |
| AC19 | 거른 뒤에도 카탈로그가 `catalogMaxChars`(6,000자)를 넘을 때 | 프롬프트를 만들면 | 지금처럼 앞에서부터 자르고, WARN 로그 한 줄에 분석 id·넣은 카드 수·버린 카드 수를 남긴다. 넘지 않으면 로그가 없다 |
| AC20 | 선별 파일에서 지원 스택 확장자가 하나도 탐지되지 않을 때 | 프롬프트를 만들면 | 거르지 않고 지금처럼 전체 카탈로그(숨긴 카드 제외)를 쓴다. 응답의 `conceptId`는 여전히 실제로 넣은 카드 id 안에서만 받는다 (`catalogIds`) |

## 3. API 계약

> Swagger Tag: 조회는 `개념 카드`, 동기화는 `관리자` (`docs/conventions.md` 8절 목록 안).

### `GET /api/ncs-units`

- 권한: 공개
- 쿼리: `subClass` (선택, 예 `응용SW엔지니어링`)
- 응답 `200`

```json
[
  {
    "code": "2001020211_23v6",
    "name": "서버프로그램 구현",
    "level": 5,
    "subClass": "응용SW엔지니어링",
    "conceptCount": 38
  }
]
```

### `GET /api/ncs-units/{code}`

- 권한: 공개
- 응답 `200`

```json
{
  "code": "2001020211_23v6",
  "name": "서버프로그램 구현",
  "level": 5,
  "definition": "서버프로그램 구현이란 애플리케이션 설계를 기반으로 개발에 필요한 환경을 구성하고, 프로그래밍 언어와 도구를 활용하여 공통모듈, 업무프로그램과 배치 프로그램을 구현하는 능력이다.",
  "largeClass": "정보통신",
  "middleClass": "정보기술",
  "smallClass": "정보기술개발",
  "subClass": "응용SW엔지니어링",
  "conceptCount": 38,
  "source": {
    "provider": "한국산업인력공단",
    "dataset": "국가기술자격시험_공통 NCS 정보 (공공데이터포털 15150267)",
    "url": "https://www.data.go.kr/data/15150267/openapi.do",
    "license": "이용허락범위 제한 없음",
    "syncedAt": "2026-12-03T10:00:00"
  }
}
```

- 에러: 404 `NCS_404` 없는 코드

### `GET /api/concepts` (변경)

- 쿼리 추가: `ncsUnit` (선택, 능력단위 코드). `sort`에 `LEVEL_FIRST` 추가. 기본값은 로그인 시 `LEVEL_FIRST`, 비로그인 시 `POPULAR`
- 응답 형식은 그대로 (`PageResponse<ConceptSummaryResponse>`)

### `GET /api/concepts/{id}` (변경)

- 응답 필드 추가

```json
{
  "ncsUnits": [
    { "code": "2001020211_23v6", "name": "서버프로그램 구현", "level": 5, "subClass": "응용SW엔지니어링" }
  ]
}
```

### `POST /api/admin/ncs-units/sync`

- 권한: ADMIN
- 요청 본문 없음
- 응답 `200`

```json
{ "fetched": 91, "created": 0, "updated": 2, "unchanged": 89 }
```

`fetched`는 세분류 6종·구버전 제외로 거른 뒤의 건수다 (12-02 기준 6종 103건 중 구버전 12건 제외 → 91). `created + updated + unchanged = fetched`.

- 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 401 | AUTH_401 | 비로그인 |
| 403 | AUTH_403 | ADMIN 아님 |
| 503 | NCS_001 | 서버에 공공데이터 인증키가 없음 |
| 502 | NCS_002 | 공공데이터 API 오류·시간 초과·응답 형식 이상 |

## 4. DB 변경·데이터

- Flyway: `V25__ncs_units.sql` (I-1b가 `V24__interview_answers.sql`을 먼저 머지해 V25. 12-02 구현 시작 때 `node scripts/next-migration.mjs`로 확인)

```sql
CREATE TABLE ncs_units (
    code         VARCHAR(20)   NOT NULL COMMENT 'NCS 능력단위 코드 (ncsClCd)',
    name         VARCHAR(100)  NOT NULL,
    level        TINYINT       NOT NULL COMMENT 'NCS 수준 1~8',
    definition   VARCHAR(1000) NOT NULL,
    large_class  VARCHAR(100)  NOT NULL,
    middle_class VARCHAR(100)  NOT NULL,
    small_class  VARCHAR(100)  NOT NULL,
    sub_class    VARCHAR(100)  NOT NULL,
    source_linked_on DATE      NULL COMMENT 'ncsLastLinkDt',
    synced_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (code),
    KEY idx_ncs_units_sub_class (sub_class)
);
CREATE TABLE concept_ncs_units (
    concept_id BIGINT      NOT NULL,
    ncs_code   VARCHAR(20) NOT NULL,
    PRIMARY KEY (concept_id, ncs_code),
    KEY idx_concept_ncs_units_code (ncs_code),
    CONSTRAINT fk_concept_ncs_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE,
    CONSTRAINT fk_concept_ncs_unit FOREIGN KEY (ncs_code) REFERENCES ncs_units (code)
);
```

- 스냅샷: `data/ncs/ncs-units.json` = `{ source: {dataset, url, license, fetchedAt}, units: [...] }`. `scripts/ncs-fetch.mjs`가 만든다. 키는 그 실행 때만 필요하고 CI·다른 PC는 키 없이 돈다. 원본 전체 응답(15,520건, 9MB)은 커밋하지 않는다.
- 생성본: `seed-build.mjs`가 스냅샷과 카드 frontmatter `ncs:`로 `R__seed_ncs_units.sql`을 만든다. 이 파일은 `R__seed_concepts.sql` 뒤에 실행된다(이름순). 능력단위는 upsert하고, 카드 연결은 카드 이름으로 찾는다. CI `seed-build.mjs --check`로 손으로 고친 생성본을 막는다.
- 카테고리 기본 연결 (frontmatter `ncs:`가 없을 때):

| 카테고리 | 능력단위 (코드) |
|---|---|
| java | 프로그래밍 언어 활용 (2001020231_23v5), 서버프로그램 구현 (2001020211_23v6) |
| spring | 서버프로그램 구현 (2001020211_23v6) |
| mybatis | 데이터 입출력 구현 (2001020205_23v6), SQL활용 (2001020413_19v4) |
| database | SQL활용 (2001020413_19v4), 데이터베이스 구현 (2001020405_19v4) |
| web | 인터페이스 구현 (2001020212_23v6) |
| vue·react | 화면 구현 (2001020225_23v6) |
| javascript·typescript | 화면 구현 (2001020225_23v6), 프로그래밍 언어 응용 (2001020230_23v5) |
| security | SW개발 보안 구축 (2001020611_25v6) |
| tooling | 개발자 환경 구축 (2001020233_23v5), 애플리케이션 배포 (2001020214_23v6) |
| cs | 응용SW 기초 기술 활용 (2001020232_23v5), 자료구조 활용 (2001020235_23v1) |

카드별 예외(예: 테스트 카드 → 단위테스트 실행 `2001040315_21v5`)는 frontmatter `ncs:`로 덮어쓴다. 예외를 몇 장에 적을지는 구현 때 카드 목록을 보고 정하고 PR에 표로 남긴다.

> 구현 (12-02): 위 표는 `backend/src/main/resources/ncs/category-defaults.json` 한 곳에 두고 `seed-build.mjs`(AC2)와 AI 초안 카드 연결(AC3)이 함께 읽는다. 예외는 25장 (테스트 카드 4 → IT테스트 단위·통합·환경, DB 성능·설계 3 + N+1 → 성능확보·물리 설계·SQL응용, `#{}`·`${}`·HTTPS → SW개발 보안 구축 추가, 계층 구조·REST·OpenAPI → 애플리케이션·인터페이스 설계, Flyway·Dockerfile → 배포·패키징, git 3 → 개발 환경 운영 지원, cs 중 자료구조가 아닌 8 → 응용SW 기초 기술 활용만).

- 개념 추출 카탈로그의 스택 탐지 규칙 (AC18, 선별 파일 경로만 본다. LLM·DB 없음):

| 선별 파일 | 넣는 카테고리 |
|---|---|
| `.java` | java, spring |
| `.xml` 중 경로나 이름에 `mapper`가 들어간 것 | mybatis |
| `.vue` | vue, javascript |
| `.js`·`.mjs`·`.cjs` | javascript |
| `.jsx` | react, javascript |
| `.ts` | typescript |
| `.tsx` | react, typescript |
| `.sql` | database |
| 항상 | web, security, tooling, cs, database |

  규칙은 `ConceptCatalogFilter`(새, `analysis.concept`) 한 곳에 두고 단위 테스트로 고정한다.

- 사용 테이블: `ncs_units`, `concept_ncs_units`, `concepts`(F-08 AI 카드 저장 시 기본 연결)
- 산출물: `docs/산출물/03-ERD.md`에 두 테이블 추가

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/concepts` 카드 목록(SC-08 계열, B 파일), `/concepts/:id` 카드 상세, `/licenses`, 관리자 카드 화면 |
| 컴포넌트 | `components/concept/NcsUnitPicker.vue`(새, 세분류 탭 + 능력단위 칩), `ConceptFilterBar.vue`(정렬에 "내 수준 먼저" 추가), `components/concept/ConceptNcsUnits.vue`(새, 상세의 능력단위 절), 관리자 카드 목록 머리의 "NCS 동기화" 버튼 |
| store | 없음 (목록 상태는 URL 쿼리) |
| API 함수 | `src/api/ncsUnits.js`: `fetchNcsUnits({ subClass })`, `fetchNcsUnit(code)`. `src/api/concepts.js` `fetchConcepts`에 `ncsUnit` 전달. `src/api/adminConcepts.js`: `syncNcsUnits()` |
| 상태별 UI | 능력단위 로딩·실패(목록은 그대로 쓰고 "능력단위를 불러오지 못했어요" 한 줄) / 걸린 카드 0장이면 "이 능력단위에 연결된 카드가 아직 없어요" / 동기화 진행·결과·에러 |

## 6. LLM

새 AI 호출은 없다. 개념 추출(EXTRACTING) 프롬프트의 **입력 카탈로그만** 거른다 (AC18~20). 프롬프트 파일·출력 스키마·mock fixture는 바뀌지 않는다. 다만 mock은 카탈로그 줄로 기존 카드를 고르므로(`MockLlmClient`), fixture가 고르는 카드가 거른 뒤에도 남는지 테스트로 확인한다.

외부 API 클라이언트: `NcsClient` 인터페이스, 실제 구현은 `RestClient`로 `ncs.api-base`(기본 `https://c.q-net.or.kr/openapi/NcsInfo`) `/ncsinfodetail.do?serviceKey=&pageNo=&numOfRows=1000&type=json`을 부른다. 호스트는 설정값으로 고정한다 (사용자 입력 URL 없음, SSRF 해당 없음). 연결 5초·읽기 30초 시간 제한. 키는 `DATA_GO_KR_SERVICE_KEY` 환경변수로만 받고 `.env.example`에 이름만 추가한다. 요청 URL 로그는 `serviceKey`를 가린다. 실제 호출 테스트는 `@Tag("live")`.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `NcsUnitSeedTest#AC1_...` | Testcontainers 통합 |
| AC2 | `NcsUnitSeedTest#AC2_...`, `scripts/test/seed-build.test.mjs` (`ncs:` 코드 검사, 기본 연결, `--check`) | 통합 + node:test |
| AC3 | `ConceptLinkServiceTest#K2a_AC3_...` (F-08 저장 경로: 새 카드 연결, 기존 시드·연결된 카드 보존, 두 분석 동시 저장 교착 없음) | 통합 |
| AC4 | `scripts/test/ncs-fetch.test.mjs` (fixture 응답, 쪽 넘김, 거르기, 키 없음) | node:test |
| AC5·AC6 | `NcsUnitControllerTest` | MockMvc 통합 |
| AC7·AC8·AC9 | `ConceptControllerTest` (기존 파일에 추가) | MockMvc 통합 |
| AC10·AC11·AC12 | `AdminNcsSyncControllerTest` (스텁 `NcsClient`: 쪽 2개·구버전 섞음·오류·시간 초과, 로그 캡처로 키 미노출 확인) | MockMvc 통합 |
| AC13·AC14 | `NcsUnitPicker.spec.js`, `ConceptFilterBar.spec.js`, `ConceptListView.spec.js` | Vitest |
| AC15 | `ConceptNcsUnits.spec.js` | Vitest |
| AC16 | `LicensesView.spec.js` (기존 파일에 추가) | Vitest |
| AC17 | 관리자 카드 목록 spec (기존 파일에 추가) | Vitest |
| AC18·AC20 | `ConceptCatalogFilterTest`, `ConceptPromptsTest` (기존 파일에 추가) | 단위 |
| AC19 | `ConceptPromptsTest#AC19_...` (로그 캡처) | 단위 |
| AC18~20 회귀 | `ConceptExtractorTest`·분석 파이프라인 통합 테스트가 mock fixture로 그대로 통과 | 통합 |
| 화면 | ui-verifier: `/concepts`(필터·칩), `/concepts/:id`, `/licenses` 데스크톱·모바일 | 화면 점검 |

## 8. 범위 밖

- **K-2b (12/03~12/05, K-2a가 12/02에 끝나 당김)로 넘김**: 내 학습 현황 능력단위별 이해도, 팀 약점 레이어를 능력단위 기준으로, 복습 계획에서 능력단위 골라 담기
- 관리자 화면에서 카드↔능력단위 연결 편집 (frontmatter·자동 연결만. 필요하면 S-1) (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절)
- NCS 능력단위요소·수행준거·지식·기술 (국가직무능력표준 정보_GW 15157547은 세부 기능 주소를 아직 못 찾았다)
- 6종 밖 세분류, 구버전 능력단위
- 분석 결과 화면(F-06)에서 능력단위 표시
- MITRE CWE 등 다른 오픈데이터

## 9. 시연 보완 (같은 PR의 문서 작업)

- `docs/산출물/09-데이터셋.md`: DS-10 NCS 절 추가(1.1 분류 표에 "바탕 데이터" 행, 2절 공공데이터포털 행 판정 "제외 → 채택 DS-10"), DS-05 시드 카드를 "DS-10 능력단위에 연결된 파생 학습 콘텐츠"로, **DS-09를 "사용자 입력 예시(시연용 가상 데이터)"로** 고쳐 적는다. 7절 제출 목록에 `data/ncs/ncs-units.json` 추가
- `data/datasets.json`: DS-10 항목 (split `content`, 출처·라이선스·수집일)
- 시연 줄거리에 **공개 오픈소스 저장소 DS-02-04(`mybatis/spring-boot-starter` xml 샘플, Apache-2.0) 분석 장면**을 넣는다. GitHub API(외부 API, JSON)로 받는 공개 데이터라는 점을 말한다. 팀 시나리오는 DS-09 스터디메이트 그대로. 적는 곳: `docs/기획서.md` 핵심 사용자 시나리오·명세서 구조 매핑과 `data/demo/README.md`
- `docs/기획서.md` 0절 "주제 제한" 행에 12-02 가이드(근본 도메인은 창작 데이터 불가, 오픈데이터 기반 파생 허용)를 추가하고, 1절 "서비스 범위의 핵심 정의"·2절 "명세서 구조 매핑"에 바탕 데이터 행(음식 DB ↔ NCS 능력단위)을 넣는다
- `docs/산출물/01-요구사항정의서.md`·`06-화면설계서.md`(카드 목록·상세)·`03-ERD.md`

## 10. 결정 필요

- 없음 (12-02 사용자 선택: 범위 넓게(K-2a·b), 스냅샷 + 관리자 동기화, 개발 6종 세분류, K-2에 흡수)

## 11. 구현 체크리스트

- [x] 브랜치 `feature/K-2a-ncs-catalog`
- [x] `scripts/ncs-fetch.mjs` + 스냅샷 `data/ncs/ncs-units.json` (12-02 받음: 15,520건 → 6종·구버전 제외 91건)
- [x] Flyway `V25__ncs_units.sql` + `seed-build.mjs` 확장 → `R__seed_ncs_units.sql`
- [x] AC별 실패 테스트 작성 (red 확인. AC1·AC2·AC15는 구현을 먼저 써서 red 확인을 건너뜀)
- [x] BE 구현 (green)
- [x] FE 구현 (green)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신, `ErrorCode` `NCS_001`·`NCS_002`·`NCS_404`
- [x] `.env.example`에 `DATA_GO_KR_SERVICE_KEY=` 추가
- [x] contract-checker 통과 (12-02: spec 403 코드 AUTH_403, FE JSDoc 2곳 고침)
- [x] ui-verifier 통과 (데스크톱·모바일, 12-02: SC-09·10·28 문제 0건. SC-20 관리자 동기화 버튼은 로컬 ADMIN 계정이 없어 화면 확인 못 함, Vitest로만)
- [x] reviewer 지적 사항 반영 (반드시 수정 1·권장 3, 권장 1건은 #327)
- [x] 9절 문서·산출물 반영 (기획서 0·1·2절, 01·03·06·09, Schema.sql V25, datasets.json DS-10, data/demo/README.md 7절)
- [x] PR 본문 @JoonseobKim (카드 화면·관리자 화면·`ErrorCode` 공통 파일)
- [x] PR CI 초록
- [x] 상태 DONE (PR #328, 12/02. Codex ✅ 138dc28)
