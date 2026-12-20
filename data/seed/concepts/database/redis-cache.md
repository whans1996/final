---
name: Redis 캐시 저장소
category: database
difficulty: JUNIOR
reference: https://docs.spring.io/spring-data/redis/reference/index.html
prereq: 캐시 추상화 (@Cacheable)
---

## summary

Redis는 메모리에 키와 값을 저장하는 빠른 저장소다. DB 앞에 두어 자주 읽는 결과를 잠시 보관하면 DB 부담이 줄고, 만료 시간(TTL)으로 오래된 값이 자동으로 사라진다.

## body

## 핵심
- Redis는 데이터를 메모리에 두기 때문에 읽기가 매우 빠르다. 대신 용량이 DB보다 작고 재시작하면 사라질 수 있다.
- 흔한 사용법은 캐시 어사이드다. 먼저 캐시를 보고, 없으면 DB에서 읽어 캐시에 넣는다.
- 키마다 만료 시간(TTL)을 줄 수 있어, 지나면 자동으로 지워진다.
- 스프링은 Spring Data Redis와 캐시 추상화(`@Cacheable`)로 Redis를 쓸 수 있다.
- 여러 서버가 같은 Redis를 쓰면 서버 간에 캐시를 공유한다. 서버 메모리 캐시와의 큰 차이다.

## 주의
- 원본 데이터가 바뀌었는데 캐시가 남아 있으면 오래된 값을 읽는다. 갱신 시 캐시를 지우거나 TTL을 짧게 둔다.
- Redis는 원본 저장소가 아니다. 없어져도 DB에서 다시 만들 수 있는 데이터만 둔다.

## summary-beginner

Redis는 자주 쓰는 물건을 책상 위에 올려 둔 것 같아요. 서랍(DB)까지 가지 않아도 바로 꺼낼 수 있어요. 대신 오래 두면 낡을 수 있어서 유통기한(TTL)을 붙여요.

## summary-junior

캐시 어사이드로 먼저 Redis를 조회하고, 없으면 DB를 읽어 TTL과 함께 저장한다. 데이터가 바뀌면 해당 키를 지운다. 스프링에서는 `@Cacheable`과 Redis 캐시 매니저로 연결한다.

## summary-senior

캐시는 정합성을 일부 내주고 속도를 사는 거래다. 키 설계, TTL, 무효화 시점, 캐시가 죽었을 때 DB로 떨어지는 부하(동시 폭주)까지 계산해야 한다. 원본은 항상 DB에 둔다.

## body-beginner

식당 주방을 생각해 보세요. 인기 메뉴 재료를 냉장고(DB)에서 매번 꺼내면 느려요. 그래서 조리대 옆 작은 선반(Redis)에 미리 올려 둬요.

선반은 작아서 오래된 재료는 치워야 해요. 그게 TTL(유통기한)이에요. 선반에 있으면 바로 쓰고(캐시 적중), 없으면 냉장고에서 가져와 선반에 올려요. 예제가 바로 그 흐름이에요.

## 용어
- **캐시**: 자주 쓰는 결과를 빠른 곳에 잠시 보관한 것이에요.
- **TTL**: 보관 만료 시간이에요.
- **캐시 적중(hit)**: 찾는 값이 캐시에 있는 경우예요.

## 언제 보게 되나
- 같은 조회가 반복돼 DB가 느려질 때 만나요.
- 로그인 세션이나 임시 코드 저장에도 써요.

## body-junior

## 사용 흐름
1. 키를 정한다. 예: `concept:42`처럼 종류와 식별자를 붙인다.
2. 조회 시 캐시를 먼저 본다. 있으면 반환한다.
3. 없으면 DB에서 읽어 TTL을 붙여 저장한다.
4. 수정·삭제 시 해당 키를 지운다(무효화).
5. 스프링에서는 `@Cacheable(cacheNames = "concepts", key = "#id")`로 같은 흐름을 선언하고, 캐시 설정에서 TTL을 정한다.

## 주의
- 객체를 저장할 때 직렬화 방식(JSON 등)을 정해야 한다. 클래스가 바뀌면 이전 값을 못 읽을 수 있다.
- 값이 큰 키는 네트워크 비용이 커진다. 필요한 필드만 둔다.

## body-senior

## 설계 판단
캐시 후보는 읽기가 많고 변경이 적으며 약간 오래된 값이 허용되는 데이터다. 결제처럼 정확성이 필수인 값은 캐시하지 않는다.

## 장애 시나리오
- 인기 키가 동시에 만료되면 요청이 한꺼번에 DB로 몰린다. TTL에 무작위 오차를 주거나 한 요청만 재조회하게 잠근다.
- Redis가 내려가도 서비스가 DB로 계속 동작하도록 캐시 오류를 삼키고 우회한다.

## 서버 메모리 캐시와의 선택
서버 한 대면 메모리 캐시가 단순하다. 서버가 여러 대이거나 재배포 때 캐시를 유지해야 하면 공유 저장소가 맞다. 대신 네트워크 지연과 운영 대상이 하나 늘어난다.

## diagram

flowchart TD
  app[앱] --> q{캐시에 있나}
  q -->|있음| hit[캐시 값 반환]
  q -->|없음| db[(DB 조회)]
  db --> save[TTL과 함께 저장]
  save --> hit

## practice
- 캐시 키에 버전이나 종류를 붙여 충돌을 피한다.
- 데이터를 고치는 코드 옆에 무효화 코드를 함께 두고 리뷰에서 확인한다.
- 적중률을 모니터링해 캐시가 실제로 효과가 있는지 본다.

## interview
- **Q. 캐시 어사이드란?**
  - 앱이 캐시를 먼저 보고 없으면 DB에서 읽어 캐시에 채우는 방식이다.
- **Q. 캐시와 DB 값이 달라지는 문제는 어떻게 줄이나?**
  - 수정 시 키를 지우고 TTL을 짧게 두어 낡은 값이 오래 남지 않게 한다.

## example

```js
// Redis 없이 같은 흐름을 흉내 낸 캐시 어사이드 예제
const cache = new Map();
let dbCalls = 0;

function readFromDb(id) {
  dbCalls++;
  return { id, name: `개념 ${id}` };
}

function getConcept(id, now, ttlMs = 1000) {
  const key = `concept:${id}`;
  const hit = cache.get(key);
  if (hit && hit.expiresAt > now) return hit.value;   // 캐시 적중
  const value = readFromDb(id);                       // 없으면 DB
  cache.set(key, { value, expiresAt: now + ttlMs });  // TTL과 함께 저장
  return value;
}

console.log(getConcept(1, 0).name);    // 개념 1 (DB)
console.log(getConcept(1, 500).name);  // 개념 1 (캐시)
console.log(getConcept(1, 2000).name); // 개념 1 (만료되어 DB)
console.log("DB 호출 수:", dbCalls);   // 2
```
