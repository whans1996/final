---
name: 캐시 무효화와 정합성 (갱신·삭제·TTL·커밋 시점)
category: database
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/integration/cache/strategies.html
prereq: 캐시 추상화 (@Cacheable), Redis 캐시 저장소
ncs: 2001020211_23v6, 2001020408_19v4
---

## summary

캐시는 원본 데이터가 바뀌어도 스스로 알지 못하므로, 바뀔 때 캐시를 지울지 새 값으로 덮을지, 놓친 경우를 TTL로 어떻게 정리할지, 트랜잭션 커밋과 캐시 쓰기 순서를 어떻게 맞출지를 정해야 한다. 스프링 캐시 추상화는 잠금을 걸지 않으므로 동시 요청에서 낡은 값이 남을 수 있다는 전제로 설계한다.

## body

## 핵심
- 스프링 캐시 추상화의 `@Cacheable`은 "없으면 실행하고 넣기"다. 기본으로 아무것도 잠그지 않아, 같은 키를 여러 스레드가 동시에 계산하거나 동시 갱신·삭제로 낡은 값이 남을 수 있다.
- 원본이 바뀌는 경로에는 둘 중 하나를 둔다. `@CacheEvict`는 키를 지워 다음 조회가 원본을 다시 읽게 하고, `@CachePut`은 메서드를 항상 실행해 결과로 캐시를 덮는다.
- `@CacheEvict`는 기본으로 메서드가 정상 끝난 뒤 지운다. 예외로 끝나면 지우지 않는다. `beforeInvocation = true`면 결과와 상관없이 실행 전에 지운다.
- TTL은 무효화를 놓쳤을 때의 안전망이다. Spring Data Redis는 `entryTtl`로 만료 시간을 주며, 만료 시간은 저장·갱신 때만 다시 정해지고 읽을 때는 늘지 않는다.
- 트랜잭션 안에서 캐시를 바꾸면 커밋 전에 캐시가 먼저 바뀔 수 있다. `RedisCacheManager`의 `transactionAware()`는 캐시 쓰기를 트랜잭션 커밋 뒤로 미룬다.

## 주의
- `@Cacheable`과 `@CachePut`을 한 메서드에 함께 붙이지 않는다. 하나는 실행을 건너뛰고 하나는 늘 실행해 동작이 엇갈린다.
- 서버가 여러 대면 캐시 정합성은 캐시 구현과 설정의 몫이다. 추상화가 서버 사이의 일치를 맞춰 주지 않는다.

## summary-beginner

캐시는 자주 보는 답을 적어 둔 메모예요. 원래 답이 바뀌면 메모도 지우거나 고쳐야 하는데, 그걸 언제 어떻게 할지 정하는 것이 캐시 무효화예요. 깜빡했을 때를 대비해 메모에 유효 기간(TTL)도 붙여요.

## summary-junior

데이터를 바꾸는 메서드에 `@CacheEvict(cacheNames = "concept", key = "#id")`로 키를 지우거나 `@CachePut`으로 덮는다. 놓친 경우는 `entryTtl`로 정리하고, 트랜잭션과 함께 쓰면 `transactionAware()`로 캐시 쓰기를 커밋 뒤로 미룬다.

## summary-senior

캐시 정합성은 "무엇이 원본을 바꾸는지 모두 아는가"와 "동시성·트랜잭션 순서에서 낡은 값이 얼마나 오래 남아도 되는가"의 문제다. 추상화는 잠금이 없으니 허용할 낡음의 한도를 TTL로 정하고, 정확성이 필수인 값은 캐시하지 않는다.

## body-beginner

안내 데스크 직원이 자주 받는 질문의 답을 메모장에 적어 두고 써요. "3번 강의실은 어디예요?" "2층이요." 메모를 보면 바로 답할 수 있어 빨라요.

그런데 3번 강의실이 4층으로 옮겨 갔어요. 메모를 고치지 않으면 계속 "2층이요"라고 잘못 안내하겠죠. 그래서 강의실을 옮기는 사람이 메모를 지우거나(삭제) 새 층수로 고쳐 적어야(갱신) 해요. 이것이 캐시 무효화예요.

사람은 가끔 깜빡해요. 그래서 메모마다 "10분 뒤에는 버리기"(TTL)를 붙여 두면, 고치는 걸 놓쳐도 잘못된 안내가 오래가지 않아요. 또 강의실 이동이 아직 확정되지 않았는데 메모부터 고치면, 이동이 취소됐을 때 메모만 틀린 채 남아요. 그래서 확정된 뒤에 메모를 고치는 게 안전해요.

## 용어
- **캐시**: 다시 계산하지 않으려고 결과를 잠시 보관한 곳이에요.
- **무효화**: 원본이 바뀌었을 때 캐시의 낡은 값을 지우거나 고치는 일이에요.
- **TTL**: 저장한 값이 자동으로 사라지기까지의 시간이에요.
- **정합성**: 캐시 값과 원본 데이터가 서로 맞는 정도예요.
- **커밋**: DB 변경을 확정하는 것이에요.

## 언제 보게 되나
`@CacheEvict`·`@CachePut`이 붙은 수정·삭제 메서드나, 캐시 설정에서 TTL을 정하는 코드를 볼 때예요. "수정했는데 화면에 옛 값이 나와요" 같은 버그의 원인을 찾을 때도 이 카드를 떠올려요.

## body-junior

## 변경이 일어날 때의 순서 (예제 `ConceptCacheService.changeSummary`)
1. `@Transactional` 메서드가 DB에서 개념 요약을 고친다.
2. 메서드가 정상으로 끝나면 `@CacheEvict`가 `concept::<id>` 키를 지우려 한다. 예외로 끝나면 지우지 않는다.
3. `transactionAware()`를 켠 캐시 관리자는 이 삭제를 트랜잭션 커밋 뒤로 미룬다.
4. 다음 `get(id)` 호출은 캐시에 값이 없어 원본을 읽고 다시 넣는다.
5. 어떤 경로에서 무효화를 빠뜨렸더라도 `entryTtl`로 정한 시간이 지나면 값이 사라진다.

## 삭제와 덮어쓰기 고르기
- `@CacheEvict`: 키를 지워 다음 조회 때 원본을 다시 읽는다.
- `@CachePut`: 수정 메서드의 반환값을 바로 캐시에 넣는다. 반환값이 조회 메서드가 캐시하는 값과 같은 모양이어야 한다.
- 목록처럼 키를 하나로 정할 수 없는 캐시는 `allEntries = true`로 그 캐시 전체를 비운다.

## 주의
- 처음 채울 때 같은 키 계산이 겹치는 것이 문제면 `@Cacheable(sync = true)`로 한 스레드만 계산하게 할 수 있다. 다만 지원 여부는 캐시 구현마다 다르니 구현 문서를 확인한다.
- Spring Data Redis 캐시는 기본으로 `null`도 저장한다. 없음을 캐시하지 않으려면 `disableCachingNullValues()`를 쓴다.

## body-senior

## 설계 판단
- 캐시된 값은 이후 호출자에게 호출 맥락과 상관없이 그대로 돌아간다. 결과에 영향을 주는 값(사용자 등)은 메서드 인자로 넘겨 캐시 키에 들어가게 한다.
- 낡은 값을 얼마나 허용할지를 먼저 정한다. 그 한도가 TTL이 되고, 무효화는 그보다 빨리 맞추는 장치다. 낡은 값이 허용되지 않는 값(결제·잔액)은 캐시 대상에서 뺀다.
- 추상화가 잠금을 걸지 않으므로, 조회 중 계산과 동시 수정이 겹치면 지운 직후 옛 값이 다시 들어가는 일을 완전히 막지 못한다. 이 창을 TTL로 묶어 둔다.

## 다른 선택지
- 잠금 쓰기: Spring Data Redis는 기본으로 잠그지 않는 캐시 쓰기를 쓴다. 잠그는 쓰기(`lockingRedisCacheWriter`)는 키가 없을 때 넣기와 비우기가 겹치는 것을 막지만, 잠금 키를 위한 요청과 대기가 늘고 잠금은 캐시 단위로 걸린다.
- 유휴 만료(TTI): `enableTimeToIdle()`은 읽을 때마다 만료를 늦춘다. TTL을 함께 정해야 하고, 캐시를 거치지 않는 일반 조회는 만료를 늦추지 않는다.

## 실제 위험
- 무효화 경로를 하나라도 빠뜨리면(관리자 화면, 배치, 다른 서비스의 직접 수정) TTL이 다할 때까지 낡은 값이 남는다. 원본을 바꾸는 경로 목록을 캐시 이름과 함께 관리한다.
- `allEntries = true`로 큰 Redis 캐시를 비우면 기본 방식이 키 목록 조회(`KEYS`)라 느릴 수 있다. `BatchStrategies.scan(...)`으로 나눠 지우게 바꿀 수 있다.

## diagram
sequenceDiagram
participant C as 호출자
participant S as 서비스 프록시
participant D as DB
participant R as 캐시
C->>S: changeSummary(id)
S->>D: UPDATE
S->>D: COMMIT
S->>R: 커밋 뒤 키 삭제 (transactionAware)
C->>S: get(id)
S->>R: 키 조회
R-->>S: 없음
S->>D: SELECT
S->>R: 새 값 저장 (TTL 10분)

## practice
- 원본을 바꾸는 모든 메서드에 `@CacheEvict`나 `@CachePut`을 짝지어 두고, 캐시 이름별로 바꾸는 경로를 적어 둔다.
- TTL을 항상 설정해 무효화를 놓친 값이 끝없이 남지 않게 한다.
- 트랜잭션과 함께 쓰면 캐시 쓰기를 커밋 뒤로 미루는 설정(`transactionAware()`)을 켠다.
- 정확성이 필수인 값은 캐시하지 않는다.

## interview
- **Q. 데이터가 바뀌면 캐시는 지우는 게 나은가요, 덮어쓰는 게 나은가요?**
  - 지우면 다음 조회가 원본을 다시 읽어 단순하고, 덮어쓰면 바로 새 값을 쓸 수 있지만 반환값이 캐시 값과 같은 모양이어야 한다. 수정 메서드의 반환값을 캐시 값으로 쓸 수 있는지로 고른다.
- **Q. 무효화를 하는데 TTL은 왜 또 필요한가요?**
  - 무효화 경로를 빠뜨리거나 동시 요청으로 낡은 값이 다시 들어갈 수 있어, 그 낡음이 남는 시간의 상한을 두기 위해서다.
- **Q. 트랜잭션 안에서 캐시를 지우면 어떤 문제가 있나요?**
  - 커밋 전에 지우면 그 사이 다른 요청이 커밋 전 옛 값을 읽어 다시 캐시에 넣을 수 있다. 캐시 쓰기를 커밋 뒤로 미룬다.

## example

```java
import java.time.Duration;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Configuration
@EnableCaching
class CacheConfig {
    @Bean
    RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10)) // 무효화를 놓쳐도 10분 뒤 사라진다
                .disableCachingNullValues();      // 없음(null)은 저장하지 않는다
        return RedisCacheManager.builder(factory)
                .cacheDefaults(defaults)
                .transactionAware()               // 캐시 쓰기를 커밋 뒤로 미룬다
                .build();
    }
}

record ConceptView(Long id, String name, String summary) {}

interface ConceptStore { // DB 접근 (매퍼나 리포지토리)
    ConceptView load(Long id);
    ConceptView updateSummary(Long id, String summary);
    void rename(Long id, String name);
}

@Service
class ConceptCacheService {
    private final ConceptStore store;
    ConceptCacheService(ConceptStore store) { this.store = store; }

    @Cacheable(cacheNames = "concept", key = "#id") // 없으면 읽어서 넣는다
    public ConceptView get(Long id) { return store.load(id); }

    @Transactional // 바꾼 결과로 바로 덮는다 (반환값이 get과 같은 모양)
    @CachePut(cacheNames = "concept", key = "#id")
    public ConceptView changeSummary(Long id, String summary) {
        return store.updateSummary(id, summary);
    }

    @Transactional // 지우고 다음 조회가 원본을 다시 읽게 한다. 예외로 끝나면 지우지 않는다
    @CacheEvict(cacheNames = "concept", key = "#id")
    public void rename(Long id, String name) { store.rename(id, name); }
}
```
