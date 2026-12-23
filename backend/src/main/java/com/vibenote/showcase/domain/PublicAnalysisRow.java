package com.vibenote.showcase.domain;

import com.vibenote.analysis.explain.AnalysisOverview;
import com.vibenote.common.Level;
import java.time.LocalDateTime;

/** 공개 분석 목록 행 (WP-13a AC16). overview는 JSON 컬럼을 읽기만 한다. */
public class PublicAnalysisRow {

    private long id;
    private String title;
    private String projectName;
    private Level level;
    private AnalysisOverview overview;
    private int conceptCount;
    private LocalDateTime createdAt;
    private long ownerId;
    private String ownerNickname;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public AnalysisOverview getOverview() {
        return overview;
    }

    public void setOverview(AnalysisOverview overview) {
        this.overview = overview;
    }

    public int getConceptCount() {
        return conceptCount;
    }

    public void setConceptCount(int conceptCount) {
        this.conceptCount = conceptCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(long ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerNickname() {
        return ownerNickname;
    }

    public void setOwnerNickname(String ownerNickname) {
        this.ownerNickname = ownerNickname;
    }
}
