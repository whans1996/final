package com.vibenote.interview;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 내 프로젝트별 설명 준비도 (NU-3 AC17, 대시보드 "내 프로젝트" 구역). 집계 쿼리 한 번이다. LLM을 부르지 않는다. */
@Service
public class InterviewReadinessService {

    static final int DEFAULT_LIMIT = 3;
    static final int MAX_LIMIT = 10;
    static final String LIMIT_INVALID = "limit은 1~10 사이로 보내 주세요.";

    private final InterviewMapper mapper;

    public InterviewReadinessService(InterviewMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 최근에 분석한 내 프로젝트 최대 {@code limit}개. 삭제한 분석만 있는 프로젝트는 빠진다.
     *
     * @throws BusinessException COMMON_400 {@code limit}가 1~10 밖 ({@code details.limit})
     */
    @Transactional(readOnly = true)
    public InterviewReadinessResponse find(long userId, int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("limit", LIMIT_INVALID));
        }
        return new InterviewReadinessResponse(mapper.findReadiness(userId, limit));
    }
}
