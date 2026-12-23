---
name: 테스트 커버리지와 완료 기준 (JaCoCo)
category: tooling
difficulty: JUNIOR
reference: https://docs.gradle.org/current/userguide/jacoco_plugin.html
ncs: 2001040309_21v5, 2001040319_21v5
prereq: JUnit 테스트 기본 (@Test·@BeforeEach·단언)
---

## summary

JaCoCo는 테스트가 실행한 코드의 비율(커버리지)을 잰다. Gradle `jacoco` 플러그인의 `jacocoTestReport`로 보고서를 만들고 `jacocoTestCoverageVerification`으로 하한을 걸어, "테스트를 충분히 했는가"를 판단하는 완료 기준 하나로 쓴다.

## body

## 핵심
- `plugins { id 'jacoco' }`를 적용하면 자바 플러그인과 함께 `jacocoTestReport`(보고서)와 `jacocoTestCoverageVerification`(규칙 검사) 태스크가 생긴다.
- 보고서는 `reports` 블록에서 형식을 고른다. HTML은 사람이 줄별로 읽고, XML은 CI나 요약 스크립트가 읽는다.
- 보고서 태스크는 `test`에 자동으로 묶이지 않는다. `test`에 `finalizedBy`, 보고서 쪽에 `dependsOn`을 걸어 순서를 정한다.
- 검사 태스크는 `violationRules` 안의 `rule`·`limit`으로 규칙을 정한다. `counter`(`LINE`·`BRANCH` 등), `value`(`COVEREDRATIO` 등), `minimum`을 적고, 규칙을 하나라도 어기면 빌드가 실패한다.
- 검사 태스크는 `check`에 기본으로 연결되지 않는다. CI에서 직접 부르거나 `check`에 `dependsOn`으로 이어 준다.

## 주의
- 커버리지는 "실행됐다"만 알려 줄 뿐 "맞게 동작한다"를 보장하지 않는다. 단언 없는 테스트도 커버리지를 올린다.
- 설정 클래스·DTO·자동 생성 코드는 측정에서 빼기를 권한다. 빼지 않으면 의미 없는 테스트로 숫자를 채우게 된다.

## summary-beginner

커버리지는 시험 범위 중 실제로 공부한 쪽수의 비율 같아요. JaCoCo가 테스트가 지나간 코드 줄을 색칠해 보여 주고, 정한 비율보다 낮으면 빌드를 실패시켜 알려 줘요.

## summary-junior

`jacocoTestReport`는 `test` 뒤에 `finalizedBy`로 붙여 HTML·XML 보고서를 만들고, `jacocoTestCoverageVerification`은 `LINE`·`BRANCH` 카운터의 `COVEREDRATIO` 하한을 검사한다. 검사는 `check`에 자동 연결되지 않으므로 CI에서 직접 부르거나 연결한다. 설정·DTO 클래스는 측정에서 뺀다.

## summary-senior

커버리지 하한은 "테스트가 빠진 코드가 늘지 않게 막는" 회귀 방지선이지 품질 증명이 아니다. 하한을 실측보다 조금 낮게 잡고, 줄과 분기를 함께 보며, 숫자가 목표가 되어 단언 없는 테스트가 늘지 않는지 리뷰로 함께 본다.

## body-beginner

시험 범위가 100쪽인데 80쪽만 공부했다면 "공부 범위 80%"라고 말할 수 있어요. 테스트 커버리지도 비슷해요. 내 코드 중 테스트를 돌릴 때 한 번이라도 실행된 줄이 몇 퍼센트인지 세는 거예요. JaCoCo는 이걸 재 주는 도구이고, Gradle에 플러그인 한 줄을 넣으면 쓸 수 있어요.

보고서를 열면 실행된 줄은 초록색, 실행되지 않은 줄은 빨간색으로 칠해져 있어요. 빨간 줄은 "아직 아무 테스트도 이 코드를 지나가지 않았다"는 뜻이니 테스트를 더 써야 할 곳이에요.

하지만 공부한 쪽수가 많다고 시험을 잘 보는 건 아니죠. 테스트가 코드를 지나가기만 하고 결과를 확인하지 않으면 커버리지는 높아도 버그를 못 잡아요.

## 용어
- 커버리지: 테스트가 실행한 코드의 비율이에요.
- JaCoCo: 자바 코드의 커버리지를 재는 도구예요.
- 줄 커버리지: 실행된 코드 줄의 비율이에요.
- 분기 커버리지: `if`의 참·거짓처럼 갈림길마다 양쪽이 모두 실행됐는지의 비율이에요.
- 완료 기준: "이 정도면 테스트를 마쳐도 된다"고 정해 둔 조건이에요.

## 언제 보게 되나요
- 빌드 결과 폴더의 `reports/jacoco` 아래 HTML 보고서를 열 때 봐요.
- 커버리지가 하한보다 낮아 CI가 빨간불이 되면 "규칙 위반" 메시지를 보게 돼요.

숫자를 올리는 것보다 빨간 줄 중에 중요한 코드가 있는지 먼저 보는 습관이 좋아요.

## body-junior

## 핵심
- `jacocoTestReport`는 `test` 태스크가 남긴 실행 데이터를 읽어 보고서를 만든다. 테스트를 먼저 돌려야 하므로 `dependsOn 'test'`를 걸고, 테스트가 끝날 때마다 보고서가 생기게 `test`에 `finalizedBy 'jacocoTestReport'`를 건다.
- `reports { xml.required = true; html.required = true }`처럼 형식을 켜고 끈다. CI 요약 도구가 읽을 XML과 사람이 볼 HTML을 함께 켜는 경우가 많다.
- `violationRules { rule { limit { ... } } }`에서 `limit`은 여러 개 둘 수 있다. 줄(`LINE`)과 분기(`BRANCH`)에 하한을 따로 걸면 `if` 한쪽만 시험한 코드도 드러난다.
- 측정 대상은 `classDirectories.setFrom(...)`으로 바꾼다. 메인 클래스, `*Config` 설정 클래스, DTO 패키지를 `fileTree`의 제외 패턴으로 빼는 식이다. 보고서와 검사 태스크에 같은 제외 목록을 써야 두 숫자가 일치한다.
- 테스트 완료 판단에서 커버리지는 여러 기준 중 하나다. 계획한 테스트를 모두 실행했는지, 남은 결함의 심각도는 어떤지와 함께 본다.

## 순서
1. 플러그인을 적용하고 보고서만 먼저 켠다.
2. 측정에서 뺄 클래스를 정해 제외 패턴을 넣는다.
3. 실측값을 보고 그보다 조금 낮게 하한을 정한다.
4. 검사 태스크를 CI나 `check`에 연결한다.
실측 전에 하한부터 걸면 근거 없는 숫자로 빌드가 막히거나, 너무 낮아 아무것도 막지 못한다. 제외 목록을 하한보다 먼저 정해야 숫자가 흔들리지 않는다.

## 주의
- 테스트 일부만 골라 돌린 뒤 보고서를 만들면 부분 결과가 전체 숫자처럼 보인다. 하한 검사는 전체 테스트 실행 뒤에 돌린다.
- 하한을 맞추려고 단언 없이 메서드만 호출하는 테스트를 쓰면 숫자만 오르고 결함은 못 잡는다. 리뷰에서 단언이 있는지 같이 본다.

## body-senior

## 설계 의도
- 하한 검사를 빌드 실패로 묶으면 "테스트 없는 코드가 슬그머니 늘어나는 것"을 사람의 주의력 대신 도구가 막는다. 왜이코드 백엔드도 줄 커버리지 하한을 `build.gradle`에 두고 검증 스크립트가 이를 확인한다.
- Gradle이 검사 태스크를 `check`에 자동으로 묶지 않는 데는 이유가 있다. 출력이 없어 증분 빌드가 안 되고, 모든 프로젝트가 커버리지로 빌드를 실패시키길 원하지는 않기 때문이다. 연결 여부를 팀이 정하게 한 것이다.

## 다른 선택지
- 전체(번들) 하한 하나 vs 클래스·패키지별 규칙: 전체 하한은 단순하지만 새 코드의 공백이 큰 숫자에 묻힌다. 핵심 패키지만 따로 높은 하한을 두는 방법이 있다.
- 줄 커버리지 vs 분기 커버리지: 줄은 직관적이고, 분기는 조건문 한쪽을 빠뜨린 것을 잡는다. 둘 다 보되 분기 하한은 보통 줄보다 낮게 잡는다.
- 하한 대신 PR에서 변경된 줄의 커버리지만 보는 방식도 있다. 기존 코드가 많고 커버리지가 낮은 저장소에서 고려한다.

## 위험
- 하한이 목표가 되면 의미 없는 테스트가 늘고, 테스트 유지 비용만 커진다.
- 제외 패턴을 넓게 잡으면 숫자는 오르지만 실제로 로직이 있는 클래스까지 빠질 수 있다. 제외 목록을 바꿀 때는 이유를 남기기를 권한다.

## example

```gradle
plugins {
    id 'java'
    id 'jacoco'
}

// 측정에서 뺄 클래스: 메인, 스프링 설정, DTO
def coverageExcludes = ['**/*Application*', '**/*Config.class', '**/dto/**']
def coverageClasses = files(sourceSets.main.output.classesDirs.files.collect { dir ->
    fileTree(dir: dir, excludes: coverageExcludes)
})

tasks.named('test') {
    finalizedBy 'jacocoTestReport'          // 테스트가 끝나면 늘 보고서
}

tasks.named('jacocoTestReport') {
    dependsOn 'test'                         // 보고서 전에 테스트
    classDirectories.setFrom(coverageClasses)
    reports {
        xml.required = true                  // CI·요약 스크립트용
        html.required = true                 // 사람이 보는 줄별 색칠
        csv.required = false
    }
}

tasks.named('jacocoTestCoverageVerification') {
    dependsOn 'test'
    classDirectories.setFrom(coverageClasses) // 보고서와 같은 대상
    violationRules {
        rule {
            limit {
                counter = 'LINE'
                value = 'COVEREDRATIO'
                minimum = 0.80
            }
            limit {
                counter = 'BRANCH'
                value = 'COVEREDRATIO'
                minimum = 0.70
            }
        }
    }
}

tasks.named('check') {
    dependsOn 'jacocoTestCoverageVerification' // 기본으로는 연결되지 않는다
}
```
