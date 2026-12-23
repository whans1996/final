-- 폴더 이름은 git처럼 대소문자를 구분한다. ModuleGrouper(String.equals)와 같은 기준이라야
-- src/components와 src/Components가 함께 있는 저장소에서 PK가 충돌하지 않는다 (V11·V52와 같은 까닭)
ALTER TABLE analysis_modules
    MODIFY COLUMN module_key VARCHAR(500)
        CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL;

ALTER TABLE analysis_files
    MODIFY COLUMN module_key VARCHAR(500)
        CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NULL
        COMMENT 'analysis_modules.module_key (AX-1)';
