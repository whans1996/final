-- WP-11 K2 코드 Q&A (docs/specs/WP-11-qa-search.md 4절, AC18~AC29)

-- 분석에 한 질문·답·출처. 질문한 회원 본인만 본다. 분석을 지우면(soft delete라 FK CASCADE가 돌지 않는다) 서비스가 함께 지운다.
-- PENDING: 접수(한도 셈) 뒤 LLM 응답 전. DONE: 답 저장. FAILED: LLM 실패(목록에 보이지 않고 한도에 세지 않는다)
CREATE TABLE code_questions (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    analysis_id  BIGINT        NOT NULL,
    user_id      BIGINT        NOT NULL,
    question     VARCHAR(500)  NOT NULL,
    preset_key   VARCHAR(20)   NULL COMMENT 'entry | storage | errors (AC31)',
    file_id      BIGINT        NULL COMMENT '질문에 붙인 파일 (AC27). FK 없음: 출처의 path가 정본',
    start_line   INT           NULL,
    end_line     INT           NULL,
    status       VARCHAR(10)   NOT NULL COMMENT 'PENDING | DONE | FAILED',
    found        BOOLEAN       NOT NULL DEFAULT FALSE,
    answer       TEXT          NULL,
    citations    JSON          NULL COMMENT '[{fileId,path,startLine,endLine}] 검증을 통과한 것만',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_code_questions_analysis_user (analysis_id, user_id, created_at),
    KEY idx_code_questions_user_created (user_id, created_at),
    CONSTRAINT fk_code_questions_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE,
    CONSTRAINT fk_code_questions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- 하루 한도 사용 기록 (AC25, cover_letter_usages V55와 같은 방식). 분석을 지워 질문이 지워져도 횟수는 남는다.
-- FAILED는 세지 않는다: 질문이 FAILED가 되면 이 행도 지운다
CREATE TABLE code_question_usages (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    user_id      BIGINT      NOT NULL,
    question_id  BIGINT      NULL COMMENT '질문을 지우면 NULL (사용 횟수는 남김)',
    requested_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_cqu_question (question_id),
    KEY idx_cqu_user_requested (user_id, requested_at),
    CONSTRAINT fk_cqu_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_cqu_question FOREIGN KEY (question_id) REFERENCES code_questions (id) ON DELETE SET NULL
);

-- 조각 내용 해시로 다른 분석·다른 회원과 같이 쓴다 (원문은 file_blobs, 여기에는 벡터만)
CREATE TABLE code_chunk_embeddings (
    chunk_hash   CHAR(64)      NOT NULL COMMENT '조각 원문 SHA-256',
    model        VARCHAR(60)   NOT NULL,
    dims         SMALLINT      NOT NULL,
    vector       MEDIUMBLOB    NOT NULL COMMENT 'float32 little-endian',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (chunk_hash, model)
);
