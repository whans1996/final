package com.vibenote.analysis.share;

import com.vibenote.analysis.AnalysisService;
import com.vibenote.analysis.AnalysisStatus;
import com.vibenote.analysis.share.ShareLinkMapper.NewShareLinkHolder;
import com.vibenote.analysis.share.dto.ShareLinkCreatedResponse;
import com.vibenote.analysis.share.dto.ShareLinkCurrentResponse;
import com.vibenote.analysis.share.dto.ShareLinkResponse;
import com.vibenote.common.config.ClockConfig;
import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 비밀 링크 (WP-1 P11·R3, docs/specs/WP-1-visibility-security.md AC16~AC18). 주인이 DONE 분석마다 활성 링크를
 * {@value #MAX_ACTIVE}개까지 만들고, 토큰을 가진 사람은 그 분석의 공개 GET을 공개 분석의 남과 같은 범위로 본다(볼 수 있는지는 {@code
 * AnalysisMapper} "viewable"이 판단한다).
 */
@Service
public class ShareLinkService {

    /** 분석당 활성 링크 상한 (AC16). */
    static final int MAX_ACTIVE = 5;

    /** 목록에 넣는 만료·취소 링크 수 (AC17, 활성 링크는 모두 넣는다). */
    static final int INACTIVE_LIST_LIMIT = 50;

    /** 받는 기간(일) (AC16). */
    static final Set<Integer> ALLOWED_DAYS = Set.of(1, 7, 30);

    private final ShareLinkMapper shareLinkMapper;
    private final AnalysisService analysisService;
    private final Clock clock;

    public ShareLinkService(
            ShareLinkMapper shareLinkMapper, AnalysisService analysisService, Clock clock) {
        this.shareLinkMapper = shareLinkMapper;
        this.analysisService = analysisService;
        this.clock = clock;
    }

    /**
     * 내 DONE 분석의 새 링크 (AC16). 기간이 1·7·30이 아니면 COMMON_400, 내 미삭제 분석이 아니면 ANALYSIS_404, DONE이 아니면
     * ANALYSIS_006, 활성 링크가 상한이면 ANALYSIS_012. 분석 행을 잠가 동시에 만들어도 상한을 넘지 않는다.
     */
    @Transactional
    public ShareLinkCreatedResponse create(long userId, long analysisId, Integer expiresInDays) {
        if (expiresInDays == null || !ALLOWED_DAYS.contains(expiresInDays)) {
            throw new BusinessException(
                    ErrorCode.COMMON_400, Map.of("expiresInDays", "1·7·30 중 하나여야 합니다."));
        }
        String status =
                shareLinkMapper
                        .lockOwnedStatus(analysisId, userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
        if (!AnalysisStatus.DONE.name().equals(status)) {
            throw new BusinessException(ErrorCode.ANALYSIS_006);
        }
        LocalDateTime now = now();
        if (shareLinkMapper.countActive(analysisId, now) >= MAX_ACTIVE) {
            ErrorCode code = ErrorCode.ANALYSIS_012;
            throw new BusinessException(
                    code, code.message().replace("{max}", String.valueOf(MAX_ACTIVE)), null);
        }
        String token = ShareTokens.generate();
        NewShareLinkHolder link =
                new NewShareLinkHolder(
                        analysisId,
                        ShareTokens.hashOrNull(token),
                        now.plusDays(expiresInDays),
                        now);
        shareLinkMapper.insert(link);
        return new ShareLinkCreatedResponse(link.id, token, offset(link.expiresAt));
    }

    /** 내 분석의 링크 목록, 만든 최신순 (AC17). 내 미삭제 분석이 아니면 ANALYSIS_404. */
    @Transactional(readOnly = true)
    public List<ShareLinkResponse> list(long userId, long analysisId) {
        analysisService.checkOwned(userId, analysisId);
        LocalDateTime now = now();
        return shareLinkMapper.findByAnalysis(analysisId, now, INACTIVE_LIST_LIMIT).stream()
                .map(
                        r ->
                                new ShareLinkResponse(
                                        r.id(),
                                        offset(r.createdAt()),
                                        offset(r.expiresAt()),
                                        ShareLinkStatus.of(r.expiresAt(), r.revokedAt(), now)))
                .toList();
    }

    /**
     * 링크를 취소한다 (AC17). 행은 남기고 revoked_at을 채운다. 이미 취소됐어도 성공(멱등). 내 미삭제 분석이 아니면 ANALYSIS_404, 이 분석의
     * 링크가 아니면 ANALYSIS_013.
     */
    @Transactional
    public void revoke(long userId, long analysisId, long linkId) {
        analysisService.checkOwned(userId, analysisId);
        if (shareLinkMapper.revoke(analysisId, linkId, now()) == 0
                && !shareLinkMapper.existsInAnalysis(analysisId, linkId)) {
            throw new BusinessException(ErrorCode.ANALYSIS_013);
        }
    }

    /** 토큰이 가리키는 분석 (AC18). 토큰이 없거나 형식이 틀리거나, 만료·취소됐거나, 분석이 삭제·미완료·주인 탈퇴면 ANALYSIS_404. */
    @Transactional(readOnly = true)
    public ShareLinkCurrentResponse current(String token) {
        String hash = ShareTokens.hashOrNull(token);
        if (hash == null) {
            throw new BusinessException(ErrorCode.ANALYSIS_404);
        }
        return shareLinkMapper
                .findActiveTarget(hash, now())
                .map(t -> new ShareLinkCurrentResponse(t.analysisId(), offset(t.expiresAt())))
                .orElseThrow(() -> new BusinessException(ErrorCode.ANALYSIS_404));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    private static OffsetDateTime offset(LocalDateTime time) {
        return time.atZone(ClockConfig.ZONE).toOffsetDateTime();
    }
}
