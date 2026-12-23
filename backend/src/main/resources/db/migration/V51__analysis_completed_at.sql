-- WP-4 AC21 예상 시간 (docs/specs/WP-4-analysis-request.md): 최근 DONE 분석 20개의 소요 시간(완료 시각 − 접수 시각) 중앙값.
-- updated_at은 제목·메모 수정·공개 전환·삭제 때도 바뀌어 완료 시각으로 쓸 수 없으므로 DONE이 될 때만 쓰는 열을 둔다.
-- 이미 DONE인 행은 updated_at으로 채운다 (그 뒤 수정한 행은 길게 잡히지만 중앙값이라 몇 개는 버틴다).

ALTER TABLE analyses
    ADD COLUMN completed_at DATETIME NULL COMMENT 'WP-4 C7 DONE이 된 시각',
    ADD KEY idx_analyses_completed (completed_at);

UPDATE analyses SET completed_at = updated_at WHERE status = 'DONE' AND updated_at IS NOT NULL;
