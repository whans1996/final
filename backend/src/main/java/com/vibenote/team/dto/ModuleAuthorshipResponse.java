package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 모듈 하나의 작성 × 이해 (FR-1h AC95·AC96). 설명할 수 있는 사람은 수만 준다. */
@Schema(description = "모듈 작성 × 이해")
public record ModuleAuthorshipResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        example = "backend/src/main/java/com/demo/auth")
                String module,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "만든 팀원 수 (짝지은 팀원 기준)",
                        example = "1")
                int authorCount,
        @Schema(
                        nullable = true,
                        description = "설명할 수 있는 팀원 수. 합계로 한 명의 값을 알아낼 수 있으면 null",
                        example = "1")
                Integer explainerCount,
        @Schema(
                        nullable = true,
                        description =
                                "설명할 수 있는 사람이 모두 만든 사람 (만든 사람만 아는 모듈). 만든 사람 이름과 함께 보면 합계만 공개한 팀원 한"
                                        + " 명의 이해 여부가 드러나는 경우 null",
                        example = "true")
                Boolean onlyAuthorsKnow,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "설명할 수 있는 사람이 한 명뿐 (발표 버스 팩터 1)",
                        example = "true")
                boolean busFactorOne,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "격차 카드를 보일 모듈 (만든 사람만 앎·버스 팩터 1·아무도 설명 못 함)",
                        example = "true")
                boolean gap,
        @Schema(nullable = true, description = "이 모듈을 지나는 내 흐름 단원 (\"이 흐름 단원 배정\")")
                SuggestedFlowUnitResponse suggestedFlowUnit,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "나를 뺀 만든 팀원 ID (\"만든 사람에게 질문\" 받는 사람 후보)")
                List<Long> askUserIds) {}
