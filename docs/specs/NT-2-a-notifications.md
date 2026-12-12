# NT-2 헤더 알림 A 이벤트 (분석·복습·주간 요약·팀)

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #441) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | NT-2 (로드맵 항목, 트랙 2 학습·팀·면접, 12/09~12/11) |
| 우선순위 | T1 (12/14 기능 동결 전, 결정로그 11-27) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프·팀) |
| 관련 필수 요구사항 | 없음 (결정로그 11-27 "새 기능: 헤더 알림") |
| 의존 spec | NT-1 (알림 기반 `NotificationService.notify`·`NotificationType`·알림 끄기 `notification_mutes`), WP-3 (알림 종류별 끄기 AC27·AC28, 팀장 넘김 AC12·AC13·AC14), WP-7 (오늘 복습 `ReviewPlanService.countDue` AC27, `learning_days`), WP-2 (멈춘 작업 감시 AC25), F-20a~c (팀·공유·팀 목표) |
| 관련 이슈 | 없음. 확장 계획 U4(복습 알림)·P8(요약을 알림함으로, 메일은 7.8절 35로 뺌)을 이 항목에서 처리한다 |
| 승인 | 김동환 2026-12-09 |

## 1. 목적

헤더 종 아이콘에 **A 영역에서 생긴 일**을 더한다: 내 분석이 끝났거나 실패함, 오늘 복습할 카드, 지난주 학습 요약, 팀 활동(분석 공유·팀 목표·가입·내보내기·팀장 넘김).
분석을 맡겨 두고 다른 화면에 가 있어도 결과를 놓치지 않게 하고, 복습·팀 시나리오로 다시 불러온다 (결정로그 11-27, 확장 계획 U4·P8).
NT-1 계약대로 **`NotificationType` 상수 추가와 `notify(...)` 호출**만 하고, 알림 테이블·API·드롭다운은 바꾸지 않는다. 새 테이블·마이그레이션은 없다.

### 1.1 결정 (12-09 사용자 선택)

1. 분석 실패 알림은 **사용자가 직접 누른 취소만 빼고 모두**: 파이프라인 오류·실행기 거절(`markFailed`), 서버 재시작·멈춤 감시(`failInterrupted`)
2. 오늘 복습 알림은 **매일 08:00 일괄 작업**이 하루 1개 만든다
3. 팀 활동은 **분석 공유, 팀 목표 생성, 새 팀원 가입, 내보내기·팀장 넘김** 다섯 가지 (피어 질문·답은 WP-10이 이미 알린다)
4. P8은 **개인 주간 요약**을 넣는다 (월요일 08:00, 지난주 분석·퀴즈·복습 수). 팀 주간 요약은 넣지 않는다

### 1.2 문장 규칙 (NT-1 3절)

- 문장은 호출하는 쪽이 주어 없이 만든다. actor가 있으면 FE가 앞에 "{닉네임}님이 "를 붙인다
- 제목·이름은 `NotificationService.clip(값, 40)`으로 줄인다 (아래 표의 `{…}`)
- 링크는 FE 라우터 경로 (`/`로 시작)

| 종류 (`NotificationType`) | 받는 사람 | actor | message | link |
|---|---|---|---|---|
| `ANALYSIS_DONE` | 분석 주인 | 없음 | `분석이 끝났어요 · {분석 제목}` | `/analyses/{id}` |
| `ANALYSIS_FAILED` | 분석 주인 | 없음 | `분석이 실패했어요 · {분석 제목}` | `/analyses/{id}` |
| `REVIEW_DUE` | 복습할 카드가 있는 회원 | 없음 | `오늘 복습할 카드가 {n}장 있어요` | `/review` |
| `WEEKLY_SUMMARY` | 지난주 활동이 있는 회원 | 없음 | `지난주 학습 요약 · 분석 {a}개 · 퀴즈 {q}문항 · 복습 {r}장` | `/dashboard` |
| `TEAM_ANALYSIS_SHARED` | 공유한 사람을 뺀 팀원 | 공유한 사람 | `팀에 분석을 공유했어요 · {분석 제목}` | `/teams/{t}/analyses/{a}` |
| `TEAM_CHALLENGE_CREATED` | 만든 사람을 뺀 팀원 | 만든 팀장 | `팀 목표를 만들었어요 · {분석 제목}` | `/teams/{t}` |
| `TEAM_MEMBER_JOINED` | 팀장 | 가입한 회원 | `팀에 들어왔어요 · {팀 이름}` | `/teams/{t}` |
| `TEAM_MEMBER_REMOVED` | 내보내진 회원 | 팀장 | `회원님을 팀에서 내보냈어요 · {팀 이름}` | `/teams` |
| `TEAM_OWNER_CHANGED` | 새 팀장 | 이전 팀장 | `회원님에게 팀장을 넘겼어요 · {팀 이름}` | `/teams/{t}` |

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_분석이_DONE이_되면_주인에게_완료_알림을_넣는다()`.
> 모든 알림은 NT-1 AC6 규칙을 그대로 따른다: 받는 사람이 탈퇴했거나 그 종류를 껐으면(WP-3 AC27) 넣지 않고, 받는 사람 == actor면 넣지 않는다.

### 분석 (BE)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 회원 U의 분석 A(제목 "todo-app")가 진행 중일 때 | 파이프라인이 끝나 `AnalysisService.complete(A)`가 DONE으로 바꾸면 | U에게 `ANALYSIS_DONE` 1개 (1.2절 표). 같은 트랜잭션에서 넣어 완료가 롤백되면 알림도 없다. **그사이 이미 끝났거나(DONE·FAILED·취소) U가 탈퇴해 DONE으로 바꾸지 못하면** 알림 없음. 제목이 40자를 넘으면 39자 + `…` |
| AC2 | U의 분석 A가 진행 중일 때 | 파이프라인 오류(`AnalysisFailedException`·예기치 못한 예외)나 실행기 거절로 `markFailed`가 FAILED로 바꾸면 | U에게 `ANALYSIS_FAILED` 1개. **바꾼 행이 없으면**(이미 DONE·FAILED, 사용자가 취소한 뒤 파이프라인이 멈추며 부른 경우 포함) 알림 없음 |
| AC3 | U가 진행 중인 분석을 | 취소하면 (`POST /api/analyses/{id}/cancel`, WP-4 AC9) | 알림 없음 (내가 한 일). 그 뒤 파이프라인이 `markFailed`를 불러도 AC2에 따라 없음 |
| AC4 | 진행 중인 미삭제 분석 A1(U1)·A2(U2)와 이미 DONE인 A3이 있을 때 | 서버 재시작 복구나 멈춘 작업 감시가 `failInterrupted(message, before)`로 FAILED로 바꾸면 | **실제로 바뀐 분석마다** 주인에게 `ANALYSIS_FAILED` 1개 (A1→U1, A2→U2). A3과 `before`보다 최근에 움직인 분석에는 알림 없음. 바꾼 수(반환값)는 지금과 같다 |

### 오늘 복습 (BE)

| ID | Given | When | Then |
|---|---|---|---|
| AC5 | 활성 회원 U는 공개 카드 복습이 밀린 것 2장 + 오늘 1장, V는 0장일 때 | 복습 알림 작업 `ReviewDueNotificationJob.run()` (매일 08:00 Asia/Seoul, `notification.review-due-cron`, `-`이면 돌지 않음) | U에게 `REVIEW_DUE` `오늘 복습할 카드가 3장 있어요` 1개 (수는 `countDue`와 같다, 숨긴 카드 제외). V에게는 없음. 탈퇴한 회원·`REVIEW_DUE`를 끈 회원에게도 없음 |
| AC6 | AC5 뒤 같은 날 | 작업이 다시 돌면 | U의 오늘(Asia/Seoul 0시 이후) `REVIEW_DUE`가 이미 있으니 새로 넣지 않는다 (하루 1개) |
| AC7 | U에게 어제 만든 안 읽은 `REVIEW_DUE`가 있을 때 | 오늘 작업이 U에게 새 `REVIEW_DUE`를 넣으면 | 어제 것은 읽음이 된다 (배지에 복습 알림이 하나만 남는다). 오늘 넣지 않으면(복습 0장) 어제 것은 그대로다. 다른 종류 알림은 건드리지 않는다 |
| AC8 | 회원 3명 중 1명 처리에서 예외가 나도 | 작업이 돌면 | 나머지 2명은 알림을 받는다 (회원마다 따로 트랜잭션, 실패는 로그만) |

### 주간 요약 P8 (BE)

| ID | Given | When | Then |
|---|---|---|---|
| AC9 | 오늘이 월요일 12/14이고, U는 지난주(12/07 월 00:00 ~ 12/13 일 23:59:59, Asia/Seoul)에 분석 DONE 2개(요청 시각 기준, 삭제하지 않은 것)·퀴즈 15문항(`learning_days.quiz_count` 합)·복습 8장(`review_count` 합)이 있을 때 | 주간 요약 작업 `WeeklySummaryNotificationJob.run()` (월요일 08:00, `notification.weekly-summary-cron`, `-`이면 돌지 않음) | U에게 `WEEKLY_SUMMARY` `지난주 학습 요약 · 분석 2개 · 퀴즈 15문항 · 복습 8장` 1개. **세 값이 모두 0인 회원은 없음**. 0인 항목도 문장에 `0`으로 남는다. 경계: 12/13 23:59:59의 기록은 세고 12/14 00:00:00의 기록과 FAILED 분석은 세지 않는다 |
| AC10 | AC9 뒤 같은 주에 | 작업이 다시 돌면 | 이번 주 월요일 0시 이후 `WEEKLY_SUMMARY`가 이미 있으니 새로 넣지 않는다. 회원마다 따로 트랜잭션(AC8과 같다) |

### 팀 (BE)

| ID | Given | When | Then |
|---|---|---|---|
| AC11 | 팀 T(이름 "SSAFY 7반")에 팀장 O, 팀원 M1·M2가 있을 때 | M1이 분석 A(제목 "todo-app")를 T에 공유하면 (`POST /api/teams/{T}/analyses`) | O·M2에게 `TEAM_ANALYSIS_SHARED` (actor M1) 각 1개, M1에게는 없음. 공유가 거절되면(TEAM_007·008·009, 404) 알림 없음 |
| AC12 | AC11의 팀에서 | O가 공유 분석 A로 팀 목표를 만들면 (`POST /api/teams/{T}/challenges`) | M1·M2에게 `TEAM_CHALLENGE_CREATED` (actor O) 각 1개, O에게는 없음. 거절(TEAM_006·011·012 등)이면 없음 |
| AC13 | 팀 T에 팀장 O가 있을 때 | 회원 N이 초대 코드로 가입하면 (`POST /api/teams/join`) | O에게 `TEAM_MEMBER_JOINED` (actor N) 1개. 다른 팀원에게는 없음. 가입이 거절되면(TEAM_001·002·003·017·409) 없음 |
| AC14 | 팀 T에서 | 팀장 O가 M1을 내보내면 (`DELETE /api/teams/{T}/members/{M1}`) / M1이 스스로 떠나면 (`DELETE /api/teams/{T}/members/me`) | M1에게 `TEAM_MEMBER_REMOVED` (actor O, link `/teams`) 1개 / 알림 없음 |
| AC15 | 팀 T에 팀장 O, 팀원 M1(먼저 가입)·M2가 있을 때 | O가 M2에게 팀장을 넘기거나(`PUT /api/teams/{T}/owner`, WP-3 AC12) / O가 팀을 떠나거나(AC13) / O가 탈퇴해(AC14) 가장 먼저 가입한 M1이 팀장이 되면 | 새 팀장(M2 / M1 / M1)에게 `TEAM_OWNER_CHANGED` (actor O) 1개. 혼자라 팀이 지워지면 알림 없음. 탈퇴로 넘겼으면 actor가 마스킹 닉네임으로 보인다 (NT-1 AC9) |

### 프론트엔드

| ID | Given | When | Then |
|---|---|---|---|
| AC16 | 헤더 알림 드롭다운에 9종이 있을 때 | | 종류별 아이콘이 보인다 (`notificationIcons.js`: `ANALYSIS_DONE` `CircleCheck`, `ANALYSIS_FAILED` `CircleAlert`, `REVIEW_DUE` `CalendarClock`, `WEEKLY_SUMMARY` `ChartColumn`, `TEAM_ANALYSIS_SHARED` `Share2`, `TEAM_CHALLENGE_CREATED` `Target`, `TEAM_MEMBER_JOINED` `Users`, `TEAM_MEMBER_REMOVED` `UserMinus`, `TEAM_OWNER_CHANGED` `Crown`). 누르면 1.2절 link로 간다 (NT-1 AC16 그대로) |
| AC17 | 내 설정 > 알림 (`/me/settings#notifications`) | | 9종이 `기타 알림` 대신 이름으로 보인다 (`분석 완료`, `분석 실패`, `오늘 복습할 카드`, `주간 학습 요약`, `팀 분석 공유`, `새 팀 목표`, `새 팀원`, `팀에서 내보냄`, `팀장 넘김`). 끄면 그 종류가 더 오지 않는다 (WP-3 AC27 그대로) |

## 3. API 계약

새 API·바뀐 API 없음. 응답 스키마의 `type` 허용값(`NotificationType` enum)에 9개가 더해져 `docs/api/openapi.json`이 바뀐다 (`GET /api/notifications`, `GET·PUT /api/users/me/notification-settings`).

```json
{
  "id": 87, "type": "ANALYSIS_DONE",
  "message": "분석이 끝났어요 · todo-app",
  "link": "/analyses/42",
  "actor": null,
  "read": false, "createdAt": "2026-12-09T15:20:04+09:00"
}
```

```java
// com.vibenote.notification.NotificationType — A 블록에만 더한다 (conventions 9절)
// ── ANALYSIS·REVIEW·TEAM (A NT-2) ──
PEER_QUESTION, PEER_ANSWER,          // WP-10 (있음)
ANALYSIS_DONE, ANALYSIS_FAILED,      // NT-2
REVIEW_DUE, WEEKLY_SUMMARY,          // NT-2 (U4·P8)
TEAM_ANALYSIS_SHARED, TEAM_CHALLENGE_CREATED, TEAM_MEMBER_JOINED, TEAM_MEMBER_REMOVED, TEAM_OWNER_CHANGED,
```

## 4. DB 변경

- Flyway: **없음** (`type`이 `VARCHAR(40)`, 가장 긴 `TEAM_CHALLENGE_CREATED`도 22자)
- 사용 테이블: `notifications`·`notification_mutes`(읽기·쓰기, 기존 인덱스 `idx_notifications_recipient_created`로 "오늘·이번 주 이미 있음"을 본다), `analyses`, `review_plans`, `learning_days`, `teams`·`team_members`·`team_analyses`·`team_challenges`, `users`
- 새 Mapper 메서드 (요지)
  - `NotificationMapper` (B 파일, A가 메서드만 더함): `existsSince(recipientId, type, since)`, `markReadBefore(recipientId, type, before, now)` (AC6·AC7·AC10). 둘을 쓰는 `NotificationService.notifyOnceSince(…, since, markOlderRead)` (B 파일, 일괄 작업 전용)
  - `AnalysisMapper`: `findInterrupted(before)`로 바꿀 분석을 고르고(user_id·id 순) 분석마다 회원 행을 잠근 뒤 `failInterrupted(id, …, before)`로 같은 조건에서 한 행씩 바꾼다. 1행이면 알림 (AC4. 구현 때 `FOR UPDATE` 대신 이 방식으로 바꿨다: analyses를 먼저 잠그면 알림 INSERT의 users 공유 잠금과 `complete`·탈퇴의 users → analyses 순서가 엇갈린다). 분석 한 건씩 새 트랜잭션(REQUIRES_NEW)으로 처리하고, 한 건이 실패하면(알림 INSERT 오류·잠금 대기 초과) 그 분석만 그대로 두고 로그를 남긴 뒤 계속한다. 재시작 복구가 기동을 막거나 감시 회차가 통째로 롤백되지 않게 하려는 것이다 (리뷰, `InterruptedAnalysisNotificationTest`)
  - `ReviewPlanMapper`: `findDueCounts(today)` — 활성 회원별 공개 카드 밀린·오늘 TODO 수(>0만), `countDue`와 같은 조건 (AC5)
  - 주간 집계: `learning_days` 합과 `analyses` DONE 수를 회원별로 (지난주 범위) 한 번에 (AC9)
  - `TeamMapper`: 알림 문장용 분석 제목 `findAnalysisTitle(analysisId)`. 팀원 목록은 기존 `findMembers` 사용

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | 새 화면 없음 |
| 컴포넌트 | `src/components/notification/notificationIcons.js` 9줄 (B 파일), `src/components/settings/NotificationSettingsSection.vue` `LABELS` 9줄 (B 파일). WP-10이 같은 방식으로 2줄씩 더했다 |
| store·API 함수 | 바뀌지 않음 |
| 상태별 UI | NT-1 그대로 |
| 산출물 | 화면 설계서 2-1절 알림 드롭다운에 A 알림이 섞인 스크린샷 1장, 내 설정 알림 목록 |

## 6. LLM (AI 기능만)

해당 없음.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC3 | `AnalysisNotificationTest#AC1_…`~`AC3_…` (`AnalysisService.complete`·`markFailed`·취소 API) | 통합 (Testcontainers) |
| AC4 | `AnalysisNotificationTest#AC4_…` (`failInterrupted` with/without `before`) | 통합 |
| AC5~AC8 | `ReviewDueNotificationJobTest#AC5_…`~`AC8_…` (고정 `Clock`, 끈 회원·탈퇴 회원, 한 회원 실패) | 통합 |
| AC9·AC10 | `WeeklySummaryNotificationJobTest#AC9_…`·`AC10_…` (고정 `Clock` 월요일, 일요일 23:59:59·월요일 00:00 경계) | 통합 |
| AC11~AC15 | `TeamNotificationTest#AC11_…`~`AC15_…` (MockMvc로 공유·목표·가입·내보내기·넘기기·떠나기, 탈퇴는 `UserWithdrawalService`) | MockMvc 통합 |
| AC16 | `components/notification/__tests__/notificationIcons.spec.js` (9종 아이콘, 모르는 종류 Bell 유지) | Vitest |
| AC17 | `components/settings/__tests__/NotificationSettingsSection.spec.js` (9종 이름) | Vitest |
| AC16·AC17 | ui-verifier (헤더 드롭다운·설정, 데스크톱·모바일, 라이트·다크) | 화면 |
| 전체 | `NotificationServiceTest`에 한 줄 — 모든 종류 이름이 40자 이하 (`type VARCHAR(40)`) | 단위 |

## 8. 범위 밖

- 새 알림 API·전용 `/notifications` 화면, 알림 묶기("외 n개"), 실시간 푸시(SSE)·브라우저·메일 알림 (NT-1 범위 밖 그대로, 메일은 7.8절 35)
- 팀 주간 요약(팀 분석 수·복습 완료율, WP-10 범위 밖에 적힌 것), 받는 주기 고르기(일간/주간), 요약 시각 개인 설정
- 팀이 지워질 때 팀원 알림, 팀 목표 달성·마감 알림, 팀 프로젝트 참여·담당 변경 알림, 공유 해제 알림
- 실행 흐름·면접 질문·소개 자료·파일 설명·퀴즈 재생성(요청 시 작업)의 완료·실패 알림 (화면 안에서 상태를 보여 준다)
- 분석 화면을 보고 있는 동안 완료 알림을 자동으로 읽음 처리
- 시연 데이터(`demo` 프로필)에 알림 시드 넣기 → 필요하면 WP-14

## 9. 결정 필요

- (없음. 12-09 질문 4개 답 1.1절 반영)

### 구현 주의

- 잠금 순서: `complete`는 users → analyses 순으로 잠근 뒤 알림을 넣는다 (지금 순서 그대로). `markFailed`·`failInterrupted`도 회원 행을 먼저 잠근다(탈퇴했으면 건너뜀). 팀 알림은 **구현 때 커밋 뒤로 바꿨다** (`team.TeamNotifier`): 각 Service가 users·teams를 잠근 트랜잭션 안에서 받는 사람을 정하고, 커밋된 뒤(`@TransactionalEventListener` AFTER_COMMIT) 새 트랜잭션에서 넣는다. `insertForActive`가 받는 사람 users 행에 공유 잠금을 거는데, teams를 잡은 채 다른 회원 행을 기다리면 그 회원의 떠나기·가입(users → teams)과 엇갈려 교착이 날 수 있기 때문이다. 거절·롤백되면 커밋이 없으니 알림도 없다(AC11~AC15 그대로). 그래서 팀 알림 테스트(`TeamNotificationTest`)는 롤백하는 `TeamTestSupport` 대신 커밋되는 요청으로 확인한다.
- `markFailed`는 `REQUIRES_NEW`라 알림도 그 새 트랜잭션 안에서 넣는다 (AFTER_COMMIT 콜백에서도 불린다).
- 일괄 작업 두 개는 `NotificationPurgeJob`처럼 `@Scheduled(cron = "${…}", zone = "Asia/Seoul")`. `IntegrationTestBase`에서 두 cron을 `-`로 끈다 (감시 작업과 같은 방식).
- A가 B 파일(`NotificationMapper`·XML, `NotificationService.notifyOnceSince`, `notificationIcons.js`, `NotificationSettingsSection.vue`, 테스트 `NotificationItem.spec.js`·`NotificationSettingsSection.spec.js`의 '모르는 종류' 예시 `ANALYSIS_DONE` → `SOMETHING_NEW`)와 공통 파일(`IntegrationTestBase` cron 2줄, `application.yml` cron 2줄)에 줄을 더하므로 PR 본문 "공통 코드 변경"에 @JoonseobKim.
- 팀 이름은 `VARCHAR(30)`이라 40자 줄임이 생기지 않는다 (AC13 테스트는 30자 그대로 확인).

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/NT-2-a-notifications`
- [x] Flyway 마이그레이션 (없음 확인)
- [x] AC별 실패 테스트 작성 (red 확인. AC5~AC10 일괄 작업 테스트는 구현과 함께 썼다)
- [x] BE 구현 (green)
- [x] FE 구현 (green)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신 (enum 허용값)
- [x] contract-checker 통과 (0건)
- [x] ui-verifier 통과 (FE 변경 시, 데스크톱·모바일·다크. 알림 API 응답을 9종으로 바꿔 확인)
- [x] reviewer 지적 사항 반영 (P3 5건: 재시작 복구 알림 테스트 추가, CODEOWNERS·NT-1 spec·로드맵 문구, 체크리스트, 스크린샷)
- [x] 산출물 반영 (화면 설계서 2-1절 문장·스크린샷, 요구사항 정의서 NT-2 행)
- [x] PR 본문 "공통 코드 변경"에 @JoonseobKim (B 파일 4개)
- [x] PR CI 초록
- [x] 상태 DONE (PR 머지 전 완료 표시)
