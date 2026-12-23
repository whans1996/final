package com.vibenote.follow;

import com.vibenote.follow.domain.Person;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/follow/PeopleMapper.xml (WP-13b J4 회원 검색·추천). 모두 활동 중인 회원만 본다. */
@Mapper
public interface PeopleMapper {

    /** keyword는 LIKE 이스케이프한 값, exact는 원래 검색어. */
    List<Person> search(
            @Param("me") long me,
            @Param("exact") String exact,
            @Param("keyword") String keyword,
            @Param("size") int size,
            @Param("offset") long offset);

    long countSearch(@Param("me") long me, @Param("keyword") String keyword);

    /** 내 팔로잉이 팔로우한 사람 (나·이미 팔로우한 사람 제외), 겹치는 수 많은 순 → id 순. */
    List<Person> findFollowedByFollowing(@Param("me") long me, @Param("limit") int limit);

    /** 팔로워 많은 순 → id 순 (나·이미 팔로우한 사람·exclude 제외, 팔로워도 활동 기록도 없는 빈 계정 제외 #530). */
    List<Person> findPopular(
            @Param("me") long me, @Param("exclude") List<Long> exclude, @Param("limit") int limit);
}
