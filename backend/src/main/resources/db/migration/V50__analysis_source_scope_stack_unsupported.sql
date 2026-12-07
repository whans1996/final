-- WP-4 PR② (docs/specs/WP-4-analysis-request.md 4절)
-- D2 브랜치·하위 폴더: 주소 + 브랜치 + 폴더가 프로젝트를 구분한다 (AC23). 빈 값 = 기본 브랜치·전체.
--   두 열은 허용 문자가 ASCII뿐이라(AC22 형식) ascii로 두어, utf8mb4 source_url(500자)과 묶은 유니크 키가 3072바이트 안에 들어가게 한다.
-- D3 스택 감지(AC25), C4 지원하지 않는 파일 수(AC19).

ALTER TABLE analyses
    ADD COLUMN source_ref     VARCHAR(100) CHARACTER SET ascii NOT NULL DEFAULT '' COMMENT 'WP-4 D2 브랜치. 빈 값 = 기본 브랜치',
    ADD COLUMN source_subdir  VARCHAR(200) CHARACTER SET ascii NOT NULL DEFAULT '' COMMENT 'WP-4 D2 하위 폴더. 빈 값 = 전체',
    ADD COLUMN stack_summary  VARCHAR(200) NULL COMMENT 'WP-4 D3 감지한 스택 (프롬프트 첫 줄)',
    ADD COLUMN unsupported_file_count INT NOT NULL DEFAULT 0 COMMENT 'WP-4 C4 지원하지 않는 파일 수',
    ADD COLUMN unsupported_extensions VARCHAR(300) NULL COMMENT 'WP-4 C4 개수 순 최대 5개, JSON [{"ext","count"}]';

ALTER TABLE projects
    ADD COLUMN source_ref    VARCHAR(100) CHARACTER SET ascii NOT NULL DEFAULT '' COMMENT 'WP-4 D2 브랜치. 빈 값 = 기본 브랜치',
    ADD COLUMN source_subdir VARCHAR(200) CHARACTER SET ascii NOT NULL DEFAULT '' COMMENT 'WP-4 D2 하위 폴더. 빈 값 = 전체',
    DROP INDEX uk_projects_user_url,
    ADD UNIQUE KEY uk_projects_user_scope (user_id, source_url, source_ref, source_subdir);
