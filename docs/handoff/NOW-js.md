# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-23 11:33 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-16-retro-ui

## 현재 기능

**UX-16 새 UI: 12-23 시안 그대로** · 브랜치 `feature/UX-16-retro-ui` · **PR #626** head 92ea4d69 (**머지는 팀원과 확인한 뒤**, Squash and merge) · 조율 #618
- 시안: https://claude.ai/artifact/QxeMVkNnwb73sT8wNZFKs8#page-dcb81aee8d83
- 바꾸기 전 상태: 로컬 브랜치 `keep/UX-16-before-mockup-rebuild`

## 진행
- ✅ 전 화면 이식, #625 반영, reviewer 지적 13건, Codex 1~4차 지적 21건 반영
- ✅ CI(Frontend·E2E) 통과. 시연 6장면은 빈 DB에서 확인
- ⏸️ Codex 5차(상한): P2 4건 남음, P1 없음. 이슈로 넘길지 사용자 결정 대기

## 바로 다음 할 일
1. 승인되면 follow-up 이슈(area:B) → 지적 스레드에 이슈 번호 답 → `node scripts/codex-review.mjs 626 --resolve` → PR 설명 "후속 작업" 갱신
   - IntroScreen.vue:77 소개 두 칸 저장 직렬화 · MainScreen.vue:1832 샘플 비회원 채점 · WrongScreen.vue:45 다시 풀기에 문제 ID · SignupScreen.vue:212 가입 고지 버전 오류 표시
2. 팀원과 확인: 다크 모드 뺀 것(#618), 팀 지도 겹쳐 보기·샘플 퀴즈
3. 발표 전 배포 사이트·실제 LLM에서 시연 완주 (자동 조작 + 사람 발표, 영상은 예비)

## 막힌 점 / 결정 필요
- 위 1·2번
