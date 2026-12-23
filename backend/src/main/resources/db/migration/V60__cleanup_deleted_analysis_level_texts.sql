-- #457: 분석 삭제(soft delete)가 수준별 설명·고친 글·메모를 지우게 바뀌기 전에 지운 분석에 남은 행을 정리한다.
-- 작업 행(analysis_level_runs)은 하루 한도를 세므로 남기고, 신고(explanation_reports)는 관리자 지표용으로 남긴다.
DELETE e FROM analysis_level_explanations e
    JOIN analyses a ON a.id = e.analysis_id
WHERE a.deleted_at IS NOT NULL;

DELETE n FROM explanation_notes n
    JOIN analyses a ON a.id = n.analysis_id
WHERE a.deleted_at IS NOT NULL;
