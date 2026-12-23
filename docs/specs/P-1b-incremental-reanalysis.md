# P-1b 증분 재분석·이번 버전에서 바뀐 부분

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #295) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | P-1b (로드맵 트랙 1, 12/01~12/04 계획 → 12/01 완료, 의존 P-1a) |
| 우선순위 | T1 (기획서 7.4b. 12/08 중간 점검에서 T0 80% 미만이면 T2로 내릴 마지막 순서) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | ⑥ 분석 관리, ⑬ AI 활용 알고리즘 (LLM 호출을 바뀐 파일로 줄임) |
| 의존 spec | P-1a 프로젝트·버전 (DONE), F-06 개요·파일 설명, F-08 개념 추출, F-14 퀴즈, F-26a 선별, F-27 간이 모드(liteMode), I-1a 면접 준비, L-1a 재실행 |
| 관련 이슈 | 없음 (#260 P-1a 결정 기록은 이 브랜치 첫 커밋에서 처리, PR에 `Closes #260`) |
| 승인 | 김동환 2026-11-30 |

## 1. 목적

P-1a로 같은 저장소의 분석이 프로젝트 → 버전으로 묶였지만, 새 버전 분석은 여전히 **처음부터 전체**를 LLM으로 설명한다. 커밋 몇 개를 더한 프로젝트도 파일 설명 묶음 호출을 모두 다시 쓰고, 사용자는 새 분석에서 무엇이 바뀌었는지 찾을 수 없다 (문제 1·5·7, 기획서 7.4a P-1, 결정로그 11-26).
P-1b는 같은 프로젝트·같은 수준의 이전 분석과 **파일 해시를 비교**해 바뀐·새 파일만 설명을 다시 만들고, 안 바뀐 파일의 설명·개념 연결은 복사한다. 분석 상세에 **"바뀐 부분" 탭**을 두어 새로 생긴·바뀐·지워진 파일과 이번 버전에서 새로 연결된 개념 카드를 보여 주고, 면접 예상 질문이 바뀐 부분도 묻게 한다.

시나리오: 주니어 팀원이 `todo-app` v1(JUNIOR)을 분석했다 → 로그인 기능 커밋을 푸시하고 "최신 커밋 분석"으로 v2(JUNIOR)를 요청한다 → 선별 30개 중 바뀐·새 파일 5개만 설명을 새로 만들고 25개는 v1 설명을 이어받는다 → 분석 상세 "바뀐 부분" 탭에서 `JwtProvider.java`(새 파일)와 새 개념 카드 "JWT"를 보고 학습한다 → 면접 준비에서 "로그인 토큰을 어떻게 검증하나요?"라는 질문을 받는다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_같은_프로젝트_같은_수준의_최근_완료_분석을_기준으로_고른다()`
> "기준 분석" = 이번 분석이 비교·복사에 쓰는 이전 분석. LLM 호출 수는 mock 프로필에서 `llm_usage_logs`의 stage별 행 수로 센다.

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 같은 프로젝트에 같은 수준의 분석들이 있을 때 | 새 분석이 SELECTING에서 인덱스를 저장하면 | 기준 분석을 고른다: 같은 `project_id`·같은 `level`·`status=DONE`·삭제 안 됨·**간이 모드가 아님**(성공한 Ollama 호출 없음)·이 분석보다 id가 작고 버전 번호가 이 분석 버전 이하인 것 중 버전 번호가 가장 크고, 같으면 id가 가장 큰 것. `analyses.base_analysis_id`·`base_version_id`에 남긴다. 다른 수준·삭제한·실패한·간이 모드 분석만 있거나 프로젝트의 첫 분석이면 기준이 없고(둘 다 NULL), 그 분석은 **지금과 똑같이 전체 분석**한다 |
| AC2 | 기준 분석이 있을 때 | 인덱스를 저장하면 | 새 인덱스의 파일마다(선별 여부와 무관) 같은 경로의 기준 파일과 `content_hash`(키를 가린 저장 원문의 SHA-256, 소문자 hex 64자)를 비교해 `change_type`을 `ADDED`(기준에 경로 없음)·`MODIFIED`(해시 다름)·`UNCHANGED`로 저장한다. 기준에만 있는 경로는 지워진 파일로 `analyses.removed_files`(개수)와 `removed_paths`(경로 오름차순 최대 200개)에 남긴다. 기준이 없으면 `change_type`은 NULL, 두 열도 NULL이다 |
| AC3 | 기준 분석이 있을 때 | EXPLAINING에서 파일을 설명하면 | 선별 파일 중 **`UNCHANGED`이고 기준 파일도 선별되어 설명(`summary`)이 있는 것**은 기준 파일의 `role`·`summary`를 복사하고 `explanation_reused=TRUE`로 둔다. 나머지 선별 파일(새·바뀜·기준에서 미선별·기준 설명 없음)만 6개 묶음으로 LLM 설명을 만든다. 예: 선별 30개 중 복사 25개면 `file` 호출은 1번(5개)이다. 복사할 파일이 0개면 지금과 같다. **개요는 늘 새로 만든다** (`overview` 1번) |
| AC4 | 기준 분석이 있을 때 | EXTRACTING에서 개념을 연결하면 | 기준 분석의 연결 중 `file_id`가 이번 분석에서 `UNCHANGED`인 파일(같은 경로)을 가리키는 것은 이번 파일 id로 바꿔 `line_hint`·`context_note`와 함께 복사한다. 개념 추출 LLM은 **AC3에서 새로 설명한 파일만** 입력으로 1번 부르고, 그런 파일이 없으면 부르지 않는다. 합칠 때 추출 결과를 먼저 두고 복사한 연결로 채워 `concept.max-links`(15)를 넘기지 않는다 (같은 개념이면 추출 결과를 쓴다). 기준 분석에 연결되지 않았던 개념은 `analysis_concepts.new_in_version=TRUE`, 있던 개념은 FALSE, 기준이 없으면 NULL이다. **기준 분석에 개념 연결이 하나도 없으면(그 분석의 추출 실패 등) 기준이 없는 것처럼 전체 파일로 추출하고 `new_in_version`은 NULL이다** (#294, 12-03. 설명 복사(AC3)는 그대로) |
| AC5 | 기준 분석이 있을 때 | QUIZ 단계와 이후 요청 시 생성을 하면 | 퀴즈는 지금처럼 이번 분석의 개념 전체로 **새로 만든다** (복사하지 않는다). 실행 흐름(F-07)은 지금처럼 요청할 때 이번 분석으로 새로 만든다. 학습 기록(카드·복습·오답)은 개념 기준이라 바꾸지 않는다 |
| AC6 | 기준 분석이 SELECTING 뒤 EXPLAINING·EXTRACTING 전에 삭제되면 | 복사하려 할 때 | 복사할 기준 행이 없으므로 그 파일·연결은 AC3·AC4의 "나머지"처럼 LLM으로 만든다. 기준 연결을 알 수 없으므로 `new_in_version`은 NULL이다. 분석은 실패하지 않는다. 이미 저장한 `change_type`·지워진 파일 기록·`base_analysis_id`는 그대로 둔다 (분석 삭제는 soft delete라 FK가 비우지 않는다. AC8은 기준의 `deleted_at`을 보고 `analysisId`를 null로 준다) |
| AC7 | V20 마이그레이션 전에 `analysis_files` 행이 있으면 | 마이그레이션을 적용할 때 | 모든 행의 `content_hash`가 `SHA2(content, 256)`(STORED 생성 열, NOT NULL)으로 채워지고 이후 INSERT도 자동으로 계산된다. 이 값은 Java가 같은 원문(UTF-8)으로 계산한 값과 같다. 기존 분석의 `change_type`·`new_in_version`·기준 열은 NULL이다 |
| AC8 | 내 DONE 분석에 기준이 있을 때 | `GET /api/analyses/{id}/changes`를 부르면 | 200과 3절 응답: 기준 버전(번호·커밋·기준 분석 id, 기준 분석이 지금 삭제됐으면 `analysisId: null`), 개수 요약(새·바뀜·지워짐·안 바뀜, 설명 복사·새로 만듦), `ADDED`·`MODIFIED` 파일 목록(선별 파일 먼저 중요도 내림차순, 그다음 경로 오름차순, 파일 id·역할 포함), 지워진 경로, 새 개념 카드(`new_in_version=TRUE`, 숨김·삭제 카드는 뺀다) |
| AC9 | 기준이 없는 분석 / DONE이 아닌 분석 / 남의 분석·없는 분석 | `GET /changes`를 부르면 | 기준 없음 → 200, `base: null`, 개수 0, 빈 목록. DONE이 아님 → 409 `CHANGES_409`. 남의 분석(공개·팀 공유여도)·없음·삭제 → 404 `ANALYSIS_404` (면접 준비와 같은 주인 전용) |
| AC10 | 기준이 있는 분석에서 | 면접 질문을 만들면 (I-1a `POST /interview`, 다시 만들기 포함) | 프롬프트의 "이번 버전에서 바뀐 파일" 절에 `ADDED`·`MODIFIED`인 선별 파일(중요도 내림차순 최대 20개, `경로 (새 파일|바뀜)`)을 넣고, 규칙 "바뀐 파일이 있으면 1~2문항은 그 파일을 근거로 묻는다"를 따르게 한다. 기준이 없거나 바뀐 선별 파일이 없으면 그 절은 "없음"이다. 응답 스키마·검증·문항 수는 I-1a 그대로다 |
| AC11 | `GET /api/analyses/{id}` | 분석 상세를 조회하면 | `baseVersionNumber`(기준 버전 번호, 없으면 null)가 있다. 공개·팀 공유 조회에도 같은 값을 준다 (번호만이라 내용이 드러나지 않는다) |
| AC12 | 분석 주인이 FE에서 DONE 분석 상세를 열고 `baseVersionNumber`가 있으면 | "바뀐 부분" 탭(`?tab=changes`)을 누르면 | 머리에 "v{기준}과(와) 비교 · 새 파일 n · 바뀐 파일 n · 지워진 파일 n · 설명 n개 이어받음"(조사는 번호 끝자리 받침에 맞춤: v2와·v3과)을 보고, 새·바뀐 파일 목록(배지 "새 파일"·"바뀜", 역할, 미선별은 "설명 대상 아님")을 누르면 `?tab=files&file=<id>`로 가고, 새 개념 카드를 누르면 카드 상세로 간다. 지워진 파일은 접힌 목록이다. 로딩·에러·"바뀐 파일이 없어요"를 표시한다. 주인이 아니거나 `baseVersionNumber`가 null이면 탭이 없다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다 (contract-checker, CI가 검사). Swagger Tag: `분석`.

### `GET /api/analyses/{id}/changes` (새로)

- 권한: 로그인 필요, 분석 주인만
- 응답 `200`

```json
{
  "base": {
    "analysisId": 120,
    "versionId": 30,
    "versionNumber": 1,
    "commitSha": "9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182",
    "commitMessage": "feat: 할 일 목록",
    "committedAt": "2026-11-27T09:40:00+09:00"
  },
  "summary": {
    "added": 3,
    "modified": 2,
    "removed": 1,
    "unchanged": 112,
    "reusedExplanations": 25,
    "newExplanations": 5
  },
  "files": [
    { "fileId": 9012, "path": "src/main/java/com/octo/todo/auth/JwtProvider.java", "change": "ADDED", "selected": true, "explanationReused": false, "role": "JWT 발급·검증" },
    { "fileId": 9007, "path": "src/main/java/com/octo/todo/config/SecurityConfig.java", "change": "MODIFIED", "selected": true, "explanationReused": false, "role": "보안 필터 체인 설정" },
    { "fileId": 9040, "path": "src/test/java/com/octo/todo/auth/JwtProviderTest.java", "change": "ADDED", "selected": false, "explanationReused": false, "role": null }
  ],
  "removedPaths": ["src/main/java/com/octo/todo/auth/SessionLoginFilter.java"],
  "removedPathsTruncated": false,
  "newConcepts": [
    { "conceptId": 41, "name": "JWT", "category": "security", "fileId": 9012, "lineHint": "L12-L40", "contextNote": "로그인 성공 시 토큰을 발급한다" }
  ]
}
```

- `base: null`이면 `summary`의 값은 모두 0, 목록은 모두 빈 배열, `removedPathsTruncated: false`.
- `summary.removed`는 실제 개수(`removed_files`), `removedPaths`는 최대 200개라 `removedPathsTruncated`로 잘림을 알린다.
- `files`는 `ADDED`·`MODIFIED`만. 선별 파일 먼저 중요도 내림차순, 그다음 경로 오름차순. 미선별은 `role: null`.
- 에러

| 상태 | 코드 | 언제 |
|---|---|---|
| 401 | AUTH_401 | 로그인 안 함 |
| 404 | ANALYSIS_404 | 없음·삭제·남의 분석 |
| 409 | CHANGES_409 | DONE이 아님 ("분석이 끝난 뒤에 바뀐 부분을 볼 수 있습니다.") |

### 기존 응답에 붙는 필드

- `GET /api/analyses/{id}`: `"baseVersionNumber": 1` (없으면 null)

## 4. DB 변경

- Flyway: `V20__incremental_reanalysis.sql` (`node scripts/next-migration.mjs`로 구현 직전에 다시 확인)

```sql
ALTER TABLE analysis_files
    ADD COLUMN content_hash        CHAR(64) AS (SHA2(content, 256)) STORED NOT NULL COMMENT '저장 원문(키 가림)의 SHA-256 hex (P-1b)' AFTER content,
    ADD COLUMN change_type         VARCHAR(10) NULL COMMENT 'ADDED·MODIFIED·UNCHANGED. 기준 분석이 없으면 NULL',
    ADD COLUMN explanation_reused  BOOLEAN     NOT NULL DEFAULT FALSE COMMENT '기준 분석 설명을 복사함';
-- 생성 열이라 기존 행이 바로 채워지고, 파이프라인·테스트의 INSERT가 해시를 몰라도 된다 (구현 메모 11-30: 테스트 INSERT 18곳을 고치지 않으려고 UPDATE 백필 대신 생성 열)

ALTER TABLE analyses
    ADD COLUMN base_analysis_id BIGINT NULL COMMENT '비교·복사에 쓴 이전 분석 (P-1b)',
    ADD COLUMN base_version_id  BIGINT NULL,
    ADD COLUMN removed_files    INT    NULL COMMENT '기준에만 있던 파일 수',
    ADD COLUMN removed_paths    JSON   NULL COMMENT '그 경로 최대 200개 (문자열 배열)',
    ADD CONSTRAINT fk_analyses_base_analysis FOREIGN KEY (base_analysis_id) REFERENCES analyses (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_analyses_base_version  FOREIGN KEY (base_version_id)  REFERENCES project_versions (id) ON DELETE SET NULL;

ALTER TABLE analysis_concepts
    ADD COLUMN new_in_version BOOLEAN NULL COMMENT '기준 분석에 없던 개념. 기준이 없으면 NULL (P-1b)';
```

- 기준 찾기 인덱스: 기존 `(project_id, created_at)`으로 충분하다 (프로젝트당 분석 수가 적다). 기준 파일은 `idx_analysis_files_analysis`로 읽는다.
- 트랜잭션: 기준 선택·`change_type`·지워진 파일 저장은 SELECTING의 `saveFiles` 트랜잭션 안에서 한다. 설명·연결 복사는 LLM 호출 전 짧은 트랜잭션이고, LLM은 트랜잭션 밖이다. 기준 행은 잠그지 않는다 (삭제되면 AC6).
- soft delete(F-19)는 `analysis_files`·`analysis_concepts`를 지우므로, 비교 결과는 이번 분석 행에만 의존하게 저장한다 (기준이 나중에 지워져도 AC8이 동작).
- 경로 비교 (PR 전 리뷰): `path` 열 콜레이션(`utf8mb4_0900_ai_ci`)은 대소문자를 무시하므로 설명·연결 복사 조인은 `COLLATE utf8mb4_bin`과 해시 일치로 비교한다 (`compare()`의 HashMap과 같은 기준. `Foo.java`·`foo.java`가 함께 있으면 PK 충돌로 분석이 실패했다).
- AC6 늦은 삭제 (PR 전 리뷰·Codex): 복사할 기준 연결과 기준 개념 id는 개념 추출 LLM을 부르기 **전에** 한 읽기 트랜잭션으로 읽어 두고(`VersionCompareService.findBaseLinks` → `BaseLinks`), 저장할 때 그 내용으로 복사·`new_in_version`을 판정한다. 추출을 기다리는 동안 기준이 삭제돼도 안 바뀐 파일의 연결을 잃지 않는다. 설명을 복사한 뒤 추출 전에 이미 삭제됐으면 읽을 연결이 없으므로 개념 추출 입력을 전체 파일로 하고 `new_in_version`은 NULL이다.
- AC10 코드 예산 (Codex): 질문 근거는 코드를 넣은 파일에서만 받으므로, 면접 입력의 코드 예산(24,000자)은 "이번 버전에서 바뀐 파일"을 먼저 채우고 남은 자리를 파일 번호 순서로 채운다 (`InterviewPrompts.input(..., priorityPaths)`). 코드 블록은 파일 번호 순서로 둔다.
- 사용 테이블: `analyses`, `analysis_files`, `analysis_concepts`, `project_versions`, `llm_usage_logs`(간이 모드 판정)
- 산출물: `docs/산출물/03-ERD.md`에 열·FK 추가 (같은 PR)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 기존 `/analyses/:id` (`AnalysisDetailView.vue`)에 탭 `changes` "바뀐 부분" 추가. 주인 전용 탭(`OWNER_TABS`)이고 `analysis.baseVersionNumber`가 있을 때만 보인다. 위치는 "개요" 다음 |
| 컴포넌트 | `components/analysis/AnalysisChangesTab.vue` (요약 줄, 새·바뀐 파일 목록, 새 개념 카드, 접힌 지워진 파일) |
| API 함수 | `src/api/analyses.js` `fetchAnalysisChanges(id, { signal })` |
| 늦은 응답 | `useLatestRequest`(V-4)로 불러오고 탭을 처음 열 때 1회 조회 |
| 상태별 UI | 로딩 / 에러(다시 시도) / 바뀐 파일 없음("v{n}과(와) 내용이 같아요. 설명 n개를 모두 이어받았어요") / `removedPathsTruncated`면 "외 n개" |
| 산출물 | `docs/산출물/06-화면설계서.md` SC-07 분석 결과에 "바뀐 부분" 탭 행과 스크린샷 (같은 PR) |

스타일은 F-29 공통 토큰·컴포넌트만 쓴다. 새 파일·바뀜 배지는 `BaseBadge`, 상태는 `AsyncState`·`EmptyState`를 쓴다.

## 6. LLM (AI 기능만)

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | `file`(바뀐·새 선별 파일만), `concept`(새로 설명한 파일만, 없으면 호출 없음), `overview`·`quiz`는 지금 그대로, `interview`는 프롬프트에 절 하나 추가 |
| 프롬프트 파일 | `prompts/interview/{beginner,junior,senior}.md`에 `{{changedFiles}}` 절과 규칙 한 줄 추가. `file`·`concept` 프롬프트는 바꾸지 않는다 (입력 파일 수만 줄어든다) |
| 입력 | 면접: AC10 목록. 개념: 새로 설명한 선별 파일만 (`ConceptPrompts.input`에 넘기는 목록을 줄인다. 카탈로그는 그대로) |
| 출력 JSON 스키마 | 바꾸지 않는다 (`llm-schemas/*.json` 그대로) |
| Mock fixture | 바꾸지 않는다. 테스트는 `llm_usage_logs` 행 수와 MockLlmClient가 받은 프롬프트(면접 `changedFiles` 절)로 검증한다 |
| 캐시·재사용 | 이 기능 자체가 재사용이다: 같은 프로젝트·같은 수준·간이 모드 아님인 기준 분석의 파일 설명·개념 연결을 해시가 같은 파일에 한해 복사한다 (AC1~AC4). 수준이 다르면 복사하지 않는다 (설명이 수준별이다) |

면접 프롬프트에 넣을 절 (세 수준 공통 문구):

```markdown
## 이번 버전에서 바뀐 파일
{{changedFiles}}

(규칙) 위 목록이 "없음"이 아니면 질문 중 1~2개는 이 파일들을 근거(evidence)로 삼아 이번 버전에서 바뀐 부분을 묻는다.
```

실제 LLM 품질(바뀐 부분 질문이 실제로 나오는지)은 사람이 요청할 때 `prompt-evaluator`로 확인한다 (규칙 6).

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1, AC2 | `analysis/version/BaseAnalysisSelectionTest#AC1_…`·`#AC2_…` (같은·다른 수준, 삭제·실패·간이 모드 기준 제외, 경로 비교·지워진 경로 200개 자르기) | 통합 (Testcontainers) |
| AC3, AC4, AC5 | `analysis/version/IncrementalPipelineTest#AC3_…`~`#AC5_…` (v1 → 파일 일부 바꾼 v2 ZIP으로 파이프라인 실행, `llm_usage_logs` stage별 행 수, 복사한 `summary`·연결·`new_in_version`, 퀴즈 새로 생성) | 통합 |
| AC6 | `IncrementalPipelineTest#AC6_…` (SELECTING 뒤 기준 분석 soft delete → 전체 설명) | 통합 |
| AC7 | `analysis/version/ContentHashMigrationTest` (Flyway target 19 → 행 넣기 → 20, Java SHA-256과 비교, 한글 포함 원문) | Testcontainers |
| AC8, AC9, AC11 | `analysis/version/AnalysisChangesControllerTest#AC8_…`·`#AC9_…`, `AnalysisControllerTest#AC11_…` | MockMvc 통합 |
| AC10 | `interview/InterviewChangedFilesTest#AC10_…` (MockLlmClient가 받은 프롬프트에 바뀐 경로·"없음") | 통합 |
| AC12 | `components/analysis/__tests__/AnalysisChangesTab.spec.js`, `views/__tests__/AnalysisDetailView.spec.js`(탭 노출 조건), `api/__tests__/analyses.spec.js` | Vitest |
| 화면 | ui-verifier + Chrome 로그인 상태 `/analyses/:id?tab=changes` (데스크톱·모바일) | 화면 점검 |

## 8. 범위 밖

- **파일 원문 해시 공유 저장**(같은 내용을 한 번만 저장하는 `file_blobs`): 해시 열만 넣고 저장 구조는 바꾸지 않는다 → #293 (T2 follow-up)
- 바뀐 파일의 **줄 단위 diff** 보기 (이전 원문을 남겨야 한다)
- 퀴즈 문항 부분 교체·새 개념 우선 출제, 실행 흐름 복사 (기획 "퀴즈는 새로, 흐름은 요청 시")
- 다른 수준 분석의 설명 복사, 같은 커밋·같은 수준 중복 분석 막기 (P-1a 8절 그대로)
- 팀원이 같은 버전·수준 분석을 공유하기, 팀원에게 "바뀐 부분" 탭 보이기 → 12-02 T-1a에서 하지 않기로 함 (팀원이 각자 분석하므로 각자 자기 "바뀐 부분"을 본다)
- 프로젝트 화면(SC-26)에 버전별 바뀐 파일 수 표시, 기준 분석을 사용자가 고르기

## 9. 결정 필요

- 없음 (11-30 사용자 선택: 바뀐 부분은 파일·개념 단위, 해시 열만·공유 저장 미룸, 면접 프롬프트에 바뀐 파일 넣기)

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/P-1b-incremental-reanalysis`
- [x] Flyway `V20__incremental_reanalysis.sql` + 해시 백필 테스트 (AC7 ✅)
- [x] AC별 실패 테스트 작성 (red 확인) — AC7·1·2·3·6·4·5·8·9·11·10 ✅, AC12는 컴포넌트를 먼저 쓰고 테스트로 검증
- [x] BE 구현 (green): 해시·기준 선택·비교(AC1·2·7 ✅) → 설명 복사(AC3·6 ✅) → 개념 복사·추출 축소(AC4·5 ✅) → 변경 API·상세 필드(AC8·9·11 ✅) → 면접 프롬프트(AC10 ✅) (BE 끝)
- [x] FE 구현 (green): "바뀐 부분" 탭 (AC12 ✅)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신
- [x] contract-checker 통과 (낮음 2건: change enum을 ADDED·MODIFIED로 좁힘, base nullable 표현은 #259 → 12-01 `anyOf [$ref, null]`로 해결)
- [x] ui-verifier 통과 (데스크톱·모바일) — 로컬 BE에서 ZIP v1→v2 실제 증분 분석, `/analyses/:id?tab=changes`·탭 노출·기준 없는 v1 문제 0건
- [x] reviewer 지적 사항 반영 (경로 대소문자 구분 복사·AC6 늦은 삭제·조사·AC1 테스트, 권장 C는 #294) + Codex 1회차 P1 2건 (추출 전 기준 연결 읽어 두기, 면접 코드 예산에 바뀐 파일 먼저) → 2회차 COMPLETE
- [x] 산출물 반영 (ERD 03 ✅, 화면 설계서 06 SC-07 행 ✅·스크린샷 `SC-07-changes-*` ✅, 요구사항 정의서 01 P-1b 행 ✅, 08 AI 활용 호출 절감 ✅)
- [x] PR CI 초록 (PR #295)
- [x] 상태 DONE (PR #295, 완료 표시 커밋)
