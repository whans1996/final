package com.vibenote.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/**
 * 한 글의 댓글 목록 (F-18 AC1·AC2). 페이지 없이 가장 최근 200개를, 최상위 댓글 작성순 + 각 최상위 바로 뒤에 그 답글 작성순으로 (WP-13b AC11).
 * total은 자리표시를 뺀 댓글 수로 글의 commentCount와 같다 (#208, WP-13b AC10).
 */
@Schema(description = "댓글 목록")
public record CommentListResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description =
                                "가장 최근 200개를 최상위 작성순, 각 최상위 바로 뒤에 그 답글 작성순으로 늘어놓은 평평한 목록 (자리표시 포함)")
                List<CommentResponse> items,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그 글의 댓글 수 (자리표시 제외). items 중 자리표시가 아닌 수보다 크면 오래된 댓글은 빠진 것",
                        example = "2")
                long total) {}
