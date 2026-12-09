package com.vibenote.team;

import com.vibenote.team.domain.MemberAnswer;
import com.vibenote.team.domain.MyTeam;
import com.vibenote.team.domain.QuestionLayer;
import com.vibenote.team.domain.ShareTarget;
import com.vibenote.team.domain.Team;
import com.vibenote.team.domain.TeamAnalysis;
import com.vibenote.team.domain.TeamMember;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/team/TeamMapper.xml */
@Mapper
public interface TeamMapper {

    /** 코드가 이미 있으면 uk_teams_invite_code 위반(DuplicateKeyException). id를 채운다. */
    void insertTeam(Team team);

    void insertMember(
            @Param("teamId") long teamId,
            @Param("userId") long userId,
            @Param("role") TeamRole role,
            @Param("joinedAt") LocalDateTime joinedAt);

    Team findById(long teamId);

    /** 팀 행을 배타 잠금으로 읽는다. 가입의 "인원 세기 → 넣기"와 팀장 작업이 겹치지 않게 한다. 없으면 null. */
    Team findByIdForUpdate(long teamId);

    /** 알림 문장에 넣을 분석 제목 (NT-2 AC11·AC12). */
    String findAnalysisTitle(long analysisId);

    /** 코드로 팀 행을 배타 잠금으로 읽는다 (가입). 없으면 null. */
    Team findByInviteCodeForUpdate(String inviteCode);

    /** 그 회원의 역할. 멤버가 아니면 null. */
    TeamRole findRole(@Param("teamId") long teamId, @Param("userId") long userId);

    /** 멤버 행을 배타 잠금으로 읽어 최신 역할을 돌려준다. teams FOR UPDATE 뒤 떠나기·넘기기에서 쓴다 (WP-3). */
    TeamRole lockRole(@Param("teamId") long teamId, @Param("userId") long userId);

    int countMembers(long teamId);

    /** 그 회원의 팀 공개 수준 (WP-1 T1). 멤버가 아니면 null. */
    ShareLevel findShareLevel(@Param("teamId") long teamId, @Param("userId") long userId);

    /** 팀 공개 수준을 바꾼다 (WP-1 AC12). 바꾼 행 수. */
    int updateShareLevel(
            @Param("teamId") long teamId,
            @Param("userId") long userId,
            @Param("shareLevel") ShareLevel shareLevel);

    /** 그 회원이 속한 팀 수 (만든 팀 포함). */
    int countTeamsOf(long userId);

    /** 팀장이 맨 앞, 나머지는 가입 순(joined_at, user id). */
    List<TeamMember> findMembers(long teamId);

    /** 내가 가입한 시각 최신순(joined_at DESC, team id DESC). */
    List<MyTeam> findMyTeams(long userId);

    void updateInfo(
            @Param("teamId") long teamId,
            @Param("name") String name,
            @Param("description") String description);

    /** 코드가 이미 있으면 uk_teams_invite_code 위반(DuplicateKeyException). 만료 시각도 함께 바꾼다 (WP-3 AC25). */
    void updateInviteCode(
            @Param("teamId") long teamId,
            @Param("inviteCode") String inviteCode,
            @Param("expiresAt") LocalDateTime expiresAt);

    /**
     * 팀장이 떠나면 팀장이 될 회원 (가장 먼저 가입한 팀원, 같으면 ID 작은 쪽). 혼자면 null (WP-3 AC15). 잠그지 않는다: 팀 상세 표시용 (읽기 전용
     * 트랜잭션).
     */
    Long findNextOwnerId(@Param("teamId") long teamId, @Param("ownerId") long ownerId);

    /** {@link #findNextOwnerId}의 잠금 읽기 (WP-3 AC13 위임). 먼저 떠난 팀원을 고르지 않는다. */
    Long lockNextOwnerId(@Param("teamId") long teamId, @Param("ownerId") long ownerId);

    int updateRole(
            @Param("teamId") long teamId,
            @Param("userId") long userId,
            @Param("role") TeamRole role);

    void updateOwner(@Param("teamId") long teamId, @Param("ownerId") long ownerId);

    /** 그 회원이 멤버인 팀 id, 오름차순 (탈퇴 위임, WP-3 AC14). 잠그지 않는다. */
    List<Long> findTeamIdsOf(long userId);

    int deleteMember(@Param("teamId") long teamId, @Param("userId") long userId);

    /** team_members는 FK CASCADE로 함께 지워진다. */
    void deleteTeam(long teamId);

    /** 그 회원의 남은 멤버 행을 지운다. */
    void deleteMembershipsOf(long userId);

    // ── 공유 분석 (F-20b). analyses·quiz_* 테이블은 읽기만 한다 ──

    /** 미삭제 분석의 주인·상태·퀴즈 유무. 없거나 삭제됐으면 empty. */
    Optional<ShareTarget> findShareTarget(long analysisId);

    boolean existsTeamAnalysis(@Param("teamId") long teamId, @Param("analysisId") long analysisId);

    /** soft delete된 분석은 세지 않는다. */
    int countTeamAnalyses(long teamId);

    void insertTeamAnalysis(
            @Param("teamId") long teamId,
            @Param("analysisId") long analysisId,
            @Param("sharedAt") LocalDateTime sharedAt,
            @Param("contentOpen") boolean contentOpen);

    /** 내용 공개 켜기·끄기 (WP-10 AC18). */
    int updateContentOpen(
            @Param("teamId") long teamId,
            @Param("analysisId") long analysisId,
            @Param("contentOpen") boolean contentOpen);

    /** 미삭제 공유 분석을 공유 최신순(shared_at DESC, analysis id DESC)으로. {@code my*}는 userId의 최근 풀이. */
    List<TeamAnalysis> findTeamAnalyses(@Param("teamId") long teamId, @Param("userId") long userId);

    /** 그 팀의 미삭제 공유 분석 하나. 공유되지 않았거나 삭제됐으면 null. */
    TeamAnalysis findTeamAnalysis(
            @Param("teamId") long teamId,
            @Param("analysisId") long analysisId,
            @Param("userId") long userId);

    int deleteTeamAnalysis(@Param("teamId") long teamId, @Param("analysisId") long analysisId);

    /** 그 팀에서 userId가 보내거나 받은 피어 질문 (WP-10 AC25, 떠나기·내보내기). */
    int deletePeerQuestionsOf(@Param("teamId") long teamId, @Param("userId") long userId);

    /** 모든 팀에서 userId가 보내거나 받은 피어 질문 (WP-10 AC25, 회원 탈퇴. users는 soft delete라 FK CASCADE가 돌지 않는다). */
    int deleteAllPeerQuestionsOf(long userId);

    /** 그 회원이 그 팀에 공유한 행을 지운다 (탈퇴·내보내기). */
    void deleteTeamAnalysesSharedBy(@Param("teamId") long teamId, @Param("userId") long userId);

    /** 그 회원이 모든 팀에 공유한 행을 지운다 (회원 탈퇴). */
    void deleteAllTeamAnalysesSharedBy(long userId);

    /** userId가 멤버인 팀 중 하나에 그 미삭제 분석이 공유됐는가 (퀴즈 권한). */
    boolean isSharedWith(@Param("userId") long userId, @Param("analysisId") long analysisId);

    /** 그 퀴즈의 문항과 레이어 (id 오름차순). */
    List<QuestionLayer> findQuestionLayers(long quizId);

    /** 그 팀의 지금 멤버마다 가장 최근 전체 풀이(created_at DESC, id DESC, 일부 문항 풀이 제외 WP-7 AC16)와 그 답들. */
    List<MemberAnswer> findLatestAnswers(
            @Param("teamId") long teamId, @Param("quizId") long quizId);
}
