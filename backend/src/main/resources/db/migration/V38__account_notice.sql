-- WP-3 계정·고지 (docs/specs/WP-3-account-notice.md 4절, #360)
-- 가입 초대 코드(AC1~AC7), 가입 동의 기록(AC1), Refresh family·재사용 감지(AC20~AC23),
-- 팀 초대 코드 만료(AC25·AC26), 알림 종류별 끄기(AC27·AC28)

-- 가입 초대 코드. 원문은 만들 때 한 번만 보이고 DB에는 정규화한 원문의 SHA-256 hex만 둔다 (AC6)
CREATE TABLE signup_invites (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    code_hash  CHAR(64)    NOT NULL COMMENT '정규화(대문자, - 공백 제거)한 원문의 SHA-256 hex',
    label      VARCHAR(50) NOT NULL COMMENT '운영자가 붙인 이름표 (예: 12/24 발표 청중)',
    max_uses   INT         NOT NULL,
    used_count INT         NOT NULL DEFAULT 0,
    expires_at DATETIME    NOT NULL,
    revoked_at DATETIME    NULL,
    created_by BIGINT      NULL COMMENT '만든 관리자. CLI(deploy/admin.sh)로 만들면 NULL',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_signup_invites_code_hash (code_hash),
    CONSTRAINT fk_signup_invites_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL
) COMMENT '가입 초대 코드 (WP-3, 7.8절 34)';

-- 가입 때 쓴 초대 코드와 동의한 고지 버전·시각. 기존 회원·데모 회원은 NULL
ALTER TABLE users
    ADD COLUMN signup_invite_id BIGINT      NULL COMMENT '가입 때 쓴 초대 코드 (WP-3 AC1)',
    ADD COLUMN terms_version    VARCHAR(20) NULL COMMENT '동의한 고지 버전 (app.terms.version)',
    ADD COLUMN terms_agreed_at  DATETIME    NULL COMMENT '고지·만 14세 이상 동의 시각',
    ADD CONSTRAINT fk_users_signup_invite FOREIGN KEY (signup_invite_id) REFERENCES signup_invites (id) ON DELETE SET NULL;

-- Refresh 로그인 묶음(family)과 회전 시각. 회전한 행은 지우지 않고 rotated_at을 채워 재사용을 알아챈다 (AC20~AC23)
ALTER TABLE refresh_tokens
    ADD COLUMN family_id  CHAR(36) NULL COMMENT '로그인 한 번에서 이어진 토큰 묶음 (UUID)',
    ADD COLUMN rotated_at DATETIME NULL COMMENT '재발급으로 회전된 시각. NULL이면 아직 쓸 수 있다';

UPDATE refresh_tokens SET family_id = UUID() WHERE family_id IS NULL;

ALTER TABLE refresh_tokens
    MODIFY COLUMN family_id CHAR(36) NOT NULL COMMENT '로그인 한 번에서 이어진 토큰 묶음 (UUID)',
    ADD KEY idx_refresh_tokens_family (family_id);

-- 팀 초대 코드 만료 (J6). 기존 팀은 적용 시각 + 7일 (AC25)
ALTER TABLE teams
    ADD COLUMN invite_code_expires_at DATETIME NULL COMMENT '초대 코드 만료 시각 (만들거나 다시 만든 뒤 7일)';

UPDATE teams SET invite_code_expires_at = NOW() + INTERVAL 7 DAY WHERE invite_code_expires_at IS NULL;

-- 기본값을 두어 직접 넣는 행(데모 시드·테스트)도 7일 뒤 만료가 된다. 앱은 값을 직접 넣는다
ALTER TABLE teams
    MODIFY COLUMN invite_code_expires_at DATETIME NOT NULL DEFAULT (CURRENT_TIMESTAMP + INTERVAL 7 DAY)
        COMMENT '초대 코드 만료 시각 (만들거나 다시 만든 뒤 7일)';

-- 알림 종류별 끄기 (I11). 행이 있으면 그 종류를 끈 것이다 (AC27·AC28)
CREATE TABLE notification_mutes (
    user_id    BIGINT      NOT NULL,
    type       VARCHAR(40) NOT NULL COMMENT 'NotificationType 이름',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, type),
    CONSTRAINT fk_notification_mutes_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) COMMENT '끈 알림 종류 (WP-3 I11)';
