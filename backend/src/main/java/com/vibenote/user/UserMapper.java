package com.vibenote.user;

import com.vibenote.common.Level;
import com.vibenote.user.domain.User;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL: resources/mapper/user/UserMapper.xml */
@Mapper
public interface UserMapper {

    boolean existsByEmail(String email);

    boolean existsByNickname(String nickname);

    /** 그 회원을 뺀 다른 회원이 이 닉네임을 쓰는지 (대소문자 무시, F-03 수정). */
    boolean existsByNicknameExceptId(@Param("nickname") String nickname, @Param("id") long id);

    /** 생성된 id를 {@code user.id}에 채운다. */
    void insert(User user);

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    /** findById와 같지만 공유 잠금(FOR SHARE)으로 커밋된 최신 행을 읽는다. 잠금 순서를 users 먼저로 맞출 때 쓴다 (F-03). */
    Optional<User> findByIdForShare(long id);

    /** findById와 같지만 배타 잠금(FOR UPDATE)을 건다. 같은 회원의 요청을 줄 세울 때 쓴다 (F-05a 일일 한도). */
    Optional<User> findByIdForUpdate(long id);

    /**
     * null이 아닌 필드만 바꾼다 (bio·desiredJob·targetDate ''는 NULL로 지움. targetDate는 검증한 ISO 날짜 문자열). 모두
     * null이면 호출하지 않는다(SET 절이 빈다). 활성 회원만 바꾸며 바뀐 행 수를 돌려준다 (탈퇴 직후의 수정이 마스킹을 덮어쓰지 않게).
     */
    int updateProfile(
            @Param("id") long id,
            @Param("nickname") String nickname,
            @Param("bio") String bio,
            @Param("level") Level level,
            @Param("desiredJob") String desiredJob,
            @Param("dailyGoal") Integer dailyGoal,
            @Param("targetDate") String targetDate);

    /** 탈퇴 처리: status·withdrawn_at을 채우고 개인정보를 마스킹한다 (F-03 AC6). 활성 회원만 바꾸며 바뀐 행 수를 돌려준다. */
    int withdraw(long id);

    /**
     * 활성 회원의 role을 ADMIN으로 바꾼다 (F-00b AC6 AdminBootstrap). 맞는 행 수를 돌려주며 이미 ADMIN이어도 1이다
     * (Connector/J 기본 useAffectedRows=false는 바뀐 행이 아니라 찾은 행 수를 준다). 회원이 없거나 탈퇴했으면 0.
     */
    int promoteToAdmin(String email);

    /** 활성 회원의 비밀번호 해시를 바꾼다 (WP-3 AC17). 바뀐 행 수. */
    int updatePasswordHash(@Param("id") long id, @Param("passwordHash") String passwordHash);

    /** 배포 서버 데모 회원(ACTIVE)의 비밀번호 해시를 바꾼다 (WP-2 AC13). 바뀐 행 수(찾은 행 수)를 돌려준다. */
    int resetPasswordHash(
            @Param("emails") List<String> emails, @Param("passwordHash") String passwordHash);
}
