-- AX-1 PR 리뷰: 분석을 지우면(analysis_files DELETE) 파일 단위 내 말로 설명 행이 CASCADE로 사라져 하루 한도(AC39 "지운 것 포함")가
-- 다시 열렸다. V69는 커밋됐으므로 외래 키를 SET NULL로 바꾼다. 글·결과는 분석 삭제 때 코드가 지우고(soft delete) 행은 한도를 세려고 남긴다.
ALTER TABLE self_explanations
    DROP FOREIGN KEY fk_self_explanations_analysis,
    DROP FOREIGN KEY fk_self_explanations_file;

ALTER TABLE self_explanations
    ADD CONSTRAINT fk_self_explanations_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_self_explanations_file FOREIGN KEY (analysis_file_id) REFERENCES analysis_files (id) ON DELETE SET NULL;
