package com.vibenote.user.onboarding;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.UserService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** 가입 직후 3질문·말풍선 도움말 기록 (FR-1b AC19·AC21~AC23·AC26). PC를 바꿔도 같게 BE에 둔다. 행이 없으면 아직 아무것도 안 한 회원이다. */
@Service
public class OnboardingService {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<String>> KEYS = new TypeReference<>() {};

    /** 회원 한 명이 남길 수 있는 말풍선 key 수 (요청 한 번의 상한과 같다). */
    static final int MAX_KEYS = 100;

    private final OnboardingMapper mapper;
    private final UserService userService;
    private final Clock clock;

    public OnboardingService(OnboardingMapper mapper, UserService userService, Clock clock) {
        this.mapper = mapper;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UserOnboardingResponse get(long userId) {
        userService.getActiveMember(userId);
        return mapper.findByUserId(userId)
                .map(
                        r ->
                                new UserOnboardingResponse(
                                        r.welcomeDoneAt(), r.hasProject(), keys(r.coachSeen())))
                .orElseGet(() -> new UserOnboardingResponse(null, null, List.of()));
    }

    /**
     * 보낸 필드만 바꾼다. 3질문을 마친 시각은 처음 것을 지킨다 (AC19). 말풍선 key는 이미 본 것에 더하고(다른 탭·PC가 남긴 것을 덮어쓰지 않는다) 빈
     * 배열이면 모두 지운다 (AC23 다시 보기).
     *
     * <p>회원 행을 잠가 같은 회원의 PUT을 차례로 처리한다: 읽고 더해 쓰는 사이에 다른 PUT이 끼지 않고, 빈 행 만들기(INSERT IGNORE의 공유 잠금)와
     * UPDATE가 서로 기다리다 교착하지 않는다 (reviewer).
     */
    @Transactional
    public UserOnboardingResponse put(long userId, UserOnboardingRequest request) {
        userService.lockActiveMember(userId);
        mapper.insertIfAbsent(userId);
        if (Boolean.TRUE.equals(request.welcomeDone())) {
            mapper.markWelcomeDone(userId, LocalDateTime.now(clock));
        }
        if (request.hasProject() != null) mapper.updateHasProject(userId, request.hasProject());
        if (request.coachSeen() != null) {
            LinkedHashSet<String> seen = new LinkedHashSet<>();
            if (!request.coachSeen().isEmpty()) {
                mapper.findByUserId(userId).ifPresent(r -> seen.addAll(keys(r.coachSeen())));
                seen.addAll(request.coachSeen());
            }
            if (seen.size() > MAX_KEYS) throw new BusinessException(ErrorCode.COMMON_400);
            mapper.updateCoachSeen(userId, JSON.writeValueAsString(List.copyOf(seen)));
        }
        return get(userId);
    }

    /** 회원 탈퇴 때 지운다. */
    @Transactional
    public void removeAllOf(long userId) {
        mapper.deleteByUserId(userId);
    }

    private static List<String> keys(String json) {
        return json == null || json.isBlank() ? List.of() : JSON.readValue(json, KEYS);
    }
}
