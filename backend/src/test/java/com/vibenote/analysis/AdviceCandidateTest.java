package com.vibenote.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.analysis.pipeline.Layer;
import com.vibenote.analysis.pipeline.SelectedFile;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * #470: 전역 예외 처리기 후보를 원문 LIKE 대신 저장할 때 계산한 {@code analysis_files.error_advice}로 고른다 (#462 리뷰 권장 7).
 */
class AdviceCandidateTest extends AnalysisTestSupport {

    private static final String HANDLER =
            "@RestControllerAdvice\nclass GlobalExceptionHandler {\n"
                    + "  @ExceptionHandler(Exception.class) void h() {}\n}\n";

    @Autowired AnalysisService analysisService;
    @Autowired AnalysisMapper analysisMapper;

    private long saved(String login) {
        long userId = createUser(login, "JUNIOR");
        long id = insertAnalysis(userId, "SELECTING", null, false, login);
        analysisService.saveFiles(
                id,
                List.of(
                        new SelectedFile("src/TodoController.java", Layer.CONTROLLER, "class C {}"),
                        new SelectedFile(
                                "src/GlobalExceptionHandler.java", Layer.OTHER, HANDLER, false, 1),
                        new SelectedFile(
                                "src/Note.java",
                                Layer.OTHER,
                                "// @ControllerAdvice는 주석이다\n"
                                        + "class Note { @ExceptionHandler void h() {} }",
                                false,
                                1),
                        new SelectedFile(
                                "src/Wrap.java",
                                Layer.OTHER,
                                "@ControllerAdvice\n"
                                        + "class Wrap implements ResponseBodyAdvice<Object> {}",
                                false,
                                1),
                        new SelectedFile(
                                "src/test/TestAdvice.java", Layer.TEST, HANDLER, false, null),
                        new SelectedFile("src/advice.kt", Layer.OTHER, HANDLER, false, 1)),
                0);
        return id;
    }

    private List<String> flagged(long id) {
        return jdbc.queryForList(
                "SELECT path FROM analysis_files WHERE analysis_id = ? AND error_advice ORDER BY"
                        + " id",
                String.class,
                id);
    }

    @Test
    void 이슈470_AC1_저장할_때_예외_처리기_표시를_계산한다() {
        long id = saved("i470a");

        assertThat(flagged(id)).containsExactly("src/GlobalExceptionHandler.java");
        assertThat(analysisMapper.findAdviceFiles(id))
                .extracting(AnalysisFile::getPath)
                .containsExactly("src/GlobalExceptionHandler.java");
        assertThat(analysisMapper.findApiAndFlowFiles(id))
                .extracting(AnalysisFile::getPath)
                .containsExactly("src/TodoController.java", "src/GlobalExceptionHandler.java");
    }

    @Test
    void 이슈470_AC1_두_쿼리는_원문이_아니라_표시로_고른다() {
        long id = saved("i470b");
        jdbc.update("UPDATE analysis_files SET error_advice = FALSE WHERE analysis_id = ?", id);

        assertThat(analysisMapper.findAdviceFiles(id)).isEmpty();
        assertThat(analysisMapper.findApiAndFlowFiles(id))
                .extracting(AnalysisFile::getPath)
                .containsExactly("src/TodoController.java");
    }
}
