---
name: 문자 집합과 콜레이션 (utf8mb4)
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/charset-unicode-sets.html
ncs: 2001020413_19v4, 2001020405_19v4, 2001020409_16v3
---

## summary

문자 집합(utf8mb4)은 어떤 글자를 저장할 수 있는지, 콜레이션은 그 글자들을 어떻게 비교·정렬할지 정한다. 콜레이션에 따라 'Kim'과 'kim'이 같은 값이 되어 WHERE 결과와 UNIQUE 판단이 달라진다.

## body

## 핵심
- `utf8mb4`는 글자당 1~4바이트를 쓰는 UTF-8로, 이모지 같은 보조 문자까지 저장한다. `utf8mb3`(별칭 `utf8`)는 3바이트까지만 저장하고 폐기 예정이라 `utf8mb4`를 명시하는 편이 좋다.
- 콜레이션 이름의 꼬리가 비교 규칙을 알려 준다. `_ci`는 대소문자 무시, `_cs`는 구분, `_ai`는 악센트 무시, `_as`는 구분, `_bin`은 바이너리 비교다. `0900`은 UCA 9.0.0 기반이라는 뜻이다.
- 콜레이션은 `=` 비교, `ORDER BY` 정렬, `UNIQUE` 인덱스의 "같은 값" 판단에 모두 쓰인다.
- UCA 9.0.0 기반 콜레이션(`utf8mb4_0900_ai_ci` 등)은 `NO PAD`라서 끝 공백을 의미 있는 글자로 본다. `utf8mb4_bin`·`utf8mb4_general_ci` 같은 이전 콜레이션은 `PAD SPACE`다.

## 주의
- `_ci` 콜레이션 컬럼에 `UNIQUE`를 걸면 'Kim'과 'kim'은 같은 값으로 보아 두 번째 삽입이 중복 키 오류가 난다.
- `_ai` 콜레이션에서는 'cafe'와 'café'가 같은 값이 된다. 아이디·태그처럼 정확히 구분해야 하는 값은 `_as_cs`나 `_bin` 콜레이션을 컬럼에 지정하기를 권한다.
- 같은 콜레이션 이름처럼 보여도 PAD 속성이 다르면 끝 공백이 있는 값의 비교 결과가 달라진다. 콜레이션을 바꿀 때는 `INFORMATION_SCHEMA.COLLATIONS`의 `PAD_ATTRIBUTE`를 확인한다.

## summary-beginner

문자 집합은 "어떤 글자를 쓸 수 있나", 콜레이션은 "두 글자가 같은지, 어느 쪽이 앞인지"를 정하는 규칙이에요. 규칙에 따라 대문자와 소문자를 같은 글자로 볼 수도 있어요.

## summary-junior

컬럼에 `CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci`처럼 지정하면, 그 컬럼의 `=` 비교·`ORDER BY`·`UNIQUE` 판단이 대소문자와 악센트를 무시한다. 구분이 필요하면 `utf8mb4_0900_as_cs`나 `utf8mb4_0900_bin`을 쓴다.

## summary-senior

대소문자·악센트를 무시하는 콜레이션은 사람이 기대하는 검색을 인덱스 그대로 제공하는 대신, 구분해야 할 값을 같은 값으로 합쳐 버린다. 컬럼마다 "같다"의 정의를 고르는 설계 결정이다.

## body-beginner

사전에서 단어를 찾을 때 "Apple"과 "apple"은 같은 자리에 있어요. 반면 비밀번호는 대문자 하나만 달라도 다른 값이지요. DB도 글자를 비교할 때 이런 규칙이 필요한데, 그 규칙이 콜레이션이에요. 그리고 애초에 어떤 글자들을 저장할 수 있는지 정하는 것이 문자 집합이에요.

## 용어
- **문자 집합**: 저장할 수 있는 글자의 범위와 저장 방식이에요. 예: `utf8mb4`.
- **utf8mb4**: 이모지까지 저장할 수 있는 UTF-8 방식이에요.
- **콜레이션**: 글자를 비교하고 정렬하는 규칙이에요. 예: `utf8mb4_0900_ai_ci`.
- **ci / cs**: 대소문자를 무시(case-insensitive) / 구분(case-sensitive)해요.
- **ai / as**: 악센트(é의 점 같은 표시)를 무시 / 구분해요.

회원 닉네임이 "이미 쓰는 중"으로 나오는데 눈으로 보면 대소문자만 다른 경우, 또는 검색어 대소문자와 상관없이 결과가 나오는 경우에 콜레이션이 원인일 수 있어요. 마이그레이션 파일의 `CREATE TABLE` 끝이나 컬럼 정의 옆에서 `COLLATE`를 보게 돼요.

## body-junior

## 만나는 상황
닉네임·이메일·태그 컬럼에 `UNIQUE`를 걸 때, 검색 `WHERE name = ?` 결과가 예상보다 많을 때, 정렬 순서가 이상할 때 콜레이션을 확인한다.

## 고르는 기준
- 사람이 읽는 이름·검색 대상: `utf8mb4_0900_ai_ci`. 'Kim'으로 검색해도 'kim'이 나온다.
- 정확히 구분해야 하는 값(아이디, 토큰, 태그 키): `utf8mb4_0900_as_cs` 또는 `utf8mb4_0900_bin`.
- 이메일처럼 "대소문자는 같게 보되 저장은 원래대로" 하고 싶으면 `_ci` 컬럼에 `UNIQUE`를 거는 방법을 고를 수 있다.

## 순서
1. 테이블이나 컬럼에 `CHARACTER SET`·`COLLATE`를 지정한다. 컬럼에 적은 값이 테이블 값보다 우선한다.
2. 그 컬럼과 비교·정렬하는 쿼리는 컬럼의 콜레이션을 따른다.
3. 한 쿼리에서만 다르게 비교하려면 `ORDER BY name COLLATE utf8mb4_0900_bin`처럼 식에 `COLLATE`를 붙인다.

쿼리마다 `COLLATE`로 바꾸기보다 컬럼에 맞는 콜레이션을 처음부터 지정하는 편이 좋다.

## 주의
- `utf8mb4_unicode_ci`는 'ß'를 'ss'와 같게, `utf8mb4_general_ci`는 's'와 같게 본다. 콜레이션을 바꾸면 기존 `UNIQUE` 데이터가 충돌할 수 있다.
- `NO PAD` 콜레이션에서는 `'a'`와 `'a '`가 다른 값이다. 입력값의 끝 공백은 저장 전에 정리하기를 권한다.

## body-senior

콜레이션은 "두 문자열이 같은가"의 정의를 스키마에 고정한다. 대소문자·악센트를 무시하는 콜레이션은 사람 기준 검색을 인덱스로 처리하게 해 주지만, 그 대가로 구분되어야 할 값이 한 값으로 합쳐진다.

## 다른 선택지와 고르는 기준
- `_general_ci`는 글자를 하나씩 대응해 비교해 빠르지만 덜 정확하다. `_unicode_ci`는 확장·축약·무시 문자를 지원한다. UCA 9.0.0 기반 `_0900_` 콜레이션은 이전 버전보다 빠르고 새 규칙을 따른다.
- 바이너리 콜레이션은 `utf8mb4_bin`(`PAD SPACE`)과 `utf8mb4_0900_bin`(`NO PAD`) 두 가지다. 정렬 순서는 같지만 끝 공백 처리와 속도가 다르다.
- 언어별 콜레이션(`utf8mb4_de_pb_0900_ai_ci`, `utf8mb4_es_0900_ai_ci` 등)은 그 언어 사전 순서를 따른다. 특정 언어의 정렬 규칙이 요구될 때만 고른다.

## 실제로 생길 위험
- 콜레이션을 바꾸는 마이그레이션은 기존 `UNIQUE` 값을 새 기준으로 다시 판단한다. 'ß'·'ss'처럼 새 규칙에서 같아지는 값이 있으면 실패한다.
- PAD 속성이 다른 콜레이션으로 옮기면 끝 공백이 있는 값의 비교 결과가 바뀌어, 같은 쿼리가 다른 행을 돌려준다.

## example

```sql
-- 대소문자·악센트 무시 (_ai_ci)
CREATE TABLE member_ci (
  nickname VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  UNIQUE KEY uk_member_ci_nickname (nickname)
);

-- 대소문자·악센트 구분 (_as_cs)
CREATE TABLE member_cs (
  nickname VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs NOT NULL,
  UNIQUE KEY uk_member_cs_nickname (nickname)
);

INSERT INTO member_ci VALUES ('Kim'), ('cafe');
-- INSERT INTO member_ci VALUES ('kim');   -- 중복 키 오류: 'Kim'과 같은 값으로 본다
-- INSERT INTO member_ci VALUES ('café');  -- 중복 키 오류: 'cafe'와 같은 값으로 본다

INSERT INTO member_cs VALUES ('Kim'), ('kim'), ('cafe'), ('café');  -- 모두 다른 값

-- 같은 검색어, 다른 결과
SELECT nickname FROM member_ci WHERE nickname = 'KIM';   -- Kim
SELECT nickname FROM member_cs WHERE nickname = 'KIM';   -- 없음
SELECT nickname FROM member_cs WHERE nickname = 'cafe';  -- cafe만

-- NO PAD: 끝 공백이 있으면 다른 값
SELECT nickname FROM member_ci WHERE nickname = 'Kim ';  -- 없음

-- 이 쿼리에서만 바이너리 순서로 정렬
SELECT nickname FROM member_cs ORDER BY nickname COLLATE utf8mb4_0900_bin;

-- 콜레이션의 PAD 속성 확인
SELECT COLLATION_NAME, PAD_ATTRIBUTE
FROM INFORMATION_SCHEMA.COLLATIONS
WHERE COLLATION_NAME IN ('utf8mb4_0900_ai_ci', 'utf8mb4_0900_bin', 'utf8mb4_bin', 'utf8mb4_general_ci');
```
