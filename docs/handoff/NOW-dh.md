# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-21 22:03 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/FR-1a-rooms

## 현재 기능

**FR-1a 분석 방 네 개** (12/22, A) · 브랜치 `feature/FR-1a-rooms` · PR 준비 중 · 지금 단계: **AC1~AC12·AC14 green, 문서 반영, `/pr-review` 직전** → 이어서 FR-1d
정본: spec `docs/specs/FR-1-flow-redesign.md` 0절·2.1절 AC1~AC14. 12-21 넘겨주기 없음(B 몫까지 A, B 영역 파일 PR은 멘션만, #575 닫음). 사용자 "전부다 머지전까지 실행시켜": PR·Codex COMPLETE까지, 머지는 사람

## 진행

- [x] 계획 PR #576 머지 (12/21 20:05), 넘겨주기 없음 문서 (79e2cbc)
- [x] FR-1a 구현·테스트 (72b26385): 방 route·별칭, 방 View 4개·`components/analysis/room/*`·`useAnalysisRoom`·`useRoomDrawer`, 링크 `roomLink`·`codeLink`, FE 테스트 4168개 통과
- [x] AC10 시연 장면 2~4·7 (5c87f4f5), AC13 [나중] → follow-up #579
- [x] 화면 설계서 SC-07·spec 10절 결정 반영 (미커밋 → 다음 커밋)
- 세션 배치: 메인 fr-1a-main FR-1a→FR-1d · 레인 fr-1c FR-1c · fr-1e FR-1e→FR-1f · fr-1g FR-1g→FR-1b · fr-1h FR-1h (각 레인 NOW `NOW-dh.<레인>.md`). 다른 레인 안내: 공유 노트 `fr-1a-links.md`

## 바로 다음 할 일

1. FR-1a: `node scripts/verify.mjs fe` → `/pr-review`(reviewer·contract-checker, 로드맵·WBS·간트 FR-1a 행) → PR `Roadmap: FR-1a`, @JoonseobKim 멘션(AppSidebar·라우터·공통 composable) → `node scripts/codex-review.mjs <PR> --request --wait` COMPLETE까지
2. FR-1d: FR-1a 끝에서 `git switch -c feature/FR-1d-learn-room`, FR-1c가 develop에 없으면 예약 커밋 `3d06deb2`만 `git cherry-pick`, spec 2.4절 AC41~AC52
3. 머지 순서(사람): FR-1a→FR-1d, FR-1e→FR-1f, FR-1g→FR-1b (뒤 PR은 앞 머지 뒤 `git merge origin/develop`·CI 재확인)

## 막힌 점 · 주의

- 예전 route 이름 `analysis-detail`은 한눈에 방과 같은 경로의 이름 전용 기록(다른 레인 파일 링크용). 새 코드는 `roomLink`
- FR-1g 레인: FR-1a가 `DashboardView.spec.js`·`MyProjectsPanel.spec.js` 기대 주소만 바꿨다 (충돌 시 새 주소)
- fr-1g 연결점: 지도 방 열릴 때 `markMapSeen()`(FR-1g 브랜치에만) → FR-1g 머지 뒤 MapRoom에 한 줄
- REL-1 사람 작업 남음: minjun 팀 분석·`DEMO_TEAM_REPOS`, #11, 리허설 1
