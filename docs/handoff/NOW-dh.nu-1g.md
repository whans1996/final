# NOW — 김동환 동시 세션 레인 `nu-1g`

> 레인 `nu-1g`(worktree `.claude/worktrees/nu-1g`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-16 01:23 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1g-interview-team

## 현재 기능

**NU-1g** · 브랜치 `feature/NU-1g-interview-team` · 레인 `nu-1g` (BE :8082 · FE :5175, DB `vibenote_nu_1g`) · 새 UI ⑦ 면접·프로젝트·팀 (spec `docs/specs/NU-1-new-ui-question-path.md` AC-T1~T5, AC-G)

## 진행
- AC-T1~T5·AC-G 구현 완료 (면접 빨간 펜 채점·■ 코드로 확인·면접 홈 장식 층·버전 길·3D 담당 지도·모듈 이해도 막대 빛·팀 목표 길, ◩→◧, 새 `useSeenOnce`)
- reviewer 지적 반영 (`578861c0`): 목표 길 다시 보기, 보이면 채점 시작·펼칠 때 다시, 긴 인용 취소선, `EvidenceLinks` `mark`, NCS 빛 뺌
- FE 관련 테스트 1439개 통과, Playwright 11화면 × 라이트·다크 × 1280·390 이상 없음, `demo.mjs --ci` 6장면 통과
- PR 설명 `.harness/pr-NU-1g.md` (Roadmap: NU-1g, 결정 필요 2건)

## 바로 다음 할 일
1. push → `gh pr create --base develop --title "feat(NU-1g): 면접·프로젝트·팀 물음길 화면" --body-file .harness/pr-NU-1g.md` → `node scripts/pr-screens.mjs`로 스크린샷 붙이기
2. `node scripts/codex-review.mjs <PR> --request --wait --status` (백그라운드) → COMPLETE + CI 초록이면 완료 표시 커밋 (spec 체크리스트 290줄, 로드맵 117줄, WBS 284줄, 간트 222줄)
3. 머지는 사람. NU-1h는 메인 세션 몫이라 이 레인에서 시작하지 않는다

## 막힌 점 / 결정 필요
- AC-T1 면접 홈 층을 장식(질문 데이터 없음)으로 둔 것 승인 대기 (spec 9절, PR 본문 결정 필요 1)
- 팀 프로젝트 빛을 모듈 막대에만 둔 것 (PR 본문 결정 필요 2)

## 주의
- 공통 파일 변경: `composables/useSeenOnce.js`(새), `components/common/EvidenceMark.vue`(◧) → PR 본문에 @JoonseobKim 멘션함
- 메인(NU-1d·h)·레인 nu-1e(NU-1e·f)와 같은 파일을 고치지 않는다
