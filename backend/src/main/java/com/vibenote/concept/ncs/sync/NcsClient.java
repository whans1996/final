package com.vibenote.concept.ncs.sync;

/**
 * 공공데이터포털 15150267 "국가기술자격시험_공통 NCS 정보" 상세 API 한 쪽 받기 (K-2a AC10). 실제 구현은 {@link HttpNcsClient},
 * 테스트는 스텁으로 바꾼다 (실제 호출 테스트는 {@code @Tag("live")}).
 */
public interface NcsClient {

    /**
     * @param pageNo 1부터
     * @param numOfRows 쪽 크기
     * @throws NcsApiException 오류 응답·시간 초과·응답 형식 이상. 메시지에 인증키를 넣지 않는다
     */
    NcsPage fetchPage(int pageNo, int numOfRows);
}
