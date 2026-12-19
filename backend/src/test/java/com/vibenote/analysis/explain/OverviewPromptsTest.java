package com.vibenote.analysis.explain;

import static com.vibenote.analysis.explain.ApiDetectorTest.file;
import static org.assertj.core.api.Assertions.assertThat;

import com.vibenote.analysis.domain.AnalysisFile;
import com.vibenote.common.Level;
import com.vibenote.llm.LlmStage;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** AU-1 AC13 개요 입력의 기능 단서와 개요 프롬프트 규칙. */
class OverviewPromptsTest {

    private static final String JAVA = "backend/src/main/java/com/x/";

    @Test
    void AU1_AC13_기능_단서에_API_묶음_상위_5개와_폴더_패키지_진입점이_들어간다() {
        List<AnalysisFile> index =
                List.of(
                        file(1, JAVA + "App.java", "config", "@SpringBootApplication class App {}"),
                        file(2, JAVA + "analysis/AnalysisController.java", "controller", "c"),
                        file(3, JAVA + "analysis/AnalysisService.java", "service", "s"),
                        file(4, JAVA + "quiz/QuizController.java", "controller", "c"),
                        file(5, "frontend/src/main.js", "js", "createApp(App)"),
                        file(6, "frontend/src/views/Home.vue", "vue", "<template/>"));
        List<ApiEndpoint> apis =
                List.of(
                        new ApiEndpoint("GET", "/api/analyses", 2L),
                        new ApiEndpoint("POST", "/api/analyses", 2L),
                        new ApiEndpoint("GET", "/api/analyses/{id}/structure", 2L),
                        new ApiEndpoint("GET", "/api/quizzes/{id}", 4L),
                        new ApiEndpoint("GET", "/api/v1/users/me", 4L));

        List<String> hints = ExplainPrompts.featureHints(index, apis);

        assertThat(hints)
                .contains(
                        "API 묶음(상위 5): /api/analyses 3개, /api/quizzes 1개, /api/v1/users 1개",
                        "최상위 폴더: backend 4개 파일, frontend 2개 파일",
                        "주요 Java 패키지: analysis 2개, quiz 1개",
                        "실행 진입점: " + JAVA + "App.java, frontend/src/main.js");
        String input = ExplainPrompts.overviewInput(index, index, apis, 24000, 4000).buildSummary();
        assertThat(input).startsWith("API 묶음(상위 5): ");
    }

    @Test
    void AU1_AC13_진입점이_없고_starter_autoconfigure_samples_폴더가_있으면_라이브러리_단서를_준다() {
        List<AnalysisFile> index =
                List.of(
                        file(
                                1,
                                "core/src/main/java/io/lib/Client.java",
                                "other",
                                "class Client {}"),
                        file(2, "lib-spring-boot-starter/pom.xml", "config", "<project/>"),
                        file(
                                3,
                                "lib-autoconfigure/src/main/java/io/lib/Auto.java",
                                "config",
                                "class Auto {}"),
                        file(4, "samples/demo/Demo.java", "other", "class Demo {}"));

        List<String> hints = ExplainPrompts.featureHints(index, List.of());

        assertThat(hints)
                .contains(
                        "실행 진입점: 없음 (main·앱 시작 파일이 없으면 라이브러리일 수 있음)",
                        "라이브러리·예제 폴더: lib-autoconfigure, lib-spring-boot-starter, samples");
        assertThat(hints).noneMatch(l -> l.startsWith("API 묶음"));
    }

    @ParameterizedTest
    @EnumSource(Level.class)
    void AU1_AC13_개요_프롬프트에_기능_이름_라이브러리_샘플_규칙이_있다(Level level) {
        String prompt =
                new PromptTemplates()
                        .render(
                                LlmStage.OVERVIEW,
                                level,
                                Map.of(
                                        "projectName", "p",
                                        "stack", "웹 프로젝트",
                                        "userFocus", "",
                                        "buildSummary", "b",
                                        "readme", "r",
                                        "fileTree", "t",
                                        "apis", "a",
                                        "sources", "s"));

        assertThat(prompt)
                .contains("이 저장소가 무슨 기능을 하는지")
                .contains("라이브러리**로 설명한다")
                .contains("샘플 앱을 프로젝트 본체로 설명하지 않는다");
    }
}
