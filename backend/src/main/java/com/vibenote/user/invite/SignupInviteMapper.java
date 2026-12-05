package com.vibenote.user.invite;

import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/user/SignupInviteMapper.xml. 만료 비교는 DB 시계(NOW())로 한다. */
@Mapper
public interface SignupInviteMapper {

    /** {@code invite.id}를 채운다. 해시가 이미 있으면 uk_signup_invites_code_hash 위반(DuplicateKeyException). */
    void insert(NewSignupInvite invite);

    /** 최근 만든 순 (created_at DESC, id DESC). */
    List<SignupInvite> findAll();

    SignupInvite findById(long id);

    /** 지금 쓸 수 있는(취소·만료 안 됨, 사용 수 남음) 코드 행의 id를 배타 잠금으로 읽는다. 없으면 null (AC2·AC3). */
    Long lockUsableByHash(String codeHash);

    int incrementUsed(long id);

    /** 아직 취소하지 않았을 때만 revoked_at을 채운다. */
    int revoke(@Param("id") long id, @Param("revokedAt") LocalDateTime revokedAt);

    /** 새 행. MyBatis가 생성 키를 넣을 수 있게 record가 아닌 클래스다. */
    final class NewSignupInvite {
        private Long id;
        private final String codeHash;
        private final String label;
        private final int maxUses;
        private final LocalDateTime expiresAt;
        private final Long createdBy;
        private final LocalDateTime createdAt;

        public NewSignupInvite(
                String codeHash,
                String label,
                int maxUses,
                LocalDateTime expiresAt,
                Long createdBy,
                LocalDateTime createdAt) {
            this.codeHash = codeHash;
            this.label = label;
            this.maxUses = maxUses;
            this.expiresAt = expiresAt;
            this.createdBy = createdBy;
            this.createdAt = createdAt;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getCodeHash() {
            return codeHash;
        }

        public String getLabel() {
            return label;
        }

        public int getMaxUses() {
            return maxUses;
        }

        public LocalDateTime getExpiresAt() {
            return expiresAt;
        }

        public Long getCreatedBy() {
            return createdBy;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }

    /** signup_invites 행. */
    record SignupInvite(
            Long id,
            String codeHash,
            String label,
            int maxUses,
            int usedCount,
            LocalDateTime expiresAt,
            LocalDateTime revokedAt,
            Long createdBy,
            LocalDateTime createdAt) {}
}
