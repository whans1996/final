package com.vibenote.analysis.qa;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 서랍이 묻기 패널에 넘기는 맥락 (FR-1 0.2절 {@code drawerContext}, FR-1c AC28). 모두 선택이다. 파일·줄은 질문에 붙인 파일과 같게
 * 다루고(요청 {@code fileId}가 없을 때), 흐름 단계는 그 단계 코드 조각을 검색 결과 앞에 넣는다. 질문 행 {@code context} JSON에 그대로
 * 남는다.
 */
@Schema(description = "서랍 맥락 (지금 방·고른 파일·줄·노드·흐름 단계·문항·개념)")
public record QaContext(
        @Schema(description = "지금 방", nullable = true) QaRoom room,
        @Schema(description = "지도에서 고른 파일 ID", example = "4120", nullable = true) Long fileId,
        @Schema(description = "고른 줄 시작 (1부터)", example = "42", nullable = true) Integer startLine,
        @Schema(description = "고른 줄 끝 (포함)", example = "60", nullable = true) Integer endLine,
        @Schema(description = "지도 노드 (모듈·층·API)", example = "module:order", nullable = true)
                String nodeId,
        @Schema(description = "배우기 방 지금 흐름 단원 ID", example = "12", nullable = true) Long flowUnitId,
        @Schema(description = "흐름 단원의 지금 단계 order (1부터)", example = "2", nullable = true)
                Integer stepOrder,
        @Schema(description = "배우기 방에서 풀고 있는 문항 ID", example = "301", nullable = true)
                Long quizQuestionId,
        @Schema(description = "서랍에 연 개념 카드 ID", example = "15", nullable = true) Long conceptId,
        @Schema(description = "답 대신 힌트로 되묻기 (UX-18). true면 정답을 바로 말하지 않는다", nullable = true)
                Boolean hint) {

    static final int NODE_ID_MAX = 100;

    /** 푸는 문항을 뺀 맥락. 코치로 답하지 않은 질문(문항을 못 찾음·풀 수 없는 회원)은 이 값으로 저장해 화면이 힌트 모드로 보이지 않게 한다. */
    QaContext withoutQuiz() {
        return new QaContext(
                room,
                fileId,
                startLine,
                endLine,
                nodeId,
                flowUnitId,
                stepOrder,
                null,
                conceptId,
                hint);
    }

    /** 노드 이름이 너무 길면 자른다 (저장용, 검색에는 쓰지 않는다). */
    QaContext normalized() {
        String node =
                nodeId == null || nodeId.isBlank()
                        ? null
                        : nodeId.strip().length() > NODE_ID_MAX
                                ? nodeId.strip().substring(0, NODE_ID_MAX)
                                : nodeId.strip();
        return new QaContext(
                room,
                fileId,
                startLine,
                endLine,
                node,
                flowUnitId,
                stepOrder,
                quizQuestionId,
                conceptId,
                hint);
    }
}
