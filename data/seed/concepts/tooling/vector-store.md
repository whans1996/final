---
name: 벡터 DB와 유사도 검색 (pgvector)
category: tooling
difficulty: JUNIOR
reference: https://github.com/pgvector/pgvector
prereq: 인덱스와 복합 인덱스
---

## summary

벡터 DB는 글을 숫자 배열(임베딩)로 바꿔 저장하고, 질문과 값이 같은 행이 아니라 "가까운" 행을 찾아 준다. pgvector는 PostgreSQL에 벡터 타입과 거리 연산자, 근사 검색 인덱스를 더하는 확장이다.

## body

## 핵심
- 관계형 DB 조회는 조건과 정확히 맞는 행을 찾는다. 벡터 검색은 질문 벡터와 거리가 가까운 순서로 행을 고른다.
- 임베딩은 임베딩 모델이 만든다. 벡터 저장소는 그 값을 저장하고 검색할 뿐, 스스로 만들지 않는다.
- pgvector는 `vector(n)` 열 타입과 거리 연산자를 준다. `<->`는 L2(유클리드) 거리, `<=>`는 코사인 거리, `<#>`는 내적에 음수를 붙인 값, `<+>`는 L1 거리다.
- 기본은 모든 행과 거리를 재는 정확 검색이라 놓치는 결과가 없다. 근사 인덱스(HNSW, IVFFlat)를 걸면 빨라지는 대신 정확 검색과 결과가 다를 수 있다.

## 주의
- 근사 인덱스에 조건 필터를 함께 걸면 원하는 개수보다 적은 행이 나올 수 있다.
- IVFFlat은 이미 들어 있는 행으로 목록을 나누므로 데이터가 쌓인 뒤 만든다. HNSW는 학습 단계가 없어 빈 테이블에도 만들 수 있다.
- NULL 벡터는 인덱스에 들어가지 않고, 코사인 거리 인덱스에는 0 벡터도 들어가지 않는다.

## summary-beginner

벡터 DB는 글의 뜻을 숫자 좌표로 바꿔 두고, 질문과 좌표가 가까운 글을 찾아 주는 저장소예요. 단어가 똑같지 않아도 뜻이 비슷하면 찾아낼 수 있어요.

## summary-junior

`vector(n)` 열에 임베딩을 저장하고 `ORDER BY embedding <=> 질문벡터 LIMIT k`처럼 거리순으로 고른다. 행이 많아지면 HNSW나 IVFFlat 인덱스로 근사 검색을 한다. Spring AI에서는 `VectorStore.add`와 `similaritySearch`로 같은 일을 한다.

## summary-senior

정확 검색은 재현율이 완벽하지만 행 수에 비례해 느려지고, 근사 인덱스는 속도와 재현율을 맞바꾼다. HNSW와 IVFFlat은 빌드 시간·메모리·검색 품질이 달라 데이터 크기와 갱신 패턴으로 고른다.

## body-beginner

도서관 사서에게 "회사 돈 관리하는 법 책"을 물었더니 제목에 그 말이 없는 "기업 재무 입문"을 찾아 줬다고 생각해 보세요. 사서는 글자가 아니라 뜻을 기억하고 있어요. 벡터 DB도 비슷하게, 글마다 뜻을 나타내는 숫자 좌표를 붙여 두고 질문의 좌표와 가까운 글을 찾아요.

다만 "가깝다"는 것은 뜻이 비슷하다는 것이지 정답이라는 뜻은 아니에요. 찾은 글이 정말 질문에 맞는지는 따로 확인해야 해요.

## 용어
- 임베딩: 글이나 이미지를 뜻이 담긴 숫자 배열로 바꾼 값이에요.
- 벡터: 그런 숫자 배열 하나예요. 지도 위 좌표처럼 생각하면 돼요.
- 유사도 검색: 질문 벡터와 가장 가까운 벡터들을 찾는 일이에요.
- 확장(extension): 데이터베이스에 새 기능을 더하는 추가 부품이에요.

## 언제 보게 되나
문서를 질문으로 찾아 AI 답에 근거로 넣는 기능(RAG)이나 비슷한 글 추천 기능의 코드에서 `VectorStore`, `similaritySearch`, `vector(...)` 타입 열을 보게 돼요.

## body-junior

## 순서
1. 확장을 켠다: `CREATE EXTENSION vector;`
2. 벡터 열을 둔 테이블을 만든다: `embedding vector(3)`처럼 차원 수를 적는다. 차원은 임베딩 모델이 내는 크기와 같아야 한다.
3. 문서를 임베딩 모델에 통과시켜 벡터를 얻고 원문과 함께 저장한다.
4. 질문도 같은 모델로 벡터를 만든 뒤 `ORDER BY embedding <=> 질문벡터 LIMIT 5`로 가까운 행을 고른다.
5. 행이 많아지면 `CREATE INDEX ON items USING hnsw (embedding vector_cosine_ops);`처럼 쓰려는 거리와 같은 연산자 클래스로 인덱스를 만든다.

## 왜 이 순서인가
문서와 질문을 같은 모델로 바꿔야 같은 좌표계에서 거리를 잴 수 있다. 인덱스의 연산자 클래스(`vector_l2_ops`, `vector_cosine_ops`)가 쿼리의 연산자와 다르면 인덱스를 쓰지 못하므로 거리 종류를 먼저 정한다.

## Spring AI에서
- `vectorStore.add(documents)`를 부르면 저장소에 설정된 임베딩 모델이 벡터를 만들어 원문·메타데이터와 함께 저장한다.
- `SearchRequest.builder()`의 `query`, `topK`(기본 4), `similarityThreshold`(0~1, 1에 가까울수록 비슷함), `filterExpression`(메타데이터 조건)으로 검색 범위를 정한다.

## body-senior

## 설계 의도
pgvector는 벡터를 별도 저장소가 아니라 기존 관계형 데이터 옆에 둔다. 그래서 조인, ACID 트랜잭션, 시점 복구 같은 PostgreSQL 기능을 벡터에도 그대로 쓴다.

## 인덱스 고르기
- HNSW: 다층 그래프로 검색한다. 속도와 재현율의 균형이 IVFFlat보다 좋지만 빌드가 느리고 메모리를 더 쓴다. 빈 테이블에도 만들 수 있다.
- IVFFlat: 벡터를 목록으로 나눠 가까운 목록만 본다. 빌드가 빠르고 메모리를 덜 쓰지만 검색 성능은 낮다. 기존 행으로 목록을 만들므로 데이터가 쌓인 뒤 만든다.
- 정확도가 중요하고 행이 적으면 인덱스 없이 정확 검색으로 시작하는 것도 선택지다.

## 위험
- 근사 인덱스와 필터를 함께 쓰면 결과가 모자랄 수 있다. HNSW는 반복 인덱스 스캔 설정으로 완화할 수 있고, IVFFlat은 적은 데이터로 만들었거나 탐색 목록 수가 낮을 때 생긴다.
- 근사 인덱스의 검색 폭(HNSW의 `hnsw.ef_search`, IVFFlat의 `ivfflat.probes`)을 늘리면 재현율이 오르는 대신 느려진다. 기본값에서 시작해 정확 검색과 비교하며 조정한다.
- 임베딩 모델을 바꿀 때는 기존 벡터도 새 모델로 다시 만드는 편이 좋다. 문서와 질문이 같은 모델에서 나와야 거리를 비교할 수 있다.

## diagram
flowchart LR
  D[문서] --> E1[임베딩 모델]
  E1 --> S[(벡터 열 저장)]
  Q[질문] --> E2[같은 임베딩 모델]
  E2 --> K[거리순 상위 k개]
  S --> K
  K --> R[관련 문서]

## practice
- 문서와 질문은 같은 임베딩 모델로 바꾼다.
- 거리 종류를 먼저 정하고 그에 맞는 연산자와 인덱스 연산자 클래스를 쓴다.
- 문서 출처·분류 같은 메타데이터를 함께 저장해 필터로 범위를 좁힌다.
- 근사 인덱스를 건 뒤에는 정확 검색 결과와 비교해 놓치는 문서가 얼마나 되는지 확인한다.

## interview
- **Q. 벡터 검색은 일반 SQL 조회와 무엇이 다른가요?**
  - SQL 조건 조회는 정확히 맞는 행을 찾고, 벡터 검색은 질문 벡터와 거리가 가까운 순서로 행을 찾는다.
- **Q. HNSW와 IVFFlat은 어떻게 고르나요?**
  - HNSW는 검색 품질과 속도가 좋지만 빌드가 느리고 메모리를 더 쓴다. IVFFlat은 빌드가 빠르고 가볍지만 데이터가 쌓인 뒤 만들어야 하고 검색 성능이 낮다.
- **Q. 근사 인덱스를 쓰면 무엇을 잃나요?**
  - 재현율이다. 정확 검색이라면 나왔을 행이 빠질 수 있다.

## example

```java
// Spring AI VectorStore로 저장하고 찾기 (pgvector가 저장소일 때도 같은 코드)
List<Document> docs = List.of(
        Document.builder().text("트랜잭션은 여러 작업을 한 단위로 묶어 모두 성공하거나 모두 취소한다")
                .metadata("category", "database").build(),
        Document.builder().text("@Transactional은 프록시가 메서드 앞뒤에서 트랜잭션을 연다")
                .metadata("category", "spring").build());

vectorStore.add(docs); // 저장소의 임베딩 모델이 벡터를 만들어 함께 저장

List<Document> hits = vectorStore.similaritySearch(SearchRequest.builder()
        .query("작업을 한꺼번에 되돌리는 방법")   // 단어가 달라도 뜻이 가까우면 찾는다
        .topK(3)
        .similarityThreshold(0.5)
        .filterExpression("category == 'database'")
        .build());

hits.forEach(d -> System.out.println(d.getText()));
```
