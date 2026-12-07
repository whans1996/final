-- WP-9 면접 개선 (docs/specs/WP-9-interview-cover-letter.md 4절)

-- K4: 꼬리 질문 답(깊이 1)과 걸린 시간
ALTER TABLE interview_answers
    ADD COLUMN follow_up_of       BIGINT       NULL COMMENT 'K4 꼬리 질문을 낳은 답 id',
    ADD COLUMN follow_up_question VARCHAR(400) NULL COMMENT 'K4 그 답 피드백의 followUp 글',
    ADD COLUMN elapsed_seconds    INT          NULL COMMENT 'K4 답을 쓰는 데 걸린 초 (0~3600)',
    ADD CONSTRAINT fk_ia_follow_up FOREIGN KEY (follow_up_of) REFERENCES interview_answers (id) ON DELETE SET NULL;

-- I7: 소개 스크립트를 내가 고친 글. AI 원본(content)은 그대로 둔다
ALTER TABLE analysis_pitches
    ADD COLUMN edited_short_script VARCHAR(600)  NULL COMMENT 'I7 내가 고친 30초 소개',
    ADD COLUMN edited_long_script  VARCHAR(3000) NULL COMMENT 'I7 내가 고친 2분 소개',
    ADD COLUMN edited_at           DATETIME(6)   NULL;
