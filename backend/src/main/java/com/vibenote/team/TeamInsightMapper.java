package com.vibenote.team;

import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.FileAuthorRow;
import com.vibenote.team.domain.InsightFlowExplanation;
import com.vibenote.team.domain.InsightFlowStep;
import com.vibenote.team.domain.InsightQuestion;
import com.vibenote.team.domain.NewFileAuthor;
import com.vibenote.team.domain.ParticipantLogin;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** FR-1h 팀 히트맵·레이더·작성 × 이해 지도 조회와 만든 사람 저장. */
@Mapper
public interface TeamInsightMapper {

    /** 문항 → 개념 분류 + 개념이 연결된 파일 (숨긴 문항 제외). 파일이 여럿이면 행이 여럿이다. */
    List<InsightQuestion> findQuestions(@Param("quizIds") Collection<Long> quizIds);

    /** 멤버마다 자기 기준 분석의 흐름 단원에 낸 가장 최근 끝난(DONE·판정 있음) 설명을 단계 행으로 편다. */
    List<InsightFlowExplanation> findFlowExplanations(
            @Param("bases") Collection<BaseAnalysis> bases);

    /** 분석들의 흐름 단원 단계 (단원 순서 → 단계 순서). */
    List<InsightFlowStep> findFlowSteps(@Param("analysisIds") Collection<Long> analysisIds);

    /** 목표 직무 (UX-7). 없으면 null. */
    String findCareerRole(long userId);

    List<ParticipantLogin> findParticipantLogins(long teamProjectId);

    /** 참여 행이 있을 때만 바꾼다. 바꾼 행 수. */
    int updateGithubLogin(
            @Param("teamProjectId") long teamProjectId,
            @Param("userId") long userId,
            @Param("githubLogin") String githubLogin);

    /** 경로 → 커밋 많은 순. */
    List<FileAuthorRow> findFileAuthors(long teamProjectId);

    int deleteDraftAuthors(
            @Param("teamProjectId") long teamProjectId, @Param("paths") List<String> paths);

    int deleteAuthorsOfPaths(
            @Param("teamProjectId") long teamProjectId, @Param("paths") Collection<String> paths);

    int insertFileAuthors(
            @Param("teamProjectId") long teamProjectId,
            @Param("rows") Collection<NewFileAuthor> rows);
}
