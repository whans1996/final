package com.vibenote.analysis.flow;

import io.swagger.v3.oas.annotations.media.Schema;

/** 파일 안 함수·메서드 선언 하나 (WP-5 AC16, 코드 지도 메서드 단계). */
@Schema(description = "파일 안 함수·메서드 선언")
public record FileSymbol(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "이름", example = "create")
                String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "종류", example = "METHOD")
                Kind kind,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "선언 이름 줄 (1부터)",
                        example = "40")
                int startLine,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "본문 끝 줄 (본문이 없으면 startLine)",
                        example = "52")
                int endLine) {

    /** Java 메서드·JS 클래스·객체 메서드는 METHOD, 생성자는 CONSTRUCTOR, JS 함수 선언·화살표 함수는 FUNCTION. */
    public enum Kind {
        METHOD,
        CONSTRUCTOR,
        FUNCTION
    }
}
