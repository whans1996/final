package com.vibenote.llm.speech;

import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/llm/SpeechUsageMapper.xml. 받아쓰기 하루 한도를 센다 (FR-1e AC62). */
@Mapper
public interface SpeechUsageMapper {

    long countSuccessSince(
            @Param("userId") long userId,
            @Param("stage") String stage,
            @Param("since") LocalDateTime since);
}
