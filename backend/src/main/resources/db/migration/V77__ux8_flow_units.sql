-- UX-8a 흐름 단원 (docs/specs/UX-8-interview-flow-units.md 4절).
-- 요청 경로(ROUTE) 중 코드가 고른 3~5개를 "흐름 하나 = 한 단원"으로 저장한다. 단계는 ROUTE 결과를 복사해 두어 경로를 다시 만들어도 단원은 그대로다 (AC4).
-- 번호: spec은 V76이었지만 #560(V76__quiz_fail_reason)이 먼저 써서 V77로 둔다 (spec 8.1절 "다른 PR이 먼저 쓰면 A가 바꾼다").
CREATE TABLE analysis_flow_units (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    analysis_id    BIGINT       NOT NULL,
    no             INT          NOT NULL COMMENT '흐름 순서 (1부터, 인증 경로 먼저 → 점수순, AC2)',
    method         VARCHAR(10)  NOT NULL,
    path           VARCHAR(500) NOT NULL,
    title          VARCHAR(60)  NOT NULL COMMENT '흐름 이름 (실패면 METHOD path, AC5)',
    one_line       VARCHAR(200) NULL,
    steps          JSON         NOT NULL COMMENT '[{order, layer, fileId, path, symbol, startLine, endLine, sentence, why, grounded}]',
    grounded       TINYINT(1)   NOT NULL,
    prompt_version VARCHAR(20)  NULL,
    model          VARCHAR(60)  NULL,
    created_at     DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_analysis_flow_units_no (analysis_id, no),
    CONSTRAINT fk_analysis_flow_units_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);

-- AC12: "따라 읽음" 표시 (본인 기준)
CREATE TABLE flow_unit_reads (
    user_id      BIGINT   NOT NULL,
    flow_unit_id BIGINT   NOT NULL,
    read_at      DATETIME NOT NULL,
    PRIMARY KEY (user_id, flow_unit_id),
    KEY idx_flow_unit_reads_unit (flow_unit_id),
    CONSTRAINT fk_flow_unit_reads_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_flow_unit_reads_unit FOREIGN KEY (flow_unit_id) REFERENCES analysis_flow_units (id) ON DELETE CASCADE
);

-- AC6·AC7: 흐름 확인 문항. origin(VARCHAR(10))에 FLOW, type에 PREDICT_NEXT
ALTER TABLE quiz_questions
    MODIFY COLUMN type ENUM('MCQ','OX','CODE_BLANK','PREDICT_NEXT') NOT NULL DEFAULT 'MCQ' COMMENT '문항 유형 (WP-7 G11, UX-8 PREDICT_NEXT)',
    ADD COLUMN flow_unit_id BIGINT NULL COMMENT '흐름 확인 문항이면 그 흐름 (UX-8a AC6)',
    ADD COLUMN step_order   INT    NULL COMMENT '틀리면 돌아갈 단계 (UX-8a AC6)',
    ADD CONSTRAINT fk_quiz_questions_flow_unit FOREIGN KEY (flow_unit_id) REFERENCES analysis_flow_units (id) ON DELETE CASCADE;

-- AC17: 흐름 면접 질문. 면접 행에 generation 0으로 붙고 다시 만들기·보관 대상이 아니다 (AC18)
ALTER TABLE interview_questions
    ADD COLUMN flow_unit_id BIGINT NULL COMMENT '흐름 면접 질문이면 그 흐름 (UX-8a AC17)',
    ADD COLUMN step_orders  JSON   NULL COMMENT '질문이 다루는 단계 순서 배열 (UX-8a AC17)',
    ADD CONSTRAINT fk_interview_questions_flow_unit FOREIGN KEY (flow_unit_id) REFERENCES analysis_flow_units (id) ON DELETE CASCADE;

-- AC19: 전체 실행 EXPLAIN이 만든 선별 밖 파일 해설 표시 (파일 응답 explanationSource=FULL_RUN). 요청 시 설명(explain_status)과 따로 둔다
ALTER TABLE analysis_files
    ADD COLUMN explain_source VARCHAR(10) NULL COMMENT 'FULL_RUN: 전체 실행 EXPLAIN 해설 (UX-8a AC19). 그 밖에는 NULL';

-- AC15·AC16: 흐름 단위 내 말로 설명. 카드·파일·흐름 중 정확히 하나는 서비스가 지킨다 (V69 주석).
-- spec 4절은 CASCADE였지만 파일 대상(V70)과 같은 이유로 SET NULL이다: 흐름을 다시 만들 때 행이 지워지면 하루 한도("지운 것 포함")가 다시 열린다
ALTER TABLE self_explanations
    ADD COLUMN flow_unit_id BIGINT NULL COMMENT '흐름 대상일 때 (UX-8a)' AFTER analysis_file_id,
    ADD COLUMN passed       TINYINT(1) NULL COMMENT '흐름 대상 DONE만: WRONG 0·MISSING 1 이하·CORRECT 2 이상 (코드가 계산, UX-8a AC15)' AFTER status,
    ADD KEY idx_self_explanations_flow_user (flow_unit_id, user_id, requested_at),
    ADD CONSTRAINT fk_self_explanations_flow_unit FOREIGN KEY (flow_unit_id) REFERENCES analysis_flow_units (id) ON DELETE SET NULL;
