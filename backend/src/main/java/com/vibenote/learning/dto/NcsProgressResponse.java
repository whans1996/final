package com.vibenote.learning.dto;

import com.vibenote.learning.domain.NcsProgressRow;
import io.swagger.v3.oas.annotations.media.Schema;

/** 내가 만난 능력단위 하나의 학습 진척 (K-2b AC1). 공개 카드만 센다. */
@Schema(description = "능력단위별 내 학습 진척")
public record NcsProgressResponse(
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 능력단위 코드",
                        example = "2001020225_23v6")
                String code,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "능력단위 이름",
                        example = "화면 구현")
                String name,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "NCS 수준 1~8",
                        example = "3")
                int level,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "세분류",
                        example = "응용SW엔지니어링")
                String subClass,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "연결된 공개 카드 수",
                        example = "24")
                long conceptCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그중 학습함인 카드 수",
                        example = "2")
                long learnedCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "그중 읽음인 카드 수",
                        example = "1")
                long readCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "오답 노트에 있는 이 능력단위 카드의 문항 수",
                        example = "3")
                long wrongNoteCount,
        @Schema(
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        description = "진척(%, 정수) = 학습함 ÷ 연결 카드",
                        example = "8")
                int progress) {

    public static NcsProgressResponse from(NcsProgressRow row) {
        int progress =
                row.conceptCount() == 0
                        ? 0
                        : (int) Math.round(row.learnedCount() * 100.0 / row.conceptCount());
        return new NcsProgressResponse(
                row.code(),
                row.name(),
                row.level(),
                row.subClass(),
                row.conceptCount(),
                row.learnedCount(),
                row.readCount(),
                row.wrongNoteCount(),
                progress);
    }
}
