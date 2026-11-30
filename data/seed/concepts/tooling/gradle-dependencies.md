---
name: Gradle 의존성 구성 (implementation·testImplementation)
category: tooling
difficulty: JUNIOR
reference: https://docs.gradle.org/current/userguide/declaring_dependencies.html
---

## summary

Gradle은 `dependencies` 블록에 "구성 이름 + 의존성 표기"를 한 줄씩 적어 라이브러리를 선언한다. `implementation`·`runtimeOnly`·`testImplementation` 같은 구성 이름이 그 라이브러리를 어디에서(컴파일·실행·테스트) 쓸지 정한다.

## body

## 핵심
- 외부 라이브러리는 `그룹:이름:버전` 형식으로 적는다. 예: `com.google.guava:guava:23.0`.
- 구성(configuration)은 의존성의 사용 범위다. 컴파일 때, 실행 때, 테스트 때처럼 쓰임새를 나눈다.
- 내가 선언한 라이브러리가 다시 필요로 하는 라이브러리(전이 의존성)도 Gradle이 자동으로 함께 가져온다.
- 멀티 프로젝트에서는 `project(":모듈")`로 다른 모듈을 의존성으로 건다.

## 주의
- 테스트에서만 쓰는 라이브러리(JUnit·Testcontainers 등)를 `implementation`에 넣으면 운영 코드 쪽에도 딸려 간다. 테스트용은 `testImplementation`에 둔다.
- `files(...)`로 jar 파일을 직접 거는 방식은 전이 의존성 같은 메타데이터가 없다. 가능하면 저장소의 모듈 의존성이나 프로젝트 의존성을 쓴다.
- 버전 충돌이 의심되면 추측하지 말고 `./gradlew dependencies`로 실제 트리를 본다.

## summary-beginner

Gradle 의존성 구성은 "이 라이브러리는 앱을 만들 때 쓰고, 저 라이브러리는 테스트할 때만 써"라고 꼬리표를 붙이는 방법이에요. 꼬리표에 따라 Gradle이 필요한 곳에만 라이브러리를 넣어 줘요.

## summary-junior

`dependencies { implementation '그룹:이름:버전' }`처럼 구성 이름과 좌표를 적는다. `implementation`은 본 코드, `runtimeOnly`는 실행 때만, `testImplementation`은 테스트 코드용이며 `./gradlew dependencies`로 구성별 트리를 확인한다.

## summary-senior

구성으로 의존성의 쓰임새를 나눠 각 클래스패스에 필요한 것만 싣는다. 클래스패스가 가벼워지고 경계가 분명해지는 대신, 어느 구성에 무엇이 들어가는지를 개발자가 정확히 알아야 한다.

## body-beginner

Gradle 의존성은 이삿짐 상자에 붙이는 꼬리표와 비슷해요. "거실용", "창고용"처럼 꼬리표를 붙이면 짐이 맞는 방으로 가듯, `implementation`은 앱 본체에, `testImplementation`은 테스트에만 라이브러리를 넣어 줘요. 스프링 부트 프로젝트의 `build.gradle`을 열면 `dependencies { ... }` 안에 이런 줄이 여러 개 있어요. 라이브러리 이름은 `그룹:이름:버전`처럼 콜론으로 이어 적어요. 내가 적은 라이브러리가 다른 라이브러리를 필요로 하면 그것도 Gradle이 알아서 가져와요. AI가 "이 의존성을 추가하세요"라고 할 때 어느 꼬리표로 넣는지 보는 습관을 들이면 좋아요.

## 용어
- 의존성: 내 프로젝트가 가져다 쓰는 라이브러리예요.
- 구성(configuration): `implementation`처럼 라이브러리를 어디에 쓸지 정하는 꼬리표예요.
- 전이 의존성: 내가 쓰는 라이브러리가 다시 쓰는 라이브러리예요.

## body-junior

## 선언 형식
- 한 줄 = 구성 이름 + 의존성 표기. Groovy DSL(`build.gradle`)과 Kotlin DSL(`build.gradle.kts`) 모두 같은 구조다.
- 의존성 종류는 셋이다. 저장소에 있는 모듈 의존성(`그룹:이름:버전`), 같은 빌드 안의 프로젝트 의존성(`project(":utils")`), 로컬 파일 의존성(`files(...)`·`fileTree(...)`).
- 어느 저장소에서 찾을지는 빌드 파일에 따로 적는다.

## 구성 고르기
- `implementation`: 본 코드가 직접 쓰는 라이브러리.
- `runtimeOnly`: 컴파일에는 필요 없고 실행할 때만 필요한 것. 예: JDBC 드라이버.
- `compileOnly`: 컴파일할 때만 필요한 것.
- `testImplementation`: 테스트 코드에서만 쓰는 것.

## 확인 순서
1. `./gradlew dependencies`(멀티 프로젝트면 `./gradlew app:dependencies`)를 실행한다.
2. 구성마다 트리가 나온다. 실행 클래스패스에는 `implementation`과 `runtimeOnly`에 적은 것과 그 전이 의존성이 함께 보인다.
3. 같은 라이브러리의 버전이 여러 곳에서 다르게 요구되면 이 트리에서 원인을 찾는다.

## 주의
- 드라이버를 `implementation`에 넣어도 동작은 하지만, 본 코드가 드라이버 클래스에 직접 의존하게 될 여지가 생긴다. 쓰임새에 맞는 구성을 고른다.

## body-senior

## 설계 의도
Gradle은 의존성을 생산자와 소비자 관계로 본다. 라이브러리나 모듈은 산출물을 만드는 쪽이고, 내 프로젝트의 구성은 그 산출물을 소비하는 쪽이다. 구성을 쓰임새별로 나누면 컴파일·실행·테스트 클래스패스마다 필요한 것만 담을 수 있다. 대가는 선언 위치를 잘못 고르면 테스트 라이브러리가 운영 클래스패스로 새거나, 실행에 필요한 것이 빠지는 실수가 생긴다는 점이다.

## 다른 선택지
- 같은 빌드 안의 코드는 jar를 복사해 `files(...)`로 걸기보다 프로젝트 의존성으로 건다. 파일 의존성에는 메타데이터가 없어 전이 의존성이 따라오지 않는다.
- 사내 jar라도 바이너리 저장소에 올려 모듈 의존성으로 쓰는 편이 관리가 쉽다.

## 위험
- 전이 의존성은 자동으로 들어오므로, 내가 적지 않은 라이브러리가 클래스패스에 있을 수 있다. 그 라이브러리를 코드에서 직접 쓰기 시작하면 상위 라이브러리 버전이 바뀔 때 함께 깨진다.
- 버전 충돌은 빌드 파일만 봐서는 드러나지 않는다. `dependencies` 작업의 트리로 확인한다.

## example

```gradle
// build.gradle (Groovy DSL, Spring Boot 백엔드)
plugins {
    id 'java'
    id 'org.springframework.boot' version '3.4.0'
    id 'io.spring.dependency-management' version '1.1.6'
}

repositories {
    mavenCentral()
}

dependencies {
    // 본 코드가 직접 쓰는 라이브러리
    implementation 'org.springframework.boot:spring-boot-starter-web'
    implementation 'org.mybatis.spring.boot:mybatis-spring-boot-starter:3.0.4'
    implementation 'org.flywaydb:flyway-core'

    // 실행할 때만 필요한 것: JDBC 드라이버
    runtimeOnly 'com.mysql:mysql-connector-j'

    // 테스트 코드에서만 쓰는 것
    testImplementation 'org.springframework.boot:spring-boot-starter-test'
    testImplementation 'org.testcontainers:mysql'

    // 같은 빌드 안의 다른 모듈 (멀티 프로젝트일 때)
    // implementation project(':common')
}

// 구성별 의존성 트리 보기:  ./gradlew dependencies --configuration runtimeClasspath
```
