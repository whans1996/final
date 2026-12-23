-- WP-4 PR① (docs/specs/WP-4-analysis-request.md 4절)

-- N4: 실행기를 기다리는 분석은 QUEUED. 기존 행은 그대로라 기본값만 바꾼다 (접수 때 값은 서비스가 넣는다)
ALTER TABLE analyses
    MODIFY status ENUM('QUEUED','FETCHING','FILTERING','SELECTING','EXPLAINING','EXTRACTING','QUIZ','DONE','FAILED')
        NOT NULL DEFAULT 'QUEUED' COMMENT 'WP-4 N4 QUEUED = 실행기 대기';

-- B5: 진행 기록 순서. 파이프라인 설명 저장과 기준 분석 설명 복사(P-1b)가 채운다
ALTER TABLE analysis_files
    ADD COLUMN explained_at DATETIME NULL COMMENT 'WP-4 B5 설명 저장 시각 (진행 기록 순서). 재사용 복사도 기록';

-- R18: 추천 이유 LLM 호출 (하루 한도·실패 유예). 성공·형식 오류·실패 모두 1행
CREATE TABLE recommendation_llm_calls (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL,
    succeeded  BOOLEAN  NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    KEY idx_recommendation_llm_calls_user (user_id, created_at),
    CONSTRAINT fk_recommendation_llm_calls_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) COMMENT 'WP-4 R18 추천 이유 LLM 호출 (하루 한도·실패 유예)';
