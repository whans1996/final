package com.vibenote.concept.ncs.sync;

/** NCS API 오류·시간 초과·응답 형식 이상 (K-2a AC11 → 502 NCS_002). 메시지에 인증키·요청 주소를 넣지 않는다. */
public class NcsApiException extends RuntimeException {

    public NcsApiException(String message) {
        super(message);
    }
}
