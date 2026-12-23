package com.vibenote.team.domain;

/** 퀴즈 문항의 개념에 연결된 NCS 능력단위 하나 (K-2b AC3). 숨긴 카드의 개념은 넣지 않는다. */
public record QuestionNcsUnit(long questionId, String code, String name, String subClass) {}
