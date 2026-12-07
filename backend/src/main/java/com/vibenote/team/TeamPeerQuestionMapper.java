package com.vibenote.team;

import com.vibenote.team.domain.PeerQuestion;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 팀 피어 질문 (WP-10 P13). 떠나기·내보내기·탈퇴 때 지우는 SQL은 {@link TeamMapper}에 있다 (TeamService가 부른다). */
@Mapper
public interface TeamPeerQuestionMapper {

    /** 새 질문. 만든 id는 {@code row.id}에 채운다 (XML useGeneratedKeys). */
    void insert(@Param("row") NewPeerQuestion row);

    /** 그 팀에서 from이 보낸, 아직 답을 받지 못한 질문 수 (AC22 상한). */
    int countPending(@Param("teamId") long teamId, @Param("fromUserId") long fromUserId);

    /** 그 팀의 질문 하나. 없거나 다른 팀 질문이면 null. */
    PeerQuestion findInTeam(@Param("teamId") long teamId, @Param("id") long id);

    /** 받은 함(received = true)이나 보낸 함을 created_at DESC, id DESC로. */
    List<PeerQuestion> findBox(
            @Param("teamId") long teamId,
            @Param("userId") long userId,
            @Param("received") boolean received);

    /** 처음 답한 시각을 채운다. 이미 답했으면 0 (첫 답 알림은 1일 때만). */
    int markAnswered(@Param("id") long id, @Param("answeredAt") LocalDateTime answeredAt);

    int updateAnswer(@Param("id") long id, @Param("answer") String answer);

    int delete(@Param("id") long id);

    /** 넣을 값. {@code id}는 insert가 채운다. */
    final class NewPeerQuestion {
        private Long id;
        private final long teamId;
        private final long fromUserId;
        private final long toUserId;
        private final Long projectId;
        private final String path;
        private final String question;
        private final LocalDateTime createdAt;

        public NewPeerQuestion(
                long teamId,
                long fromUserId,
                long toUserId,
                Long projectId,
                String path,
                String question,
                LocalDateTime createdAt) {
            this.teamId = teamId;
            this.fromUserId = fromUserId;
            this.toUserId = toUserId;
            this.projectId = projectId;
            this.path = path;
            this.question = question;
            this.createdAt = createdAt;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public long getTeamId() {
            return teamId;
        }

        public long getFromUserId() {
            return fromUserId;
        }

        public long getToUserId() {
            return toUserId;
        }

        public Long getProjectId() {
            return projectId;
        }

        public String getPath() {
            return path;
        }

        public String getQuestion() {
            return question;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }
}
