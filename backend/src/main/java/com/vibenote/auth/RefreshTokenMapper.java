package com.vibenote.auth;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/auth/RefreshTokenMapper.xml. 시간 비교는 DB 시계(NOW())로만 한다. */
@Mapper
public interface RefreshTokenMapper {

    /**
     * 만료 시각 = 지금 + validitySeconds. 활성 회원일 때만 넣고 넣은 행 수(0 또는 1)를 돌려준다 (F-03). familyId는 로그인 한 번에서
     * 이어진 토큰 묶음이다 (WP-3 AC20).
     */
    int insert(
            @Param("userId") long userId,
            @Param("tokenHash") String tokenHash,
            @Param("validitySeconds") long validitySeconds,
            @Param("familyId") String familyId);

    /** {@code graceSeconds}는 회전된 지 이 초 안이면 {@code rotatedWithinGrace}를 true로 계산한다 (WP-3 AC21). */
    Optional<StoredRefreshToken> findByHash(
            @Param("tokenHash") String tokenHash, @Param("graceSeconds") long graceSeconds);

    /** 아직 회전되지 않았을 때만 rotated_at을 채운다. 0이면 다른 요청이 먼저 회전했다 (WP-3 AC23). */
    int markRotated(String tokenHash);

    int deleteByHash(String tokenHash);

    /** 그 로그인 묶음의 행을 모두 지운다 (재사용 감지 AC22, 로그아웃). */
    int deleteByFamily(String familyId);

    /** 그 회원의 만료된 행 id (발급할 때 정리, AC23). 잠그지 않는다. */
    List<Long> findExpiredIdsOf(long userId);

    /** 만료된 행만 PK로 지운다. ids는 비어 있지 않아야 한다. */
    int deleteExpiredByIds(@Param("ids") List<Long> ids);

    /** 그 회원의 토큰을 모두 지운다 (탈퇴 F-03, 비밀번호 변경·모든 기기 로그아웃 WP-3). */
    int deleteByUserId(long userId);

    /**
     * refresh_tokens 행. {@code expired}·{@code rotated}·{@code rotatedWithinGrace}는 조회 시점에 DB가
     * 계산한다.
     */
    record StoredRefreshToken(
            long id,
            long userId,
            String familyId,
            boolean expired,
            boolean rotated,
            boolean rotatedWithinGrace) {}
}
