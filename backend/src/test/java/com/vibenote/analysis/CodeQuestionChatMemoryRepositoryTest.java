package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.qa.CodeQuestionChatMemoryRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;

/** WP-15 AC9: {@code code_questions}를 읽는 Spring AI ChatMemoryRepository (실제 MySQL). */
class CodeQuestionChatMemoryRepositoryTest extends AnalysisTestSupport {

    @Autowired CodeQuestionChatMemoryRepository repository;

    long turn(
            long analysisId,
            long userId,
            Long threadId,
            String question,
            String status,
            String answer,
            LocalDateTime at) {
        jdbc.update(
                "INSERT INTO code_questions (analysis_id, user_id, thread_id, question, status,"
                        + " found, answer, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                analysisId,
                userId,
                threadId,
                question,
                status,
                "DONE".equals(status),
                answer,
                at);
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        if (threadId == null) {
            jdbc.update("UPDATE code_questions SET thread_id = id WHERE id = ?", id);
        }
        return id;
    }

    static List<String> texts(List<Message> messages) {
        return messages.stream().map(Message::getText).toList();
    }

    @Test
    void AC9_직전_DONE_3턴을_오래된_순_질문_답으로_주고_답은_600자까지다() {
        long me = createUser("wp15m1", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "memory");
        LocalDateTime t = LocalDateTime.of(2026, 12, 11, 10, 0);
        long cid = turn(id, me, null, "q1", "DONE", "a1", t);
        turn(id, me, cid, "q2", "DONE", "a2", t.plusMinutes(1));
        turn(id, me, cid, "실패", "FAILED", null, t.plusMinutes(2));
        turn(id, me, cid, "q3", "DONE", "가".repeat(700), t.plusMinutes(3));
        turn(id, me, cid, "q4", "DONE", "a4", t.plusMinutes(4));
        turn(id, me, cid, "기다림", "PENDING", null, t.plusMinutes(5));
        turn(id, me, null, "다른 대화", "DONE", "x", t.plusMinutes(6));

        List<Message> messages = repository.findByConversationId(String.valueOf(cid));

        assertThat(messages).hasSize(6);
        assertThat(messages.get(0)).isInstanceOf(UserMessage.class);
        assertThat(messages.get(1)).isInstanceOf(AssistantMessage.class);
        assertThat(texts(messages)).containsExactly("q2", "a2", "q3", "가".repeat(600), "q4", "a4");
    }

    @Test
    void AC9_DONE_턴이_없거나_숫자가_아닌_대화는_빈_기억이고_저장_삭제는_아무것도_하지_않는다() {
        long me = createUser("wp15m2", "JUNIOR");
        long id = insertAnalysis(me, "DONE", null, false, "memory");
        long cid = turn(id, me, null, "실패", "FAILED", null, LocalDateTime.of(2026, 12, 11, 9, 0));

        assertThat(repository.findByConversationId(String.valueOf(cid))).isEmpty();
        assertThat(repository.findByConversationId("abc")).isEmpty();
        assertThat(repository.findConversationIds()).isEmpty();

        repository.saveAll(String.valueOf(cid), List.of(new UserMessage("새 글")));
        repository.deleteByConversationId(String.valueOf(cid));
        assertThat(
                        jdbc.queryForObject(
                                "SELECT COUNT(*) FROM code_questions WHERE thread_id = ?",
                                Long.class,
                                cid))
                .isEqualTo(1);
    }
}
