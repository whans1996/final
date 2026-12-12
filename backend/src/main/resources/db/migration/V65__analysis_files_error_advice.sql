-- #470: 전역 예외 처리기 후보를 분석 원문 LIKE '%ControllerAdvice%' 대신 저장할 때 계산한 표시로 찾는다 (#462 리뷰 권장 7).
-- 새 분석은 AnalysisService.saveFiles가 FlowContextBuilder.isErrorAdvice(주석을 지운 코드)로 채운다.
-- 이미 있는 행은 예전 쿼리와 같은 조건으로 한 번 채운다 (넓은 후보. 코드가 pickErrorAdvice에서 다시 판정한다).
ALTER TABLE analysis_files
    ADD COLUMN error_advice BOOLEAN NOT NULL DEFAULT FALSE
        COMMENT '전역 예외 처리기 후보 (#470, 저장할 때 계산)' AFTER importance;

UPDATE analysis_files
    JOIN file_blobs ON file_blobs.hash = analysis_files.content_hash
SET analysis_files.error_advice = TRUE
WHERE analysis_files.layer <> 'test'
  AND analysis_files.path LIKE '%.java'
  AND file_blobs.content LIKE '%ControllerAdvice%';
