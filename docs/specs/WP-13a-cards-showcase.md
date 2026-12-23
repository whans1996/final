# WP-13a 카드 학습·공개 분석 (상태 배지·확인 문항·내 메모·쇼케이스)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #400) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-13a (WP-13을 둘로 나눈 앞쪽. 뒤쪽 WP-13b 소셜·설정은 따로 `/spec WP-13b`) |
| 우선순위 | T1 (트랙 B, 12-04 확장 계획) |
| 영역 오너 | B 김준섭 |
| 관련 필수 요구사항 | 명세서 "바탕 데이터"(카드 → 파생 학습 기록), ⑬ 화면 품질 |
| 의존 spec | L-1c (학습함 정의 `LearningMapper` `conceptStates`, DONE), F-09·F-10·F-12 (카드 목록·상세·찜), F-15 (복습 계획 직접 추가), WP-1 (공개 분석 읽기 규칙 B9·`viewable`, DONE), WP-12a·WP-12b (행 목록·탭·확인창·메뉴 3묶음, DONE) |
| 관련 이슈 | #369 (WP-13 묶음 이슈. 이 PR은 `Refs #369`, 닫기는 WP-13b PR) |
| 승인 | 김준섭 2026-12-06 |

## 1. 목적

카드 목록은 지금 모든 카드가 똑같이 보여서 "내가 어디까지 알고 무엇을 다시 봐야 하는지"를 알 수 없고, 카드를 읽은 뒤 이해했는지 스스로 확인할 수단도, 내 말로 적어 둘 곳도 없다. 공개로 바꾼 분석은 링크를 아는 사람만 볼 수 있어 보여 줄 곳이 없다. 이 spec은 **G4 카드 학습 상태 배지·필터**, **G6 카드 확인 문항**, **I8 내 메모·내 카드**, **U8 프로필 "공개 분석" 절·링크 복사**, **P14 공개 분석 쇼케이스**를 PR 하나로 끝낸다.
근거: `docs/점검/2026-12-04-확장계획.md` 2부 "추가·수정 전체 목록"(G4·G6·I8)·"사용자 관점"(U8)·"유사 플랫폼"(P14 노마드코더 졸업작품 쇼케이스)·"UI 개편" 화면별 계획 7(개념 목록 = 행 목록 + 상태 배지), 기획서 7.8절 1·36·38, 로드맵 WP-13a 행, 이슈 #369.

**나누기** (12-06 사용자 선택, 기획서 7.8절 38): WP-13 항목 9개와 A2를 PR 하나(1~3일)에 담기 어렵다. 카드·공개 분석(이 spec, 12/07~12/08)과 소셜·설정(WP-13b: J1 코드 블록·J3 알림 목록·설정 + #394 WP-3 설정 화면·J4·J7·A2 일부, 12/09~12/11)으로 나눈다. **A2는 관리자 글·댓글 삭제와 신고 대기열만 WP-13b 나중으로 넣고, 회원 정지와 J5 관리자 지표·행위 기록은 뺀다** (초대제·운영 안 함, 7.8절 33~35).

**필수/나중** (기획서 7.8절 1. 필수 = 시연 6장면에 나오는 것·O-1a에 필요한 것): G4 상태 배지(시연 장면 4 "개념 카드" 화면에 보임)는 **필수**, 나머지(G6·I8·U8·P14)는 **나중**이고 12/14에 남으면 T2로 간다. 각 AC 끝에 표시한다.

**정한 것** (12-06 사용자 선택, 모두 추천안):
- G6 문항은 **카드 요약으로 자동으로 만드는 4지선다**다. "다음 중 ○○을 설명한 것은?"에 그 카드 요약과 같은 분류의 다른 카드 요약 3개를 보기로 낸다. 문항을 따로 쓰지 않고(시드 카드 200장·A 영역 파일을 건드리지 않음), LLM을 부르지 않으며, 푼 결과를 저장하지 않는다.
- I8 "내 카드"는 **새 카드를 만드는 기능이 아니다.** 카드마다 나만 보는 메모와, 찜·메모·학습 기록이 있는 카드를 모아 보는 "내 카드" 탭이다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_회원이면_목록_카드마다_학습_상태를_준다()`

### G4 학습 상태 배지·필터

학습 상태(`learningStatus`)는 회원·카드마다 하나다. **L-1c 학습함 정의(`LearningMapper.xml` `conceptStates` 조각)를 고치지 않고 `<include>`로 그대로 쓰고**, 복습 계획 TODO 행을 더해 아래 우선순위로 정한다 (위가 먼저).

| 값 | 화면 이름 | 조건 |
|---|---|---|
| `WRONG` | 오답 있음 | `conceptStates.wrong_count > 0` (= 오답 노트에 그 카드 문항이 있음) |
| `PLANNED` | 복습 예정 | 복습 계획에 그 카드의 `TODO` 행이 있음 (날짜 무관) |
| `LEARNED` | 학습함 | `conceptStates.learned` |
| `READ` | 읽음 | `conceptStates.read_only` |
| `null` | 처음 (배지 없음) | 위 어느 것도 아님, 또는 비회원 |

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 회원 U가 카드 A(오답 있음), B(복습 TODO만), C(학습함), D(복습 완료·퀴즈 미통과 = 읽음), E(기록 없음)를 가진 상태에서 | `GET /api/concepts`를 부르면 | 각 카드의 `learningStatus`가 `WRONG`·`PLANNED`·`LEARNED`·`READ`·`null`이다. A에 TODO 계획도 있으면 `WRONG`이 이긴다(우선순위). 남의 기록은 섞이지 않는다. 비회원이면 모든 카드가 `null`이다 **[필수]** |
| AC2 | 회원이 | `status=LEARNED`(·`WRONG`·`READ`·`PLANNED`·`NONE`)를 붙여 목록을 부르면 | 그 상태인 카드만, `NONE`이면 상태가 `null`인 카드만 온다. 기존 `keyword`·`category`·`difficulty`·`ncsUnit`·`sort`와 AND로 걸리고 `total`·페이지도 거른 결과 기준이다. 허용 밖 값은 400 `COMMON_400`(`details.status`). 비회원이 `status`를 보내면 무시하고 전체 목록을 준다 **[필수]** |
| AC3 | 회원이 | `GET /api/concepts/{id}`를 부르면 | 응답의 `learningStatus`가 AC1과 같은 규칙의 값이다 (비회원 `null`) **[필수]** |
| AC4 | 회원이 `/concepts`를 열면 | 목록을 보면 | 각 행 이름 옆에 상태 배지(`BaseBadge`, 상태마다 다른 tone. `null`은 배지 없음)가 있고, 필터 바 아래 상태 칩(전체·오답 있음·복습 예정·학습함·읽음·처음)으로 거른다. 조건의 정본은 쿼리 `status`라 새로고침·뒤로 가기에도 남고, 칩을 바꾸면 1페이지로 간다. 거른 결과가 없으면 "이 상태의 카드가 없어요"와 필터 초기화 버튼. 비회원에게는 칩이 없다. 카드 상세 제목 옆에도 같은 배지가 있다 **[필수]** |

### I8 내 메모·내 카드

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | 회원이 공개(`PUBLISHED`) 카드에 | `PUT /api/concepts/{id}/note`로 `{ "content": "..." }`를 보내면 | 없으면 만들고 있으면 바꿔 200 `{ content, updatedAt }`을 받는다. `GET`은 내 메모를 주고 없으면 `{ "content": null, "updatedAt": null }`이다. `DELETE`는 204이고 메모가 없어도 204다 **[나중]** |
| AC6 | | 앞뒤 공백을 뺀 내용이 비었거나 2,000자를 넘으면 / 카드가 없거나 `DRAFT`·`HIDDEN`이면 / 비회원이면 | 400 `COMMON_400`(`details.content`) / 404 `CONCEPT_404` / 401. 메모는 본인만 보며 공개 프로필·카드 상세·리뷰·목록 어디에도 남의 메모가 나오지 않는다 (회원 V가 U의 메모가 있는 카드를 열어도 V의 메모만 보인다) **[나중]** |
| AC7 | 메모가 있는 회원이 | 탈퇴하면 | 그 회원의 메모가 모두 지워진다 (`UserWithdrawalService`가 같은 트랜잭션에서 지움. 리뷰·찜처럼 남기지 않는다: 남에게 보이지 않는 개인 기록이라 남길 이유가 없다) **[나중]** |
| AC8 | 회원이 | 목록에 `scope=MINE`을 붙이면 | 찜했거나, 메모가 있거나, 학습 상태(AC1)가 `null`이 아닌 카드만 온다. `status`와 함께 쓸 수 있다. 회원이면 목록 응답의 카드마다 `wished`·`hasNote`(boolean)가 있고 비회원이면 둘 다 `null`이다. `scope` 허용값은 `ALL`(기본)·`MINE`이고 밖이면 400 `COMMON_400`. 비회원이 `MINE`을 보내면 무시한다 **[나중]** |
| AC9 | 회원이 카드 상세를 열면 | "내 메모" 절에서 | 메모가 없으면 "메모 쓰기" 버튼, 있으면 줄바꿈을 살린 글(`whitespace-pre-wrap`, HTML로 해석하지 않음)과 수정·삭제 버튼이 보인다. 편집 중에는 글자 수(`n / 2000`)가 보이고, 저장하면 보기로 돌아가며, 실패하면 입력을 지우지 않고 오류 문구를 보인다. 삭제는 `ConfirmDialog`(`danger`)로 묻는다. 고친 내용을 저장하지 않고 다른 화면으로 가면 WP-12a 떠나기 경고가 뜬다. 비회원에게는 이 절이 없다 **[나중]** |
| AC10 | 회원이 `/concepts`에서 | "전체 / 내 카드" 탭(`BaseTabs`, 쿼리 `scope`)을 "내 카드"로 바꾸면 | AC8 목록이 보이고 행마다 찜·메모 표시(아이콘 + 화면 낭독기 문구)가 있다. 상태 칩과 검색은 그대로 쓴다. 내 카드가 없으면 "아직 내 카드가 없어요. 카드를 찜하거나 메모를 남기면 여기에 모여요"와 "전체 카드 보기" 버튼. 비회원에게는 탭이 없다 **[나중]** |

### G6 카드 확인 문항

| ID | Given | When | Then |
|---|---|---|---|
| AC11 | 공개 카드 X(분류 `cs`)가 있고 같은 분류에 다른 공개 카드가 3장 이상일 때 | 누구나(비회원 포함) `GET /api/concepts/{id}/check`를 부르면 | 200 `{ conceptId, question, choices }`이고 `question`은 `다음 중 'X 이름'을 설명한 것은?`, `choices`는 X와 같은 분류 공개 카드 3장, 모두 4개의 `{ conceptId, name, text }`(`text` = 그 카드 `summary`)이다. 정답은 `conceptId`가 X인 보기다. 보기 고르기와 순서는 **(카드 id, 오늘 날짜 KST)를 씨앗으로 한 결정적 섞기**라 같은 날 같은 카드는 몇 번을 불러도 같고, 날이 바뀌면 달라질 수 있다 (테스트는 `Clock`을 고정해 확인) **[나중]** |
| AC12 | 보기 `text`에 카드 이름이 들어 있으면 | 응답을 만들 때 | 각 보기 `text`에서 **그 보기 카드의 이름과 묻는 카드 X의 이름**을 `○○`로 가린다. 가릴 말은 이름 전체와, 이름을 공백·`·`·`/`·`(`·`)`·`,`로 나눈 2자 이상 조각이고 영문은 대소문자를 무시한다 (예: `Base64 인코딩` → `Base64`·`인코딩`. "Base64는 바이너리…" → "○○는 바이너리…"). `name`은 가리지 않고 내려 주며 화면이 답하기 전에는 숨긴다 **[나중]** |
| AC13 | 같은 분류의 다른 공개 카드가 3장보다 적으면 / 카드가 없거나 비공개면 | 문항을 부르면 | 모자란 만큼 다른 분류 공개 카드에서 같은 씨앗으로 채우고, 공개 카드가 모두 합쳐 부족하면 있는 만큼만 준다 (보기 1~4개) / 404 `CONCEPT_404`. `DRAFT`·`HIDDEN` 카드는 보기에 나오지 않는다. 이 API는 LLM을 부르지 않고 아무것도 저장하지 않는다 (학습 상태·챌린지·복습 계획·통계가 바뀌지 않는다) **[나중]** |
| AC14 | 카드 상세를 열면 | 본문 뒤 "확인 문항" 절에서 | 보기가 2개 이상일 때만 절이 보인다. 보기를 고르면 정답·오답을 알리고(`aria-live="polite"`), 보기마다 카드 이름과 그 카드로 가는 링크가 드러나며, 정답 보기는 가리지 않은 요약을 보인다. "다시 풀기"로 처음 상태로 돌린다. 회원이 틀리면 "복습에 담기" 버튼이 기존 `POST /api/review-plans`(`{ conceptId }`, 내일)를 부르고, 이미 담긴 카드면 서버 오류 문구를 그대로 보인다. 키보드로 보기를 고를 수 있다(라디오 묶음). 문항을 못 불러오면 절 안에 오류와 다시 시도 버튼만 보이고 상세의 다른 절은 그대로다 **[나중]** |

### U8·P14 공개 분석 쇼케이스

공개 목록에 들어가는 분석 = **미삭제 AND `is_public` AND `status = DONE` AND 주인이 `ACTIVE`** (WP-1 `AnalysisMapper.xml` `viewable`의 공개 갈래와 같은 조건. 비밀 링크로만 볼 수 있는 비공개 분석은 들어가지 않는다).

| ID | Given | When | Then |
|---|---|---|---|
| AC15 | 회원 U의 공개 DONE 분석 2개, 비공개 1개, 공개 FAILED 1개, 삭제한 공개 1개, 탈퇴한 W의 공개 분석 1개가 있을 때 | 누구나 `GET /api/public-analyses`를 부르면 | U의 공개 DONE 2개만 최신순(`created_at` 내림차순, 같으면 `id` 내림차순)으로 페이지 응답(`PageResponse`)에 온다. `userId=U`를 붙이면 U의 것만, 탈퇴했거나 없는 회원이면 빈 페이지다 **[나중]** |
| AC16 | | 목록 항목을 받으면 | `{ id, title, projectName, level, summary, techStack, conceptCount, createdAt, owner: { id, nickname } }`이다. `summary`는 `overview.summary` 앞 140자(넘으면 잘라 `…`), `overview`가 없으면 `null`. `techStack`은 `overview.techStack` 앞 3개(없으면 `[]`). `conceptCount`는 그 분석의 개념 카드 수(`analysis_concepts`). 파일 원문·메모·커밋 SHA·비밀 링크는 담지 않는다 **[나중]** |
| AC17 | | `keyword`(제목·프로젝트 이름 부분 일치)를 붙이면 / `keyword`가 50자를 넘거나 `page`·`size`가 `PageQuery` 범위 밖이면 | 맞는 것만 온다 / 400 `COMMON_400` **[나중]** |
| AC18 | 누구나 프로필 `/users/:id`를 열면 | "공개 분석" 절에서 | 그 회원의 공개 분석 최신 5개가 행 목록(`RowList`)으로 보이고, 행을 누르면 분석 상세로 간다. 행마다 "링크 복사" 버튼이 분석 상세 절대 주소(`{origin}/analyses/{id}`)를 클립보드에 넣고 "링크를 복사했어요"를 알린다. 복사가 막히면 주소를 고를 수 있는 글로 보인다. 5개를 넘으면 "모두 보기"가 `/showcase?userId=:id`로 간다. 없으면 내 프로필은 "공개한 분석이 없어요" + "내 분석에서 공개로 바꿀 수 있어요"(내 분석 링크), 남의 프로필은 "공개한 분석이 없어요"다 **[나중]** |
| AC19 | 누구나(비회원 포함) | 메뉴 '함께' 묶음의 "공개 분석"(`/showcase`)을 열면 | 검색창, 공개 분석 행 목록(제목·요약 두 줄·스택 배지 최대 3개·닉네임(프로필 링크)·수준·개념 수·날짜), 페이지 이동(`PageNav`)이 있다. 조건의 정본은 쿼리(`keyword`·`page`·`userId`)다. `userId`가 있으면 제목이 "○○님의 공개 분석"이고 "전체 공개 분석 보기" 링크가 있다. 로딩·빈 목록("아직 공개된 분석이 없어요")·오류(다시 시도) 모양이 있다 **[나중]** |

### 공통

| ID | Given | When | Then |
|---|---|---|---|
| AC20 | 바뀐 화면(SC-09·SC-10·SC-18·새 SC-36)을 | 375px·1440px, 라이트·다크로 열면 | 가로 스크롤이 없고 배지·칩·탭·버튼이 토큰 색으로 보인다 (ui-verifier). 산출물 06 화면 설계서(SC-09·SC-10·SC-18 절 고침, SC-36 새 절), 01 요구사항 정의서, 03 ERD(`concept_notes`)를 같은 PR에서 고친다 **[나중]** |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. Swagger Tag: 카드 API는 `개념 카드`, 공개 분석 목록은 `분석` (`docs/conventions.md` 8절).

### `GET /api/concepts` (바뀜)

- 권한: 공개 (로그인하면 학습 상태·내 카드 필드를 채운다)
- 새 쿼리: `status` = `LEARNED`·`WRONG`·`READ`·`PLANNED`·`NONE` (선택), `scope` = `ALL`(기본)·`MINE`. 비회원이 보내면 무시
- 응답 `200` (`PageResponse<ConceptSummaryResponse>`, 항목에 필드 3개 추가)

```json
{
  "items": [
    {
      "id": 12, "name": "Base64 인코딩", "category": "cs", "difficulty": "BEGINNER",
      "summary": "Base64는 바이너리 데이터를 …", "wishCount": 3, "avgRating": 4.5,
      "learningStatus": "PLANNED", "wished": true, "hasNote": false
    }
  ],
  "page": 1, "size": 20, "total": 1
}
```

- 에러: 400 `COMMON_400` (`status`·`scope` 허용 밖, 기존 검증 그대로)
- `ConceptSummaryResponse`는 `GET /api/users/{userId}/wishes`도 쓴다. 그 API에서는 세 필드가 `null`이다 (바꾸지 않음)

### `GET /api/concepts/{id}` (바뀜)

- 응답 `ConceptDetailResponse`에 `learningStatus`(nullable, 위 enum) 추가. 나머지 그대로

### `GET·PUT·DELETE /api/concepts/{id}/note` (새)

- 권한: 로그인 필요 (본인 메모만, 경로에 회원 id 없음)
- `PUT` 요청

```json
{ "content": "Base64는 암호화가 아니다. JWT 가운데 부분도 디코딩하면 다 보인다." }
```

- `GET`·`PUT` 응답 `200`

```json
{ "content": "Base64는 암호화가 아니다. JWT 가운데 부분도 디코딩하면 다 보인다.", "updatedAt": "2026-12-07T14:03:00" }
```

- `GET`인데 메모가 없으면 `{ "content": null, "updatedAt": null }`. `DELETE` 응답 `204`

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | `content` 공백·2,000자 초과 (`details.content`) |
| 401 | AUTH_401 | 비회원 (기존 인증 필터) |
| 404 | CONCEPT_404 | 카드가 없거나 `DRAFT`·`HIDDEN` |

### `GET /api/concepts/{id}/check` (새)

- 권한: 공개
- 응답 `200`

```json
{
  "conceptId": 12,
  "question": "다음 중 'Base64 인코딩'을 설명한 것은?",
  "choices": [
    { "conceptId": 31, "name": "해시 함수", "text": "○○는 임의 길이 입력을 고정 길이 값으로 바꾸는 …" },
    { "conceptId": 12, "name": "Base64 인코딩", "text": "○○는 바이너리 데이터를 영문자·숫자·`+`·`/` 64개 문자로 …" },
    { "conceptId": 40, "name": "UTF-8", "text": "○○은 유니코드 문자를 1~4바이트로 …" },
    { "conceptId": 55, "name": "대칭키 암호화", "text": "○○는 같은 키로 암호화와 복호화를 …" }
  ]
}
```

| 상태 | 코드 | 언제 |
|---|---|---|
| 404 | CONCEPT_404 | 카드가 없거나 `DRAFT`·`HIDDEN` |

### `GET /api/public-analyses` (새)

- 권한: 공개. 쿼리 `userId`(선택), `keyword`(선택, 50자 이하), `page`·`size`(`PageQuery`)
- 응답 `200` (`PageResponse<PublicAnalysisItemResponse>`)

```json
{
  "items": [
    {
      "id": 41, "title": "RealWorld 블로그 백엔드", "projectName": "spring-boot-realworld",
      "level": "JUNIOR",
      "summary": "RealWorld 명세를 따르는 블로그 플랫폼 백엔드로, Spring Boot와 MyBatis로 만들었습니다. HTTP 요청은 api 패키지의 @RestController(ArticlesApi·UsersApi 등)가 받아 @Valid로 요청 DTO를…",
      "techStack": ["Spring Boot", "Spring Security", "MyBatis"],
      "conceptCount": 9, "createdAt": "2026-12-05T21:10:00",
      "owner": { "id": 7, "nickname": "vibecoder" }
    }
  ],
  "page": 1, "size": 20, "total": 1
}
```

| 상태 | 코드 | 언제 |
|---|---|---|
| 400 | COMMON_400 | `keyword` 50자 초과, `page`·`size` 범위 밖 |

- `SecurityConfig.PUBLIC_PATHS`(공통, A 서버)에 `/api/public-analyses`, `/api/concepts/{id:\d+}/check`를 더한다. `/note`는 인증 필요로 둔다

## 4. DB 변경

- Flyway: `V40__concept_notes.sql` (구현 시작 때 `node scripts/next-migration.mjs`로 번호 확인. 지금 develop 최신 V39)

```sql
CREATE TABLE concept_notes (
    user_id    BIGINT        NOT NULL,
    concept_id BIGINT        NOT NULL,
    content    VARCHAR(2000) NOT NULL,
    created_at DATETIME      NOT NULL,
    updated_at DATETIME      NOT NULL,
    PRIMARY KEY (user_id, concept_id),
    KEY idx_concept_notes_concept (concept_id),
    CONSTRAINT fk_concept_notes_user    FOREIGN KEY (user_id)    REFERENCES users (id)    ON DELETE CASCADE,
    CONSTRAINT fk_concept_notes_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE
) COMMENT '카드별 내 메모 (WP-13a I8, 본인만 봄)';
```

- 시각은 서비스 `Clock` 값으로 쓴다 (`backend/CLAUDE.md` MyBatis 시각 규칙)
- 사용 테이블: `concepts`·`concept_wishes`·`review_plans`·`concept_notes`(새), 학습 상태는 `LearningMapper.conceptStates` 조각(읽기만), 공개 분석은 `analyses`·`users`·`analysis_concepts`(읽기만)
- 위치: 학습 상태·내 카드 SQL은 `ConceptMapper.xml`(공통)의 목록·상세 쿼리에 `<if test="userId != null">` LEFT JOIN으로 붙인다. 메모는 `concept/note/`(새, `ConceptNoteController`·`ConceptNoteService`·`ConceptNoteMapper`), 확인 문항은 `concept/check/`(새, `ConceptCheckService`). 공개 분석 목록은 B 새 패키지 `showcase/`(`ShowcaseController`·`ShowcaseService`·`ShowcaseMapper`)에 두고 SQL 주석에 WP-1 `viewable`과 같은 조건임을 적는다 (A의 `AnalysisMapper.xml`을 고치지 않는다). CODEOWNERS에 `showcase/`·`concept/note/`·`concept/check/`를 B로 더한다

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/concepts`(SC-09, 쿼리 `status`·`scope` 추가), `/concepts/:id`(SC-10, 배지·확인 문항·내 메모 절), `/users/:id`(SC-18, 공개 분석 절), 새 `/showcase` → `views/showcase/ShowcaseView.vue`(SC-36, 메뉴 `group: 'together'`, `show: 'all'`, 아이콘 `LayoutGrid`) |
| 컴포넌트 | `components/concept/LearningStatusBadge.vue`(상태 → 이름·tone 한 곳), `ConceptStatusChips.vue`, `ConceptCheckQuiz.vue`, `ConceptNoteSection.vue`, `components/showcase/PublicAnalysisRow.vue`(프로필·쇼케이스 같이 씀), `components/user/UserPublicAnalyses.vue`. 공통 부품은 WP-12a `RowList`·`RowItem`·`BaseTabs`·`BaseBadge`·`ConfirmDialog`·`EmptyState`·`PageNav`와 떠나기 경고를 쓴다 |
| store | 없음 (화면 지역 상태. 로그인 여부는 `useAuthStore`) |
| API 함수 | `src/api/concepts.js`: `fetchConcepts`에 `status`·`scope` 전달, `fetchConceptCheck(id)`, `fetchConceptNote(id)`·`saveConceptNote(id, content)`·`deleteConceptNote(id)`. 새 `src/api/showcase.js`: `fetchPublicAnalyses({ userId, keyword, page, size })`. 복습 담기는 기존 `src/api/reviewPlans.js` 함수 |
| 상태별 UI | AC4·AC9·AC10·AC14·AC18·AC19의 로딩·빈·오류 문구. 목록·쇼케이스 오류는 `RowList` 오류 모양(다시 시도) |
| 용어 | 상태 이름은 AC1 표 그대로(오답 있음·복습 예정·학습함·읽음·처음). 사실 한 줄·배지 문구에 "모름"·"실패" 같은 평가 말을 쓰지 않는다 (확장계획 UI 원칙) |

## 6. LLM (AI 기능만)

해당 없음. G6 문항은 카드 요약으로 규칙에 따라 만들고 LLM을 부르지 않는다 (AC13).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC3 | `ConceptLearningStatusTest#AC1_…`·`#AC2_…`·`#AC3_…` (회원 둘·카드 다섯 장을 SQL로 준비: 퀴즈 오답, 복습 TODO, 정답, 복습 완료) | MockMvc 통합 |
| AC5~AC7 | `ConceptNoteControllerTest#AC5_…`~`#AC7_…` (탈퇴는 `DELETE /api/users/me` 뒤 행 수 0) | MockMvc 통합 |
| AC8 | `ConceptLearningStatusTest#AC8_…` | MockMvc 통합 |
| AC11~AC13 | `ConceptCheckControllerTest#AC11_…`~`#AC13_…` (고정 `Clock` 두 날짜, 분류 카드 수 경계, 숨긴 카드 제외, 호출 전후 `review_plans`·`quiz_attempts` 행 수 같음), `ConceptCheckMaskerTest`(가림 규칙 단위) | MockMvc 통합 + 단위 |
| AC15~AC17 | `ShowcaseControllerTest#AC15_…`~`#AC17_…` | MockMvc 통합 |
| AC4 | `views/__tests__/ConceptListView.spec.js` "WP-13a AC4", `components/concept/__tests__/LearningStatusBadge.spec.js`, `ConceptDetailView.spec.js` "WP-13a AC4" | Vitest |
| AC9 | `components/concept/__tests__/ConceptNoteSection.spec.js` | Vitest |
| AC10 | `ConceptListView.spec.js` "WP-13a AC10" | Vitest |
| AC14 | `components/concept/__tests__/ConceptCheckQuiz.spec.js` | Vitest |
| AC18 | `components/user/__tests__/UserPublicAnalyses.spec.js` | Vitest |
| AC19 | `views/showcase/__tests__/ShowcaseView.spec.js`, 메뉴 묶음 테스트(`router/__tests__`)에 "공개 분석" 반영 | Vitest |
| AC20 | ui-verifier `/concepts`·`/concepts/:id`·`/users/:id`·`/showcase` 375px·1440px·다크 | 화면 점검 |
| (계약) | contract-checker: spec 3절 ↔ `openapi.json` ↔ `src/api/concepts.js`·`showcase.js` | 에이전트 |

## 8. 범위 밖

- WP-13b로: J1 게시글 코드 블록, J3 알림 목록 화면·알림 설정, #394 WP-3 가입·설정 화면, J4 회원 검색·추천, J7 대댓글, A2 관리자 글·댓글 삭제·신고 대기열
- 뺌 (7.8절 38): A2 회원 정지, J5 관리자 지표·행위 기록, J2 도배 방지(7.8절 35)
- 학습 상태 정의 바꾸기 (L-1c·WP-7 G1·G2가 정한다. 이 spec은 `conceptStates`를 읽기만 한다. WP-7이 학습함·복습 계획 규칙을 바꾸면 배지는 그 정의를 그대로 따른다)
- 확인 문항 결과 저장·학습함 반영·목표량(G8) 집계, 수준별 요약(`concept_levels`)으로 보기 만들기, 직접 쓰는 문항
- 직접 만드는 개인 카드, 메모 공유·공개, 메모 검색
- 공개 분석 인기순·좋아요·댓글, 쇼케이스 추천·선정, OG 미리보기 새로 만들기(분석 OG는 WP-12b R11 범위)
- 분석 공개 전환 자체와 공개 범위 규칙(WP-1, A)

## 9. 결정 필요

- 없음 (12-06 질문 4개는 1절 "나누기"·"정한 것"에 반영)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/WP-13a-cards-showcase`
- [x] Flyway `V40__concept_notes.sql` (번호 확인)
- [x] AC별 실패 테스트 작성 (red 확인)
- [x] BE 구현 (green): 학습 상태·`status`·`scope` → 메모 → 확인 문항 → 공개 분석 목록
- [x] FE 구현 (green): 배지·칩 → 내 카드 탭·메모 절 → 확인 문항 절 → 프로필 절·쇼케이스
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] `SecurityConfig` 공개 경로·CODEOWNERS (공통, PR에 @whans1996 멘션)
- [x] contract-checker 통과
- [x] ui-verifier 통과 (데스크톱·모바일·다크)
- [x] reviewer 지적 사항 반영 (반드시 0, 권장 3 반영. Codex P2 2건 → #401·#402)
- [x] 산출물 반영 (06 SC-09·SC-10·SC-18·SC-36, 01, 03 ERD)
- [x] PR CI 초록
- [x] 상태 DONE (PR #400)

> **UX-1 (12-18) 이후 변경 (AU-1 AC53)**: AC11 정답 보기 `text`는 카드 상세 맨 위 요약(summary)과 같지 않게 주니어 → 숙련 → 요약 순으로 처음 비어 있지 않은 요약을 쓰고(`ConceptCheckService.answerText`), 오답 보기는 가린 뒤 `○○`가 3개를 넘으면 빼고 다음 후보 카드로 채운다. AC14의 "가리지 않은 요약"은 같은 순서의 원문이다(`ConceptDetailView` `checkAnswerText`). 결정로그 12-18.
