package com.vibenote.team.domain;

import java.time.LocalDate;

/** 하루 퀴즈 풀이 합계 (WP-10 AC27 서랍). */
public record DayScore(LocalDate day, int correct, int total) {}
