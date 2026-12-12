package com.vibenote.user.invite;

import com.vibenote.common.exception.BusinessException;
import com.vibenote.common.exception.ErrorCode;
import com.vibenote.user.invite.SignupInviteMapper.NewSignupInvite;
import com.vibenote.user.invite.dto.SignupInviteRequest;
import com.vibenote.user.invite.dto.SignupInviteResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 가입 초대 코드 (docs/specs/WP-3-account-notice.md AC1~AC3·AC6, 기획서 7.8절 34). 관리자 API와 가입이 쓴다. 배포 VM의 첫
 * 운영자는 {@code deploy/admin.sh invite}로 같은 형식의 코드를 만든다 (AC7).
 */
@Service
public class SignupInviteService {

    /** 해시가 겹치면 새로 뽑아 다시 시도하는 횟수 (31^12라 사실상 일어나지 않는다). */
    static final int CODE_RETRIES = 3;

    private final SignupInviteMapper mapper;
    private final Clock clock;

    public SignupInviteService(SignupInviteMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    /** 원문 코드는 이 응답에만 있다. 만료는 오늘(서울) + validDays 날짜의 23:59:59다. */
    @Transactional
    public SignupInviteResponse create(long adminId, SignupInviteRequest request) {
        LocalDateTime now = now();
        LocalDateTime expiresAt =
                LocalDate.now(clock).plusDays(request.validDays()).atTime(LocalTime.of(23, 59, 59));
        for (int attempt = 0; ; attempt++) {
            String code = SignupInviteCodes.generate();
            NewSignupInvite row =
                    new NewSignupInvite(
                            SignupInviteCodes.hash(code),
                            request.label(),
                            request.maxUses(),
                            expiresAt,
                            adminId,
                            now);
            try {
                mapper.insert(row);
            } catch (DuplicateKeyException e) {
                if (attempt >= CODE_RETRIES) {
                    throw e;
                }
                continue;
            }
            return SignupInviteResponse.of(mapper.findById(row.getId()), code);
        }
    }

    @Transactional(readOnly = true)
    public List<SignupInviteResponse> list() {
        return mapper.findAll().stream().map(i -> SignupInviteResponse.of(i, null)).toList();
    }

    /** 이미 취소한 코드여도 그대로 끝낸다. 없는 id면 INVITE_404. */
    @Transactional
    public void revoke(long id) {
        if (mapper.findById(id) == null) {
            throw new BusinessException(ErrorCode.INVITE_404);
        }
        mapper.revoke(id, now());
    }

    /**
     * 가입 트랜잭션 안에서 부른다: 쓸 수 있는 코드 행을 배타 잠금하고 id를 돌려준다. 없음·틀림·만료·취소·소진은 구분하지 않고 USER_004
     * (details.inviteCode). 회원 행을 넣은 뒤 {@link #markUsed}로 사용 수를 늘린다. 잠금은 트랜잭션 끝까지 남으므로 남은 사용 수가 1인
     * 코드로 동시에 가입해도 하나만 통과한다 (AC3).
     */
    @Transactional
    public long lockUsable(String rawCode) {
        String normalized = SignupInviteCodes.normalize(rawCode);
        Long id =
                normalized.isEmpty()
                        ? null
                        : mapper.lockUsableByHash(SignupInviteCodes.hash(normalized));
        if (id == null) {
            throw new BusinessException(
                    ErrorCode.USER_004, Map.of("inviteCode", ErrorCode.USER_004.message()));
        }
        return id;
    }

    /** {@link #lockUsable}로 잠근 코드의 사용 수를 하나 늘린다. 회원 행을 넣은 뒤에 부르므로 가입이 실패하면 늘지 않는다 (AC3). */
    @Transactional
    public void markUsed(long id) {
        mapper.incrementUsed(id);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
