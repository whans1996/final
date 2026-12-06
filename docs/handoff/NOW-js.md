# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-06 22:51 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-408-social-ui-races

## 현재 기능

**#408 WP-13b 화면 응답 경쟁·목록 갱신 4건** · 브랜치 `feature/issue-408-social-ui-races` (develop 3965c2c 이후, PR #407 머지 12/06 22:49 KST) · spec 없음 (follow-up 이슈, `docs/conventions.md` 7절) · FE만, API 변경 없음

## 진행
- ✅ WP-13b PR #407 머지 (12/06, 로드맵 날짜와 같아 재조정 없음) · #394·#369·#401·#402 닫힘 확인
- ⬜ #408 아직 시작 안 함

## 바로 다음 할 일
지적마다 실패하는 테스트 먼저 → 고치기 (Opus/high 세션)
1. `frontend/src/components/settings/NotificationSettingsSection.vue`: 종류별 요청 중 상태를 두고, 응답(전체 목록) 반영 때 요청 중인 다른 종류는 화면 값 유지. 테스트 `__tests__/NotificationSettingsSection.spec.js`에 "A·B 연달아 바꾸고 A 응답이 먼저 오면 B 스위치 유지"
2. `frontend/src/views/admin/AdminCommunityReportsView.vue`: 처리 성공 뒤 행 빼기 대신 `load()`로 현재 쪽 다시 받기 (빈 쪽이면 마지막 쪽)
3. `frontend/src/components/community/PostComments.vue`: 답글 요청마다 대상 id 기억, 응답 때 지금 대상과 같을 때만 창·초안 닫기
4. `frontend/src/views/community/PostDetailView.vue`: `route.hash` 변경을 watch해 `PostComments`에 다시 받기·스크롤 알림 (해시 처리 1회 제한 풀기)
5. `node scripts/verify.mjs fe` → PR (`Closes #408`), 다음 #382 (U-1b 구조 탭 그래프)

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push`
- 레인 `final-v1` 작업 트리 detached로 남음 (사람 확인 대기)
- 다음 로드맵 항목 EV-3은 12/15~ (원격 `feature/EV-3-v3-eval` 이어 감, 새 GMS 키 필요). NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
