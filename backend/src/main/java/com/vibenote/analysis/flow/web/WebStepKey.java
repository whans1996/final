package com.vibenote.analysis.flow.web;

/** 웹 바깥 층 단계 (W-1 5.2절). 선언 순서가 앞(before)·뒤(after) 안의 순서다. */
public enum WebStepKey {
    BROWSER_EVENT(true),
    FE_CALL(true),
    HTTP_REQUEST(true),
    FILTER(true),
    DISPATCHER(true),
    TX_COMMIT(false),
    JSON_SERIALIZE(false),
    HTTP_RESPONSE(false),
    SCREEN_UPDATE(false);

    private final boolean before;

    WebStepKey(boolean before) {
        this.before = before;
    }

    /** 내 코드 단계 앞이면 true, 뒤면 false. */
    public boolean before() {
        return before;
    }
}
