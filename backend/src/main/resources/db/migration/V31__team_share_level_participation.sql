-- WP-1 공개 범위 (docs/specs/WP-1-visibility-security.md 4절)
-- T1: 팀원에게 보이는 내 퀴즈 결과 수준. 기본은 합계만(SUMMARY)이고 기존 멤버도 SUMMARY가 된다.
-- V1: 팀 프로젝트에 내 분석을 붙이기로 켠 멤버 (opt-in). 기존 팀 프로젝트는 모두 꺼진 상태로 시작한다.
ALTER TABLE team_members
    ADD COLUMN share_level ENUM('DETAIL','SUMMARY','HIDDEN') NOT NULL DEFAULT 'SUMMARY'
        COMMENT 'WP-1 T1 팀원에게 보이는 내 퀴즈 결과 수준. 기본 합계만';

CREATE TABLE team_project_participants (
    team_project_id BIGINT   NOT NULL,
    user_id         BIGINT   NOT NULL,
    joined_at       DATETIME NOT NULL,
    PRIMARY KEY (team_project_id, user_id),
    KEY idx_team_project_participants_user (user_id),
    CONSTRAINT fk_tpp_project FOREIGN KEY (team_project_id) REFERENCES team_projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_tpp_user    FOREIGN KEY (user_id)         REFERENCES users (id)         ON DELETE CASCADE
) COMMENT 'WP-1 V1 팀 프로젝트에 내 분석을 붙이기로 켠 멤버 (opt-in)';
