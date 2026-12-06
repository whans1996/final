package com.vibenote.concept.note;

import com.vibenote.common.exception.ErrorResponse;
import com.vibenote.common.security.AuthUser;
import com.vibenote.concept.ConceptApiDocs;
import com.vibenote.concept.note.dto.ConceptNoteRequest;
import com.vibenote.concept.note.dto.ConceptNoteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 카드별 내 메모 (WP-13a I8). 로그인 필요, 본인 메모만 (경로에 회원 id가 없다). */
@Tag(name = ConceptApiDocs.TAG, description = ConceptApiDocs.TAG_DESCRIPTION)
@RestController
public class ConceptNoteController {

    private final ConceptNoteService noteService;

    public ConceptNoteController(ConceptNoteService noteService) {
        this.noteService = noteService;
    }

    @Operation(summary = "내 카드 메모", description = "이 카드에 남긴 내 메모. 없으면 content·updatedAt이 null이다.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 카드이거나 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/concepts/{conceptId}/note")
    public ConceptNoteResponse get(
            @Parameter(description = "카드 ID", example = "57") @PathVariable long conceptId,
            @AuthenticationPrincipal AuthUser user) {
        return noteService.get(conceptId, user.id());
    }

    @Operation(
            summary = "내 카드 메모 저장",
            description = "없으면 만들고 있으면 바꾼다. 앞뒤 공백을 뺀 1~2,000자. 메모는 나만 본다.")
    @ApiResponse(responseCode = "200", description = "저장한 메모")
    @ApiResponse(
            responseCode = "400",
            description = "내용이 비었거나 2,000자 초과 (COMMON_400, details.content)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 카드이거나 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/concepts/{conceptId}/note")
    public ConceptNoteResponse save(
            @Parameter(description = "카드 ID", example = "57") @PathVariable long conceptId,
            @Valid @RequestBody ConceptNoteRequest request,
            @AuthenticationPrincipal AuthUser user) {
        return noteService.save(conceptId, user.id(), request.content());
    }

    @Operation(summary = "내 카드 메모 삭제", description = "메모가 없어도 204다.")
    @ApiResponse(responseCode = "204", description = "삭제함")
    @ApiResponse(
            responseCode = "401",
            description = "로그인 필요 (AUTH_401)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(
            responseCode = "404",
            description = "없는 카드이거나 공개되지 않은 카드 (CONCEPT_404)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/api/concepts/{conceptId}/note")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "카드 ID", example = "57") @PathVariable long conceptId,
            @AuthenticationPrincipal AuthUser user) {
        noteService.delete(conceptId, user.id());
    }
}
