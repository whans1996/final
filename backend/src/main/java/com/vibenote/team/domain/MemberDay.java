package com.vibenote.team.domain;

import java.time.LocalDate;

/** 팀 멤버 한 사람의 하루 퀴즈·복습 수 ({@code learning_days}, AU-1 AC50 주간 추이). */
public record MemberDay(long userId, LocalDate day, int quiz, int review) {}
