package com.vibenote.post;

import com.vibenote.post.domain.CommunityReportRow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/post/CommunityReportMapper.xml (WP-13b A2 신고). */
@Mapper
public interface CommunityReportMapper {

    /** 같은 회원·같은 대상이면 사유와 시각만 바꾼다 (AC23 멱등). */
    void upsert(
            @Param("userId") long userId,
            @Param("targetType") String targetType,
            @Param("targetId") long targetId,
            @Param("postId") long postId,
            @Param("reason") String reason,
            @Param("at") LocalDateTime at);

    /** 대상마다 한 행, 최근 신고 시각 순 (AC24). */
    List<CommunityReportRow> findQueue(@Param("size") int size, @Param("offset") long offset);

    long countQueue();

    void deleteByTarget(@Param("targetType") String targetType, @Param("targetId") long targetId);
}
