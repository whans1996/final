package com.vibenote.user;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.qa.CodeQuestionService;
import com.vibenote.auth.AuthService;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.concept.myquestion.MyQuestionService;
import com.vibenote.concept.note.ConceptNoteService;
import com.vibenote.concept.selfexplain.SelfExplanationService;
import com.vibenote.follow.FollowService;
import com.vibenote.job.career.CareerGoalService;
import com.vibenote.notification.NotificationService;
import com.vibenote.team.TeamService;
import com.vibenote.user.domain.User;
import com.vibenote.user.onboarding.OnboardingService;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원 탈퇴 (F-03 AC6~AC8).
 *
 * <p>UserService에 두지 않은 이유: AuthService가 이미 UserService를 쓰므로 UserService가 AuthService를 부르면 순환 의존이
 * 된다. 작성물(posts·comments·concept_reviews)과 퀴즈 기록·찜은 지우지 않고, 분석은 F-19 삭제처럼 지운다 (#91).
 */
@Service
public class UserWithdrawalService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final FollowService followService;
    private final TeamService teamService;
    private final AnalysisService analysisService;
    private final NotificationService notificationService;
    private final ConceptNoteService conceptNoteService;
    private final MyQuestionService myQuestionService;
    private final SelfExplanationService selfExplanationService;
    private final CodeQuestionService codeQuestionService;
    private final CareerGoalService careerGoalService;
    private final OnboardingService onboardingService;
    private final DemoProperties demoProperties;

    public UserWithdrawalService(
            UserService userService,
            PasswordEncoder passwordEncoder,
            AuthService authService,
            FollowService followService,
            TeamService teamService,
            AnalysisService analysisService,
            NotificationService notificationService,
            ConceptNoteService conceptNoteService,
            MyQuestionService myQuestionService,
            SelfExplanationService selfExplanationService,
            CodeQuestionService codeQuestionService,
            CareerGoalService careerGoalService,
            OnboardingService onboardingService,
            DemoProperties demoProperties) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.followService = followService;
        this.teamService = teamService;
        this.analysisService = analysisService;
        this.notificationService = notificationService;
        this.conceptNoteService = conceptNoteService;
        this.myQuestionService = myQuestionService;
        this.selfExplanationService = selfExplanationService;
        this.codeQuestionService = codeQuestionService;
        this.careerGoalService = careerGoalService;
        this.onboardingService = onboardingService;
        this.demoProperties = demoProperties;
    }

    /**
     * 비밀번호가 맞으면 한 트랜잭션에서 마스킹, 모든 기기의 Refresh 토큰 폐기, 팔로우 양방향 삭제, 팀 정리(팀장인 팀은 다음 팀원에게 넘기고 혼자면 삭제, 멤버
     * 행 삭제, F-20a AC10·WP-3 AC14), 분석 삭제(#91), 받은 알림·알림 끄기 설정 삭제(NT-1 AC9, WP-3 AC28), 카드 메모
     * 삭제(WP-13a AC7, 남에게 보이지 않는 개인 기록이라 남기지 않는다)와 내 문항 삭제(WP-7 AC13), 내 말로 쓴 설명 삭제(WP-7b AC32), 코드
     * 질문·사용 기록 삭제(WP-11 K2, 남의 분석에 한 질문 포함), 취업 목표·채용 공고 삭제(UX-7 AC92)를 한다. 틀리면 USER_001. demo 프로필의
     * 데모 회원이면 비밀번호를 보기 전에 USER_003이다 (WP-2 AC14: 배포 서버의 시연 계정을 남이 지우지 못하게).
     */
    @Transactional
    public void withdraw(long userId, String password) {
        // 잠금 읽기로 시작해 REPEATABLE READ 스냅샷이 회원 잠금 뒤에 잡히게 한다. 일반 SELECT로 시작하면 회원을 잠근 채 만든 팀(팀 만들기·가입)을
        // 뒤의 팀 목록 조회가 못 보고 멤버 행만 지워 팀장 없는 팀이 남는다 (WP-3 Codex 리뷰, TeamService.join Javadoc)
        User user = userService.lockActiveMember(userId);
        if (demoProperties.isDemoAccount(user.getEmail())) {
            throw new BusinessException(ErrorCode.USER_003);
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BusinessException(
                    ErrorCode.USER_001, Map.of("password", ErrorCode.USER_001.message()));
        }
        userService.markWithdrawn(userId);
        authService.revokeAll(userId);
        followService.removeAllOf(userId);
        teamService.removeAllOf(userId);
        analysisService.deleteAllOf(userId);
        notificationService.removeAllOf(userId);
        conceptNoteService.removeAllOf(userId);
        myQuestionService.removeAllOf(userId);
        selfExplanationService.removeAllOf(userId);
        codeQuestionService.removeAllOf(userId);
        careerGoalService.removeAllOf(userId);
        onboardingService.removeAllOf(userId); // FR-1b 3질문·말풍선 기록
    }
}
