package com.vibenote.team.domain;

import java.time.LocalDateTime;

/** team_file_authors에 넣을 행 (FR-1h AC92·AC93). */
public record NewFileAuthor(
        String path,
        String githubLogin,
        Long userId,
        int commits,
        LocalDateTime fetchedAt,
        boolean confirmed) {}
