package com.vibenote.analysis.structure;

import com.vibenote.analysis.flow.FileSymbol;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 파일의 함수·메서드 선언 목록 (WP-5 AC16). */
@Schema(description = "파일의 함수·메서드 선언 목록")
public record FileSymbolsResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "줄 순서, 최대 200개. 지원하지 않는 파일(XML·SQL 등)은 빈 배열")
                List<FileSymbol> symbols) {}
