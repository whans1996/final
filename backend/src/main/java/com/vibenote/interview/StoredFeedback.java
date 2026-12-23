package com.vibenote.interview;

import com.vibenote.reviewplan.ReviewAction;
import java.time.LocalDate;
import java.util.List;

/**
 * {@code interview_answers.feedback} JSON (I-1b 4절). 개념 이름은 저장하지 않고 조회 때 지금 숨김이 아닌 카드만 채운다 (AC9).
 *
 * @param coveredPoints 짚은 핵심 포인트 번호 (1부터, 오름차순)
 * @param missedPoints 빠진 핵심 포인트 번호
 * @param conceptErrors 개념 오류 (0~3개)
 * @param advice 보완 방향
 * @param review 복습 추가 결과 (개념 id 오름차순, AC5)
 * @param followUpKeyPoints 꼬리 질문의 핵심 포인트 (#460 I-1). 꼬리 답을 이 포인트로 채점한다. 꼬리 질문이 없거나 옛 피드백이면 null·빈
 *     목록
 * @param followUpEvidence 꼬리 질문이 코드에서 나왔으면 그 근거 줄 (FR-1e AC57). 아니면 null
 */
public record StoredFeedback(
        List<Integer> coveredPoints,
        List<Integer> missedPoints,
        List<ConceptError> conceptErrors,
        String advice,
        List<ReviewItem> review,
        String hint,
        String followUp,
        List<String> followUpKeyPoints,
        Elements elements,
        Boolean conclusionFirst,
        ElementTips elementTips,
        InterviewEvidence followUpEvidence) {

    public StoredFeedback(
            List<Integer> coveredPoints,
            List<Integer> missedPoints,
            List<ConceptError> conceptErrors,
            String advice,
            List<ReviewItem> review,
            String hint,
            String followUp,
            List<String> followUpKeyPoints,
            Elements elements,
            Boolean conclusionFirst,
            ElementTips elementTips) {
        this(
                coveredPoints,
                missedPoints,
                conceptErrors,
                advice,
                review,
                hint,
                followUp,
                followUpKeyPoints,
                elements,
                conclusionFirst,
                elementTips,
                null);
    }

    public StoredFeedback(
            List<Integer> coveredPoints,
            List<Integer> missedPoints,
            List<ConceptError> conceptErrors,
            String advice,
            List<ReviewItem> review,
            String hint,
            String followUp,
            List<String> followUpKeyPoints) {
        this(
                coveredPoints,
                missedPoints,
                conceptErrors,
                advice,
                review,
                hint,
                followUp,
                followUpKeyPoints,
                null,
                null,
                null);
    }

    /** 답에 들어갈 3요소 (AU-1 AC44): 근거·대안 비교·결과 또는 검증. */
    public record Elements(boolean evidence, boolean alternative, boolean result) {}

    /** 빠진 요소의 한 줄 보충 예시 (들어간 요소는 null). */
    public record ElementTips(String evidence, String alternative, String result) {}

    public StoredFeedback(
            List<Integer> coveredPoints,
            List<Integer> missedPoints,
            List<ConceptError> conceptErrors,
            String advice,
            List<ReviewItem> review,
            String hint,
            String followUp) {
        this(
                coveredPoints,
                missedPoints,
                conceptErrors,
                advice,
                review,
                hint,
                followUp,
                null,
                null,
                null,
                null);
    }

    /**
     * @param quote 내 답에서 틀린 부분. 답 원문에 (공백을 하나로 본) 그대로 있을 때만 남고 아니면 null (#460 I-2)
     * @param correction 바로잡기
     * @param conceptId 관련 카드. 질문의 관련 카드가 아니면 null
     */
    public record ConceptError(String quote, String correction, Long conceptId) {}

    /**
     * @param planDate NO_CARD면 null
     */
    public record ReviewItem(long conceptId, ReviewAction action, LocalDate planDate) {}
}
