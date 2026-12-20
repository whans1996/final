---
name: 커서 기반 페이지네이션 (오프셋과 비교)
category: database
difficulty: SENIOR
reference: https://docs.spring.io/spring-data/commons/reference/repositories/scrolling.html
prereq: 페이징 쿼리 (LIMIT·OFFSET과 COUNT), 인덱스와 복합 인덱스
---

## summary

오프셋 페이징은 앞의 N건을 건너뛰고 읽어서 뒤 페이지로 갈수록 느리고, 목록이 바뀌면 항목이 중복되거나 빠진다. 커서 페이징은 마지막으로 본 항목의 위치값을 기준으로 다음을 읽어 이 두 문제를 줄인다.

## body

## 핵심
- 오프셋 방식은 `LIMIT 20 OFFSET 10000`처럼 쓴다. DB가 앞의 10000건을 읽고 버리므로 깊은 페이지가 느리다.
- 커서 방식은 `WHERE id < :마지막id ORDER BY id DESC LIMIT 20`처럼 마지막 항목의 키를 조건으로 건다. 인덱스를 타서 깊이와 상관없이 일정하다.
- 커서는 보통 클라이언트가 다음 요청에 돌려주는 값(마지막 ID나 정렬 키)이다.
- 커서 방식은 "다음"만 자연스럽다. 7페이지로 바로 점프하는 번호 이동은 어렵다.
- 스프링 데이터는 이런 방식을 스크롤(Scroll) API로 지원한다.

## 주의
- 정렬 기준이 유일하지 않으면(예: 같은 시각의 항목이 여러 개) 항목이 빠지거나 중복된다. ID 같은 유일한 값을 보조 정렬로 함께 쓴다.
- 커서 값은 클라이언트가 바꿀 수 있으므로 서버에서 형식을 검증한다.

## summary-beginner

오프셋은 책에서 "앞의 1000쪽을 넘기고 읽어 줘"라고 하는 것이고, 커서는 "책갈피 꽂은 곳부터 읽어 줘"라고 하는 거예요. 책갈피가 훨씬 빨라요.

## summary-junior

오프셋은 깊어질수록 느리고 목록 변경 시 중복·누락이 생긴다. 커서는 마지막 항목의 키를 조건에 걸어 인덱스로 바로 찾는다. 정렬 키가 유일해야 하므로 ID를 함께 쓰고, 응답에 다음 커서를 담는다.

## summary-senior

커서 페이징은 위치를 번호가 아닌 값으로 가리켜 일정한 비용과 안정적인 순회를 얻는 대신 임의 페이지 이동을 포기한다. 정렬 키 유일성, 커서 노출·검증, 총 개수 필요성을 따져 고른다.

## body-beginner

무한 스크롤 화면을 생각해 보세요. 맨 아래에 닿으면 다음 글이 더 나와요. 이때 서버가 "지금 마지막으로 보낸 글이 몇 번이었지?"를 기억해 그 다음부터 보내요. 그 "마지막 글 번호"가 커서예요.

오프셋 방식은 "앞의 글 100개는 건너뛰고 보내 줘"예요. 건너뛸 글이 많아질수록 서버가 힘들어요. 새 글이 올라오면 같은 글이 또 보일 수도 있어요.

## 용어
- **커서**: 다음 데이터를 읽기 시작할 위치를 가리키는 값이에요.
- **오프셋**: 앞에서 몇 건을 건너뛸지 정하는 숫자예요.
- **무한 스크롤**: 아래로 내리면 계속 이어서 불러오는 화면이에요.

## 언제 보게 되나
- 피드·알림·댓글처럼 계속 쌓이는 목록을 만들 때 만나요.
- 페이지가 깊어질수록 목록 API가 느려질 때 만나요.

## body-junior

## 쿼리 모양
1. 첫 요청: `SELECT ... ORDER BY id DESC LIMIT 21`. 하나 더(21개) 읽어 다음 페이지 유무를 안다.
2. 응답: 20개와 `nextCursor`(마지막 항목 id), 다음이 있는지 표시를 준다.
3. 다음 요청: `WHERE id < :cursor ORDER BY id DESC LIMIT 21`.
4. 정렬이 시각 기준이면 `(created_at, id)` 두 값을 커서로 쓰고 복합 인덱스를 둔다.
5. 총 개수가 필요 없으면 `COUNT`도 생략해 비용을 아낀다.

## 주의
- 정렬 기준 컬럼에 인덱스가 없으면 커서여도 느리다.
- 삭제된 항목이 커서일 수 있으므로 "그 항목의 값보다 작은 것" 조건처럼 값 비교로 짠다.

## body-senior

## 선택 기준
관리자 화면처럼 번호 이동과 전체 개수가 필요하면 오프셋이 낫고, 데이터가 크고 빠르게 쌓이며 "더 보기"만 있으면 커서가 맞다. 둘은 사용자 경험의 차이다.

## 설계 포인트
- 정렬 키는 불변이고 유일해야 한다. 수정으로 값이 바뀌는 컬럼(수정일)을 단독 키로 쓰면 항목이 옮겨 다닌다.
- 커서는 불투명한 문자열(인코딩)로 내려주어 내부 구조를 숨기고 바뀌어도 호환되게 한다.
- 정렬 방향이 바뀌거나 필터가 바뀌면 이전 커서는 무효로 처리한다.
- 복합 정렬은 `(a, b)` 비교를 인덱스 순서와 맞춰야 범위 스캔이 된다.

## diagram

flowchart LR
  c1[요청 1] --> r1[20건 + nextCursor]
  r1 --> c2[요청 2 cursor]
  c2 --> r2[다음 20건 + nextCursor]
  r2 --> c3[요청 3 cursor]

## practice
- 목록 API 응답에 `items`, `nextCursor`, `hasNext`를 둔다.
- 정렬 컬럼과 보조 키(id)에 맞는 복합 인덱스가 있는지 `EXPLAIN`으로 확인한다.
- 페이지 번호 UI가 필요한지 기획과 먼저 합의한다.

## interview
- **Q. 오프셋 페이징이 느린 이유는?**
  - 앞의 N건을 읽고 버려야 해서 깊은 페이지일수록 읽는 양이 늘어난다.
- **Q. 커서 방식의 단점은?**
  - 임의 페이지로 바로 이동하기 어렵고 정렬 키가 유일해야 한다.

## example

```js
const rows = Array.from({ length: 10 }, (_, i) => ({ id: i + 1 })).reverse(); // id 10..1

function page(afterId, size) {
  const filtered = afterId == null ? rows : rows.filter((r) => r.id < afterId);
  const items = filtered.slice(0, size + 1); // 하나 더 읽어 다음 유무 확인
  const hasNext = items.length > size;
  const picked = items.slice(0, size);
  const nextCursor = hasNext ? picked[picked.length - 1].id : null;
  return { ids: picked.map((r) => r.id), nextCursor };
}

const first = page(null, 4);
console.log(first);                       // { ids: [10,9,8,7], nextCursor: 7 }
const second = page(first.nextCursor, 4);
console.log(second);                      // { ids: [6,5,4,3], nextCursor: 3 }
console.log(page(second.nextCursor, 4));  // { ids: [2,1], nextCursor: null }
```
