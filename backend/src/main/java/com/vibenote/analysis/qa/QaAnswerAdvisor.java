package com.vibenote.analysis.qa;

import com.vibenote.analysis.explain.LlmJsonCall;
import com.vibenote.analysis.explain.LlmJsonCall.InvalidResponseException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * RAG 뒤, 모델 바로 앞의 advisor (WP-15 AC7, WP-11 AC22·AC28).
 *
 * <ul>
 *   <li>검색 후보 조각이 하나도 없으면 모델을 부르지 않고 체인을 끊는다 (LLM 호출 0회, 사용 기록 없음)
 *   <li>답이 JSON이 아니거나 {@code qa.json} 형식이 아니면 같은 요청을 1회만 다시 보낸다 ({@link LlmJsonCall}과 같은 규칙). 검색·쿼리
 *       증강은 다시 하지 않는다 (임베딩을 다시 쓰지 않는다)
 *   <li>배우기 방 코치 답({@link QaChat#COACH}, FR-1c AC33)은 {@code qa_coach.json}으로 읽고, 응답 검사({@link
 *       CoachAnswerGuard}, AC34)에 걸리면 1회 다시 부르고 또 걸리면 고정 문구로 바꾼다
 *   <li>읽은 답을 응답 문맥 {@link QaChat#ANSWER}에 넣는다. 두 번 다 틀리면 넣지 않는다 (서비스가 {@code QA_502})
 * </ul>
 */
public class QaAnswerAdvisor implements CallAdvisor {

    private static final Logger log = LoggerFactory.getLogger(QaAnswerAdvisor.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    static final int MAX_ATTEMPTS = 2;

    /** RAG advisor(기본 순서 0) 뒤. */
    static final int ORDER = 1_000;

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        if (QaChat.prompted(request.context()).isEmpty()) {
            return ChatClientResponse.builder()
                    .chatResponse(new ChatResponse(List.of()))
                    .context(request.context())
                    .build();
        }
        QaQuiz quiz = request.context().get(QaChat.COACH) instanceof QaQuiz q ? q : null;
        ChatClientResponse last = null;
        // 형식 오류 2회·정답 겹침 2회에서 각각 멈추므로 한 질문의 LLM 호출은 많아야 3회다 (형식 오류 → 겹침 → 형식 오류 등, 리뷰).
        // 다시 만들 때 프롬프트는 같다 (코치 템플릿이 이미 정답·해설을 옮기지 말라고 한다). 하루 한도는 질문 접수 때 한 번만 센다(AC38)
        int formatErrors = 0;
        int leaks = 0;
        while (true) {
            last = chain.copy(this).nextCall(request);
            try {
                JsonNode node = JSON.readTree(content(last));
                if (quiz == null) {
                    return last.mutate().context(QaChat.ANSWER, QaAnswer.parse(node)).build();
                }
                QaAnswer answer = QaAnswer.parseCoach(node, QaChat.prompted(request.context()));
                if (CoachAnswerGuard.leaks(answer.answer(), quiz)) {
                    // FR-1c AC34: 정답·해설과 겹치면 한 번 다시 만들고, 또 겹치면 고정 문구
                    log.warn(
                            "배우기 방 답이 정답과 겹침 (analysis={}, {}회)",
                            request.context().get(QaChat.ANALYSIS_ID),
                            leaks + 1);
                    if (++leaks < MAX_ATTEMPTS) continue;
                    answer = QaAnswer.hintOnly();
                }
                return last.mutate().context(QaChat.ANSWER, answer).build();
            } catch (JacksonException | InvalidResponseException e) {
                formatErrors++;
                log.warn(
                        "코드 질문 LLM 응답 형식 오류 (analysis={}, 시도 {}/{}): {}",
                        request.context().get(QaChat.ANALYSIS_ID),
                        formatErrors,
                        MAX_ATTEMPTS,
                        e instanceof InvalidResponseException ? e.getMessage() : "JSON 아님");
                if (formatErrors >= MAX_ATTEMPTS) return last;
            }
        }
    }

    private static String content(ChatClientResponse response) {
        ChatResponse chat = response.chatResponse();
        if (chat == null || chat.getResult() == null) {
            throw new InvalidResponseException("응답 없음");
        }
        String text = chat.getResult().getOutput().getText();
        if (text == null) {
            throw new InvalidResponseException("응답 없음");
        }
        return text;
    }

    @Override
    public String getName() {
        return "QaAnswerAdvisor";
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
