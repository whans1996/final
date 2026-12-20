---
name: 정규화 (1NF·2NF·3NF)와 반정규화
category: database
difficulty: JUNIOR
reference: https://dev.mysql.com/doc/refman/8.4/en/glossary.html#glos_normalized
ncs: 2001020403_19v4, 2001020404_19v4
prereq: 기본 키와 외래 키
---

## summary

정규화는 겹쳐 저장된 값을 여러 테이블로 나누고 ID로 이어서, 같은 사실을 한 곳에만 두는 설계 방법이다. 반정규화는 읽기 성능을 위해 일부러 중복을 남기는 반대 방향의 선택이다.

## body

## 핵심
- 정규화의 목적은 중복을 없애 갱신 이상을 막는 것이다. 같은 닉네임이 행마다 복사되어 있으면 한 행만 고쳐 값이 어긋나거나(수정 이상), 분석이 없는 회원은 저장할 곳이 없거나(삽입 이상), 마지막 분석을 지우면 회원 정보까지 사라진다(삭제 이상).
- 1NF: 칸 하나에 값 하나만 둔다. `'JOIN,인덱스'` 같은 쉼표 목록이나 `concept1`·`concept2`처럼 반복되는 컬럼 묶음은 별도 테이블의 행으로 뺀다.
- 2NF: 1NF이면서, 키가 아닌 컬럼이 복합 키 전체에 기대야 한다. `(analysis_id, concept_id)`가 키인 표에 `concept_name`이 있으면 `concept_id`만으로 정해지므로(부분 종속) 개념 테이블로 옮긴다.
- 3NF: 2NF이면서, 키가 아닌 컬럼이 다른 비키 컬럼을 거쳐 정해지면 안 된다. 분석 행에 `user_email`과 `user_nickname`이 함께 있으면 닉네임은 이메일(회원)을 거쳐 정해지므로(이행 종속) 회원 테이블로 옮긴다.
- 나눈 테이블은 외래 키로 잇고, 필요할 때 JOIN으로 다시 한 표처럼 읽는다.
- 반정규화는 테이블을 나누지 않고 값을 복사해 두는 방식이다. 보통 적재 뒤 거의 수정하지 않는 데이터 웨어하우스처럼, 일관성 유지보다 조회 속도가 중요한 곳에서 쓴다.

## 주의
- 정규화가 늘 정답은 아니다. 주로 읽기만 하고 통째로 지웠다 다시 넣는 데이터라면 큰 테이블 몇 개에 중복을 두는 편이 낫다.
- 반정규화로 복사한 값은 원본이 바뀔 때 함께 고쳐야 한다. 그 책임이 어디(같은 트랜잭션, 배치)에 있는지 정하지 않으면 값이 조용히 어긋난다.

## summary-beginner

정규화는 같은 정보를 여러 곳에 적지 않도록 표를 나누는 정리법이에요. 닉네임을 회원 표 한 곳에만 적어 두면 바꿀 때도 한 곳만 고치면 돼요.

## summary-junior

1NF는 칸마다 값 하나, 2NF는 복합 키의 일부에만 기대는 컬럼 제거, 3NF는 비키 컬럼을 거쳐 정해지는 컬럼 제거다. 나눈 테이블은 외래 키로 잇고 JOIN으로 읽는다. 읽기가 압도적이면 반정규화로 중복을 일부러 남긴다.

## summary-senior

정규화는 쓰기 일관성을 스키마가 보장하게 하고, 반정규화는 그 보장을 애플리케이션 코드로 옮기는 대신 조회 비용을 줄인다. 보통 OLTP는 3NF를 기준으로 두고, 측정된 조회 병목에만 반정규화를 더한다.

## body-beginner

반 친구들 연락처를 수첩에 적는다고 해 볼게요. 모임 기록을 적을 때마다 친구 이름 옆에 전화번호를 매번 같이 적었다면, 친구가 번호를 바꿨을 때 수첩 전체를 뒤져 하나하나 고쳐야 해요. 하나라도 빠뜨리면 어느 번호가 맞는지 모르게 되지요. 연락처는 맨 앞 한 쪽에만 적고 모임 기록에는 친구 번호(1번, 2번)만 적으면 이런 일이 없어요. 이렇게 정리하는 방법이 정규화예요.

왜이코드로 바꾸면, 분석 기록마다 회원 닉네임을 복사해 두지 않고 회원 표에 한 번만 적어요. 분석 표에는 "몇 번 회원의 분석인지"만 남겨요.

반대로 아주 자주 읽는 값은 일부러 복사해 두기도 해요. 이것을 반정규화라고 해요. 빨리 읽을 수 있지만 고칠 곳이 늘어나요.

## 용어
- **중복**: 같은 정보가 여러 곳에 적혀 있는 상태예요.
- **갱신 이상**: 중복 때문에 고치거나 넣거나 지울 때 정보가 어긋나거나 사라지는 문제예요.
- **1NF·2NF·3NF**: 정규화를 얼마나 했는지 나타내는 단계예요. 숫자가 클수록 더 잘게 나눈 거예요.
- **복합 키**: 컬럼 두 개 이상을 묶어 행을 가리키는 키예요.
- **JOIN**: 나눠 둔 표를 다시 이어 붙여 읽는 SQL이에요.
- **반정규화**: 빨리 읽으려고 일부러 정보를 복사해 두는 것이에요.

## 언제 보게 되나요
- 새 기능에 쓸 테이블을 설계할 때요.
- "닉네임을 바꿨는데 어떤 화면에는 옛 이름이 보여요" 같은 버그를 고칠 때요.

표를 만들 때 "이 값을 바꾸면 몇 군데를 고쳐야 하지?"라고 한 번만 물어보세요. 답이 한 군데면 잘 나눈 거예요.

## body-junior

## 핵심
- 예제의 `analysis_flat`은 두 가지 문제를 한꺼번에 보여 준다. `concept_names`는 쉼표 목록(1NF 위반), `user_nickname`은 `user_email`을 거쳐 정해지는 값(3NF 위반)이다.
- 쉼표 목록을 `analysis_concepts` 행으로 풀 때 `concept_name`까지 함께 두면 2NF 위반이 된다. 키가 `(analysis_id, concept_id)`인데 이름은 `concept_id`만으로 정해지기 때문이다. 그래서 이름은 `concepts`로 옮긴다.
- 결과는 `users`·`analyses`·`concepts`·`analysis_concepts` 네 테이블이다. `analyses.user_id`와 연결 테이블의 두 컬럼은 외래 키로 원본을 가리킨다.
- 닉네임을 바꿀 때 정규화 전에는 회원의 모든 분석 행을 고쳐야 했지만, 뒤에는 `users` 한 행만 고친다.
- 반정규화 예: 분석 목록에 개념 수를 매번 세기 부담스럽다면 `analyses.concept_count`를 둔다. 이때 `analysis_concepts`에 행을 넣는 같은 트랜잭션에서 개수도 함께 고친다.

## 순서
1. 1NF: 목록·반복 컬럼을 행으로 풀어 칸마다 값 하나로 만든다.
2. 2NF: 복합 키가 있는 표에서 키 일부에만 기대는 컬럼을 떼어 낸다.
3. 3NF: 비키 컬럼을 거쳐 정해지는 컬럼을 떼어 낸다.
4. 조회 성능을 측정해 병목이 확인된 곳만 반정규화한다.
앞 단계가 끝나야 다음 단계의 종속 관계가 보인다. 목록이 한 칸에 뭉쳐 있으면 어느 컬럼이 키의 어느 부분에 기대는지 따질 수 없다.

## 주의
- MyBatis 매퍼에서 `FIND_IN_SET`이나 `LIKE '%,값,%'`로 쉼표 목록을 뒤지고 있으면 1NF 위반을 의심해 본다. 이런 조건은 인덱스를 쓰기 어렵고 외래 키도 걸 수 없다.
- 반정규화 컬럼은 갱신 경로가 하나라도 빠지면 틀린 값이 남는다. 그 값을 고치는 코드가 어디에 있는지 주석이나 문서로 남기기를 권한다.

## body-senior

## 설계 의도
- 정규화는 "한 사실은 한 행"을 스키마로 강제해, 쓰기 경로가 몇 개든 일관성을 DB가 지키게 한다. 그 대가로 읽기마다 JOIN이 늘어난다.
- 3NF에서 멈추는 이유는 보통 그 이상(BCNF, 4NF)으로 가도 업무 테이블에서 얻는 것이 적고 테이블 수만 늘기 때문이다. 다만 후보 키가 여럿 겹치는 표라면 BCNF까지 따져 볼 만하다.

## 다른 선택지
- 반정규화 컬럼: 목록 화면처럼 같은 집계를 반복해 읽고, 원본 변경 경로가 한두 곳으로 좁을 때. 변경 경로가 많으면 동기화 비용이 더 크다.
- 조회 전용 테이블이나 리포트용 복제본: 분석·통계처럼 적재 뒤 거의 바꾸지 않는 데이터. 운영 테이블은 정규화로 두고 읽기 모델만 따로 반정규화한다.
- 인덱스·쿼리 조정: 반정규화보다 먼저 시도한다. 중복을 만들지 않고 JOIN 비용을 줄일 수 있는지 `EXPLAIN`으로 확인하는 편이 좋다.

## 위험
- 반정규화 값은 오류 없이 틀려진다. 배치나 관리자 화면처럼 정상 경로를 우회하는 쓰기가 생기는 순간 어긋나므로, 주기적으로 원본에서 다시 계산해 비교하는 검사를 두기를 권한다.
- 과하게 나누면 화면 하나를 그리는 데 테이블 대여섯 개를 JOIN하게 된다. 나눌지 말지는 "이 값이 독립적으로 바뀌는가"로 판단한다.

## diagram
flowchart LR
  A["주문 한 줄에 고객 정보와 상품 목록이 같이 있음"] --> B[1NF: 한 칸에 값 하나]
  B --> C[2NF: 일부 키에만 매달린 값 분리]
  C --> D[3NF: 키가 아닌 값끼리의 의존 분리]
  D --> E[고객·주문·상품 테이블]

## practice
- 새 테이블을 설계할 때 같은 값이 여러 행에 반복되면 별도 테이블로 뺄 수 있는지 먼저 본다.
- 한 컬럼에 쉼표로 여러 값을 넣고 있으면 1NF 위반이니 연결 테이블로 바꾼다.
- 조회가 너무 복잡하거나 느릴 때만 근거를 남기고 일부러 반정규화한다.
- 반정규화한 값은 어디서 갱신하는지 코드와 문서에 적어 둔다.

## interview
- **Q. 정규화를 왜 하나요?**
  - 같은 정보를 한 곳에만 두어 수정·삭제·삽입 때 값이 어긋나는 이상 현상을 막으려는 것이다.
- **Q. 1NF·2NF·3NF를 한 줄로 설명해 보세요.**
  - 칸마다 값 하나, 키 일부에만 의존하는 값 분리, 키가 아닌 값에 의존하는 값 분리 순서다.
- **Q. 반정규화는 언제 하나요?**
  - 조인 비용이 실제로 문제일 때, 중복 관리 부담을 알고도 읽기 속도를 얻으려고 선택한다.

## example

```sql
-- 정규화 전: 쉼표 목록(1NF 위반)과 회원 정보 복사(3NF 위반)
CREATE TABLE analysis_flat (
  analysis_id BIGINT PRIMARY KEY,
  user_email VARCHAR(100) NOT NULL,
  user_nickname VARCHAR(50) NOT NULL,
  repo_url VARCHAR(300) NOT NULL,
  concept_names VARCHAR(500) NULL
);
INSERT INTO analysis_flat VALUES
  (1, 'kim@example.com', '동동', 'https://github.com/kim/shop', 'JOIN,인덱스'),
  (2, 'kim@example.com', '동동', 'https://github.com/kim/blog', 'Pinia');

-- 수정 이상: 한 행만 고치면 같은 회원의 닉네임이 둘로 갈린다
UPDATE analysis_flat SET user_nickname = '동환' WHERE analysis_id = 1;
SELECT DISTINCT user_email, user_nickname FROM analysis_flat;
```

```sql
-- 정규화 후 (3NF)
CREATE TABLE users (
  id BIGINT PRIMARY KEY,
  email VARCHAR(100) NOT NULL UNIQUE,
  nickname VARCHAR(50) NOT NULL
);
CREATE TABLE analyses (
  id BIGINT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  repo_url VARCHAR(300) NOT NULL,
  concept_count INT NOT NULL DEFAULT 0, -- 반정규화: 목록 화면용 개수
  CONSTRAINT fk_analyses_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE TABLE concepts (
  id BIGINT PRIMARY KEY,
  name VARCHAR(100) NOT NULL UNIQUE
);
CREATE TABLE analysis_concepts (
  analysis_id BIGINT NOT NULL,
  concept_id BIGINT NOT NULL,
  PRIMARY KEY (analysis_id, concept_id),
  CONSTRAINT fk_ac_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id),
  CONSTRAINT fk_ac_concept FOREIGN KEY (concept_id) REFERENCES concepts (id)
);

INSERT INTO users VALUES (1, 'kim@example.com', '동동');
INSERT INTO analyses (id, user_id, repo_url, concept_count) VALUES
  (1, 1, 'https://github.com/kim/shop', 2), (2, 1, 'https://github.com/kim/blog', 1);
INSERT INTO concepts VALUES (10, 'JOIN'), (11, '인덱스'), (12, 'Pinia');
INSERT INTO analysis_concepts VALUES (1, 10), (1, 11), (2, 12);

-- 닉네임은 한 곳만 고친다
UPDATE users SET nickname = '동환' WHERE id = 1;

-- JOIN으로 다시 한 표처럼 읽는다
SELECT a.id, u.nickname, c.name
FROM analyses a
JOIN users u ON u.id = a.user_id
JOIN analysis_concepts ac ON ac.analysis_id = a.id
JOIN concepts c ON c.id = ac.concept_id
ORDER BY a.id, c.id;
```
