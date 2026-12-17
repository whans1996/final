# NOW — 김동환 동시 세션 레인 `nu-3`

> 레인 `nu-3`(worktree `.claude/worktrees/nu-3`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-17 20:00 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-3-ux-cleanup

## 현재 기능

**NU-3** UX 정리와 추가 기능 · 브랜치 `feature/NU-3-ux-cleanup` · 레인 `nu-3` (BE :8081 · FE :5174) · spec `docs/specs/NU-3-ux-cleanup.md` **DRAFT (승인 대기)**

## 진행
- `/pickup` → `/spec NU-3` 초안 작성 (AC1~AC42, 묶음 C1~C6). 근거 `.harness/review/01·02·04`
- 로드맵 NU-3 행(12/17~12/20, O-1b 배포 뒤·REL-1 전 머지), WBS·간트, 결정로그 12-17 행
- 앱 코드는 아직 바꾸지 않음

## 바로 다음 할 일
1. 사용자가 spec 9절 결정 1~7에 답하면 본문 반영 → `docs(NU-3): spec 승인` 커밋·push
2. 새 세션에서 `/implement NU-3`: C1부터. BE 먼저 `QuizControllerTest#AC1_…`·`WrongNoteControllerTest#AC2_…`·`ReviewPlanControllerTest#AC3_…` red → `quiz.EvidenceLocator`(QuizEvidence 정규화 규칙으로 file_blobs 원문에서 인용 줄 찾기)와 `QuizResultItem`·`WrongNoteItemResponse.evidence`, `TodayReviewItem.myCode` → openapi.json
3. FE C1: 새 `components/quiz/EvidenceLink.vue`(주소 규칙 = `ConceptAppearances.target()`, `utils/flowEvidence.js` `linesQuery`), `QuizQuestion.vue` 결과 모드·`WrongNoteItem.vue`·`TodayReviewView.vue` 앞면 요약 가리기

## 막힌 점 / 결정 필요
- spec 9절 7개 (B 영역 멘션, PR 나누기, 머지·배포 시점, "내 프로젝트" 메뉴 화면, 준비도 BE API, 근거 줄 계산 위치, AX-1 파일 두 곳)

## 주의
- AX-1(레인 `ax-1`) 파일 `AnalysisDetailView`·`AnalysisStructureTab`·`AnalysisFlowsTab`·`AnalysisRequestView`는 고치지 않는다. AC25·AC39만 AX-1 머지 뒤 `git merge origin/develop`으로 받고 한두 줄 더함
- 시연 선택자(spec 2절 머리말) 유지, 옛 경로 redirect. 레인에서 `npm install` 금지, LLM mock만
- 마이그레이션 없음 (develop V68, AX-1이 V69 예약)
