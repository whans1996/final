package com.vibenote.follow.domain;

import com.vibenote.common.Level;

/** 회원 검색·추천 한 행 (WP-13b AC17·AC18). Controller 응답으로 직접 내보내지 않는다. 추천이 아니면 via·mutualCount는 비어 있다. */
public class Person {

    private Long id;
    private String nickname;
    private Level level;
    private String bio;
    private long followerCount;
    private boolean following;
    private long mutualCount;
    private Long viaId;
    private String viaNickname;

    public Long getId() {
        return id;
    }

    public String getNickname() {
        return nickname;
    }

    public Level getLevel() {
        return level;
    }

    public String getBio() {
        return bio;
    }

    public long getFollowerCount() {
        return followerCount;
    }

    public boolean isFollowing() {
        return following;
    }

    public long getMutualCount() {
        return mutualCount;
    }

    public Long getViaId() {
        return viaId;
    }

    public String getViaNickname() {
        return viaNickname;
    }
}
