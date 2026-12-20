-- UX-7 AC49·AC50 학습 길(4단계) 진행: 회원마다 분석별 지도 투어 완료와 읽은 파일.
-- 남의 공개·공유 분석도 보는 사람 기준으로 따로 쌓는다 (AC51). 분석·파일·회원이 지워지면 함께 지운다.
CREATE TABLE analysis_journey (
    user_id      BIGINT   NOT NULL,
    analysis_id  BIGINT   NOT NULL,
    tour_done_at DATETIME NULL COMMENT '코드 지도 따라 읽기를 끝낸 시각',
    PRIMARY KEY (user_id, analysis_id),
    KEY idx_analysis_journey_analysis (analysis_id),
    CONSTRAINT fk_analysis_journey_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_analysis_journey_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE
);

CREATE TABLE analysis_journey_file (
    user_id     BIGINT   NOT NULL,
    analysis_id BIGINT   NOT NULL,
    file_id     BIGINT   NOT NULL,
    read_at     DATETIME NOT NULL,
    PRIMARY KEY (user_id, file_id),
    KEY idx_analysis_journey_file_analysis (user_id, analysis_id),
    CONSTRAINT fk_analysis_journey_file_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_analysis_journey_file_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE,
    CONSTRAINT fk_analysis_journey_file_file FOREIGN KEY (file_id) REFERENCES analysis_files (id) ON DELETE CASCADE
);
