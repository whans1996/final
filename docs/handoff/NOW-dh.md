# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-09 10:19 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NT-2-a-notifications

## 현재 기능
NT-2 헤더 알림 A 이벤트 (spec `docs/specs/NT-2-a-notifications.md`, APPROVED) · 브랜치 `feature/NT-2-a-notifications` — **AC1~AC17 구현·테스트 green, /pr-review 전**

## 진행 상태
- [x] AC1~AC4 분석 완료·실패 (`AnalysisService.complete`·`markFailed`·`failInterrupted`, `AnalysisNotificationTest` 8개)
- [x] AC5~AC10 `learning.ReviewDueNotificationJob`·`WeeklySummaryNotificationJob` (`NotificationService.notifyOnceSince`, 테스트 9개)
- [x] AC11~AC15 `team.TeamNotifier` 커밋 뒤 알림 (`TeamNotificationTest` 11개)
- [x] AC16·AC17 FE 아이콘·설정 이름 9종 (Vitest), openapi.json enum 갱신
- [x] 산출물 01·06 문장, spec 구현 주의 갱신 (팀 알림 AFTER_COMMIT, 감시 한 행씩)
- [ ] ui-verifier (헤더 드롭다운·설정, 데스크톱·모바일·다크) + 스크린샷 → `docs/산출물/screens/NT-2-*.png`, 화면설계서 2-1절
- [ ] contract-checker, reviewer, 전체 BE 검증(pre-push)

## 바로 다음 할 일
1. `/clear` → `/pr-review`: verifier 전체 → reviewer → contract-checker → ui-verifier(BE local + FE dev, 알림은 `INSERT INTO notifications`로 9종 넣어 확인)
2. PR 본문 "공통 코드 변경"에 @JoonseobKim: B 파일(NotificationService·Mapper·XML `notifyOnceSince`/`existsSince`/`markReadBefore`, notificationIcons.js·NotificationSettingsSection.vue, NotificationItem.spec.js·NotificationSettingsSection.spec.js 예시 타입), 공통(IntegrationTestBase·application.yml cron, SelfExplainPanel.spec.js 날짜 고침 a86f7a6)

## 막힌 점
없음

## 주의
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (git add는 파일을 골라서)
- `SelfExplainPanel.spec.js`의 resetsAt 고정값(12/09 0시)이 지나 develop에서도 2개 실패하던 것을 고쳤다 → 상대에게 알림. `aiUsage.spec.js`도 고정 날짜가 있으나 지금은 통과
- 커밋 hook BE 관련 테스트가 6~9분 걸린다
- PR #437(B, 오답 노트 코드) 리뷰 요청이 나에게 와 있음
