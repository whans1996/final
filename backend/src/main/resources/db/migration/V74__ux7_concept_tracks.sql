-- UX-7 AC74 개념 카드 트랙: 주제별로 쉬운 순서로 읽을 카드 묶음.
-- 내용은 생성 파일 R__seed_tracks.sql(원본 data/seed/tracks.json)이 채운다. 카드가 지워지면 트랙에서도 빠진다.
CREATE TABLE concept_tracks (
    track_key   VARCHAR(40)  NOT NULL COMMENT 'URL에 쓰는 키 (소문자·숫자·하이픈)',
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500) NOT NULL,
    sort_order  INT          NOT NULL COMMENT '목록 순서 (tracks.json 배열 순서)',
    PRIMARY KEY (track_key)
);

CREATE TABLE concept_track_items (
    track_key  VARCHAR(40) NOT NULL,
    position   INT         NOT NULL COMMENT '트랙 안 읽는 순서 (1부터)',
    concept_id BIGINT      NOT NULL,
    PRIMARY KEY (track_key, position),
    KEY idx_concept_track_items_concept (concept_id),
    CONSTRAINT fk_concept_track_items_track FOREIGN KEY (track_key) REFERENCES concept_tracks (track_key) ON DELETE CASCADE,
    CONSTRAINT fk_concept_track_items_concept FOREIGN KEY (concept_id) REFERENCES concepts (id) ON DELETE CASCADE
);
