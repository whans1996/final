package com.vibenote.concept.ncs;

/**
 * NCS 능력단위의 출처 표기 (DS-10). 스냅샷 {@code data/ncs/ncs-units.json}의 {@code source}와 같은 값이다 (스냅샷 생성기
 * {@code scripts/lib/ncs.mjs}의 {@code NCS_SOURCE}).
 */
public final class NcsSource {

    public static final String PROVIDER = "한국산업인력공단";
    public static final String DATASET = "국가기술자격시험_공통 NCS 정보 (공공데이터포털 15150267)";
    public static final String URL = "https://www.data.go.kr/data/15150267/openapi.do";
    public static final String LICENSE = "이용허락범위 제한 없음";

    private NcsSource() {}
}
