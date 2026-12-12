package com.vibenote.team;

import com.vibenote.notification.NotificationService;
import com.vibenote.notification.NotificationType;
import com.vibenote.team.domain.TeamMember;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 팀 활동 알림 (NT-2 AC11~AC15). 팀 Service가 users → teams를 잠근 트랜잭션 안에서 받는 사람을 정해 두고, <b>커밋된 뒤</b> 새
 * 트랜잭션에서 넣는다. 알림 INSERT는 받는 사람 users 행에 공유 잠금을 거는데, 팀 행을 잡은 채로 다른 회원 행을 기다리면 그 회원의 떠나기·가입(users →
 * teams)과 잠금 순서가 엇갈려 교착이 날 수 있기 때문이다. 거절·롤백된 요청은 커밋되지 않으므로 알림도 없다. 넣기 실패는 로그만 남기고 요청 결과를 바꾸지 않는다.
 */
@Component
public class TeamNotifier {

    private static final Logger log = LoggerFactory.getLogger(TeamNotifier.class);

    /** 알림 문장에 끼우는 제목·팀 이름 상한 (NT-2 1.2절). */
    static final int NAME_MAX = 40;

    private final ApplicationEventPublisher events;
    private final TeamMapper teamMapper;
    private final NotificationService notificationService;
    private final TransactionTemplate newTransaction;

    public TeamNotifier(
            ApplicationEventPublisher events,
            TeamMapper teamMapper,
            NotificationService notificationService,
            PlatformTransactionManager txManager) {
        this.events = events;
        this.teamMapper = teamMapper;
        this.notificationService = notificationService;
        this.newTransaction = new TransactionTemplate(txManager);
        newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 팀 행을 잠근 상태에서 부른다. 일으킨 사람을 뺀 지금 팀원 모두에게 (AC11·AC12). */
    void toMembers(long teamId, long actorId, NotificationType type, String message, String link) {
        List<Long> recipients =
                teamMapper.findMembers(teamId).stream()
                        .map(TeamMember::getUserId)
                        .filter(id -> id != actorId)
                        .toList();
        publish(recipients, type, actorId, message, link);
    }

    /** 한 사람에게 (AC13~AC15). */
    void to(long recipientId, long actorId, NotificationType type, String message, String link) {
        publish(List.of(recipientId), type, actorId, message, link);
    }

    /** 문장에 끼우는 이름을 줄인다. */
    static String name(String value) {
        return NotificationService.clip(value, NAME_MAX);
    }

    private void publish(
            List<Long> recipients,
            NotificationType type,
            long actorId,
            String message,
            String link) {
        if (!recipients.isEmpty()) {
            events.publishEvent(new TeamNotification(recipients, type, actorId, message, link));
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void deliver(TeamNotification event) {
        for (long recipientId : event.recipients()) {
            try {
                newTransaction.executeWithoutResult(
                        status ->
                                notificationService.notify(
                                        recipientId,
                                        event.type(),
                                        event.actorId(),
                                        event.message(),
                                        event.link()));
            } catch (RuntimeException e) {
                log.warn("팀 알림 {}을 회원 {}에게 넣지 못함", event.type(), recipientId, e);
            }
        }
    }

    /** 커밋 뒤에 넣을 팀 알림. */
    record TeamNotification(
            List<Long> recipients,
            NotificationType type,
            long actorId,
            String message,
            String link) {}
}
