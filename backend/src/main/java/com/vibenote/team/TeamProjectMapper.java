package com.vibenote.team;

import com.vibenote.team.domain.BaseAnalysis;
import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.Ownership;
import com.vibenote.team.domain.QuestionFile;
import com.vibenote.team.domain.QuestionNcsUnit;
import com.vibenote.team.domain.TeamProject;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 팀 프로젝트·담당 폴더 (T-1a). 분석·퀴즈 테이블({@code projects}·{@code analyses}·{@code quizzes}·{@code quiz_*})은
 * 읽기만 한다.
 */
@Mapper
public interface TeamProjectMapper {

    /** 같은 정규화 주소(열 콜레이션이 대소문자를 구분하지 않음)가 팀에 있는지. */
    boolean existsByUrl(@Param("teamId") long teamId, @Param("sourceUrl") String sourceUrl);

    int countByTeam(long teamId);

    /** 방금 등록한 팀 프로젝트 id (같은 정규화 주소). */
    long findIdByUrl(@Param("teamId") long teamId, @Param("sourceUrl") String sourceUrl);

    void insert(
            @Param("teamId") long teamId,
            @Param("sourceUrl") String sourceUrl,
            @Param("name") String name,
            @Param("createdBy") long createdBy,
            @Param("createdAt") LocalDateTime createdAt);

    /** 등록 최신순. {@code analyzedMemberCount}를 채운다 (AC3). */
    List<TeamProject> findByTeam(long teamId);

    /** 그 팀의 팀 프로젝트. 다른 팀의 것이거나 없으면 null. */
    TeamProject findInTeam(@Param("teamId") long teamId, @Param("id") long id);

    /**
     * 그 팀의 팀 프로젝트 행을 공유 잠금으로 다시 읽는다 (#422 Codex). 같은 트랜잭션의 {@link #findInTeam}은 MyBatis 1차 캐시에서 옛
     * 결과가 올 수 있어 잠금 뒤 확인에는 이것을 쓴다. 있으면 true.
     */
    boolean lockInTeam(@Param("teamId") long teamId, @Param("id") long id);

    int delete(long id);

    /** 지금 멤버마다 기준 분석 (AC7·AC8). 기준 분석이 없는 멤버는 행이 없다. */
    List<BaseAnalysis> findBaseAnalyses(
            @Param("teamId") long teamId,
            @Param("teamProjectId") long teamProjectId,
            @Param("sourceUrl") String sourceUrl);

    /** 퀴즈들의 문항과 파일 레이어·경로. */
    List<QuestionFile> findQuestionFiles(@Param("quizIds") List<Long> quizIds);

    /** 퀴즈들의 문항마다 개념에 연결된 NCS 능력단위 (K-2b AC3). 개념이 없거나 숨긴 카드면 행이 없다. */
    List<QuestionNcsUnit> findQuestionNcsUnits(@Param("quizIds") List<Long> quizIds);

    /** 기준 분석마다 그 멤버 자신이 그 퀴즈에 낸 가장 최근 풀이의 답. */
    List<MemberAnswer> findLatestOwnAnswers(@Param("bases") List<BaseAnalysis> bases);

    /** 그 팀 프로젝트의 모든 담당 폴더 (회원, 고른 순서). */
    List<Ownership> findOwnerships(long teamProjectId);

    void deleteOwnershipsOf(
            @Param("teamProjectId") long teamProjectId, @Param("userId") long userId);

    void insertOwnerships(
            @Param("teamProjectId") long teamProjectId,
            @Param("userId") long userId,
            @Param("paths") List<String> paths);

    /**
     * 담당자 기준 분석에 그 폴더 아래 파일(같거나 {@code 폴더/}로 시작, 대소문자 구분)이 하나도 없는 담당 폴더 (WP-10 T7 AC9). 기준 분석이 없는
     * 담당자의 폴더는 넣지 않는다 (모름). 회원·고른 순서.
     */
    List<Ownership> findMissingOwnerships(
            @Param("teamProjectId") long teamProjectId, @Param("bases") List<BaseAnalysis> bases);

    /** 보낸 폴더 가운데 그 분석의 파일 목록(선별 여부 무관)에 아래 파일이 하나도 없는 것, 보낸 순서 (WP-10 T7 AC8). */
    List<String> findPathsWithoutFiles(
            @Param("analysisId") long analysisId, @Param("paths") List<String> paths);

    /** 그 팀의 모든 팀 프로젝트에서 그 회원의 담당 폴더를 지운다 (탈퇴·내보내기, AC9). */
    void deleteTeamOwnershipsOf(@Param("teamId") long teamId, @Param("userId") long userId);

    /** 회원 탈퇴 (AC9). */
    void deleteAllOwnershipsOf(long userId);

    /** 내 분석 연결을 켠다 (WP-1 AC10). 이미 켜져 있으면 그대로다. */
    void insertParticipation(
            @Param("teamProjectId") long teamProjectId,
            @Param("userId") long userId,
            @Param("joinedAt") LocalDateTime joinedAt);

    /** 내 분석 연결을 끈다 (WP-1 AC10). 꺼져 있으면 그대로다. */
    void deleteParticipation(
            @Param("teamProjectId") long teamProjectId, @Param("userId") long userId);

    boolean isParticipating(
            @Param("teamProjectId") long teamProjectId, @Param("userId") long userId);

    /** 그 팀의 모든 팀 프로젝트에서 그 회원의 참여를 지운다 (떠나기·내보내기, WP-1 AC11). */
    void deleteTeamParticipationsOf(@Param("teamId") long teamId, @Param("userId") long userId);

    /** 회원 탈퇴 (WP-1 AC11). users 행은 soft delete라 FK CASCADE가 돌지 않는다. */
    void deleteAllParticipationsOf(long userId);

    /**
     * 분석 주인이 지금 멤버인 팀 가운데 분석의 프로젝트 주소와 같은 팀 프로젝트에서 주인 자신의 담당 폴더 (T-1b AC1). 팀 프로젝트 id 오름차순 → 고른 순서.
     * 겹치는 경로를 지우지 않는다.
     */
    List<String> findOwnedPathsForAnalysis(@Param("analysisId") long analysisId);

    /** 분석 주인이 멤버인 팀의 같은 주소 팀 프로젝트 수 (WP-9 T4). */
    int countTeamProjectsForAnalysis(@Param("analysisId") long analysisId);
}
