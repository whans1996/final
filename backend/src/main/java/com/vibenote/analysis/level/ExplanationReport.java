package com.vibenote.analysis.level;

/** 한 회원이 한 문단에 남긴 신고 (WP-6 C5, {@code explanation_reports}). */
public record ExplanationReport(
        ExplanationTarget targetType, long targetId, String field, ReportReason reason) {}
