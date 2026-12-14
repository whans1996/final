# UC-8 학습 경로: 분석별 개념 순서·다음 개념·카드 흐름·직무 역 카드·빈 직무 안내

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #512) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | UC-8 (로드맵 트랙 6 사용자점검, 12/15~12/16) |
| 우선순위 | 동결 예외 (12-13 사용자 점검, 기획서 7.9절) |
| 영역 오너 | A 김동환 (분석·학습·퀴즈·직무·대시보드. 공통 파일 `concept/`·`views/concept/`·`components/concept/`·`openapi.json`도 A가 고치고 김준섭을 @멘션, 12-13 사용자 결정) |
| 관련 필수 요구사항 | 개념 카드(F-09~F-13), 퀴즈(F-14), 복습·학습(L-1c), 대시보드, 직무 지도(WP-7) |
| 의존 spec | UC-6 카드 데이터(선수 개념 L1, `concept_prerequisites`), L-1c 학습함 정의, WP-7 AC12 선수 개념 줄·직무 지도, WP-7 AC14 퀴즈 다음 할 일 |
| 관련 이슈 | #491 (구현 PR `Closes #491`) |
| 승인 | 김동환 2026-12-14 ("uc-8도 진행해" — 점검 문서 4절 UC-8 항목을 범위로 하고, 결정이 필요한 곳은 1.1절 기본값으로 진행. UC-2·UC-3·UC-6 승인과 같은 방식) |

## 1. 목적

12-13 사용자 점검(`docs/점검/2026-12-13-사용자점검.md` 3.4절)에서 **개념을 배우는 순서와 "다음에 배울 것"이 없다**는 것을 찾았다. 개요의 "이 순서로 읽어 보세요"는 파일 순서이고, 카드 상세는 아직 안 배운 선수 개념만 보이며 "다음" 개념이 없다. 첫 퀴즈를 풀고 나면 대시보드가 "오늘 복습 0개"로 끝난다. UC-6(L1)으로 선수 개념이 채워졌으므로(시드 240장 중 201장, 연결 약 282개) 이것으로 순서를 만든다. **LLM은 부르지 않는다.**

### 1.1 정한 것 (12-14 기본값)

1. **L2 분석별 학습 경로 API** `GET /api/analyses/{id}/learning-path`: 볼 수 있는 분석(개념 탭과 같은 규칙, 비밀 링크 토큰 포함)이면 누구나.
   - 대상: 개념 탭에 보이는 공개 카드(숨긴 연결 제외, 이하 "내 코드 개념") + 그 선수 개념(공개 카드, 선수의 선수까지 깊이 3, 가까운 것부터 10장까지, 로그인 사용자가 이미 학습함인 선수 개념은 넣지 않는다)
   - 순서: 대상 안의 선수 관계로 위상 정렬. 동시에 놓을 수 있는 카드는 난이도(입문 → 주니어 → 숙련) → 선수 개념 먼저 → 이름 순. **단계(stage)** = 대상 안 선수 개념 단계의 최댓값 + 1 (선수 없으면 1). DB에는 순환 제약이 없으므로(시드 검사가 막음) 순환이 남으면 남은 카드를 같은 동률 규칙으로 뒤에 붙인다
   - 각 단계 항목: 카드 요약, 출처(`CODE`·`PREREQ`), 내 코드 위치(파일·줄, 개념 탭과 같은 값, 선수 개념은 null), 대상 안 선수 카드 id, 상태(`LEARNED` 학습함 · `READ` 읽음 · `TODO`). 비로그인은 모두 `TODO`
   - `nextConceptId` = 첫 `LEARNED` 아닌 항목 (모두 학습함이거나 비었으면 null)
2. **L2 화면**: 분석 상세 개념 탭 맨 위에 "학습 경로" 구획. 행 목록(`<ol>`, 다음 항목은 왼쪽 굵은 줄)으로 "n단계 · 카드 이름 · 선수 개념/내 코드 위치 · 상태 글자". 다음 항목은 형광펜(지금)과 "이 개념부터 보기" 링크(카드 상세). 8개를 넘으면 앞 8개만 보이고 "나머지 n단계 보기" 버튼으로 펼친다. 경로가 비면 구획을 그리지 않는다
3. **L3 대시보드 다음 개념**: `GET /api/users/me/learning-summary` 응답에 `nextConcept`(nullable)를 더한다. 내 DONE·미삭제 분석을 최근 완료 순으로 5개까지 보며 학습 경로의 다음 개념이 있는 첫 분석을 고른다. 값: 분석 id·제목, 카드 요약, 출처, 내 코드 파일·줄. 대시보드에 "다음에 배울 개념" 한 줄(카드 이름 링크 + "○○ 분석의 n단계") 
4. **L4 카드 상세 흐름**: `ConceptDetailResponse`에 `nextConcepts`(이 카드를 선수로 갖는 공개 카드, 이름 순 5장, `id·name·learned`)를 더한다. 카드 상세의 선수 개념 줄을 "선수 → 이 개념 → 다음" 한 줄 흐름으로 바꾼다: 선수 개념은 모두(학습함은 ✓ 글자), 다음 개념은 링크. 둘 다 없으면 그리지 않는다. 오늘 복습 화면의 기존 선수 개념 줄(`PrerequisiteLine`)은 그대로 둔다
5. **L5 직무 역 카드**: 대시보드 직무 지도(`JobMapPanel`)의 역 상자를 열면 그 능력단위 카드를 5장까지(기존 `GET /api/concepts?ncsUnit=&size=50`을 읽어 화면에서 난이도 → 이름 순으로 정렬. 기존 정렬 값에 이 순서가 없어서이고, 능력단위 카드는 대개 50장보다 적다) 학습 상태 글자와 함께 보인다. 처음 열 때 한 번 읽는다. 새 API 없음. 기존 "카드 보기" 링크는 그대로("전체 n장")
6. **L6 첫 퀴즈 뒤**: 퀴즈 결과 "다음에 할 일"(`QuizNextActions`) 맨 앞에 "학습 경로 다음: {카드 이름}"(그 분석 학습 경로의 `nextConceptId`, 카드 상세 링크)을 둔다. 경로를 못 읽으면 그 항목만 뺀다. 다른 할 일이 없을 때의 "면접 질문·다른 분석"은 경로 다음 개념이 있으면 보이지 않는다
7. **C6 빈 직무 안내**: 개요 "직무로 보기"(`JobFocusNote`)에서 고른 직무와 이어지는 파일·개념이 0개면 "이 분석의 코드에는 ○○ 직무 카드와 이어지는 곳이 없어요." 안내와 "직무 지도에서 카드 보기"(`/dashboard#job-map`) 링크를 보인다
8. **마이그레이션 없음**. 선수 데이터는 UC-6의 `concept_prerequisites` 그대로다

## 2. 수용 기준

- [x] **AC1** (L2) 내 코드 개념 A(주니어)·B(입문)가 있고 A의 선수가 C(입문, 내 코드 밖)이면 경로는 B·C(1단계, 난이도 같으면 선수 먼저: C, B) → A(2단계) 순이고 A의 `prerequisiteIds`는 [C]다. C는 `PREREQ`, 위치 null
- [x] **AC2** (L2) 선수 확장은 깊이 3·10장까지이고, 로그인 사용자가 학습함인 선수 개념은 넣지 않는다. 비공개(초안·숨김) 카드는 넣지 않는다. 숨긴 연결의 개념은 내 코드 개념(`CODE`)에 없다. 그 카드가 다른 개념의 선수면 선수 개념(`PREREQ`)으로는 들어온다 (숨기기는 "이 코드와 관계없다"이지 카드가 틀렸다는 뜻이 아니므로, 12-14 리뷰)
- [x] **AC3** (L2) 상태: 학습함 `LEARNED`, 읽음 `READ`, 그 밖 `TODO`. `nextConceptId`는 첫 비학습 항목, 모두 학습함이면 null. 비로그인은 모두 `TODO`
- [x] **AC4** (L2) 순환(C→D→C)이 DB에 있어도 오류 없이 모든 카드가 한 번씩 나온다. 개념이 없으면 `steps` 빈 배열
- [x] **AC5** (L2) 권한: 남의 비공개 분석 404 `ANALYSIS_404`, 공개·완료 분석은 비로그인도 200, 비밀 링크 토큰이면 200
- [x] **AC6** (L2 FE) 개념 탭 맨 위 학습 경로: 단계·출처·상태 글자, 다음 항목 형광펜과 "이 개념부터 보기", 9개 이상이면 펼치기, 빈 경로·오류면 구획 없음(개념 목록은 그대로)
- [x] **AC7** (L3) `learning-summary.nextConcept`: 최근 완료 분석 중 다음 개념이 있는 첫 분석의 값. 없으면 null. 대시보드에 "다음에 배울 개념" 줄이 보이고 null이면 안 보인다
- [x] **AC8** (L4) 카드 상세 `nextConcepts`: 이 카드를 선수로 갖는 공개 카드 이름 순 5장, 로그인이면 `learned`. 화면은 "선수 → 이 개념 → 다음" 흐름, 둘 다 없으면 없음
- [x] **AC9** (L5) 직무 역 상자를 열면 그 능력단위 카드를 5장까지 난이도 순으로 보이고 다시 열면 다시 읽지 않는다. 읽기 실패면 "카드를 불러오지 못했어요"와 기존 "카드 보기" 링크
- [x] **AC10** (L6) 퀴즈 결과 다음에 할 일 맨 앞에 경로 다음 개념 링크, 경로 실패·없음이면 그 항목 없음
- [x] **AC11** (C6) 직무로 보기에서 파일·개념 0개면 안내 문구와 직무 지도 링크
- [x] **AC12** (회귀) 기존 개념 탭·카드 상세·대시보드·퀴즈 결과·직무 지도 테스트 통과, `openapi.json` 갱신

## 3. API 계약

### 3.1 `GET /api/analyses/{id}/learning-path` (Tag 분석)

개념 탭(`GET /api/analyses/{id}/concepts`)과 같은 열람 규칙: 주인, 공개·완료 분석은 누구나(비회원 포함), 비밀 링크는 `X-Share-Token` 헤더(FE http 인터셉터가 붙인다). 그 밖은 404 `ANALYSIS_404`.

```json
{
  "steps": [
    {
      "order": 1, "stage": 1, "origin": "PREREQ",
      "concept": { "id": 31, "name": "의존성 주입", "category": "spring", "difficulty": "BEGINNER", "summary": "…" },
      "fileId": null, "filePath": null, "lineHint": null, "startLine": null, "endLine": null,
      "prerequisiteIds": [], "status": "LEARNED"
    },
    {
      "order": 2, "stage": 2, "origin": "CODE",
      "concept": { "id": 35, "name": "@Service와 빈", "category": "spring", "difficulty": "JUNIOR", "summary": "…" },
      "fileId": 812, "filePath": "src/main/java/io/spring/application/ArticleQueryService.java",
      "lineHint": "L12-L30", "startLine": 12, "endLine": 30,
      "prerequisiteIds": [31], "status": "TODO"
    }
  ],
  "nextConceptId": 35,
  "total": 2,
  "learned": 1
}
```

`concept`는 기존 `ConceptSummaryResponse`. 404 `ANALYSIS_404`.

### 3.2 `GET /api/users/me/learning-summary` (기존) 응답에 추가

```json
"nextConcept": {
  "analysisId": 42, "analysisTitle": "realworld", "stage": 2,
  "concept": { "id": 35, "name": "@Service와 빈", "…": "…" },
  "origin": "CODE", "filePath": "src/main/java/…/ArticleQueryService.java", "lineHint": "L12-L30"
}
```

없으면 `"nextConcept": null`.

### 3.3 `GET /api/concepts/{id}` (기존) 응답에 추가

```json
"nextConcepts": [{ "id": 40, "name": "@Transactional", "learned": false }]
```

이 카드를 선수로 갖는 공개 카드, 이름 순 5장까지. 비로그인은 `learned` false.

## 4. DB 변경

없음. 새 조회: `ConceptMapper.findDependents`(이 카드를 선수로 갖는 공개 카드), `AnalysisMapper.findRecentDone(userId, limit)`(L3, 최근 완료 순 DONE·미삭제 분석). 선수 확장은 새 조회 대신 기존 `ConceptPrerequisiteService.find(userId, ids)`(공개 선수 카드·학습함 여부)를 깊이마다 부른다 (구현 때 바꿈: 같은 규칙을 두 곳에 두지 않으려고).

## 5. 화면

| 화면 | 바뀌는 것 |
|---|---|
| SC 분석 상세 개념 탭 | 맨 위 "학습 경로" 구획 (L2) |
| SC 대시보드 | "다음에 배울 개념" 한 줄 (L3), 직무 지도 역 상자 카드 5장 (L5) |
| SC 카드 상세 | 선수 → 이 개념 → 다음 흐름 (L4) |
| SC 퀴즈 결과 | 다음에 할 일 맨 앞 경로 다음 개념 (L6) |
| SC 분석 상세 개요 | 직무로 보기 빈 직무 안내 (C6) |

v2 규칙: 행 목록, 상태는 글자(✓ 학습함 등), 형광펜은 다음 항목(지금)에만, 스피너 없음.

## 6. LLM

없음.

## 7. 테스트 계획

| AC | 테스트 |
|---|---|
| AC1·AC4 | `LearningPathPlannerTest` (순서·단계·순환, 단위) |
| AC2·AC3·AC5 | `LearningPathApiTest` (통합, AC5는 비밀 링크 토큰 포함) |
| AC6 | `LearningPathSection.spec.js`, `AnalysisConceptsTab.spec.js` |
| AC7 | `LearningPathApiTest.UC8_AC7_…`(학습 요약 API, 경로 테스트 도우미를 같이 쓰려고 여기 둠), `DashboardView.spec.js` |
| AC8 | `ConceptPrerequisiteTest.UC8_AC8_…`, `ConceptFlowLine.spec.js`, `ConceptDetailView.spec.js` |
| AC9 | `JobMapPanel.spec.js` |
| AC10 | `QuizView.spec.js` (결과 화면의 `QuizNextActions`) |
| AC11 | `JobFocusNote.spec.js` |
| AC12 | 전체 BE·FE |

## 8. 범위 밖

- 경로를 사용자가 직접 바꾸거나 저장하는 기능, 경로 진행 알림
- 직무 로드맵 전용 화면 (L5는 기존 직무 지도 역 상자 안에서만)
- 선수 데이터 추가·수정 (UC-6에서 끝남)
- LLM으로 순서를 정하는 것

## 9. 결정 필요

없음 (1.1절 기본값).

## 10. 구현 체크리스트

- [x] L2 BE 경로 계산·API·openapi
- [x] L2 FE 개념 탭 구획
- [x] L3 학습 요약 nextConcept·대시보드
- [x] L4 카드 상세 nextConcepts·흐름 줄
- [x] L5 직무 역 카드
- [x] L6 퀴즈 다음 할 일
- [x] C6 빈 직무 안내
- [x] 결정로그·산출물(01·03·06·07)
- [x] 검증: `verify.mjs be`·`fe`
