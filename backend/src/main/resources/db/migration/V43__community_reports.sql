-- WP-13b A2 커뮤니티 글·댓글 신고. 회원 한 명이 대상 하나에 한 행(다시 신고하면 사유만 바뀐다).
-- post_id는 댓글 신고에도 그 댓글의 글을 넣어, 글이 지워지면 글과 그 댓글의 신고가 CASCADE로 함께 지워진다.
-- 댓글만 지워질 때(자리표시 포함)는 서비스가 그 댓글의 신고를 지운다. 회원은 soft delete(탈퇴)라 user_id CASCADE는 실제로는 일어나지 않는다.
CREATE TABLE community_reports (
    id          BIGINT                  NOT NULL AUTO_INCREMENT,
    user_id     BIGINT                  NOT NULL,
    target_type ENUM('POST', 'COMMENT') NOT NULL,
    target_id   BIGINT                  NOT NULL,
    post_id     BIGINT                  NOT NULL,
    reason      VARCHAR(20)             NOT NULL,
    created_at  DATETIME                NOT NULL,
    updated_at  DATETIME                NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_community_reports_user_target (user_id, target_type, target_id),
    KEY idx_community_reports_target (target_type, target_id),
    KEY idx_community_reports_created (created_at),
    CONSTRAINT fk_community_reports_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_community_reports_post FOREIGN KEY (post_id) REFERENCES posts (id) ON DELETE CASCADE
);
