package com.vibenote.job.work24;

/** 공채속보 조회 실패. 메시지에 키나 요청 주소를 넣지 않는다 (AC19). */
public class Work24Exception extends RuntimeException {

    public Work24Exception(String reason) {
        super(reason);
    }
}
