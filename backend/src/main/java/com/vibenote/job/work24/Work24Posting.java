package com.vibenote.job.work24;

/**
 * 공채속보 한 건. 받은 문자열에서 앞뒤 공백만 뺐다 (변경금지 조건, DS-11).
 *
 * @param id 공개채용공고순번 (중복 제거용, 없으면 null)
 * @param startDate 시작일 원문 (YYYYMMDD)
 * @param endDate 마감일 원문 (YYYYMMDD)
 * @param url 채용사이트 주소 원문
 */
public record Work24Posting(
        String id, String title, String company, String startDate, String endDate, String url) {}
