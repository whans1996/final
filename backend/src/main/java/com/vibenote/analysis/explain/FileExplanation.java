package com.vibenote.analysis.explain;

/** 파일 하나의 LLM 설명. {@code whyThisWay}·{@code commonMisconception}은 F-27b 학습 필드로, 근거가 없으면 null이다. */
public record FileExplanation(
        long fileId, String role, String summary, String whyThisWay, String commonMisconception) {

    public FileExplanation(long fileId, String role, String summary) {
        this(fileId, role, summary, null, null);
    }
}
