package com.vibenote.concept.note.dto;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.concept.note.domain.ConceptNote;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** 내 메모 (WP-13a AC5). 메모가 없으면 두 필드가 모두 null이다. */
@Schema(description = "카드 메모")
public record ConceptNoteResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "메모 내용. 없으면 null",
                        example = "Base64는 암호화가 아니다. JWT 가운데 부분도 디코딩하면 다 보인다.")
                String content,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        nullable = true,
                        description = "마지막으로 고친 시각 (Asia/Seoul). 없으면 null",
                        example = "2026-12-07T14:03:00+09:00")
                OffsetDateTime updatedAt) {

    public static final ConceptNoteResponse EMPTY = new ConceptNoteResponse(null, null);

    public static ConceptNoteResponse from(ConceptNote note) {
        return note == null ? EMPTY : new ConceptNoteResponse(note.content(), offset(note));
    }

    private static OffsetDateTime offset(ConceptNote note) {
        return note.updatedAt() == null
                ? null
                : note.updatedAt().atZone(ClockConfig.ZONE).toOffsetDateTime();
    }
}
