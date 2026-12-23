-- WP-4 AC23 (docs/specs/WP-4-analysis-request.md, PR② 리뷰): git 브랜치·폴더 이름은 대소문자를 구분한다.
-- V46은 CHARACTER SET ascii만 지정해 기본 정렬 ascii_general_ci(대소문자 무시)가 되어, Feature·feature 브랜치가 한 프로젝트로 묶이고
-- projectId 경로(Java equals)와 주소 경로(DB 비교)가 서로 다르게 판정했다. 두 열을 ascii_bin으로 바꾼다 (유니크 키는 그대로 유지된다).
-- source_url은 그대로 둔다 (경로 대소문자만 다른 주소는 같은 프로젝트, ProjectMapper findByUrl).

ALTER TABLE analyses
    MODIFY COLUMN source_ref    VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT '' COMMENT 'WP-4 D2 브랜치. 빈 값 = 기본 브랜치',
    MODIFY COLUMN source_subdir VARCHAR(200) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT '' COMMENT 'WP-4 D2 하위 폴더. 빈 값 = 전체';

ALTER TABLE projects
    MODIFY COLUMN source_ref    VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT '' COMMENT 'WP-4 D2 브랜치. 빈 값 = 기본 브랜치',
    MODIFY COLUMN source_subdir VARCHAR(200) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT '' COMMENT 'WP-4 D2 하위 폴더. 빈 값 = 전체';
