package com.vibenote.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 배포 서버(prod + demo)에서 데모 회원 비밀번호를 {@code DEMO_PASSWORD}로 다시 설정한다 (docs/specs/WP-2-deploy-base.md
 * AC13, R16). 데모 시드의 비밀번호는 저장소(data/demo/README.md)에 공개되어 있어 그대로 두면 누구나 데모 회원으로 로그인한다.
 *
 * <p>모든 싱글톤(Flyway 마이그레이션 포함)이 만들어진 뒤, 웹 서버가 요청을 받기 전에 돈다. 값 검사는 {@code ProdProfileGuard}(AC12)가
 * 한다.
 */
@Component
@Profile("prod & demo")
public class DemoPasswordReset implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(DemoPasswordReset.class);

    private final DemoProperties properties;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public DemoPasswordReset(
            DemoProperties properties, UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void afterSingletonsInstantiated() {
        reset();
    }

    /** 데모 회원(ACTIVE)의 비밀번호 해시를 바꾸고 바뀐 행 수를 돌려준다. */
    public int reset() {
        if (properties.emails().isEmpty()) {
            return 0;
        }
        int updated =
                userMapper.resetPasswordHash(
                        properties.emails(), passwordEncoder.encode(properties.password()));
        log.info("데모 회원 {}명의 비밀번호를 DEMO_PASSWORD로 다시 설정했습니다.", updated);
        return updated;
    }
}
