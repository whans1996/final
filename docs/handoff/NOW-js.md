# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-23 04:02 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-16-retro-ui

## 현재 기능

**UX-16 새 UI 구현: 12-23 시안 그대로 다시 만들기** · 브랜치 `feature/UX-16-retro-ui` (**로컬에만**, push·PR·머지 금지) · 조율 #618
- 시안: https://claude.ai/artifact/QxeMVkNnwb73sT8wNZFKs8#page-dcb81aee8d83 (Design artifact `project/*.dc.html`)
- 바꾸기 전 상태 저장: 로컬 브랜치 `keep/UX-16-before-mockup-rebuild`

## 진행
- ✅ 전 화면 이식, 화면 용어 표 반영(spec AC27), 사용자 화면 점검 끝 (랜딩·로그인까지 "고칠 것 없음")
- ✅ 검증: eslint·build 통과, 실패 테스트는 route에 없는 옛 `AnalysisDetailView`·`MapRoom.teamOverlay` 186개뿐
- ⬜ 확인 못 한 것: 시연 `demo.mjs`(옛 선택자·옛 문구), 서버 오류 메시지·약관 본문은 옛 용어

## 바로 다음 할 일
0. 사용자 결정: 팀원이 원본 시안을 고침(12-23 새벽, 물음표 길 연출·빈 화면 채움·좁은/큰 화면 규칙). 비교만 했고 **아직 적용 안 함**. 적용해도 우리 용어 표·오답 접기·고르기 상자·검색창 효과는 유지
1. 사용자 결정: 옛 분석 화면(`views/AnalysisDetailView.vue`·`views/analysis/rooms/`)과 그 테스트를 지울지, 새 화면용으로 다시 쓸지
2. `scripts/lib/demo/scenes.mjs`를 새 화면의 버튼·문구에 맞추고 `node scripts/demo.mjs --ci`
3. 머지는 A 작업 뒤 두 사람이 확인하고 (`git merge origin/develop` → PR `Closes #618`, `Roadmap: UX-16`, @whans1996. A의 PR #625와 용어 맞춤 확인)

## 막힌 점 / 결정 필요
- 위 1번
