package com.vibenote.concept.ncs.sync;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** NCS 관리자 동기화 (K-2a AC10). SQL: resources/mapper/concept/NcsSyncMapper.xml */
@Mapper
public interface NcsSyncMapper {

    List<NcsUnitRow> findAll();

    /** 있으면 모든 칸을 받은 값으로 바꾼다 (관리자 동기화가 가장 최근 값이다) */
    void upsert(NcsUnitRow row);
}
