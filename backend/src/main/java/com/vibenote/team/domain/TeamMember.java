package com.vibenote.team.domain;

import com.vibenote.common.Level;
import com.vibenote.team.ShareLevel;
import com.vibenote.team.TeamRole;
import java.time.LocalDateTime;

/** 팀 상세의 멤버 한 행 (team_members + users 닉네임·수준). Controller 응답으로 직접 내보내지 않는다. */
public class TeamMember {

    private Long userId;
    private String nickname;
    private Level level;
    private TeamRole role;
    private LocalDateTime joinedAt;
    private ShareLevel shareLevel;
    // 희망 직무 (WP-8 AC14·AC15). 없으면 null
    private String desiredJob;

    public Long getUserId() {
        return userId;
    }

    public String getNickname() {
        return nickname;
    }

    public Level getLevel() {
        return level;
    }

    public TeamRole getRole() {
        return role;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    /** 팀 공개 수준 (WP-1 T1). */
    public ShareLevel getShareLevel() {
        return shareLevel;
    }

    /** 희망 직무 JobRole 코드 (WP-8). 없으면 null. */
    public String getDesiredJob() {
        return desiredJob;
    }
}
