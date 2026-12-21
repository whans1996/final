package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 선택 단원 만들기 (FR-1d AC46). fileIds와 modulePath 중 하나만 보낸다. */
@Schema(description = "선택 단원 만들기 요청. fileIds(1~5개)와 modulePath 중 하나만 보낸다")
public record FlowUnitCustomRequest(
        @Schema(
                        nullable = true,
                        description = "고른 파일 ID 1~5개 (같은 ID는 하나로 센다)",
                        example = "[101, 102, 103]")
                List<Long> fileIds,
        @Schema(
                        nullable = true,
                        maxLength = FlowUnitCustomRequest.MODULE_PATH_MAX,
                        description = "고른 모듈(폴더) 경로. 그 아래 파일을 선별·중요도 순으로 최대 5개 고른다. 파일 경로면 그 파일 하나",
                        example = "backend/src/main/java/com/example/todo/service")
                String modulePath) {

    public static final int MODULE_PATH_MAX = 500;
}
