# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 09:22 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NT-2-a-notifications

## 현재 기능
NT-2 헤더 알림 A 이벤트 (spec `docs/specs/NT-2-a-notifications.md`, AC1~AC17) — **spec APPROVED (12-09)**, `/implement` 진행 중 · 브랜치 `feature/NT-2-a-notifications`

## 진행 상태
- [x] spec 승인 커밋 (spec·결정로그·NOW)
- [ ] 이번 세션 목표: AC1~AC4 분석 알림 → AC11~AC15 팀 → AC5~AC10 일괄 작업 → AC16·AC17 FE
- [ ] AC1~AC4 `AnalysisNotificationTest` (complete·markFailed·취소·failInterrupted)

## 바로 다음 할 일
1. `NotificationType` A 블록에 9개 추가 → `AnalysisNotificationTest#AC1_…` 실패 테스트(`AnalysisService.complete`에서 DONE으로 바꾼 행이 있을 때만 notify)
2. 일괄 작업 2개(`ReviewDueNotificationJob`·`WeeklySummaryNotificationJob`) cron은 `IntegrationTestBase`에서 `-`로 끈다

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (git add는 파일을 골라서)
- B 파일(`NotificationMapper`·XML, `notificationIcons.js`, `NotificationSettingsSection.vue`)에 줄을 더한다 → PR에 @JoonseobKim
- 마이그레이션 없음 (develop 최신 V57). 후속 #439 (근거 캐시 경쟁)
- PR #437(B, 오답 노트 코드) 리뷰 요청이 나에게 와 있음
