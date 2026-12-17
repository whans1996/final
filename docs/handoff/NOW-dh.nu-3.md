# NOW — 김동환 동시 세션 레인 `nu-3`

> 레인 `nu-3`(worktree `.claude/worktrees/nu-3`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-17 21:38 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-3-ux-cleanup

## 현재 기능

**NU-3** UX 정리와 추가 기능 · 브랜치 `feature/NU-3-ux-cleanup` · 레인 `nu-3` (BE :8081 · FE :5174) · spec `docs/specs/NU-3-ux-cleanup.md` **APPROVED 12-17** (9절 추천안대로)

## 진행
- 커밋: `07cca00e` C4 팀(AC18~21), `d3a9e8b1` 랜딩 AC22·개념 목록 AC24, C6 컴포넌트(AC34~38) 커밋 검사 중
- 미커밋(작업 트리, 검증 통과): C2 메뉴 7개·`ReviewHubView`·피드 탭·redirect·이동 경로·관리자 홈(AC7~13, AC31), BE AC1~3 근거 필드(`EvidenceLocator`·`QuizEvidenceResponse`·`MyCodeResponse`)·AC17 `InterviewReadinessController` + openapi.json (BE 3480개 통과)

## 바로 다음 할 일
1. C2 FE 파일 커밋 `feat(NU-3): AC7~AC13·AC31 …`, BE 커밋 `feat(NU-3): AC1~AC3·AC17 …`(openapi.json 포함), push
2. C1 FE: 새 `components/quiz/EvidenceLink.vue` → `QuizQuestion.vue` 결과 모드(`[data-part=explanation]` 아래)·`WrongNoteItem.vue`·`TodayReviewView.vue` 앞면 요약 숨김/뒷면 `[data-action=open-my-code]` (AC4~6, `QuizView.spec.js#AC4_…`)
3. C3 대시보드 `TodayPath.vue`·`MyProjectsPanel.vue`(`fetchInterviewReadiness`) AC14~17, 복습 계획 한 줄 AC26(`ReviewPlanItem`), 퀴즈 머리 AC30, 면접 AC12 준비도 줄·AC27~29·리허설 AC32/33·`PortfolioExportButton` props(`ProjectInterviewView`)
4. AX-1 머지 뒤: AC23·AC25(`AnalysisRequestView`), AC39(`AnalysisStructureTab`에 `CodeMapTable` 토글)

## 막힌 점 / 결정 필요
- 없음

## 주의
- AX-1(레인 `ax-1`) 파일 `AnalysisDetailView`·`AnalysisStructureTab`·`AnalysisFlowsTab`·`AnalysisRequestView`는 고치지 않는다. AC25·AC39만 AX-1 머지 뒤 `git merge origin/develop`으로 받고 한두 줄 더함
- 시연 선택자(spec 2절 머리말) 유지, 옛 경로 redirect. 레인에서 `npm install` 금지, LLM mock만
- 마이그레이션 없음 (develop V68, AX-1이 V69 예약)
