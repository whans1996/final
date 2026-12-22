-- FR-1f 자소서·공고·뉴스 (docs/specs/FR-1-flow-redesign.md 2.6절·4절)

-- AC74: 개발 뉴스 (DS-12 Hacker News, DS-13 기업 기술블로그 RSS). 제목·원문 링크·발췌 200자만 둔다 (본문 없음, 언론 제외).
-- 같은 링크는 한 번만 (uk_news_items_url). concept_keys는 NEWS_TAG가 붙인 시드 카드 이름 배열이고 NULL이면 아직 안 붙임
CREATE TABLE news_items (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    source       VARCHAR(30)  NOT NULL COMMENT '출처 이름 (Hacker News, 우아한형제들 기술블로그 등, data/datasets.json DS-12·DS-13)',
    url          VARCHAR(500) NOT NULL COMMENT '원문 주소 (http·https만)',
    title        VARCHAR(300) NOT NULL,
    excerpt      VARCHAR(200) NULL COMMENT '피드 요약 앞 200자 (태그 제거). Hacker News는 NULL',
    published_at DATETIME     NULL COMMENT '원문 발행 시각 (Asia/Seoul). 피드에 없으면 NULL',
    concept_keys JSON         NULL COMMENT '시드 카드 이름 배열 (NEWS_TAG). NULL = 아직 안 붙임, [] = 맞는 카드 없음',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '수집 시각',
    PRIMARY KEY (id),
    UNIQUE KEY uk_news_items_url (url),
    KEY idx_news_items_published (published_at)
);

-- AC67: 자소서에서 만든 면접 질문. 면접 행에 generation 0으로 붙고 다시 만들기·보관 대상이 아니다 (흐름 면접 질문 V77과 같은 방식).
-- sentence_no는 그 질문이 나온 자소서 문장 번호(1부터)로, 3방향 표(AC69)와 대조(AC68)가 쓴다. 검증 기록을 지우면 질문·답도 지워진다
ALTER TABLE interview_questions
    ADD COLUMN cover_letter_id          BIGINT NULL COMMENT '자소서 질문이면 그 검증 기록 (FR-1f AC67)',
    ADD COLUMN cover_letter_sentence_no INT    NULL COMMENT '질문이 나온 자소서 문장 번호 (FR-1f AC68·AC69)',
    ADD CONSTRAINT fk_interview_questions_cover_letter FOREIGN KEY (cover_letter_id) REFERENCES cover_letter_checks (id) ON DELETE CASCADE;

-- AC67: 자소서 질문 만들기 상태 (NULL = 만든 적 없음, PENDING·DONE·FAILED). 검증 기록 하나에 한 번만 만든다.
-- question_requested_at은 접수 시각이고, 오래 멈춘 PENDING(서버 재시작)을 다시 받을 때와 늦게 끝난 옛 시도를 버릴 때 쓴다
ALTER TABLE cover_letter_checks
    ADD COLUMN question_status       VARCHAR(10) NULL COMMENT '자소서 면접 질문 만들기 상태 (FR-1f AC67). NULL = 만든 적 없음',
    ADD COLUMN question_requested_at DATETIME    NULL COMMENT '자소서 면접 질문을 접수한 시각';
