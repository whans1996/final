package com.vibenote.analysis.full;

/** 분석 파일 하나에 붙은 요약의 짧은 꼴 (모듈 요약 입력·지도, AX-1 AC13·AC18). tags는 JSON 문자열. */
public record DigestBrief(
        long fileId, String kind, String role, String summary, String tags, boolean grounded) {}
