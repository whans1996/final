package com.vibenote.interview;

/** 답변 주장 하나를 코드와 대조한 판정 (FR-1e AC53·AC54). 근거 점수는 1·0.5·0 (AC56). */
public enum ClaimVerdict {
    SUPPORTED(1.0),
    NOT_FOUND(0.5),
    CONTRADICTED(0.0);

    private final double weight;

    ClaimVerdict(double weight) {
        this.weight = weight;
    }

    double weight() {
        return weight;
    }
}
