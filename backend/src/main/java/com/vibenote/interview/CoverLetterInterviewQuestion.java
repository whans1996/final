package com.vibenote.interview;

import java.util.List;

/**
 * 자소서 문장에서 만든 면접 질문 하나 (FR-1f AC67). 묶음 번호는 0이고 다시 만들기·보관 대상이 아니다 (흐름 면접 질문과 같은 방식). 범주는
 * TECH_CHOICE, 유형은 비워 범주 기본이다.
 *
 * @param no 면접 안 번호 (저장 때 매긴다)
 * @param coverLetterId 자소서 검증 기록 ID
 * @param sentenceNo 질문이 나온 자소서 문장 번호 (1부터)
 * @param evidence 그 문장의 코드 근거 0~3곳
 * @param conceptIds 그 문장의 관련 카드 0~3개
 */
public record CoverLetterInterviewQuestion(
        int no,
        long coverLetterId,
        int sentenceNo,
        String question,
        List<String> keyPoints,
        List<InterviewEvidence> evidence,
        List<Long> conceptIds) {

    CoverLetterInterviewQuestion withNo(int value) {
        return new CoverLetterInterviewQuestion(
                value, coverLetterId, sentenceNo, question, keyPoints, evidence, conceptIds);
    }
}
