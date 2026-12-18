package com.vibenote.analysis.concept;

/**
 * 개념 보강(AX-1 AC28)이 찾은 연결 하나. 근거 파일·줄은 실존을 확인한 것이다.
 *
 * @param lineHint {@code L12} 꼴
 */
public record ExpandedLink(long conceptId, long fileId, String lineHint, String contextNote) {}
