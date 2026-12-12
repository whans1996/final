package com.vibenote.concept.note.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 내 메모 저장 요청 (WP-13a AC5·AC6). 앞뒤 공백을 뺀 뒤 검증하고 저장한다. */
@Schema(description = "카드 메모 저장 요청")
public record ConceptNoteRequest(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "메모 (앞뒤 공백을 뺀 뒤 1~2,000자, 나만 봄)",
                        example = "Base64는 암호화가 아니다. JWT 가운데 부분도 디코딩하면 다 보인다.")
                @NotBlank(message = "메모 내용을 입력하세요.")
                @Size(max = 2000, message = "메모는 2,000자 이하로 입력하세요.")
                String content) {

    public ConceptNoteRequest {
        content = content == null ? null : content.strip();
    }
}
