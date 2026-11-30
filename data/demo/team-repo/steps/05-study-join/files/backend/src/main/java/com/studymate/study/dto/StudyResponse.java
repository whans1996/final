package com.studymate.study.dto;

import com.studymate.study.Study;
import java.time.LocalDateTime;

public record StudyResponse(
        Long id,
        String title,
        String description,
        String category,
        int maxMembers,
        long memberCount,
        boolean closed,
        Long leaderId,
        LocalDateTime createdAt) {

    public static StudyResponse from(Study study, long memberCount) {
        return new StudyResponse(
                study.getId(),
                study.getTitle(),
                study.getDescription(),
                study.getCategory(),
                study.getMaxMembers(),
                memberCount,
                study.isClosed(),
                study.getLeaderId(),
                study.getCreatedAt());
    }
}
