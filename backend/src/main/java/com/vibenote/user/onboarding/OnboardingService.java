package com.vibenote.user.onboarding;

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

    /** 보낸 필드만 바꾼다. 3질문을 마친 시각은 처음 것을 지킨다 (AC19). 말풍선 key는 겹치지 않게 순서대로 남긴다. */
    @Transactional
    public UserOnboardingResponse put(long userId, UserOnboardingRequest request) {
        userService.getActiveMember(userId);
        mapper.insertIfAbsent(userId);
        if (Boolean.TRUE.equals(request.welcomeDone())) {
            mapper.markWelcomeDone(userId, LocalDateTime.now(clock));
        } else if (Boolean.FALSE.equals(request.welcomeDone())) {
            mapper.clearWelcomeDone(userId);
        }
        if (request.hasProject() != null) mapper.updateHasProject(userId, request.hasProject());
        if (request.coachSeen() != null) {
            List<String> unique = List.copyOf(new LinkedHashSet<>(request.coachSeen()));
            mapper.updateCoachSeen(userId, JSON.writeValueAsString(unique));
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
