package com.vibenote.analysis.deploy;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** 실행·배포 구성 파일 하나에서 코드로 읽은 사실 (AS-1 AC5). LLM을 쓰지 않는다. */
@Schema(description = "실행·배포 구성 파일")
public record DeployConfig(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 ID", example = "101")
                long fileId,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일 경로",
                        example = "Dockerfile")
                String path,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "DOCKERFILE, COMPOSE(Docker Compose), WORKFLOW(GitHub Actions)",
                        example = "DOCKERFILE")
                Kind kind,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "파일에 적힌 사실 (줄 순서). 해석하지 못했으면 빈 목록")
                List<Fact> facts) {

    /** 사실 하나와 그것이 적힌 줄. */
    @Schema(name = "DeployFact", description = "실행·배포 구성의 사실 하나")
    public record Fact(
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "무엇인지",
                            example = "실행 이미지")
                    String label,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "파일에 적힌 값",
                            example = "eclipse-temurin:21-jre")
                    String value,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "적힌 줄 (1부터)",
                            example = "6")
                    int line) {}

    /** 구성 파일의 종류. 경로만으로 정한다. */
    public enum Kind {
        DOCKERFILE,
        COMPOSE,
        WORKFLOW;

        private static final Pattern DOCKERFILE_NAME =
                Pattern.compile(
                        "(?:dockerfile|containerfile)(?:\\.(?!(?:java|js|mjs|ts|tsx|jsx|vue|md)$)[\\w-]+)?"
                            + "|[\\w.-]+\\.dockerfile");
        private static final Pattern COMPOSE_NAME =
                Pattern.compile("(?:docker-)?compose(?:[.-][\\w.-]+)?\\.ya?ml");
        private static final Pattern WORKFLOW_PATH =
                Pattern.compile("\\.github/workflows/[^/]+\\.ya?ml");

        /** 실행·배포 구성 파일이 아니면 null. */
        public static Kind of(String path) {
            String lower = path.toLowerCase(Locale.ROOT);
            String name = lower.substring(lower.lastIndexOf('/') + 1);
            if (DOCKERFILE_NAME.matcher(name).matches()) {
                return DOCKERFILE;
            }
            if (COMPOSE_NAME.matcher(name).matches()) {
                return COMPOSE;
            }
            return WORKFLOW_PATH.matcher(lower).matches() ? WORKFLOW : null;
        }
    }
}
