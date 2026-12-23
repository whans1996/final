package com.vibenote.analysis;

import com.vibenote.analysis.share.ShareTokens;
import com.vibenote.common.security.AuthUser;

/**
 * 분석 공개 GET을 요청한 사람 (docs/specs/WP-1-visibility-security.md 3절). 비회원이면 {@code userId}가 null이다. 비밀
 * 링크 토큰({@code X-Share-Token})을 보냈으면 그 해시를 함께 들고, 활성 링크가 가리키는 분석을 남과 같은 범위로 본다 (AC18).
 *
 * @param userId 로그인한 회원 id. 비회원이면 null
 * @param shareTokenHash 비밀 링크 토큰의 SHA-256 hex. 보내지 않았거나 형식이 틀리면 null
 */
public record AnalysisViewer(Long userId, String shareTokenHash) {

    /** 비회원(토큰 없음)이면 user가 null이다. */
    public static AnalysisViewer of(AuthUser user) {
        return of(user, null);
    }

    /** 공개 GET 6개용. shareToken은 {@code X-Share-Token} 헤더 원문(없으면 null). */
    public static AnalysisViewer of(AuthUser user, String shareToken) {
        return new AnalysisViewer(
                user == null ? null : user.id(), ShareTokens.hashOrNull(shareToken));
    }

    public static AnalysisViewer member(long userId) {
        return new AnalysisViewer(userId, null);
    }

    public boolean isOwnerOf(long ownerId) {
        return userId != null && userId.longValue() == ownerId;
    }
}
