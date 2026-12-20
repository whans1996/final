package com.vibenote.analysis.flow.unit.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 흐름 하나의 내 진행 (UX-8a AC13). 비회원은 모두 false·0. */
@Schema(description = "흐름 단원 내 진행")
public record FlowUnitProgress(
        @Schema(description = "따라 읽음 표시가 있음") boolean read,
        @Schema(description = "확인 문항마다 내 마지막 답이 정답 (문항 0개면 true)") boolean checked,
        @Schema(description = "통과한 내 말로 설명이 하나라도 있음") boolean explained,
        @Schema(description = "이 흐름 면접 질문에 낸 답(DONE) 수", example = "1") int interviewAnswered) {

    public static final FlowUnitProgress NONE = new FlowUnitProgress(false, false, false, 0);

    /** READ → CHECK → EXPLAIN → INTERVIEW → DONE 중 처음 안 끝난 것. */
    public String nextStage() {
        if (!read) {
            return "READ";
        }
        if (!checked) {
            return "CHECK";
        }
        if (!explained) {
            return "EXPLAIN";
        }
        return interviewAnswered < 1 ? "INTERVIEW" : "DONE";
    }
}
