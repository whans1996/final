---
name: @Scheduled 스케줄링
category: spring
difficulty: JUNIOR
reference: https://docs.spring.io/spring-framework/reference/integration/scheduling.html#scheduling-annotation-support-scheduled
prereq: IoC 컨테이너와 빈, 프로세스와 스레드
---

## summary

@Scheduled를 붙인 메서드는 정해진 주기나 cron 표현식에 따라 자동으로 실행된다. 만료 데이터 정리, 집계, 알림 같은 배치 작업에 쓴다.

## body

## 핵심
- 설정 클래스에 `@EnableScheduling`을 붙인다.
- `fixedRate`: 시작 시점 기준 주기. `fixedDelay`: 이전 실행이 끝난 뒤 기다리는 시간. `cron`: 달력 기준.
- 스프링 cron은 **6자리**(초 분 시 일 월 요일)다. 리눅스 crontab(5자리)과 다르다.
- `zone = "Asia/Seoul"`로 시간대를 명시한다.

## 주의
- Boot 기본 스케줄러 스레드는 1개다. 작업 하나가 오래 걸리면 다른 작업이 밀린다. `spring.task.scheduling.pool.size`로 늘린다.
- 서버를 여러 대 띄우면 **모든 서버에서 실행된다.** 한 번만 실행해야 하면 DB 락 같은 분산 락이 필요하다.
- 예외가 나도 다음 주기에 다시 실행되지만 로그를 남기지 않으면 실패를 모른다.

## summary-beginner

`@Scheduled`는 메서드에 붙이는 알람 시계예요. "5초마다", "평일 오전마다"처럼 정해 두면 스프링이 그때마다 그 메서드를 알아서 실행해 줘요.

## summary-junior

`@EnableScheduling`을 켜고 메서드에 `@Scheduled(fixedDelay = 5000)`, `fixedRate`, `cron = "*/5 * * * * MON-FRI"` 같은 트리거 정보를 달면 스케줄러가 주기적으로 호출한다.

## summary-senior

스케줄링을 `TaskScheduler` 추상화 뒤에 둬서 배포 환경과 분리했다. 애너테이션 하나로 간단해지는 대신, 같은 메서드가 여러 번 등록되면 겹쳐 실행될 수 있어 등록 경로를 스스로 관리해야 한다.

## body-beginner

아침마다 울리는 알람 시계를 떠올려 보세요. 한 번 맞춰 두면 내가 잊어도 정해진 시간에 울리죠. `@Scheduled`도 같아요. 메서드 위에 "몇 초마다" 또는 "어느 요일 몇 시에"를 적어 두면 스프링이 시간에 맞춰 그 메서드를 실행해요.

예를 들어 오래된 데이터를 매일 정리하거나, 일정 간격으로 통계를 모으는 일을 사람이 버튼을 누르지 않아도 하게 만들 수 있어요.

## 용어
- 스케줄러: 정해진 시간에 작업을 실행해 주는 관리자예요.
- fixedDelay: 앞 실행이 끝난 뒤부터 시간을 재서 다시 실행해요.
- fixedRate: 앞 실행이 시작한 시각부터 시간을 재서 다시 실행해요.
- cron 표현식: "초 분 시 일 월 요일" 여섯 칸으로 달력 시간을 적는 방법이에요.

## 언제 보게 되나요
AI가 "매일 만료된 토큰 지우기" 같은 기능을 만들 때 `@Scheduled`가 붙은 메서드와, 설정 클래스의 `@EnableScheduling`이 함께 나와요.

## body-junior

## 핵심
- `@Configuration` 클래스 하나에 `@EnableScheduling`을 붙여야 `@Scheduled`가 동작한다. XML이면 `<task:annotation-driven>`을 쓴다.
- 기본 시간 단위는 밀리초다. `timeUnit = TimeUnit.SECONDS`로 바꿀 수 있다.
- `fixedDelay`는 이전 호출이 끝난 시점부터, `fixedRate`는 연속된 호출의 시작 시점 사이를 잰다.
- `initialDelay`로 첫 실행 전 대기 시간을 준다. `initialDelay`만 주면 한 번만 실행된다.
- `cron`은 공백으로 구분한 여섯 필드이고, `zone` 속성으로 시간대를 정한다. `@hourly` 같은 매크로도 쓸 수 있다.

## 순서
1. `@EnableScheduling`이 스케줄링 지원을 켠다.
2. 컨테이너가 빈에서 `@Scheduled` 메서드와 트리거 정보를 찾는다.
3. 스케줄러가 트리거에 맞춰 메서드를 호출한다.

애너테이션 지원이 먼저 켜져야 메서드를 찾아 등록할 수 있다.

## 주의
- 스케줄 메서드는 반환형이 `void`이고 인자가 없어야 한다. 다른 객체가 필요하면 의존성 주입으로 받는다.
- `@Scheduled`를 한 메서드에 여러 개 달면 각각 따로 트리거되어 겹쳐 실행될 수 있다.

## body-senior

## 설계 의도
스프링은 `TaskExecutor`·`TaskScheduler` 인터페이스로 작업 실행과 스케줄링을 추상화했다. 그 덕분에 애플리케이션의 스케줄링 요구가 배포 환경과 분리되고, 애플리케이션이 스레드를 직접 만들면 안 되는 Jakarta EE 서버에서는 `DefaultManagedTaskScheduler`가 서버의 관리형 실행기에 위임한다.

## 다른 선택지
- `ThreadPoolTaskScheduler`: 6.1부터 스프링 생명주기 관리를 통한 일시 정지·재개와 우아한 종료를 지원한다.
- `SimpleAsyncTaskScheduler`: JDK 21 가상 스레드에 맞춘 옵션으로, 실행마다 새 스레드를 띄운다. fixed-delay 작업은 모두 스케줄러 스레드 하나에서 돌기 때문에 이 옵션에서는 fixed-rate나 cron이 권장된다.
- 트리거 추상화(`CronTrigger`·`PeriodicTrigger`)를 쓰면 트리거를 외부에서 주입해 바꿀 수 있다. 더 큰 요구라면 Quartz 통합도 있다.

## 위험
- 같은 `@Scheduled` 클래스의 인스턴스를 실행 중에 여러 개 만들면 인스턴스마다 콜백이 등록된다.
- 컨테이너에 일반 빈으로 등록한 클래스에 `@Configurable`까지 붙이면 초기화가 두 번 일어나 각 메서드가 두 번씩 호출된다.

## example

```java
@Configuration
@EnableScheduling
public class SchedulingConfig { }
```

```java
@Component
public class CleanupJob {

    // 매일 새벽 4시 (초 분 시 일 월 요일)
    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    public void deleteExpiredTokens() {
        int deleted = refreshTokenMapper.deleteExpired(LocalDateTime.now());
        log.info("만료 토큰 {}건 삭제", deleted);
    }

    @Scheduled(fixedDelay = 60_000)   // 끝나고 1분 뒤 다시
    public void retryFailedNotifications() { ... }
}
```
