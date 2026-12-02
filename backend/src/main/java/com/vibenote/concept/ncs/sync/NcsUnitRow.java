package com.vibenote.concept.ncs.sync;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * {@code ncs_units} 한 행 (동기화 비교·upsert용, K-2a AC10). SELECT 컬럼 순서가 생성자 순서와 같아야 한다
 * (NcsSyncMapper.xml).
 */
public record NcsUnitRow(
        String code,
        String name,
        int level,
        String definition,
        String largeClass,
        String middleClass,
        String smallClass,
        String subClass,
        LocalDate sourceLinkedOn,
        LocalDateTime syncedAt) {

    static NcsUnitRow of(NcsApiItem item, LocalDateTime syncedAt) {
        return new NcsUnitRow(
                item.code(),
                item.name(),
                item.level(),
                item.definition(),
                item.largeClass(),
                item.middleClass(),
                item.smallClass(),
                item.subClass(),
                item.sourceLinkedOn(),
                syncedAt);
    }

    /** 받은 시각을 빼고 내용이 같은가 */
    boolean sameContent(NcsUnitRow o) {
        return code.equals(o.code)
                && name.equals(o.name)
                && level == o.level
                && definition.equals(o.definition)
                && largeClass.equals(o.largeClass)
                && middleClass.equals(o.middleClass)
                && smallClass.equals(o.smallClass)
                && subClass.equals(o.subClass)
                && Objects.equals(sourceLinkedOn, o.sourceLinkedOn);
    }
}
