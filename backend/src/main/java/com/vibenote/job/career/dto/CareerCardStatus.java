package com.vibenote.job.career.dto;

/** 카드 하나의 내 상태 (UX-7 AC83·AC86). 내 코드에 있음이 공부함보다 앞선다. */
public enum CareerCardStatus {
    /** 삭제하지 않은 내 완료 분석에 이 개념 근거가 있다 */
    PROVEN,
    /** 학습함이거나 읽었다 */
    STUDIED,
    /** 아직 */
    TODO
}
