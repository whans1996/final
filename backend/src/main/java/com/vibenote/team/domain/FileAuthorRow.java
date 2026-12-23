package com.vibenote.team.domain;

import java.time.LocalDateTime;

/** team_file_authors 행 (FR-1h AC92·AC93). */
public class FileAuthorRow {
    private String path;
    private String githubLogin;
    private Long userId;
    private int commits;
    private LocalDateTime fetchedAt;
    private boolean confirmed;

    public String getPath() {
        return path;
    }

    public String getGithubLogin() {
        return githubLogin;
    }

    public Long getUserId() {
        return userId;
    }

    public int getCommits() {
        return commits;
    }

    public LocalDateTime getFetchedAt() {
        return fetchedAt;
    }

    public boolean isConfirmed() {
        return confirmed;
    }
}
