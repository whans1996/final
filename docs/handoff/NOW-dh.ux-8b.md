# NOW — 김동환 동시 세션 레인 `ux-8b`

> 레인 `ux-8b`(worktree `.claude/worktrees/ux-8b`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-20 22:33 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UX-8b-flow-units-ui

## 현재 기능

**UX-8b** 흐름 단원 화면 FE · 브랜치 `feature/UX-8b-flow-units-ui` · 레인 `ux-8b` (BE :8084 · FE :5177) · spec `docs/specs/UX-8-interview-flow-units.md` AC23~AC40 (APPROVED) · 12/22 밤 머지 목표

## 진행
- ✅ AC23~AC28 첫 화면·되돌리기·`?flow=&stage=&step=` — `views/__tests__/AnalysisDetailView.flow.spec.js`
- ✅ AC29~AC34 4단계(읽기·확인·내 말로·면접, 비주인 읽기만) — `components/analysis/flow/__tests__/FlowUnitView.spec.js`
- ✅ AC35 PREDICT_NEXT(QuizQuestion·WrongNoteItem 머리+코드 칸, 퀴즈 탭 "흐름 확인 문항" 수), AC36 파일 탭 "전체 해설" 배지(`explanationSource: FULL_RUN`), AC37 면접 흐름 칩(InterviewQuestionCard `flowTitles`, InterviewTab이 흐름 목록에서 이름), AC38 머리 바 FLOW_UNIT(테스트는 C `journeyNext.js` 규칙 mock)
- 관련 테스트 278개 green (12 파일)

## 바로 다음 할 일
1. push (`git push -u origin feature/UX-8b-flow-units-ui`)
2. AC39: FE dev 서버(:5177) + BE local(:8084)로 ui-verifier 1440·375 × 라이트·다크. 흐름 API는 UX-8a 머지 전이라 목록 404 → 지금 화면(되돌리기)만 확인 가능. 흐름 화면은 UX-8a 머지(12/22 오전) 뒤 확인
3. AC40: `scripts/lib/demo/scenes.mjs` 장면 2에 흐름 목록 확인(있으면), 흐름 하나 장면은 REL-1 대본과 맞춰 추가
4. `docs/산출물/06-화면설계서.md` 분석 결과 절에 흐름 단원 화면 반영
5. UX-8a 머지 뒤: `git merge origin/develop` → contract-checker(3절 ↔ openapi.json ↔ src/api/analyses.js) → 실제 API로 화면 확인 → `/pr-review`

## 막힌 점 / 결정 필요
- 해석: "흐름 만들기" 버튼은 목록 status=NONE + 주인일 때만 (ROUTE 끝남은 BE 409 ANALYSIS_036). UX-8a status 의미 확인 필요
- 이 PC 부하(동시 세션 8개)로 커밋 hook 관련 테스트가 15~17분, worker 시작 시간 초과·15초 시간 초과가 섞여 난다 (AppShell·TermsView). 실패한 테스트는 따로 돌려 확인

## 주의
- router/**·shell/**·layouts/**·navItems.js·journeyNext.js·dashboard·landing·backend는 고치지 않는다 (C·A 레인). C의 journeyNext.js `FLOW_STAGE_LABELS`는 C 머지 뒤 맞춘다
- components/interview/InterviewQuestionCard·InterviewTab을 고쳤다 (A 영역, spec 8.2 표에는 ProjectInterviewView만 — PR 본문에 적기)
