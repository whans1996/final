---
name: 문자 집합과 콜레이션 (utf8mb4)
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/charset-unicode-sets.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020409_16v3
prereq: 문자 인코딩 (유니코드·UTF-8)
---

## summary

문자 집합은 어떤 글자를 몇 바이트로 담을지, 콜레이션은 담긴 문자열끼리 비교하고 줄 세우는 규칙을 정한다. 같은 데이터라도 콜레이션이 다르면 검색 결과와 중복 판정이 바뀐다.

## body

## 핵심
- MySQL 8의 기본 문자 집합은 `utf8mb4`, 기본 콜레이션은 `utf8mb4_0900_ai_ci`다. `utf8mb4`는 한 글자를 1~4바이트로 담아 한글(3바이트)과 이모지(4바이트)를 모두 저장한다.
- 예전 이름 `utf8`은 지금 3바이트까지만 담는 `utf8mb3`를 가리킨다. `utf8mb3`는 사용 중단 예정이고 `utf8`이 가리키는 대상도 나중에 바뀔 수 있으니, 새 테이블은 `utf8mb4`라고 분명히 적는다.
- 콜레이션 이름 끝의 표시가 비교 방식을 알려 준다. `_ci`·`_cs`는 대소문자를 무시·구분, `_ai`·`_as`는 악센트를 무시·구분, `_bin`은 글자의 코드값을 그대로 비교한다는 뜻이다. 가운데 `0900`은 유니코드 정렬 알고리즘(UCA) 9.0.0을 따른다는 표시다.
- 콜레이션은 등호와 `LIKE` 비교, `ORDER BY` 정렬, `GROUP BY`·`DISTINCT`의 묶음, `UNIQUE` 인덱스의 중복 판정에 모두 쓰인다.

## 주의
- 대소문자를 무시하는 컬럼에 `UNIQUE`를 걸면 'Vibe'와 'vibe'는 같은 값이라 두 번째 행이 들어가지 못한다.
- 끝 공백 처리는 콜레이션마다 다르다. `_0900_` 계열은 `NO PAD`라 'Vibe'와 'Vibe '를 다른 값으로 보고, `utf8mb4_general_ci`·`utf8mb4_bin`처럼 `PAD SPACE`인 콜레이션은 끝 공백을 무시하고 같은 값으로 본다.
- 조인하는 두 컬럼의 콜레이션이 서로 다르면 비교 규칙을 정하지 못해 오류가 나거나, 한쪽을 변환하느라 그 쪽 인덱스를 쓰지 못할 수 있다.

## summary-beginner

문자 집합은 "쓸 수 있는 글자 목록", 콜레이션은 "두 글자를 같다고 볼지 정하는 눈"이에요. 콜레이션에 따라 'A'와 'a'를 같은 글자로 볼 수도, 다른 글자로 볼 수도 있어요.

## summary-junior

컬럼 정의에 `CHARACTER SET utf8mb4 COLLATE ...`를 적어 저장 방식과 비교 규칙을 정한다. 기본값 `utf8mb4_0900_ai_ci`는 대소문자·악센트를 무시하므로, 정확히 구분해야 하는 컬럼만 `_as_cs`나 `_bin` 콜레이션으로 바꿔 둔다.

## summary-senior

콜레이션 선택은 "어떤 두 문자열을 같은 값으로 볼 것인가"를 스키마에 못 박는 일이다. 느슨한 규칙은 검색을 편하게 하지만 UNIQUE가 서로 다른 값을 막고, 나중에 바꾸면 쌓인 데이터를 새 규칙으로 다시 판정해야 한다.

## body-beginner

출석부를 만든다고 해 볼게요. 먼저 "이름을 어떤 글자로 적을 수 있나"를 정해야 해요. 한글만 되는지, 영어와 이모지도 되는지요. 이것이 문자 집합이에요. 그다음 "이름을 어떤 순서로 줄 세우고, 어떤 두 이름을 같은 사람으로 볼까"를 정해야 해요. 영어 이름 'Mina'와 'mina'를 같은 사람으로 볼지 같은 문제요. 이것이 콜레이션이에요.

바이브노트 가입 화면에서 이미 'Vibe'라는 닉네임이 있는데 누가 'vibe'로 가입하려 한다고 해 봐요. 대소문자를 무시하는 콜레이션이면 "이미 쓰는 닉네임"이 되고, 구분하는 콜레이션이면 가입이 돼요. 같은 SQL인데 결과가 달라지는 이유가 여기에 있어요.

## 용어
- **문자 집합**: 저장할 수 있는 글자의 범위와, 글자를 바이트로 바꾸는 방법이에요. 예: `utf8mb4`.
- **바이트**: 컴퓨터가 글자를 저장하는 작은 칸이에요. `utf8mb4`에서 영어는 1칸, 한글은 3칸, 이모지는 4칸을 써요.
- **콜레이션**: 문자열을 비교하고 정렬하는 규칙이에요. 예: `utf8mb4_0900_ai_ci`.
- **대소문자 무시(ci)**: 'A'와 'a'를 같은 글자로 보는 규칙이에요. 구분하면 cs예요.
- **악센트 무시(ai)**: 'é'처럼 글자 위에 붙은 표시를 없는 것처럼 보는 규칙이에요. 구분하면 as예요.

테이블을 만드는 SQL 끝이나 컬럼 옆에 `COLLATE`라는 단어가 보이면, 그 자리에서 비교 규칙을 정한 거예요.

## body-junior

## 어디서 정해지나
기본값은 서버 → 데이터베이스 → 테이블 → 컬럼 순으로 내려오고, 더 좁은 쪽에 적은 값이 이긴다. 컬럼에 아무것도 적지 않으면 테이블의 기본값을 받는다. 애플리케이션과 DB 사이 연결에도 문자 집합이 있으므로, 컬럼이 `utf8mb4`여도 연결이 3바이트 문자 집합이면 이모지가 깨질 수 있다.

## 컬럼마다 고르기
- 이메일: 대소문자를 가리지 않고 같은 주소로 보는 편이 자연스러워 기본 `utf8mb4_0900_ai_ci`가 맞는다.
- 닉네임: 서비스 정책에 따른다. 'Vibe'와 'vibe'를 다른 사람으로 허용하려면 `utf8mb4_0900_as_cs`로 둔다.
- 공유 링크 토큰, 외부 서비스 ID, 해시 값: 한 글자라도 다르면 다른 값이어야 하므로 `utf8mb4_0900_bin`으로 둔다.

## 확인하고 바꾸는 순서
1. `SHOW CREATE TABLE users`나 `INFORMATION_SCHEMA.COLUMNS`의 `COLLATION_NAME`으로 컬럼별 규칙을 확인한다.
2. 쿼리 하나에서만 다르게 비교하려면 `nickname = 'vibe' COLLATE utf8mb4_0900_as_cs`처럼 식 뒤에 `COLLATE`를 붙인다. 컬럼 인덱스와 규칙이 달라져 인덱스를 제대로 쓰지 못할 수 있으니, 자주 쓰는 비교라면 3번을 고른다.
3. 컬럼 규칙 자체를 바꾸려면 `ALTER TABLE ... MODIFY ... COLLATE ...`를 쓴다. 구분하던 컬럼을 무시하는 규칙으로 바꿀 때 'Vibe'와 'vibe'가 이미 함께 있으면 UNIQUE 위반으로 변경이 실패한다.

## 주의
- `VARCHAR(30)`의 30은 바이트가 아니라 글자 수다. `LENGTH()`는 바이트 수, `CHAR_LENGTH()`는 글자 수를 돌려주므로 길이 검사에 어느 쪽을 쓰는지 확인한다.
- `LIKE '%vibe%'` 검색도 컬럼 콜레이션을 따르므로 `_ci` 컬럼에서는 대소문자와 상관없이 찾힌다.

## body-senior

콜레이션은 "같다"의 정의를 데이터 옆에 저장하는 장치다. DB가 규칙을 지키므로 어느 코드 경로로 들어온 값이든 같은 기준으로 중복이 걸러진다. 대가는 그 정의가 Java의 `String.equals`와 다를 수 있다는 점이다. 애플리케이션에서는 다른 문자열이라 캐시 키나 `Set`에 따로 들어갔는데, DB에서는 같은 값이라 저장 순간 중복 키 예외가 나는 식이다.

## 다른 선택지와 고르는 기준
- `utf8mb4_0900_ai_ci`(기본): UCA 9.0.0 기반이라 여러 언어의 정렬이 자연스럽고, 이전 `utf8mb4_unicode_ci`보다 빠르게 비교하도록 다시 만든 계열이다.
- `utf8mb4_general_ci`: 옛 방식의 단순 비교라 일부 언어에서 정렬이 부정확하고, `PAD SPACE`라 끝 공백 규칙이 `_0900_` 계열과 다르다. 기존 스키마와 맞춰야 할 때만 고른다.
- `_bin` 계열: 가장 엄격하지만 정렬이 코드값 순서라 대문자가 소문자보다 먼저 오는 등 사람 눈의 순서와 다르다.
- 비교용 컬럼 분리: 원래 값은 엄격한 콜레이션으로 저장하고, `LOWER(nickname)` 같은 정규화 값에 UNIQUE를 거는 방법도 있다(생성 컬럼이나 함수 인덱스). 무엇을 같다고 볼지를 코드에 드러낼 수 있지만 컬럼·인덱스가 하나 늘어난다.

## 실제로 생길 위험
- 큰 테이블의 컬럼 콜레이션을 바꾸면 인덱스를 다시 만들어야 해서 시간이 오래 걸리고, 기존 값끼리 새 규칙으로 충돌하면 변경이 중간에 실패한다.
- 테이블마다 기본 콜레이션이 섞여 있으면 조인 조건에서 비교 오류가 나거나 인덱스를 쓰지 못하는 문제가 배포 뒤에야 드러난다. 스키마 전체 기본값을 처음에 한 번 정해 두기를 권한다.

## example

```sql
-- 닉네임은 기본 규칙(대소문자·악센트 무시), 공유 토큰은 코드값 그대로 비교
CREATE TABLE users (
  id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  nickname VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  bio      VARCHAR(300) CHARACTER SET utf8mb4 NULL,
  UNIQUE KEY uk_users_nickname (nickname)
);

CREATE TABLE share_links (
  id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  token VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
  UNIQUE KEY uk_share_links_token (token)
);

INSERT INTO users (nickname, bio) VALUES ('Vibe', '바이브노트 학습 중'), ('noël', NULL);
-- INSERT INTO users (nickname) VALUES ('vibe');  -- 중복 키 오류: 대소문자만 다르다
-- INSERT INTO users (nickname) VALUES ('noel');  -- 중복 키 오류: 악센트만 다르다

INSERT INTO share_links (token) VALUES ('aB3x'), ('Ab3X');  -- 서로 다른 값으로 들어간다

-- 글자 수와 바이트 수는 다르다 (한글 한 글자 = 3바이트)
SELECT nickname, CHAR_LENGTH(bio) AS chars, LENGTH(bio) AS bytes
FROM users WHERE bio IS NOT NULL;

-- 같은 검색어라도 컬럼 규칙에 따라 결과가 갈린다
SELECT nickname FROM users WHERE nickname = 'VIBE';        -- Vibe
SELECT token FROM share_links WHERE token = 'ab3x';        -- 없음

-- 이 비교에서만 대소문자를 구분한다
SELECT nickname FROM users WHERE nickname = 'VIBE' COLLATE utf8mb4_0900_as_cs;  -- 없음

-- NO PAD 콜레이션은 끝 공백이 있으면 다른 값으로 본다
SELECT nickname FROM users WHERE nickname = 'Vibe ';       -- 없음

-- 코드값 순서라 대문자로 시작하는 토큰이 먼저 온다
SELECT token FROM share_links ORDER BY token;

SELECT TABLE_NAME, COLUMN_NAME, COLLATION_NAME
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN ('users', 'share_links')
ORDER BY TABLE_NAME, ORDINAL_POSITION;
```
