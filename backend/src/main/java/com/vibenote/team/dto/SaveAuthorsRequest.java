package com.vibenote.team.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 만든 사람 확인·수정 저장 (FR-1h AC93). 보낸 파일만 바꾸고 확정으로 둔다. */
@Schema(description = "만든 사람 저장 요청")
public record SaveAuthorsRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "파일 1~30개")
                List<SaveFileAuthorsRequest> files) {}
