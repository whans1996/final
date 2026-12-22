package com.vibenote.team.domain;

/** 팀 프로젝트 참여자의 GitHub 아이디 (FR-1h AC98). */
public class ParticipantLogin {
    private Long userId;
    private String githubLogin;

    public Long getUserId() {
        return userId;
    }

    public String getGithubLogin() {
        return githubLogin;
    }
}
