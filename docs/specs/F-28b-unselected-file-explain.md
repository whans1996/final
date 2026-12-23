# F-28b 선별 밖 파일 목록·요청 시 파일 설명

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #347) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | F-28b (로드맵 F-28을 12-03에 F-28a·F-28b로 나눔) |
| 우선순위 | T1 |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | ⑬ (AI 기능의 비용·사용량 관리), 분석 결과 조회 |
| 의존 spec | F-28a 하루 한도·`AiUsageService` (DONE, PR #346), F-26a 인덱스·선별 (DONE, `analysis_files.selected`), F-06 파일 설명 (DONE, `FileExplainer`·`prompts/file/*`), I-1b 비동기 피드백 패턴 (DONE, PENDING → 폴링·재시작 복구) |
| 관련 이슈 | 없음 (#293 파일 원문 해시 공유 저장은 관련이 약해 흡수하지 않는다) |
| 승인 | 김동환 2026-12-03 |

## 1. 목적

F-26a부터 분석은 인덱스(최대 2000개) 중 중요도 상위 30개 정도만 골라 설명하고, 나머지는 `analysis_files`에 내용만 저장해 둔다. 지금 파일 탭은 선별 파일만 보여 주고, 선별 밖 파일 상세는 404라서 사용자는 "내 프로젝트의 이 파일은 왜 없지?"에 답을 얻지 못한다. 분석 때 선별됐지만 LLM 묶음이 실패한 파일도 "설명을 만들지 못했습니다"에서 멈춘다.
이 spec은 (1) 파일 탭에 선별 밖 파일 목록(경로로 찾기)과 코드 보기를 열고, (2) 분석 주인이 설명이 없는 파일 하나를 골라 **AI 설명 받기**를 누르면 F-06 파일 설명 프롬프트로 그 파일만 설명해 저장하며(비동기, 폴링), (3) 이 요청을 F-28a 하루 한도의 새 종류 `FILE_EXPLANATION`(기본 20회)으로 센다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_selected_false면_선별_밖_파일만_돌려준다()`
> "오늘"은 F-28a와 같이 `Clock`(Asia/Seoul) 기준 오늘 0시부터다. 한도 예시는 기본값(파일 설명 20)이다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 인덱스 120개 중 선별 30개인 DONE 분석(내 것 또는 공개된 남의 것) | `GET /api/analyses/{id}/files?selected=false` / 파라미터 없음·`selected=true` | 200, 선별 밖 90개만 경로 오름차순(대소문자 구분 없이), 각 항목에 `selected: false`·`layer`(`test`·`migration`·`doc` 포함)·`role`·`summary`(요청 설명이 있으면 값)·`explainStatus` / 지금처럼 선별 30개(항목에 `selected: true`·`explainStatus` 필드가 더해질 뿐 순서·내용은 그대로). F-26a 이전 분석은 `selected=false`가 빈 배열. 권한·404는 기존 목록 API와 같다. 코드 내용은 주지 않는다 |
| AC2 | 선별 밖 파일 | `GET /api/analyses/{id}/files/{fileId}` | 200, 코드 내용(키 가림 그대로)·`selected: false`·`explainStatus`. 지금까지의 404 `ANALYSIS_001`(F-26a AC8)을 바꾼다. 다른 분석의 파일 id면 지금처럼 404 `ANALYSIS_001` |
| AC3 | 내 DONE 분석의 설명 없는(summary NULL) 선별 밖 파일, 오늘 파일 설명 사용 0회 | `POST /api/analyses/{id}/files/{fileId}/explanation` | 202, 응답은 그 파일(AC2 형식)에 `explainStatus: "PENDING"`. 트랜잭션 커밋 뒤 실행기에서 `FileExplainer`를 그 파일 하나로 1회 호출하고, 성공하면 `role`·`summary`·`whyThisWay`·`commonMisconception`을 저장하고 `DONE`. 다시 조회하면 설명이 보인다. `selected`는 바뀌지 않는다(선별·커버리지 수치에 들어가지 않는다) |
| AC4 | 내 DONE 분석의 선별 파일인데 summary NULL(파이프라인 묶음 실패) | 같은 POST | 202, AC3과 같이 설명을 저장한다. 끝나면 상태 응답·상세의 `explainedFileCount`가 1 늘어난다(F-28a 정의 그대로 "summary가 있는 선별 파일") |
| AC5 | LLM이 두 번 다 형식이 틀리거나 응답하지 못할 때(`FileExplainer`가 빈 목록) / 실행기 큐가 가득 찼을 때 | 설명 작업이 끝나면 | 그 파일 `explainStatus: "FAILED"`, summary는 NULL 그대로. FAILED는 하루 사용량에 세지 않는다. 같은 POST로 다시 요청하면 202(다시 1회로 센다) |
| AC6 | 권한·상태 검사 | 같은 POST | 토큰 없음 401 `AUTH_401` / 없는·삭제된 분석, **공개됐어도 남의 분석** 404 `ANALYSIS_404` (주인만 요청, 존재를 드러내지 않는다) / 그 분석의 파일이 아님 404 `ANALYSIS_001` / 분석이 DONE이 아님 409 `ANALYSIS_009` / 이미 설명이 있음(summary NOT NULL) 409 `ANALYSIS_010`. 모두 LLM을 부르지 않고 사용량에 세지 않는다. 검사 순서는 404 → 409 → 429(AC7) |
| AC7 | 오늘 FAILED가 아닌 내 파일 설명 요청이 20개일 때 / 19개 + FAILED 3개일 때 / 20개가 모두 어제 23:59:59 것일 때 / 시연 계정(F-28a `exempt-emails`) | 같은 POST | 429 `ANALYSIS_011` "오늘 파일 설명 횟수(20회)를 모두 썼습니다. 내일 다시 받을 수 있어요." 상태를 바꾸지 않고 LLM을 부르지 않는다 / 202 / 202 / 한도 100. 세는 기준은 요청 시각 `explain_requested_at`(요청·다시 요청 때 지금 시각)이고 내 분석의 파일 중 `explainStatus`가 PENDING·DONE인 것이다. 분석을 삭제하면 파일 행이 지워져 그 분석의 요청은 사용량에서 빠진다 (reviewer 지적 → 12-03 사용자 선택: 받아들인다. F-28a 면접 질문 다시 만들기와 같은 선택) |
| AC8 | 그 파일이 이미 PENDING일 때 / 같은 파일에 두 요청이 겹칠 때 / 같은 회원이 서로 다른 분석의 파일에 동시에 요청하고 오늘 19회를 썼을 때 | 같은 POST | 202, 지금 상태(PENDING)를 돌려주고 새로 세지도 부르지도 않는다 / 하나만 작업을 시작하고 LLM 호출은 1회 / 하나만 202, 다른 하나는 429 `ANALYSIS_011`. 잠금 순서는 F-28a와 같은 회원(`lockActiveMember`) → 분석(`lockOwnedDetail`)이다 |
| AC9 | 오늘 파일 설명 7회 요청(DONE 6·PENDING 1)·FAILED 2 | `GET /api/users/me/ai-usage` | `items` 세 번째에 `FILE_EXPLANATION`(limit 20, used 7, remaining 13). 순서는 `ANALYSIS`·`INTERVIEW_FEEDBACK`·`FILE_EXPLANATION` |
| AC10 | 파일 설명이 PENDING인 채 서버가 재시작될 때 | 기동 복구(`AnalysisRecovery.recover`) | 그 파일들이 FAILED가 된다 (다른 비동기 작업과 같은 규칙) |
| AC11 | (FE SC-07 파일 탭) DONE 분석의 인덱스 120·선별 30 | 파일 목록 아래를 보면 | 선별 파일 묶음 아래 접힌 **"분석에서 고르지 않은 파일 90개"** 영역(개수는 상세의 `indexedFileCount - fileCount`, null이면 영역 없음). 펼칠 때 처음 한 번 `selected=false`를 불러오고(로딩·빈 목록·에러 + 다시 시도), "경로로 찾기" 입력으로 대소문자 무시 부분 일치 필터, 레이어별 묶음(테스트·마이그레이션·문서 라벨 추가), 설명이 있는 파일엔 "설명 있음" 배지. 항목을 누르면 선별 파일처럼 `select` → route `file` query가 바뀐다. 목록이 길어 상세가 화면 밖에 남지 않게 1024px 이상은 상세를 화면에 붙이고(sticky, 안에서 스크롤), 미만은 목록에서 누른 뒤 상세로 스크롤한다(주소로 바로 연 파일은 그대로, ui-verifier 지적 반영). 375px에서 가로 스크롤이 없다 |
| AC12 | (FE 파일 상세) 내 분석의 설명 없는 파일(선별 밖 또는 선별 실패) / 남의 분석 | 파일을 열면 | 안내("분석 때 설명하지 않은 파일이에요" 또는 기존 "설명을 만들지 못했습니다") + **"AI 설명 받기"** 버튼 + F-28a `AiRemainingNote`("오늘 남은 파일 설명 13/20회") / 안내만, 버튼·남은 횟수 없음. 남은 0회면 버튼 비활성 + "오늘 파일 설명 횟수를 모두 썼어요. 내일 다시 받을 수 있어요." 사용량 조회 실패면 남은 횟수 줄만 숨기고 버튼은 막지 않는다 |
| AC13 | (FE 파일 상세) "AI 설명 받기"를 누름 | 202 / PENDING 중 / DONE이 됨 / FAILED / 409·429 | 버튼 대신 "AI가 이 파일을 설명하는 중이에요…"와 3초 폴링(`usePolling`, 파일을 바꾸거나 화면을 떠나면 멈춤) / 그대로 / 폴링을 멈추고 설명·학습 필드를 보이며 목록 항목의 역할·"설명 있음"을 고친다 / "설명을 만들지 못했어요" + "다시 시도" / 서버 `message`. 202·429·DONE·FAILED 뒤 `aiUsage` store를 한 번 다시 불러온다. 파일을 처음 열 때 이미 PENDING이면 바로 폴링한다 |
| AC14 | (FE SC-04 대시보드) | 사용량 패널을 보면 | F-28a 패널에 **"파일 설명"** 행이 더해진다 (라벨만 추가, 순서는 응답 순서) |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다 (contract-checker, CI가 검사). Swagger Tag: `분석`.

### 3.1 설정 (`application.yml`)

```yaml
ai-limits:
  file-explanation: 20           # 요청 시 파일 설명 하루 한도 (FAILED 제외, F-28b)
```

실행기는 흐름 실행기(`FlowExecutorConfig`)처럼 코드에 고정한다: `FileExplainExecutorConfig` core 2·max 2·queue 20, 가득 차면 그 요청은 FAILED (AC5). 처음 안은 `analysis.file-explain.*` 설정이었으나 다른 실행기와 같게 상수로 둔다 (구현 때 조정).

### 3.2 `GET /api/analyses/{id}/files` (쿼리·필드 추가)

- 쿼리 `selected` (boolean, 기본 `true`). `false`면 선별 밖 파일만, 경로 오름차순
- 권한·에러: 기존 그대로 (401 `AUTH_401`, 404 `ANALYSIS_404`)
- 응답 `200` (항목에 두 필드 추가, 기존 필드 그대로)

```json
[
  {
    "id": 2041,
    "path": "src/test/java/com/example/todo/TodoServiceTest.java",
    "layer": "test",
    "role": null,
    "summary": null,
    "selected": false,
    "explainStatus": null
  },
  {
    "id": 2057,
    "path": "src/main/java/com/example/todo/util/DateFormats.java",
    "layer": "other",
    "role": "날짜를 화면용 문자열로 바꾸는 도우미",
    "summary": "LocalDate를 'yyyy.MM.dd'로 바꾸는 static 메서드만 모은 유틸 클래스예요.",
    "selected": false,
    "explainStatus": "DONE"
  }
]
```

- `layer` allowableValues에 `test`·`migration`·`doc`을 더한다 (F-26a부터 저장되던 값, 선별 밖에서 처음 응답에 나온다)
- `explainStatus`: `null`(요청한 적 없음) | `PENDING` | `DONE` | `FAILED`. 파이프라인이 만든 설명은 `null`이다

### 3.3 `GET /api/analyses/{id}/files/{fileId}` (선별 밖 허용·필드 추가)

- 선별 밖 파일도 200 (AC2). 응답에 `selected`·`explainStatus` 추가, 나머지(코드·학습 필드) 그대로

### 3.4 `POST /api/analyses/{id}/files/{fileId}/explanation`

- 권한: 로그인 + **분석 주인**
- 요청 본문 없음
- 응답 `202`: 3.3 형식의 그 파일 (`explainStatus: "PENDING"`, summary null)

```json
{
  "id": 2041,
  "path": "src/test/java/com/example/todo/TodoServiceTest.java",
  "layer": "test",
  "role": null,
  "content": "class TodoServiceTest { ... }",
  "summary": null,
  "whyThisWay": null,
  "commonMisconception": null,
  "selected": false,
  "explainStatus": "PENDING"
}
```

- 에러 (검사 순서대로)

| 상태 | 코드 | 언제 |
|---|---|---|
| 401 | AUTH_401 | 토큰 없음·만료·탈퇴 회원 |
| 404 | ANALYSIS_404 | 없는·삭제된 분석, 남의 분석(공개여도) |
| 404 | ANALYSIS_001 | 그 분석의 파일이 아님 |
| 409 | ANALYSIS_009 | 분석이 DONE이 아님. "분석이 끝난 뒤에 파일 설명을 요청할 수 있습니다." |
| 409 | ANALYSIS_010 | 이미 설명이 있는 파일. "이미 설명이 있는 파일입니다." |
| 429 | ANALYSIS_011 | 오늘 파일 설명 횟수 소진. "오늘 파일 설명 횟수({limit}회)를 모두 썼습니다. 내일 다시 받을 수 있어요." |

- 이미 PENDING이면 에러가 아니라 202로 지금 상태를 돌려준다 (AC8, 두 번 누름)
- `docs/conventions.md` 3절 `ANALYSIS` 행에 `ANALYSIS_009`·`ANALYSIS_010`·`ANALYSIS_011`을 더한다

### 3.5 `GET /api/users/me/ai-usage` (F-28a, 항목 추가)

```json
{ "kind": "FILE_EXPLANATION", "limit": 20, "used": 7, "remaining": 13 }
```

`kind` enum은 `ANALYSIS`·`INTERVIEW_FEEDBACK`·`FILE_EXPLANATION`·`WRONG_EXPLANATION`이다. `WRONG_EXPLANATION`은 F-28a가 F-31용으로 미리 둔 값이라 세는 쪽이 생길 때까지 `items`에 나오지 않는다 (contract-checker 확인). (12-13: F-31·F-26b2·S-1은 하지 않는다, 기획서 7.9절. UC-1 B6에서 이 값을 지웠다)

## 4. DB 변경

- Flyway: `V30__analysis_file_explain_request.sql` (`node scripts/next-migration.mjs`로 구현 때 다시 확인)

```sql
ALTER TABLE analysis_files
    ADD COLUMN explain_status       VARCHAR(10) NULL COMMENT '요청 시 설명 상태 PENDING·DONE·FAILED. 파이프라인 설명은 NULL (F-28b)',
    ADD COLUMN explain_requested_at DATETIME    NULL COMMENT '요청 시 설명을 마지막으로 요청한 시각 (하루 한도 세기)',
    ADD KEY idx_analysis_files_explain_requested (explain_requested_at);
```

- 하루 사용량: `analysis_files f JOIN analyses a ON a.id = f.analysis_id WHERE a.user_id = ? AND f.explain_requested_at >= 오늘 0시 AND f.explain_status IN ('PENDING','DONE')`. soft delete(`deleted_at`)만 된 분석은 세지만, 실제 삭제는 `analysis_files` 행을 지우므로 그 분석의 요청은 빠진다 (AC7, 받아들임)
- 사용 테이블: `analysis_files`(selected·summary·role·학습 필드·content), `analyses`(user_id·status·level·overview·deleted_at), `users`(잠금)
- 03 ERD·`Schema.sql`의 `analysis_files`에 두 열 (Schema.sql은 `/progress`가 생성)

## 5. BE 구조

| 클래스 | 역할 |
|---|---|
| `analysis.usage.AiLimitKind` | `FILE_EXPLANATION` 추가 |
| `analysis.usage.AiLimitProperties` | `fileExplanation` (기본 20) |
| `analysis.usage.FileExplanationUsageCounter` | `AnalysisMapper.countFileExplainSince(userId, since)` |
| `analysis.usage.AiUsageService` | `checkAvailable(user, FILE_EXPLANATION)` → `ANALYSIS_011` |
| `analysis.explain.FileExplainRequestService` | `request(userId, analysisId, fileId)`: `lockActiveMember` → `lockOwnedDetail`(남의 분석 404) → 파일 조회(`ANALYSIS_001`) → DONE 아님 409 → summary 있음 409 → PENDING이면 그대로 반환 → `checkAvailable` → `explain_status='PENDING'`, `explain_requested_at=now`, 이벤트 발행. `markDone`·`markFailed`(PENDING일 때만 바꿈)·`failInterrupted` |
| `analysis.explain.FileExplainLauncher` | `@TransactionalEventListener(AFTER_COMMIT)` → 전용 실행기, 거절이면 `markFailed` (FlowLauncher 패턴) |
| `analysis.explain.FileExplainJob` | 트랜잭션 밖에서 파일·분석(level·projectName·overview.summary)을 읽고 `FileExplainer.explain(analysis, summary, List.of(file))`, 결과가 있으면 `markDone`(설명 4필드 저장), 비면 `markFailed` |
| `AnalysisController` | `GET files`에 `selected` 쿼리, `POST files/{fileId}/explanation` |
| `AnalysisRecovery` | PENDING 파일 설명 → FAILED |

- `AnalysisMapper.findFile`의 `selected = TRUE` 조건을 뺀다. `findFileSummaries`에 `selected` 인자를 받는다. 파이프라인·개념·퀴즈·흐름이 쓰는 `findFiles`(선별만)는 그대로다.
- `FileExplainer`·프롬프트·스키마는 바꾸지 않는다 (묶음 크기 1). LLM 사용 기록(NF-07)은 기존 `LlmStage.FILE`로 남는다.

## 6. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-07 `/analyses/:id?tab=files&file=…` (`AnalysisDetailView.vue` → `AnalysisFilesTab.vue`), SC-04 대시보드 패널 |
| 컴포넌트 | `AnalysisFilesTab.vue`에 접는 영역·필터(AC11)와 상세의 설명 요청 영역(AC12·AC13). 길어지면 새 `components/analysis/UnselectedFileList.vue`·`FileExplainRequest.vue`로 나눈다. `AiRemainingNote`(F-28a) 재사용. 주인 여부는 상세의 기존 `mine`을 prop으로 받는다 |
| store | `stores/aiUsage.js` 그대로 (`FILE_EXPLANATION` 종류만 더 쓴다) |
| API 함수 | `src/api/analyses.js`의 `fetchAnalysisFiles(id, { selected })`(쿼리 추가, 기본 호출은 그대로), 새 `requestFileExplanation(id, fileId)` |
| 유틸 | `utils/layers.js`에 `test`·`migration`·`doc` 라벨(테스트·마이그레이션·문서)과 순서(맨 뒤) |
| 상태별 UI | 2절 AC11~AC14. Tailwind 토큰, 라이트·다크, 375px |

## 7. LLM

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | `FILE` (파이프라인 밖, 사용자 요청 시. 새 단계 없음) |
| 프롬프트 파일 | 기존 `backend/src/main/resources/prompts/file/{beginner,junior,senior}.md` (분석 요청 때의 수준) |
| 입력 | 프로젝트 이름, 개요 요약(`overview.summary`, 없으면 빈 문자열), 파일 1개(`maxFileChars`로 자름) |
| 출력 JSON 스키마 | 기존 `llm-schemas/file.json` (`files[].no·role·explanation·whyThisWay·commonMisconception`) |
| Mock fixture | 기존 FILE 단계 mock 그대로 (묶음 크기 1에서 `no: 1`을 돌려주는지 테스트로 확인) |
| 캐시·재사용 | 저장된 설명은 다시 부르지 않는다(409). P-1b 증분 재분석의 설명 복사는 선별 파일만이라 선별 밖 요청 설명은 다음 버전으로 옮기지 않는다 (9절) |

## 8. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1, AC2 | `analysis/AnalysisResultApiTest#F28b_AC1_*`·`F28b_AC2_*` (selected=false 정렬·layer, 기본값 회귀, F-26a 이전 빈 배열), `AnalysisPublicViewApiTest#F28b_AC1_*` (남의 공개 분석 조회 200·비공개 404) + 기존 `AnalysisResultApiTest#F26a_AC8_선별되지_않은_파일_상세는_404`를 F-28b AC2 기대(200)로 바꾼다 | MockMvc 통합 (Testcontainers MySQL, mock LLM) |
| AC3~AC6 | `analysis/FileExplainRequestApiTest#AC3~AC6_*` (작업은 가짜: 202·PENDING·작업 1회, 다시 요청, 401·404·409·LLM 0회), `analysis/FileExplainJobTest#AC3~AC5_*` (mock LLM으로 저장·DONE, explainedFileCount +1, 형식 오류·LLM 실패 FAILED), `analysis/FileExplainQueueFullTest#AC5_*` (실행기 거절 → 커밋 뒤 FAILED 저장), `analysis/explain/FileExplainLauncherTest` (단위) | 통합·단위 |
| AC7, AC8, AC9 | `analysis/FileExplainRequestApiTest#AC7~AC9_*` (실제 DELETE 뒤 사용량에서 빠짐, 20개 429·상태 그대로, FAILED 제외, 어제 경계, exempt 100, PENDING 재요청 202·호출 0, 같은 파일 두 스레드 호출 1회, 서로 다른 분석 두 스레드 202 1·429 1, ai-usage 세 번째 항목) | 통합 |
| AC10 | `analysis/FileExplainJobTest#AC10_*` (`AnalysisRecovery.recover()`) | 통합 |
| AC11 | `components/analysis/__tests__/AnalysisFilesTab.spec.js` (접힘·처음 펼칠 때 1회 조회, 필터, 레이어 라벨, 설명 있음 배지, 에러·다시 시도, null 개수면 영역 없음) | Vitest |
| AC12, AC13 | 같은 파일 또는 `FileExplainRequest.spec.js` (주인/남, 남은 13·0, 조회 실패 숨김, 202 → 폴링 → DONE 반영·목록 갱신, FAILED 다시 시도, 409·429 메시지, 처음부터 PENDING이면 폴링, aiUsage refresh) | Vitest (fake timers) |
| AC14 | `components/usage/__tests__/AiUsagePanel.spec.js` (파일 설명 라벨) | Vitest |
| AC11~AC14 화면 | ui-verifier (SC-07 파일 탭 펼침·필터·요청 전/중/후, SC-04 패널, 1280·375px, 라이트·다크) | Playwright |

## 9. 범위 밖

- 선별 밖 파일을 개념 추출·퀴즈·흐름·구조 탭에 넣기, 요청 설명을 다시 선별로 바꾸기 (선별·커버리지 정의는 F-26a 그대로)
- 여러 파일을 한 번에 설명 요청(묶음), 이미 있는 설명을 다시 만들기, 설명 수준을 바꿔 다시 받기
- P-1b 다음 버전 분석으로 선별 밖 요청 설명 복사 (`copyExplanations`는 선별 파일만)
- 남(공개 분석을 보는 사람)의 설명 요청 (12-03 사용자 선택: 주인만)
- 상한으로 인덱스에서 버린 파일(`dropped_files`)은 저장되지 않아 목록에 없다
- F-33 RAG 질문(선별 밖 파일 내용 검색)
- 헤더 사용량 표시, 관리자 LLM 사용량 화면 (F-28a 범위 밖 그대로)

## 10. 결정 필요

- 없음 (12-03 사용자 선택: 요청은 분석 주인만, 하루 한도 기본 20회, 선별됐지만 설명이 실패한 파일도 같은 요청 허용, 비동기 202 + 폴링)

## 11. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/F-28b-unselected-file-explain` (만들어 둠, 첫 커밋은 F-28a 스크린샷)
- [x] Flyway `V30__analysis_file_explain_request.sql`
- [x] AC별 테스트 작성 (BE 21건·FE 19건. 구현과 함께 써서 red를 따로 보지 않았다)
- [x] BE 구현 (green, 관련 60개)
- [x] FE 구현 (green, 전체 1,734개)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신, conventions 3절 `ANALYSIS_009~011`
- [x] contract-checker 통과 (설명 문구 3건 반영)
- [x] ui-verifier 통과 (2회, 1280·375·다크, 콘솔 에러 0. 상세 sticky·모바일 상세 스크롤 반영)
- [x] reviewer 지적 사항 반영 (반드시 3: markFailed REQUIRES_NEW·삭제 시 사용량 문서화·openapi 재생성, 권장 5: 폴링 404 멈춤·라이브 영역·ERD·F-26a spec·spec 8절)
- [x] 산출물 반영 (화면 설계서 SC-07 파일 탭·SC-04 + 스크린샷, 요구사항 정의서 F-28b·NF-07, ERD `analysis_files` 두 열·V30, CODEOWNERS는 새 파일이 기존 A 경로라 변경 없음)
- [x] PR CI 초록 (Codex 2회: P2 2건 반영, COMPLETE `7e63940`)
- [x] 상태 DONE (PR 머지 전 마지막 커밋, 로드맵 F-28b 12/04~12/05 → 12/03~12/04)
