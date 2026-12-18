package com.vibenote.team;

import com.vibenote.team.domain.DayScore;
import com.vibenote.team.domain.MemberActivity;
import com.vibenote.team.domain.MemberDay;
import com.vibenote.team.dto.WeakConceptResponse;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 팀 현황 SQL (WP-10): resources/mapper/team/TeamStatusMapper.xml. {@code learning_days}·{@code
 * analyses}·{@code review_plans}·{@code interview_answers}는 읽기만 한다.
 */
@Mapper
public interface TeamStatusMapper {

    /**
     * 지금 멤버마다 기간(from~to, 양끝 포함, KST 날짜) 학습 활동 (AC1·AC2). 공개 수준은 거르지 않는다 (Service가 가린다). 순서는 정하지
     * 않는다.
     */
    List<MemberActivity> findActivities(
            @Param("teamId") long teamId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 지금 팀 멤버의 from~to 하루 퀴즈·복습 수 (AU-1 AC50 주간 추이). 기록 없는 날은 없다. 공개 수준은 Service가 거른다. */
    List<MemberDay> findMemberDays(
            @Param("teamId") long teamId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** userId의 퀴즈 풀이를 날짜(KST)별로 합친다 (from~to 양끝 포함, AC27 서랍). 풀이가 없는 날은 없다. */
    List<DayScore> findDayScores(
            @Param("userId") long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /**
     * from~to 오답이 많은 공개(PUBLISHED) 개념을 limit개 (오답 수 DESC, conceptId ASC, AC27). 개념 없는 문항과 초안·숨김
     * 카드(SC-10이 404)는 뺀다.
     */
    List<WeakConceptResponse> findWeakConcepts(
            @Param("userId") long userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("limit") int limit);
}
