package com.vibenote.concept.domain;

import com.vibenote.concept.LearningStatus;

/** 카드 목록 행 (F-09 + WP-13a). 요약 컬럼에 회원 기준 학습 상태·찜·메모 여부를 더한다. 비회원이면 세 값이 모두 null이다. */
public class ConceptListRow extends Concept {

    private LearningStatus learningStatus;
    private Boolean wished;
    private Boolean hasNote;

    public LearningStatus getLearningStatus() {
        return learningStatus;
    }

    public void setLearningStatus(LearningStatus learningStatus) {
        this.learningStatus = learningStatus;
    }

    public Boolean getWished() {
        return wished;
    }

    public void setWished(Boolean wished) {
        this.wished = wished;
    }

    public Boolean getHasNote() {
        return hasNote;
    }

    public void setHasNote(Boolean hasNote) {
        this.hasNote = hasNote;
    }
}
