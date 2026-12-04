package com.vibenote.analysis;

import com.vibenote.common.security.AuthUser;

/**
 * 분석 공개 GET을 요청한 사람 (docs/specs/WP-1-visibility-security.md 3절). 비회원이면 {@code userId}가 null이다. PR②가
 * 비밀 링크 토큰 해시를 더한다.
 *
 * @param userId 로그인한 회원 id. 비회원이면 null
 */
public record AnalysisViewer(Long userId) {

    /** 비회원(토큰 없음)이면 user가 null이다. */
    public static AnalysisViewer of(AuthUser user) {
        return new AnalysisViewer(user == null ? null : user.id());
    }

    public static AnalysisViewer member(long userId) {
        return new AnalysisViewer(userId);
    }

    public boolean isOwnerOf(long ownerId) {
        return userId != null && userId.longValue() == ownerId;
    }
}
