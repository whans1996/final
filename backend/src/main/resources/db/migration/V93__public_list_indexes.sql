-- 공개 분석 목록: 같음 조건 세 개 뒤에 정렬 열. InnoDB 보조 인덱스 끝에는 PK(id)가 붙어 id DESC까지 받쳐 준다
ALTER TABLE analyses
    ADD KEY idx_analyses_public_created (is_public, status, deleted_at, created_at);

-- 게시판 "전체" 목록 (board_type을 고르지 않은 최신순)
ALTER TABLE posts
    ADD KEY idx_posts_created (created_at);
