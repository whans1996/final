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
 * @param recommendation 추천 이유 LLM 호출 하루 한도 (WP-4 AC3, 성공·실패 모두 센다)
 * @param coverLetter 자소서 확인 하루 한도 (WP-9 AC8, CHECK·MATERIAL 합, FAILED 제외)
 * @param selfExplanation 내 말로 설명하기 피드백 하루 한도 (WP-7 AC33, FAILED 제외)
 * @param qa 코드 질문 하루 한도 (WP-11 AC25, LLM 실패 제외)
 * @param flow 실행 흐름 생성·다시 시도 하루 한도 (#458, 지금 FAILED인 흐름 제외·지운 흐름 포함)
 * @param exemptUserIds 한도를 {@code exemptLimit}으로 늘리는 시연 계정 회원 ID (WP-2 AC16, R17). 이메일 문자열은 가입만으로
 *     같은 값을 가질 수 있어 쓰지 않는다. 숫자가 아닌 값이 있으면 기동하지 않는다
 * @param exemptLimit 시연 계정의 종류별 하루 한도
 */
@ConfigurationProperties("ai-limits")
public record AiLimitProperties(
        @DefaultValue("10") int interviewFeedback,
        @DefaultValue("20") int fileExplanation,
        @DefaultValue("20") int wrongExplanation,
        @DefaultValue("20") int recommendation,
        @DefaultValue("5") int coverLetter,
        @DefaultValue("20") int selfExplanation,
        @DefaultValue("20") int qa,
        @DefaultValue("20") int flow,
        @DefaultValue List<Long> exemptUserIds,
        @DefaultValue("100") int exemptLimit) {}
