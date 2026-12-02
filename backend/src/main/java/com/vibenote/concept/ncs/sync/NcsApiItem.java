package com.vibenote.concept.ncs.sync;

import java.time.LocalDate;
import java.util.List;

/**
 * NCS API 응답의 능력단위 한 개 (K-2a AC10). 원본 필드: {@code ncsClCd}·{@code compeUnitName}·{@code
 * compeUnitLevel}·{@code compeUnitDef}·{@code ncs{Lclas,Mclas,Sclas,Subd}Cdnm}·{@code
 * ncsLastLinkDt}.
 *
 * @param sourceLinkedOn 원본 최종 연계일. 비었거나 형식이 다르면 null
 */
public record NcsApiItem(
        String code,
        String name,
        int level,
        String definition,
        String largeClass,
        String middleClass,
        String smallClass,
        String subClass,
        LocalDate sourceLinkedOn) {

    /**
     * 개발 직무 6종 세분류 (12-02 사용자 결정, spec 4절). 스냅샷 생성기 {@code scripts/lib/ncs.mjs}의 {@code
     * NCS_SUB_CLASSES}와 같다 (바꾸면 둘 다 고친다).
     */
    public static final List<String> SUB_CLASSES =
            List.of("응용SW엔지니어링", "DB엔지니어링", "보안엔지니어링", "UI/UX엔지니어링", "SW아키텍처", "IT테스트");

    private static final String OLD_VERSION = "(구버전)";

    /** 6종 세분류이고 구버전이 아닌가 */
    public boolean kept() {
        return isKept(subClass, name);
    }

    /** 응답을 다 읽기 전에 세분류·이름만으로 판정한다 ({@code HttpNcsClient}) */
    public static boolean isKept(String subClass, String name) {
        return SUB_CLASSES.contains(subClass) && name != null && !name.contains(OLD_VERSION);
    }
}
