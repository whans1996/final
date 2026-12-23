package com.vibenote.analysis.share;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 비밀 링크 (WP-1 P11, {@code analysis_share_links}). SQL은 mapper/analysis/ShareLinkMapper.xml. */
@Mapper
public interface ShareLinkMapper {

    /** 링크 한 줄. 토큰 해시는 담지 않는다. */
    record ShareLinkRow(
            long id, LocalDateTime createdAt, LocalDateTime expiresAt, LocalDateTime revokedAt) {}

    /** 토큰이 가리키는 분석과 만료 시각. */
    record ShareLinkTarget(long analysisId, LocalDateTime expiresAt) {}

    /**
     * 내 미삭제 분석의 상태를 행 잠금(FOR UPDATE)으로 읽는다. 같은 분석의 링크 만들기가 겹쳐도 활성 상한을 넘지 않게 한다. 내 것이 아니거나 삭제됐으면
     * empty.
     */
    Optional<String> lockOwnedStatus(
            @Param("analysisId") long analysisId, @Param("userId") long userId);

    /** 분석의 활성(취소 안 됐고 now 전에 만료되지 않은) 링크 수. */
    int countActive(@Param("analysisId") long analysisId, @Param("now") LocalDateTime now);

    /** 새 링크를 넣고 생성 키를 link.id에 채운다. */
    void insert(NewShareLinkHolder link);

    /** insert의 생성 키를 받는 가변 객체. */
    final class NewShareLinkHolder {
        public Long id;
        public final long analysisId;
        public final String tokenHash;
        public final LocalDateTime expiresAt;
        public final LocalDateTime createdAt;

        public NewShareLinkHolder(
                long analysisId,
                String tokenHash,
                LocalDateTime expiresAt,
                LocalDateTime createdAt) {
            this.analysisId = analysisId;
            this.tokenHash = tokenHash;
            this.expiresAt = expiresAt;
            this.createdAt = createdAt;
        }
    }

    /** 분석의 활성 링크 전부와 만료·취소 링크 최근 {@code inactiveLimit}개, 만든 최신순 (같은 시각이면 id 역순). */
    List<ShareLinkRow> findByAnalysis(
            @Param("analysisId") long analysisId,
            @Param("now") LocalDateTime now,
            @Param("inactiveLimit") int inactiveLimit);

    /** 이 분석의 링크인지. */
    boolean existsInAnalysis(@Param("analysisId") long analysisId, @Param("linkId") long linkId);

    /** 아직 취소 안 된 링크를 취소한다. 바꾼 행 수. */
    int revoke(
            @Param("analysisId") long analysisId,
            @Param("linkId") long linkId,
            @Param("now") LocalDateTime now);

    /** 활성 링크가 가리키는 DONE·미삭제·주인 ACTIVE 분석. 아니면 empty. */
    Optional<ShareLinkTarget> findActiveTarget(
            @Param("tokenHash") String tokenHash, @Param("now") LocalDateTime now);
}
