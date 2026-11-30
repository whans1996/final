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
- Spring Boot + MyBatis 코드에서는 `created_at`·`updated_at`·예약 시각 같은 컬럼으로 만난다. Java 쪽은 보통 `LocalDateTime` 필드로 주고받는다.
- `DATETIME`은 받은 날짜·시각을 글자 그대로 보관한다. 그 값이 어느 시간대 기준인지는 함께 저장되지 않는다.
- `TIMESTAMP`는 세션 `time_zone` 기준으로 받은 값을 UTC로 바꿔 보관하고, 읽을 때 그 세션의 시간대로 되돌려 준다.
- `TIMESTAMP`는 2038년 1월 19일(UTC)을 넘는 값을 담지 못한다. 먼 미래 값이 들어갈 컬럼은 `DATETIME`으로 만든다.

## 주의
- 서버·연결마다 `time_zone`이 다르면 같은 `TIMESTAMP` 행이 서로 다른 시각으로 보인다.
- `NOW()`나 `DEFAULT CURRENT_TIMESTAMP`로 채운 값은 그 순간 세션 시간대의 시각이다. DB 시간대가 UTC면 한국 시각보다 9시간 이른 값이 들어간다.
- 소수 초가 필요하면 `DATETIME(3)`처럼 자릿수를 적는다. 적지 않으면 초 단위까지만 남는다.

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

## 순서
1. 애플리케이션이 커넥션을 열면 그 세션의 `time_zone`이 정해진다. 따로 바꾸지 않으면 서버의 전역 설정을 따른다.
2. 매퍼가 `#{savedAt}`으로 `LocalDateTime` 값을 넘기면, `TIMESTAMP` 컬럼은 그 값을 세션 시간대의 시각으로 보고 UTC로 바꿔 둔다. `DATETIME` 컬럼은 받은 값을 손대지 않는다.
3. 조회할 때 `TIMESTAMP`는 조회하는 세션의 시간대로 다시 바꿔 돌려준다.
4. 그래서 넣은 세션과 읽는 세션의 시간대가 같으면 두 타입 모두 넣은 값이 나오고, 다르면 `TIMESTAMP`만 시차만큼 달라진다.

## 고르는 기준
- 예약·일정처럼 "그 지역의 몇 시"가 뜻인 값, 만료일처럼 2038년을 넘을 수 있는 값은 `DATETIME`.
- 기록 시점처럼 "언제 일어났나"가 뜻이고 여러 시간대에서 읽는 값은 `TIMESTAMP`도 후보다. 범위 한계는 감안한다.
- 어느 쪽이든 팀이 기준 시간대 하나를 정하고 모든 환경을 그 값으로 맞춘다.

## 주의
- 로컬 DB와 배포 DB의 시간대 설정이 다르면 `NOW()`로 넣은 값이 환경마다 어긋난다. 테스트가 로컬에서만 통과하는 원인이 된다.
- 컬럼 자릿수보다 긴 소수 초는 그대로 남지 않으므로, 넣은 `LocalDateTime`과 읽은 값을 그대로 `equals`로 비교하면 실패할 수 있다.

## body-senior

이 선택은 "시점"을 저장하느냐 "벽시계 값"을 저장하느냐의 문제다. `TIMESTAMP`는 시점을 저장하므로 시간대가 다른 사용자에게 각자의 현지 시각을 보여 주기 쉽다. 대신 범위가 2038년에서 끝나고, 같은 행의 의미가 세션 설정에 따라 달리 읽힌다. `DATETIME`은 세션 설정과 상관없이 넣은 값이 그대로 나와 예측하기 쉽지만, 기준 시간대가 스키마에 드러나지 않는다.

그래서 흔한 운영 방식은 `DATETIME`에 한 가지 기준(UTC 또는 KST)으로만 넣기로 정하고, 변환은 애플리케이션 경계에서 한 번만 하는 것이다. 이 약속이 깨지는 곳은 보통 JVM 기본 시간대, JDBC 연결 설정, MySQL 세션 `time_zone` 세 군데다. 하나만 달라도 DB가 만든 `NOW()` 값과 애플리케이션이 만든 `LocalDateTime.now()` 값이 한 테이블에서 섞인다.

이 위험은 오류 없이 저장되다가, 배포 환경이 바뀐 뒤 "9시간 밀린 예약"으로 드러난다. 시각을 만드는 주체를 DB(`DEFAULT CURRENT_TIMESTAMP`)와 애플리케이션 중 하나로 정하고, 세 설정을 환경마다 같은 값으로 고정해 두는 것이 대책이다.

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
