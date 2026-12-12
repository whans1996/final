package com.vibenote.analysis.flow.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 웹 바깥 층 단계 하나 (W-1 3절). 글(제목·설명)은 화면의 고정 템플릿이라 응답에 없다. */
@Schema(description = "웹 바깥 층 단계 (코드 근거가 있을 때만)")
public record WebStep(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "단계 종류. 화면이 이 값으로 고정 템플릿 글을 고른다",
                        example = "DISPATCHER")
                WebStepKey key,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "코드 근거 (1~3개)")
                List<WebEvidence> evidence,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "evidence에 싣지 못한 근거 수",
                        example = "0")
                int moreEvidence,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "연결한 개념 카드 (0~2개)")
                List<WebConcept> concepts) {}
