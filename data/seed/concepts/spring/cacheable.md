---
name: 캐시 추상화 (@Cacheable)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html
---

## summary

@Cacheable을 붙인 메서드는 같은 인자로 다시 호출되면 메서드를 실행하지 않고 저장해 둔 결과를 돌려준다. 자주 읽고 드물게 바뀌는 데이터의 조회 부담을 줄인다.

## body

## 핵심
- `@EnableCaching`으로 켠다. Boot는 캐시 라이브러리가 없으면 메모리 맵(`ConcurrentMapCache`)을 쓴다.
- `@Cacheable(cacheNames = "concepts", key = "#id")`: 결과를 저장하고 재사용한다.
- `@CacheEvict`: 데이터가 바뀔 때 캐시를 지운다. `@CachePut`: 항상 실행하고 결과로 캐시를 갱신한다.
- 운영에서는 만료 시간(TTL)을 지원하는 Caffeine이나 Redis를 붙인다.

## 주의
- 기본 메모리 캐시는 만료가 없어 계속 쌓인다.
- 수정·삭제 경로에서 `@CacheEvict`를 빠뜨리면 오래된 데이터가 계속 보인다.
- 프록시 방식이라 같은 클래스 내부 호출에는 캐시가 적용되지 않는다.
- 사용자별로 다른 결과(권한, 찜 여부)를 키 없이 캐시하면 다른 사람의 데이터가 보인다.

## summary-beginner

@Cacheable은 자주 받는 질문의 답을 메모장에 적어 두는 것과 같아요. 같은 질문이 다시 오면 다시 계산하지 않고 적어 둔 답을 바로 돌려줘요.

## summary-junior

`@Cacheable("books")`는 결과를 캐시에 넣고 같은 인자로 다시 부르면 메서드를 건너뛰고 캐시 값을 돌려준다. `@CachePut`은 항상 실행해 캐시를 갱신하고, `@CacheEvict`는 캐시를 비운다.

## summary-senior

캐시 추상화는 애너테이션 선언만으로 캐시 채우기·갱신·삭제를 분리해 준다. 대신 키 생성 규칙과 각 애너테이션의 실행 방식 차이를 개발자가 정확히 알아야 한다.

## body-beginner

도서관 안내 데스크를 떠올려 보세요. "이 책 어디 있어요?"라는 질문을 받을 때마다 서고를 다 뒤지면 오래 걸려요. 그래서 한 번 찾은 위치를 메모장에 적어 두고, 같은 질문이 오면 메모를 보고 바로 답해요. `@Cacheable`을 붙인 메서드도 이렇게 결과를 저장해 두고, 같은 인자로 다시 불리면 메서드를 실행하지 않고 저장한 값을 돌려줘요.

## 용어
- 캐시: 결과를 잠시 저장해 두는 곳이에요. 키와 값을 짝지어 보관해요.
- 키: 메모장에서 답을 찾는 기준이에요. 보통 메서드 인자로 만들어져요.
- 캐시 비우기(evict): 낡거나 쓰지 않는 메모를 지우는 일이에요.

## 언제 보게 되나
조회 메서드 위에 `@Cacheable("이름")`이, 수정·삭제 메서드 위에 `@CacheEvict`가 붙어 있는 코드를 보게 돼요. 데이터가 바뀌면 메모도 지워야 한다는 짝을 함께 기억해 두세요.

## body-junior

## 핵심
- `@Cacheable`에는 최소한 캐시 이름이 필요하다. `@Cacheable({"books", "isbns"})`처럼 여러 캐시를 줄 수도 있다.
- 키는 기본으로 `KeyGenerator`(`SimpleKeyGenerator`)가 인자로 만든다. 인자가 여러 개면 복합 키를 쓴다.
- `key = "#isbn"`처럼 SpEL로 필요한 인자(또는 그 속성)만 골라 키를 만들 수 있다. 메서드 시그니처가 제각각이라 기본 생성기보다 이 방식이 권장된다.
- `condition = "#name.length() < 32"`처럼 캐시를 적용할 조건을 걸 수 있다.

## 애너테이션별 실행 방식
- `@Cacheable`: 캐시에 값이 있으면 메서드 호출을 건너뛴다. 결과를 캐시에 넣어야 하므로 반환값이 필요하다.
- `@CachePut`: 메서드를 항상 실행하고 그 결과를 캐시에 넣는다. 흐름 최적화가 아니라 캐시 채우기용이다.
- `@CacheEvict`: 캐시에서 데이터를 지우는 트리거다. 반환값을 쓰지 않으므로 `void` 메서드에도 붙일 수 있고, `allEntries = true`면 키 하나가 아니라 캐시 전체를 비운다.
- `@Caching`: 키나 조건이 다른 같은 종류의 애너테이션을 한 메서드에 여러 개 붙일 때 쓴다.

## 주의
- `key`와 `keyGenerator`는 함께 쓸 수 없다. 둘 다 지정하면 예외가 난다. `cacheManager`와 `cacheResolver`도 마찬가지다.
- 한 메서드에 `@CachePut`과 `@Cacheable`을 같이 붙이지 않는다. 하나는 호출을 건너뛰고 하나는 호출을 강제해 예상과 다르게 동작한다.

## body-senior

## 설계 의도
- 채우기(`@Cacheable`)·갱신(`@CachePut`)·삭제(`@CacheEvict`)를 별도 애너테이션으로 나눠 각 메서드의 의도를 선언으로 드러낸다.
- `@Cacheable`·`@CachePut`·`@CacheEvict`·`@CacheConfig`는 메타 애너테이션으로 쓸 수 있다. 키·조건이 반복되면 `@SlowService` 같은 내 애너테이션으로 묶어 중복을 없애고, 코드에서 `org.springframework` import를 피할 수도 있다.

## 다른 선택지와 기준
- 키: 메서드별 SpEL `key`가 기본 권장이고, 규칙이 복잡하거나 공유해야 하면 `keyGenerator` 빈을 지정한다.
- 캐시 선택: 고정이면 `cacheManager`, 실행 시점 인자로 캐시를 골라야 하면 `CacheResolver`를 쓴다. 둘을 같이 주면 `CacheResolver`가 지정한 `CacheManager`를 무시한다.

## 실제 위험
- Spring 4.0 이전 키 전략은 인자의 `hashCode()`만 봐서 키 충돌이 날 수 있었다. 예전 `DefaultKeyGenerator`를 되살릴 때는 이 점을 감안한다.
- 리액티브 메서드에 붙이면 `Mono`는 발행된 객체를, `Flux`는 미리 모은 목록을 통째로 저장하는 거친 방식이다. 조합·배압이 얽힌 정교한 리액티브 흐름에는 맞지 않는다.
- `@Retryable`과 함께 쓰면 재시도 Advice가 가장 바깥에 놓여, 매 재시도가 캐시를 먼저 확인한다.

## example

```java
@Configuration
@EnableCaching
public class CacheConfig { }
```

```java
@Service
public class ConceptService {

    @Cacheable(cacheNames = "concept", key = "#id")
    public ConceptResponse get(long id) {
        return ConceptResponse.from(conceptMapper.findById(id));
    }

    @CacheEvict(cacheNames = "concept", key = "#id")
    @Transactional
    public void update(long id, ConceptUpdateRequest req) {
        conceptMapper.update(id, req);
    }
}
```
