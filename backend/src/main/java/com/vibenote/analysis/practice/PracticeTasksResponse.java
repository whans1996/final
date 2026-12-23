package com.vibenote.analysis.practice;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** UX-7 AC89 "실무 수준으로 고쳐 보기" 과제 목록. 규칙으로 찾고 AI를 쓰지 않는다. */
@Schema(description = "실무 수준으로 고쳐 보기 과제 (규칙 기반, 최대 3개)")
public record PracticeTasksResponse(
        @ArraySchema(
                        arraySchema =
                                @Schema(
                                        requiredMode = Schema.RequiredMode.REQUIRED,
                                        description = "과제 (중요한 규칙 먼저, 규칙마다 하나가 원칙. 못 찾으면 빈 배열)"))
                List<Task> tasks) {

    static PracticeTasksResponse from(List<PracticeRules.Finding> findings) {
        return new PracticeTasksResponse(findings.stream().map(Task::from).toList());
    }

    @Schema(description = "과제 하나. 비밀값 규칙이면 값은 주지 않고 줄 번호만 준다")
    public record Task(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "규칙",
                            example = "FIELD_INJECTION",
                            allowableValues = {
                                "HARDCODED_SECRET",
                                "MYBATIS_RAW_PARAM",
                                "EMPTY_CATCH",
                                "TRANSACTIONAL_SELF_CALL",
                                "FIELD_INJECTION",
                                "TEST_WITHOUT_ASSERT",
                                "SYSTEM_OUT",
                                "CONSOLE_LOG",
                                "SELECT_STAR"
                            })
                    String rule,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "과제 제목",
                            example = "필드 주입을 생성자 주입으로 바꿔 보기")
                    String title,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "왜 고치는지 (입문자용 한 문장)",
                            example = "필드에 @Autowired를 붙이면 테스트에서 가짜 객체를 넣기 어려워요.")
                    String why,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "어떻게 고치는지 힌트",
                            example = "필드를 private final로 바꾸고 생성자 매개변수로 받아 보세요.")
                    String fixHint,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "근거 파일 ID (analysis_files.id, 선정 파일)",
                            example = "101")
                    long fileId,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "근거 파일 경로",
                            example = "src/main/java/com/example/todo/TodoController.java")
                    String path,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "근거 시작 줄 (1부터)",
                            example = "12")
                    int startLine,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "근거 끝 줄",
                            example = "13")
                    int endLine) {

        static Task from(PracticeRules.Finding f) {
            return new Task(
                    f.rule().name(),
                    f.rule().title(),
                    f.rule().why(),
                    f.rule().fixHint(),
                    f.fileId(),
                    f.path(),
                    f.startLine(),
                    f.endLine());
        }
    }
}
