package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.Schema;

/** 내가 고친 소개 스크립트 (WP-9 AC32, I7). 길이는 앞뒤 공백을 뗀 뒤 서비스가 검사한다. */
@Schema(description = "내가 고친 소개 스크립트")
public record PitchScriptRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "30초 소개 (1~600자)",
                        example = "할 일 앱의 등록·조회 API를 만들었습니다.")
                String shortScript,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "2분 소개 (1~3,000자)",
                        example = "할 일 앱은 Spring Boot로 만든 백엔드입니다. …")
                String longScript) {}
