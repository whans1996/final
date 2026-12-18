package com.vibenote.llm;

import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 서비스 전체 하루 상한 집계 (docs/specs/WP-2-deploy-base.md AC20). 기록용 {@link LlmUsageLogMapper}는 람다로 바꿔 쓰는
 * 테스트가 많아 따로 둔다.
 */
@Mapper
public interface LlmBudgetMapper {

    /**
     * since 이후 유료 공급자(gms·gemini·openai) 호출의 입력 + 출력 토큰 합 (AX-1 AC17). 성공·실패를 모두 센다. {@code
     * idx_llm_usage_logs_created}를 쓴다.
     */
    @Select(
            "SELECT COALESCE(SUM(input_tokens + output_tokens), 0) FROM llm_usage_logs WHERE"
                    + " created_at >= #{since} AND provider IN ('gms', 'gemini', 'openai')")
    long sumPaidTokensSince(LocalDateTime since);
}
