---
name: 모듈러 모놀리스 (Spring Modulith 애플리케이션 모듈)
category: spring
difficulty: SENIOR
reference: https://docs.spring.io/spring-modulith/reference/fundamentals.html
ncs: 2001020105_15v3, 2001020112_19v5, 2001020106_19v4, 2001020107_19v4
prereq: 계층형 구조 (Controller·Service·Mapper)
---

## summary

모듈러 모놀리스는 한 번에 배포하는 애플리케이션 하나를 업무 단위 모듈로 나누고, 모듈 사이에 지킬 의존 규칙을 테스트로 검사하는 구조다. Spring Modulith는 메인 패키지 바로 아래 패키지를 모듈로 보고, `ApplicationModules`로 그 경계가 지켜지는지 검증한다.

## body

## 핵심
- 애플리케이션 모듈은 세 부분으로 본다. 다른 모듈에 내놓는 API(공개 빈, 발행하는 이벤트), 밖에서 건드리면 안 되는 내부 구현, 그리고 다른 모듈에 기대는 부분(주입받는 빈, 구독하는 이벤트, 설정 속성)이다.
- 기본 규칙에서는 `@SpringBootApplication` 클래스가 있는 패키지가 메인 패키지이고, 그 바로 아래 패키지 하나하나가 모듈이다. 메인 패키지가 `com.vibenote`이면 `auth`, `analysis`, `concept`, `quiz`가 각각 모듈이 된다.
- 하위 패키지가 있는 모듈은 기본 패키지(예: `com.vibenote.quiz`)가 API이고, 그 아래 하위 패키지(예: `quiz.domain`)는 내부다. 하위 패키지 타입이 같은 모듈 안에서 쓰이려고 `public`이어도, 다른 모듈이 참조하면 검증에서 걸린다.
- 테스트에서 `ApplicationModules.of(VibeNoteApplication.class).verify()`를 부르면 모듈 사이 순환, 내부 패키지 참조, 허용하지 않은 모듈 의존을 찾아 실패시킨다.

## 주의
- 자바 컴파일러는 "하위 패키지는 내부"라는 규칙을 모른다. 검증 테스트가 빌드·CI에서 돌아야 규칙이 실제로 지켜진다.
- 하위 패키지를 다른 모듈에 열어야 하면 그 패키지의 `package-info.java`에 `@NamedInterface`를 달아 이름 있는 인터페이스로 내놓는다. `public`만 붙인다고 열리지 않는다.

## summary-beginner

큰 앱 하나를 여러 부서로 나눈 회사 건물 같아요. 건물(배포)은 하나지만 퀴즈·개념 카드·회원 같은 기능마다 부서를 나누고, 다른 부서 일은 정해진 창구로만 부탁해요. 규칙을 어겼는지는 테스트가 대신 확인해 줘요.

## summary-junior

메인 패키지 바로 아래 패키지가 모듈이고, 모듈의 기본 패키지가 API, 그 하위 패키지는 내부다. 다른 모듈은 API 타입만 쓰고, 지켜졌는지는 `ApplicationModules.of(...).verify()` 테스트로 확인한다. "다른 도메인의 Mapper 대신 그 도메인의 Service를 부른다"는 규칙과 같은 생각이다.

## summary-senior

모듈러 모놀리스는 배포·DB·트랜잭션은 하나로 두고 코드 경계만 업무 기준으로 나눠, 아키텍처 규칙을 문서가 아닌 실행되는 테스트로 만든다. 분산 비용 없이 경계를 얻지만, 모듈을 잘못 자르면 순환 의존과 우회 참조가 늘어난다.

## body-beginner

큰 회사 건물 한 채를 떠올려 보세요. 건물은 하나지만 안에는 인사팀, 회계팀, 개발팀이 따로 있어요. 회계팀 서류가 필요하면 회계팀 서랍을 몰래 여는 대신 회계팀 창구에 부탁하죠. 그래야 회계팀이 서랍 정리 방식을 바꿔도 다른 팀이 곤란해지지 않아요.

모듈러 모놀리스도 같아요. 앱은 한 덩어리로 배포하지만, 안에서는 회원·분석·개념 카드·퀴즈처럼 기능마다 구역(모듈)을 나눠요. 다른 구역의 기능이 필요하면 그 구역이 공개한 창구(API)만 써요. Spring Modulith는 건물 출입 기록을 살피는 경비원처럼, 누가 창구를 건너뛰고 서랍을 열었는지 테스트로 찾아 줘요.

## 용어
- 모놀리스: 기능 전체를 한 덩어리로 만들어 한 번에 배포하는 앱이에요.
- 배포: 만든 앱을 서버에 올려 실제로 돌아가게 하는 일이에요.
- 모듈: 관련된 기능을 한데 묶은 구역이에요. 여기서는 패키지(폴더) 하나가 모듈 하나예요.
- 패키지: 자바 클래스를 담는 폴더 같은 이름 공간이에요. 예: `com.vibenote.quiz`
- API(공개 창구): 다른 모듈이 써도 된다고 내놓은 클래스예요.
- 내부 구현: 그 모듈 안에서만 쓰기로 한 클래스예요.
- 의존: 한 모듈이 다른 모듈의 기능을 가져다 쓰는 관계예요.
- 순환: A가 B를 쓰고 B가 다시 A를 쓰는 꼬인 관계예요.

## 언제 보게 되나요
- 테스트 폴더에서 `ModularityTests`처럼 `ApplicationModules`를 쓰는 테스트를 볼 때예요.
- 백엔드 코드가 `com.vibenote.auth`, `com.vibenote.quiz`처럼 기능 이름 폴더로 나뉜 것을 볼 때예요. 왜이코드는 Spring Modulith를 쓰지 않지만, 기능별로 나누고 다른 기능은 그 기능의 서비스로만 부른다는 생각은 같아요.

처음에는 "다른 구역 일은 창구로 부탁한다" 하나만 기억해도 충분해요.

## body-junior

## 핵심
- 패키지를 나누는 방법은 크게 둘이다. 계층별로 `controller/`, `service/`, `mapper/` 폴더를 두는 방법과, 기능별로 `auth/`, `quiz/` 폴더를 두고 그 안에 Controller → Service → Mapper를 두는 방법이다. Spring Modulith의 기본 규칙은 두 번째 방법과 맞는다. 기능 패키지가 그대로 모듈이 되기 때문이다.
- 하위 패키지가 없는 모듈은 단순 모듈이다. 패키지 안의 `public` 타입 전체가 API이고, 접근 제어자를 생략한 package-private 타입은 다른 패키지에서 보이지 않는다.
- 하위 패키지가 있는 모듈은 기본 패키지만 API다. 그래서 다른 모듈이 `quiz.dto`나 `quiz.domain` 안의 타입을 직접 쓰면 위반이 된다. 열어야 할 하위 패키지는 `@NamedInterface("이름")`으로 내놓는다.
- 모듈의 `package-info.java`에 `@ApplicationModule(allowedDependencies = "concept")`를 달면 그 모듈이 기댈 수 있는 모듈을 `concept`으로 좁힌다. 목록 밖 모듈을 참조하면 검증이 거부한다. 이름 있는 인터페이스까지 고르려면 `"concept :: spi"`처럼 `::`로 적는다.
- 위반을 바로 예외로 던지지 않고 걸러 보고 싶으면 `detectViolations()`로 모은 뒤 `throwIfPresent()`를 부른다.

## 순서
1. 테스트에서 `modules.forEach(System.out::println)`로 감지된 모듈 이름·기본 패키지·빈 목록을 출력한다. 내가 생각한 경계와 도구가 감지한 경계가 같아야 이후 위반 메시지를 제대로 읽을 수 있다.
2. `verify()` 테스트를 추가하고 실패 목록을 본다.
3. 위반을 고친다. 다른 모듈의 내부 타입을 직접 쓰는 곳은 그 모듈 API(보통 Service)를 거치게 바꾼다.
4. 꼭 필요한 모듈에만 `allowedDependencies`를 달아 의존을 좁힌다.
감지 결과를 확인하지 않고 규칙부터 좁히면, 의도한 위반과 감지 오류를 구분하지 못한 채 테스트만 계속 실패한다.

## 주의
- 판단 기준은 클래스가 어느 패키지에 있느냐다. Controller·Service·Mapper를 모두 도메인 기본 패키지에 두는 배치라면 Mapper도 API로 열리므로, "다른 도메인의 Mapper를 부르지 않는다" 같은 계층 규칙은 이 검증만으로 잡히지 않는다. 그런 규칙은 Mapper를 하위 패키지로 옮기거나 리뷰·별도 규칙으로 지켜야 한다.
- 반대로 `dto`·`domain` 같은 하위 패키지는 내부가 되므로, 다른 도메인 응답에 그 DTO를 그대로 쓰던 코드가 있다면 위반으로 드러난다.

## body-senior

## 설계 의도
- 아키텍처를 문서와 리뷰가 아니라 빌드마다 도는 테스트로 지킨다. 설계에서 정한 경계가 구현 단계에서 실제로 지켜지는지를 매번 확인하므로, 아키텍처를 코드로 옮기는 단계의 검증 수단이 된다.
- 배포 단위, 데이터베이스, 트랜잭션은 하나로 둔다. 네트워크 호출·분산 트랜잭션·서비스별 운영 같은 비용 없이, 코드 경계만 업무 기준으로 얻는 선택이다.
- 열린 모듈(`@ApplicationModule(type = Type.OPEN)`)은 내부 접근을 허용한다. 문서는 이것을 기존 코드를 점진적으로 옮기는 동안 쓰는 장치로 보고, 다 옮긴 뒤에도 필요하다면 패키지 구조가 덜 정리됐다는 신호로 본다.

## 다른 선택지
- 계층별 패키지: 기능이 적고 사람이 한두 명이면 가장 단순하다. 기능이 늘면 한 기능의 변경이 여러 폴더에 흩어지고, 계층 사이 호출을 위해 거의 모든 타입이 `public`이 되어 도메인 경계를 도구로 막을 수 없다. 기준은 "기능 하나를 고칠 때 몇 개 폴더를 여는가"다.
- 아키텍처 규칙을 직접 작성(ArchUnit 같은 도구): Spring Modulith도 검사 대상을 ArchUnit 술어로 거를 수 있고 jMolecules ArchUnit 규칙을 함께 돌릴 수 있다. "서비스는 다른 도메인 매퍼를 부르지 않는다"처럼 모듈 경계가 아니라 계층 사이 규칙이면 직접 규칙을 쓰는 편이 맞고, 모듈 사이 경계·순환이면 Modulith 기본 검증으로 충분하다.
- 마이크로서비스: 모듈마다 배포 주기나 확장 요구가 다르고 팀이 여럿일 때 고려한다. 경계가 아직 흔들린다면 모놀리스 안에서 먼저 모듈 경계를 검증해 두는 편이 나중에 떼어 내기도 쉽다.

## 위험
- 순환 의존: 검증은 모듈 의존이 방향 있는 비순환 그래프이기를 요구한다. 분석이 개념 카드를 부르고 개념 카드가 다시 분석을 부르는 식이면 실패한다. 한쪽 방향을 이벤트 발행·구독으로 바꾸거나, 두 모듈이 함께 쓰는 부분을 새 모듈로 빼는 방법을 검토한다.
- 과분할: 모듈을 너무 잘게 자르면 대부분의 호출이 경계를 넘고 `allowedDependencies`·`@NamedInterface` 선언이 늘어난다. 함께 바뀌는 코드는 한 모듈에 두는 편이 좋다.
- 공용 패키지: `common` 같은 패키지도 메인 패키지 바로 아래에 있으면 모듈로 감지되고, 모든 모듈이 기대는 모듈이 된다. 업무 로직이 그리로 모이면 경계가 사실상 사라지므로 작게 유지한다.

## example

```text
com.vibenote                     ← 메인 패키지 (VibeNoteApplication)
├─ concept                       ← 모듈: 기본 패키지가 API
│   ├─ ConceptService            (다른 모듈이 불러도 됨)
│   └─ domain/                   ← 내부: 다른 모듈이 참조하면 위반
├─ quiz                          ← 모듈
│   ├─ QuizService → ConceptService   ✔ 다른 모듈의 API 사용
│   └─ dto/                      ← 내부
└─ analysis                      ← 모듈
    └─ AnalysisService → concept.domain.Concept   ✘ 내부 참조
```

```java
// src/test/java/com/vibenote/ModularityTests.java
// ApplicationModules는 spring-modulith-core 모듈에 있다 (테스트 의존성으로 추가)
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

    // 메인 클래스(@SpringBootApplication)부터 모듈 구조를 읽는다
    ApplicationModules modules = ApplicationModules.of(VibeNoteApplication.class);

    @Test
    void 모듈_경계를_지킨다() {
        // 순환, 내부 패키지 참조, 허용하지 않은 의존이 있으면 실패
        modules.verify();
    }

    @Test
    void 감지된_모듈을_출력한다() {
        modules.forEach(System.out::println);
    }
}
```
