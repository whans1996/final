package com.vibenote.concept.ncs.sync;

import com.vibenote.common.AdminApiDocs;
import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.concept.ncs.sync.dto.NcsSyncResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 관리자 NCS 능력단위 동기화 (K-2a AC10~AC12). {@code /api/admin/**}은 ADMIN만 (SecurityConfig). */
@Tag(name = AdminApiDocs.TAG, description = AdminApiDocs.TAG_DESCRIPTION)
@RestController
@RequestMapping("/api/admin/ncs-units")
public class AdminNcsSyncController {

    private final NcsSyncService ncsSyncService;

    public AdminNcsSyncController(NcsSyncService ncsSyncService) {
        this.ncsSyncService = ncsSyncService;
    }

    @Operation(
            summary = "NCS 능력단위 동기화",
            description =
                    "서버가 공공데이터포털 NCS 상세 API(한국산업인력공단)를 쪽마다 불러 개발 6종 세분류·구버전 제외로 거른 뒤 upsert한다."
                            + " 스냅샷에 없던 능력단위도 들어가고 기존 능력단위는 지우지 않는다(카드 연결 보존). 받다가 실패하면 DB는"
                            + " 바뀌지 않는다.")
    @ApiResponse(responseCode = "200", description = "동기화 성공")
    @ApiResponse(
            responseCode = "401",
            description = "비로그인 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "403",
            description = "ADMIN이 아님 (AUTH_403)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "502",
            description = "공공데이터 API 오류·시간 초과·응답 형식 이상 (NCS_002)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "503",
            description = "서버에 공공데이터 인증키가 없음 (NCS_001)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/sync")
    public NcsSyncResponse sync() {
        return ncsSyncService.sync();
    }
}
