---
name: ERD와 관계 (1:1·1:N·N:M)
category: database
difficulty: BEGINNER
reference: https://dev.mysql.com/doc/workbench/en/wb-relationship-tools.html
ncs: 2001020402_19v4, 2001020403_19v4
prereq: 기본 키와 외래 키
---

## summary

ERD는 데이터를 이루는 엔터티(회원, 개념 카드)와 속성, 그 사이의 관계를 그린 설계도다. 관계는 1:1, 1:N, N:M으로 나누며, N:M은 두 키를 묶은 연결 테이블로 바꿔 구현한다.

## body

## 핵심
- 엔터티는 저장할 대상(회원, 분석, 개념 카드), 속성은 그 대상의 값(이메일, 이름), 관계는 엔터티 사이의 연결이다. 물리 단계에서 엔터티는 테이블, 속성은 컬럼, 관계는 외래 키가 된다.
- 1:1은 회원과 회원 프로필처럼 한쪽 행 하나에 다른 쪽 행이 많아야 하나다. 1:N은 회원 한 명의 분석 여러 개처럼 자식 쪽에 외래 키를 둔다.
- N:M은 회원과 북마크한 개념 카드처럼 양쪽 모두 여러 개다. 외래 키 하나로는 표현할 수 없어서, 두 테이블의 기본 키를 담은 연결 테이블(`user_bookmarks`)을 두고 1:N 두 개로 푼다.
- 식별 관계는 자식 행이 부모 없이는 식별되지 않는 관계다. 부모 키가 자식 기본 키의 일부가 되며, 보통 N:M 연결 테이블이 이 경우이고 기본 키는 두 원래 테이블 키를 묶은 복합 키다. 비식별 관계는 외래 키가 자식 기본 키에 들어가지 않는다.
- MySQL Workbench EER 다이어그램은 식별 관계를 실선, 비식별 관계를 점선으로 그리고, 기본 표기법은 크로우 풋이다. Mermaid `erDiagram`도 같은 구분으로 `--`는 실선, `..`은 점선이다.
- 크로우 풋 기호는 선 끝 바깥쪽이 최대(`|` 하나, 까마귀 발 여럿), 안쪽이 최소(`o` 0, `|` 1)다. `||--o{`는 "한쪽은 정확히 하나, 다른 쪽은 0개 이상"이다.

## 주의
- N:M 연결 테이블에 같은 쌍이 두 번 들어가지 않도록 두 컬럼을 묶어 기본 키(또는 유니크)로 둔다.
- 1:1을 외래 키 하나로만 만들면 실제로는 1:N이 된다. 자식 쪽 외래 키를 기본 키로 쓰거나 유니크 제약을 걸어야 1:1이 지켜진다.

## summary-beginner

ERD는 어떤 정보를 저장하고 그 정보끼리 어떻게 이어지는지 그린 설계도예요. "회원 한 명이 분석 여러 개"처럼 몇 대 몇으로 이어지는지를 선 끝 모양으로 보여 줘요.

## summary-junior

1:N은 자식에 외래 키, 1:1은 외래 키에 기본 키나 유니크를 더하고, N:M은 두 키를 복합 기본 키로 묶은 연결 테이블로 푼다. 부모 키가 자식 기본 키에 들어가면 식별 관계(실선), 아니면 비식별 관계(점선)다.

## summary-senior

ERD에서 관계의 다중성과 식별 여부를 정하는 것은 곧 제약과 삭제 범위를 정하는 일이다. 연결 테이블을 복합 키로 둘지 대리 키를 둘지는 중복 방지와 연결 자체에 붙는 속성·참조의 필요를 보고 고른다.

## body-beginner

도서관을 떠올려 보세요. 회원 명부가 있고, 책 목록이 있어요. 회원 한 명은 회원증이 딱 하나예요(1:1). 회원 한 명은 대출 기록을 여러 번 남길 수 있어요(1:N). 그리고 한 회원은 책 여러 권을 찜할 수 있고, 책 한 권도 여러 회원에게 찜될 수 있어요(N:M). 이렇게 무엇을 저장하고 서로 몇 대 몇으로 이어지는지 그린 그림이 ERD예요.

N:M은 명부나 책 목록 한쪽에 적을 수가 없어요. 그래서 "누가 어떤 책을 찜했나"만 적는 찜 목록을 따로 만들어요. 왜이코드에서는 회원이 개념 카드를 북마크하는 것이 이 경우라서, 회원 번호와 카드 번호를 한 줄씩 적는 `user_bookmarks` 표를 둬요.

## 용어
- **ERD**: 엔터티와 관계를 그린 그림이에요. 데이터베이스의 설계도예요.
- **엔터티**: 저장할 대상이에요. 회원, 개념 카드처럼 나중에 표가 돼요.
- **속성**: 엔터티가 가진 값이에요. 이메일, 카드 이름처럼 나중에 칸(컬럼)이 돼요.
- **관계**: 엔터티끼리의 연결이에요. 1:1, 1:N, N:M으로 나눠요.
- **연결 테이블**: N:M을 풀려고 두 표의 번호만 적어 두는 표예요.
- **크로우 풋**: 선 끝에 까마귀 발 모양을 그려 "여러 개"를 나타내는 그리는 법이에요.

## 언제 보게 되나요
- 새 기능에 필요한 표를 설계하고 팀과 맞춰 볼 때요.
- 제출 산출물이나 README에서 DB 구조를 소개할 때요.

선 끝 모양부터 읽어 보세요. 까마귀 발이 붙은 쪽이 "여러 개"인 쪽이에요.

## body-junior

## 핵심
- 예제의 `users`와 `analyses`는 1:N 비식별 관계다. `analyses.user_id`는 외래 키지만 기본 키는 따로 `id`라서 Mermaid에서 `..`(점선)로 그렸다.
- `user_profiles`는 1:1 식별 관계다. `user_id`가 기본 키이자 외래 키라서 회원 한 명에 프로필이 둘 생길 수 없다.
- `user_bookmarks`는 N:M을 푼 연결 테이블이다. 기본 키 `(user_id, concept_id)`가 두 외래 키를 묶은 것이라 같은 카드를 두 번 북마크할 수 없고, `users`·`concepts`와 각각 1:N 식별 관계가 된다.
- Workbench의 N:M 도구로 테이블을 이으면 연결 테이블을 자동으로 만든다. 이 도구를 쓰려면 처음 고른 테이블에 기본 키가 있어야 한다.

## 순서
1. 개념 모델: 엔터티와 관계, 다중성만 그린다. 컬럼 타입은 아직 정하지 않는다.
2. 논리 모델: 속성과 기본 키·외래 키를 정하고 N:M을 연결 테이블로 푼다. 정규화도 이 단계에서 한다.
3. 물리 모델: MySQL 타입, 인덱스, `ON DELETE` 같은 참조 동작을 정하고 `CREATE TABLE`로 옮긴다.
관계를 먼저 확정해야 외래 키 위치와 연결 테이블이 정해지고, 그 뒤에 타입과 인덱스를 고르는 것이 되돌리는 일이 적다.

## 주의
- 테이블을 만드는 순서는 부모 먼저다. 연결 테이블은 양쪽 부모(`users`, `concepts`)가 모두 있어야 만들 수 있다.
- 복합 기본 키 `(user_id, concept_id)`는 `user_id`로 시작하는 검색에 쓰이고, `concept_id`만으로 찾을 때는 쓰이지 않는다. "이 카드를 북마크한 회원"을 자주 찾는다면 `concept_id`로 시작하는 인덱스가 있는지(외래 키를 걸 때 MySQL이 만들어 준 것 포함) `SHOW INDEX`로 확인하는 편이 좋다.

## body-senior

## 설계 의도
- 식별 관계로 두면 자식의 존재가 부모 키에 묶여, 중복 방지와 "부모 없는 자식 없음"이 키 구조로 보장된다. 연결 테이블처럼 행 자체가 두 엔터티의 짝일 뿐인 경우에 잘 맞는다.
- 비식별 관계는 자식이 독립된 생명주기와 자기 키를 가진다. 분석처럼 다른 테이블이 다시 참조하는 엔터티는 대리 키를 두는 편이 참조가 단순하다.

## 다른 선택지
- 연결 테이블에 대리 키 `id`를 두고 `(user_id, concept_id)`에 유니크를 거는 방식: 연결 행을 다른 테이블이 참조하거나 ORM이 단일 키를 요구할 때. 그렇지 않다면 복합 기본 키가 더 단순하다.
- 1:1을 같은 테이블의 컬럼으로 합치기: 항상 함께 읽고 함께 생기는 값이면 합친다. 선택적이거나 크기가 큰 값(긴 자기소개), 접근 권한이 다른 값이면 따로 둔다.

## 위험
- 식별 관계가 여러 단계 이어지면 손자 테이블 기본 키가 조상 키를 모두 품어 길어진다. 그 키를 또 참조하는 테이블이 생기면 외래 키와 인덱스가 함께 커진다.
- 다중성을 ERD에만 적고 제약으로 옮기지 않으면 DB는 그 규칙을 모른다. 1:1이라고 그렸는데 유니크가 없다면 중복 행이 생겨도 막지 못한다.

## example

```sql
CREATE TABLE users (
  id BIGINT PRIMARY KEY,
  email VARCHAR(100) NOT NULL UNIQUE
);
CREATE TABLE concepts (
  id BIGINT PRIMARY KEY,
  name VARCHAR(100) NOT NULL
);
-- 1:1 식별 관계: 기본 키가 곧 외래 키
CREATE TABLE user_profiles (
  user_id BIGINT PRIMARY KEY,
  bio VARCHAR(500) NULL,
  CONSTRAINT fk_profiles_user FOREIGN KEY (user_id) REFERENCES users (id)
);
-- 1:N 비식별 관계: 외래 키가 기본 키에 들어가지 않는다
CREATE TABLE analyses (
  id BIGINT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  repo_url VARCHAR(300) NOT NULL,
  CONSTRAINT fk_analyses_user FOREIGN KEY (user_id) REFERENCES users (id)
);
-- N:M 연결 테이블: 두 외래 키를 묶은 복합 기본 키
CREATE TABLE user_bookmarks (
  user_id BIGINT NOT NULL,
  concept_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, concept_id),
  CONSTRAINT fk_bookmarks_user FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT fk_bookmarks_concept FOREIGN KEY (concept_id) REFERENCES concepts (id)
);

INSERT INTO users VALUES (1, 'kim@example.com'), (2, 'lee@example.com');
INSERT INTO concepts VALUES (10, 'JOIN'), (11, '인덱스');
INSERT INTO user_bookmarks (user_id, concept_id) VALUES (1, 10), (1, 11), (2, 10);

-- 카드마다 북마크한 회원 수
SELECT c.name, COUNT(b.user_id) AS bookmark_count
FROM concepts c LEFT JOIN user_bookmarks b ON b.concept_id = c.id
GROUP BY c.id, c.name;
```

```text
erDiagram
    USERS ||--o| USER_PROFILES : "프로필"
    USERS ||..o{ ANALYSES : "요청"
    USERS ||--o{ USER_BOOKMARKS : "북마크"
    CONCEPTS ||--o{ USER_BOOKMARKS : "북마크됨"
    USERS {
        bigint id PK
        varchar email UK
    }
    USER_BOOKMARKS {
        bigint user_id PK, FK
        bigint concept_id PK, FK
        datetime created_at
    }
```
