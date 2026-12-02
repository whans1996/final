package com.vibenote.concept.ncs;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** NCS 능력단위 (K-2a). SQL: resources/mapper/concept/NcsUnitMapper.xml */
@Mapper
public interface NcsUnitMapper {

    /** 코드 순 (코드가 분류 체계 순서라 세분류별로 모인다). subClass가 null이면 전체 */
    List<NcsUnit> findAll(@Param("subClass") String subClass);

    Optional<NcsUnit> findByCode(@Param("code") String code);

    /** 카드에 연결된 능력단위 (코드 순, K-2a AC9) */
    List<NcsUnitRef> findByConcept(@Param("conceptId") long conceptId);
}
