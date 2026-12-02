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

    /**
     * {@code source=AI}이고 능력단위 연결이 하나도 없는 카드인가 (AI 초안 기본 연결 대상, K-2a AC3). 잠그지 않는 읽기다. 같은 이름의
     * 시드·관리자 카드나 이미 연결된 카드는 false라 그 연결을 바꾸지 않는다.
     */
    boolean isUnlinkedAiConcept(@Param("conceptId") long conceptId);

    /**
     * 카드에 codes를 연결한다. ncs_units에 없는 코드와 이미 있는 연결은 건너뛴다. codes는 비어 있지 않아야 한다.
     *
     * @return 넣은 행 수
     */
    int insertLinksIgnore(@Param("conceptId") long conceptId, @Param("codes") List<String> codes);
}
