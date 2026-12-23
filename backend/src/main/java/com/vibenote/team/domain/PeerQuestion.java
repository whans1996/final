package com.vibenote.team.domain;

import java.time.LocalDateTime;

/** 팀 피어 질문 한 행과 보낸·받은 사람 닉네임 (WP-10 P13). Controller 응답으로 직접 내보내지 않는다. */
public class PeerQuestion {

    private long id;
    private long teamId;
    private long fromUserId;
    private String fromNickname;
    private long toUserId;
    private String toNickname;
    private Long projectId;
    private String path;
    private String question;
    private String answer;
    private LocalDateTime answeredAt;
    private LocalDateTime createdAt;

    public long getId() {
        return id;
    }

    public long getTeamId() {
        return teamId;
    }

    public long getFromUserId() {
        return fromUserId;
    }

    public String getFromNickname() {
        return fromNickname;
    }

    public long getToUserId() {
        return toUserId;
    }

    public String getToNickname() {
        return toNickname;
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

    public String getAnswer() {
        return answer;
    }

    public LocalDateTime getAnsweredAt() {
        return answeredAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
