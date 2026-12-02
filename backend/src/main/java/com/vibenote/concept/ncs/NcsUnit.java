package com.vibenote.concept.ncs;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * NCS 능력단위 한 행 + 연결된 공개 카드 수 (K-2a). SELECT 컬럼 순서가 이 생성자 순서와 같아야 한다 (NcsUnitMapper.xml).
 *
 * @param level NCS 수준 1~8
 * @param sourceLinkedOn 원본의 최종 연계일 (ncsLastLinkDt). 없으면 null
 * @param syncedAt 스냅샷을 받은 시각 또는 관리자 동기화 시각
 * @param conceptCount 이 능력단위에 연결된 PUBLISHED 카드 수
 */
public record NcsUnit(
        String code,
        String name,
        int level,
        String definition,
        String largeClass,
        String middleClass,
        String smallClass,
        String subClass,
        LocalDate sourceLinkedOn,
        LocalDateTime syncedAt,
        long conceptCount) {}
