package com.vibenote.job.career;

import com.vibenote.job.JobRole;
import com.vibenote.job.career.dto.CareerGoalRequest;
import com.vibenote.job.career.dto.CareerGoalResponse;
import com.vibenote.user.UserService;
import com.vibenote.user.domain.User;
import com.vibenote.user.dto.UpdateProfileRequest;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 취업 목표 (UX-7 AC81·AC82). 채용 직무를 바꾸면 NCS 희망 직무(users.desired_job)도 {@link CareerJobRole} 매핑으로 바꾼다.
 * 직무가 그대로면 NCS 직무를 건드리지 않아 이관된 회원(보안·아키텍처·테스트 → 아직 모름)의 기존 직무 지도가 남는다 (AC91).
 *
 * <p>공고 본문은 로그·알림·공개 프로필에 내보내지 않는다 (AC92). 이 클래스는 본문을 로그로 남기지 않는다.
 */
@Service
public class CareerGoalService {

    private final CareerGoalMapper mapper;
    private final UserService userService;

    public CareerGoalService(CareerGoalMapper mapper, UserService userService) {
        this.mapper = mapper;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public CareerGoalResponse get(long userId) {
        User me = userService.getActiveMember(userId);
        return toResponse(me, mapper.findByUserId(userId));
    }

    /** 저장한다. 직무가 바뀌었거나 처음 정하면 NCS 희망 직무도 매핑 값으로 바꾼다 (아직 모름이면 지운다). */
    @Transactional
    public CareerGoalResponse put(long userId, CareerGoalRequest request) {
        userService.getActiveMember(userId);
        CareerJobRole role = CareerJobRole.valueOf(request.jobRole());
        Optional<CareerGoal> before = mapper.findByUserId(userId);
        mapper.upsert(userId, role.name(), request.company(), request.postingText());
        if (before.isEmpty() || !role.name().equals(before.get().jobRole())) {
            JobRole ncs = role.ncsJob();
            userService.updateMe(
                    userId,
                    new UpdateProfileRequest(
                            null, null, null, ncs == null ? "" : ncs.name(), null, null));
        }
        return get(userId);
    }

    /** "공고 지우기": 목표 회사·공고 본문을 지우고 직무는 남긴다. 목표가 없으면 그대로 빈 목표를 준다. */
    @Transactional
    public CareerGoalResponse clearPosting(long userId) {
        userService.getActiveMember(userId);
        mapper.clearPosting(userId);
        return get(userId);
    }

    /** 회원 탈퇴 때 목표(공고 본문 포함)를 지운다. */
    @Transactional
    public void removeAllOf(long userId) {
        mapper.deleteByUserId(userId);
    }

    /** 준비도 계산용 (없으면 empty). */
    Optional<CareerGoal> find(long userId) {
        return mapper.findByUserId(userId);
    }

    /** 목표 직무 이름({@link CareerJobRole}), 정하지 않았으면 null. 다른 도메인(팀 레이더 FR-1h)이 읽는다 (#596). */
    @Transactional(readOnly = true)
    public String jobRoleOf(long userId) {
        return mapper.findByUserId(userId).map(CareerGoal::jobRole).orElse(null);
    }

    private static CareerGoalResponse toResponse(User me, Optional<CareerGoal> goal) {
        if (goal.isEmpty()) {
            return new CareerGoalResponse(
                    false, null, null, me.getDesiredJob(), null, null, me.getTargetDate(), null);
        }
        CareerGoal g = goal.get();
        String name = CareerJobRole.parse(g.jobRole()).map(CareerJobRole::label).orElse(null);
        return new CareerGoalResponse(
                true,
                g.jobRole(),
                name,
                me.getDesiredJob(),
                g.company(),
                g.postingText(),
                me.getTargetDate(),
                g.updatedAt());
    }
}
