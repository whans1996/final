package com.vibenote.follow;

import com.vibenote.follow.domain.FollowUser;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/follow/FollowMapper.xml */
@Mapper
public interface FollowMapper {

    /** 이미 있으면 PK 중복을 무시한다 (멱등, 동시 요청에도 행 1개). 새로 넣었으면 1, 이미 있었으면 0. */
    int insertIgnore(
            @Param("followerId") long followerId,
            @Param("followingId") long followingId,
            @Param("createdAt") LocalDateTime createdAt);

    void delete(@Param("followerId") long followerId, @Param("followingId") long followingId);

    boolean exists(@Param("followerId") long followerId, @Param("followingId") long followingId);

    /** 그 회원을 팔로우하는 활성 회원 수. */
    long countFollowers(long userId);

    /** 그 회원이 팔로우하는 활성 회원 수. */
    long countFollowings(long userId);

    /** viewerId(비로그인이면 null)가 각 회원을 팔로우 중인지도 함께 준다 (UX-17 AC38). */
    List<FollowUser> findFollowers(
            @Param("userId") long userId,
            @Param("viewerId") Long viewerId,
            @Param("size") int size,
            @Param("offset") long offset);

    List<FollowUser> findFollowings(
            @Param("userId") long userId,
            @Param("viewerId") Long viewerId,
            @Param("size") int size,
            @Param("offset") long offset);

    /** 그 회원이 팔로우하는 관계와 그 회원을 팔로우하는 관계를 모두 지운다. */
    int deleteAllOf(long userId);
}
