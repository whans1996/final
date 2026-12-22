package com.vibenote.analysis.qa;

/** 질문에 붙일 수 있는 개념 카드 후보 (FR-1c AC29). {@code ncsNames}는 연결된 NCS 능력단위 이름을 줄바꿈으로 이은 것(없으면 null). */
public record QaCard(Long id, String name, String summary, String ncsNames) {}
