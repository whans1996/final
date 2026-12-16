# NOW — 김동환 동시 세션 레인 `nu-1g`

> 레인 `nu-1g`(worktree `.claude/worktrees/nu-1g`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-16 12:37 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1g-interview-team

## 현재 기능

**NU-1g** · 브랜치 `feature/NU-1g-interview-team` · 레인 `nu-1g` (BE :8082 · FE :5175, DB `vibenote_nu_1g`) · 새 UI ⑦ 면접·프로젝트·팀 (spec `docs/specs/NU-1-new-ui-question-path.md` AC-T1~T5, AC-G) · **PR #526**

## 진행
- AC-T1~T5·AC-G 구현·reviewer 지적 반영 완료, 완료 표시 커밋(spec 체크리스트·로드맵·WBS·간트, 12/15~12/16)
- PR #526: 필수 CI 초록, Codex ✅ e91a025 (지적 없음). E2E 스모크(필수 아님)는 CI에서 진행 중이었음, 로컬 `demo.mjs --ci` 6장면 통과
- FE 관련 테스트 1439개 통과, Playwright 11화면 × 라이트·다크 × 1280·390 이상 없음

- 12-16 #524 머지 뒤 `origin/develop` 병합(`b9fb154`): spec·로드맵·WBS·간트·`frontend/CLAUDE.md`는 메인 세션이 준 NU-1 최종본으로 맞춤(다섯 PR 공통, **더 고치지 않는다**). CI 8개 통과·E2E 통과, Codex ✅ b9fb154. #525 머지 뒤 다시 develop 병합(`cbd87a2`, 작업로그 union): CI 통과·E2E 통과, Codex COMPLETE, CLEAN

## 바로 다음 할 일
1. 머지 순서 #528 → #526 → #527 (#524·#525 머지됨). 메인 세션이 #528(빨간 펜 왼쪽→오른쪽 펴짐) 머지 뒤 알려 주면 `git merge origin/develop` → `InterviewFeedback.spec.js` "NU1g AC-T2 …" 등 RedPen 획 검사(`stroke-dashoffset`·`vn-draw`)를 새 방식에 맞게 고침 → push → CI·Codex 확인
2. 그 전에는 develop을 합치지 않는다. 머지는 사람이 GitHub에서
3. 머지 뒤 다음 브랜치에서 `node scripts/lane.mjs done nu-1g`로 레인 정리. NU-1h는 메인 세션 몫

## 막힌 점 / 결정 필요
- 없음. 결정 필요 2건(면접 홈 장식 층, 빛은 모듈 막대만)은 12-16 사용자 승인 → spec 9절·결정로그 반영

## 주의
- 공통 파일 변경: `composables/useSeenOnce.js`(새), `components/common/EvidenceMark.vue`(◧) → PR 본문에 @JoonseobKim 멘션함
