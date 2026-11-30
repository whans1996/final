package com.vibenote.analysis.version;

import java.util.List;
import java.util.Set;

/**
 * 개념 추출 LLM을 부르기 전에 읽어 둔 기준 분석의 연결 (P-1b AC4·AC6). 추출을 기다리는 동안 기준 분석이 삭제돼도(F-19가 연결을 지운다) 이 내용으로
 * 복사하고 새 개념을 판정한다.
 *
 * @param links 이번 분석의 안 바뀐 선별 파일(같은 경로·해시)을 가리키게 바꾼 기준 연결. 파일 id·개념 id 오름차순
 * @param conceptIds 기준 분석에 연결된 개념 전체 ({@code new_in_version} 판정)
 */
public record BaseLinks(List<CopiedLink> links, Set<Long> conceptIds) {

    /** 이번 분석 파일 id로 바꾼 기준 연결 하나. */
    public record CopiedLink(long conceptId, long fileId, String lineHint, String contextNote) {}
}
