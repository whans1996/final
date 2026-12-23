package com.vibenote.analysis.share;

import java.time.LocalDateTime;

/** 비밀 링크 상태 (WP-1 AC17). 취소가 만료보다 앞선다. */
public enum ShareLinkStatus {
    ACTIVE,
    EXPIRED,
    REVOKED;

    static ShareLinkStatus of(LocalDateTime expiresAt, LocalDateTime revokedAt, LocalDateTime now) {
        if (revokedAt != null) {
            return REVOKED;
        }
        return expiresAt.isAfter(now) ? ACTIVE : EXPIRED;
    }
}
