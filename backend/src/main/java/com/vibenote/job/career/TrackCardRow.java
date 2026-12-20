package com.vibenote.job.career;

/** 직무 트랙의 공개 카드 한 장 (UX-7 AC86). 트랙 안 순서대로 온다. */
public record TrackCardRow(String trackKey, String trackName, long conceptId, String name) {}
