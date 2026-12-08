# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-08 14:02 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-416-wrongnote-code

## 현재 기능

**#416 오답 노트에 코드 빈칸 문항의 코드 보이기** (`feature/issue-416-wrongnote-code`, develop에서, 아직 커밋 없음) · 이슈 #416 (area:B) · WP-7b 후속. 직전 #431은 PR #435로 12/08 머지

## 진행
- ✅ 테스트 먼저: BE `WrongNoteTest.issue416_코드_빈칸_오답은_유형과_코드를_함께_보인다` (red 확인 중), FE `WrongNoteView.spec.js` "#416 코드 빈칸 문항은…" red→green
- ✅ FE: `WrongNoteItem.vue` 질문 아래 `<CodeBlock v-if="item.type === 'CODE_BLANK' && item.code" data-part="code">`, `api/quizzes.js` fetchWrongNotes JSDoc에 `type`·`code`
- ✅ 문서: `docs/specs/WP-7-learning-loop.md` AC18 메모, `docs/산출물/06-화면설계서.md` SC-27 행
- ✅ BE: `QuizMapper.xml` wrongNotes `q.type, q.code`·resultMap, `WrongNoteRow`·`WrongNoteItemResponse`·`WrongNoteService.item()` (green·openapi 재생성 확인 중)

## 바로 다음 할 일
1. `verify.mjs be --tests "*WrongNoteTest"`·`OpenApiExportTest` green 확인 → `docs/api/openapi.json` 함께 커밋 `fix(WP-7b): 오답 노트에 코드 빈칸 문항의 코드 보이기 (#416)`
2. `/pr-review` (quiz 파일은 CODEOWNERS상 A 영역 → PR "공통 코드 변경"에 @whans1996, Closes #416)
3. 그다음 #429 jpa 카드 2장 reference 교체, EV-3는 12/15~

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- 실제 LLM 호출 금지(mock만)
- 레인 `final-v1` detached
