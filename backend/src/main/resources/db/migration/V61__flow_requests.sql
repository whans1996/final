-- #458: 실행 흐름 회원 하루 한도. 흐름은 지우면 행이 사라지므로 접수 기록을 따로 남겨 지운 흐름도 센다.
-- 세는 쪽(FlowUsageCounter)은 흐름이 지금 FAILED인 기록만 뺀다 (지웠으면 센다). 다시 시도는 기록하지 않는다(흐름당 3회 상한).
CREATE TABLE flow_requests (
    id           BIGINT   NOT NULL AUTO_INCREMENT,
    user_id      BIGINT   NOT NULL,
    analysis_id  BIGINT   NOT NULL,
    flow_id      BIGINT   NOT NULL COMMENT '흐름을 지워도 남는다 (FK 없음)',
    created_at   DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_flow_requests_user_created (user_id, created_at),
    CONSTRAINT fk_flow_requests_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
