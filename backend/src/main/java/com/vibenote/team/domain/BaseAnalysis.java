package com.vibenote.team.domain;

import com.vibenote.common.Level;
import java.time.LocalDateTime;

/**
 * 지금 멤버의 기준 분석: 팀 프로젝트 주소와 같은 내 프로젝트의 삭제하지 않은 DONE 분석 중 가장 최근 것 (T-1a AC7·AC8). 퀴즈가 없으면 {@code
 * quizId}가 null이다.
 */
public class BaseAnalysis {
    private Long userId;
    private Long analysisId;
    private Level level;
    private Integer versionNumber;
    private LocalDateTime createdAt;
    private Long quizId;

    public Long getUserId() {
        return userId;
    }

    public Long getAnalysisId() {
        return analysisId;
    }

    public Level getLevel() {
        return level;
    }

    public Integer getVersionNumber() {
        return versionNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Long getQuizId() {
        return quizId;
    }
}
