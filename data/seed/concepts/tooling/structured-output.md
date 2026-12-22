---
name: 구조화 출력 (JSON 스키마로 응답 형식 맞추기)
category: tooling
difficulty: JUNIOR
reference: https://docs.spring.io/spring-ai/reference/structured-output/converters.html
prereq: JSON 직렬화 (Jackson)
---

## summary

구조화 출력은 LLM의 답을 자유로운 문장 대신 정해 둔 모양(JSON 객체, 목록 등)으로 받아 코드에서 바로 객체로 쓰는 방법이다. 프롬프트에 형식 지시를 붙이고, 돌아온 텍스트를 대상 타입으로 변환한 뒤 검증한다.

## body

## 핵심
- 모델의 답은 기본적으로 텍스트다. 화면에 그대로 보여 줄 때는 괜찮지만, 필드를 꺼내 저장하거나 다음 단계로 넘기려면 정해진 모양이 필요하다.
- Spring AI의 `StructuredOutputConverter`는 두 가지 일을 한다. 호출 전에는 `getFormat()`으로 형식 지시를 만들어 프롬프트에 붙이고, 호출 뒤에는 `convert()`로 답 텍스트를 대상 타입으로 바꾼다.
- `BeanOutputConverter`는 자바 클래스나 record에서 JSON 스키마를 만들어 형식 지시에 넣고, Jackson으로 답을 읽는다. `Map`이 필요하면 `MapOutputConverter`, 쉼표로 구분된 문자열 목록이면 `ListOutputConverter`를 쓴다.
- `ChatClient`의 `.call().entity(타입)`은 형식 지시를 붙이는 일과 변환을 한 번에 해 준다.

## 주의
- 형식 지시는 모델에게 부탁하는 것이지 강제가 아니다. 답이 스키마와 다를 수 있으므로 변환 실패와 빠진 필드를 처리하는 코드를 같이 둔다.
- 모델이 JSON 앞뒤에 설명 문장이나 코드 펜스를 붙이면 파싱이 실패할 수 있다. 기본 정리 단계는 답 전체를 감싼 펜스만 벗긴다.

## summary-beginner

AI에게 "이 칸들을 채운 표로 답해 줘"라고 정해 주고, 돌아온 답을 프로그램이 읽을 수 있는 데이터로 바꾸는 방법이에요. 사람이 읽는 문장 대신 정해진 모양으로 받아야 저장하고 다음 단계에 넘길 수 있어요.

## summary-junior

`BeanOutputConverter`가 record에서 JSON 스키마를 만들어 `getFormat()`으로 프롬프트에 붙이고, 답이 오면 `convert()`로 객체를 만든다. `ChatClient`에서는 `.call().entity(타입)` 한 줄로 두 단계가 이어진다. 형식은 보장되지 않으니 검증을 붙인다.

## summary-senior

형식 지시 방식은 모델이 따라 주기를 기대하는 것이라 실패를 전제로 설계한다. 스키마 검증을 덧붙이거나, 공급자가 스키마로 답을 제한하는 기능을 지원하면 그쪽을 써서 실패 지점을 줄인다.

## body-beginner

식당에서 주문서를 떠올려 보세요. 손님이 "매운 거 하나, 음료는 시원한 걸로"라고 말로 하면 주방이 매번 해석해야 해요. 주문서에 메뉴·맵기·음료 칸이 있으면 누가 받아도 같은 방식으로 처리할 수 있어요. 구조화 출력은 AI의 답을 이런 주문서 모양으로 받는 방법이에요.

다만 AI는 주문서 칸을 빠뜨리거나 칸 밖에 메모를 적을 수도 있어요. 그래서 받은 뒤에 칸이 제대로 채워졌는지 한 번 더 확인해요.

## 용어
- JSON: 이름과 값을 짝지어 적는 데이터 형식이에요. 예를 들어 이름 칸에 "트랜잭션"을 넣는 식이에요.
- 스키마: 어떤 칸이 있고 각 칸에 어떤 종류의 값이 들어가는지 적은 설계도예요.
- 파싱: 글자로 된 답을 읽어 프로그램 안의 데이터로 바꾸는 일이에요.
- 변환기(converter): 형식 안내문을 만들고, 받은 답을 데이터로 바꿔 주는 부품이에요.

## 언제 보게 되나
AI 답을 DB에 저장하거나 화면 카드로 나눠 그리는 코드에서 `entity(...)`나 `BeanOutputConverter`가 보이면 구조화 출력이에요.

## body-junior

## 순서
1. 받을 모양을 record로 정한다. 필드 이름과 타입이 곧 스키마가 된다.
2. `BeanOutputConverter`를 만들면 그 타입의 JSON 스키마가 담긴 형식 지시가 생긴다. `ChatClient`를 쓰면 이 단계가 자동이다.
3. 모델을 호출한다. 저수준 `ChatModel`을 쓸 때는 `PromptTemplate`의 `{format}` 자리에 `getFormat()` 결과를 넣는다.
4. 답 텍스트를 정리 단계(앞뒤 공백, 생각 태그, 답 전체를 감싼 펜스 제거)에 통과시킨 뒤 Jackson으로 객체를 만든다.
5. 필수 값이 비었는지, 허용한 값인지 직접 확인한다.

## 왜 이 순서인가
형식 지시는 모델이 답을 만들기 전에 있어야 효과가 있고, 변환은 답이 온 뒤에만 할 수 있다. 변환이 성공해도 값의 의미까지 맞다는 뜻은 아니므로 검증은 마지막에 따로 둔다.

## 주의
- 정리 단계를 바꾸고 싶으면 `BeanOutputConverter` 생성자에 정리기를 넘긴다. 직접 만든 정리기는 기본 정리기를 대체하므로 필요한 기본 단계를 다시 넣는다.
- 제네릭 타입(예: `List<ConceptCard>`)은 `ParameterizedTypeReference`로 넘긴다.

## body-senior

## 설계 의도
변환기를 형식 지시를 만드는 쪽과 텍스트를 바꾸는 쪽으로 나눈 덕분에, 같은 변환기를 고수준 `ChatClient`와 저수준 `ChatModel`에서 모두 쓸 수 있고 YAML·CSV 같은 JSON 밖 형식도 직접 구현해 끼울 수 있다.

## 다른 선택지
- 지시만으로 부족하면 스키마 검증(`validateSchema()`)을 붙여 어긋난 답을 걸러 낸다.
- 공급자가 스키마로 답을 제한하는 기능을 지원하면 `useProviderStructuredOutput()`으로 그 기능을 쓴다. 이때는 지시가 아니라 공급자 쪽에서 모양을 맞춘다.
- JSON이 아닌 형식의 변환기를 직접 구현했다면 `getJsonSchema()`는 기본값으로 두고, 스키마가 없으므로 `validateSchema()`를 부르지 않는다. 부르면 `IllegalArgumentException`이 난다.

## 위험
- 형식만 맞고 내용이 틀린 답은 변환 단계에서 걸러지지 않는다. 형식 검증과 내용 검증을 분리해 설계한다.

## diagram
sequenceDiagram
participant A as 앱
participant C as 변환기
participant M as 모델
A->>C: 대상 타입 전달
C-->>A: 형식 지시 (JSON 스키마)
A->>M: 질문 + 형식 지시
M-->>A: 답 텍스트
A->>C: convert(답)
C-->>A: 객체
A->>A: 필수 값 검증

## practice
- 받을 모양은 record로 작게 정의하고, 필드 이름을 모델이 이해하기 쉬운 말로 짓는 편이 좋다.
- 변환 실패는 예외로 끝내지 말고 재시도·기본값·사용자 안내 중 무엇을 할지 정해 둔다.
- 변환 뒤에 필수 필드가 비었는지, 정해진 값 목록 안에 있는지 확인한다.
- 같은 질문의 답 모양이 바뀌면 화면·저장 코드가 함께 깨지므로 타입 변경은 호출부와 같이 고친다.

## interview
- **Q. LLM 답을 구조화된 형태로 받으려면 어떻게 하나요?**
  - 받을 타입의 JSON 스키마를 형식 지시로 프롬프트에 붙이고, 돌아온 텍스트를 그 타입으로 변환한 뒤 값을 검증한다.
- **Q. 형식 지시를 넣으면 항상 그 형식으로 오나요?**
  - 아니다. 지시는 강제가 아니어서 설명 문장이 섞이거나 필드가 빠질 수 있다. 검증이나 공급자의 스키마 제한 기능으로 보완한다.
- **Q. 변환이 성공하면 답을 믿어도 되나요?**
  - 모양이 맞았다는 뜻일 뿐이다. 값의 범위와 의미는 따로 확인한다.

## example

```java
// 받을 모양: 필드 이름과 타입이 JSON 스키마가 된다
record ConceptCard(String name, String level, List<String> keywords) {}

// 1) ChatClient: 형식 지시 추가와 변환을 한 번에
ConceptCard card = chatClient.prompt()
        .user(u -> u.text("다음 코드의 핵심 개념 하나를 정리해 줘: {code}").param("code", snippet))
        .call()
        .entity(ConceptCard.class);

// 2) 같은 일을 단계별로 (저수준 ChatModel)
BeanOutputConverter<ConceptCard> converter = new BeanOutputConverter<>(ConceptCard.class);
String format = converter.getFormat(); // 프롬프트에 붙일 형식 지시
Prompt prompt = PromptTemplate.builder()
        .template("다음 코드의 핵심 개념 하나를 정리해 줘: {code}\n{format}")
        .variables(Map.of("code", snippet, "format", format))
        .build()
        .create();
String text = chatModel.call(prompt).getResult().getOutput().getText();
ConceptCard parsed = converter.convert(text);

// 3) 모양이 맞아도 값은 직접 확인한다
if (parsed.name() == null || parsed.name().isBlank()) {
    throw new IllegalStateException("개념 이름이 빠진 응답");
}
```
