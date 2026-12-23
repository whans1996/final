package com.vibenote.concept.myquestion;

import com.vibenote.concept.dto.MyQuestionItem;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 카드 하나의 내 문항 (WP-7 AC13). 만든 순. */
@Schema(description = "내 문항 목록")
public record MyQuestionListResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "내 문항 (만든 순, 카드마다 20개까지)")
                List<MyQuestionItem> items) {}
