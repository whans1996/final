package com.vibenote.learning.domain;

import java.time.LocalDate;

/** {@code learning_days} 한 행 (WP-7 AC22). */
public record LearningDayRow(LocalDate day, int quizCount, int reviewCount, int readCount) {}
