---
name: 도구 호출 (Tool Calling·Function Calling)
category: tooling
difficulty: JUNIOR
reference: https://docs.spring.io/spring-ai/reference/tools/index.html
prereq: 구조화 출력 (JSON 스키마로 응답 형식 맞추기)
---

## summary

도구 호출은 LLM이 앱에 등록된 함수를 "이 인자로 불러 달라"고 요청하고, 앱이 그 함수를 실행해 결과를 다시 모델에 넘기는 방식이다. 모델은 실행을 요청만 하고, 실제 실행과 권한은 앱이 쥔다.

## body

## 핵심
- 쓰임은 크게 둘이다. DB·웹 서비스·파일에서 모델이 모르는 정보를 가져오는 조회, 메일 보내기·기록 수정처럼 시스템에서 일을 하는 동작이다.
- 앱은 요청에 도구 정의(이름, 설명, 입력 JSON 스키마)를 함께 보낸다. 모델은 어떤 도구를 어떤 인자로 부를지 답하고, 앱이 그 도구를 실행한다.
- 모델은 도구 뒤의 API에 직접 접근하지 않는다. 실행은 언제나 앱 안에서 일어난다.
- Spring AI에서는 메서드에 `@Tool`을 붙이고 `ChatClient`의 `.tools(...)`로 넘긴다. 실행 결과를 대화에 붙여 다시 보내는 반복은 `ChatClient`가 맡는다.

## 주의
- 도구 설명이 없으면 메서드 이름이 설명이 되는데, 이름만으로는 모델이 언제 이 도구를 불러야 할지 알기 어렵다.
- 도구 이름은 한 요청에 넘긴 도구 묶음 안에서 겹치면 안 된다.
- `ChatModel`을 직접 호출하면 응답에 도구 호출이 있어도 자동으로 실행되지 않는다. 반복을 직접 돌리거나 `ChatClient`를 쓴다.

## summary-beginner

AI가 "날씨 앱을 이 도시로 한 번 열어 줘"라고 부탁하면, 우리 프로그램이 대신 열어 보고 결과를 AI에게 알려 주는 방식이에요. AI는 부탁만 하고 실제로 실행하는 건 우리 프로그램이에요.

## summary-junior

`@Tool(description=...)` 메서드와 `@ToolParam`으로 도구를 정의해 `.tools(...)`로 넘긴다. 모델이 도구 호출을 돌려주면 `ToolCallingManager`가 해당 `ToolCallback`을 실행하고 결과를 대화에 붙여 다시 보낸다. 도구 호출이 없는 답이 오면 끝난다.

## summary-senior

실행 권한을 앱에 두는 구조라 도구 경계가 곧 보안 경계다. 도구 설명이 모델과의 계약이고, 부작용 있는 도구는 사람 확인을 거치게 하며, 도구가 많아지면 정의 전체를 매번 보내는 비용을 줄이는 설계가 필요하다.

## body-beginner

AI는 학습한 내용으로 글을 만들 뿐이라 오늘 날씨나 우리 회사 DB 내용을 스스로 알 수 없어요. 그래서 프로그램이 "이런 도구들이 있어"라고 목록을 알려 줘요. AI가 필요하다고 판단하면 "이 도구를 이 값으로 불러 줘"라고 답하고, 프로그램이 실제로 실행한 뒤 결과를 AI에게 다시 알려 줘요. AI는 그 결과를 보고 최종 답을 써요.

비서에게 전화번호부를 직접 주는 대신, 비서가 "김 대리 번호 찾아 주세요"라고 말하면 내가 찾아 알려 주는 것과 비슷해요. 무엇을 실행할지는 끝까지 프로그램이 정해요.

## 용어
- 도구(tool): AI가 부탁할 수 있도록 프로그램이 등록해 둔 함수예요.
- 인자: 함수를 부를 때 넘기는 값이에요. 예를 들어 도시 이름이에요.
- 도구 정의: 도구 이름, 하는 일 설명, 받을 인자의 모양을 적은 안내문이에요.

## 언제 보게 되나
`@Tool`이 붙은 메서드나 `.tools(...)`를 넘기는 `ChatClient` 코드를 보면 도구 호출을 쓰는 거예요.

## body-junior

## 순서
1. 요청에 등록된 도구 정의를 모두 담아 모델에 보낸다.
2. 모델이 도구를 부를지 정한다. 부르기로 하면 도구 이름과 인자를 담은 응답을 준다.
3. `ToolCallingManager`가 이름에 맞는 `ToolCallback`을 찾아 실행한다.
4. 실행 결과를 대화 기록에 붙여 다시 모델에 보낸다.
5. 2~4를 반복하다가 도구 호출이 없는 응답이 오면 그 답을 돌려준다.

## 왜 이 방식인가
모델은 인자를 만들 수 있지만 실행 환경과 권한은 없다. 실행을 앱에 두면 어떤 도구를 공개할지, 인자를 어떻게 검증할지를 앱이 통제한다. 결과를 다시 보내는 이유는 모델이 결과를 보고 다음 도구를 부르거나 최종 답을 쓰게 하기 위해서다.

## 설정 이름
- `@Tool`: `name`(기본은 메서드 이름), `description`, `returnDirect`(결과를 모델에 다시 넘기지 않고 바로 호출자에게 돌려줌), `requiresConfirmation`(실행 전에 사람이 허용·거부).
- `@ToolParam`: `description`, `required`. 파라미터는 기본으로 모두 필수다.
- `.tools(...)`는 그 요청에만, 빌더의 `defaultTools(...)`는 그 클라이언트의 모든 요청에 도구를 붙인다. 요청 단위 도구는 기본 도구에 더해진다.

## body-senior

## 설계 의도
모델에게는 요청 권한만, 앱에게는 실행 권한을 나눠 준 구조다. 모델이 고른 인자로 실제 코드가 돌기 때문에 도구는 공개 API처럼 다루는 편이 좋다. 인자 검증, 권한 확인, 부작용 범위를 도구 안에서 정한다.

## 다른 선택지
- 부작용이 있는 도구는 `requiresConfirmation`으로 반복을 멈추고 사람이 허용한 뒤에만 실행되게 한다.
- 실행 과정을 직접 통제해야 하면 자동 등록되는 반복을 끄고(`AdvisorParams.toolCallingAdvisorAutoRegister(false)`) `ToolCallingManager`로 직접 돈다. 다만 반복 안에서 도는 관측·어드바이저를 건너뛰게 된다.
- 도구가 많으면 기본 반복은 모든 도구 정의를 매 요청에 보낸다. 검색 도구로 필요한 도구만 점진적으로 드러내는 `ToolSearchToolCallingAdvisor`로 바꿀 수 있다.

## 위험
- 설명이 모호하면 모델이 엉뚱한 도구를 고르거나 부르지 않는다. 설명은 무엇을 하고 언제 쓰는지를 함께 적는다.
- 조회 도구가 돌려준 외부 텍스트도 다음 요청의 입력이 되므로, 결과를 신뢰할 수 있는 데이터인지 구분한다.

## diagram
sequenceDiagram
participant A as 앱
participant M as 모델
participant T as 도구
A->>M: 질문 + 도구 정의
M-->>A: 도구 호출 요청 (이름·인자)
A->>T: 실행
T-->>A: 결과
A->>M: 결과를 붙인 대화
M-->>A: 최종 답

## practice
- 도구 설명에 무엇을 하는지와 언제 쓰는지를 한 문장씩 쓴다.
- 도구 안에서 인자를 검증하고, 현재 사용자 권한으로 접근 가능한 데이터만 돌려준다.
- 삭제·전송처럼 되돌리기 어려운 동작은 사람 확인을 거치게 한다.
- 도구 결과는 모델이 다시 읽을 만큼만 짧게 돌려준다.

## interview
- **Q. 도구 호출에서 함수는 누가 실행하나요?**
  - 앱이다. 모델은 도구 이름과 인자를 담아 요청만 하고, 앱이 실행한 결과를 다시 모델에 넘긴다.
- **Q. 도구 설명이 왜 중요한가요?**
  - 모델은 설명을 보고 어떤 도구를 언제 부를지 정한다. 설명이 없거나 모호하면 잘못 고르거나 부르지 않는다.
- **Q. 부작용이 있는 도구는 어떻게 안전하게 두나요?**
  - 인자와 권한을 도구 안에서 검증하고, 되돌리기 어려운 동작은 사람이 확인한 뒤 실행되게 한다.

## example

```java
@Component
class StudyTools {

    private final ConceptRepository concepts;

    StudyTools(ConceptRepository concepts) {
        this.concepts = concepts;
    }

    // 설명: 무엇을 하는지 + 언제 쓰는지
    @Tool(description = "개념 이름으로 학습 카드 요약을 찾는다. 사용자가 특정 개념을 물을 때 쓴다")
    String findConceptSummary(@ToolParam(description = "개념 이름, 예: 트랜잭션") String name) {
        if (name == null || name.isBlank() || name.length() > 50) {
            return "잘못된 이름";
        }
        return concepts.findSummaryByName(name).orElse("해당 카드 없음");
    }
}

// 모델이 findConceptSummary를 부르면 ChatClient가 실행하고 결과를 다시 보낸다
String answer = chatClient.prompt()
        .user("트랜잭션 카드 요약을 보고 퀴즈 하나 만들어 줘")
        .tools(studyTools)
        .call()
        .content();
```
