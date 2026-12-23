package com.vibenote.analysis.qa;

import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;

/**
 * 코드 Q&A {@code ChatClient}의 advisor 문맥 키와 조각 ↔ {@link Document} 변환 (WP-15 6절 RAG). 문맥 값은 {@link
 * CodeQuestionService}가 넣고 {@link CodeChunkDocumentRetriever}·{@link QaQueryAugmenter}·{@link
 * QaAnswerAdvisor}가 읽는다. {@code ChatClient} 문맥은 null 값을 받지 않으므로 없는 값은 넣지 않는다.
 */
final class QaChat {

    static final String ANALYSIS_ID = "vibenote.qa.analysisId";
    static final String USER_ID = "vibenote.qa.userId";
    static final String SELECTED_ONLY = "vibenote.qa.selectedOnly";
    static final String PRESET_KEY = "vibenote.qa.presetKey";

    /** 맨 앞에 넣을 조각 목록 ({@code List<CodeChunk>}): 붙인 파일·줄(AC27), 서랍 맥락의 흐름 단계(FR-1c AC28). */
    static final String PINNED = "vibenote.qa.pinned";

    static final String TITLE = "vibenote.qa.title";
    static final String LEVEL = "vibenote.qa.level";

    /** 프롬프트에 넣을 개념 카드·NCS 글 (FR-1c AC29, {@link ConceptCardRetriever#cardsPrompt}). */
    static final String CARDS = "vibenote.qa.cards";

    /** 프롬프트에 넣을 질문한 회원 본인의 학습 기록 글 (FR-1c AC30, {@link ConceptCardRetriever#recordPrompt}). */
    static final String RECORD = "vibenote.qa.record";

    /** 배우기 방에서 풀고 있는 문항 ({@link QaQuiz}, FR-1c AC33). 있으면 {@code QA_COACH} 단계로 답한다. */
    static final String COACH = "vibenote.qa.coach";

    /** 답 대신 힌트로 되묻기 (UX-18, {@link QaContext#hint}). 푸는 문항이 있으면 {@link #COACH}가 먼저다. */
    static final String HINT = "vibenote.qa.hint";

    /** {@link QaAnswerAdvisor}가 응답 문맥에 넣는 검증 전 답 ({@link QaAnswer}). 형식 오류가 두 번이면 없다. */
    static final String ANSWER = "vibenote.qa.answer";

    private QaChat() {}

    static Document document(CodeChunk chunk) {
        return Document.builder()
                .text(chunk.text())
                .metadata(
                        Map.of(
                                "fileId", chunk.fileId(),
                                "path", chunk.path(),
                                "startLine", chunk.startLine(),
                                "endLine", chunk.endLine()))
                .build();
    }

    static CodeChunk chunk(Document doc) {
        Map<String, Object> m = doc.getMetadata();
        return new CodeChunk(
                ((Number) m.get("fileId")).longValue(),
                (String) m.get("path"),
                ((Number) m.get("startLine")).intValue(),
                ((Number) m.get("endLine")).intValue(),
                doc.getText() == null ? "" : doc.getText());
    }

    /** RAG advisor가 넣은, 이번 턴 프롬프트에 들어간 조각 (출처 검증 기준, AC10). */
    static List<CodeChunk> prompted(Map<String, ?> context) {
        if (!(context.get(RetrievalAugmentationAdvisor.DOCUMENT_CONTEXT) instanceof List<?> docs)) {
            return List.of();
        }
        return docs.stream()
                .filter(Document.class::isInstance)
                .map(d -> chunk((Document) d))
                .toList();
    }

    /** 같은 대화의 직전 질문 (AC10). 기억 advisor가 앞에 붙인 메시지들 + 이번 사용자 메시지 순이므로 사용자 메시지 중 마지막 바로 앞 것이다. */
    static String previousQuestion(List<Message> history) {
        List<String> questions =
                history.stream()
                        .filter(UserMessage.class::isInstance)
                        .map(Message::getText)
                        .toList();
        return questions.size() >= 2 ? questions.get(questions.size() - 2) : null;
    }
}
