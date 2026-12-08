package com.vibenote.analysis.concept;

/** 개념 다시 뽑기가 접수됨 (WP-5 AC35). 커밋 뒤 {@link ConceptRerunLauncher}가 실행기에 넘긴다. */
public record ConceptRerunRequestedEvent(long analysisId) {}
