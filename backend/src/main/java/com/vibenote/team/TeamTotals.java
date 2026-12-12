package com.vibenote.team;

import java.util.Collection;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/**
 * 팀 합계 역산 막기 (#454, 12-11 D6). 팀 합계에서 보는 사람 본인과 DETAIL 멤버(값이 보임)를 빼면 SUMMARY 멤버 한 명만 남을 때, 합계에서 보이는
 * 값을 빼면 그 멤버의 개인 값이 나온다. 그때만 합계를 숨긴다. HIDDEN 멤버는 합계에 들지 않아 세지 않는다.
 */
final class TeamTotals {

    private TeamTotals() {}

    /**
     * @param viewerId 보는 사람. null이면 모든 SUMMARY 멤버를 센다
     * @return 합계로 SUMMARY 멤버 한 명의 값을 알아낼 수 있는지
     */
    static <T> boolean reversible(
            Collection<T> members,
            Long viewerId,
            ToLongFunction<T> userId,
            Function<T, ShareLevel> shareLevel) {
        long summaries =
                members.stream()
                        .filter(m -> shareLevel.apply(m) == ShareLevel.SUMMARY)
                        .filter(m -> viewerId == null || userId.applyAsLong(m) != viewerId)
                        .count();
        return summaries == 1;
    }
}
