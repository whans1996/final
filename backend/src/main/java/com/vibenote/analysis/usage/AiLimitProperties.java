package com.vibenote.analysis.usage;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * AI 기능별 하루 한도 ({@code ai-limits.*}, F-28a 3.1절). 분석 한도는 기존 {@code analysis.daily-limit}에 둔다.
 *
 * @param interviewFeedback 면접 답 피드백 하루 한도 (FAILED 제외)
 * @param fileExplanation 요청 시 파일 설명 하루 한도 (FAILED 제외, F-28b)
 * @param wrongExplanation 오답 해설 하루 한도 (F-31이 쓴다)
 * @param exemptEmails 한도를 {@code exemptLimit}으로 늘리는 시연 계정 이메일 (대소문자·앞뒤 공백 무시)
 * @param exemptLimit 시연 계정의 종류별 하루 한도
 */
@ConfigurationProperties("ai-limits")
public record AiLimitProperties(
        @DefaultValue("10") int interviewFeedback,
        @DefaultValue("20") int fileExplanation,
        @DefaultValue("20") int wrongExplanation,
        @DefaultValue List<String> exemptEmails,
        @DefaultValue("100") int exemptLimit) {}
