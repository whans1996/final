-- AX-1 AI 전체 파일 분석 확장 (docs/specs/AX-1-ai-full-file-analysis.md 4절). C1~C5가 쓰는 표를 한 번에 만든다
-- (커밋한 V 파일은 고치지 않으므로 뒤 단계 열까지 미리 둔다).

-- AC1·AC2: "모든 파일 해설" 스위치. 기존 행은 0(OFF), 새 요청은 API 기본값 true
ALTER TABLE analyses
    ADD COLUMN full_analysis TINYINT(1) NOT NULL DEFAULT 0 COMMENT '모든 파일 해설 켬 (AX-1 AC1)';

-- AC8·AC15: 파일 요약 캐시. 키는 (키 가린 원문 해시, 프롬프트 버전, 모델). 분석과 무관하게 재사용한다
CREATE TABLE file_digests (
    content_hash   CHAR(64)     NOT NULL COMMENT 'file_blobs.hash와 같은 값',
    prompt_version VARCHAR(20)  NOT NULL,
    model          VARCHAR(60)  NOT NULL,
    kind           VARCHAR(12)  NOT NULL COMMENT 'CODE|TEST|MIGRATION|CONFIG',
    role           VARCHAR(200) NULL,
    summary        TEXT         NULL,
    tags           JSON         NULL,
    symbols        JSON         NULL COMMENT '요약에 쓴 클래스·메서드 이름 (실존 검사를 통과한 것만)',
    evidence       JSON         NULL COMMENT '[{startLine,endLine,symbol}] 실존 근거만',
    extra          JSON         NULL COMMENT 'verifies·targets·schemaChange·layerGuess',
    grounded       TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '0이면 화면에 "추정" (AC10)',
    input_tokens   INT          NOT NULL DEFAULT 0,
    output_tokens  INT          NOT NULL DEFAULT 0,
    created_at     DATETIME     NOT NULL,
    PRIMARY KEY (content_hash, prompt_version, model)
);

-- AC3~AC6: 분석마다 전체 실행 작업 하나
CREATE TABLE analysis_full_runs (
    analysis_id BIGINT      NOT NULL,
    status      VARCHAR(12) NOT NULL COMMENT 'PENDING|RUNNING|DONE|PARTIAL|FAILED',
    phase       VARCHAR(10) NULL COMMENT '지금 단계 DIGEST|MODULE|ROUTE|EXPAND|EMBED',
    phases      JSON        NULL COMMENT '단계별 status·done·total·failed',
    tokens_used BIGINT      NOT NULL DEFAULT 0,
    error_code  VARCHAR(40) NULL,
    attempts    INT         NOT NULL DEFAULT 0 COMMENT '실행 번호. 다시 채우기 때 1 늘고 작업은 시작 때 읽은 번호로만 저장한다',
    started_at  DATETIME    NULL,
    updated_at  DATETIME    NOT NULL,
    PRIMARY KEY (analysis_id),
    KEY idx_analysis_full_runs_status (status, updated_at),
    CONSTRAINT fk_analysis_full_runs_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);

-- AC13·AC14: 모듈(코드가 정한 폴더 묶음)과 층 묶음 요약. 층 요약은 module_key = '#layer:<group>' 행
CREATE TABLE analysis_modules (
    analysis_id    BIGINT       NOT NULL,
    module_key     VARCHAR(500) NOT NULL,
    layer_group    VARCHAR(10)  NOT NULL COMMENT 'SCREEN|API|SERVICE|DATA|CONFIG|TEST|OTHER',
    name           VARCHAR(60)  NULL,
    summary        VARCHAR(500) NULL,
    file_count     INT          NOT NULL DEFAULT 0,
    grounded       TINYINT(1)   NOT NULL DEFAULT 1,
    cache_key      CHAR(64)     NULL COMMENT '하위 (path, content_hash) 정렬 해시 (AC15)',
    prompt_version VARCHAR(20)  NULL,
    model          VARCHAR(60)  NULL,
    PRIMARY KEY (analysis_id, module_key),
    KEY idx_analysis_modules_cache (cache_key, prompt_version, model),
    CONSTRAINT fk_analysis_modules_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);

-- AC22~AC25: 정적으로 이은 요청 경로와 단계 문장
CREATE TABLE analysis_routes (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    analysis_id BIGINT       NOT NULL,
    method      VARCHAR(10)  NOT NULL,
    path        VARCHAR(500) NOT NULL,
    steps       JSON         NOT NULL,
    grounded    TINYINT(1)   NOT NULL DEFAULT 1,
    cache_key   CHAR(64)     NULL,
    created_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_analysis_routes_analysis (analysis_id),
    KEY idx_analysis_routes_cache (cache_key),
    CONSTRAINT fk_analysis_routes_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);

-- 지도 조회용: 파일이 쓰는 요약(내용 해시)과 모듈
ALTER TABLE analysis_files
    ADD COLUMN digest_hash           CHAR(64)    NULL COMMENT '쓰는 file_digests 키 (AX-1): content_hash',
    ADD COLUMN digest_prompt_version VARCHAR(20) NULL COMMENT '쓰는 file_digests 키: prompt_version',
    ADD COLUMN digest_model          VARCHAR(60) NULL COMMENT '쓰는 file_digests 키: model',
    ADD COLUMN module_key            VARCHAR(500) NULL COMMENT 'analysis_modules.module_key (AX-1)';

-- AC28·AC29: 전체 파일에서 더 찾은 개념·문항
-- 열 이름은 origin: analysis_concepts.source(V44, AI|MANUAL 연결 출처)와 겹치지 않게
ALTER TABLE analysis_concepts
    ADD COLUMN origin VARCHAR(10) NOT NULL DEFAULT 'PIPELINE' COMMENT 'PIPELINE|EXPANDED (AX-1)';
ALTER TABLE quiz_questions
    ADD COLUMN origin VARCHAR(10) NOT NULL DEFAULT 'PIPELINE' COMMENT 'PIPELINE|EXPANDED (AX-1)';

-- AC34~AC39: 파일 단위 내 말로 설명. concept_id와 analysis_file_id 중 정확히 하나를 코드가 지킨다
-- (MySQL은 ON DELETE CASCADE 외래 키 열에 CHECK를 걸 수 없다)
ALTER TABLE self_explanations
    MODIFY COLUMN concept_id BIGINT NULL,
    ADD COLUMN analysis_id      BIGINT NULL COMMENT '파일 대상일 때 (AX-1)' AFTER concept_id,
    ADD COLUMN analysis_file_id BIGINT NULL COMMENT '파일 대상일 때 (AX-1)' AFTER analysis_id,
    ADD COLUMN cited_lines      JSON   NULL COMMENT '[{startLine,endLine}] 근거 칩 (AX-1)' AFTER text,
    ADD KEY idx_self_explanations_file_user (analysis_file_id, user_id, requested_at),
    ADD CONSTRAINT fk_self_explanations_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_self_explanations_file FOREIGN KEY (analysis_file_id) REFERENCES analysis_files (id) ON DELETE CASCADE;
