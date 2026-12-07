# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-07 12:11 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-learning-loop-later

## 현재 기능

**WP-7b 학습 루프 [나중] AC 23개** (A→B 넘겨받음, `handoff` #412) · 브랜치 `feature/WP-7b-learning-loop-later` (원격 있음) · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중] (새 spec 없음) · PR 아직 없음 (`Roadmap: WP-7b`, 마지막 PR에 `Closes #412`, PR마다 @whans1996 멘션)

## 진행
- ✅ 2.4 (AC22~AC25·AC27, AC24) BE·FE·산출물, push 완료
- ✅ 2.3 커밋: AC16 partial·`?only=`(d491114), AC17 보존·떠나기, AC21 빈 상태·더 보기, AC19 문항 숨김(00f0391), AC20 문항 더 만들기(a54a4a9). push는 AC17까지만 됨
- 🟡 AC18 G11 (미커밋): `QuestionType`, `GeneratedQuestion`/`QuizQuestion` type·code, `QuizResponseParser` OX(["맞다","아니다"] 고정)·CODE_BLANK(빈칸 1개·30줄), `QuizMapper.xml` insert/select type·code, `QuizQuestionResponse`·`QuizResultItem` type·code, `QuizService.selections` 선지 수 범위 검사, `prompts/quiz/{beginner,junior,senior}.md` 유형 규칙·출력 형식, `llm-schemas/quiz.json` type·code / FE `QuizQuestion.vue` OX 두 칸·코드 상자, `QuizView.retry` OX 안 섞음
  - 테스트: `QuizResponseParserTest#WP7_AC18_*` ✅, FE `QuizQuestion.spec` ✅, `QuizQuestionTypeTest` + quiz·team·LlmSchemas 묶음은 백그라운드 실행 중이었음
- spec 9절에 2.3 결정 모두 기록 (G11 포함, 미커밋)

## 바로 다음 할 일
1. `cd backend && ./gradlew test --tests "com.vibenote.quiz.*" --tests "com.vibenote.team.*" --tests "*LlmSchemasTest" --tests "*OpenApiExportTest"` → 실패 고치기
2. `llm-fixtures/quiz/{beginner,junior,senior}.json` 문항 하나씩 OX·CODE_BLANK로 바꾸기(문항 수 6 유지, `QuizRegenerateApiTest` 6문항 기대) → 다시 테스트
3. 커밋 `feat(WP-7b): AC18 …` → push(검증 중 gradle 금지, `WithdrawalTransactionTest` heap 실패면 재시도)
4. `/pr-review`로 PR① 2.4+2.3 (`Roadmap: WP-7b (일부)`, @whans1996, G11은 12/14까지 머지 못 하면 되돌림) → 이어서 2.1(AC6~AC8) → 2.5(12/10까지) → 2.2 → 2.7 → 2.6

## 막힌 점 / 결정 필요
- 없음 (spec 9절 WP-7b 항목은 A 확인 대기). develop CI BE가 메모리·DB 연결로 빨간 상태(#414 뒤) → 김동환에게 알릴 것

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` · push 검증 중엔 gradle 돌리지 않기
- A 영역 파일 수정 → PR에 @whans1996. 공통 `UpdateProfileRequest`·`MyProfileResponse`·`api/users.js`·`MySettingsView`·`AnalysisService.isOwned`
- 레인 `final-v1` detached 남음
