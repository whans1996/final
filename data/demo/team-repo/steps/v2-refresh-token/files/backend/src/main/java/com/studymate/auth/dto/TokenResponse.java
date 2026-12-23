package com.studymate.auth.dto;

/** 로그인·재발급 응답. expiresIn은 Access 토큰 유효 시간(초). */
public record TokenResponse(String accessToken, String refreshToken, long expiresIn, String nickname) {}
