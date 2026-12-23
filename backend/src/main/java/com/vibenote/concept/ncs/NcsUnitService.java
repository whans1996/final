package com.vibenote.concept.ncs;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.dto.ConceptNcsUnitResponse;
import com.vibenote.concept.ncs.dto.NcsUnitResponse;
import com.vibenote.concept.ncs.dto.NcsUnitSummaryResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** NCS 능력단위 조회 (K-2a AC5·AC6). 능력단위는 시드(R__seed_ncs_units.sql)와 관리자 동기화가 채운다. */
@Service
@Transactional(readOnly = true)
public class NcsUnitService {

    private final NcsUnitMapper ncsUnitMapper;
    private final NcsNonCodeUnits nonCodeUnits;

    public NcsUnitService(NcsUnitMapper ncsUnitMapper, NcsNonCodeUnits nonCodeUnits) {
        this.ncsUnitMapper = ncsUnitMapper;
        this.nonCodeUnits = nonCodeUnits;
    }

    /** subClass가 비었으면 전체 */
    public List<NcsUnitSummaryResponse> list(String subClass) {
        String filter = subClass == null || subClass.isBlank() ? null : subClass.strip();
        return ncsUnitMapper.findAll(filter).stream()
                .map(u -> NcsUnitSummaryResponse.from(u, nonCodeUnits.codeCovered(u.code())))
                .toList();
    }

    /** 카드 상세의 능력단위 (코드 순, K-2a AC9) */
    public List<ConceptNcsUnitResponse> findByConcept(long conceptId) {
        return ncsUnitMapper.findByConcept(conceptId).stream()
                .map(ConceptNcsUnitResponse::from)
                .toList();
    }

    public NcsUnitResponse get(String code) {
        return ncsUnitMapper
                .findByCode(code)
                .map(NcsUnitResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.NCS_404));
    }
}
