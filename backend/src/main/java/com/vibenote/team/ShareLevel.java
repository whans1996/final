package com.vibenote.team;

/**
 * 팀원에게 보이는 내 퀴즈 결과 수준 (WP-1 T1, 결정 14). 팀마다 본인이 고르고 기본은 {@link #SUMMARY}다. 닉네임·역할·담당 폴더는 수준과 관계없이
 * 보인다.
 */
public enum ShareLevel {
    /** 내 기준 분석·최근 풀이·레이어별 결과가 팀원에게 보인다. */
    DETAIL,
    /** 내 결과는 팀 합계에만 들어가고 개인 값은 보이지 않는다. */
    SUMMARY,
    /** 팀 합계에서도 빠진다. */
    HIDDEN;

    /** 이 수준의 멤버 결과를 팀 합계에 넣는지. */
    public boolean countsInTeam() {
        return this != HIDDEN;
    }
}
