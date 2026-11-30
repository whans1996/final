package com.studymate.study.dto;

import com.studymate.study.Study;
import java.time.LocalDateTime;

public record StudyResponse(
        Long id,
        String title,
        String description,
        String category,
        int maxMembers,
        boolean closed,
        Long leaderId,
        LocalDateTime createdAt) {

    public static StudyResponse from(Study study) {
        return new StudyResponse(
                study.getId(),
                study.getTitle(),
                study.getDescription(),
                study.getCategory(),
                study.getMaxMembers(),
                study.isClosed(),
                study.getLeaderId(),
                study.getCreatedAt());
    }
}
