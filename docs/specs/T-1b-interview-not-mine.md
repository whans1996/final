# T-1b 면접 "내가 안 만든 부분"(`NOT_MINE`) 질문

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #318) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | T-1b (로드맵 트랙 2 학습·팀·면접, 계획 12/03~12/05 → 12/02 완료. 12-02 T-1을 T-1a·T-1b로 나눔) |
| 우선순위 | T0 (기획서 7.4b, 시연 줄거리 "팀 프로젝트 → 면접에서 근거 들어 답하기") |
| 영역 오너 | A 김동환 |
| 관련 필수 요구사항 | ⑬ AI 활용 알고리즘. 명세서 "심화 · AI"(생성형 AI 기능). 문제 6·7 (기획서 1절) |
| 의존 spec | I-1a 면접 준비 (DONE, 생성·파서·탭), T-1a 팀 프로젝트 (DONE, 담당 폴더 `team_project_ownerships`), P-1a (DONE, `projects.source_url`), P-1b (DONE, 바뀐 파일 우선 예산) |
| 관련 이슈 | 없음 |
| 승인 | whans1996 2026-12-02 |

## 1. 목적

팀 프로젝트를 포트폴리오로 낸 지원자는 면접에서 "팀원이 만든 이 부분은 어떻게 동작하나요?", "당신 코드와 어디서 연결되나요?"를 받는다. 자기 담당만 알면 답하지 못한다 (문제 6·7).
T-1a에서 팀원은 팀 프로젝트마다 **담당 폴더**를 골랐다. T-1b는 면접 질문을 만들 때 그 담당 폴더를 프롬프트에 넘겨, **담당 밖 코드를 근거로 한 "내가 안 만든 부분" 질문**(`NOT_MINE`)을 기존 네 범주와 함께 만든다. 근거가 담당 안 파일이면 그 근거를 버린다.

시나리오 (T-1a 이어서): `새싹개발자`가 팀 프로젝트 `study-mate`에서 담당 폴더 `frontend/src/views`를 골랐다 → 자기 BEGINNER 분석의 "면접 준비" 탭에서 "면접 질문 만들기"를 누른다 → 질문 목록에 "내가 안 만든 부분" 묶음이 생기고, `backend/.../ArticleController.java` 근거로 "팀원이 만든 글 작성 API는 화면의 요청을 받아 무엇을 하나요?"가 나온다 → 탭 위쪽에 "담당 폴더 `frontend/src/views` 기준으로 만든 질문입니다"가 보인다.

**규칙 (이 spec에서 정함)**
- **담당 폴더 찾기**: 분석의 프로젝트 주소(`projects.source_url`)와 같은 주소의 팀 프로젝트 가운데, 분석 주인이 **지금 멤버인 팀**의 것에서 **주인 자신의** 담당 폴더를 모은다. 여러 팀이 같은 주소를 등록했으면(T-1a AC9) 합집합이며, 순서는 팀 프로젝트 id 오름차순 → 고른 순서, 겹치는 경로는 처음 것만 남긴다. 프로젝트가 없는 분석(ZIP)·팀 프로젝트가 없는 주소·담당 폴더 0개면 빈 목록이다 (개인 프로젝트는 전부 "내 부분", 기획서 T-1).
- **유효한 담당**: 담당 폴더가 있고, 선별 파일 가운데 담당 안(경로 `p`와 같거나 `p/`로 시작, T-1a `OwnershipPaths.covers`) 파일이 1개 이상, 담당 밖 파일도 1개 이상일 때만 유효하다. 유효하지 않으면 I-1a와 똑같이 만든다 (`NOT_MINE` 없음, 프롬프트 입력도 I-1a와 같음).
- **담당 폴더는 생성할 때 읽는다**: 요청 때가 아니라 생성 실행기에서 입력을 만들 때 읽고, 그때 쓴 목록을 결과와 함께 저장한다. 담당 폴더를 바꾼 뒤 반영하려면 "다시 만들기"를 쓴다 (횟수 규칙은 I-1a 그대로).
- **개수**: `NOT_MINE`은 2~3개를 요청하고 **최대 3개**만 남긴다. 0개가 남아도 실패로 보지 않는다 (최소 5개 규칙은 범주 전체로 센다, I-1a AC4).

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_같은_주소_두_팀의_담당_폴더를_합친다()`

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 회원 V의 분석 A(프로젝트 주소 `https://github.com/demo/study-mate`)가 있고, V가 팀 T(팀 프로젝트 P, 담당 `frontend/src/views`·`frontend/src/api`)와 T2(같은 주소 P2, 담당 `frontend/src/api`·`backend/src/main/java/com/demo/auth`)의 멤버일 때 | 담당 폴더를 찾으면 (`TeamOwnershipReader.findOwnedPaths(analysisId)`) | `["frontend/src/views", "frontend/src/api", "backend/src/main/java/com/demo/auth"]` (P id < P2 id). 다른 팀원 W의 담당 폴더는 섞이지 않는다. / 분석에 프로젝트가 없거나(ZIP), 같은 주소의 팀 프로젝트가 없거나, V가 담당 폴더를 고르지 않았거나, V가 그 팀을 탈퇴해 담당이 지워졌으면 빈 목록 |
| AC2 | 선별 파일 4개(1 `frontend/src/views/Home.vue`, 2 `backend/.../ArticleController.java`, 3 `backend/.../ArticleService.java`, 4 `frontend/src/views/Edit.vue`)와 담당 폴더 `["frontend/src/views"]`일 때 | 프롬프트 입력을 만들면 (`InterviewPrompts.input(..., ownedPaths)`, 순수 함수) | 파일 목록 줄 끝에 담당 안이면 ` (내 담당)`, 밖이면 ` (팀원)`을 붙인다. `{{ownership}}`은 `담당 폴더:` 아래 `- frontend/src/views` 줄들과 `팀원이 만든 파일(코드 있음): 2, 3`이다. 코드 예산은 바뀐 파일(P-1b) → **담당 밖 파일을 파일 번호 순서로 앞에서 2개** → 나머지 순서로 채운다(코드는 파일 번호 순서로 둔다). 결과 `Input`의 `notMineFileNos`는 **코드를 넣은** 담당 밖 파일 번호 `{2, 3}`이고 `ownedPaths`는 넘긴 목록이다 |
| AC3 | 담당 폴더가 빈 목록일 때 / 모든 선별 파일이 담당 안일 때 / 담당 안 파일이 하나도 없을 때 / 코드 예산 때문에 담당 밖 파일에 코드를 하나도 넣지 못했을 때 | 프롬프트 입력을 만들면 | 유효하지 않은 담당이다. 파일 목록에 표시를 붙이지 않고 `{{ownership}}`은 `(없음)`, `notMineFileNos`는 빈 집합, `ownedPaths`는 빈 목록이다. 코드 예산·순서는 I-1a·P-1b와 같다 (기존 `InterviewPromptsTest`가 그대로 통과) |
| AC4 | `notMineFileNos`가 `{2, 3}`일 때 | 응답을 검증하면 (`InterviewResponseParser`) | `category` `NOT_MINE`(대소문자 무시)을 받는다. 그 질문의 근거는 `fileNo`가 `notMineFileNos` 안인 것만 남기고(나머지 근거 규칙은 I-1a AC3), 남은 근거가 0개면 질문을 버린다. `NOT_MINE`은 응답 순서로 **3개까지만** 남기고 넘는 것은 버린다. 다른 범주의 근거는 담당과 상관없이 I-1a대로 받는다. / `notMineFileNos`가 비었을 때 `NOT_MINE` 질문은 모두 버린다 |
| AC5 | 유효한 담당이 있는 분석의 면접이 `PENDING`일 때 / 담당이 없을 때 | 생성하면 (`InterviewGenerator.generate`) | 생성 시점에 AC1로 담당 폴더를 읽어 AC2 입력으로 1회 호출(형식 오류 재시도 규칙은 I-1a AC4 그대로)하고, 저장과 함께 `analysis_interviews.owned_paths`에 **그때 쓴 담당 폴더 목록**(유효할 때만, 아니면 NULL)을 같은 트랜잭션으로 기록한다. `NOT_MINE`이 하나도 남지 않아도 나머지가 5개 이상이면 `DONE`이다 / 담당이 없으면 I-1a와 같은 프롬프트로 만들고 `owned_paths`는 NULL. `FAILED`가 되면 `owned_paths`도 NULL |
| AC6 | 면접이 `DONE`일 때 | `GET /api/analyses/{id}/interview` | 3절 응답에 `ownedPaths`(만들 때 쓴 담당 폴더 배열, 담당 없이 만들었으면 null)가 있고, 질문의 `category`에 `NOT_MINE`이 올 수 있다. `NONE`·`PENDING`·`FAILED`이면 `ownedPaths`는 null. 그 뒤 담당 폴더를 바꿔도 저장된 질문과 `ownedPaths`는 바뀌지 않고, 다시 만들기(I-1a AC6)를 하면 새 담당 폴더로 만든다 |
| AC7 | 수준별 프롬프트 3개(`prompts/interview/{beginner,junior,senior}.md`)와 mock fixture | 렌더링하면 / mock으로 생성하면 | 세 템플릿 모두 `{{ownership}}` 절과 5.1절 `NOT_MINE` 규칙(담당이 "(없음)"이면 쓰지 않는다, 근거는 "팀원이 만든 파일" 번호에서만, 2~3개)을 담는다. mock fixture는 질문 10개(기존 8개 + `NOT_MINE` 2개, 근거 `fileNo` 1·2 각각)다. 담당 없이 만들면 8개, 파일 1이 담당 안이고 2가 밖이면 9개(`NOT_MINE` 1개)로 `DONE` |
| AC8 | 질문이 `DONE`이고 `NOT_MINE` 질문이 있을 때 | SC-07 "면접 준비" 탭을 보면 | 범주 순서는 구조 → 기술 선택 이유 → 핵심 흐름 → **내가 안 만든 부분** → 한계와 개선이다. 질문 목록 위에 "담당 폴더 기준으로 만든 질문입니다:" + 담당 폴더 칩(긴 경로는 `/` 뒤 줄바꿈, 375px 가로 스크롤 없음)을 보인다 |
| AC9 | 질문이 `DONE`이고 `ownedPaths`가 null일 때 | 탭을 보면 | 질문 목록 위에 안내 "팀 프로젝트에서 담당 폴더를 고른 뒤 다시 만들면 '내가 안 만든 부분' 질문도 만들어요."를 보인다 (링크 없음, 다시 만들기 횟수는 I-1a대로). `NONE`·`PENDING`·`FAILED` 화면은 I-1a와 같다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다 (contract-checker, CI가 검사). Swagger Tag: `분석` (I-1a와 같음). **새 API 없음**. 권한·에러는 I-1a 그대로.

### `GET /api/analyses/{id}/interview` · `POST /api/analyses/{id}/interview` 응답에 필드 하나 추가

```json
{
  "analysisId": 41,
  "status": "DONE",
  "errorCode": null,
  "errorMessage": null,
  "regenerationsLeft": 1,
  "generatedAt": "2026-12-04T14:05:00+09:00",
  "ownedPaths": ["frontend/src/views"],
  "questions": [
    {
      "id": 412,
      "no": 7,
      "category": "NOT_MINE",
      "question": "팀원이 만든 글 작성 API는 화면에서 보낸 요청을 받아 어떤 순서로 처리하나요? 화면 코드와는 어디서 연결되나요?",
      "keyPoints": [
        "ArticleController가 POST /api/articles 요청을 받아 ArticleService에 넘긴다",
        "화면은 이 API 주소와 요청 JSON 형태로만 백엔드와 연결된다"
      ],
      "evidence": [
        { "fileId": 1201, "path": "backend/src/main/java/com/demo/article/ArticleController.java", "startLine": 18, "endLine": 34 }
      ],
      "concepts": [{ "id": 31, "name": "REST API" }]
    }
  ]
}
```

- `ownedPaths`: 이 질문을 만들 때 쓴 담당 폴더(문자열 배열, 1개 이상). 담당 없이 만들었거나 `DONE`이 아니면 `null`
- `category`: I-1a 네 값 + `NOT_MINE`(내가 안 만든 부분)
- POST 응답(202)은 늘 `PENDING`이라 `ownedPaths`는 null

## 4. DB 변경

- Flyway: `V23__interview_owned_paths.sql` (번호는 구현 직전 `node scripts/next-migration.mjs`로 다시 확인)

```sql
ALTER TABLE analysis_interviews
    ADD COLUMN owned_paths JSON NULL COMMENT '질문을 만들 때 쓴 담당 폴더 배열 (T-1b). 담당 없이 만들었으면 NULL' AFTER generated_at;
```

- `interview_questions.category`는 `VARCHAR(20)`이라 `NOT_MINE`이 그대로 들어간다 (열 주석만 문서에서 고친다, 기존 Flyway는 수정하지 않는다)
- 사용 테이블: `analysis_interviews`(열 추가, A), `team_project_ownerships`·`team_projects`·`team_members`·`projects`·`analyses`(읽기만, 담당 폴더 찾기)
- 산출물: `03-ERD.md`의 `analysis_interviews.owned_paths`, `interview_questions.category` 설명에 `NOT_MINE`

## 5. 생성 (BE)

- 새 `com.vibenote.team.TeamOwnershipReader`(공개 컴포넌트, AC1): `TeamProjectMapper.findOwnedPathsForAnalysis(analysisId)` 한 쿼리(`analyses → projects → team_projects(source_url 같음) → team_members(주인이 멤버) → team_project_ownerships(주인 것)`, `ORDER BY tp.id, o.position`) 결과를 처음 순서로 중복 제거해 돌려준다. 면접 패키지는 팀 SQL을 복사하지 않고 이 컴포넌트만 부른다
- `OwnershipPaths.covers`를 `public`으로 열어 담당 안 판정을 한 곳에서 한다 (T-1a와 같은 규칙)
- `InterviewPrompts.input(..., Set<String> priorityPaths, List<String> ownedPaths)`: AC2·AC3. `Input`에 `ownership`(템플릿 문자열), `notMineFileNos`, `ownedPaths` 추가. 기존 오버로드는 빈 담당으로 위임
- `InterviewResponseParser`: AC4 (`InterviewProperties.maxNotMine: 3`, `application.yml` `interview.max-not-mine: 3`)
- `InterviewGenerator.call`: `TeamOwnershipReader`로 담당을 읽고 `"ownership"` 변수를 템플릿에 넘긴다. `InterviewSaveService.complete(interviewId, questions, ownedPaths)`가 질문 교체·`DONE`·`owned_paths`를 한 트랜잭션으로 기록, `markFailed`는 `owned_paths=NULL`
- `InterviewCategory`에 `NOT_MINE` 추가, `InterviewResponse`에 `ownedPaths`(Swagger 설명 포함)

### 5.1 프롬프트 (`prompts/interview/{beginner,junior,senior}.md`)

새 절 `## 지원자의 담당 (팀 프로젝트)` + `{{ownership}}`, 범주 목록에 다섯 번째 범주를 더한다:

- `NOT_MINE`(내가 안 만든 부분): 위 담당이 "(없음)"이면 **쓰지 않는다**. 있으면 2~3개를 만들고, 근거는 "팀원이 만든 파일" 번호에서만 쓴다. 팀원이 만든 코드가 무엇을 하는지, 지원자 담당 코드와 어디서(API·메서드 호출·데이터) 연결되는지를 묻는다
- 수준별 말투: BEGINNER "팀원이 만든 이 부분은 무슨 일을 하나요? 내 화면과 어떻게 이어지나요?" · JUNIOR 팀원 코드의 클래스·메서드·API 계약을 정확한 용어로 · SENIOR 경계의 계약(요청·응답 형태, 예외), 팀원 설계의 대안, 그 부분이 바뀌면 내 코드가 받는 영향
- 범주 개수 규칙은 "네 범주마다 1개 이상, 전체 8~12개"를 유지한다 (`NOT_MINE`은 그 안에 포함)

## 6. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면 | SC-07 "면접 준비" 탭 (`components/interview/InterviewTab.vue`) — 새 화면·라우트 없음 |
| 유틸 | `utils/interviewFormat.js`: `CATEGORY_ORDER`에 `NOT_MINE`(FLOW 뒤, LIMITATION 앞), 라벨 "내가 안 만든 부분" |
| 상태별 UI | DONE + `ownedPaths` → "담당 폴더 기준으로 만든 질문입니다:" + 경로 칩 (AC8) / DONE + null → 안내 문구 (AC9) / 나머지 상태 그대로 |
| 스타일 | Tailwind·F-29 토큰 (탭은 I-1a에서 이미 Tailwind) |
| API 함수 | 변경 없음 (`src/api/interviews.js`의 응답에 필드가 늘 뿐) |

## 7. LLM

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | `LlmStage.INTERVIEW` 그대로 (새 단계 없음) |
| 프롬프트 파일 | `backend/src/main/resources/prompts/interview/{beginner,junior,senior}.md` (5.1절) |
| 입력 | I-1a 5.2절 + `ownership` (담당 폴더 목록, 팀원 파일 번호). 파일 목록 표시 ` (내 담당)`·` (팀원)` |
| 출력 JSON 스키마 | I-1a 5.3절과 같고 `category`에 `NOT_MINE` 추가 |
| Mock fixture | `backend/src/main/resources/llm-fixtures/interview.json` — 기존 8개 + `NOT_MINE` 2개 (근거 `fileNo` 1 `L1-L3`, `fileNo` 2 `L1-L3`). **dev 데이터(DS-02-01 realworld)만 보고** 작성. eval 데이터(DS-02-05~08, DS-03·04) 사용 금지. `data/datasets.json` DS-06 메모 갱신 |
| 캐시·재사용 | I-1a 그대로. 담당 폴더를 바꿔도 저장된 질문은 그대로 (다시 만들기로 갱신) |
| 호출 수 | 변화 없음 (생성 1회 + 형식 오류 재시도 1회) |
| 평가 | 실제 LLM 품질 확인은 사람이 요청할 때 `prompt-evaluator`로 (dev 데이터). 평가 러너 interview 단계는 범위 밖 |

## 8. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1 | `team/TeamOwnershipReaderTest` (두 팀 합집합·순서·중복, 다른 팀원 제외, ZIP·주소 없음·0개·탈퇴 → 빈 목록) | 통합 (Testcontainers MySQL) |
| AC2, AC3 | `interview/InterviewPromptsTest` (표시, ownership 절, 담당 밖 2개 먼저 예산, notMineFileNos는 코드 넣은 것만, 무효 세 경우 I-1a와 같음) | 단위 |
| AC4 | `interview/InterviewResponseParserTest` (NOT_MINE 근거 거르기·0개면 버림·3개 상한·담당 없으면 버림·다른 범주 영향 없음) | 단위 |
| AC5, AC7 | `interview/InterviewGeneratorTest` (owned_paths 저장·NULL, 프롬프트에 ownership 절, NOT_MINE 0개여도 DONE, main fixture 담당 없음 8개·파일 1 담당 9개) | 통합 |
| AC6 | `interview/InterviewControllerTest` (`ownedPaths` DONE·null, NOT_MINE 카테고리 응답, 담당 바꾼 뒤 그대로) | MockMvc 통합 |
| AC7 (템플릿) | `interview/InterviewPromptTemplatesTest` 또는 기존 템플릿 테스트에 세 수준 `{{ownership}}`·`NOT_MINE` 포함 | 단위 |
| AC8, AC9 | `components/interview/__tests__/InterviewTab.spec.js` (담당 칩, 안내 문구), `utils/__tests__/interviewFormat.spec.js` (순서·라벨) | Vitest |
| 화면 | ui-verifier: SC-07 면접 준비 탭 DONE(담당 있음·없음, mock), 1280·375px, 라이트·다크 | Playwright |

## 9. 범위 밖

- 팀 프로젝트 화면(SC-29)에서 면접 준비로 가는 링크, 안내 문구의 링크
- 담당 폴더를 바꿨을 때 다시 만들기 횟수를 쓰지 않는 갱신·"담당이 바뀌었어요" 표시
- 다른 팀원의 담당 폴더를 질문에 쓰기 ("이 부분은 누가 만들었나요"), 팀원 이름 표시
- 개인 프로젝트(팀 없음)의 담당 고르기 — 개인 프로젝트는 전부 내 부분
- 내 답·AI 피드백 (I-1b), 프로젝트 단위 면접 화면·내보내기 (I-1b·I-2), 평가 러너 interview 단계

## 10. 결정 필요

- 없음 (12-02 사용자 결정: ① 만들 때 쓴 담당 폴더를 `owned_paths`로 저장해 탭에 보인다 ② `NOT_MINE`은 2~3개 요청·최대 3개·0개여도 DONE)

## 11. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/T-1b-not-mine`
- [x] Flyway `V23__interview_owned_paths.sql`
- [x] AC별 실패 테스트 작성 (red 확인) — AC1·AC7(템플릿)·AC8·AC9 red 먼저 확인, AC2~AC6은 시그니처 변경과 함께 작성
- [x] BE 구현 (green) — `TeamOwnershipReader`, 프롬프트 입력·파서·생성기·저장, 프롬프트 3개, fixture
- [x] FE 구현 (green) — 범주 순서·라벨, 담당 칩·안내
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과 (불일치 0건)
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크, 0건. 스크린샷 4장 SC-07)
- [x] reviewer 지적 사항 반영 (반드시 0건, 권장 4건 모두 반영: 무효 담당이면 I-1a 순서로 예산 다시 채우기(AC3), 담당 바꾼 뒤 ownedPaths 유지·다시 만들기 반영 테스트(AC6), NOT_MINE 0개 남아도 DONE 테스트(AC5), FE AC9 상태별 테스트)
- [x] 산출물 반영: `03-ERD.md`, `06-화면설계서.md` SC-07 면접 준비 탭, `01` 요구사항 정의서(T-1), `09-데이터셋.md`·`datasets.json` DS-06, I-1a spec 3절 `NOT_MINE` 문장, T-1a spec 9절 T-1b 날짜(12/03~12/05)
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 전 마지막 커밋) — Codex ✅ 198acf9 (지적 없음)
