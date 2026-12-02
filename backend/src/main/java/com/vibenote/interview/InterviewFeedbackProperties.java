package com.vibenote.interview;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 면접 답변 피드백 설정 ({@code interview.feedback.*}, I-1b 5절).
 *
 * @param answerMinChars 앞뒤 공백을 뗀 답의 최소 글자 수 (AC6)
 * @param answerMaxChars 답의 최대 글자 수 ({@code interview_answers.answer} 열 길이, AC6)
 * @param evidenceContextLines 근거 줄 범위 앞뒤로 더 넣는 줄 수 (AC2)
 * @param evidenceMaxLines 근거 하나에서 넣는 줄 수 상한 (AC2)
 * @param evidenceMaxChars 근거 코드 합계 상한. 첫 근거는 항상 넣는다 (AC2)
 */
@ConfigurationProperties("interview.feedback")
public record InterviewFeedbackProperties(
        @DefaultValue("10") int answerMinChars,
        @DefaultValue("2000") int answerMaxChars,
        @DefaultValue("2") int evidenceContextLines,
        @DefaultValue("60") int evidenceMaxLines,
        @DefaultValue("6000") int evidenceMaxChars) {}
