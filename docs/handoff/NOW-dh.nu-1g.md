# NOW — 김동환 동시 세션 레인 `nu-1g`

> 레인 `nu-1g`(worktree `.claude/worktrees/nu-1g`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-15 23:51 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1g-interview-team

## 현재 기능

**NU-1g** · 브랜치 `feature/NU-1g-interview-team` · 레인 `nu-1g` (BE :8082 · FE :5175, DB `vibenote_nu_1g`) · 새 UI ⑦ 면접·프로젝트·팀 (spec `docs/specs/NU-1-new-ui-question-path.md` AC-T1~T5, AC-G)

## 진행
- AC-T1 면접 홈 카드 장식 층 4장(포인터·포커스 때 벌어짐, `InterviewHomeView`)·프로젝트 상세 버전 길(`ProjectVersionList`, 들어올 때 한 번) 완료
- AC-T2 `InterviewFeedback` 빨간 펜 채점(등급 밑줄 → 빠진 점 ／ 동그라미 → quote 긋기, "채점 다시 보기" `data-action=replay-grading`, ✓✗→○／)·`EvidenceLinks` ■ 코드로 확인 완료
- AC-T3 `EvidenceMark` partial ◩→◧, 장면 5 선택자 그대로
- AC-T4 `OwnershipMap` 3D 담당 지도(`QCodeMap3D` + `ownershipLayers.js`, 폴더 버튼 `data-action=lift-folder` aria-pressed) 완료
- AC-T5 이해도 막대 빛(`glow` prop, 팀 프로젝트만)·팀 목표 길(`TeamChallengeProgress` role=img + 다시 보기) 완료. 새 composable `useSeenOnce`
- 관련 단위 테스트 통과 (team·interview·project·coverletter·소스 규칙)

## 바로 다음 할 일
1. 레인 BE(:8082 `local`)·FE(:5175) 띄우고 가입 → ui-verifier 라이트·다크 × 1280·390 (`/interview`, `/projects/:id`, `/projects/:id/interview`, `/teams/:id/status`, `/teams/:id/projects/:pid`, 팀 분석)
2. `node scripts/demo.mjs --ci` (장면 5·6), 스크린샷 `docs/산출물/screens/` → `/pr-review`

## 막힌 점 / 결정 필요
- 없음 (면접 홈 층이 장식인 이유는 spec 9절에 적음)

## 주의
- 공통 파일 변경: `composables/useSeenOnce.js`(새), `components/common/EvidenceMark.vue`(◧) → PR 본문에 @JoonseobKim 멘션
- 메인(NU-1d·h)·레인 nu-1e(NU-1e·f)와 같은 파일을 고치지 않는다
