package com.vibenote.notification;

import com.vibenote.notification.domain.NotificationRow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/notification/NotificationMapper.xml */
@Mapper
public interface NotificationMapper {

    /** 받는 사람이 활성 회원일 때만 넣는다 (한 문장, 넣은 행 수 0 또는 1). */
    int insertForActive(
            @Param("recipientId") long recipientId,
            @Param("type") NotificationType type,
            @Param("actorId") Long actorId,
            @Param("message") String message,
            @Param("link") String link,
            @Param("createdAt") LocalDateTime createdAt);

    boolean existsUnread(
            @Param("recipientId") long recipientId,
            @Param("type") NotificationType type,
            @Param("actorId") long actorId);

    /** {@code since} 이후 만든 그 종류 알림이 있는지 (A NT-2 AC6·AC10). */
    boolean existsSince(
            @Param("recipientId") long recipientId,
            @Param("type") NotificationType type,
            @Param("since") LocalDateTime since);

    /** {@code before} 전에 만든 그 종류의 안 읽은 알림을 읽음으로 (A NT-2 AC7). 바꾼 행 수. */
    int markReadBefore(
            @Param("recipientId") long recipientId,
            @Param("type") NotificationType type,
            @Param("before") LocalDateTime before,
            @Param("readAt") LocalDateTime readAt);

    long countByRecipient(long recipientId);

    /** unreadOnly면 안 읽은 알림만 (WP-13b AC15). */
    List<NotificationRow> findPage(
            @Param("recipientId") long recipientId,
            @Param("unreadOnly") boolean unreadOnly,
            @Param("size") int size,
            @Param("offset") long offset);

    long countUnread(long recipientId);

    /** 안 읽은 내 알림이면 읽음으로. 바꾼 행 수. */
    int markRead(
            @Param("id") long id,
            @Param("recipientId") long recipientId,
            @Param("readAt") LocalDateTime readAt);

    boolean existsOwned(@Param("id") long id, @Param("recipientId") long recipientId);

    int markAllRead(@Param("recipientId") long recipientId, @Param("readAt") LocalDateTime readAt);

    int deleteByRecipient(long recipientId);

    // ── 알림 종류별 끄기 (WP-3 AC27·AC28) ──

    List<String> findMutedTypes(long userId);

    void insertMute(
            @Param("userId") long userId,
            @Param("type") NotificationType type,
            @Param("createdAt") LocalDateTime createdAt);

    void deleteMute(@Param("userId") long userId, @Param("type") NotificationType type);

    void deleteMutesOf(long userId);

    int deleteCreatedBefore(LocalDateTime cutoff);
}
