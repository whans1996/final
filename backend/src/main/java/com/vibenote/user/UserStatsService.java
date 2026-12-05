package com.vibenote.user;

import com.vibenote.user.dto.UserStatsResponse;
import org.springframework.stereotype.Service;

/** 프로필 학습 통계 (F-03 AC3). */
@Service
public class UserStatsService {

    private final UserService userService;
    private final UserStatsMapper userStatsMapper;

    public UserStatsService(UserService userService, UserStatsMapper userStatsMapper) {
        this.userService = userService;
        this.userStatsMapper = userStatsMapper;
    }

    /** 없거나 탈퇴한 회원이면 USER_404. viewerId가 본인이 아니면(비회원은 null) 분석 수에 공개 분석만 센다 (WP-1 AC21, V3). */
    public UserStatsResponse getStats(long userId, Long viewerId) {
        userService.getPublicMember(userId);
        boolean self = viewerId != null && viewerId == userId;
        return userStatsMapper.countByUser(userId, !self);
    }
}
