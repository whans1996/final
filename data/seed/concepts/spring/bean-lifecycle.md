---
name: 빈 생명주기 콜백 (@PostConstruct·@PreDestroy)
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/core/beans/factory-nature.html
prereq: IoC 컨테이너와 빈, 의존성 주입 (DI)
---

## summary

빈이 의존성을 모두 받은 뒤 한 번 할 준비 작업은 `@PostConstruct`, 컨테이너가 닫힐 때 할 정리 작업은 `@PreDestroy` 메서드에 둔다. 스프링 인터페이스에 묶이지 않는 방식이라 권장된다.

## body

## 핵심
- 초기화 콜백 방식은 `@PostConstruct`, `InitializingBean.afterPropertiesSet()`, `@Bean(initMethod = "...")` 세 가지다.
- 소멸 콜백 방식은 `@PreDestroy`, `DisposableBean.destroy()`, `@Bean(destroyMethod = "...")` 세 가지다.
- 여러 방식을 함께 쓰면 초기화는 `@PostConstruct` → `afterPropertiesSet()` → 지정한 init 메서드, 소멸은 `@PreDestroy` → `destroy()` → 지정한 destroy 메서드 순으로 불린다.
- 문서는 `InitializingBean`·`DisposableBean` 대신 `@PostConstruct`·`@PreDestroy`나 일반 메서드 지정을 권한다. 코드가 스프링에 불필요하게 묶이기 때문이다.

## 주의
- `@PostConstruct`를 포함한 초기화 메서드는 컨테이너의 싱글턴 생성 잠금 안에서 실행된다. 설정 검사나 자료 구조 준비만 하고, 다른 빈을 불러 일을 시키는 작업은 넣지 않는다. 초기화 교착 상태 위험이 있다.
- 무거운 준비 작업(예: 비동기 DB 준비)은 `SmartInitializingSingleton.afterSingletonsInstantiated()`나 `@EventListener(ContextRefreshedEvent.class)`로 옮긴다.
- 초기화 콜백은 AOP 인터셉터가 적용되기 전의 원래 빈에서 불린다.

## summary-beginner

빈 생명주기 콜백은 가게 문을 열 때 하는 개점 준비와 문을 닫을 때 하는 마감 정리를 정해 두는 체크리스트 같아요. 스프링이 알맞은 때에 그 메서드를 불러 줘요.

## summary-junior

`@PostConstruct` 메서드는 빈이 의존성을 받은 뒤 초기화 단계에서, `@PreDestroy` 메서드는 컨테이너가 빈을 없앨 때 불린다. `InitializingBean`·`@Bean(initMethod)`와 함께 쓰면 애너테이션이 먼저 불린다.

## summary-senior

JSR-250 애너테이션을 권장하는 까닭은 빈이 스프링 인터페이스에 묶이지 않기 때문이다. 다만 초기화 콜백은 싱글턴 생성 잠금 안에서 돌므로, 외부 빈을 부르는 작업은 모든 싱글턴이 준비된 뒤의 콜백으로 미뤄야 한다.

## body-beginner

빵집을 떠올려 보세요. 아침에 문을 열기 전에 오븐을 켜고 진열대를 정리하고, 밤에 문을 닫을 때 오븐을 끄고 남은 빵을 정리하죠. 스프링 빈에도 이런 "개점 준비"와 "마감 정리" 시간이 있어요.

`@PostConstruct`를 붙인 메서드는 빈이 필요한 부품을 다 받은 다음 한 번 불려요. 설정 값이 올바른지 확인하는 일에 알맞아요. `@PreDestroy`를 붙인 메서드는 앱이 꺼질 때 불려서, 열어 둔 자원을 정리하는 데 써요.

## 용어
- 빈(bean): 스프링이 만들어 관리하는 객체예요.
- 생명주기: 빈이 만들어지고, 준비되고, 쓰이다가, 없어지는 전체 과정이에요.
- 콜백(callback): 정해진 때가 되면 스프링이 대신 불러 주는 메서드예요.
- 컨테이너: 빈을 만들고 관리하는 스프링의 본체예요.
- JSR-250: `@PostConstruct`·`@PreDestroy`를 정한 자바 표준 규격 이름이에요.

## 언제 보게 되나요
캐시를 미리 채우거나 설정 값을 검사하는 코드에 `@PostConstruct`가 붙어 있는 것을 볼 수 있어요. 그 메서드 안에서 무엇을 하는지 살펴보면 앱이 켜질 때 어떤 일이 일어나는지 알 수 있어요.

## body-junior

## 핵심
- 자바 설정에서는 `@Bean(initMethod = "init", destroyMethod = "close")`처럼 일반 메서드를 콜백으로 지정할 수 있다.
- 같은 메서드 이름을 여러 방식으로 지정하면 그 메서드는 한 번만 불린다.
- 자바 설정의 `@Bean`은 공개 `close`·`shutdown` 메서드를 소멸 메서드로 추론하는 것이 기본 동작이다. `AutoCloseable`·`Closeable` 구현체가 여기에 맞는다.

## 순서
1. 생성자가 불리고 의존성이 주입된다.
2. 초기화: `@PostConstruct` → `afterPropertiesSet()` → 지정한 init 메서드.
3. `@PostConstruct`가 끝나야 빈이 완전히 초기화되어 다른 곳에 공개될 준비가 된 것으로 본다.
4. 모든 일반 싱글턴 초기화가 끝난 뒤 `afterSingletonsInstantiated()`나 `ContextRefreshedEvent` 리스너가 불린다.
5. 컨테이너가 닫히면 `@PreDestroy` → `destroy()` → 지정한 destroy 메서드.

컨테이너는 의존성을 모두 넣은 직후에 초기화 콜백을 부른다고 보장한다. 그래서 생성자 대신 초기화 메서드에서 주입된 값을 검사하는 편이 안전하다.

## 주의
- 초기화 메서드는 싱글턴 생성 잠금 안에서 돌므로 외부 빈에 일을 시키지 말고, 4단계 콜백으로 옮긴다.
- 초기화 콜백 시점에는 AOP 프록시가 아직 적용되지 않았다. `@Transactional` 같은 동작을 기대하는 작업은 초기화 메서드에 두지 않는다.

## body-senior

## 설계 의도
콜백 방식을 세 가지로 둔 것은 결합도를 고르게 하려는 것이다. 문서는 스프링 인터페이스(`InitializingBean`·`DisposableBean`) 대신 JSR-250 애너테이션이나 일반 메서드 지정을 권한다. 앞의 것은 빈 코드를 스프링에 불필요하게 묶는다.

## 다른 선택지
- 클래스를 고칠 수 없거나 외부 라이브러리 객체라면 `@Bean(initMethod, destroyMethod)`로 지정한다.
- 모든 싱글턴이 준비된 뒤 할 무거운 작업은 `SmartInitializingSingleton`이나 `ApplicationListener<ContextRefreshedEvent>`(또는 `@EventListener(ContextRefreshedEvent.class)`)로 둔다. 이 콜백들은 싱글턴 생성 잠금 밖에서 불린다.
- 시작·정지 자체를 다뤄야 하면 `Lifecycle`·`SmartLifecycle`을 쓴다. `SmartLifecycle`은 단계(phase) 값이 낮을수록 먼저 시작하고 나중에 멈춘다.

## 위험
- `@PostConstruct`에서 다른 빈을 불러 일을 시키면 초기화 교착 상태 위험이 있다.
- 정지 알림이 소멸 전에 온다는 보장은 없다. 실행 중인 컨텍스트를 새로 고치거나(hot refresh) 새로 고침 시도가 멈췄을 때는 소멸 메서드만 불리므로, 꼭 해야 할 정리는 소멸 콜백에 둔다.

## example

```java
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// 호출 순서를 보이려고 세 방식을 한 클래스에 모았다 (실제로는 애너테이션 하나씩이면 충분하다)
class UploadStorage implements InitializingBean, DisposableBean, SmartInitializingSingleton {
    private final String dir;

    UploadStorage(String dir) { this.dir = dir; } // 생성자: 값만 받는다

    @PostConstruct
    void validate() {                       // 1. 설정 검사만 (싱글턴 생성 잠금 안)
        if (dir.isBlank()) throw new IllegalStateException("업로드 폴더가 비어 있음");
        System.out.println("1 @PostConstruct");
    }

    @Override public void afterPropertiesSet() { System.out.println("2 afterPropertiesSet"); }

    void init() { System.out.println("3 initMethod"); }

    @Override public void afterSingletonsInstantiated() {
        System.out.println("4 모든 싱글턴 준비 뒤: 무거운 준비 작업은 여기서");
    }

    @PreDestroy void flush() { System.out.println("5 @PreDestroy"); }

    @Override public void destroy() { System.out.println("6 DisposableBean.destroy"); }

    void close() { System.out.println("7 destroyMethod"); }
}

@Configuration
class StorageConfig {
    @Bean(initMethod = "init", destroyMethod = "close")
    UploadStorage uploadStorage() { return new UploadStorage("./uploads"); }
}

class LifecycleDemo {
    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(StorageConfig.class)) {
            ctx.getBean(UploadStorage.class); // 시작하며 1 → 2 → 3 → 4
        } // 닫히며 5 → 6 → 7
    }
}
```
