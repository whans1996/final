package com.vibenote.concept.ncs;

/** 카드에 연결된 능력단위의 이름표 (K-2a AC9). SELECT 컬럼 순서가 생성자 순서와 같아야 한다 (NcsUnitMapper.xml). */
public record NcsUnitRef(String code, String name, int level, String subClass) {}
