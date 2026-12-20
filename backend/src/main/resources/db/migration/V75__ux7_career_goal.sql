-- UX-7 AC81·AC82 취업 목표: 채용 직무명·목표 회사·채용 공고 본문 (docs/specs/UX-7-beginner-ux.md 3.5·5절).
-- 공고 본문은 본인만 본다. 로그·알림·공개 프로필에 내보내지 않는다 (AC92). 면접일은 기존 users.target_date(WP-7)를 그대로 쓴다.
-- NCS 직무(users.desired_job, WP-8)는 남겨 두고, 채용 직무를 바꿀 때 CareerJobRole 매핑으로 뒤에서 함께 바꾼다.
CREATE TABLE user_career_goal (
    user_id      BIGINT       NOT NULL,
    job_role     VARCHAR(20)  NOT NULL COMMENT '채용 직무 (BACKEND·FRONTEND·FULLSTACK·DATA·UNDECIDED)',
    company      VARCHAR(100) NULL COMMENT '목표 회사 (선택)',
    posting_text TEXT         NULL COMMENT '채용 공고 본문 (5,000자 이하, 본인만 본다)',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    CONSTRAINT fk_user_career_goal_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- AC81·AC91 기존 희망 직무(NCS 세분류) 이관: 응용SW → 백엔드, UI/UX → 프론트엔드, DB → 데이터, 나머지(보안·아키텍처·테스트)는 아직 모름.
-- users.desired_job은 바꾸지 않으므로 기존 대시보드 직무 지도는 그대로 보인다.
INSERT IGNORE INTO user_career_goal (user_id, job_role)
SELECT id,
       CASE desired_job
           WHEN 'APP_SW' THEN 'BACKEND'
           WHEN 'UI_UX' THEN 'FRONTEND'
           WHEN 'DB' THEN 'DATA'
           ELSE 'UNDECIDED'
       END
FROM users
WHERE desired_job IS NOT NULL AND status = 'ACTIVE';
