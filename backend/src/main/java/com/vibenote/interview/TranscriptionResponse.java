package com.vibenote.interview;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 받아쓰기 결과 (FR-1e AC59). 화면은 이 글을 고칠 수 있는 글 상자에 넣고, 보내면 일반 답과 같은 피드백을 탄다 (AC60).
 *
 * @param text 받아쓴 글
 * @param durationSeconds 녹음 길이(초). 공급자가 알려 준 값, 없으면 브라우저가 잰 값, 둘 다 없으면 null
 * @param sample 연습용 mock이라 실제 녹음이 아닌 예시 글이면 true
 */
@Schema(description = "받아쓰기 결과 (FR-1e)")
public record TranscriptionResponse(
        @Schema(description = "받아쓴 글", example = "TodoController가 요청을 받아 TodoService에 넘깁니다.")
                String text,
        @Schema(
                        description = "녹음 길이(초). 공급자 값 우선, 없으면 브라우저가 잰 값",
                        example = "42.5",
                        nullable = true)
                Double durationSeconds,
        @Schema(
                        description = "녹음을 실제로 받아쓰지 않은 예시 글이면 true (연습용 mock 서버). 화면이 알린다",
                        example = "false")
                boolean sample) {}
