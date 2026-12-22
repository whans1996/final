# NOW — 김동환 동시 세션 레인 `fr-1b`

> 레인 `fr-1b`(worktree `.claude/worktrees/fr-1b`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-22 09:41 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/FR-1b-onboarding

## 현재 기능

**FR-1b** 체험 뒤 가입·3질문·말풍선 도움말 · 브랜치 `feature/FR-1b-onboarding` · 레인 `fr-1b` (BE :8084 · FE :5177) · spec `docs/specs/FR-1-flow-redesign.md` 2.2절 AC15~AC26, 모양 `docs/specs/FR-1-ui.md` 5.1·5.2·10절 · PR 아직 없음 (설명 초안 `.harness/pr-FR-1b.md`)

## 진행
- 커밋됨: BE 92c33190 · FE 5afc3a58 · develop 병합 aac96e87 · wip 7918680e. 원격은 9d2aa1bf까지
- **미커밋(작업 트리, 커밋 직전)**: spec·모양 대조 수정 + reviewer 지적(P2 3·P3 6) 전부 반영
  - BE `OnboardingService.put`: `lockActiveMember`로 회원 행 잠금, `coachSeen`은 이미 본 것에 더함(빈 배열만 지움, 더한 뒤 100개 넘으면 `COMMON_400`), `welcomeDone=false` 무시. `UserWithdrawalServiceTest`에 `removeAllOf` 검증. openapi.json 재생성
  - FE 말풍선: `CoachMark`(시트 여부는 화면 폭, 재기 전 invisible, ResizeObserver, 포커스는 말풍선 안일 때만 복귀·`focusSpot`), `CoachHost`(대시보드 `data-coach-ready` 전에는 저장 없이 기다림, 쿼리만 바뀌면 유지, `onNext` run 확인), `useCoachMarks.markSeen`(새 key만 보냄·pending)
  - `WelcomeView` 목표 못 받으면 저장 전에 다시 받음, 테스트 추가(LoginView joined·LandingSample trial·TrialView guest)
- 검증: BE `OnboardingControllerTest`·`UserWithdrawalServiceTest`·`OpenApiExportTest` 통과, FE lint 통과·관련 26파일 451개 통과, 화면 흐름(`.harness/fr1b-flow.mjs`) 1440·375·다크 통과 → 수정 뒤 재확인 중. contract-checker 불일치 0

## 바로 다음 할 일
1. 화면 흐름 재점검 결과 확인 → 스크린샷 `.harness/screens/fr1b-*.png`를 `docs/산출물/screens/SC-45-try-*`·`SC-46-welcome-*`·`FR-1b-coach-*`로 복사, 06 화면설계서 FR-1b 절에 `<img>`
2. 커밋 `feat(FR-1b): …`·`docs(FR-1b): …` → `git push`(pre-push 전체 검증) → `gh pr create --base develop --body-file .harness/pr-FR-1b.md` → `node scripts/pr-screens.mjs …`로 스크린샷 붙이기
3. CI 확인 → `node scripts/codex-review.mjs <PR> --request --wait --status`(백그라운드) COMPLETE까지, 지적은 전부 고침
4. 완료 표시: `docs/로드맵.md` FR-1b 행·04 WBS·05 간트, 작업로그 `stamp.mjs --append-log`

## 막힌 점 / 결정 필요
- 없음 ([나중] AC24 → #598)

## 주의
- V84 고정. 공통 문서는 자기 행·절만, 줄 순서 유지. `tailwindMigration.spec.js` 개수 줄은 FR-1h와 겹침(합친 개수로)
- 사용자 지시(12-22): 리뷰·Codex 지적은 전부 고친다(5회 넘어도 COMPLETE까지). PR 생성 사전 승인, 머지는 사람이. 레인에서 `npm install` 금지, LLM mock만
