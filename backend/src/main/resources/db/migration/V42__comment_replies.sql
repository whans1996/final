-- WP-13b J7 대댓글 (1단계). 답글은 최상위 댓글 하나를 parent_id로 가리키고, 답을 받은 회원을 reply_to_user_id에 둔다.
-- 답글이 남은 최상위 댓글을 지우면 행을 남기고 deleted_at을 채운다 (자리표시, "삭제된 댓글입니다").
-- 최상위 행이 지워지면(글 삭제 CASCADE·마지막 답글 삭제 뒤 정리) 답글도 함께 지워진다.
ALTER TABLE comments
    ADD COLUMN parent_id        BIGINT   NULL AFTER user_id,
    ADD COLUMN reply_to_user_id BIGINT   NULL AFTER parent_id,
    ADD COLUMN deleted_at       DATETIME NULL AFTER updated_at,
    ADD KEY idx_comments_parent (parent_id),
    ADD CONSTRAINT fk_comments_parent FOREIGN KEY (parent_id) REFERENCES comments (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_comments_reply_to FOREIGN KEY (reply_to_user_id) REFERENCES users (id) ON DELETE SET NULL;
