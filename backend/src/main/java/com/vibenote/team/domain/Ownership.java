package com.vibenote.team.domain;

/** 팀 프로젝트에서 멤버 한 명의 담당 폴더 하나 (T-1a). */
public class Ownership {
    private Long userId;
    private String path;

    public Long getUserId() {
        return userId;
    }

    public String getPath() {
        return path;
    }
}
