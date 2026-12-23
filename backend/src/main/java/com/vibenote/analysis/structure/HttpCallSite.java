package com.vibenote.analysis.structure;

/**
 * FE 호출 하나가 받는 API가 하나로 정해졌을 때의 호출 위치 (W-1 AC3, 5.1절). 구조 응답 JSON에는 내보내지 않고 실행 흐름의 웹 바깥 층이 "이 API를
 * 부르는 내 화면 코드"를 찾는 데만 쓴다.
 *
 * @param fromFileId 부르는 FE 파일 ID
 * @param line 호출이 처음 나온 줄 (1부터)
 * @param method 받는 API의 method (개요 apis 값 그대로, ANY 포함)
 * @param path 받는 API의 경로 (개요 apis 값 그대로)
 */
public record HttpCallSite(long fromFileId, int line, String method, String path) {}
