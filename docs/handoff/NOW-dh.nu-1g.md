# NOW — 김동환 동시 세션 레인 `nu-1g`

> 레인 `nu-1g`(worktree `.claude/worktrees/nu-1g`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-16 01:54 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1g-interview-team

## 현재 기능

**NU-1g** · 브랜치 `feature/NU-1g-interview-team` · 레인 `nu-1g` (BE :8082 · FE :5175, DB `vibenote_nu_1g`) · 새 UI ⑦ 면접·프로젝트·팀 (spec `docs/specs/NU-1-new-ui-question-path.md` AC-T1~T5, AC-G) · **PR #526**

## 진행
- AC-T1~T5·AC-G 구현·reviewer 지적 반영 완료, 완료 표시 커밋(spec 체크리스트·로드맵·WBS·간트, 12/15~12/16)
- PR #526: 필수 CI 초록, Codex ✅ e91a025 (지적 없음). E2E 스모크(필수 아님)는 CI에서 진행 중이었음, 로컬 `demo.mjs --ci` 6장면 통과
- FE 관련 테스트 1439개 통과, Playwright 11화면 × 라이트·다크 × 1280·390 이상 없음

## 바로 다음 할 일
1. 사람: PR #526 본문 "결정 필요" 2건 판단 (AC-T1 면접 홈 장식 층 승인 시 `docs/결정로그.md` 한 줄, 팀 프로젝트 빛을 모듈 막대에만) → GitHub에서 머지
2. 머지 전 상대 PR이 먼저 들어오면 `git merge origin/develop` → push → CI 확인
3. 머지 뒤 다음 브랜치에서 `node scripts/lane.mjs done nu-1g`로 레인 정리. NU-1h는 메인 세션 몫

## 막힌 점 / 결정 필요
- AC-T1 면접 홈 층을 장식(질문 데이터 없음)으로 둔 것 승인 대기 (spec 9절, PR 본문 결정 필요 1)
- 팀 프로젝트 빛을 모듈 막대에만 둔 것 (PR 본문 결정 필요 2)

## 주의
- 공통 파일 변경: `composables/useSeenOnce.js`(새), `components/common/EvidenceMark.vue`(◧) → PR 본문에 @JoonseobKim 멘션함
