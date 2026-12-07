-- WP-9 AC8 자소서 하루 한도 사용 기록 (Codex 리뷰 P1, recommendation_llm_calls와 같은 방식)
-- 검증 기록(cover_letter_checks)은 지우면 hard delete되므로 그 행만 세면 확인·삭제를 되풀이해 한도를 넘길 수 있다.
-- 원문·결과 없이 요청 시각만 남긴다. 검증을 지우면 check_id가 NULL이 되고 사용 횟수는 남는다.
-- FAILED는 세지 않는다: 살아 있는 검증은 상태로 거르고, FAILED 검증을 지울 때는 이 행도 함께 지운다 (CoverLetterMapper)
CREATE TABLE cover_letter_usages (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    user_id      BIGINT      NOT NULL,
    check_id     BIGINT      NULL COMMENT '검증을 지우면 NULL (사용 횟수는 남김)',
    requested_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_clu_check (check_id),
    KEY idx_clu_user_requested (user_id, requested_at),
    CONSTRAINT fk_clu_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_clu_check FOREIGN KEY (check_id) REFERENCES cover_letter_checks (id) ON DELETE SET NULL
);

-- 이미 있는 검증의 사용 기록을 채운다
INSERT INTO cover_letter_usages (user_id, check_id, requested_at)
SELECT user_id, id, requested_at FROM cover_letter_checks;
