package com.vibenote.analysis.selfexplain;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 파일 하나를 내 말로 쓴 설명 (AX-1 AC35). 길이·근거 칩은 서비스가 본다 (AC37). */
@Schema(description = "파일 단위 내 말로 설명 요청")
public record FileSelfExplanationRequest(
        @Schema(
                        description = "파일이 하는 일을 내 말로 쓴 설명 (앞뒤 공백을 뺀 30~1000자)",
                        example = "TodoController는 /api/todos 요청을 받아 서비스에 넘기고 결과를 JSON으로 돌려준다.")
                String text,
        @Schema(nullable = true, description = "근거로 넣은 코드 줄 범위 (0~5개, 파일 줄 수 안)")
                List<LineRange> citedLines) {}
