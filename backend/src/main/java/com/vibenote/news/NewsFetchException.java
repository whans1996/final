package com.vibenote.news;

/** 뉴스 출처 하나를 읽지 못함. 메시지는 사유 종류만 담는다 (HTTP 500·TIMEOUT·IO·FORMAT·TOO_LARGE). */
public class NewsFetchException extends RuntimeException {
    public NewsFetchException(String reason) {
        super(reason, null, false, false);
    }
}
