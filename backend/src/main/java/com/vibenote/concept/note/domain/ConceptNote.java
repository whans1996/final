package com.vibenote.concept.note.domain;

import java.time.LocalDateTime;

/** concept_notes 행의 내용·고친 시각 (WP-13a I8). */
public record ConceptNote(String content, LocalDateTime updatedAt) {}
