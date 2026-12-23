---
name: 날짜·시간 타입 (DATETIME·TIMESTAMP)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/datetime.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020404_19v4
---

## summary

MySQL에서 날짜와 시각을 함께 저장하는 타입은 DATETIME과 TIMESTAMP다. 담을 수 있는 기간과 시간대를 바꿔 주는지가 달라서, "언제"를 어떤 뜻으로 저장하느냐에 따라 고른다.

## body

## 핵심
- 왜이코드 스키마는 `created_at`·`done_at` 같은 시각에 `DATETIME`, 복습 날짜 `review_plans.plan_date`에 `DATE`를 쓴다. Java에서는 각각 `LocalDateTime`·`LocalDate`로 주고받는다.
- 담는 기간이 다르다. `DATETIME`은 1000년부터 9999년까지, `TIMESTAMP`는 1970-01-01 00:00:01 UTC부터 2038-01-19 03:14:07 UTC까지다.
- 시간대 처리가 다르다. `TIMESTAMP`는 넣을 때 연결(세션)의 `time_zone` 기준 시각을 UTC로 바꿔 두고, 꺼낼 때 그 순간 세션의 시간대로 되돌린다. `DATETIME`은 받은 값을 바꾸지 않고 그대로 둔다.
- 1초보다 작은 단위는 괄호 안 자릿수(0~6)로 정한다. 적지 않으면 0자리라 초 단위까지만 남고, 자릿수를 넘는 값은 반올림된다.

## 주의
- `NOW()`와 `DEFAULT CURRENT_TIMESTAMP`는 세션 시간대 기준의 현재 시각이다. 세션이 UTC면 한국 시각보다 9시간 이른 값이 저장된다.
- 하루치 행을 찾을 때 `DATE(started_at) = '2026-12-24'`처럼 컬럼을 함수로 감싸면 그 컬럼의 인덱스를 쓰기 어렵다. `>= 그날 AND < 다음 날` 범위로 쓴다.
- 2038년을 넘을 수 있는 값(만료일, 장기 예약)을 `TIMESTAMP`에 넣으면 범위 밖이라 저장되지 않는다.

## summary-beginner

달력 날짜와 시계 시각을 함께 적는 칸이에요. DATETIME은 적은 숫자를 그대로 두고, TIMESTAMP는 세계 표준시로 바꿔 두었다가 꺼낼 때 보는 사람의 시간대로 다시 바꿔 보여 줘요.

## summary-junior

`DATETIME`은 시간대 변환 없이 값을 저장하고, `TIMESTAMP`는 세션 `time_zone`을 기준으로 UTC와 오가며 저장·조회한다. 범위(2038년 한계)와 소수 초 자릿수 `(fsp)`를 함께 보고 컬럼 타입을 정한다.

## summary-senior

`TIMESTAMP`는 "한 시점"을 저장해 연결마다 현지 시각으로 보여 주는 대신 2038년 한계와 세션 설정 의존을 떠안는다. `DATETIME`은 넣은 값이 그대로 나와 예측하기 쉽지만, 어느 시간대 값인지는 팀의 약속으로만 남는다.

## body-beginner

두 타입은 모두 "2026년 12월 24일 20시 0분 0초"처럼 날짜와 시각을 함께 담아요. 다른 점은 보관하는 방법이에요.

DATETIME은 수첩에 "20시"라고 적어 두는 것과 같아요. 서울에서 보든 런던에서 보든 "20시"로 읽혀요. TIMESTAMP는 적을 때 세계 표준시로 바꿔 적어 두었다가, 읽는 사람의 시간대에 맞춰 다시 바꿔 보여 줘요. 그래서 읽는 쪽 시간대 설정이 바뀌면 보이는 숫자도 바뀌어요.

또 TIMESTAMP는 담을 수 있는 기간이 짧아서 2038년 1월 19일까지만 담아요. DATETIME은 9999년까지 담을 수 있어요.

## 용어
- **UTC**: 세계 표준시예요. 나라마다 다른 시각을 하나의 기준으로 맞출 때 써요. 한국 시각은 UTC보다 9시간 빨라요.
- **시간대(time zone)**: 지역마다 다른 시각 기준이에요. MySQL은 연결마다 `time_zone` 값으로 정해요.
- **DATE**: 시각 없이 날짜만 담는 타입이에요. 왜이코드의 복습 날짜가 이 타입이에요.
- **소수 초**: 1초보다 작은 단위예요. `DATETIME(3)`이면 1000분의 1초까지 담아요.

학습 기록 시각, 복습 날짜, 퀴즈를 푼 시각처럼 "언제"를 저장하는 컬럼을 만들 때 이 타입들 중 하나를 고르게 돼요.

## body-junior

## 값이 오가는 순서
1. 커넥션이 열리면 그 세션의 `time_zone`이 정해진다. 따로 바꾸지 않으면 서버 전역 값을 따른다. 왜이코드는 `application.yml`의 `connection-init-sql`로 연결마다 `SET time_zone = '+09:00'`을 실행한다.
2. 매퍼가 `#{startedAt}`으로 `LocalDateTime`을 넘기면 `DATETIME` 컬럼은 그 숫자를 그대로 저장하고, `TIMESTAMP` 컬럼은 세션 시간대의 시각으로 해석해 UTC로 바꿔 저장한다.
3. 조회하면 `TIMESTAMP`는 조회하는 세션의 시간대로 다시 바꿔 돌려준다. 넣은 세션과 읽는 세션의 시간대가 같으면 두 타입 결과가 같고, 다르면 `TIMESTAMP`만 시차만큼 움직인다.

## 고르는 기준
- 날짜만 뜻이 있는 값(복습 날짜, 생일): `DATE`.
- 일어난 시각을 기록하고 한 시간대로만 운영하는 값: `DATETIME`에 기준 시간대를 정해 넣는다.
- 2038년을 넘을 수 있는 값: 반드시 `DATETIME`.
- 정렬 순서를 밀리초까지 가려야 하는 기록: `DATETIME(3)`처럼 자릿수를 적는다.

## 주의
- `updated_at ... DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`는 행의 다른 값이 실제로 바뀔 때만 갱신된다. 같은 값으로 `UPDATE`하면 그대로다.
- 소수 초가 반올림되므로, 저장 전 `LocalDateTime`과 조회한 값을 `equals`로 비교하는 테스트는 자릿수가 다르면 실패한다.

## body-senior

핵심 질문은 "시점"을 저장하느냐 "벽시계 숫자"를 저장하느냐다. `TIMESTAMP`는 시점을 저장하므로 여러 시간대 사용자에게 각자의 현지 시각을 보여 주기 쉽지만, 같은 행이 세션 설정에 따라 다른 숫자로 읽히고 2038년이라는 끝이 있다. `DATETIME`은 세션과 상관없이 같은 숫자가 나오지만, 그 숫자가 어느 시간대인지는 스키마 어디에도 남지 않는다.

## 다른 선택지
- 모든 시각을 UTC `DATETIME`으로 저장하고 화면에서만 사용자 시간대로 바꾸는 방식: 해외 사용자가 생길 서비스라면 경계가 가장 단순하다.
- 한국 시각 `DATETIME`으로 저장하는 방식: 한 나라만 대상이면 SQL로 바로 읽기 편하다. 왜이코드가 이쪽이고, 그래서 세션 시간대를 연결 초기화에서 고정한다.
- 시각을 만드는 주체를 하나로 정하는 것도 선택이다. DB의 `DEFAULT CURRENT_TIMESTAMP`로 통일하면 애플리케이션 서버 시계 차이를 피하고, 애플리케이션의 `Clock`으로 통일하면 테스트에서 시각을 고정하기 쉽다.

## 실제로 생길 위험
- 시간대 설정은 JVM 기본 시간대, JDBC 드라이버 설정, MySQL 세션 `time_zone` 세 곳에 있다. 하나라도 환경마다 다르면 DB가 만든 시각과 애플리케이션이 만든 시각이 한 테이블에서 9시간 어긋난 채 섞이고, 오류 없이 저장되다가 배포 환경을 바꾼 뒤에야 드러난다.
- JDBC URL의 서버 시간대 옵션은 드라이버의 해석만 바꾸고 세션 `time_zone`은 바꾸지 않는다. 왜이코드 설정 파일에 이 차이가 주석으로 남아 있다.

## example

```sql
CREATE TABLE study_logs (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT NOT NULL,
  plan_date   DATE NOT NULL,
  started_at  DATETIME NOT NULL,
  synced_at   TIMESTAMP(3) NOT NULL,
  badge_until DATETIME NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_study_logs_started (started_at)
);

-- 왜이코드처럼 연결을 한국 시각으로 맞췄다고 가정한다
SET time_zone = '+09:00';

INSERT INTO study_logs (user_id, plan_date, started_at, synced_at, badge_until) VALUES
  (1, '2026-12-24', '2026-12-24 20:00:00', '2026-12-24 20:00:00.1236', '2099-12-31 23:59:59'),
  (1, '2026-12-25', '2026-12-25 09:30:00', '2026-12-25 09:30:00.5000', NULL);

-- 소수 넷째 자리는 TIMESTAMP(3)에 맞춰 반올림된다 (.1236 → .124)
SELECT plan_date, started_at, synced_at FROM study_logs ORDER BY id;

-- 세션 시간대를 UTC로 바꾸면 TIMESTAMP 컬럼만 9시간 앞당겨 보인다
SET time_zone = '+00:00';
SELECT started_at, synced_at FROM study_logs ORDER BY id;
SET time_zone = '+09:00';

-- 하루치 조회는 함수 대신 범위로 쓴다 (started_at 인덱스를 쓸 수 있다)
SELECT id, started_at FROM study_logs
WHERE started_at >= '2026-12-24' AND started_at < '2026-12-25';

-- 날짜끼리의 차이 계산
SELECT plan_date, DATEDIFF(badge_until, plan_date) AS days_left
FROM study_logs WHERE badge_until IS NOT NULL;

-- badge_until을 TIMESTAMP로 만들었다면 2099년 값은 범위 밖이라 들어가지 않는다
-- ALTER TABLE study_logs MODIFY badge_until TIMESTAMP NULL;  -- 기존 2099년 값 때문에 실패
```
