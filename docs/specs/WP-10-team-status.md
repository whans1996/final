# WP-10 팀 현황

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #421) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | WP-10 (로드맵 트랙 `5 확장`, 12/07~12/07) |
| 우선순위 | **PR 하나에 전부** (12-07 사용자 선택). 구현 순서는 필수(팀 현황 화면·T7·N13·#395) → 나중(K5·P13·멤버 상세 서랍). 12/14에 남은 나중 항목만 T2로 간다 (기획서 7.8절 1) |
| 영역 오너 | A 김동환. 공통·B 파일 `ErrorCode`(블록 안 추가), `NotificationType`(값 2개 추가, B `notification`), `AnalysisMapper.xml` `findViewable`(A)을 고치므로 PR에서 @JoonseobKim 멘션 |
| 관련 필수 요구사항 | ⑫ 확장 (팀 챌린지·팀 학습), ⑪ 학습 기록 |
| 의존 spec | F-20a(팀·멤버), F-20b(팀 공유 분석·문항 → 레이어 계산), F-20c(팀 목표 `achieved`), T-1a(팀 프로젝트·담당 폴더 `OwnershipPaths`), WP-1(참여 `team_project_participants`·공개 수준 `share_level`·`findViewable`), WP-7(`learning_days` 하루 퀴즈·복습·읽기 수), T-1b·F-17(면접 답변 `interview_answers`), NT-1(`NotificationService.notify`), WP-12a(`ConfirmDialog`) |
| 관련 이슈 | #363 (`Closes #363`), #395 (`Closes #395`) |
| 승인 | 김동환 2026-12-07 |

## 1. 목적

지금 팀 화면은 멤버 목록(닉네임·수준·가입일)과 팀 프로젝트의 멤버별 정답률 표가 전부다. 복습·학습 현황은 없고, "이 폴더를 설명할 수 있는 사람이 몇 명인가"를 알 수 없다. WP-10은 순위표가 아니라 **"팀이 이 코드를 얼마나 함께 이해하고 있나"**를 보이는 팀 현황 화면을 만든다 (시연 장면 6 "담당 지도, 이 폴더는 1명만 설명할 수 있어요").
함께 팀원이 공유한 분석의 설명을 읽고(K5), 서로 예상 질문을 주고받으며(P13), 담당 폴더가 실제 분석에 있는지 알리고(T7), 팀 목표 날짜를 KST로 맞추고(N13), 팀 상세의 확인을 공통 확인 창으로 바꾼다(#395).

정본 근거: 기획서 7.8절 결정 1·14, `docs/점검/2026-12-04-확장계획.md` 2부 "팀원 현황 화면 제안"·"팀 현황 사례에서 가져올 것"·"피할 것"(개인 활동량 순위), T7, N13, K5, P13, UI 개편 "팀 현황" 행, 시연 대본 장면 6.

### 1.1 12-07 사용자 결정 (AskUserQuestion)

| # | 결정 | 버린 안 |
|---|---|---|
| 1 | **새 화면 `/teams/:id/status`** (SC-41 팀 현황): 기간 7·30일, 팀 요약, 멤버 행, 프로젝트를 고르면 담당 지도. API 하나. 팀 상세(SC-23)에는 요약 한 줄과 링크. SC-29(레이어·능력단위·직무 분포)는 그대로 둔다 | SC-29에 합치기 |
| 2 | **PR 하나에 전부** (필수/나중은 구현 순서와 T2 판단에만 쓴다) | 필수 PR① + 나중 PR② · 필수만 하고 나중은 뺌 |
| 3 | K5 = **공유할 때 "내용도 공개"를 따로 켠다** (기본 꺼짐, `team_analyses.content_open`). 켜면 팀원이 공개 분석과 같은 읽기 전용 범위로 본다. 기존 공유는 꺼진 채 남아 이미 받은 동의(퀴즈만) 범위를 넘지 않는다 | 공유하면 늘 공개 · K5는 F-20b로 충족 |
| 4 | P13 = **팀원에게 질문을 보내고 답을 받는다** (LLM 없음, 새 테이블, 알림 2종) | 내 AI 면접 질문을 팀원에게 넘기기 · 뺌 |

### 1.2 용어

- **기간** `days` ∈ {7, 30}: KST 오늘을 포함한 `days`일 (`from` = 오늘 − (days−1), `to` = 오늘). 기본 7.
- **보이는 멤버**: 본인이거나 `share_level = DETAIL`. `SUMMARY`는 개인 값이 `null`이고 팀 합계에 들어간다. `HIDDEN`은 개인 값이 `null`이고 합계에서도 빠진다 (WP-1 AC13 규칙을 새 수치에도 그대로 쓴다). 닉네임·역할·`shareLevel`·담당 폴더는 늘 보인다.
- **합계 대상 멤버**: `HIDDEN`이 아닌 멤버 (본인은 자기 공개 수준을 따른다. 본인이 `HIDDEN`이면 본인 행은 보이지만 합계에서 빠진다).
- **학습 활동**: `learning_days`(WP-7)의 기간 안 `quiz_count`·`review_count` 합. **마지막 학습일** = `quiz_count + review_count + read_count > 0`인 가장 늦은 `day` (기간과 무관).
- **면접 답변 수**: 기간 안에 만든 그 회원의 `interview_answers` 중 `status = DONE` 수.
- **폴더를 이해한 멤버**: 그 프로젝트에 참여를 켠 멤버의 기준 분석(WP-1: 그 저장소의 내 최신 DONE 분석) 퀴즈 **최근 풀이**에서, 문항 → 개념 → 파일(F-20b 계산: `analysis_concepts.file_id` → `analysis_files.path`)이 그 폴더 아래(`OwnershipPaths.covers`)인 문항이 1개 이상이고 그 문항들의 정답률이 **60% 이상**인 멤버. 담당자 본인도 이 기준으로만 센다 (담당이라고 저절로 이해로 치지 않는다).
- **담당 지도의 폴더**: 그 프로젝트의 모든 멤버 담당 폴더(`team_project_ownerships`)의 합집합, 경로 순.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다: `AC1_팀_멤버가_팀_현황을_요청하면_200과_요약을_받는다()`
> BE 테스트는 다른 테스트의 데이터나 시드에 기대지 않는다. 회원·팀·분석(`DONE`)·파일·개념·퀴즈·풀이·`learning_days`를 테스트마다 넣는다.
> 권한 판단 순서는 새 팀 API에서 같다: **401 → 404 `TEAM_404`(없는 팀·멤버 아님) → 400 검증 → 대상 판단(404) → 403 → 409**.

### 필수 — 팀 현황 (BE)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 팀 T(멤버 U 팀장 DETAIL, V DETAIL, S SUMMARY, H HIDDEN)에서 기간 안 `learning_days` 퀴즈 U 3·V 2·S 4·H 5, 복습 U 1·S 2, 기간 안 DONE 분석 U 1·H 1, 기간 안 `plan_date ≤ 오늘` 복습 계획 합계 대상 5개 중 DONE 3개, 진행 중 팀 목표 2개 중 `achieved` 1개일 때 | U가 `GET /api/teams/T/status`를 보내면 | 200, `days` 7, `from`·`to`가 KST 기준이다. `summary`는 `memberCount` 4, `countedMemberCount` 3, `quizCount` 9, `reviewCount` 3, `analysisCount` 1, `reviewDue` 5, `reviewDone` 3, `reviewDoneRate` 60, `ongoingChallengeCount` 2, `achievedChallengeCount` 1 (H 값은 빠진다). 보는 사람·`DETAIL`을 뺀 `SUMMARY`가 1명이면 분석·퀴즈·복습 수가 `null`이고 `totalsHidden: true`다 (#454, WP-1 AC13) |
| AC2 | AC1에서 | U가 같은 요청을 보내면 | `members`는 팀장 먼저, 그다음 가입 순이다 (**점수 순 정렬 없음**). U·V 행은 `lastStudyDate`·`quizCount`·`reviewCount`·`interviewAnswerCount`가 있고, S·H 행은 이 값이 모두 `null`이다. 모든 행에 `userId`·`nickname`·`role`·`shareLevel`·`me`가 있다. H가 요청하면 H 자신의 행은 값이 다 보인다 |
| AC3 | AC1에서 | `days=30`이면 / `days`가 7·30 밖(`0`, `14`, `abc`)이면 / 팀 멤버가 아니거나 없는 팀이면 / 로그인 안 했으면 | 30일 기준으로 다시 센다 / 400 `COMMON_400`(`details.days`) / 404 `TEAM_404` / 401 |
| AC4 | 팀 T에 팀 프로젝트 P가 있고, U 담당 `backend/team`, V 담당 `backend/team`·`frontend`, S 담당 `docs`. 참여를 켠 U·V·S·H의 기준 분석 퀴즈 최근 풀이에서 `backend/team` 아래 문항 정답률 U 100%·V 50%·S 80%·H 100%, `frontend` 아래 문항은 V만 1/1 | U가 `GET /api/teams/T/status?projectId=P`를 보내면 | `projectId` P, `map.folders`는 경로 순 `[backend/team, docs, frontend]`다. `backend/team`: `owners` [U, V], `understoodCount` 2 (U·S, H는 숨김이라 빠지고 V는 60% 미만), `understoodBy` [U] (S는 합계만이라 이름 없음). `docs`: 문항이 없어 `understoodCount` 0. `frontend`: `understoodCount` 1, `understoodBy` [V]. 보는 사람·`DETAIL`을 뺀 `SUMMARY`가 1명이면 `understoodCount`는 `null`이고 화면은 "이해한 팀원 수는 인원이 적어 숨겼어요"를 보이며 경고를 띄우지 않는다 (#454) |
| AC5 | AC4에서 | 같은 요청이면 | 멤버 행에 `ownedPaths`(늘 보임)와 그 프로젝트 기준 `mine`·`notMine`(`{correct, total}`, T-1a 계산)이 있다. S·H 행의 `mine`·`notMine`은 `null`이다. `projectId`가 없으면 `map`은 `null`, `mine`·`notMine`은 `null`이고, 응답 `projects`(팀 프로젝트 `{id, name}` 목록)는 늘 있다 |
| AC6 | AC4에서 | `projectId`가 다른 팀의 프로젝트이거나 없는 id이면 / 1 미만이면 | 404 `TEAM_016` / 400 `COMMON_400`(`details.projectId`) |
| AC7 | 멤버가 1명인 팀이면 | 현황을 요청하면 | 200이고 `members`는 본인 한 행이다. `projectId`를 줘도 `map`은 계산하되 FE가 "팀원을 초대하면 담당 지도가 생겨요"로 바꿔 보인다 (AC12) |

### 필수 — T7 담당 폴더 확인 (BE)

| ID | Given | When | Then |
|---|---|---|---|
| AC8 | 멤버 U가 프로젝트 P에 참여를 켜 기준 분석 A가 있고 A의 파일 목록(`analysis_files`, 선별 여부 무관)에 `backend/team/X.java`가 있을 때 | `PUT /api/teams/T/projects/P/ownership` `{"paths":["backend/team","nope/dir"]}`을 보내면 | 400 `COMMON_400`, `details.paths` = "기준 분석에 없는 폴더예요: nope/dir". `{"paths":["backend/team"]}`이면 200. 기준 분석이 없으면(참여 꺼짐) 지금처럼 형식만 본다 |
| AC9 | U가 `backend/old`를 담당으로 저장한 뒤 다시 분석해 새 기준 분석에 그 폴더가 없을 때 | 팀 프로젝트 상세(`GET …/projects/P`)와 팀 현황(`?projectId=P`)을 보면 | 프로젝트 상세 멤버 행에 `missingPaths` `["backend/old"]`가 있고, 현황 `map.folders`의 그 폴더는 `missing` true다 (담당자 기준 분석에 그 폴더 아래 파일이 하나도 없음). 기준 분석이 없는 담당자의 폴더는 `missing` false (모름) |

### 필수 — 화면 (FE)

| ID | 화면 | 조건 | 기대 |
|---|---|---|---|
| AC10 | SC-41 `/teams/:id/status` | 처음 열면 | 기간 토글(7일·30일, 기본 7일, `?days=`와 동기), 팀 요약 카드(분석 수·퀴즈 수·복습 완료율 `reviewDone/reviewDue`·진행 중 목표 달성 수, "숨김 멤버 제외" 작은 글씨), 멤버 행 목록이 보인다. 순위·등수·정렬 버튼이 없다 |
| AC11 | SC-41 멤버 행 | 값이 `null`인 행 | 개인 수치 대신 `restrictedLabel`("합계만 공개"·"비공개")을 보인다. 마지막 학습일이 없으면 "아직 없음". 본인 행에 "나" 배지 |
| AC12 | SC-41 담당 지도 | 프로젝트를 고르면(`?project=`, 프로젝트가 1개면 자동 선택, 0개면 "팀 프로젝트를 등록하면 담당 지도가 생겨요" + SC-23 링크) | 폴더마다 담당자 칩, "이해한 팀원 N명"(+이름은 `understoodBy`만). `understoodCount` 1이면 "이 폴더는 1명만 설명할 수 있어요", 0이면 "아직 설명할 수 있는 팀원이 없어요" 경고, `missing`이면 "지금 분석에 없는 폴더예요" 배지. 멤버가 1명이면 지도 대신 "팀원을 초대하면 담당 지도가 생겨요" |
| AC13 | SC-23 팀 상세 | 열면 | 위쪽에 "이번 주 팀 퀴즈 N개 · 복습 완료율 N%" 한 줄과 "팀 현황 보기" 링크(SC-41). 요약 요청이 실패해도 팀 상세는 그대로 보인다 |
| AC14 | SC-29 팀 프로젝트 | 내 담당 폴더에 `missingPaths`가 있으면 | 그 폴더 칩에 "지금 분석에 없는 폴더예요" 배지. 저장 400이면 `details.paths` 문구를 고르기 아래에 보인다 |

### 필수 — N13·#395 (FE)

| ID | 대상 | 조건 | 기대 |
|---|---|---|---|
| AC15 | `teamLabels.js` `todayString`·`addDays`, 팀 목표 만들기 기본 날짜, `challengeStatusLabel` | 브라우저 시간대가 UTC이고 지금이 KST 12/08 01:00(UTC 12/07 16:00)이면 | 오늘이 `2026-12-08`이다 (`utils/seoulDate.js` `todayInSeoul()` 사용, N13) |
| AC16 | SC-23 팀장 넘기기·팀 떠나기·멤버 내보내기 | 버튼을 누르면 | `window.confirm` 대신 `ConfirmDialog`(`danger`)가 열리고 문구는 지금과 같다(`TeamDetailView.spec.js` WP-3 AC16·AC26). 취소하면 요청이 없고, 확인하면 지금과 같은 요청을 보낸다 (#395) |

### 나중 — K5 팀 분석 내용 공개

| ID | Given | When | Then |
|---|---|---|---|
| AC17 | 팀 T 멤버 U가 자기 DONE 분석 A(비공개)를 가졌을 때 | `POST /api/teams/T/analyses` `{"analysisId":A,"openContent":true}`를 보내면 | 201, `team_analyses(T, A).content_open = TRUE`. `openContent`를 빼면 false (기존 호출 그대로). `GET /api/teams/T/analyses` 항목에 `contentOpen`이 있다 |
| AC18 | AC17에서 | 공유한 사람 U가 `PUT /api/teams/T/analyses/A` `{"openContent":false}`를 보내면 / 팀장이지만 공유한 사람이 아닌 W가 보내면 / `openContent`가 없으면 | 200 `{analysisId, openContent}` / 403 `TEAM_018` "공유한 사람만 내용 공개를 바꿀 수 있습니다." / 400 `COMMON_400` |
| AC19 | A가 T에 `content_open = TRUE`로 공유됐을 때 | T의 팀원 V가 `GET /api/analyses/A`와 공개 분석 열람이 쓰는 GET들(파일 목록·파일·개념·흐름 등 `findViewable`을 거치는 것)을 보내면 | 200이고 **공개 분석을 남이 볼 때와 같은 범위**다 (선별 파일만, WP-1 V2). 수정·삭제·재분석·공개 전환 등 쓰기 요청은 지금처럼 404 `ANALYSIS_404`. `content_open = FALSE`이거나, V가 T를 떠났거나, A가 삭제·비 DONE이거나, 주인이 ACTIVE가 아니면 404 `ANALYSIS_404` |
| AC20 | SC-23 공유 확인 창 | 분석을 고르면 | "설명·개념·선별 파일도 팀원이 읽게 하기" 체크(기본 꺼짐)와 "켜면 비공개 분석이어도 팀원이 읽을 수 있어요" 안내. 공유 목록 항목: `contentOpen`이면 "분석 보기" 링크(SC-07), 공유한 사람에게는 내용 공개 켜기·끄기 스위치 |

### 나중 — P13 피어 질문

| ID | Given | When | Then |
|---|---|---|---|
| AC21 | 팀 T의 멤버 U·V | U가 `POST /api/teams/T/peer-questions` `{"toUserId":V,"question":"TeamService.leave에서 왜 FOR UPDATE를 썼나요?","projectId":P,"path":"backend/team"}`를 보내면 | 201 `{id, createdAt}`. V에게 알림 `PEER_QUESTION`("{U 닉네임}님이 질문을 보냈어요", 링크 `/teams/T/status?tab=questions`). `projectId`·`path`는 선택 |
| AC22 | AC21 | 질문이 공백뿐이거나 500자 초과 / `path` 300자 초과 / `toUserId`가 본인 / `toUserId`가 팀원이 아님 / `projectId`가 그 팀 것이 아님 / U가 답을 기다리는 질문이 이미 10개 | 400 `COMMON_400`(`details.question`·`path`) / 400 `COMMON_400`(`details.toUserId`) / 404 `TEAM_005` / 404 `TEAM_016` / 409 `TEAM_019` "답을 기다리는 질문은 최대 10개입니다." 검증 뒤 회원 행(보낸 사람·받는 사람)을 id 순으로, 그다음 팀 행을 잠가 받는 사람이 떠나는 중과 엇갈려도 교착하지 않는다 (#422). 생성은 READ COMMITTED라 잠금을 기다린 사이 커밋된 같은 사람의 질문도 상한에 센다 (#422 리뷰). 팀 행을 잠근 뒤 `projectId`를 다시 확인해 그 사이 지워졌으면 404 `TEAM_016`이다 (#422 Codex) |
| AC23 | U가 V에게 보낸 질문 Q | V가 `PUT /api/teams/T/peer-questions/Q/answer` `{"answer":"..."}`(1~2000자)를 보내면 / U나 다른 팀원이 보내면 | 200, 답과 `answeredAt` 저장(다시 보내면 고쳐 쓴다), 처음 답할 때만 U에게 알림 `PEER_ANSWER`(링크 `/teams/T/status?…&box=sent`, 보낸 함을 연다. 답 저장 중 다른 질문의 답 초안은 지우지 않는다, #422) / 403 `TEAM_020` "받은 사람만 답할 수 있습니다." 없는 Q·다른 팀 Q는 404 `TEAM_021` |
| AC24 | U·V·W가 주고받은 질문이 있을 때 | U가 `GET /api/teams/T/peer-questions?box=received` / `box=sent`를 보내면 | 받은 것 / 보낸 것만 `createdAt DESC`로, 항목 `{id, from{userId,nickname}, to{…}, question, projectId, path, answer, answeredAt, createdAt}`. `box`가 둘 밖이면 400. 보낸 사람이 `DELETE …/peer-questions/Q`하면 204, 받은 사람·다른 팀원은 403 `TEAM_022` "보낸 사람만 지울 수 있습니다." |
| AC25 | U가 T를 떠나거나 내보내지거나, 팀이 삭제되거나, U가 회원 탈퇴하면 | | 그 팀에서 U가 보내거나 받은 질문이 지워진다 (같은 트랜잭션, 다른 팀 질문은 그대로) |
| AC26 | SC-41 "질문" 탭 | 열면 | 받은 질문(답 쓰기·고치기, 2000자 세기)·보낸 질문(답 보기·지우기). 담당 지도의 폴더에서 "이 폴더 담당자에게 질문하기"를 누르면 받는 사람·프로젝트·폴더가 채워진 질문 쓰기 창이 열린다 |

### 나중 — 멤버 상세 서랍

| ID | Given | When | Then |
|---|---|---|---|
| AC27 | 팀 T의 멤버 X(DETAIL)가 최근 4주에 퀴즈를 풀었을 때 | 팀원이 `GET /api/teams/T/members/X/status`를 보내면 | 200 `{weeks:[{from, to, correct, total}] ×4 (오래된 순, KST 월요일 시작), weakConcepts:[{conceptId, name, wrong}] 최대 3개 (최근 4주 오답 많은 순, 같으면 conceptId)}`. X가 SUMMARY·HIDDEN이고 본인이 아니면 403 `TEAM_023` "이 팀원은 자세한 현황을 공개하지 않았어요.", X가 팀원이 아니면 404 `TEAM_005` |
| AC28 | SC-41 멤버 행 | 보이는 멤버 행을 누르면 | 오른쪽 서랍(모바일은 아래 시트)에 주별 정답률 막대 4개와 약한 개념(카드 링크 SC-10)이 열린다. 값이 `null`인 행은 누를 수 없다 |

## 3. API 계약

> 구현 후 `docs/api/openapi.json`과 일치해야 한다. Swagger Tag: `팀`.

### `GET /api/teams/{id}/status?days=7&projectId=12` (필수)

- 권한: 로그인 + 팀 멤버
- 응답 `200`

```json
{
  "days": 7, "from": "2026-12-02", "to": "2026-12-08",
  "summary": {
    "memberCount": 4, "countedMemberCount": 3,
    "analysisCount": 1, "quizCount": 9, "reviewCount": 3,
    "reviewDue": 5, "reviewDone": 3, "reviewDoneRate": 60,
    "ongoingChallengeCount": 2, "achievedChallengeCount": 1
  },
  "projects": [ { "id": 12, "name": "vibenote" } ],
  "projectId": 12,
  "members": [
    { "userId": 3, "nickname": "동환", "role": "OWNER", "shareLevel": "DETAIL", "me": true,
      "ownedPaths": ["backend/team"], "lastStudyDate": "2026-12-07",
      "quizCount": 3, "reviewCount": 1, "interviewAnswerCount": 2,
      "mine": { "correct": 4, "total": 5 }, "notMine": { "correct": 2, "total": 6 } },
    { "userId": 7, "nickname": "합계만님", "role": "MEMBER", "shareLevel": "SUMMARY", "me": false,
      "ownedPaths": ["docs"], "lastStudyDate": null,
      "quizCount": null, "reviewCount": null, "interviewAnswerCount": null,
      "mine": null, "notMine": null }
  ],
  "map": {
    "folders": [
      { "path": "backend/team",
        "owners": [ { "userId": 3, "nickname": "동환" }, { "userId": 5, "nickname": "준섭" } ],
        "understoodCount": 2, "understoodBy": [ { "userId": 3, "nickname": "동환" } ],
        "missing": false }
    ]
  }
}
```

- `reviewDoneRate`는 `reviewDue`가 0이면 `null`. 백분율은 반올림 정수.
- 에러: 400 `COMMON_400`(`days`·`projectId`), 401, 404 `TEAM_404`, 404 `TEAM_016`

### `PUT /api/teams/{id}/projects/{projectId}/ownership` (T7, 바뀜)

- 기준 분석이 있으면 각 경로 아래 파일이 그 분석 `analysis_files`에 있어야 한다. 없으면 400 `COMMON_400` `details.paths` "기준 분석에 없는 폴더예요: a, b". 요청·응답 모양은 그대로.
- `GET /api/teams/{id}/projects/{projectId}` 멤버 행에 `missingPaths: string[]` 추가 (본인 행은 늘, 남의 행도 담당 폴더처럼 늘 보임).

### `POST /api/teams/{id}/analyses` (K5, 바뀜)

- 요청 `{ "analysisId": 42, "openContent": true }` (`openContent` 선택, 기본 false). 응답에 `openContent` 추가. `GET /api/teams/{id}/analyses` 항목에 `contentOpen` 추가.

### `PUT /api/teams/{id}/analyses/{analysisId}` (K5, 새)

- 요청 `{ "openContent": false }` → `200` `{ "analysisId": 42, "openContent": false }`
- 에러: 400 `COMMON_400`, 401, 404 `TEAM_404`·`TEAM_006`, 403 `TEAM_018`

### `/api/teams/{id}/peer-questions` (P13, 새)

- `POST` 요청 `{ "toUserId": 5, "question": "TeamService.leave에서 왜 FOR UPDATE를 썼나요?", "projectId": 12, "path": "backend/team" }` → `201` `{ "id": 31, "createdAt": "2026-12-08T10:00:00+09:00" }`
- `GET ?box=received|sent` → `200`

```json
[ { "id": 31, "from": { "userId": 3, "nickname": "동환" }, "to": { "userId": 5, "nickname": "준섭" },
    "question": "TeamService.leave에서 왜 FOR UPDATE를 썼나요?", "projectId": 12, "path": "backend/team",
    "answer": "동시에 가입하면 10명을 넘을 수 있어서 팀 행을 잠갔어요.", "answeredAt": "2026-12-08T11:00:00+09:00",
    "createdAt": "2026-12-08T10:00:00+09:00" } ]
```

- `PUT /{qid}/answer` `{ "answer": "…" }` → `200` 위 항목 하나. `DELETE /{qid}` → `204`
- 에러: 400 `COMMON_400`, 401, 404 `TEAM_404`·`TEAM_005`·`TEAM_016`·`TEAM_021`, 403 `TEAM_020`·`TEAM_022`, 409 `TEAM_019`

### `GET /api/teams/{id}/members/{userId}/status` (서랍, 새)

```json
{ "weeks": [ { "from": "2026-11-16", "to": "2026-11-22", "correct": 3, "total": 5 } ],
  "weakConcepts": [ { "conceptId": 101, "name": "트랜잭션 격리 수준", "wrong": 3 } ] }
```

- 에러: 401, 404 `TEAM_404`·`TEAM_005`, 403 `TEAM_023`

### 새 에러 코드 (`ErrorCode` TEAM 블록, `docs/conventions.md` 표 갱신)

| 코드 | 상태 | 문구 |
|---|---|---|
| `TEAM_018` | 403 | 공유한 사람만 내용 공개를 바꿀 수 있습니다. |
| `TEAM_019` | 409 | 답을 기다리는 질문은 최대 10개입니다. |
| `TEAM_020` | 403 | 받은 사람만 답할 수 있습니다. |
| `TEAM_021` | 404 | 질문을 찾을 수 없습니다. |
| `TEAM_022` | 403 | 보낸 사람만 지울 수 있습니다. |
| `TEAM_023` | 403 | 이 팀원은 자세한 현황을 공개하지 않았어요. |

## 4. DB 변경

- Flyway: `V49__team_status_peer_questions.sql` (번호는 구현 시작 때 `node scripts/next-migration.mjs`로 다시 본다. 레인 WP-4 PR②와 겹치면 나중 머지 쪽이 `git mv`로 번호만 바꾼다)

```sql
ALTER TABLE team_analyses
    ADD COLUMN content_open BOOLEAN NOT NULL DEFAULT FALSE
        COMMENT 'WP-10 K5 팀원이 설명·개념·선별 파일을 읽을 수 있음. 기존 공유는 꺼짐';

CREATE TABLE team_peer_questions (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    team_id      BIGINT        NOT NULL,
    from_user_id BIGINT        NOT NULL,
    to_user_id   BIGINT        NOT NULL,
    project_id   BIGINT        NULL COMMENT '팀 프로젝트 (선택)',
    path         VARCHAR(300)  NULL COMMENT '폴더 (선택)',
    question     VARCHAR(500)  NOT NULL,
    answer       VARCHAR(2000) NULL,
    answered_at  DATETIME      NULL,
    created_at   DATETIME      NOT NULL,
    PRIMARY KEY (id),
    KEY idx_tpq_team_to (team_id, to_user_id, created_at),
    KEY idx_tpq_team_from (team_id, from_user_id, created_at),
    CONSTRAINT fk_tpq_team FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpq_from FOREIGN KEY (from_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpq_to FOREIGN KEY (to_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpq_project FOREIGN KEY (project_id) REFERENCES team_projects (id) ON DELETE SET NULL
);
```

- 사용 테이블: `teams`·`team_members`(`share_level`)·`team_projects`·`team_project_ownerships`·`team_project_participants`·`team_analyses`·`team_challenges`, `learning_days`, `review_plans`(`plan_date`·`status`), `analyses`·`analysis_files`·`analysis_concepts`·`quiz_attempts`·`quiz_answers`·`quiz_questions`, `interview_answers`, `notifications`
- `AnalysisMapper.xml` `findViewable`: "내 것 / 공개 / 비밀 링크" 조건에 "`content_open` 공유가 있는 팀의 멤버"를 OR로 더한다 (DONE·미삭제·주인 ACTIVE 조건은 공개와 같다).
- 팀 떠나기·내보내기는 `TeamService.leave`·`removeMember`, 회원 탈퇴는 `TeamService.removeAllOf`에서 질문을 지운다 (AC25). 회원은 soft delete(`users.status`)라 FK CASCADE가 돌지 않는다 (12-07 구현 때 바로잡음. V49 주석의 "회원 탈퇴는 FK CASCADE"는 커밋된 V 파일이라 그대로 둔다). 팀 삭제는 FK CASCADE.
- 산출물: ERD(03)·Schema.sql 새 테이블·열, 요구사항 정의서(01)·화면 설계서(06) SC-41·SC-23·SC-29, API 명세(07) 재생성.

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/teams/:id(\\d+)/status` → `views/team/TeamStatusView.vue` (SC-41, `meta.title` "팀 현황", 탭 "현황"·"질문" `?tab=`, `?days=`·`?project=` 동기) |
| 컴포넌트 | `components/team/TeamStatusSummary.vue`(요약 카드), `TeamMemberStatusList.vue`(멤버 행), `OwnershipMap.vue`(담당 지도), `PeerQuestionPanel.vue`·`PeerQuestionForm.vue`(P13), `MemberStatusDrawer.vue`(서랍). SC-23 `TeamDetailView.vue` 요약 한 줄·`ConfirmDialog` 3곳, `TeamAnalysisList.vue`·`TeamAnalysisPicker.vue` 내용 공개, SC-29 `TeamProjectView.vue` `missingPaths` 배지 |
| 공통 부품 | `ConfirmDialog`·`BaseButton`·`EmptyState` 등 WP-12a 부품. 새 공통 부품 없음 |
| API 함수 | `src/api/teams.js`: `fetchTeamStatus(id, {days, projectId})`, `updateTeamAnalysisOpen(id, analysisId, openContent)`, `fetchPeerQuestions(id, box, {signal})`, `sendPeerQuestion(id, body)`, `answerPeerQuestion(id, qid, answer)`, `deletePeerQuestion(id, qid)`, `fetchMemberStatus(id, userId)`. 기간·프로젝트를 빨리 바꿀 때 늦은 응답은 `useLatestRequest`로 버린다 |
| 상태별 UI | 로딩 스켈레톤 / 학습 기록 0이면 "이번 기간에 학습 기록이 없어요" / 에러 메시지와 다시 시도 / 404면 까닭과 "내 팀으로" 링크 (UX-17 AC39) |
| 날짜 | 모든 "오늘"·기간 표시는 `todayInSeoul()` (N13) |

## 6. LLM

없음. 새 LLM 호출·프롬프트·fixture가 없다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1~AC7 | `TeamStatusControllerTest#AC1_…`~`AC7_…` | MockMvc 통합 (Testcontainers) |
| AC4·AC5 폴더 계산 | `TeamStatusCalculatorTest` (60% 경계: 3/5 이해, 1/2 아님) | 단위 |
| AC8·AC9 | `TeamProjectControllerTest#AC8_…`·`AC9_…` (WP-10 접두어) | MockMvc 통합 |
| AC10~AC12 | `views/team/__tests__/TeamStatusView.spec.js`, `components/team/__tests__/OwnershipMap.spec.js` | Vitest |
| AC13·AC16 | `TeamDetailView.spec.js` (기존 WP-3 AC16·AC26 테스트를 `ConfirmDialog` 기준으로 고침) | Vitest |
| AC14 | `TeamProjectView.spec.js` | Vitest |
| AC15 | `components/team/__tests__/teamLabels.spec.js` (`vi.setSystemTime` + `TZ=UTC`) | Vitest |
| AC17~AC19 | `TeamAnalysisContentOpenApiTest#WP10_AC17_…`~`WP10_AC19_…` | MockMvc 통합 |
| AC20 | `TeamAnalysisPicker.spec.js`·`TeamAnalysisList.spec.js` | Vitest |
| AC21~AC25 | `TeamPeerQuestionControllerTest#WP10_AC21_…`~`WP10_AC25_…` (AC25는 `TeamService` 호출) | MockMvc 통합 |
| AC26 | `PeerQuestionPanel.spec.js` | Vitest |
| AC27·AC28 | `TeamStatusControllerTest#WP10_AC27_…`, `MemberStatusDrawer.spec.js`·`TeamStatusView.spec.js` AC28 | MockMvc·Vitest |
| 화면 | ui-verifier: SC-41(7·30일, 프로젝트 고름, 1인 팀), SC-23, SC-29 데스크톱·모바일 | Playwright |

## 8. 범위 밖

- 코드 지도(E1) 위에 담당자 색 칠하기: 코드 지도는 WP-5(12-08 당김 12/08~12/13)다. WP-10 담당 지도는 폴더 목록 형태로 하고, WP-5가 같은 `map.folders`를 지도에 올릴 수 있다.
- 팀 주간 요약 알림(NT-2·P8 주 1회 요약), 팀 알림 설정.
- 순위·등수·점수 순 정렬 (확장 계획 "피할 것", DX 사례).
- 시연 장면 6 데이터(데모 팀 프로젝트·담당 폴더·기준 분석): WP-14 시연 자동화·ST-1 시연 사전 분석에서 넣는다. WP-10은 테스트 데이터로만 확인한다.
- 비공개 저장소 분석(WP-11 K1)의 K5 공개 처리: WP-11이 R5에 따라 정한다 (지금은 공개 저장소·ZIP만 있다).
- 팀 직무 분포(WP-8 AC25)를 새 화면으로 옮기기: SC-29에 그대로 둔다 (WP-8 spec 범위 밖 줄도 12-07 승인 커밋에서 고쳤다).
- 피어 질문의 AI 채점·모범답안, 실시간 화상 면접 (Pramp의 화상 부분).

## 9. 결정 필요

- 없음 (12-07 사용자 결정 1.1절. "이해" 기준 60%와 기간 7·30일은 확장 계획 UI 표 "기간 7일·30일 선택"과 퀴즈 통과선 관례로 정했다. 다르게 하려면 승인 때 알려 주세요)
- (반대 의견) **일정**: 필수(AC1~AC16)만으로 하루, 나중(AC17~AC28: K5 접근 범위 + P13 API 4개·알림 + 서랍)까지 PR 하나면 1.5~2일로 본다. 로드맵은 12/08 하루이고 같은 날 레인에서 WP-4 PR②가 돈다. 필수부터 구현하고, 12/08 저녁에 나중이 남으면 WP-10 끝을 12/09로 미루고 WP-9(12/09~12/10)를 하루 밀지, 남은 나중을 T2로 넘길지 그때 정한다 (규칙: 일정 바로 반영).

## 10. 구현 체크리스트

- [x] 브랜치 `feature/WP-10-team-status`
- [x] Flyway `V49__team_status_peer_questions.sql` (12-07 `next-migration.mjs`로 V46 확인, 같은 날 WP-7b V48이 먼저 머지돼 `git mv`로 V49)
- [x] 필수 AC1~AC16 실패 테스트 → 구현 (BE AC1~AC9·FE AC10~AC16 ✅ 12-07)
- [x] 나중 AC17~AC28 실패 테스트 → 구현 (12-07)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신, `docs/conventions.md` TEAM 에러 코드 표
- [x] contract-checker 통과 (12-07)
- [x] ui-verifier 통과 (SC-41·SC-23·SC-29, 데스크톱·모바일) (12-07)
- [x] reviewer 지적 사항 반영 (반드시 0건, 권장 반영 b502bc45. Codex P2 3건 → #422)
- [x] 산출물 반영 (01 요구사항, 03 ERD·Schema.sql, 06 SC-41·SC-23·SC-29, 07 재생성) (12-07)
- [x] PR CI 초록, PR 본문 `Roadmap: WP-10`, `Closes #363`, `Closes #395`, @JoonseobKim 멘션(ErrorCode·NotificationType)
- [x] 상태 DONE (PR #421, 머지 직전 완료 표시)
