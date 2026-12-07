package com.vibenote.learning.calendar;

/** 달력 하루 상태 (WP-7 AC23). 화면은 색이 아니라 모양·글자로 구분한다 (AC27). */
public enum DayStatus {
    /** 목표량을 채움 (■). */
    MET,
    /** 쉬는 날로 메움 ("쉼"). 연속을 잇지만 세지는 않는다. */
    FREEZE,
    /** 목표 미달이지만 카드를 읽음 (연한 □). */
    READ,
    /** 기록 없음·미달 (빈칸). */
    NONE
}
