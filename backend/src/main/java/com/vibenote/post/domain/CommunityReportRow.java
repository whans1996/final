package com.vibenote.post.domain;

import java.time.LocalDateTime;

/** 신고 대기열 한 행 (대상별로 묶음, WP-13b AC24). Controller 응답으로 직접 내보내지 않는다. */
public class CommunityReportRow {

    private String targetType;
    private long targetId;
    private long postId;
    private String excerpt;
    private Long authorId;
    private String authorNickname;
    private String authorStatus;
    private long reportCount;
    private long spamCount;
    private long abuseCount;
    private long privacyCount;
    private long otherCount;
    private LocalDateTime lastReportedAt;

    public String getTargetType() {
        return targetType;
    }

    public long getTargetId() {
        return targetId;
    }

    public long getPostId() {
        return postId;
    }

    public String getExcerpt() {
        return excerpt;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public String getAuthorNickname() {
        return authorNickname;
    }

    public boolean isAuthorWithdrawn() {
        return "WITHDRAWN".equals(authorStatus);
    }

    public long getReportCount() {
        return reportCount;
    }

    public long getSpamCount() {
        return spamCount;
    }

    public long getAbuseCount() {
        return abuseCount;
    }

    public long getPrivacyCount() {
        return privacyCount;
    }

    public long getOtherCount() {
        return otherCount;
    }

    public LocalDateTime getLastReportedAt() {
        return lastReportedAt;
    }
}
