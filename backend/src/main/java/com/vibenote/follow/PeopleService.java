package com.vibenote.follow;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.common.mybatis.LikeEscape;
import com.vibenote.common.page.PageQuery;
import com.vibenote.common.page.PageResponse;
import com.vibenote.follow.domain.Person;
import com.vibenote.follow.dto.PeopleRecommendationResponse;
import com.vibenote.follow.dto.PersonResponse;
import com.vibenote.follow.dto.RecommendedPersonResponse;
import com.vibenote.user.UserService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원 검색·추천 (WP-13b J4). 검색은 닉네임에 검색어가 든 활동 회원을 같음 → 앞 일치 → 포함 → id 순으로 (AC17). 추천은 내 팔로잉이 팔로우한
 * 사람(겹치는 수 많은 순) → 모자라면 팔로워 많은 순으로 최대 {@value #RECOMMEND_MAX}명 (AC18). 나·탈퇴 회원은 빠지고, 추천에서는 이미 팔로우한
 * 사람도 빠진다. 팔로워 많은 순 채우기는 팔로워나 활동 기록이 있는 회원만 쓴다 (빈 계정 제외, #530).
 */
@Service
public class PeopleService {

    static final int QUERY_MAX = 30;
    static final int RECOMMEND_MAX = 10;
    static final String QUERY_MESSAGE = "검색어는 1~30자로 입력해 주세요.";

    private final PeopleMapper peopleMapper;
    private final UserService userService;

    public PeopleService(PeopleMapper peopleMapper, UserService userService) {
        this.peopleMapper = peopleMapper;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public PageResponse<PersonResponse> search(long me, String q, PageQuery page) {
        userService.getActiveMember(me);
        String query = q == null ? "" : q.strip();
        if (query.isEmpty() || query.codePointCount(0, query.length()) > QUERY_MAX) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("q", QUERY_MESSAGE));
        }
        String keyword = LikeEscape.escape(query);
        long total = peopleMapper.countSearch(me, keyword);
        List<PersonResponse> items =
                total == 0
                        ? List.of()
                        : peopleMapper
                                .search(me, query, keyword, page.size(), page.offset())
                                .stream()
                                .map(PersonResponse::from)
                                .toList();
        return PageResponse.of(items, page, total);
    }

    @Transactional(readOnly = true)
    public PeopleRecommendationResponse recommendations(long me) {
        userService.getActiveMember(me);
        List<RecommendedPersonResponse> items = new ArrayList<>();
        List<Long> picked = new ArrayList<>();
        for (Person row : peopleMapper.findFollowedByFollowing(me, RECOMMEND_MAX)) {
            items.add(RecommendedPersonResponse.followedByFollowing(row));
            picked.add(row.getId());
        }
        int remaining = RECOMMEND_MAX - items.size();
        if (remaining > 0) {
            peopleMapper.findPopular(me, picked, remaining).stream()
                    .map(RecommendedPersonResponse::popular)
                    .forEach(items::add);
        }
        return new PeopleRecommendationResponse(items);
    }
}
