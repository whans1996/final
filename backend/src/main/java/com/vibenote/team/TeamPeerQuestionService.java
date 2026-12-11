package com.vibenote.team;

import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.notification.NotificationService;
import com.vibenote.notification.NotificationType;
import com.vibenote.team.TeamPeerQuestionMapper.NewPeerQuestion;
import com.vibenote.team.domain.PeerQuestion;
import com.vibenote.team.dto.AnswerPeerQuestionRequest;
import com.vibenote.team.dto.CreatePeerQuestionRequest;
import com.vibenote.team.dto.PeerQuestionCreatedResponse;
import com.vibenote.team.dto.PeerQuestionResponse;
import com.vibenote.user.UserService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 팀 피어 질문 (WP-10 P13). 팀원에게 내 코드에 대한 질문을 보내고 답을 받는다 (LLM 없음). 판단 순서는 401 → 404 TEAM_404 → 400 검증 →
 * 404 대상 → 403 → 409 상한이다.
 */
@Service
public class TeamPeerQuestionService {

    static final int MAX_PENDING = 10;
    static final String SELF_MESSAGE = "나에게는 질문할 수 없습니다.";
    static final String BOX_MESSAGE = "box는 received 또는 sent여야 합니다.";
    static final String QUESTION_SENT = "질문을 보냈어요";
    static final String QUESTION_ANSWERED = "질문에 답했어요";

    private final TeamMapper teamMapper;
    private final TeamProjectMapper teamProjectMapper;
    private final TeamPeerQuestionMapper questionMapper;
    private final UserService userService;
    private final NotificationService notificationService;
    private final Validator validator;
    private final Clock clock;

    public TeamPeerQuestionService(
            TeamMapper teamMapper,
            TeamProjectMapper teamProjectMapper,
            TeamPeerQuestionMapper questionMapper,
            UserService userService,
            NotificationService notificationService,
            Validator validator,
            Clock clock) {
        this.teamMapper = teamMapper;
        this.teamProjectMapper = teamProjectMapper;
        this.questionMapper = questionMapper;
        this.userService = userService;
        this.notificationService = notificationService;
        this.validator = validator;
        this.clock = clock;
    }

    /**
     * 질문을 보낸다 (AC21·AC22). 보낸 사람 행을 잠가 같은 사람의 동시 요청이 상한(답을 기다리는 질문 10개)을 함께 넘지 못하게 한다. 받은 사람에게
     * PEER_QUESTION 알림.
     *
     * <p>잠금 순서 (#422): 잠그지 않고 검증(TEAM_404 → 400 → TEAM_005 → TEAM_016)한 뒤 보낸 사람·받는 사람 회원 행을 id 순으로
     * 잠그고 팀 행을 잠근 다음, 두 사람이 아직 멤버인지 다시 본다. INSERT가 받는 사람 행에 FK 공유 락을 잡으므로, 받는 사람의 떠나기(자기 회원 행 → 팀
     * 행)와 순서가 엇갈리면 교착이 난다.
     *
     * <p>잠그기 전 일반 SELECT가 REPEATABLE READ 스냅샷을 잡으면 잠금을 기다린 사이 커밋된 같은 사람의 질문을 {@code countPending}이
     * 못 봐 상한을 넘는다. 그래서 READ COMMITTED로 실행해 잠근 뒤의 조회가 최신 커밋을 보게 한다 (#422 리뷰, {@code
     * QuizService.submit}과 같은 방식).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PeerQuestionCreatedResponse create(
            long teamId, long userId, CreatePeerQuestionRequest request) {
        userService.getActiveMember(userId);
        requireMember(teamId, userId);
        validate(request);
        long toUserId = request.toUserId();
        if (toUserId == userId) {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("toUserId", SELF_MESSAGE));
        }
        if (teamMapper.findRole(teamId, toUserId) == null) {
            throw new BusinessException(ErrorCode.TEAM_005);
        }
        Long projectId = request.projectId();
        if (projectId != null && teamProjectMapper.findInTeam(teamId, projectId) == null) {
            throw new BusinessException(ErrorCode.TEAM_016);
        }
        // 회원 행(작은 id → 큰 id) → 팀 행. 잠근 뒤의 조회는 잠금 읽기라 기다린 사이 떠난 것을 본다
        if (userId < toUserId) {
            userService.lockActiveMember(userId);
            userService.lockMember(toUserId);
        } else {
            userService.lockMember(toUserId);
            userService.lockActiveMember(userId);
        }
        if (teamMapper.findByIdForUpdate(teamId) == null
                || teamMapper.lockRole(teamId, userId) == null) {
            throw new BusinessException(ErrorCode.TEAM_404);
        }
        if (teamMapper.lockRole(teamId, toUserId) == null) {
            throw new BusinessException(ErrorCode.TEAM_005);
        }
        // 팀 프로젝트 삭제도 팀 행을 잠그므로 잠근 뒤 다시 본다. 기다린 사이 지워졌으면 FK 오류(500) 대신 TEAM_016 (#422 Codex). 같은 인자의
        // findInTeam은 1차 캐시에서 옛 결과가 오므로 잠금 조회로 본다
        if (projectId != null && !teamProjectMapper.lockInTeam(teamId, projectId)) {
            throw new BusinessException(ErrorCode.TEAM_016);
        }
        if (questionMapper.countPending(teamId, userId) >= MAX_PENDING) {
            throw new BusinessException(ErrorCode.TEAM_019);
        }
        LocalDateTime now = now();
        String path =
                request.path() == null || request.path().isBlank() ? null : request.path().strip();
        NewPeerQuestion row =
                new NewPeerQuestion(
                        teamId, userId, toUserId, projectId, path, request.question().strip(), now);
        questionMapper.insert(row);
        notificationService.notify(
                toUserId, NotificationType.PEER_QUESTION, userId, QUESTION_SENT, link(teamId));
        return new PeerQuestionCreatedResponse(
                row.getId(), now.atZone(ClockConfig.ZONE).toOffsetDateTime());
    }

    /** 받은 함·보낸 함 (AC24). box가 received·sent 밖이면 400. */
    @Transactional(readOnly = true)
    public List<PeerQuestionResponse> list(long teamId, long userId, String box) {
        userService.getActiveMember(userId);
        requireMember(teamId, userId);
        boolean received;
        if ("received".equals(box)) {
            received = true;
        } else if ("sent".equals(box)) {
            received = false;
        } else {
            throw new BusinessException(ErrorCode.COMMON_400, Map.of("box", BOX_MESSAGE));
        }
        return questionMapper.findBox(teamId, userId, received).stream()
                .map(PeerQuestionResponse::of)
                .toList();
    }

    /** 받은 사람이 답한다. 다시 보내면 고쳐 쓰고, 처음 답할 때만 보낸 사람에게 PEER_ANSWER 알림 (AC23). */
    @Transactional
    public PeerQuestionResponse answer(
            long teamId, long userId, long questionId, AnswerPeerQuestionRequest request) {
        userService.getActiveMember(userId);
        requireMember(teamId, userId);
        validate(request);
        PeerQuestion row = requireQuestion(teamId, questionId);
        if (row.getToUserId() != userId) {
            throw new BusinessException(ErrorCode.TEAM_020);
        }
        // 처음 답한 시각은 조건부 UPDATE 한 번으로 채운다: 동시에 두 번 보내도 1행만 바뀌어 알림은 한 번
        boolean first = questionMapper.markAnswered(questionId, now()) == 1;
        questionMapper.updateAnswer(questionId, request.answer().strip());
        if (first) {
            notificationService.notify(
                    row.getFromUserId(),
                    NotificationType.PEER_ANSWER,
                    userId,
                    QUESTION_ANSWERED,
                    link(teamId) + "&box=sent");
        }
        return PeerQuestionResponse.of(requireQuestion(teamId, questionId));
    }

    /** 보낸 사람만 지운다 (AC24). */
    @Transactional
    public void delete(long teamId, long userId, long questionId) {
        userService.getActiveMember(userId);
        requireMember(teamId, userId);
        PeerQuestion row = requireQuestion(teamId, questionId);
        if (row.getFromUserId() != userId) {
            throw new BusinessException(ErrorCode.TEAM_022);
        }
        questionMapper.delete(questionId);
    }

    /** 질문 탭 (받은 함). 답 알림은 질문한 사람이 보낸 함에서 보도록 {@code &box=sent}를 붙인다 (#422). */
    private static String link(long teamId) {
        return "/teams/" + teamId + "/status?tab=questions";
    }

    private void requireMember(long teamId, long userId) {
        if (teamMapper.findById(teamId) == null || teamMapper.findRole(teamId, userId) == null) {
            throw new BusinessException(ErrorCode.TEAM_404);
        }
    }

    private PeerQuestion requireQuestion(long teamId, long questionId) {
        PeerQuestion row = questionMapper.findInTeam(teamId, questionId);
        if (row == null) {
            throw new BusinessException(ErrorCode.TEAM_021);
        }
        return row;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    /** {@code @Valid}와 같은 제약을 멤버 확인 뒤에 검증하고 같은 형식({@code COMMON_400}, 필드별 details)으로 던진다. */
    private <T> void validate(T request) {
        Set<ConstraintViolation<T>> violations = validator.validate(request);
        if (violations.isEmpty()) return;
        Map<String, String> details = new LinkedHashMap<>();
        violations.stream()
                .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                .forEach(v -> details.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        throw new BusinessException(ErrorCode.COMMON_400, details);
    }
}
