# WP-8 직무

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #397) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-8 (로드맵 트랙 `5 확장`, 12/06~12/06) |
| 우선순위 | **전부 필수** (H1·H2·H3·H4·H5, PR 하나. 12-05 사용자 선택) |
| 영역 오너 | A 김동환. 공통 파일 `MySettingsView`(희망 직무 고르기), `PUBLIC_GET_PATHS`(공개 GET 2개), `ErrorCode`(블록 안 추가)를 고치므로 PR에서 @JoonseobKim 멘션 |
| 관련 필수 요구사항 | ⑦ 콘텐츠 데이터 관리(바탕 데이터 NCS의 파생 데이터), ⑪ 학습 기록, 명세서 1.2 2) 사용 데이터(공공데이터 연동) |
| 의존 spec | K-2a(`ncs_units`·`concept_ncs_units`·카테고리 기본 연결), K-2b(능력단위 통계 정의·`POST /api/review-plans/ncs-units/{code}`), L-1c(학습함·읽음 정의), T-1a·WP-1(팀 프로젝트·공개 범위), F-03(내 프로필 수정), WP-12a(공통 부품) |
| 관련 이슈 | #362 (`Closes #362`) |
| 승인 | 김동환 2026-12-05 (`/implement WP-8` 지시) |

## 1. 목적

왜이코드의 바탕 데이터는 NCS 능력단위(개발 6종 세분류 91건, K-2a)인데, 사용자는 "어느 직무를 준비하는지"를 말할 곳이 없다. 그래서 학습 현황(K-2b)도 만난 능력단위만 늘어놓을 뿐 "내가 가려는 직무에서 무엇이 남았나"를 보여 주지 못하고, 분석 설명도 직무와 상관없이 같다.

WP-8은 **희망 직무 = NCS 세분류 하나**로 정하고(H1), 그 직무의 능력단위를 지하철 노선도처럼 늘어놓아 어디까지 왔는지 보여 준다(H2). 분석 워크스페이스에서는 내 직무와 이어지는 개념·파일을 표시하고(H3), 학습 기록으로 직무를 추천하고 팀 프로젝트에서 직무별 희망자와 코드 비중을 맞춰 본다(H4). 직무별로 공공 채용공고를 이어 준다(H5).

정본 근거: 기획서 7.8절 결정 1·11·14·33, `docs/점검/2026-12-04-확장계획.md` 2부 전체 목록 H1~H5·"UI 개편 > 화면별 계획" 3(대시보드 직무 역량 지하철 노선도), WP-6 spec 1.2절(H3을 WP-8로).

### 1.1 12-05 사용자 결정 (AskUserQuestion)

| # | 결정 | 버린 안 |
|---|---|---|
| 1 | H1~H5 **전부 필수, PR 하나** | 필수 H1·H2 / 나중 H3·H4·H5로 두 PR |
| 2 | 역량 지도는 **세분류 능력단위 전부 + 직무별 "함께 쓰는 능력단위"(다른 세분류에서 최대 3개)**. 카드 없는 역은 회색 "카드 준비 중" | 세분류만(SW아키텍처·UI/UX 지도가 전부 빈 역), 카드 있는 4종만 고르기 |
| 3 | H3은 **규칙 기반 강조, LLM 없음**: 분석 개념 → 카드 → NCS 연결로 내 직무에 걸린 개념·파일을 표시 | 분석 × 직무마다 LLM "직무 관점 단락" 생성 |
| 4 | H5는 **고용24 공채속보 API(개인 키, 자동승인) + 고용24 검색 링크**. 공고는 DB에 저장하지 않고 메모리에만 짧게 캐시한다. 키가 없거나 호출이 실패하면 검색 링크만 보인다 (1.4절) | 검색 링크만, 공채속보 + 잡알리오 공공기관(NCS 대분류) 둘 다, 사람인 API |

### 1.2 왜 "함께 쓰는 능력단위"가 필요한가 (12-05 확인)

시드 카드 연결(`R__seed_ncs_units.sql`)을 세분류별로 세면 응용SW 27개 중 17개, DB 13개 중 8개, 보안 9개 중 4개, IT테스트 17개 중 6개에 카드가 있고 **SW아키텍처(13)·UI/UX(12)는 0개**다. 프론트엔드를 바라는 사람이 UI/UX를 고르면 실제로 공부할 카드는 응용SW의 "화면 구현"(60장)에 있다. 그래서 직무마다 다른 세분류의 능력단위를 최대 3개 "환승역"으로 붙인다. 매핑은 `backend/src/main/resources/ncs/job-roles.json` 한 파일이고 PR에서 사람이 검토한다.

### 1.3 용어

- **직무** `JobRole`: NCS 세분류 6종에 붙인 코드. `APP_SW`(응용SW엔지니어링), `DB`(DB엔지니어링), `SECURITY`(보안엔지니어링), `UI_UX`(UI/UX엔지니어링), `ARCHITECTURE`(SW아키텍처), `TEST`(IT테스트). 순서도 이 순서다(고정 순서).
- **직무 능력단위** M(J): 직무 J의 세분류 능력단위 전부(**본선**) + `job-roles.json`의 `related`(**환승역**, 0~3개).
- **연결 카드·학습함·읽음·오답 노트 문항 수·진척**: K-2b 2절 정의 그대로 (PUBLISHED 카드만, L-1c `conceptStates`).
- **역 상태** `status`: `NO_CARDS`(연결 카드 0) / `DONE`(진척 100) / `IN_PROGRESS`(만났고 100 미만) / `NOT_STARTED`(카드는 있지만 만나지 않음).

`job-roles.json` 초안 (환승역은 카드가 있는 능력단위에서 고름):

| 직무 | 세분류 | 환승역 `related` | 채용 검색어 (`jobSearch`) |
|---|---|---|---|
| APP_SW | 응용SW엔지니어링 | SQL활용 `2001020413_19v4`, SW개발 보안 구축 `2001020611_25v6`, 단위테스트 실행 `2001040315_21v5` | 백엔드 개발자 |
| DB | DB엔지니어링 | 데이터 입출력 구현 `2001020205_23v6`, 서버프로그램 구현 `2001020211_23v6`, DB보안 구축 `2001020612_25v6` | 데이터베이스 엔지니어 |
| SECURITY | 보안엔지니어링 | 서버프로그램 구현 `2001020211_23v6`, 인터페이스 구현 `2001020212_23v6`, 응용SW 기초 기술 활용 `2001020232_23v5` | 정보보안 |
| UI_UX | UI/UX엔지니어링 | 화면 구현 `2001020225_23v6`, 인터페이스 구현 `2001020212_23v6`, 프로그래밍 언어 응용 `2001020230_23v5` | 프론트엔드 개발자 |
| ARCHITECTURE | SW아키텍처 | 서버프로그램 구현 `2001020211_23v6`, 인터페이스 구현 `2001020212_23v6`, 애플리케이션 배포 `2001020214_23v6` | 소프트웨어 아키텍트 |
| TEST | IT테스트 | 애플리케이션 테스트 수행 `2001020227_23v6`, 서버프로그램 구현 `2001020211_23v6`, 프로그래밍 언어 활용 `2001020231_23v5` | QA 테스트 엔지니어 |

### 1.4 H5 채용공고 API 조사 (12-05)

기획서 7.8절 결정 11은 "고용24 Open API를 신청하고, 12/09까지 안 되면 검색 링크"였다. 조사 결과:

| 후보 | 키 | 범위·필터 | 판단 |
|---|---|---|---|
| 고용24 일반 채용정보목록·상세 (210L01) | 개인 회원 **불가** (2025-02-10 고용24 공지 「워크넷 OPEN-API 개인회원 개방 안내」: 개인 개방 대상에서 "채용정보목록, 채용정보상세 API는 이용 불가") | 민간 전체 | 못 씀 |
| **고용24 공채속보 (210L21)** | 개인 회원 **자동승인, 즉시** (같은 공지) | 대기업·공기업·공공기관·중견·외국계 공채. 직종코드 `jobsCd`(고용직업분류, NCS와 직접 대응 안 함)·경력·학력·고용형태 필터. 제목·회사·기간·채용사이트 URL | **채택** |
| 잡알리오 공공기관 채용정보 (data.go.kr 15125273) | 개발계정 자동승인, 하루 1,000건 | 공공기관만. `ncsCdLst`가 NCS **대분류**(정보통신 R600020)까지만 거르고 진행 중 정보통신 공고 상당수가 통신설비 | 버림 (노이즈, 연동 2개) |
| 사람인 오픈 API | 수동 심사, 기간 비공개. 최근 개인 승인 사례를 못 찾음 | 민간 IT 직무 코드 | 버림 (12/09 보장 없음) |
| 원티드 OpenAPI | 사업자등록번호 필수, 개인·교육 목적 불가 | | 못 씀 |

- 워크넷 채용정보 데이터(data.go.kr 3038225, 고용24 연결)는 공공누리 **제4유형**(출처표시·상업적 이용금지·변경금지)이다. 공채속보의 이용 조건은 구현 때 고용24 서비스 소개 페이지에서 다시 확인하고 `data/datasets.json` DS-11에 적는다. 화면은 받은 값을 고치지 않고 보여 주며(변경금지), 출처와 원문 링크를 붙인다.
- 신청 화면 안내(12-05 사람이 확인): "개인회원으로 채용정보 API 신청시 채용행사, 공채속보, 공채기업정보 API만 이용하실 수 있으며, 채용정보목록, 채용정보상세 API는 이용이 불가능합니다." → 채용정보 API를 신청하면 공채속보를 쓸 수 있다.
- 구현 때 확인(12-06, 공식 명세·실측): 목록 `https://www.work24.go.kr/cm/openApi/call/wk/callOpenApiSvcInfo210L21.do?authKey=&callTp=L&returnType=XML&startPage=1&display=100&jobsCd=`, 응답 `dhsOpenEmpInfoList/dhsOpenEmpInfo`(`empWantedTitle`·`empBusiNm`·`empWantedStdt`·`empWantedEndt`(YYYYMMDD)·`empWantedHomepgDetail`). 오류도 HTTP 200이고 본문이 `<GO24><error>…</error></GO24>`다. 지역·키워드 필터와 마감순 정렬은 없어 서버가 마감 전·마감일 순으로 자른다(#396부터 제목 키워드 공고를 먼저). `jobsCd`는 고용24 직종 중분류 3자리(하위 6자리 직종 포함)로 거른다: 023 컴퓨터시스템, 024 소프트웨어(응용SW·웹·IT QA), 025 네트워크·정보보안, 026 데이터·웹 운영, 056 UX/UI 디자이너. 여러 값 지원이 문서에 없어 코드마다 따로 부른다. 웹 검색 링크의 검색어 파라미터는 `srcKeyword`다(`keyword`는 무시됨).
- 12-22 재확인 (FR-1f AC72): 지금 키는 12-05 개인 회원 신청(채용정보·공통코드)이 자동승인되어 받은 것이고 코드는 바꾸지 않는다. 고용24 OPEN-API 소개 페이지 안내가 바뀌었을 수 있어 키를 새로 받아야 하면 신청 조건을 다시 본다 (자세한 기록은 `docs/산출물/09-데이터셋.md` DS-11).
- 고용24 저작권정책에 "세부화면(서브도메인)으로 링크시키는 것은 사전 허락" 조항이 있다. 검색 결과 링크(AC16)를 그대로 둘지 사람이 정한다 (PR 본문에 적음, 9절).
- 키는 사람이 고용24 개인 회원으로 신청한다 (고객센터 → OPEN-API → 서비스 소개 및 신청 → 오픈 API 신청 → 기관구분 개인, 사용 API 채용정보·공통코드. 12-05 둘 다 자동승인됨). 키는 `~/.vibenote/.env`의 `WORK24_RECRUIT_AUTH_KEY`와 배포 환경변수로만 둔다 (절대 규칙 5, 채팅·커밋에 남기지 않는다). 장기 미사용 키는 회수된다는 공지가 있으므로 12/24까지 쓰는지 확인한다. (12-22 FR-1f AC72 재확인: 고용24 OPEN-API 소개 페이지는 "기업회원 전용·신청 뒤 담당자 심사"로 안내한다. 지금 키는 12-05 자동승인으로 받은 것이라 그대로 쓰고, 새로 받아야 하면 심사 기간을 잡는다. `docs/산출물/09-데이터셋.md` DS-11)

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_...()`

### H1 희망 직무 (BE `user`)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 아무나 | `GET /api/jobs` | 200. 6개 직무를 고정 순서로 `{code, name, subClass, description, unitCount, relatedCount, jobSearch}`로 준다 (`unitCount` = 본선 능력단위 수, DB `ncs_units`의 그 세분류 행 수. `jobSearch`는 H5). 비로그인도 된다 (공개 GET) |
| AC2 | 회원 U(희망 직무 없음) | `PATCH /api/users/me` `{"desiredJob":"DB"}` | 200, 응답 `desiredJob: "DB"`. 이후 `GET /api/users/me`도 `"DB"`. 다른 필드는 바뀌지 않는다. `{"desiredJob":""}`면 지운다(`null`). 생략·`null`이면 그대로다 (F-03 규칙과 같음) |
| AC3 | 잘못된 값 | `PATCH /api/users/me` `{"desiredJob":"FRONTEND"}` | 400 `COMMON_400`, `details.desiredJob` = "희망 직무는 APP_SW·DB·SECURITY·UI_UX·ARCHITECTURE·TEST 중 하나예요." 아무것도 바뀌지 않는다 |
| AC4 | U가 희망 직무를 정했을 때 | 공개 프로필 `GET /api/users/{id}` | `desiredJob`을 주지 않는다 (본인 `GET /api/users/me`와 팀 화면(AC15)에만 보인다) |

### H2 역량 지도 (BE `learning`)

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | 직무 DB의 본선 능력단위 13개 중 SQL활용(연결 카드 4장, U가 2장 학습함·1장 읽음·1장 퀴즈 필요이고 그 카드 문항 2개가 오답 노트), 데이터베이스 구현(연결 카드 2장, 둘 다 학습함), 데이터 전환(연결 카드 0장), 데이터 표준화(연결 카드 1장, 만나지 않음)가 있고 U의 희망 직무가 DB일 때 | `GET /api/users/me/job-map` | 200. `job`은 `{code:"DB", name, subClass}`. `stations`에 **본선 13개 + 환승역 3개가 모두** 있다 (만나지 않은 역도 있다. K-2b `ncs-progress`와 다른 점). SQL활용 = `{conceptCount:4, learnedCount:2, readCount:1, wrongNoteCount:2, progress:50, status:"IN_PROGRESS", related:false}`, 데이터베이스 구현 = `{…progress:100, status:"DONE"}`, 데이터 전환 = `{conceptCount:0, progress:0, status:"NO_CARDS"}`, 데이터 표준화 = `{conceptCount:1, learnedCount:0, readCount:0, status:"NOT_STARTED"}`. 환승역은 `related:true` |
| AC6 | AC5에서 | 순서·요약 | `stations` 순서는 NCS `level` 오름차순, 같으면 본선 먼저, 같으면 `code` 오름차순이다 (입문에서 심화로 가는 선로). `summary = {stationCount:16, withCards, done, inProgress, notStarted, noCards}`. `next`는 순서대로 첫 `IN_PROGRESS` 역, 없으면 첫 `NOT_STARTED` 역의 code이고 둘 다 없으면 `null`이다 |
| AC7 | 희망 직무와 다른 직무를 보고 싶을 때 | `GET /api/users/me/job-map?job=UI_UX` | 그 직무 지도를 준다 (희망 직무는 바뀌지 않는다). 희망 직무가 없고 `job`도 없으면 200 `{job:null, stations:[], summary:null, next:null}`. `job`이 6종 밖이면 400 `COMMON_400`(`details.job`). 비로그인 401 `AUTH_401`. 다른 회원의 학습 기록은 섞이지 않는다 |
| AC8 | 한 카드가 본선 역과 환승역에 함께 연결될 때 | 같은 요청 | 각 역에서 따로 센다 (K-2b AC1과 같다). DRAFT·HIDDEN 카드는 어느 수에도 들지 않는다 |

### H3 직무별 강조 (BE `analysis`)

| ID | Given | When | Then |
|---|---|---|---|
| AC9 | DONE 분석 A의 개념이 c1(파일 f1, 카드가 SQL활용에 연결), c2(f1, 화면 구현), c3(f2, 연결 없음), c4(f3, 데이터 입출력 구현)이고 보는 사람 U의 희망 직무가 DB일 때 | `GET /api/analyses/{A}/job-focus` | 200 `{job:{code:"DB",…}, concepts:[c1, c4], files:[{fileId:f1, path, conceptCount:1}, {fileId:f3, …, conceptCount:1}], units:[{code, name, conceptCount}]}`. 개념마다 `{conceptId, name, fileId, filePath, lineHint, units:[{code,name}]}`이고 `units`는 그 개념 카드가 연결된 **M(DB) 안의** 능력단위만이다. c2(화면 구현은 M(DB) 밖)·c3은 빠진다. LLM을 부르지 않는다 |
| AC10 | AC9에서 | 범위·순서 | 개념·파일 범위는 `GET /api/analyses/{id}/concepts` 응답 범위와 같다 (PUBLISHED 카드만, 남의 분석이면 WP-1 선정 파일만, 검수 전 AI 초안은 넣지 않는다). `concepts`는 파일 경로 → 개념 이름 순, `files`는 `conceptCount` 내림차순 → 경로 순, `units`는 `conceptCount` 내림차순 → code 순 |
| AC11 | 직무 지정·경계 | `?job=SECURITY`, 비로그인, 희망 직무 없음 | `job` 파라미터가 있으면 그 직무로 본다 (비로그인도 공개 분석이면 된다). 파라미터가 없고 비로그인이거나 희망 직무가 없으면 200 `{job:null, concepts:[], files:[], units:[]}`. `job`이 6종 밖이면 400 `COMMON_400`(`details.job`). 볼 수 없는 분석은 404 `ANALYSIS_404` (concepts API와 같은 규칙, 비밀 링크 헤더 포함) |

### H4 직무 추천·팀 파트 연결 (BE `learning`·`team`)

| ID | Given | When | Then |
|---|---|---|---|
| AC12 | U가 M(DB) 연결 카드 중 3장 학습함·1장 읽음, M(APP_SW) 연결 카드 중 1장 학습함이고, U의 DONE 분석(삭제 안 됨) 개념 중 M(APP_SW)에 걸린 개념이 4개, M(DB)에 걸린 개념이 1개일 때 | `GET /api/users/me/job-recommendations` | 200. 6개 직무를 모두 준다. 직무마다 `{code, name, score, learnedCount, readCount, codeConceptCount, recommended}`. `learnedCount`·`readCount` = M(J)에 연결된 **서로 다른** 카드 수(한 카드가 M(J)의 여러 역에 걸려도 한 번), `codeConceptCount` = 내 DONE 분석들에서 M(J)에 걸린 서로 다른 개념 수. `score = learnedCount×2 + readCount + codeConceptCount` → DB = 3×2+1+1 = 8, APP_SW = 1×2+0+4 = 6 |
| AC13 | AC12에서 | 순서·추천 | `score` 내림차순, 같으면 고정 순서다. `recommended`는 score가 가장 높고 0보다 큰 직무 하나만 `true`다 (모두 0이면 아무것도 `true`가 아니다). 비로그인 401 `AUTH_401` |
| AC14 | 팀 프로젝트 P에 멤버 U(희망 DB, 공개 DETAIL), V(희망 DB, SUMMARY), W(희망 UI_UX, HIDDEN), X(희망 없음, DETAIL)가 있을 때 | 멤버가 `GET /api/teams/{T}/projects/{P}` | 응답에 `jobs`가 추가된다. 6개 직무마다 `{code, name, memberCount, conceptCount}`. `memberCount` = 희망 직무가 그 직무인 멤버 수, **HIDDEN은 빼고** SUMMARY는 넣는다 (WP-1 합계 규칙) → DB 2, UI_UX 0. `conceptCount` = 팀 합계 범위의 기준 분석들(K-2b AC3 `ncsUnits`와 같은 멤버·분석 범위, HIDDEN 제외)에서 M(J)에 걸린 서로 다른 개념 수. 정렬은 `conceptCount` 내림차순, 같으면 고정 순서 |
| AC15 | AC14에서 | 멤버 행 | `members[].desiredJob`이 추가된다. 본인 행과 DETAIL 행만 값이 있고(U → "DB", X → null), 남의 SUMMARY·HIDDEN 행은 `null`이다 (WP-1 AC13 개인 값 규칙). 기존 필드(`modules`·`members`·`me`·`ncsUnits`)는 바뀌지 않는다 |

### H5 공공 채용공고 (BE `job`, 1.4절)

| ID | Given | When | Then |
|---|---|---|---|
| AC16 | 아무나 | `GET /api/jobs` | 직무마다 `jobSearch = {provider:"고용24", url}`. `url`은 `https://www.work24.go.kr`의 채용정보 검색 화면에 그 직무 `채용 검색어`(1.3절 표)를 URL 인코딩해 넣은 주소다 (형식은 구현 때 고용24 화면에서 확인해 `job-roles.json`의 템플릿 한 줄로 둔다). 공고 데이터를 받거나 저장하지 않는다 |
| AC17 | `WORK24_RECRUIT_AUTH_KEY`가 있고 고용24 공채속보가 직무 DB의 직종코드(`job-roles.json` `work24JobsCd`, 구현 때 공통코드 API로 정한 1~3개)로 공고 8건을 돌려줄 때 | 회원이 `GET /api/jobs/DB/postings` | 200 `{available:true, source:"고용24 공채속보", fetchedAt, searchUrl, items:[…5건]}`. 항목은 `{title, company, startDate, endDate, url}`이고 **받은 값을 고치지 않는다** (앞뒤 공백만 뺀다). 최대 5건, 마감이 지난 공고는 뺀다. 순서는 제목에 직무 키워드(`job-roles.json` `titleKeywords`, 대소문자 무시)가 있는 공고를 먼저, 그 안에서 마감일 빠른 순이다 (12-12 #396: 중분류가 넓어 UI_UX에 HR·영업 공고가 섞였다. 값은 고치지 않고 순서만) `url`이 `http(s)://`가 아니면 그 항목의 `url`은 `null`이다. DB에 저장하지 않는다 |
| AC18 | AC17 직후 | 같은 직무를 다시 요청 | 1시간 안에는 고용24를 다시 부르지 않고 같은 결과를 준다 (직무별 메모리 캐시, `fetchedAt` 같음). 다른 직무는 따로 부른다 |
| AC19 | 키가 비어 있거나, 고용24가 3초 안에 답하지 않거나, 오류(인증 실패·HTTP 5xx·형식 오류)를 돌려줄 때 | 같은 요청 | 200 `{available:false, items:[], searchUrl}` (에러로 바꾸지 않는다). 실패는 WARN 로그 한 줄로 남기되 **로그·응답 어디에도 키 값이 없다** (테스트로 확인). 실패 결과는 5분만 캐시한다. `code`가 6종 밖이면 400 `COMMON_400`(`details.code`), 비로그인 401 `AUTH_401` |

### demo 시드

| ID | Given | When | Then |
|---|---|---|---|
| AC20 | demo 프로필 | 기동 | `R__seed_demo_data.sql`의 시연 팀 회원들에 희망 직무가 들어가 있어(최소 두 직무, 한 명은 비움) 장면 6 팀 화면에서 직무 분포가 비지 않는다 |

### FE

| ID | Given | When | Then |
|---|---|---|---|
| AC21 | SC-19 내 정보 수정 | "희망 직무" 고르기 | 6개 직무 + "정하지 않음"을 라디오 행 목록으로 고르고 저장하면 `PATCH /api/users/me`로 보낸다. 행마다 이름·세분류·한 줄 설명. 실패하면 서버 `message`를 보여 준다. 다른 필드의 저장 동작은 바뀌지 않는다 |
| AC22 | SC-04 대시보드, 희망 직무가 있을 때 | "직무 역량 지도" 절 | 역을 선로(가로, 좁은 화면은 세로) 위의 점으로 그린다. `DONE` 채운 점, `IN_PROGRESS` 반쯤 채운 점, `NOT_STARTED` 빈 점, `NO_CARDS` 회색 점선 점. 환승역은 다른 모양(두 겹 테두리)이다. 역을 누르면 팝오버에 이름·세분류·"{learned}/{conceptCount}장 학습"·오답 배지와 "카드 보기"(→ `/concepts?ncsUnit=`)·"복습 계획에 담기"(K-2b `POST /api/review-plans/ncs-units/{code}`, 결과 문구는 K-2b AC12와 같다)가 있다. `NO_CARDS` 역은 "카드 준비 중"만 보인다. 위에 요약 한 줄("16역 중 2역 완료 · 다음 역: SQL활용")과 "다른 직무 보기"(6개 선택, `?job=`)가 있다. 색만으로 상태를 알리지 않는다 (점 모양 + 글자) |
| AC23 | SC-04, 희망 직무가 없을 때 | 같은 절 | 지도 대신 "희망 직무를 정하면 그 직무의 능력단위 지도를 보여 드려요"와 `job-recommendations` 상위 3개(추천 배지·"학습 {n}장·내 코드 개념 {m}개")를 보여 주고, 하나를 누르면 그 직무로 저장한 뒤 지도를 그린다. 모두 score 0이면 6개 목록만 보인다 |
| AC24 | SC-07 분석 워크스페이스, `job-focus`의 `job`이 있을 때 | 개요·개념·파일 탭 | 개요 탭 위에 "내 직무(DB엔지니어링)와 이어지는 곳: 파일 {n}개 · 개념 {m}개"와 상위 파일 3개 링크(→ 파일 탭 그 파일). 개념 탭·파일 탭의 해당 행에 "내 직무" 배지(■ 표시 + 글자). `job`이 null이면 아무것도 그리지 않는다. 비회원·희망 직무 없음이면 개요의 그 자리에 "직무로 보기" 선택(6개, `?job=`)만 있다. job-focus 요청이 실패해도 다른 탭은 그대로 쓴다 |
| AC25 | SC-29 팀 프로젝트 | "직무 분포" 절 | `jobs`를 행 목록으로: 직무 이름, "희망 {memberCount}명", "코드 개념 {conceptCount}개" 막대. `conceptCount > 0`이고 `memberCount = 0`인 직무에 "희망자 없음" 칩. 멤버 행에 희망 직무 배지(값이 있을 때만). `conceptCount`가 모두 0이면 절을 그리지 않는다 |
| AC26 | SC-04 직무 역량 지도 | 채용공고 링크 | 절 아래 "채용공고" 펼침에서 `GET /api/jobs/{code}/postings`를 부른다(펼칠 때 한 번). `available`이고 항목이 있으면 행마다 제목·회사·"~{endDate} 마감"과 원문 링크(새 탭, `rel="noopener noreferrer"`, `url`이 null이면 링크 없음). 아래에 "출처: 고용24 공채속보 (한국고용정보원)"와 조회 시각. `available:false`거나 항목이 0건이면 "지금 보여 줄 공채가 없어요"와 함께 검색 링크만. 검색 링크 "{직무} 채용공고 더 보기 (고용24)"는 언제나 있다 |

## 3. API 계약

> Swagger Tag: `GET /api/jobs`·`/users/me/*`는 `회원`, `job-focus`는 `분석`, 팀 프로젝트는 `팀` (`docs/conventions.md` 8절).

### `GET /api/jobs` (새, 공개 GET)

```json
[
  {
    "code": "DB",
    "name": "DB 엔지니어",
    "subClass": "DB엔지니어링",
    "description": "데이터 모델을 설계하고 SQL로 데이터를 다루며 성능과 품질을 관리해요.",
    "unitCount": 13,
    "relatedCount": 3,
    "jobSearch": { "provider": "고용24", "url": "https://www.work24.go.kr/...%EB%8D%B0%EC%9D%B4%ED%84%B0%EB%B2%A0%EC%9D%B4%EC%8A%A4" }
  }
]
```

### `GET /api/jobs/{code}/postings` (새, 회원, H5)

```json
{
  "available": true,
  "source": "고용24 공채속보",
  "fetchedAt": "2026-12-06T10:00:00+09:00",
  "searchUrl": "https://www.work24.go.kr/...",
  "items": [
    { "title": "2026년 하반기 신입사원 공개채용 (IT)", "company": "○○공사", "startDate": "2026-12-01", "endDate": "2026-12-15", "url": "https://recruit.example.or.kr/notice/123" }
  ]
}
```

- 실패·키 없음: `{"available": false, "source": "고용24 공채속보", "fetchedAt": "…", "searchUrl": "…", "items": []}` (200)

### `PATCH /api/users/me` (바뀜: 필드 추가)

- 요청에 `desiredJob` (선택, `""`이면 지움). 응답 `MyProfileResponse`에 `desiredJob` (nullable).

```json
{ "desiredJob": "DB" }
```

### `GET /api/users/me/job-map?job=DB` (새, 회원)

```json
{
  "job": { "code": "DB", "name": "DB 엔지니어", "subClass": "DB엔지니어링" },
  "summary": { "stationCount": 16, "withCards": 11, "done": 1, "inProgress": 1, "notStarted": 9, "noCards": 5 },
  "next": "2001020413_19v4",
  "stations": [
    { "code": "2001020415_19v1", "name": "SQL작성", "subClass": "DB엔지니어링", "level": 2, "related": false,
      "conceptCount": 1, "learnedCount": 0, "readCount": 0, "wrongNoteCount": 0, "progress": 0, "status": "NOT_STARTED" },
    { "code": "2001020413_19v4", "name": "SQL활용", "subClass": "DB엔지니어링", "level": 3, "related": false,
      "conceptCount": 4, "learnedCount": 2, "readCount": 1, "wrongNoteCount": 2, "progress": 50, "status": "IN_PROGRESS" }
  ]
}
```

### `GET /api/users/me/job-recommendations` (새, 회원)

```json
[
  { "code": "DB", "name": "DB 엔지니어", "score": 8, "learnedCount": 3, "readCount": 1, "codeConceptCount": 1, "recommended": true },
  { "code": "APP_SW", "name": "응용SW 개발자", "score": 6, "learnedCount": 1, "readCount": 0, "codeConceptCount": 4, "recommended": false }
]
```

### `GET /api/analyses/{id}/job-focus?job=DB` (새, 공개 GET, `X-Share-Token` 헤더)

```json
{
  "job": { "code": "DB", "name": "DB 엔지니어", "subClass": "DB엔지니어링" },
  "units": [ { "code": "2001020413_19v4", "name": "SQL활용", "conceptCount": 1 } ],
  "files": [ { "fileId": 41, "path": "src/main/resources/mapper/UserMapper.xml", "conceptCount": 1 } ],
  "concepts": [
    { "conceptId": 7, "name": "MyBatis 동적 SQL", "fileId": 41, "filePath": "src/main/resources/mapper/UserMapper.xml",
      "lineHint": "L12-L30", "units": [ { "code": "2001020413_19v4", "name": "SQL활용" } ] }
  ]
}
```

### `GET /api/teams/{id}/projects/{projectId}` (바뀜: 필드 추가)

- 최상위 `jobs: [{code, name, memberCount, conceptCount}]`, `members[].desiredJob` (nullable).

### 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | `desiredJob`·`job`·`code`가 6종 밖 (`details.desiredJob`·`details.job`·`details.code`) |
| 401 | AUTH_401 | 회원 API 비로그인·탈퇴 |
| 404 | ANALYSIS_404 | job-focus에서 볼 수 없는 분석 |

새 ErrorCode 없음.

## 4. DB 변경

- Flyway `V{n}__desired_job.sql` (번호는 구현 때 `node scripts/next-migration.mjs`, 지금 V39)

```sql
ALTER TABLE users
    ADD COLUMN desired_job VARCHAR(20) NULL COMMENT '희망 직무 JobRole 코드 (WP-8 H1, NCS 세분류)';
```

- 직무 ↔ 세분류·환승역 매핑은 테이블이 아니라 `backend/src/main/resources/ncs/job-roles.json` (코드와 함께 배포, 기동 때 읽어 검증: 6개 코드, 세분류가 `ncs_units`에 있음, `related`는 3개 이하이고 다른 세분류이며 `ncs_units`에 있음. 어긋나면 기동 실패 테스트).
- 읽기 테이블: `ncs_units`, `concept_ncs_units`, `concepts`, `analysis_concepts`, `analyses`, L-1c 학습 기록 테이블, `team_*`.
- ERD 산출물(03)에 `users.desired_job` 한 줄.
- 설정: `app.work24.recruit-auth-key` ← 환경변수 `WORK24_RECRUIT_AUTH_KEY`(채용정보 API 키, 빈 값이면 공채속보를 부르지 않음). 고용24는 API마다 키가 따로 나온다: 공통코드 키 `WORK24_CODE_AUTH_KEY`는 구현 때 직종코드를 한 번 확인하는 데만 쓰고 앱은 읽지 않는다, `app.work24.timeout`(3초), 캐시 성공 1시간·실패 5분. `.env.example`·배포 `.env` 예시(WP-2)·`docs/환경설정.md`에 한 줄. 공고는 DB에 저장하지 않는다.
- 데이터 등록: `data/datasets.json` **DS-11** 고용24 공채속보 (`split: "runtime"`, DS-07처럼 실행 중 조회·저장 없음, 제공 한국고용정보원, 이용 조건·출처 표시), `docs/산출물/09-데이터셋.md`, 산출물 08(외부 API) 한 줄. 구현 첫 커밋에서 등록한다 (7.8절 11 "쓰기 전에 등록")

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면 | SC-19 `MySettingsView.vue`(공통 파일, 희망 직무 절), SC-04 `DashboardView.vue`(직무 역량 지도 절, 기존 `NcsProgressPanel` 아래), SC-07 분석 개요·개념·파일 탭, SC-29 팀 프로젝트 |
| 컴포넌트 | `components/job/JobPicker.vue`(라디오 행 목록, 설정·대시보드 공용), `components/job/JobMapPanel.vue`(노선도·역 팝오버·요약·다른 직무), `components/job/JobFocusNote.vue`(개요 위 한 줄 + 상위 파일), `components/job/JobBadge.vue`, `components/team/TeamJobDistribution.vue` |
| API 함수 | `src/api/jobs.js`: `fetchJobs()`, `fetchJobMap(job)`, `fetchJobRecommendations()`, `fetchJobFocus(analysisId, job)`, `fetchJobPostings(code)`. `users.js` `updateMe`는 필드만 늘어난다 |
| 공통 부품 | WP-12a 부품(행 목록·팝오버·사실 한 줄·■□ 표시)과 v2 토큰을 쓴다 (`frontend/CLAUDE.md` v2 줄·금지 목록) |
| 상태별 UI | 로딩 / 빈 상태(AC23) / 실패("다시 시도", 다른 절과 따로) / 조회는 `useLatestRequest` |
| CODEOWNERS | `components/job/`를 A로 한 줄 추가 |

## 6. LLM

없음 (H3은 규칙 기반, 1.1절 결정 3). 확장계획 1.10·R14의 "새 LLM 기능" 목록에서 H3을 뺀다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC16 | `JobControllerTest#AC1_…`·`AC16_…`, `JobRolesTest`(json 검증·기동 실패) | MockMvc 통합 + 단위 |
| AC2~AC4 | `user/DesiredJobApiTest#AC2_…~AC4_…` | MockMvc 통합 |
| AC5~AC8 | `JobMapApiTest#AC5_…~AC8_…` | MockMvc 통합 (Testcontainers) |
| AC9~AC11 | `AnalysisJobFocusApiTest#AC9_…~AC11_…` | MockMvc 통합 |
| AC12·AC13 | `JobRecommendationApiTest#AC12_…`·`AC13_…` | MockMvc 통합 |
| AC14·AC15 | `team/TeamProjectJobsApiTest#AC14_…`·`AC15_…` | MockMvc 통합 |
| AC17~AC19 | `JobPostingApiTest#AC19_…`(키 없음·400·401), `JobPostingServiceTest#AC17_…~AC19_…`·`#이슈396_…`(선택·키워드 우선 순서·캐시·자정 만료·동시 요청·직무 단위 시간 상한·로그에 키 없음, 가짜 클라이언트), `work24/Work24ClientTest`(`MockRestServiceServer`로 XML 파싱·요청 주소·오류 본문·5xx·시간초과·DOCTYPE 거부·키 미노출). 실제 고용24 호출 테스트는 두지 않는다 | MockMvc 통합 + 단위 |
| AC20 | `DemoDataTest#WP8_AC20_…` (기존 demo 시드 테스트에 추가) | 통합 |
| AC21~AC26 | `JobPicker.spec.js`, `JobMapPanel.spec.js`, `JobFocusNote.spec.js`, `TeamJobDistribution.spec.js`, 각 View spec | Vitest |
| 화면 | ui-verifier: `/dashboard`, `/me/settings`, `/analyses/{id}`, 팀 프로젝트 (데스크톱·375px) | Playwright |

## 8. 범위 밖

- 직무를 여러 개 고르기, 직무별 학습 목표·일정 (희망 직무는 하나)
- LLM으로 직무 관점 설명 만들기 (1.1절 결정 3. 필요하면 EV-3 뒤 T2)
- 공개 프로필·피드에 희망 직무 보이기
- 가입 화면(SC-03, B 파일)에서 희망 직무 고르기 (가입 뒤 대시보드 빈 상태 AC23이 이끈다)
- 채용공고 저장·알림·지원 관리, 고용24 일반 채용정보목록(개인 키 불가)·사람인·잡알리오 연동, 고용24 직무정보 API
- 실제 고용24 호출 자동 테스트 (키가 필요하다. 사람이 키를 넣고 로컬에서 한 번 눈으로 확인)
- WP-9 L6 자소서 직무 대조 (H1 값을 WP-9가 쓴다)
- WP-10 팀원 현황 화면 개편 (12-07 WP-10 spec 결정: AC25 직무 분포 절은 옮기지 않고 SC-29에 그대로 둔다)

## 9. 결정 필요

- ~~(12-06 구현 중 발견) 고용24 저작권정책의 세부화면 링크 사전 허락 조항: 검색 결과 딥링크(AC16·AC26)를 유지할지, 고용24 첫 화면 링크로 바꿀지~~ → **12-06 결정(사용자, 권장안): 검색 결과 링크 유지**. 공고 본문을 가져다 보이는 게 아니라 고용24 검색 화면으로 보내는 링크이고 출처를 함께 보인다. 문제가 되면 `ncs/job-roles.json`의 `searchUrlTemplate` 한 줄을 첫 화면 주소로 바꾼다
- ~~(12-06 FE) AC23 빈 상태에 "내 정보에서 고르기"(`/me/settings`) 링크를 덧붙였다 (추천 3개 밖 직무를 고르는 길)~~ → **12-06 결정(사용자, 권장안): 유지**. 추천 3개 밖 직무를 고르는 길이 이것뿐이다

## 10. 구현 체크리스트

- [x] 브랜치 `feature/WP-8-job`
- [x] `data/datasets.json` DS-11 등록 (구현 첫 커밋)
- [x] Flyway `V39__desired_job.sql`, `job-roles.json`
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] BE 구현 (green)
- [x] FE 구현 (green)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과
- [x] ui-verifier 통과 (데스크톱·모바일)
- [x] reviewer 지적 사항 반영
- [x] 산출물 반영 (화면 설계서 SC-04·07·19·29, ERD `users.desired_job`, 요구사항 정의서, 09 데이터셋(H5))
- [x] 사람이 `WORK24_RECRUIT_AUTH_KEY`를 넣고 로컬에서 공채속보 표시 확인 (키는 채팅·커밋에 남기지 않음) — 12-06 DB·UI_UX·SECURITY 모두 available, 5건씩
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 후)
