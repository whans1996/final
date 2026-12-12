package com.vibenote.analysis.concept;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 분석의 개념 목록 (F-08 AC7). 페이지가 아니다. AI 연결은 최대 15개이고 주인이 직접 연결한 카드가 더해질 수 있다 (WP-7 AC28). */
@Schema(description = "분석에 연결된 개념 카드")
public record AnalysisConceptsResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "공개(PUBLISHED) 카드. 파일이 있는 것 먼저 파일 ID 순, 그다음 카드 ID 순")
                List<AnalysisConceptItem> items,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "관리자 검수를 기다리는 새 개념(AI 초안) 수",
                        example = "1")
                int pendingCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "주인이 숨긴 공개 카드 연결 (되살리기용, WP-7 AC28). 주인이 아니면 빈 배열")
                List<HiddenConceptItem> hiddenConcepts) {}
