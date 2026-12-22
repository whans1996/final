package com.vibenote.team;

import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.FileAuthorRow;
import com.vibenote.team.domain.FileModule;
import com.vibenote.team.domain.InsightAnswer;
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

    /** 멤버가 자기 기준 분석 퀴즈의 문항마다 낸 마지막 답 (부분 풀이 포함, 남이 낸 풀이·남의 퀴즈는 세지 않는다). */
    List<InsightAnswer> findLastAnswers(@Param("bases") Collection<BaseAnalysis> bases);

    /** 멤버마다 자기 기준 분석의 흐름 단원에 낸 끝난(DONE·판정 있음) 설명을 단계 행으로 편다. passed는 한 번이라도 통과했는지다. */
    List<InsightFlowExplanation> findFlowExplanations(
            @Param("bases") Collection<BaseAnalysis> bases);

    /** 분석들의 흐름 단원 단계 (단원 순서 → 단계 순서). */
    List<InsightFlowStep> findFlowSteps(@Param("analysisIds") Collection<Long> analysisIds);

    /** 분석들이 파일마다 정한 모듈 (AX-1, 모듈이 있는 파일만). 최근 분석이 먼저 온다 (#596). */
    List<FileModule> findFileModules(@Param("analysisIds") Collection<Long> analysisIds);

    List<ParticipantLogin> findParticipantLogins(long teamProjectId);

    /** 참여 행이 있을 때만 바꾼다. 바꾼 행 수. */
    int updateGithubLogin(
            @Param("teamProjectId") long teamProjectId,
            @Param("userId") long userId,
            @Param("githubLogin") String githubLogin);

    /** 경로 → 커밋 많은 순. 아이디·팀원이 모두 NULL인 초안 행은 "받았지만 작성자 없음" 표시다. */
    List<FileAuthorRow> findFileAuthors(long teamProjectId);

    int deleteDraftAuthors(
            @Param("teamProjectId") long teamProjectId, @Param("paths") List<String> paths);

    int deleteAuthorsOfPaths(
            @Param("teamProjectId") long teamProjectId, @Param("paths") Collection<String> paths);

    int insertFileAuthors(
            @Param("teamProjectId") long teamProjectId,
            @Param("rows") Collection<NewFileAuthor> rows);
}
