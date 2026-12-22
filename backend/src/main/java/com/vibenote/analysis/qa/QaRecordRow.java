package com.vibenote.analysis.qa;

/**
 * 내 학습 기록 한 줄 (FR-1c AC30): {@code kind}는 WRONG(틀린 문항) 또는 PASSED(설명 통과 흐름), {@code text}는 문항·흐름 이름.
 */
public record QaRecordRow(String kind, String text) {}
