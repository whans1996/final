-- T-1a 팀 프로젝트 (docs/specs/T-1a-team-project.md 4절)
-- 팀장이 팀에 저장소를 등록하고(팀당 3개), 팀원은 각자 자기 수준으로 분석한 뒤 담당 폴더를 고른다.
-- 팀원의 분석은 projects.source_url = team_projects.source_url (둘 다 정규화한 주소)로 찾는다.
CREATE TABLE team_projects (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    team_id     BIGINT       NOT NULL,
    source_url  VARCHAR(500) NOT NULL COMMENT '정규화한 저장소 주소 (projects.source_url과 같은 규칙)',
    name        VARCHAR(100) NOT NULL,
    created_by  BIGINT       NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_team_projects_url (team_id, source_url),
    CONSTRAINT fk_team_projects_team    FOREIGN KEY (team_id)    REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_team_projects_creator FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE CASCADE
);

-- 팀원마다 자기 담당 폴더 0~10개. position은 고른 순서(응답 순서)다.
CREATE TABLE team_project_ownerships (
    team_project_id  BIGINT       NOT NULL,
    user_id          BIGINT       NOT NULL,
    position         INT          NOT NULL COMMENT '고른 순서 (응답 순서)',
    path             VARCHAR(300) NOT NULL,
    PRIMARY KEY (team_project_id, user_id, position),
    KEY idx_team_project_ownerships_user (user_id),
    CONSTRAINT fk_tpo_project FOREIGN KEY (team_project_id) REFERENCES team_projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpo_user    FOREIGN KEY (user_id)         REFERENCES users (id)         ON DELETE CASCADE
);
