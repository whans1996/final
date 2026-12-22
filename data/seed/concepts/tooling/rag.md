---
name: RAG (검색 증강 생성)
category: tooling
difficulty: JUNIOR
reference: https://docs.spring.io/spring-ai/reference/rag/index.html
prereq: 임베딩과 코사인 유사도, 컨텍스트 윈도우와 한도 관리, 환각 (그럴듯한 오답)과 줄이는 방법
---

## summary

RAG는 질문이 들어올 때마다 관련 문서를 먼저 찾아 프롬프트에 붙인 뒤 모델에게 답하게 하는 방식이다. 모델이 학습하지 않은 내 문서·최신 정보로 답하게 하고, 긴 자료를 통째로 넣지 않아도 되며, 근거를 보여 줄 수 있다. 미리 문서를 나눠 저장하는 적재 단계와 질문마다 찾는 실행 단계로 나뉜다.

## body

## 핵심
- LLM은 학습한 데이터와 이번 요청에 넣은 내용만 안다. RAG는 질문과 관련된 문서를 찾아 넣어, 모델이 그 맥락을 근거로 답하게 한다.
- 긴 자료, 사실 정확도, 맥락 인식에서 오는 LLM의 한계를 보완하려고 쓴다.
- **적재(ETL)**: 문서를 읽고(read) → 검색에 알맞은 조각으로 나누고(transform) → 벡터 저장소에 쓴다(write). 저장할 때 조각마다 임베딩이 만들어진다.
- **실행**: 질문을 받으면 유사도 검색으로 관련 조각을 찾고, 그 조각을 질문에 붙여 모델을 호출한다.

## 주의
- 검색이 엉뚱한 조각을 가져오면 답도 엉뚱해지기 쉽다. 답을 고치기 전에 검색 결과부터 본다.
- 어떤 완화책도 완벽을 보장하지 않으므로 답의 근거를 확인하는 단계는 여전히 둔다.

## summary-beginner

RAG는 오픈북 시험이에요. AI가 기억에만 의존하지 않고, 질문할 때마다 관련 자료를 찾아 펼쳐 놓고 그걸 보며 답해요. 그래서 내 문서에 대한 질문에도 답할 수 있어요.

## summary-junior

Spring AI에서는 `RetrievalAugmentationAdvisor`에 `VectorStoreDocumentRetriever`(유사도 기준값)를 넣어 `ChatClient`에 붙인다. 찾은 문서가 없으면 기본적으로 모델에게 답하지 말라고 지시한다.

## summary-senior

RAG의 성능은 생성보다 검색이 좌우한다. 조각 크기, 유사도 기준값·개수, 질의 변환, 결과 재정렬·압축을 조정 지점으로 두고, 검색 결과와 답을 함께 평가해야 어느 단계가 원인인지 가를 수 있다.

## body-beginner

시험을 두 가지로 볼 수 있어요. 외운 것만으로 푸는 시험과, 교과서를 펴 놓고 푸는 오픈북 시험이요. AI는 기본적으로 외운 것(학습한 내용)만으로 답해서, 내 회사 문서나 어제 바뀐 규칙은 몰라요.

RAG는 AI에게 오픈북 시험을 보게 해요.
1. 미리 내 문서들을 작은 조각으로 잘라 찾기 쉬운 형태로 저장해 둬요.
2. 질문이 오면 그 질문과 뜻이 비슷한 조각을 찾아요.
3. 찾은 조각을 질문과 함께 AI에게 줘요.
4. AI는 그 조각을 보고 답해요.

## 용어
- **RAG**: Retrieval-Augmented Generation. 찾아서(검색) 보태서(증강) 만든다(생성)는 뜻이에요.
- **조각(chunk)**: 긴 문서를 검색하기 좋게 나눈 작은 부분이에요.
- **벡터 저장소**: 조각의 뜻을 숫자로 바꾼 값(임베딩)을 저장하고 비슷한 것을 찾아 주는 저장소예요.
- **유사도 검색**: 뜻이 비슷한 것을 찾는 검색이에요.

## 언제 보게 되나
- "우리 문서로 답하는 챗봇", "내 코드에 대해 묻고 답하기" 같은 기능을 만들 때 만나요.

## body-junior

## 적재 단계
- Spring AI의 ETL은 세 인터페이스로 이뤄진다. `DocumentReader`(`read()`)가 문서를 읽고, `DocumentTransformer`(`transform()`)가 조각으로 나누며(`TokenTextSplitter`가 그 구현), `DocumentWriter`(`write()`)가 저장한다. `VectorStore`도 `DocumentWriter`다.
- 예제의 `ingest`가 이 세 단계를 한 줄로 이은 것이다.

## 실행 단계
1. `RetrievalAugmentationAdvisor`를 만들 때 `documentRetriever`로 `VectorStoreDocumentRetriever`를 넣는다. `similarityThreshold`보다 유사도가 낮은 조각은 버린다.
2. 이 어드바이저를 `ChatClient`의 `defaultAdvisors`나 요청의 `advisors(...)`로 붙인다.
3. 질문이 오면 어드바이저가 검색하고, 찾은 조각을 질문에 덧붙여 모델을 호출한다.
4. 찾은 조각이 하나도 없으면 기본 설정에서는 모델에게 답하지 말라고 지시한다. 그래도 답하게 하려면 `ContextualQueryAugmenter`의 `allowEmptyContext(true)`를 쓴다.
5. 응답 메타데이터에서 실제로 붙은 문서 목록을 꺼내 출처로 보여 줄 수 있다.

## 더 간단한 선택
`QuestionAnswerAdvisor`는 벡터 저장소 하나를 받아 유사도 검색 결과를 사용자 질문에 붙이는 미리 만든 흐름이다. `SearchRequest`로 기준값(`similarityThreshold`)과 최대 개수(`topK`), 메타데이터 필터를 정한다.

## 왜 나눠서 넣나
컨텍스트 윈도우와 비용에는 한도가 있다. 관련 조각만 넣으면 입력이 작아지고, 모델이 볼 자료를 통제할 수 있다.

## body-senior

## 조정 지점
- **질의 변환**: 질문을 검색하기 좋게 다시 쓰거나, 여러 질의로 넓혀 각각 찾는다. 
- **검색기**: 어드바이저의 `documentRetriever`에 넣는 검색기를 바꿔 검색 방식을 고를 수 있다.
- **합치기·후처리**: 여러 질의 결과를 합쳐 중복을 없애고, 재정렬·무관 문서 제거·압축을 거친 뒤 넣는다.
- **보강 방식**: 문서가 없을 때 답을 막을지(정확도 우선) 허용할지(답변율 우선)를 기능 목적에 맞춰 정한다.

## 평가
답이 틀렸을 때 원인이 검색(맞는 조각을 못 찾음)인지 생성(찾은 조각을 잘못 씀)인지 나눠 봐야 고칠 곳이 보인다. 그래서 응답에 붙은 문서 목록을 함께 기록하고 평가한다.

## 다른 선택지와 비교
- 윈도우가 큰 모델에서는 관련 자료를 모두 넣는 방식도 가능하다. 다만 여러 조각을 한꺼번에 찾는 정확도와 요청마다 드는 입력 비용을 함께 따진다.

## diagram
flowchart TD
  subgraph 적재
    A[문서 읽기] --> B[조각으로 나누기]
    B --> C[(벡터 저장소)]
  end
  subgraph 실행
    Q[질문] --> R[유사도 검색]
    C --> R
    R --> S{찾은 조각 있나}
    S -->|예| P[질문에 조각 붙이기]
    S -->|아니오| N[답하지 말라고 지시]
    P --> M[LLM 답 생성]
  end

## practice
- 조각마다 출처(파일 경로, 위치)를 메타데이터로 저장해 답과 함께 보여 준다.
- 사용자·프로젝트별 문서가 섞이지 않게 메타데이터 필터로 검색 범위를 제한한다.
- 기준값과 개수는 실제 질문 몇 개로 검색 결과를 눈으로 확인하며 정한다.
- 답이 틀리면 먼저 그때 붙은 조각을 본다. 맞는 조각이 없었다면 검색을, 있었다면 프롬프트를 고친다.

## interview
- **Q. RAG가 무엇이고 왜 쓰나요?**
  - 질문마다 관련 문서를 검색해 프롬프트에 붙인 뒤 생성하는 방식이다. 모델이 모르는 내 문서·최신 정보로 답하게 하고 근거를 보여 줄 수 있다.
- **Q. RAG 파이프라인은 어떤 단계로 이뤄지나요?**
  - 문서를 읽고 조각으로 나눠 임베딩해 저장하는 적재 단계와, 질문을 임베딩해 비슷한 조각을 찾아 붙여 호출하는 실행 단계다.
- **Q. 답이 틀렸을 때 어디부터 보나요?**
  - 그 답에 실제로 붙은 조각을 본다. 맞는 조각이 없으면 검색 문제, 있는데 틀렸으면 생성·프롬프트 문제다.

## example

```java
@Configuration
public class DocsRagConfig {

    /** 적재: 읽기 → 조각 나누기 → 벡터 저장소에 쓰기 (저장할 때 임베딩이 만들어진다) */
    static void ingest(DocumentReader reader, DocumentTransformer splitter, VectorStore vectorStore) {
        vectorStore.write(splitter.transform(reader.read()));
    }

    /** 실행: 질문마다 비슷한 조각을 찾아 붙인다. 찾은 조각이 없으면 답하지 말라고 지시한다(기본값) */
    @Bean
    ChatClient docsChatClient(ChatClient.Builder builder, VectorStore vectorStore) {
        Advisor rag = RetrievalAugmentationAdvisor.builder()
                .documentRetriever(VectorStoreDocumentRetriever.builder()
                        .vectorStore(vectorStore)
                        .similarityThreshold(0.5)
                        .build())
                .build();
        return builder.defaultAdvisors(rag).build();
    }
}

// 사용: docsChatClient.prompt().user("배포 순서가 어떻게 되나요?").call().content();
```
