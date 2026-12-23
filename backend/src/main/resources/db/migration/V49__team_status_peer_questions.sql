-- WP-10 팀 현황 (docs/specs/WP-10-team-status.md 4절)

-- K5: 공유할 때 "내용도 공개"를 따로 켠다. 기존 공유는 꺼진 채 남아 이미 받은 동의(퀴즈만) 범위를 넘지 않는다
ALTER TABLE team_analyses
    ADD COLUMN content_open BOOLEAN NOT NULL DEFAULT FALSE
        COMMENT 'WP-10 K5 팀원이 설명·개념·선별 파일을 읽을 수 있음. 기존 공유는 꺼짐';

-- P13: 팀원에게 질문을 보내고 답을 받는다 (LLM 없음). 회원 탈퇴는 FK CASCADE, 떠나기·내보내기는 TeamService가 지운다
CREATE TABLE team_peer_questions (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    team_id      BIGINT        NOT NULL,
    from_user_id BIGINT        NOT NULL,
    to_user_id   BIGINT        NOT NULL,
    project_id   BIGINT        NULL COMMENT '팀 프로젝트 (선택)',
    path         VARCHAR(300)  NULL COMMENT '폴더 (선택)',
    question     VARCHAR(500)  NOT NULL,
    answer       VARCHAR(2000) NULL,
    answered_at  DATETIME      NULL,
    created_at   DATETIME      NOT NULL,
    PRIMARY KEY (id),
    KEY idx_tpq_team_to (team_id, to_user_id, created_at),
    KEY idx_tpq_team_from (team_id, from_user_id, created_at),
    CONSTRAINT fk_tpq_team FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpq_from FOREIGN KEY (from_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpq_to FOREIGN KEY (to_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpq_project FOREIGN KEY (project_id) REFERENCES team_projects (id) ON DELETE SET NULL
);
