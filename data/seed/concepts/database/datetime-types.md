---
name: 날짜·시간 타입 (DATETIME·TIMESTAMP)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/refman/8.4/en/datetime.html
---

## summary

MySQL에서 날짜와 시각을 함께 담는 타입은 DATETIME과 TIMESTAMP다. 둘은 담을 수 있는 범위와 시간대 변환 여부가 달라서, 무엇을 저장하느냐에 따라 골라 쓴다.

## body

## 핵심
- `DATE`는 날짜만, `DATETIME`·`TIMESTAMP`는 날짜와 시각을 함께 담는다. 표시 형식은 `'YYYY-MM-DD hh:mm:ss'`다.
- `DATETIME`의 지원 범위는 1000년부터 9999년까지이고, `TIMESTAMP`는 UTC 기준 `'1970-01-01 00:00:01'`부터 `'2038-01-19 03:14:07'`까지다.
- `TIMESTAMP`는 저장할 때 현재 연결의 시간대에서 UTC로 바꾸고, 읽을 때 다시 현재 시간대로 바꾼다. `DATETIME`은 이런 변환을 하지 않는다.
- 두 타입 모두 소수점 아래 6자리(마이크로초)까지 초를 담을 수 있다. 예: `DATETIME(3)`.

## 주의
- 만료일을 `'9999-12-31'`처럼 먼 미래로 두는 컬럼을 `TIMESTAMP`로 만들면 범위를 벗어난다. 2038년 이후 값이 들어갈 수 있으면 `DATETIME`을 쓴다.
- 연결마다 `time_zone`이 다르면 같은 `TIMESTAMP` 값이 다르게 보인다. 저장한 뒤 시간대를 바꿔 읽으면 값이 달라지는 것이 정상 동작이다.
- `'2004-04-31'` 같은 없는 날짜는 strict 모드에서는 오류가 나고, strict 모드가 꺼져 있으면 경고와 함께 `'0000-00-00'`으로 바뀐다. 입력값 검증을 DB에만 맡기지 않는다.

## summary-beginner

달력과 시계를 함께 적는 칸이에요. DATETIME은 적은 그대로 보관하고, TIMESTAMP는 세계 표준시로 바꿔 보관했다가 꺼낼 때 내 시간대로 다시 바꿔 줘요.

## summary-junior

`DATETIME`은 입력한 날짜·시각을 시간대 변환 없이 저장하고, `TIMESTAMP`는 세션 `time_zone` 기준으로 UTC 변환을 거쳐 저장·조회한다. 범위와 소수 초 자릿수 지정도 함께 고른다.

## summary-senior

`TIMESTAMP`는 UTC 저장과 연결별 시간대 변환을 얻는 대신 2038년까지라는 좁은 범위를 받아들이고, `DATETIME`은 넓은 범위를 얻는 대신 값이 어느 시간대 기준인지 애플리케이션이 책임진다.

## body-beginner

DATETIME과 TIMESTAMP는 둘 다 "몇 년 몇 월 며칠 몇 시 몇 분 몇 초"를 담는 칸이에요. 차이는 보관하는 방식이에요.

비유하면 DATETIME은 메모지에 "19시"라고 적어 두는 것과 같아요. 누가 어디서 읽든 "19시"로 보여요. TIMESTAMP는 적을 때 세계 표준시로 바꿔 적어 두고, 읽는 사람의 시간대에 맞춰 다시 바꿔 보여 줘요. 그래서 읽는 쪽 시간대 설정이 바뀌면 보이는 값도 바뀌어요.

TIMESTAMP는 담을 수 있는 기간이 짧아요. 2038년 1월 19일을 넘는 값은 넣을 수 없어요. 반면 DATETIME은 9999년까지 담을 수 있어요.

## 용어
- **UTC**: 세계 표준시예요. 시간대마다 다른 시각을 하나의 기준으로 맞출 때 써요.
- **시간대(time zone)**: 지역마다 다른 시각 기준이에요. MySQL에서는 연결마다 `time_zone` 값으로 정해요.
- **소수 초**: 1초보다 작은 단위예요. `DATETIME(3)`이면 밀리초까지 담아요.

게시글의 작성 시각, 예약 일정, 로그인 기록처럼 "언제"를 저장하는 테이블을 만들 때 이 두 타입 중 하나를 고르게 돼요.

## body-junior

## 핵심
- `DATETIME`: `'1000-01-01 00:00:00'`부터 `'9999-12-31 23:59:59'`까지 지원한다. 넣은 값을 시간대 변환 없이 그대로 저장한다.
- `TIMESTAMP`: UTC 기준 `'1970-01-01 00:00:01'`부터 `'2038-01-19 03:14:07'`까지다. 저장 시 현재 시간대 → UTC, 조회 시 UTC → 현재 시간대로 바꾼다.
- 현재 시간대는 `time_zone` 시스템 변수 값이고, 기본으로는 서버 시간대를 따르며 연결마다 바꿀 수 있다.
- 소수 초는 최대 6자리이고, 초와 소수 부분은 반드시 소수점(`.`)으로 구분한다.

## 순서
1. 애플리케이션이 연결을 열면 그 연결의 `time_zone`이 정해진다.
2. `TIMESTAMP` 컬럼에 값을 넣으면 그 시간대 기준으로 해석해 UTC로 저장한다.
3. 조회할 때는 조회하는 연결의 `time_zone`으로 다시 바꿔 돌려준다.
4. 그래서 저장과 조회의 시간대가 같으면 넣은 값이 그대로 나오고, 다르면 시차만큼 다른 값이 나온다. `DATETIME`은 이 과정을 거치지 않는다.

## 주의
- 2038년 이후 값(구독 만료일, 먼 미래 예약 등)이 들어갈 컬럼에 `TIMESTAMP`를 쓰지 않는다.
- 없는 날짜(`'2004-04-31'`)는 SQL 모드에 따라 오류가 나거나 `'0000-00-00'`으로 바뀐다. 이 동작은 strict 모드와 `NO_ZERO_DATE` 설정에 따라 달라진다.
- 두 자리 연도는 `00~69`가 2000년대, `70~99`가 1900년대로 해석된다. 연도는 네 자리로 넘긴다.
- UTC 값이 필요하면 `CAST(col AT TIME ZONE INTERVAL '+00:00' AS DATETIME)`처럼 조회 시 변환할 수 있다.

## body-senior

두 타입은 "시점"을 저장할지 "벽시계 값"을 저장할지의 선택이다. `TIMESTAMP`는 UTC로 저장하고 연결 시간대로 변환하므로, 여러 시간대의 클라이언트가 같은 시점을 각자 현지 시각으로 보게 할 수 있다. 대가는 2038년 1월 19일(UTC)에서 끝나는 범위다.

`DATETIME`은 변환이 없어서 넣은 값이 그대로 나온다. 범위가 넓고 동작이 예측하기 쉽지만, 그 값이 어느 시간대 기준인지는 스키마가 알려 주지 않는다. 팀 규칙(예: 모두 UTC로 넣는다)으로 정해 두어야 한다.

실제 위험은 연결마다 `time_zone`이 다를 때 생긴다. 배치 작업과 API 서버가 다른 시간대로 연결하면 같은 `TIMESTAMP` 행을 서로 다른 시각으로 읽는다. 시간대 오프셋은 `TIMESTAMP`와 `DATETIME` 입력값에 직접 붙여 넣을 수도 있으니, 기준을 값에 드러내는 방법도 고려한다.

잘못된 날짜를 0 값으로 바꿀지 오류로 막을지는 SQL 모드가 정한다. 운영과 테스트 환경의 SQL 모드가 다르면 같은 입력이 한쪽에서만 실패할 수 있다.

## example

```sql
CREATE TABLE reservation (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  title      VARCHAR(50) NOT NULL,
  starts_at  DATETIME NOT NULL,
  saved_at   TIMESTAMP(3) NOT NULL,
  expires_at DATETIME NOT NULL
);

-- 한국 시간대로 연결했다고 가정한다
SET time_zone = '+09:00';

INSERT INTO reservation (title, starts_at, saved_at, expires_at)
VALUES ('발표 리허설', '2026-12-24 19:00:00', '2026-12-24 19:00:00.250', '9999-12-31 23:59:59');

-- 같은 시간대로 읽으면 두 컬럼 모두 19:00
SELECT title, starts_at, saved_at FROM reservation;

-- 시간대를 UTC로 바꿔 읽으면 TIMESTAMP만 10:00으로 바뀐다
SET time_zone = '+00:00';
SELECT title, starts_at, saved_at FROM reservation;

-- expires_at을 TIMESTAMP로 만들었다면 9999년 값은 범위를 벗어난다
SELECT title, expires_at FROM reservation WHERE expires_at > '2038-01-19 03:14:07';
```
