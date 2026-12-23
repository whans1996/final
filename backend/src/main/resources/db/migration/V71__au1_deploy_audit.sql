-- AU-1 배포 점검(12-18) 반영 (docs/specs/AU-1-deploy-audit-1218.md 4절)

-- AC5: 실패한 퀴즈 재생성·문항 더 만들기는 횟수를 돌려준다. quiz_regenerations는 실행 번호(UC-1)로도 쓰므로 줄이지 않고
-- 돌려준 수를 따로 센다. 쓴 횟수 = quiz_regenerations - quiz_regen_refunds
ALTER TABLE analyses
    ADD COLUMN quiz_regen_refunds INT NOT NULL DEFAULT 0 COMMENT '실패해 돌려준 퀴즈 재생성 횟수 (AU-1 AC5)',
    ADD COLUMN excluded_files JSON NULL COMMENT '인덱스 상한으로 뺀 경로 {total, paths[≤200]} (AU-1 AC16)';

-- AC41·AC42: 면접 대표 질문의 꼬리 질문과 유형 (옛 행은 NULL: 꼬리 없음, 유형은 category로 매핑)
ALTER TABLE interview_questions
    ADD COLUMN follow_ups JSON NULL COMMENT '[{question, intent, keyPoints}] 0~3개 (AU-1 AC41)',
    ADD COLUMN type VARCHAR(20) NULL COMMENT 'DESIGN·TROUBLESHOOT·FUNDAMENTAL·IMPROVEMENT (NULL이면 category 매핑, AU-1 AC42)';

-- AC45: 꼬리 질문에 한 답 (NULL이면 대표 질문 답)
ALTER TABLE interview_answers
    ADD COLUMN follow_up_no INT NULL COMMENT '꼬리 질문 번호 1~3, NULL이면 대표 질문 (AU-1 AC45)';
