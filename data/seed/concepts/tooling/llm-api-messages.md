---
name: LLM API 호출 구조 (역할별 메시지·무상태)
category: tooling
difficulty: BEGINNER
reference: https://docs.spring.io/spring-ai/reference/prompts/index.html
prereq: LLM이 답을 만드는 방식 (다음 토큰 예측)
---

## summary

LLM API 요청은 역할이 붙은 메시지 목록(시스템 지시, 사용자 입력, 모델의 이전 답, 도구 결과)과 옵션으로 이뤄진다. 모델 자체는 이전 호출을 기억하지 않으므로, 대화를 이어 가려면 앱이 지난 메시지를 다시 담아 보내거나 대화를 저장해 주는 기능을 써야 한다.

## body

## 핵심
- 요청 하나는 메시지 목록과 옵션(모델, 출력 길이 같은 설정)으로 이뤄진다.
- 메시지마다 역할이 있다. 시스템은 행동·말투·형식 지침, 사용자는 실제 질문이나 명령, 어시스턴트는 모델이 앞서 한 답(도구 호출 요청 포함), 도구는 그 요청에 대한 실행 결과다.
- 모델은 무상태다. 지난 호출의 내용을 따로 기억하지 않고, 이번 요청에 담긴 메시지만 보고 답한다.
- 그래서 여러 차례 이어지는 대화는 이전 사용자·어시스턴트 메시지를 번갈아 다시 담아 보낸다. 
- 응답에는 생성된 글과 함께 토큰 사용량 같은 메타데이터가 온다.

## 주의
- 공급자마다 역할 이름과 시스템 지시를 넣는 자리가 다르다(예: 시스템 지시를 메시지가 아니라 별도 설정으로 받는 API도 있다).
- 기록을 다시 보내는 만큼 입력 토큰이 늘어 비용과 한도에 영향을 준다.

## summary-beginner

AI에게 보내는 요청은 "누가 한 말인지" 표시한 메시지 묶음이에요. AI는 지난번 대화를 기억하지 못해서, 대화를 이어 가려면 앞의 대화를 매번 같이 보내야 해요.

## summary-junior

Spring AI의 `Prompt`는 `Message` 목록과 `ChatOptions`다. 역할은 `SYSTEM`·`USER`·`ASSISTANT`·`TOOL`이고, `ChatClient`의 `system()`·`user()`가 이 메시지를 만든다. 대화를 이으려면 지난 메시지를 다시 넣는다.

## summary-senior

무상태 호출은 요청 하나에 맥락이 모두 담기는 대신, 무엇을 기억할지와 그 토큰 비용을 앱이 책임진다. 대화를 서버에 맡기는 API도 있지만 보관 기간과 매 턴 다시 보내야 하는 설정을 따로 따져야 한다.

## body-beginner

AI와의 대화는 한 통짜리 편지를 주고받는 것에 가까워요. AI는 받은 편지만 보고 답장을 쓰고, 지난 편지는 따로 보관하지 않아요. 그래서 이어지는 이야기를 하려면 지난 편지들을 함께 넣어 보내야 해요.

편지 안의 문장마다 "누가 한 말인지" 표시가 붙어요.
1. 시스템: 대화를 시작하기 전에 정해 두는 규칙이에요. 예를 들어 "초보자에게 쉬운 말로 설명해".
2. 사용자: 내가 보내는 질문이에요.
3. 어시스턴트: AI가 앞에서 한 답이에요.
4. 도구: AI가 부탁한 계산이나 조회를 프로그램이 해서 돌려준 결과예요.

## 용어
- **API**: 프로그램끼리 요청과 응답을 주고받는 약속이에요.
- **역할(role)**: 메시지를 누가 썼는지 나타내는 표시예요.
- **무상태(stateless)**: 이전 요청을 기억하지 않고 매번 새로 처리한다는 뜻이에요.
- **메타데이터**: 답 내용 말고 함께 오는 정보예요. 몇 토큰을 썼는지 같은 거예요.

## 언제 보게 되나
- 챗봇을 만들었는데 두 번째 질문에서 AI가 앞의 내용을 모를 때 만나요. 지난 메시지를 다시 보내지 않았기 때문이에요.

## body-junior

## Spring AI의 메시지 구조
- `Prompt`는 `List<Message>`와 `ChatOptions`를 담고, `ChatModel.call(prompt)`가 `ChatResponse`를 돌려준다.
- 메시지 종류는 `SystemMessage`·`UserMessage`·`AssistantMessage`와 도구 결과 메시지이고, `MessageType`은 `SYSTEM`·`USER`·`ASSISTANT`·`TOOL`이다.
- `ChatClient`를 쓰면 `chatClient.prompt().system(...).user(...).call().content()`처럼 이어 쓴다. 모든 요청에 같은 시스템 지시를 쓰려면 빌더의 `defaultSystem(...)`에 둔다.
- 응답 전체가 필요하면 `call().chatResponse()`, 조각으로 받으려면 `stream().content()`(`Flux<String>`)를 쓴다. `call()`·`stream()`은 방식만 고르고, 실제 호출은 `content()`·`chatResponse()`를 부를 때 일어난다.

## 대화를 잇는 순서 (예제)
1. 시스템 메시지와 첫 사용자 메시지를 목록에 넣고 호출한다.
2. 응답의 `getResult().getOutput()`(어시스턴트 메시지)을 목록에 덧붙인다.
3. 다음 사용자 메시지를 덧붙여 목록 전체로 다시 호출한다.

모델이 무상태라 2단계를 빠뜨리면 모델은 자기가 앞에서 한 답을 모른다.

## 메모리를 맡기는 방법
Spring AI는 대화 기록을 꺼내 프롬프트에 넣어 주는 메모리 어드바이저를 제공한다. 이때 대화 ID를 함께 넘겨야 사용자별 대화가 섞이지 않는다. 메모리 관련 API는 버전에 따라 권장 방식이 바뀌고 있으니 쓰는 버전의 문서를 확인한다.

## body-senior

## 무상태를 택한 의미
- 대신 무엇을 기억할지, 얼마나 남길지가 앱의 설계 문제가 된다. 대화가 길수록 매 요청의 입력 토큰이 늘어 비용·지연·한도에 바로 영향을 준다.

## 다른 선택지
- **앱이 기록을 관리**: 메시지를 DB에 두고 요청마다 필요한 만큼 다시 싣는다. 무엇을 보낼지 통제할 수 있다.
- **최근 N개만 유지**: 오래된 메시지를 버리되 시스템 메시지는 남기는 창 방식. 단순하지만 앞의 중요한 사실을 잃을 수 있다.
- **서버가 대화를 저장**: 이전 상호작용 ID만 넘기면 서버가 기록을 이어 주는 API도 있다. 다만 보관 기간이 정해져 있고, 도구·시스템 지시·생성 설정은 턴마다 다시 지정해야 하는 경우가 있어 공급자 문서로 확인한다.

## 위험
- 대화 ID는 서버에서 현재 사용자나 세션으로부터 만들고, 고정값이나 공유값을 쓰지 않는다.
- 모델에 보여 줄 대화 메모리는 전체 기록 보관에 알맞지 않다. 조회·감사용 전체 기록은 따로 저장하는 편이 좋다.

## diagram
sequenceDiagram
participant A as 앱
participant M as LLM API
A->>M: 시스템 + 사용자1
M-->>A: 어시스턴트1
Note over A: 기록에 어시스턴트1 추가
A->>M: 시스템 + 사용자1 + 어시스턴트1 + 사용자2
M-->>A: 어시스턴트2

## practice
- 시스템 지시는 사용자 입력과 섞지 말고 시스템 메시지로 분리한다. 공통 지시는 `defaultSystem`에 둔다.
- 대화 기록은 사용자·대화 ID별로 저장하고, 요청에 실을 범위(최근 몇 턴, 요약)를 정해 둔다.
- 호출마다 메시지 목록과 응답 사용량을 로그로 남기면, 답이 이상할 때 어떤 맥락이 갔는지 바로 확인할 수 있다.
- 답을 조금씩 보여 줘야 하는 화면은 스트리밍을 쓰고, 한 번에 객체로 받아야 하면 일반 호출을 쓴다.

## interview
- **Q. LLM API에서 메시지 역할은 왜 나누나요?**
  - 모델이 지침(시스템), 질문(사용자), 자기 이전 답(어시스턴트), 도구 결과를 구분해야 지침을 따르고 대화를 이어 갈 수 있기 때문이다.
- **Q. 챗봇이 앞의 대화를 기억하게 하려면?**
  - 모델은 무상태라 앱이 이전 메시지를 저장했다가 다음 요청에 함께 보낸다. 길어지면 최근 몇 턴만 남기거나 요약한다.
- **Q. 대화 기록을 다시 보내는 방식의 단점은?**
  - 대화가 길수록 입력 토큰이 늘어 비용과 지연이 커지고, 결국 컨텍스트 한도에 닿는다.

## example

```java
import java.util.ArrayList;
import java.util.List;

public class TutorChat {

    private final ChatModel chatModel;
    private final List<Message> history = new ArrayList<>();

    public TutorChat(ChatModel chatModel) {
        this.chatModel = chatModel;
        history.add(new SystemMessage("초보 개발자에게 한국어로 짧게 설명한다."));
    }

    public String ask(String question) {
        history.add(new UserMessage(question));
        ChatResponse response = chatModel.call(new Prompt(history));
        AssistantMessage answer = response.getResult().getOutput();
        history.add(answer); // 다시 넣지 않으면 다음 질문 때 모델은 이 답을 모른다
        return answer.getText();
    }
}
```
