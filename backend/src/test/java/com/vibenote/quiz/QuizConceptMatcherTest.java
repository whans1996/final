package com.vibenote.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.concept.LinkedConcept;
import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.quiz.domain.QuestionType;
import java.util.List;
import org.junit.jupiter.api.Test;

/** AU-1 AC10 문항 conceptId를 질문·근거와 맞춘다. */
class QuizConceptMatcherTest {

    private static final String MAPPER = "src/main/java/com/x/ArticleMapper.java";
    private static final String JOB = "src/main/java/com/x/CleanupJob.java";

    private static AnalysisFile file(long id, String path) {
        AnalysisFile f = new AnalysisFile();
        f.setId(id);
        f.setPath(path);
        return f;
    }

    private static final List<AnalysisFile> FILES = List.of(file(10, MAPPER), file(11, JOB));
    private static final List<LinkedConcept> CONCEPTS =
            List.of(
                    new LinkedConcept(1, "날짜와 시간 API", "PUBLISHED", null, 11L),
                    new LinkedConcept(2, "MyBatis @Select 매핑", "PUBLISHED", null, 10L),
                    new LinkedConcept(3, "@Scheduled 스케줄링", "PUBLISHED", null, 11L),
                    new LinkedConcept(4, "@Async 비동기", "PUBLISHED", null, 11L));

    private static GeneratedQuestion q(Long conceptId, String question, String path, String quote) {
        return new GeneratedQuestion(
                conceptId,
                question,
                List.of("가", "나", "다", "라"),
                0,
                "해설",
                QuestionType.MCQ,
                null,
                path == null ? null : new QuizEvidence(path, quote));
    }

    private static Long matched(GeneratedQuestion q) {
        return QuizConceptMatcher.rematch(List.of(q), CONCEPTS, FILES).get(0).conceptId();
    }

    @Test
    void AU1_AC10_토큰이_문항에_있으면_그대로_둔다() {
        assertThat(
                        matched(
                                q(
                                        3L,
                                        "@Scheduled의 cron 값은 언제 실행되나?",
                                        JOB,
                                        "@Scheduled(cron = \"0 0 3 * * *\")")))
                .isEqualTo(3L);
    }

    @Test
    void AU1_AC10_일반_카드라도_근거_파일의_토큰_맞는_카드가_있으면_그_카드로_바꾼다() {
        // MyBatis @Select 결과 매핑 문항에 "날짜와 시간 API"가 붙은 실제 사례
        assertThat(
                        matched(
                                q(
                                        1L,
                                        "이 쿼리 결과는 어떻게 객체로 바뀌나?",
                                        MAPPER,
                                        "@Select(\"SELECT * FROM articles\")")))
                .isEqualTo(2L);
    }

    @Test
    void AU1_AC10_토큰이_있는_카드가_문항과_무관하면_맞는_카드로_없으면_null() {
        assertThat(matched(q(4L, "정리 작업은 언제 도나?", JOB, "@Scheduled(cron = \"0 0 3 * * *\")")))
                .isEqualTo(3L);
        assertThat(matched(q(4L, "repo.cleanup()은 무엇을 하나?", JOB, "repo.cleanup();"))).isNull();
    }

    @Test
    void AU1_AC10_토큰을_확인할_수_없는_일반_카드는_그대로다() {
        assertThat(matched(q(1L, "LocalDate는 무엇인가?", JOB, "LocalDate.now()"))).isEqualTo(1L);
        assertThat(matched(q(1L, "근거 없는 문항", null, null))).isEqualTo(1L);
    }
}
