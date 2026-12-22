-- FR-1h 팀 작성 × 이해 (docs/specs/FR-1-flow-redesign.md 2.8절·4절).
-- "자세히 공유"(AC91)는 새 칼럼 없이 기존 team_members.share_level = 'DETAIL'로 둔다 (spec 10절 FR-1h 결정 ①).

-- AC98: 팀 프로젝트 참여자가 직접 넣는 GitHub 아이디 (커밋 작성자와 짝짓기, AC92)
ALTER TABLE team_project_participants
    ADD COLUMN github_login VARCHAR(39) NULL COMMENT 'FR-1h AC98 본인이 입력한 GitHub 아이디' AFTER joined_at;

-- AC92·AC93: 핵심 파일(흐름 단계 파일)마다 만든 사람. GitHub 커밋 작성자로 채운 초안(confirmed=0)을 팀이 확인·수정해 저장하면 확정(1)
CREATE TABLE team_file_authors (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    team_project_id BIGINT       NOT NULL,
    path            VARCHAR(500) NOT NULL,
    github_login    VARCHAR(39)  NULL COMMENT '커밋 작성자 GitHub 아이디 (직접 지정이면 그 팀원의 아이디 또는 NULL)',
    user_id         BIGINT       NULL COMMENT '짝지은 팀원 (짝이 없으면 NULL)',
    commits         INT          NOT NULL DEFAULT 0,
    fetched_at      DATETIME     NULL COMMENT 'GitHub에서 가져온 시각 (직접 지정이면 NULL)',
    confirmed       TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_team_file_authors_project (team_project_id, path),
    KEY idx_team_file_authors_user (user_id),
    CONSTRAINT fk_tfa_project FOREIGN KEY (team_project_id) REFERENCES team_projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_tfa_user    FOREIGN KEY (user_id)         REFERENCES users (id)         ON DELETE CASCADE
) COMMENT 'FR-1h AC92·AC93 팀 프로젝트 핵심 파일의 만든 사람';
