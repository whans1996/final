package com.vibenote.common.og;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 공유 미리보기 봇용 OG HTML (docs/specs/WP-12b-shell.md 3절, R11). 봇용 HTML이라 공통 JSON 응답 형식을 쓰지 않는다
 * (docs/conventions.md 응답 형식 예외). 볼 수 없는 대상도 에러 없이 사이트 기본 HTML(200)이다.
 */
@RestController
@RequestMapping("/api/og")
@Tag(name = "공유 미리보기", description = "카카오톡·슬랙 등 미리보기 봇에게 주는 OG 메타 HTML (Caddy가 봇 요청만 보낸다)")
@SecurityRequirements
public class OgController {

    private static final MediaType HTML_UTF8 =
            new MediaType("text", "html", java.nio.charset.StandardCharsets.UTF_8);

    /** spec 3절 그대로의 값 (Spring CacheControl은 "max-age=300, public" 순서로 쓴다). */
    private static final String CACHE = "public, max-age=300";

    private final OgPageService pages;

    public OgController(OgPageService pages) {
        this.pages = pages;
    }

    @GetMapping("/site")
    @Operation(summary = "사이트 기본 OG HTML")
    @ApiResponse(
            responseCode = "200",
            description = "사이트 기본 메타",
            content = @Content(mediaType = "text/html", schema = @Schema(type = "string")))
    public ResponseEntity<String> site() {
        return html(pages.site());
    }

    @GetMapping("/analyses/{id}")
    @Operation(
            summary = "공개 분석 OG HTML",
            description = "비회원이 볼 수 있는 공개 분석만 채운다. 그 밖(비공개·삭제·없음·진행 중)은 사이트 기본 메타")
    @ApiResponse(
            responseCode = "200",
            description = "분석 제목·개요 요약 메타, 또는 사이트 기본 메타",
            content = @Content(mediaType = "text/html", schema = @Schema(type = "string")))
    public ResponseEntity<String> analysis(
            @Parameter(description = "분석 ID (숫자가 아니면 사이트 기본)", example = "12") @PathVariable
                    String id) {
        return html(pages.analysis(id));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "프로필 OG HTML", description = "닉네임·소개만 쓴다. 탈퇴·없는 회원은 사이트 기본 메타")
    @ApiResponse(
            responseCode = "200",
            description = "닉네임·소개 메타, 또는 사이트 기본 메타",
            content = @Content(mediaType = "text/html", schema = @Schema(type = "string")))
    public ResponseEntity<String> user(
            @Parameter(description = "회원 ID (숫자가 아니면 사이트 기본)", example = "3") @PathVariable
                    String id) {
        return html(pages.user(id));
    }

    private static ResponseEntity<String> html(String body) {
        return ResponseEntity.ok()
                .contentType(HTML_UTF8)
                .header(HttpHeaders.CACHE_CONTROL, CACHE)
                .body(body);
    }
}
