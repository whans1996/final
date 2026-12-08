package com.vibenote.analysis.concept;

import com.vibenote.analysis.EvidenceGrade;

/**
 * 개념 등장 위치의 줄 판정 (WP-5 AC3).
 *
 * @param startLine lineHint 첫 줄. 파일 안이 아니면 null
 * @param endLine lineHint 끝 줄. 파일 안이 아니면 null
 * @param grade 줄 범위가 파일 안이면 CODE, 그 밖은 AI
 */
public record ConceptLocation(Integer startLine, Integer endLine, EvidenceGrade grade) {}
