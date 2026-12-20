package com.vibenote.reviewplan.domain;

import java.time.LocalDate;

/** 오늘 다음으로 잡힌 복습 날짜와 그날 공개 카드 수 (UX-7 AC19·AC20). */
public record NextReview(LocalDate date, int count) {}
