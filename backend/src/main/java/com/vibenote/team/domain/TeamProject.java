package com.vibenote.team.domain;

import java.time.LocalDateTime;

/**
 * 팀 프로젝트 한 행과 등록한 회원 닉네임 (T-1a). 목록 조회는 {@code analyzedMemberCount}도 채운다. Controller 응답으로 직접 내보내지
 * 않는다.
 */
public class TeamProject {
    private Long id;
    private Long teamId;
    private String sourceUrl;
    private String name;
    private Long createdBy;
    private String createdByNickname;
    private LocalDateTime createdAt;
    private int analyzedMemberCount;

    public Long getId() {
        return id;
    }

    public Long getTeamId() {
        return teamId;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public String getName() {
        return name;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public String getCreatedByNickname() {
        return createdByNickname;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public int getAnalyzedMemberCount() {
        return analyzedMemberCount;
    }
}
