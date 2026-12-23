# UC-2 퀴즈 신뢰: 근거 인용·검수 강화·보기 길이 균형·문항 신고

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #508) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | UC-2 (로드맵 트랙 6 사용자점검, 12/15~12/16) |
| 우선순위 | 동결 예외 (12-13 사용자 점검, 기획서 7.9절) |
| 영역 오너 | A 김동환 (퀴즈·프롬프트·학습 루프. 관리자 라우트 `router/routes/analysis.js`는 A 파일, `UserStatsMapper.xml`은 공통 → PR에서 김준섭 @멘션) |
| 관련 필수 요구사항 | AI 퀴즈(F-14), 오답 노트·복습(L-1b·L-1c), 관리자 기능 |
| 의존 spec | F-14 퀴즈, F-27b 정답 유일 점검, WP-7 AC18·AC19 문항 유형·숨김, WP-6 F4 설명 신고, EV-3 v3 재평가 |
| 관련 이슈 | #485 (구현 PR `Closes #485`) |
| 승인 | 김동환 2026-12-14 ("uc-2, uc-3를 머지전까지 진행해" — 점검 문서 4절 UC-2 항목을 범위로 하고, 결정이 필요한 곳은 1.1절 기본값으로 진행. UC-6 승인과 같은 방식) |

## 1. 목적

12-13 사용자 점검(`docs/점검/2026-12-13-사용자점검.md` 3.1절)에서 퀴즈의 신뢰 문제를 찾았다.
- O/X 문항의 정답이 원문과 반대였고, 해설은 코드에 없는 `status(201)`을 지어냈다. 검수(QUIZ_CHECK)에 해설·근거가 넘어가지 않고 결정적 근거 검증이 없다.
- 객관식 7개 중 5개가 가장 긴 보기가 정답이었다.
- 학습자가 틀린 문항을 알릴 방법이 없다 (설명 문단 신고만 있다).

이번 묶음은 퀴즈 생성 입력·응답 검증·검수 프롬프트와 문항 신고·관리자 처리를 고친다. 입력 순서·파일당 상한(Q1~Q3)은 UC-3이 맡는다.

### 1.1 정한 것 (12-14 기본값)

1. **Q9 근거 인용**: 문항마다 `evidence: {fileNo, quote}`가 필수다.
   - `fileNo`는 이번 프롬프트 코드 구획의 파일 번호, `quote`는 그 파일에서 그대로 옮긴 1~5줄(5~300자)이다.
   - 비교는 모델이 본 원문(잘린 뒤 내용)에 대해 한다. 줄 앞 번호(`12: `)를 떼고, 공백 연속을 공백 하나로 줄인 뒤 부분 문자열인지 본다.
   - 근거가 없거나 원문에 없으면 그 문항을 버린다. 남은 문항이 최소 개수보다 적으면 기존처럼 형식 오류로 재시도한다.
   - 근거는 `quiz_questions.evidence`(JSON `{path, quote}`)에 저장해 관리자 신고 처리 화면에서 보인다. 학습자 화면에는 이번에 보이지 않는다.
2. **Q10 검수 입력**: `QuizCheck.questions`에 해설과 근거(경로·인용)를 넣는다. 검수 프롬프트는 `reason`에 판정 근거 줄(`경로 L12`)을 쓰게 하고, 해설이 코드와 다르면 `WRONG`으로 보게 한다. 근거 줄은 기계 검증하지 않는다 (로그용).
3. **Q11 줄 번호**: 퀴즈·검수 입력 코드에 `ExplainPrompts.numberLines`로 줄 번호를 붙인다 (개념·면접과 같은 형식).
4. **Q12 보기 길이 균형**: MCQ·CODE_BLANK에서 정답 길이가 가장 긴 오답의 1.3배를 넘으면 버린다 (`strip` 뒤 글자 수). 프롬프트에 "정답이 가장 긴 보기가 되지 않게 길이를 맞춘다" 규칙을 넣는다. 평가 지표 E에 `longestCorrect`(정답이 유일하게 가장 긴 MCQ·CODE_BLANK 문항 비율)를 더한다.
5. **Q15 검수 모델**: 기본은 바꾸지 않는다 (QUIZ_CHECK도 `gpt-4.1-mini`). 단계별 모델 설정 `vibenote.llm.<openai|gms>.stage-models.quiz_check`로 바꿀 수 있음을 `application.yml` 주석과 산출물 08에 적는다. 이유: 호출 1회당 비용이 늘고, 이번 묶음의 근거 검증(Q9)·해설 입력(Q10)이 같은 문제를 결정적으로 먼저 막는다. O-1b 사전 분석에서 근거 탈락률이 높으면 다시 본다.
6. **Q16 서비스 모델 기록**: 서비스 모델은 `gpt-4.1-mini`(O-1c 뒤 OpenAI 직접, 폴백 GMS)이고 Gemini `flash-lite`는 서비스에 쓰지 않는다 (12-13 점검 비교: 지어낸 해설·DB 오기). 결정로그 한 줄과 산출물 08에 적는다.
7. **R1 문항 신고**:
   - 볼 수 있는 문항(내 분석, 나에게 공유된 팀 분석)이면 누구나 신고한다. 사유는 `WRONG_ANSWER`(정답이 틀림)·`AMBIGUOUS`(정답이 여럿)·`NOT_IN_CODE`(코드에 없는 내용)·`OTHER`, 설명은 선택(300자).
   - 한 사람이 한 문항에 하나. 처리 전이면 다시 보내 사유·설명을 바꾸고, 처리 뒤면 409.
   - 관리자는 문항 단위로 "인정"(문항 무효)·"기각"을 한다. 인정하면 그 문항의 열린 신고가 모두 인정되고, 문항에 `invalidated_at`·`hidden_at`이 찍힌다. 무효 문항은 분석 주인이 다시 보이게 할 수 없다. 주인 숨김과 달리 보이는 마지막 문항도 인정할 수 있다 (틀린 문항은 모두에게서 빠져야 하므로). 그러면 퀴즈 탭은 "퀴즈 풀기" 대신 "풀 문항이 남지 않았어요"를 보이고, 주인은 "문항 더 만들기"를 쓸 수 있다 (12-14 리뷰).
   - 신고한 사람에게 알림은 보내지 않는다 (범위 밖).
8. **R2 제외**: 숨김·무효 문항(`hidden_at IS NOT NULL`)은 이미 오답 노트·학습함 판정에서 빠진다. 이번에 다음도 뺀다.
   - 내 정답률(학습 요약 `findQuizAccuracy`, 통계 `UserStatsMapper`): 풀이 점수·문항 수에서 숨김 문항의 답을 뺀다.
   - 오답 복습 개념 판정(`findConceptsAnsweredWrong`).
   - 팀 이해도 계산은 바꾸지 않는다 (범위 밖).

## 2. 수용 기준 (Acceptance Criteria)

| AC | 조건 | 기대 결과 |
|---|---|---|
| AC1 | 퀴즈 응답 문항에 `evidence`가 없거나 `fileNo`가 입력 밖이거나 `quote`가 그 파일 원문(줄 번호·공백 정규화 뒤)의 부분 문자열이 아님 | 그 문항만 버린다. 근거가 맞는 문항은 `GeneratedQuestion.evidence`(경로·인용)를 갖는다 |
| AC2 | `quote`가 5자 미만·300자 초과·6줄 이상 | 그 문항을 버린다 |
| AC3 | 근거로 버린 뒤 남은 문항이 최소 개수 미만 | 형식 오류로 재시도한다 (기존 흐름) |
| AC4 | 퀴즈·검수 프롬프트의 코드 구획 | 파일 내용 줄마다 `n: ` 번호가 붙는다. 검수 문항 구획에 `해설:`·`근거: <경로> — <인용>` 줄이 있다 |
| AC5 | MCQ·CODE_BLANK에서 정답 길이 > 가장 긴 오답 × 1.3 | 그 문항을 버린다. 1.3배 이하이면 남긴다. OX는 검사하지 않는다 |
| AC6 | 평가 채점기 지표 E | `longestCorrect` = 정답이 유일하게 가장 긴 MCQ·CODE_BLANK 문항 비율 (해당 문항이 없으면 null) |
| AC7 | `POST /api/quiz-questions/{questionId}/reports` 볼 수 있는 문항 | 201, 신고가 저장된다. 처리 전 다시 보내면 200으로 사유·설명이 바뀐다 |
| AC8 | 신고 검증·권한 | 사유가 목록 밖·설명 300자 초과 → 400 `COMMON_400`. 볼 수 없는 문항·없는 문항 → 404 `QUIZ_404`. 처리된 신고를 다시 보냄 → 409 `QUIZ_003`. 비로그인 → 401 |
| AC9 | `GET /api/admin/quiz-reports?status=OPEN&page=1&size=20` (ADMIN) | 문항마다 한 행(질문·보기·정답·해설·근거·유형·코드·신고 수·사유별 수·최근 설명 3개·최근 신고 시각), 최근 신고 순. ADMIN 아니면 403 |
| AC10 | `POST /api/admin/quiz-reports/{questionId}/accept` | 그 문항의 열린 신고가 모두 `ACCEPTED`, 문항 `invalidated_at`·`hidden_at`이 찍힌다(이미 숨김이면 `hidden_at` 유지). 열린 신고가 없으면 404 `QUIZ_002` |
| AC11 | `POST /api/admin/quiz-reports/{questionId}/reject` | 열린 신고가 모두 `REJECTED`. 문항은 그대로 |
| AC12 | 무효 문항을 분석 주인이 다시 보이게 함 (`PATCH …/questions/{id}/hidden` `hidden:false`) | 409 `QUIZ_004`. 숨김 목록에 `invalidated: true`로 나온다 |
| AC13 | 숨김·무효 문항을 틀린 뒤 | 학습 요약 정답률·내 통계 정답률에서 그 답이 빠지고, 오답 복습 개념 판정에도 들지 않는다 |
| AC14 | FE 퀴즈 결과·오답 노트 문항 | "문항 신고" 버튼 → 사유 4개·설명 입력 → 보내면 "신고했어요"로 바뀐다. 409면 "이미 처리된 신고예요"를 보인다 |
| AC15 | FE 관리자 `/admin/quiz-reports` | 열린 신고 목록과 인정·기각 버튼. 처리하면 목록에서 빠진다 |
| AC16 | mock 프로필 분석 | mock 퀴즈 fixture의 근거가 프롬프트 첫 파일에서 채워져 문항이 버려지지 않는다 |

## 3. API 계약

Swagger Tag: `퀴즈`(신고), `관리자`(처리) — `docs/conventions.md` 8절.

### 3.1 `POST /api/quiz-questions/{questionId}/reports`

요청
```json
{ "reason": "WRONG_ANSWER", "comment": "ArticlesApi.createArticle은 ResponseEntity.ok()를 반환합니다." }
```
응답 201 (새 신고) / 200 (처리 전 신고 고침)
```json
{ "questionId": 412, "reason": "WRONG_ANSWER", "comment": "ArticlesApi.createArticle은 ResponseEntity.ok()를 반환합니다.", "status": "OPEN", "reportedAt": "2026-12-15T10:21:00" }
```

### 3.2 `GET /api/admin/quiz-reports?status=OPEN&page=1&size=20`

`status`는 `OPEN`(기본)·`ACCEPTED`·`REJECTED`.
```json
{
  "items": [
    {
      "questionId": 412, "analysisId": 87, "type": "OX",
      "question": "createArticle은 ResponseEntity.ok()로 200을 반환한다.",
      "choices": ["맞다", "아니다"], "answerIndex": 1, "code": null,
      "explanation": "status(201)로 201을 반환합니다.",
      "evidence": { "path": "src/main/java/io/spring/api/ArticlesApi.java", "quote": "return ResponseEntity.ok(" },
      "reportCount": 2, "reasons": { "WRONG_ANSWER": 2 },
      "comments": ["ArticlesApi.createArticle은 ResponseEntity.ok()를 반환합니다."],
      "lastReportedAt": "2026-12-15T10:21:00", "status": "OPEN"
    }
  ],
  "page": 1, "size": 20, "total": 1
}
```

### 3.3 `POST /api/admin/quiz-reports/{questionId}/accept` · `/reject`

응답 204. 열린 신고가 없으면 404 `QUIZ_002`.

### 3.4 기존 응답 변경

- 숨김 문항 목록(`HiddenQuestionResponse`)에 `invalidated: boolean`.
- 새 에러 코드: `QUIZ_002`(404, 열린 신고 없음), `QUIZ_003`(409, 처리된 신고), `QUIZ_004`(409, 무효 문항 다시 보이기).

## 4. DB 변경

`V68__quiz_question_reports.sql`
```sql
ALTER TABLE quiz_questions
    ADD COLUMN evidence JSON NULL COMMENT '근거 {path, quote} (UC-2 Q9)',
    ADD COLUMN invalidated_at DATETIME NULL COMMENT '신고 인정으로 무효 (UC-2 R1)';

CREATE TABLE quiz_question_reports (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    question_id  BIGINT       NOT NULL,
    reason       VARCHAR(20)  NOT NULL COMMENT 'WRONG_ANSWER·AMBIGUOUS·NOT_IN_CODE·OTHER',
    comment      VARCHAR(300) NULL,
    status       VARCHAR(10)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN·ACCEPTED·REJECTED',
    created_at   DATETIME     NOT NULL,
    updated_at   DATETIME     NOT NULL,
    resolved_at  DATETIME     NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_quiz_question_reports (user_id, question_id),
    KEY idx_quiz_question_reports_status (status, updated_at),
    CONSTRAINT fk_quiz_question_reports_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_quiz_question_reports_question FOREIGN KEY (question_id) REFERENCES quiz_questions (id) ON DELETE CASCADE
);
```

## 5. 프론트엔드

- `api/quizzes.js`에 `reportQuizQuestion(questionId, { reason, comment })`, 새 `api/adminQuizReports.js`.
- `components/quiz/QuizQuestionReport.vue`(새): 버튼 + 사유 라디오 4개·설명 textarea(300자) 접이식 폼. 퀴즈 결과(`QuizQuestion` 결과 모드)와 `WrongNoteItem`에 붙인다.
- `views/admin/AdminQuizReportsView.vue`(새, `/admin/quiz-reports`, 사이드 메뉴 "퀴즈 신고"): 상태 탭(열림·인정·기각), 문항 카드(근거 인용 포함), 인정·기각 버튼, 페이지.
- `QuizQuestionManager.vue`: 무효 문항은 "신고 인정으로 무효" 배지, 다시 보이기 버튼 없음.

## 6. LLM

- 프롬프트: `prompts/quiz/{beginner,junior,senior}.md`에 `evidence` 규칙·출력 예시·보기 길이 규칙, `prompts/quiz_check/common.md`에 해설·근거 대조와 근거 줄 인용 규칙.
- 응답 스키마 `llm-schemas/quiz.json`: 문항에 `evidence` 객체(`fileNo` 정수, `quote` 문자열) 필수.
- mock: `MockLlmClient.linkQuizConceptNames`가 문항 근거를 프롬프트 첫 파일 블록의 첫 내용 줄로 채운다 (fixture의 `evidence`는 쓰지 않는다. 입력 저장소마다 내용이 다르다).
- 평가(EV) 데이터는 쓰지 않는다. 캐시 정책 변화 없음.

## 7. 테스트 계획

- BE `QuizResponseParserTest`: AC1·AC2·AC3·AC5 (근거 없음·파일 번호 밖·원문 아님·줄 번호 붙은 인용·공백 차이·길이 1.3배 경계).
- BE `QuizPromptsTest`·`QuizCheckTest`: AC4 (줄 번호, 해설·근거 줄).
- BE `prompteval/QuizCheckTest`(채점기): AC6.
- BE `QuizReportControllerTest`·`AdminQuizReportControllerTest`(Testcontainers): AC7~AC12.
- BE `LearningSummary`·`UserStats` 관련 테스트: AC13.
- BE `MockLlmClientTest`: AC16, 기존 파이프라인 테스트가 mock으로 문항을 계속 만든다.
- FE `QuizQuestionReport.spec.js`, `AdminQuizReportsView.spec.js`, `QuizQuestionManager.spec.js`: AC12(배지)·AC14·AC15.

## 8. 범위 밖

- 입력 순서 라운드로빈·import 제거·파일당 문항 상한 (UC-3 Q1~Q3).
- 학습자 화면에 근거 인용 보이기, 신고자 알림, 팀 이해도에서 무효 문항 빼기.
- QUIZ_CHECK 기본 모델 바꾸기 (설정만 안내).

## 9. 결정 필요

없음 (1.1절 기본값으로 진행).

## 10. 구현 체크리스트

- [x] Q9·Q11·Q12 파서·입력·프롬프트·스키마·mock
- [x] Q10 검수 입력·프롬프트
- [x] Q12 평가 지표 `longestCorrect`
- [x] R1 마이그레이션·신고 API·관리자 API·openapi.json
- [x] R2 정답률·오답 복습 제외, 무효 문항 다시 보이기 막기
- [x] FE 신고 버튼·관리자 화면·무효 배지
- [x] Q15·Q16 yml 주석·결정로그·산출물 08 (01·03·06·Schema.sql도)
- [x] 검증: `verify.mjs be`·`fe` (pre-push 전체, CI 초록, Codex COMPLETE 599b9bc)
