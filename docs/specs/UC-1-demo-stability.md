# UC-1 시연 안정성: 대기 작업 감시·인증 한도·실행기·응답 정리

| 항목 | 값 |
|---|---|
| 상태 | DONE <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | UC-1 (로드맵 트랙 6 사용자점검, 12/14~12/14) |
| 우선순위 | 동결 예외 (12-13 사용자 점검, 기획서 7.9절) |
| 영역 오너 | A 김동환 (S3 `frontend/src/stores/auth.js`는 공통 → PR에서 김준섭 @멘션) |
| 관련 필수 요구사항 | 발표 시연 (O-1b 배포 전에 머지) |
| 의존 spec | WP-2 AC25·AC26 멈춘 작업 감시(N3), WP-2 AC17·AC18 인증 한도(A4), F-28a 사용량, WP-5 구조 탭, WP-11 코드 검색 |
| 관련 이슈 | #484 (구현 PR `Closes #484`) |
| 승인 | 김동환 2026-12-13 ("가능한 이슈를 전부 처리해 머지 전까지 진행해" — 점검 문서 4절 UC-1 항목을 그대로 범위로 하고, 결정이 필요한 곳은 이 spec 1.1절 기본값으로 진행) |

## 1. 목적

12-13 사용자 점검(`docs/점검/2026-12-13-사용자점검.md` 3.5절)에서 시연 날 여러 사람이 한꺼번에 쓰면 생길 사고를 찾았다. 멈춘 작업 감시(`StuckJobWatchdog`)가 **대기열에서 기다리는 작업까지** 실패시키고, 발표장 공인 IP 하나에서 인증 한도에 걸리면 FE가 로그아웃한다. 이것을 O-1b 최종 배포 전에 고치고, 같은 BE 묶음의 작은 정리(B1~B4, M10, B6)를 함께 한다.

### 1.1 결정 (12-13, 사용자 지시에 따라 기본값으로)

1. **시작 시각으로 잰다**: 대기열을 거치는 작업 8종(흐름·면접 질문·면접 답 피드백·소개 자료·자소서 검증·설명 피드백·수준 전환·파일 설명)에 시작 시각 열을 더하고, 실행기에서 실제로 시작할 때 채운다. 감시는 **시작한 뒤 오래 멈춘 것만** 실패시킨다. 재시작 복구(`before = null`)는 지금처럼 대기 중인 것까지 모두 실패시킨다.
2. **분석은 QUEUED를 감시에서 뺀다**: 파이프라인은 단계를 바꿀 때마다 `updated_at`이 바뀌므로 QUEUED만 빼면 된다 (재시작 복구는 그대로).
3. **개념 다시 뽑기·퀴즈 재생성(S5)**: `analyses`에 각각 시작 시각 열을 더하고, 시작한 뒤 `task` 시간(15분)을 넘기면 감시가 실패시킨다 (퀴즈는 지금 재시작 복구와 같게 기존 퀴즈가 있으면 READY로 돌린다). 감시로 실패한 옛 실행이 늦게 끝나도 다시 요청한 결과를 덮지 않게, 기존 횟수 열(`concept_reruns`·`quiz_regenerations`)을 실행 번호로 읽어 저장·실패 기록을 그 번호일 때만 한다 (#494, Codex #495).
4. **실행기 크기(S6)**: 스레드 수·대기열 크기를 설정값(`jobs.executors.*`)으로 빼고 시연 기본값을 올린다 (분석 3·대기 100, 흐름 4·대기 100, 나머지는 그대로). 실측은 O-1b 배포 VM에서 ST-1이 한다(이 PR은 설정으로 바꿀 수 있게만).
5. **인증 한도(S4)**: `refresh` 한도도 환경변수(`AUTH_REFRESH_LIMIT`, 기본 60/분)로 받고, `deploy/README.md`에 발표장 값(로그인 60/분·가입 30/10분·갱신 300/분)을 적는다. 기본값은 바꾸지 않는다.
6. **refresh 429(S3)**: FE는 갱신이 429면 `Retry-After`(없으면 2초) 뒤 한 번 더 시도하고, 그래도 429면 **세션을 지우지 않고** 오류만 낸다 (다음 요청에서 다시 시도). 서버가 알려 준 시간보다 일찍 다시 보내지 않는다: Retry-After 동안은 재발급을 보내지 않고, 10초보다 길면 요청을 붙잡지 않고 바로 실패로 돌려준다. 앱 시작 복원이 429로 끝나면 그 시간이 지난 뒤 다시 복원하고(최대 5번), 성공하면 로그인 화면이면 돌아갈 주소로, 랜딩·가입 같은 비로그인 전용 화면이면 대시보드로, 그 밖의 공개 화면은 지금 주소로 다시 이동해 셸을 갱신한다 (리뷰·Codex #495). 401·AUTH_002 처리는 그대로. 12-23 강사 리뷰 8부터 5xx·408·연결 끊김도 로그인이 끝났다는 답이 아니므로 세션을 지우지 않고 오류만 내며, 앱 시작 복원은 2·5·10·20·30초 간격으로 다시 시도한다 (`isTransientRefreshError`, WP-3 AC24).

## 2. 수용 기준 (Acceptance Criteria)

| AC | 조건 | 기대 결과 |
|---|---|---|
| AC1 (S1) | QUEUED 분석이 `jobs.stuck.analysis`보다 오래 대기 | 감시가 실패시키지 않는다. 재시작 복구는 FAILED로 바꾼다 |
| AC2 (S1) | 진행 단계(QUEUED 아님) 분석이 `updated_at` 기준으로 오래 멈춤 | 지금처럼 FAILED·`ANALYSIS_500` |
| AC3 (S2) | 대기 작업 8종이 요청 뒤 `task`(15분)·`analysis`(30분, 수준 전환)보다 오래 **시작하지 않음** | 감시가 실패시키지 않는다 |
| AC4 (S2) | 대기 작업이 **시작한 뒤** 그 시간보다 오래 PENDING(수준 전환은 RUNNING) | FAILED (지금과 같은 오류 코드·한도 복구) |
| AC5 (S2) | 다시 요청(흐름·면접 질문·소개 자료 다시 만들기, 면접 답 다시 요청, 파일 설명 다시 요청) | 시작 시각이 비워져 새 실행이 시작할 때 다시 채워진다 |
| AC6 (S5) | 개념 다시 뽑기(RUNNING)·퀴즈 재생성(GENERATING)이 시작한 뒤 `task`보다 오래 멈춤 | 개념은 FAILED, 퀴즈는 기존 퀴즈가 있으면 READY 아니면 FAILED. 시작 전 대기는 건드리지 않는다 |
| AC7 (S6) | `jobs.executors.<이름>.threads`·`queue` 설정 | 그 값으로 실행기를 만든다. 기본값은 1.1절 4 |
| AC8 (S4) | `AUTH_REFRESH_LIMIT` 환경변수 | 갱신 한도가 그 값이다. `deploy/compose.yml`이 넘기고 `deploy/README.md`·`.env.example`에 적는다 |
| AC9 (S3) | 갱신 요청이 429 | 한 번 다시 시도, 그래도 429면 세션(accessToken)을 지우지 않고 오류. 401·AUTH_002 경로는 그대로 |
| AC10 (B1) | 코드 질문·NCS 출처·개념 노트·설명 피드백·공개 분석 목록 응답의 시각 | `+09:00`가 붙은 OffsetDateTime (다른 응답과 같은 형식). openapi 재생성 |
| AC11 (B2) | 복습 등급·복습 계획 일괄 담기 요청 검증 실패 | 한국어 메시지 |
| AC12 (B3) | 코드 검색 | DB에서 맞는 파일을 최대 200개만 읽는다. 넘으면 `truncated: true` |
| AC13 (B4) | 대시보드·학습 집계의 "열 수 있는 문항" | 내 분석 + 팀 분석을 `UNION`으로 나눠 같은 결과 (기존 학습 집계 테스트 통과) |
| AC14 (M10) | 구조 탭 Java·MyBatis XML 해석 오류 | 영어 원문 대신 한국어 고정 문구 (줄 번호는 그대로) |
| AC15 (B6) | F-31을 하지 않으므로(12-13) | `WRONG_EXPLANATION` 사용 종류·`ai-limits.wrong-explanation` 설정을 지우고 openapi·F-28a/F-28b spec 문구를 맞춘다 |

## 3. API 계약

- 경로·요청은 바꾸지 않는다. AC10은 응답 시각 형식이 `2026-12-07T10:01:00` → `2026-12-07T10:01:00+09:00`로 바뀐다 (FE는 `new Date()`로 읽어 영향 없음, 확인).
- AC15: `GET /api/me/ai-usage`의 `kind` enum에서 `WRONG_EXPLANATION`이 빠진다 (응답에는 원래 나오지 않았다).

## 4. DB 변경

`V67__job_started_at.sql` (번호는 `node scripts/next-migration.mjs`로 확인):
- `analysis_flows`, `analysis_interviews`, `interview_answers`, `analysis_pitches`, `cover_letter_checks`, `self_explanations`, `analysis_level_runs`에 `started_at DATETIME NULL`
- `analysis_files`에 `explain_started_at DATETIME NULL`
- `analyses`에 `concept_started_at DATETIME NULL`, `quiz_started_at DATETIME NULL`

## 5. 프론트엔드

`stores/auth.js` `refresh()`만 (AC9). 화면 변경 없음.

## 6. LLM

없음.

## 7. 테스트 계획

- `StuckJobWatchdogTest`(통합): AC1~AC6 — 오래된 대기 행은 남고, 시작 시각이 오래된 행만 FAILED
- 실행기 설정 바인딩 테스트(AC7), `AuthRateLimitFilter` 설정 테스트(AC8)
- FE `auth` 스토어 단위 테스트(AC9)
- 응답 형식 테스트(AC10), 검증 메시지(AC11), 코드 검색 상한(AC12), 기존 학습 집계 테스트(AC13), 구조 탭 오류 문구(AC14), `AiUsage` 테스트 정리(AC15)

## 8. 범위 밖

- 시연 VM에서 실행기 크기·한도 실측 → ST-1·O-1b
- 실행 스레드 자체가 멈췄을 때 스레드를 끊는 일 (LLM 호출 타임아웃이 맡는다)

## 9. 결정 필요

- 없음 (1.1절 기본값)

## 10. 구현 체크리스트

- [x] V67 마이그레이션, 시작 시각 채우기(실행기 진입), 감시 SQL (AC1~AC6)
- [x] 실행기 설정 (AC7), 갱신 한도·배포 문서 (AC8)
- [x] FE refresh 429 (AC9)
- [x] B1·B2·B3·B4·M10·B6 (AC10~AC15), openapi 재생성
