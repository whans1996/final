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
    void AU1_AC10_오답_보기에만_나온_토큰은_근거가_아니고_정답_보기는_근거다() {
        // Codex #549: 실행 주기를 묻는 @Scheduled 문항에 @Async 카드가 붙고 오답 보기에 @Async가 있으면 그대로 남았다
        GeneratedQuestion wrongOnly =
                new GeneratedQuestion(
                        4L,
                        "정리 작업은 언제 도나?",
                        List.of("매일 새벽 3시", "@Async 애너테이션으로 별도 스레드에서 바로", "요청마다", "서버 시작 때 한 번"),
                        0,
                        "해설",
                        QuestionType.MCQ,
                        null,
                        new QuizEvidence(JOB, "@Scheduled(cron = \"0 0 3 * * *\")"));
        assertThat(matched(wrongOnly)).isEqualTo(3L);

        GeneratedQuestion inAnswer =
                new GeneratedQuestion(
                        4L,
                        "이 메서드는 어떻게 실행되나?",
                        List.of("호출한 스레드에서 바로", "@Async 애너테이션으로 별도 스레드에서", "트랜잭션 안에서", "한 번만"),
                        1,
                        "해설",
                        QuestionType.MCQ,
                        null,
                        new QuizEvidence(JOB, "public void cleanup()"));
        assertThat(matched(inAnswer)).isEqualTo(4L);
    }

    @Test
    void AU1_AC10_토큰을_확인할_수_없는_일반_카드는_그대로다() {
        assertThat(matched(q(1L, "LocalDate는 무엇인가?", JOB, "LocalDate.now()"))).isEqualTo(1L);
        assertThat(matched(q(1L, "근거 없는 문항", null, null))).isEqualTo(1L);
    }

    @Test
    void 이슈559_애너테이션_없는_카드는_이름_낱말이_더_맞는_연결_카드로_바꾼다() {
        // 배포 점검 실제 사례: @Transactional 롤백을 묻는 문항에 '예외 처리와 커스텀 예외' 카드가 붙었다
        String service = "src/main/java/com/x/ArticleService.java";
        List<AnalysisFile> files = List.of(file(20, service));
        List<LinkedConcept> concepts =
                List.of(
                        new LinkedConcept(7, "예외 처리와 커스텀 예외", "PUBLISHED", null, 20L),
                        new LinkedConcept(8, "트랜잭션 전파와 롤백 규칙", "PUBLISHED", null, 20L));
        GeneratedQuestion tx = q(7L, "이 메서드에서 예외가 나면 트랜잭션은 롤백되나?", service, "@Transactional");
        assertThat(QuizConceptMatcher.rematch(List.of(tx), concepts, files).get(0).conceptId())
                .isEqualTo(8L);

        GeneratedQuestion ex = q(7L, "커스텀 예외는 어디서 던지나?", service, "throw new ArticleNotFound()");
        assertThat(QuizConceptMatcher.rematch(List.of(ex), concepts, files).get(0).conceptId())
                .isEqualTo(7L);
    }

    @Test
    void 이슈559_이름_낱말은_조사를_떼고_흔한_낱말과_짧은_영문은_뺀다() {
        assertThat(QuizConceptMatcher.words("예외 처리와 커스텀 예외")).containsExactly("예외", "커스텀");
        assertThat(QuizConceptMatcher.words("트랜잭션 기본 (START TRANSACTION·COMMIT·ROLLBACK)"))
                .containsExactly("트랜잭션", "start", "transaction", "commit", "rollback");
        assertThat(QuizConceptMatcher.words("JOIN (INNER·LEFT)"))
                .containsExactly("join", "inner", "left");
        // 영문 낱말은 이름 글자 안에 든 것을 세지 않는다
        assertThat(QuizConceptMatcher.score("JOIN (INNER·LEFT)", "joined는?", "")).isZero();
        assertThat(QuizConceptMatcher.score("JOIN (INNER·LEFT)", "left join은?", "")).isEqualTo(4);
    }

    @Test
    void 이슈559_Codex_애너테이션_카드는_이름_낱말만으로_고르지_않는다() {
        // CompletableFuture 비동기 문항이 @Async를 포함하지 않는데 '@Async 비동기 실행' 카드에 붙으면 안 된다
        assertThat(
                        matched(
                                q(
                                        null,
                                        "CompletableFuture의 비동기 실행은 어떤 스레드에서 동작하나?",
                                        JOB,
                                        "CompletableFuture.runAsync(task);")))
                .isNull();
    }
}
