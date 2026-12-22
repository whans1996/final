-- FR-1b AC18·AC19·AC21~AC23·AC26 가입 직후 3질문·말풍선 도움말 기록 (docs/specs/FR-1-flow-redesign.md 2.2·4절).
-- PC를 바꿔도 같게 BE에 둔다. 행이 없으면 아직 아무것도 안 한 회원이다.
CREATE TABLE user_onboarding (
    user_id         BIGINT   NOT NULL,
    welcome_done_at DATETIME NULL COMMENT '3질문을 마치거나 건너뛴 시각 (AC19, 다시 묻지 않는다)',
    has_project     BOOLEAN  NULL COMMENT '3질문 ② 내 프로젝트가 있나 (모름이면 NULL)',
    coach_seen      JSON     NULL COMMENT '본 말풍선 key 배열 (AC21·AC22, "도움말 다시 보기"는 빈 배열로, AC23)',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    CONSTRAINT fk_user_onboarding_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
