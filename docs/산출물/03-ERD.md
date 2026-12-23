# ER Diagram — 왜이코드

> 작성 상태: ✅ 최종본 (Flyway **V1~V94** 반영. 12-23 UX-17에서 전체 관계도 `diagrams/erd.png`와 `Schema.sql`을 V94, 테이블 77개로 다시 만듦. 12-22 DOC-1에서 V90판을 아래 테이블 목록과 대조함. 이전 기록: 12-20 V72~V75(UX-7: 카드 그림·실무·면접 열, 학습 길 표 2개, 개념 트랙 표 2개, 취업 목표 표 1개, 테이블 71개)는 아래 테이블 목록·이력에 적고 그림·`Schema.sql`은 V71판을 둔다(제출 전 `node scripts/export-schema.mjs`로 다시 생성). 12-19 V71(AU-1, 열 5개 추가·테이블 그대로 66개)은 이력과 `Schema.sql`(V71)에 반영하고 그림은 V70판을 둔다. 12-18 V69·V70(AX-1)을 아래 그림·표·이력과 `Schema.sql`(V70, 테이블 66개)에 반영하고 전체 관계도 `diagrams/erd.png`도 V70으로 다시 만듦(ST-1)), 11-30 DDL과 테이블 31개·컬럼 대조, 12-01 V20(P-1b)·V21(F-27b) 이력·`Schema.sql` 재생성, 12-02 V22(T-1a)·V23(T-1b)·V24(I-1b) 그림·이력과 DDL 대조, 테이블 34개 `Schema.sql` 재생성 (ST-1), 12-02 V25(K-2a) NCS 두 테이블 그림·이력, 테이블 36개, 12-02 V26(K-2b) reason `NCS`, 12-03 V27(#329) TODO 하나 제약, 12-03 V28(I-2) `analysis_pitches`, 12-05 V38(WP-3) `signup_invites`·`notification_mutes`·Refresh family·팀 코드 만료, 12-07 V53~V55(WP-9) `cover_letter_checks`·꼬리 질문 답·고친 소개·자소서 하루 사용 기록, 12-14 V44 학습 루프 표 5개(`learning_days`·`learning_reads`·`concept_prerequisites`·`user_questions`·`self_explanations`)를 그림·테이블 목록에 더해 `Schema.sql`(V67) 테이블 61개와 대조 (ST-1), 12-15 V68(UC-2) `quiz_question_reports`·문항 근거·무효 시각을 `Schema.sql`(V68) 테이블 62개와 대조 (ST-1) · 12-17 전체 관계도 `diagrams/erd.png`(SchemaSpy, 테이블 62개, ST-1)). **DDL 정본은 `backend/src/main/resources/db/migration/`**(`V1__init.sql` 이후 V2+)이고, 이 문서는 그 DDL을 읽어 그린 것이다. `docs/기획서.md` 3절 "ERD 초안"은 기획 단계의 설계 기록이라 V7 이후(카드 출처 ADMIN, 팀·팀 챌린지)를 담고 있지 않다.
> **최종본 전체 그림**(`diagrams/erd.png`, 12-23 UX-17)은 Flyway **V1~V94**와 같은 `Schema.sql`을 적용한 실제 DB(테이블 77개, `flyway_schema_history` 제외)에서 SchemaSpy로 만든 관계도다 (계획했던 MySQL Workbench Reverse Engineer 대신, 마이그레이션이 늘면 명령 한 번으로 다시 만들려고). 표마다 PK·FK와 주요 열만 보이고, 열 전체는 아래 도메인별 다이어그램과 `Schema.sql`을 본다.
> 다시 만들기: 최신 DB를 띄운 MySQL 컨테이너에서 `docker run --rm --network container:<MySQL 컨테이너> -v <출력 폴더>:/output schemaspy/schemaspy -t mysql -host 127.0.0.1 -port 3306 -db <DB> -u <사용자> -p <비밀번호> -s <DB> -I flyway_schema_history -noimplied -norows -vizjs` → `diagrams/summary/relationships.real.compact.svg`를 PNG로 옮긴다 (Playwright 스크린샷, 12-18 V70판 3270×5811). 빈 MySQL에 `Schema.sql`을 넣어도 같은 그림이 나온다 (`export-schema.mjs`가 빈 DB 재적용을 검증한다).

![ERD 전체 관계도 (V1~V94, 테이블 77개, SchemaSpy)](diagrams/erd.png)

## 다이어그램

테이블 77개(V94)를 도메인 세 묶음으로 나눠 그린다. 묶음 사이를 잇는 `users`·`analyses`·`concepts`는 각 그림에 키만 다시 적었다. 컬럼은 키와 업무상 의미가 있는 것만 적고, `created_at`·`updated_at`은 생략했다 (전체 컬럼은 DDL).

### 1. 회원·소셜·커뮤니티 (F-01~04, F-17·18, NF-07, NT-1, WP-3)

```mermaid
erDiagram
    users ||--o| user_career_goal : "취업 목표 (CASCADE, V75)"
    users ||--o| user_onboarding : "첫 안내 기록 (CASCADE, V84)"
    users ||--o{ refresh_tokens : "로그인 유지"
    signup_invites |o--o{ users : "가입 때 쓴 초대 코드 (SET NULL, WP-3)"
    users |o--o{ signup_invites : "만든 관리자 (SET NULL)"
    users ||--o{ notification_mutes : "끈 알림 종류 (CASCADE, WP-3)"
    users ||--o{ follows : "팔로우함 (follower)"
    users ||--o{ follows : "팔로우받음 (following)"
    users ||--o{ activities : "공개 활동"
    users ||--o{ notifications : "받은 알림 (CASCADE, NT-1)"
    users |o--o{ notifications : "일으킨 회원 (SET NULL)"
    users ||--o{ posts : "작성 (RESTRICT)"
    posts ||--o{ comments : "댓글 (CASCADE)"
    users ||--o{ comments : "작성 (RESTRICT)"
    comments ||--o{ comments : "답글 (V42, CASCADE)"
    posts ||--o{ community_reports : "신고 (V43, CASCADE)"
    users ||--o{ community_reports : "신고함 (V43)"
    analyses |o--o{ posts : "분석 첨부 (SET NULL)"
    concepts |o--o{ posts : "카드 첨부 (SET NULL)"
    users |o--o{ llm_usage_logs : "호출 (SET NULL)"

    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar nickname UK "30자"
        varchar bio "300자"
        enum level "BEGINNER|JUNIOR|SENIOR"
        varchar desired_job "희망 직무 JobRole 코드 (WP-8, V39, NULL 가능)"
        enum role "USER|ADMIN"
        enum status "ACTIVE|WITHDRAWN"
        datetime withdrawn_at
        bigint signup_invite_id FK "NULL 가능 (WP-3)"
        varchar terms_version "동의한 고지 버전"
        datetime terms_agreed_at
    }
    refresh_tokens {
        bigint id PK
        bigint user_id FK
        char token_hash UK "SHA-256"
        datetime expires_at
        char family_id "로그인 묶음 UUID (WP-3)"
        datetime rotated_at "NULL = 아직 쓸 수 있음"
    }
    signup_invites {
        bigint id PK
        char code_hash UK "정규화 원문의 SHA-256"
        varchar label "50자"
        int max_uses
        int used_count
        datetime expires_at
        datetime revoked_at
        bigint created_by FK "NULL = CLI"
    }
    notification_mutes {
        bigint user_id PK, FK
        varchar type PK "NotificationType"
    }
    follows {
        bigint follower_id PK, FK
        bigint following_id PK, FK
    }
    activities {
        bigint id PK
        bigint user_id FK
        enum type "ANALYSIS|REVIEW|WISH|POST|CHALLENGE_JOIN|CHALLENGE_COMPLETE"
        bigint target_id "type별 다형 참조, FK 없음"
    }
    notifications {
        bigint id PK
        bigint recipient_id FK
        varchar type "COMMENT|FOLLOW|CHALLENGE_COMPLETE (NT-2가 추가)"
        bigint actor_id FK "NULL 가능"
        varchar message "120자, 주어 없는 문장"
        varchar link "FE 경로"
        datetime read_at "NULL = 안 읽음"
        datetime created_at
    }
    posts {
        bigint id PK
        bigint user_id FK
        enum board_type "QNA|REVIEW|FREE"
        varchar title
        text content
        bigint analysis_id FK "NULL 가능"
        bigint concept_id FK "NULL 가능"
        int view_count
    }
    comments {
        bigint id PK
        bigint post_id FK
        bigint user_id FK
        bigint parent_id FK "NULL 가능 (최상위 댓글, V42)"
        bigint reply_to_user_id FK "NULL 가능 (V42)"
        varchar content
        datetime deleted_at "NULL 가능 (자리표시, V42)"
    }
    community_reports {
        bigint id PK
        bigint user_id FK
        enum target_type "POST|COMMENT"
        bigint target_id
        bigint post_id FK
        varchar reason "SPAM|ABUSE|PRIVACY|OTHER"
    }
    llm_usage_logs {
        bigint id PK
        bigint user_id FK "NULL 가능"
        bigint analysis_id "FK 없음 (삭제 뒤에도 기록 유지)"
        varchar stage
        varchar provider "gms|ollama|gemini|mock (V13)"
        varchar model
        int input_tokens
        int output_tokens
        int latency_ms
        boolean success
        varchar error_message "실패 사유"
    }
    analyses {
        bigint id PK
    }
    concepts {
        bigint id PK
    }
    user_career_goal {
        bigint user_id PK,FK
        varchar job_role
        varchar company
        text posting_text
    }
    user_onboarding {
        bigint user_id PK,FK
        datetime welcome_done_at
        tinyint has_project
        json coach_seen
    }
```

### 2. 분석·개념 카드·학습 루프 (F-05~16, F-19, P-1a, I-1a·b, L-1c, K-2a NCS 능력단위)

```mermaid
erDiagram
    analyses ||--o{ analysis_flow_units : "흐름 단원 (CASCADE, V77)"
    users |o--o{ analysis_flow_units : "선택 단원을 만든 회원 (SET NULL, V78)"
    users ||--o{ flow_unit_reads : "따라 읽은 회원 (CASCADE, V77)"
    analysis_flow_units ||--o{ flow_unit_reads : "따라 읽은 흐름 (CASCADE)"
    analysis_flow_units |o--o{ quiz_questions : "흐름 확인 문제 (V77)"
    analysis_flow_units |o--o{ interview_questions : "흐름 면접 질문 (V77)"
    analysis_flow_units |o--o{ self_explanations : "흐름을 내 말로 설명 (V77)"
    users ||--o{ analysis_journey : "학습 길 (CASCADE, V73)"
    analyses ||--o{ analysis_journey : "학습 길을 걷는 분석 (CASCADE)"
    users ||--o{ analysis_journey_file : "파일을 읽은 회원 (CASCADE, V73)"
    analyses ||--o{ analysis_journey_file : "읽은 파일의 분석 (CASCADE)"
    analysis_files ||--o{ analysis_journey_file : "읽은 파일 (CASCADE)"
    concept_tracks ||--o{ concept_track_items : "트랙 순서 (CASCADE, V74)"
    concepts ||--o{ concept_track_items : "트랙에 든 카드 (CASCADE)"
    users ||--o{ analyses : "요청"
    users ||--o{ projects : "소유 (CASCADE)"
    projects ||--o{ project_versions : "버전 (CASCADE)"
    projects ||--o{ analyses : "묶음 (CASCADE)"
    project_versions |o--o{ analyses : "커밋별 분석 (CASCADE)"
    analyses |o--o{ analyses : "증분 재분석 기준 (SET NULL, P-1b)"
    project_versions |o--o{ analyses : "기준 버전 (SET NULL, P-1b)"
    analyses ||--o{ analysis_files : "인덱스 파일 (CASCADE)"
    analyses ||--o{ analysis_flows : "실행 흐름 (CASCADE)"
    analyses ||--o| analysis_interviews : "면접 질문 (CASCADE, I-1a)"
    analyses ||--o| analysis_pitches : "소개 자료 (CASCADE, I-2)"
    analyses ||--o{ analysis_share_links : "비밀 링크 (CASCADE, V32)"
    analyses ||--o{ analysis_level_runs : "수준 전환 작업 (CASCADE, V33)"
    analyses ||--o{ analysis_level_explanations : "수준별 설명 (CASCADE, V33)"
    analyses ||--o{ explanation_notes : "설명 고친 글·메모 (CASCADE, V35)"
    analyses ||--o{ explanation_reports : "틀렸어요 신고 (CASCADE, V35)"
    users ||--o{ explanation_reports : "신고한 회원 (CASCADE)"
    users ||--o{ analysis_level_runs : "요청한 회원 (CASCADE)"
    analysis_interviews ||--o{ interview_questions : "질문 (CASCADE)"
    interview_questions ||--o{ interview_answers : "내 답·AI 피드백 (CASCADE, I-1b)"
    users ||--o{ interview_answers : "답한 회원 (CASCADE)"
    interview_answers |o--o{ interview_answers : "꼬리 질문 답 (SET NULL, WP-9 V54)"
    users ||--o{ cover_letter_checks : "자소서 검증 (CASCADE, WP-9)"
    analyses ||--o{ cover_letter_checks : "검증한 분석 (CASCADE, WP-9)"
    users ||--o{ interview_feedback_usages : "면접 피드백 하루 사용 기록 (CASCADE, V92)"
    interview_answers |o--o| interview_feedback_usages : "답 (지우면 SET NULL, V92)"
    users ||--o{ cover_letter_usages : "자소서 하루 사용 기록 (CASCADE, V55)"
    cover_letter_checks |o--o| cover_letter_usages : "검증 (지우면 SET NULL, V55)"
    cover_letter_checks |o--o{ interview_questions : "자소서로 만든 면접 질문 (CASCADE, FR-1f V90)"
    users ||--o{ flow_requests : "실행 흐름 하루 사용 기록 (CASCADE, #458 V61)"
    users ||--o{ code_questions : "코드 질문 (CASCADE, WP-11 V58)"
    analyses ||--o{ code_questions : "질문한 분석 (CASCADE, 서비스가 삭제 때 지움)"
    users ||--o{ code_question_usages : "코드 질문 하루 사용 기록 (CASCADE, V58)"
    code_questions |o--o| code_question_usages : "질문 (지우면 SET NULL, V58)"
    analyses ||--o{ analysis_concepts : "개념 연결"
    concepts ||--o{ analysis_concepts : "개념 연결"
    analysis_files |o--o{ analysis_concepts : "코드 위치 (SET NULL)"
    file_blobs ||--o{ analysis_files : "원문 공유 (RESTRICT, V37)"
    concepts ||--o{ concept_reviews : "리뷰"
    users ||--o{ concept_reviews : "작성 (RESTRICT)"
    concepts ||--o{ concept_wishes : "찜"
    concepts ||--o{ concept_ncs_units : "능력단위 연결 (CASCADE, K-2a)"
    ncs_units ||--o{ concept_ncs_units : "바탕 데이터 (RESTRICT)"
    users ||--o{ concept_wishes : "찜"
    users ||--o{ concept_notes : "메모"
    concepts ||--o{ concept_notes : "메모"
    analyses ||--o| quizzes : "분석당 1개"
    quizzes ||--o{ quiz_questions : "문항"
    concepts |o--o{ quiz_questions : "관련 카드 (SET NULL)"
    quizzes ||--o{ quiz_attempts : "풀이"
    users ||--o{ quiz_attempts : "풀이"
    quiz_attempts ||--o{ quiz_answers : "답안"
    quiz_questions ||--o{ quiz_answers : "답안"
    quiz_questions ||--o{ quiz_question_reports : "문항 신고 (CASCADE, V68)"
    users ||--o{ quiz_question_reports : "신고한 회원 (CASCADE)"
    users ||--o{ review_plans : "복습 계획"
    concepts ||--o{ review_plans : "복습 대상"
    users ||--o{ recommendation_reasons : "추천 이유 캐시"
    users ||--o{ recommendation_llm_calls : "추천 이유 LLM 호출 (CASCADE, V45)"
    concepts ||--o{ recommendation_reasons : "추천 대상"
    concepts ||--o{ concept_prerequisites : "선수 개념을 가진 카드 (CASCADE, V44)"
    concepts ||--o{ concept_prerequisites : "선수가 되는 카드 (CASCADE)"
    users ||--o{ learning_days : "학습한 날 (CASCADE, V44)"
    users ||--o{ learning_reads : "카드 읽은 날 (CASCADE, V44)"
    concepts ||--o{ learning_reads : "읽은 카드 (CASCADE)"
    users ||--o{ user_questions : "내 문항 (CASCADE, V44)"
    concepts ||--o{ user_questions : "문항 카드 (CASCADE)"
    users ||--o{ self_explanations : "내 말로 설명하기 (CASCADE, V44)"
    concepts |o--o{ self_explanations : "설명한 카드 (CASCADE, 파일 대상이면 NULL, V69)"
    analyses ||--o{ self_explanations : "설명한 분석 (파일 대상, V70부터 SET NULL)"
    analysis_files ||--o{ self_explanations : "설명한 파일 (V70부터 SET NULL: 분석을 지워도 하루 한도를 세려고 행을 남긴다)"
    analyses ||--o| analysis_full_runs : "전체 실행 작업 (CASCADE, V69 AX-1)"
    analyses ||--o{ analysis_modules : "모듈·층 요약 (CASCADE, V69)"
    analyses ||--o{ analysis_routes : "요청 경로 (CASCADE, V69)"
    file_blobs ||--o{ file_digests : "원문 해시로 요약 재사용 (논리 키, FK 없음, V69)"

    users {
        bigint id PK
    }
    projects {
        bigint id PK
        bigint user_id FK
        enum source_type "URL|ZIP"
        varchar source_url "정규화 주소, ZIP NULL"
        varchar source_ref "브랜치, 빈 값=기본 (V50 ascii)"
        varchar source_subdir "하위 폴더, 빈 값=전체 (V50 ascii)"
        varchar name "100자"
        char latest_commit_sha "배지 캐시"
        varchar latest_commit_message "첫 줄 200자"
        datetime latest_committed_at
        datetime latest_checked_at "5분 캐시"
    }
    project_versions {
        bigint id PK
        bigint project_id FK
        int number "프로젝트 안 1부터"
        char commit_sha "NULL 가능"
        varchar commit_message "첫 줄 200자"
        datetime committed_at
    }
    analyses {
        bigint id PK
        bigint user_id FK
        bigint project_id FK "V15 NOT NULL"
        bigint project_version_id FK "V15 FETCHING에서"
        enum source_type "URL|ZIP"
        varchar source_url
        varchar source_ref "브랜치 (V50)"
        varchar source_subdir "하위 폴더 (V50)"
        varchar stack_summary "감지한 스택 (V50)"
        int unsupported_file_count "지원 밖 파일 수 (V50)"
        json unsupported_extensions "확장자별 5개와 밀려난 언어 (V50)"
        datetime completed_at "DONE 시각 (V51)"
        varchar project_name
        varchar title "100자"
        varchar memo "1000자"
        enum level "설명 수준"
        enum status "QUEUED(V45 기본)|FETCHING~QUIZ|DONE|FAILED"
        tinyint progress "0~100"
        varchar error_code "V3"
        varchar error_message
        boolean is_public
        json overview "summary·techStack·layers·readingOrder·apis"
        datetime deleted_at "soft delete (V2)"
        int indexed_files "인덱스 파일 수 (V12)"
        int dropped_files "상한으로 버린 수 (V12)"
        bigint base_analysis_id FK "증분 재분석 기준 분석 (V20)"
        boolean full_analysis "모든 파일 해설 켬, 기존 행 0 (V69 AX-1)"
        bigint base_version_id FK "기준 버전 (V20)"
        int removed_files "기준에만 있던 파일 수 (V20)"
        json removed_paths "그 경로 200개까지 (V20)"
        varchar quiz_status "GENERATING·READY·FAILED (V14)"
        varchar quiz_fail_reason "퀴즈 실패 이유, FAILED일 때만 (V76)"
        int quiz_regenerations "퀴즈 재생성 요청 수 (V14)"
        varchar focus "요청 때 중점 200자 (V57)"
        varchar concept_status "READY·EMPTY·FAILED·RUNNING (V57)"
        tinyint concept_reruns "개념 다시 뽑기 수, 최대 2 (V57)"
        datetime concept_started_at "개념 다시 뽑기 시작 시각 (V67 UC-1)"
        datetime quiz_started_at "퀴즈 재생성 시작 시각 (V67 UC-1)"
    }
    analysis_files {
        bigint id PK
        bigint analysis_id FK
        varchar path
        varchar layer "test·migration·doc 포함"
        boolean selected "설명 대상 (V12)"
        int importance "선별 점수 (V12)"
        boolean error_advice "전역 예외 처리기 후보 (V65 #470)"
        varchar role "한 줄 역할 (V4)"
        char content_hash FK "원문 file_blobs.hash (V20 생성 열 → V37 일반 열·FK)"
        varchar change_type "ADDED|MODIFIED|UNCHANGED (V20)"
        boolean explanation_reused "기준 설명 복사 (V20)"
        char digest_hash "쓰는 file_digests 키 content_hash (V69)"
        varchar digest_prompt_version "file_digests 키 (V69)"
        varchar digest_model "file_digests 키 (V69)"
        varchar module_key "속한 모듈 analysis_modules.module_key (V69)"
        text summary
        text why_this_way "왜 이렇게 썼나 (V21)"
        text common_misconception "흔한 오해 (V21)"
        varchar explain_status "요청 시 설명 PENDING|DONE|FAILED (V30)"
        int explain_attempt "요청 시 설명 실행 번호, 다시 요청마다 +1 (V66 #386)"
        datetime explain_started_at "요청 시 설명을 실행기에서 시작한 시각 (V67 UC-1)"
        datetime explain_requested_at "요청 시 설명 요청 시각 (V30)"
        datetime explained_at "설명 저장 시각, 진행 기록 순서 (V45)"
    }
    file_blobs {
        char hash PK "원문(키 가림)의 SHA-256 hex (V37)"
        mediumtext content "키 마스킹 원문, 같은 원문은 한 행"
        int line_count "원문 줄 수, STORED 생성 열 (V57)"
        datetime created_at
    }
    analysis_flows {
        bigint id PK
        bigint analysis_id FK
        varchar endpoint "METHOD path, 대소문자 구분 (V11)"
        varchar scenario "NORMAL|FAILURE, (analysis_id, endpoint, scenario) UK (V57)"
        varchar status "PENDING|DONE|FAILED (V5)"
        int retry_count "FAILED 다시 시도 수, 최대 3 (V36)"
        int attempt "실행 번호, 다시 시도·다시 만들기마다 +1, 늦은 저장 막기 (V66 #386)"
        datetime started_at "실행기에서 시작한 시각, 멈춘 작업 감시 기준 (V67 UC-1)"
        text summary
        json steps
        varchar error_code
    }
    analysis_interviews {
        bigint id PK
        bigint analysis_id FK "UK, 분석당 1개"
        varchar status "PENDING|DONE|FAILED (행 없음 = NONE)"
        varchar error_code
        int regenerations "DONE 다시 만들기 사용 수"
        int retry_count "FAILED 다시 시도 수, 최대 3 (V36)"
        int attempt "실행 번호, 다시 시도·다시 만들기마다 +1, 늦은 저장 막기 (V66 #386)"
        datetime started_at "실행기에서 시작한 시각, 멈춘 작업 감시 기준 (V67 UC-1)"
        datetime generated_at
        json owned_paths "만들 때 쓴 담당 폴더 (T-1b, 없으면 NULL)"
    }
    analysis_pitches {
        bigint id PK
        bigint analysis_id FK "UK, 분석당 1개"
        varchar status "PENDING|DONE|FAILED (행 없음 = NONE)"
        varchar error_code
        int regenerations "DONE 다시 만들기 사용 수"
        int retry_count "FAILED 다시 시도 수, 최대 3 (V36)"
        int attempt "실행 번호, 다시 시도·다시 만들기마다 +1, 늦은 저장 막기 (V66 #386)"
        datetime started_at "실행기에서 시작한 시각, 멈춘 작업 감시 기준 (V67 UC-1)"
        json content "30초·2분 소개, 기술 선택 이유 (DONE만)"
        datetime generated_at
        varchar edited_short_script "내가 고친 30초 소개 (V54, I7)"
        varchar edited_long_script "내가 고친 2분 소개 (V54, I7)"
        datetime edited_at
    }
    analysis_share_links {
        bigint id PK
        bigint analysis_id FK
        char token_hash "UK, SHA-256 hex (원문 저장 안 함)"
        datetime expires_at
        datetime revoked_at "취소 시각 (NULL = 취소 안 함)"
        datetime created_at "V32"
    }
    analysis_level_runs {
        bigint id PK
        bigint analysis_id FK "(analysis_id, level) UK"
        enum level "BEGINNER|JUNIOR|SENIOR"
        varchar status "PENDING|RUNNING|DONE|FAILED|CANCELED"
        int attempt "다시 요청마다 +1 (V34)"
        datetime started_at "실행기에서 시작한 시각, 멈춘 작업 감시 기준 (V67 UC-1)"
        bigint focus_file_id "먼저 만들 파일"
        int total_units
        int done_units "이 수준에서 만든 단위"
        int made_units "이번 요청에서 만든 단위 (0이면 한도 제외)"
        int failed_units
        varchar error_code
        bigint requested_by FK
        datetime requested_at "하루 분석 한도 세기"
        datetime finished_at "V33"
    }
    analysis_level_explanations {
        bigint id PK
        bigint analysis_id FK
        enum level "BEGINNER|JUNIOR|SENIOR"
        varchar target_type "OVERVIEW|FILE|FLOW"
        bigint target_id "분석·파일·흐름 id"
        json content "그 수준 설명 글"
        datetime created_at "(analysis_id, level, target_type, target_id) UK, V33"
    }
    explanation_notes {
        bigint id PK
        bigint analysis_id FK
        enum level "BEGINNER|JUNIOR|SENIOR"
        varchar target_type "OVERVIEW|FILE|FLOW"
        bigint target_id
        varchar field "summary·whyThisWay·commonMisconception·steps.i"
        text edited_text "주인이 고친 글 (null이면 AI 원문)"
        varchar memo "주인만 보는 메모"
        datetime updated_at "(analysis_id, level, target_type, target_id, field) UK, V35"
    }
    explanation_reports {
        bigint id PK
        bigint user_id FK
        bigint analysis_id FK
        enum level "BEGINNER|JUNIOR|SENIOR"
        varchar target_type "OVERVIEW|FILE|FLOW"
        bigint target_id
        varchar field
        varchar reason "CODE_MISMATCH|HARD_TO_UNDERSTAND|LEVEL_MISMATCH"
        datetime created_at
        datetime updated_at "(user_id, analysis_id, level, target_type, target_id, field) UK, V35"
    }
    interview_questions {
        bigint id PK
        bigint interview_id FK
        int generation "묶음 번호 (면접마다 1부터, V63 #460)"
        int no "(interview_id, generation, no) UK"
        varchar category "STRUCTURE|TECH_CHOICE|FLOW|LIMITATION|NOT_MINE"
        varchar question
        json key_points
        json evidence "fileId·path·startLine·endLine"
        json concept_ids
        datetime archived_at "보관한 지난 묶음이면 보관 시각, 지금 묶음은 NULL (V63 #460)"
        bigint cover_letter_id FK "자소서로 만든 질문이면 그 검증 (generation 0, FR-1f V90)"
        int cover_letter_sentence_no "그 자소서의 문장 번호"
    }
    interview_answers {
        bigint id PK
        bigint question_id FK
        bigint user_id FK "분석 소유자"
        varchar answer "앞뒤 공백을 뗀 10~2,000자"
        varchar status "PENDING|DONE|FAILED"
        varchar error_code
        datetime requested_at "피드백을 마지막으로 요청한 시각 (보냄·다시 시도, V29)"
        varchar grade "GOOD|PARTIAL|WEAK (DONE만)"
        json feedback "짚은·빠진 포인트, 개념 오류, 보완 방향, 복습 결과, 힌트·꼬리 질문 (WP-9)"
        datetime feedback_at
        bigint follow_up_of FK "꼬리 질문을 낳은 답 (V54, 깊이 1)"
        varchar follow_up_question "그 답 피드백의 꼬리 질문 글 (V54)"
        json follow_up_key_points "꼬리 답을 채점할 꼬리 질문 포인트 (V63 #460, 옛 꼬리 답은 NULL)"
        int elapsed_seconds "답을 쓰는 데 걸린 초 0~3600 (V54)"
        int attempt "피드백 실행 번호, 다시 요청마다 +1 (V66 #386)"
        datetime started_at "실행기에서 시작한 시각, 멈춘 작업 감시 기준 (V67 UC-1)"
        varchar source "TEXT|VOICE 답을 쓴 방법, 음성 원본은 두지 않는다 (V88 FR-1e)"
        json claims "주장별 코드 대조 판정·근거 줄 (V88 FR-1e, DONE만)"
        json rubric "근거 일치·왜·트레이드오프·전달력 0~5와 100점 합계 (V88 FR-1e)"
        json delivery "음성 답의 말 속도·긴 침묵·군말 수 (V88 FR-1e, VOICE만)"
    }
    cover_letter_checks {
        bigint id PK
        bigint user_id FK "본인만 읽는다"
        bigint analysis_id FK
        varchar mode "CHECK|MATERIAL"
        varchar status "PENDING|DONE|FAILED"
        varchar error_code
        boolean save_original "기본 FALSE"
        text original_text "처리 중에만, 저장 안 함이면 끝날 때 NULL"
        int sentence_count
        json owned_paths "팀 프로젝트 담당 폴더"
        json result "문장 주장 요약·라벨·근거·질문·강점 또는 소재·빈칸·STAR (원문 문장 없음)"
        datetime requested_at
        datetime started_at "실행기에서 시작한 시각, 멈춘 작업 감시 기준 (V67 UC-1)"
        datetime completed_at
        varchar question_status "자소서 면접 질문 PENDING|DONE|FAILED, NULL = 만든 적 없음 (FR-1f V90)"
        datetime question_requested_at "질문 만들기 접수 시각 (FR-1f V90)"
    }
    news_items {
        bigint id PK
        varchar source "출처 이름 (Hacker News·기업 기술블로그)"
        varchar url "UK, 같은 링크는 한 번만"
        varchar title
        varchar excerpt "피드 요약 앞 200자, 본문 없음"
        datetime published_at
        json concept_keys "NEWS_TAG가 붙인 시드 개념 이름, NULL = 아직 안 붙임"
        datetime created_at "수집 시각 (FR-1f V90)"
    }
    interview_feedback_usages {
        bigint id PK
        bigint user_id FK
        bigint answer_id FK "UK, 답을 지우면 NULL"
        datetime requested_at "하루 한도 집계 (V92)"
    }
    cover_letter_usages {
        bigint id PK
        bigint user_id FK
        bigint check_id FK "UK, 검증을 지우면 NULL"
        datetime requested_at "하루 한도 집계"
    }
    code_questions {
        bigint id PK
        bigint analysis_id FK
        bigint user_id FK
        bigint thread_id "대화 id = 첫 질문 id (V59, FK 없음)"
        varchar question "500자"
        varchar preset_key "entry|storage|errors, NULL"
        bigint file_id "붙인 파일 (FK 없음)"
        int start_line
        int end_line
        varchar room "OVERVIEW|MAP|LEARN|TALK, NULL (V89, FR-1c)"
        json context "서랍 맥락, NULL (V89, FR-1c)"
        varchar status "PENDING|DONE|FAILED"
        boolean found
        text answer
        json citations "출처 kind CODE(fileId·path·줄)·CARD·NCS·RECORD"
        datetime created_at
    }
    flow_requests {
        bigint id PK
        bigint user_id FK
        bigint analysis_id "FK 없음"
        bigint flow_id UK "FK 없음, 흐름을 지워도 남음"
        datetime created_at "하루 한도 집계"
    }
    code_question_usages {
        bigint id PK
        bigint user_id FK
        bigint question_id FK "UK, 질문을 지우면 NULL"
        datetime requested_at "하루 한도 집계"
    }
    code_chunk_embeddings {
        char chunk_hash PK "조각 원문 SHA-256"
        varchar model PK
        smallint dims
        mediumblob vector "float32 LE"
    }
    file_digests {
        char content_hash PK "키 가린 원문 해시 (file_blobs.hash와 같은 값)"
        varchar prompt_version PK
        varchar model PK
        varchar kind "CODE|TEST|MIGRATION|CONFIG"
        varchar role "한 줄 역할"
        text summary
        json tags
        json symbols "실존 검사를 통과한 이름만"
        json evidence "[{startLine,endLine,symbol}]"
        json extra "verifies·targets·schemaChange·layerGuess"
        boolean grounded "0이면 화면에 추정"
        int input_tokens
        int output_tokens
    }
    analysis_full_runs {
        bigint analysis_id PK, FK
        varchar status "PENDING|RUNNING|DONE|PARTIAL|FAILED"
        varchar phase "DIGEST|MODULE|ROUTE|EXPAND|EMBED"
        json phases "단계별 status·done·total·failed"
        bigint tokens_used
        varchar error_code
        int attempts "다시 채우기마다 +1"
        datetime started_at
        datetime updated_at "멈춘 작업 감시 기준"
    }
    analysis_modules {
        bigint analysis_id PK, FK
        varchar module_key PK "층 요약은 #layer:그룹"
        varchar layer_group "SCREEN|API|SERVICE|DATA|CONFIG|TEST|OTHER"
        varchar name
        varchar summary "500"
        int file_count
        boolean grounded
        char cache_key "하위 (path, content_hash) 정렬 해시"
        varchar prompt_version
        varchar model
    }
    analysis_routes {
        bigint id PK
        bigint analysis_id FK
        varchar method
        varchar path
        json steps "단계별 파일·줄 범위·문장"
        boolean grounded
        char cache_key
        datetime created_at
    }
    concepts {
        bigint id PK
        varchar name UK
        varchar category "15종 (K-1 12종 + WP-7b html·css·jpa, 애플리케이션 검사)"
        enum difficulty
        varchar summary
        varchar summary_beginner "수준별 요약 (V16)"
        varchar summary_junior "V16"
        varchar summary_senior "V16"
        text body
        text body_beginner "수준별 본문 (V16)"
        text body_junior "V16"
        text body_senior "V16"
        text example_code
        enum status "DRAFT|PUBLISHED|HIDDEN"
        enum source "SEED|AI|ADMIN (V7)"
        varchar reference_url
        int wish_count "반정규화"
        decimal avg_rating "반정규화"
    }
    ncs_units {
        varchar code PK "NCS 능력단위 코드 (ncsClCd)"
        varchar name
        tinyint level "NCS 수준 1~8"
        varchar definition
        varchar large_class "대분류"
        varchar middle_class "중분류"
        varchar small_class "소분류"
        varchar sub_class "세분류 (개발 6종)"
        date source_linked_on "원본 최종 연계일"
        datetime synced_at "스냅샷·관리자 동기화 시각"
    }
    concept_ncs_units {
        bigint concept_id PK, FK
        varchar ncs_code PK, FK
    }
    analysis_concepts {
        bigint analysis_id PK, FK
        bigint concept_id PK, FK
        bigint file_id FK "NULL 가능"
        varchar line_hint "예: L12-L30"
        varchar context_note
        boolean new_in_version "기준에 없던 개념 (V20)"
        varchar origin "PIPELINE|EXPANDED 전체 파일에서 더 찾음 (V69)"
    }
    concept_reviews {
        bigint id PK
        bigint concept_id FK "(concept_id, user_id) UK"
        bigint user_id FK
        tinyint rating "1~5"
        varchar content
    }
    concept_wishes {
        bigint user_id PK, FK
        bigint concept_id PK, FK
    }
    concept_notes {
        bigint user_id PK, FK
        bigint concept_id PK, FK
        varchar content "2000"
        datetime updated_at
    }
    quizzes {
        bigint id PK
        bigint analysis_id FK, UK
    }
    quiz_questions {
        bigint id PK
        bigint quiz_id FK
        bigint concept_id FK "NULL 가능"
        text question
        json choices "4개"
        tinyint answer_index "0부터"
        text explanation
        json evidence "근거 {path, quote} NULL 가능, V68"
        datetime invalidated_at "신고 인정 무효 NULL 가능, V68"
        varchar origin "PIPELINE|EXPANDED (V69)"
    }
    quiz_question_reports {
        bigint id PK
        bigint user_id FK
        bigint question_id FK
        varchar reason "WRONG_ANSWER|AMBIGUOUS|NOT_IN_CODE|OTHER"
        varchar comment "300자 NULL 가능"
        varchar status "OPEN|ACCEPTED|REJECTED"
        datetime created_at
        datetime updated_at
        datetime resolved_at "(user_id, question_id) UK, V68"
    }
    quiz_attempts {
        bigint id PK
        bigint quiz_id FK
        bigint user_id FK
        int score "맞힌 수"
        int total "문항 수"
        boolean partial "일부 문항 풀이 (V48, WP-7b)"
    }
    quiz_answers {
        bigint id PK
        bigint attempt_id FK "(attempt_id, question_id) UK"
        bigint question_id FK
        tinyint selected_index
        boolean is_correct
        boolean confident "확신해요 (V44)"
    }
    review_plans {
        bigint id PK
        bigint user_id FK "(user_id, concept_id, plan_date) UK"
        bigint concept_id FK
        date plan_date
        enum status "TODO|DONE"
        enum reason "WRONG|WISH|MANUAL|INTERVIEW (V24)|NCS (V26)"
        datetime done_at
        enum done_via "CHECK|QUIZ (V19)"
        bigint todo_concept_id "생성 열: TODO면 concept_id (V27), (user_id, todo_concept_id) UK"
        tinyint step "간격 단계 0~4 (V44)"
        enum grade "AGAIN|HARD|GOOD|EASY (V44)"
        bigint source_plan_id FK "이 TODO를 만든 평가의 계획 (V44)"
        boolean review_counted "평가 완료가 하루 복습 수에 들어갔는지, 퀴즈 제출로 끝내면 false (V64 #464)"
    }
    recommendation_reasons {
        bigint user_id PK, FK
        bigint concept_id PK, FK
        varchar reason
        varchar signal_key "V6"
    }
    recommendation_llm_calls {
        bigint id PK
        bigint user_id FK
        boolean succeeded "실패·형식 오류면 FALSE"
        datetime created_at "하루 한도·실패 유예 (V45)"
    }
    concept_prerequisites {
        bigint concept_id PK, FK
        bigint prereq_id PK, FK "선수 카드 (시드 frontmatter prereq)"
    }
    learning_days {
        bigint user_id PK, FK
        date day PK "KST 하루"
        int quiz_count
        int review_count
        int read_count
    }
    learning_reads {
        bigint user_id PK, FK
        bigint concept_id PK, FK
        date day PK "같은 날 같은 카드는 한 번"
    }
    user_questions {
        bigint id PK
        bigint user_id FK "(user_id, concept_id) 인덱스"
        bigint concept_id FK
        enum type "MCQ|OX"
        varchar question "300"
        json choices
        tinyint answer_index
        varchar explanation "500, NULL 가능"
    }
    self_explanations {
        bigint id PK
        bigint user_id FK
        bigint concept_id FK "NULL 가능, 파일 대상이면 NULL (V69)"
        bigint analysis_id FK "파일 대상일 때 (V69)"
        bigint analysis_file_id FK "파일 대상일 때, concept_id와 둘 중 하나 (V69)"
        varchar level "요청 때 회원 수준 (V56)"
        text text "30~1000자, 지우면 NULL (V56)"
        json cited_lines "근거 줄 [{startLine,endLine}] (V69)"
        enum status "PENDING|DONE|FAILED"
        varchar error_code "V56"
        json result "LLM 피드백"
        datetime requested_at "하루 한도"
        datetime started_at "실행기에서 시작한 시각, 멈춘 작업 감시 기준 (V67 UC-1)"
        datetime deleted_at "지우면 글·결과를 비우고 행은 남김 (V56)"
    }
    analysis_flow_units {
        bigint id PK
        bigint analysis_id FK
        int no
        varchar method
        varchar path
        varchar title
        varchar one_line
        json steps
        tinyint grounded
        varchar source
        varchar status
        bigint created_by FK
    }
    flow_unit_reads {
        bigint user_id PK,FK
        bigint flow_unit_id PK,FK
        datetime read_at
    }
    analysis_journey {
        bigint user_id PK,FK
        bigint analysis_id PK,FK
        datetime tour_done_at
    }
    analysis_journey_file {
        bigint user_id PK,FK
        bigint analysis_id FK
        bigint file_id PK,FK
        datetime read_at
    }
    concept_tracks {
        varchar track_key PK
        varchar name
        varchar description
        int sort_order
    }
    concept_track_items {
        varchar track_key PK,FK
        int position PK
        bigint concept_id FK
    }
```

### 3. 학습 챌린지·팀 (F-20a~c, F-24·25)

```mermaid
erDiagram
    users ||--o{ challenges : "등록 (관리자)"
    challenges ||--o{ challenge_participants : "참여 (CASCADE)"
    users ||--o{ challenge_participants : "참여"
    users ||--o{ teams : "팀장 (owner_id)"
    teams ||--o{ team_members : "멤버 (CASCADE)"
    users ||--o{ team_members : "가입"
    teams ||--o{ team_analyses : "공유받음 (CASCADE)"
    analyses ||--o{ team_analyses : "공유됨 (CASCADE)"
    team_analyses ||--o{ team_challenges : "복합 FK (CASCADE)"
    users ||--o{ team_challenges : "만든 팀장"
    teams ||--o{ team_projects : "팀 저장소 (CASCADE, T-1a)"
    team_projects ||--o{ team_project_ownerships : "담당 폴더 (CASCADE)"
    team_projects ||--o{ team_project_participants : "내 분석 연결 (CASCADE, V31)"
    users ||--o{ team_project_participants : "연결한 멤버"
    team_projects ||--o{ team_file_authors : "핵심 파일 만든 사람 (CASCADE, V87)"
    users |o--o{ team_file_authors : "짝지은 팀원"
    users ||--o{ team_project_ownerships : "내 담당 폴더"
    teams ||--o{ team_peer_questions : "피어 질문 (CASCADE, V49)"
    users ||--o{ team_peer_questions : "보낸·받은 사람"
    team_projects |o--o{ team_peer_questions : "관련 프로젝트 (SET NULL)"

    users {
        bigint id PK
    }
    analyses {
        bigint id PK
    }
    challenges {
        bigint id PK
        varchar title "100자"
        text description
        varchar image_url "/uploads/challenges/UUID.ext"
        date start_date
        date end_date "CHECK end >= start"
        enum goal_type "REVIEW_COUNT|QUIZ_COUNT|ANALYSIS_COUNT"
        int goal_value "CHECK > 0"
        bigint created_by FK
    }
    challenge_participants {
        bigint challenge_id PK, FK
        bigint user_id PK, FK
        int progress "min(센 수, goal_value)"
        datetime completed_at "달성 시각, 이후 고정"
        datetime joined_at
    }
    teams {
        bigint id PK
        varchar name "30자"
        varchar description "200자"
        bigint owner_id FK
        char invite_code UK "8자 (V8)"
        datetime invite_code_expires_at "7일 (V38)"
    }
    team_members {
        bigint team_id PK, FK
        bigint user_id PK, FK
        enum role "OWNER|MEMBER"
        datetime joined_at
        enum share_level "DETAIL|SUMMARY|HIDDEN 기본 SUMMARY (V31)"
    }
    team_analyses {
        bigint team_id PK, FK
        bigint analysis_id PK, FK
        datetime shared_at "V9"
        boolean content_open "WP-10 K5 내용 공개 (V49)"
    }
    team_challenges {
        bigint id PK
        bigint team_id FK "team_analyses 복합 FK"
        bigint analysis_id FK "team_analyses 복합 FK"
        date start_date
        date end_date "최대 30일"
        int target_rate "목표 정답률 1~100"
        bigint created_by FK "V10"
    }
    team_projects {
        bigint id PK
        bigint team_id FK "UNIQUE (team_id, source_url)"
        varchar source_url "정규화 주소"
        varchar name
        bigint created_by FK "V22"
    }
    team_project_ownerships {
        bigint team_project_id PK, FK
        bigint user_id PK, FK
        int position PK "고른 순서"
        varchar path "V22"
    }
    team_peer_questions {
        bigint id PK
        bigint team_id FK
        bigint from_user_id FK
        bigint to_user_id FK
        bigint project_id FK "NULL 가능"
        varchar path "NULL 가능, 300자"
        varchar question "500자"
        varchar answer "2000자, NULL 가능"
        datetime answered_at "처음 답한 시각 (V49)"
    }
    team_project_participants {
        bigint team_project_id PK, FK
        bigint user_id PK, FK
        datetime joined_at "V31"
        varchar github_login "39자, NULL 가능 (V80)"
    }
    team_file_authors {
        bigint id PK
        bigint team_project_id FK
        varchar path "500자"
        varchar github_login "NULL 가능"
        bigint user_id FK "NULL 가능"
        int commits
        datetime fetched_at "GitHub 초안이면 시각"
        tinyint confirmed "팀이 확정"
    }
```

## 테이블 목록

| 테이블 | 설명 | 주요 관계 | 기능 |
|---|---|---|---|
| users | 회원 (이메일·닉네임 UNIQUE, 수준 `level`, 희망 직무 `desired_job`(WP-8, NULL 가능), 역할 `USER`·`ADMIN`, 상태 `ACTIVE`·`WITHDRAWN`, 탈퇴 시각). 탈퇴는 행을 지우지 않고 `status=WITHDRAWN`으로 바꾸며 이메일·닉네임·소개를 즉시 마스킹한다(F-03). 같은 트랜잭션에서 그 회원의 Refresh 토큰 전부와 팔로우(양방향)를 지우고, 팀은 팀장이면 팀 삭제·멤버면 탈퇴 처리한다(F-20a). 그 회원의 분석은 진행 중이면 중단하고 F-19 삭제처럼 soft delete하며 파일·흐름·개념 연결을 지운다(#91). 게시글·댓글·리뷰·풀이·찜은 남기고, 화면은 `status`를 보고 작성자를 "탈퇴한 사용자"로 보여 준다  가입 때 쓴 초대 코드 `signup_invite_id`와 동의한 고지 버전·시각 `terms_version`·`terms_agreed_at`(기존·데모 회원은 NULL, V38) | - | F-01~03, WP-3 |
| refresh_tokens | Refresh 토큰. 원문 대신 SHA-256 해시(`token_hash` UNIQUE)와 만료 시각을 저장한다. 로그인 한 번에서 이어진 토큰은 같은 `family_id`(UUID)를 갖고, 재발급하면 이전 행은 지우지 않고 `rotated_at`을 채운다. 회전된 토큰이 30초 안에 다시 오면 401만, 30초 뒤에 오면 탈취로 보고 그 family를 모두 지운다. 비밀번호 변경·모든 기기 로그아웃은 회원의 모든 행을 지운다 (V38, WP-3) | users 1:N | F-02, WP-3 |
| signup_invites | 가입 초대 코드 (V38). 원문(12자, 화면은 XXXX-XXXX-XXXX)은 만들 때 한 번만 보이고 정규화(대문자, `-`·공백 제거)한 원문의 SHA-256 hex(`code_hash` UNIQUE)만 저장한다. 이름표, 최대 사용 수(1~500), 사용 수, 만료(유효 일수 마지막 날 23:59:59 KST), 취소 시각, 만든 관리자(CLI면 NULL). 가입은 행을 잠그고 유효(취소 안 됨·만료 전·사용 수 < 최대)한지 본 뒤 회원 행을 넣고 사용 수를 올린다 | users(가입자) 1:N, users(관리자) 1:N | WP-3 |
| notification_mutes | 끈 알림 종류 PK `(user_id, type)` (V38). 행이 있으면 그 종류를 끈 것이고, 알림을 넣을 때 `NOT EXISTS`로 거른다. 탈퇴 정리와 회원 FK CASCADE로 지워진다 | users 1:N | WP-3 |
| follows | 팔로우 PK `(follower_id, following_id)`, 역방향 조회용 `idx_follows_following`. 팔로우 수는 반정규화 없이 `COUNT(*)`로 센다. 팔로우 자체는 활동을 남기지 않는다 | users N:M users | F-04 |
| activities | 공개 활동 기록(팔로우 피드의 원천). `type`은 `ANALYSIS`·`REVIEW`·`WISH`·`POST`·`CHALLENGE_JOIN`·`CHALLENGE_COMPLETE`(V2에서 챌린지를 참여·달성으로 나눔). `target_id`는 type에 따라 분석·리뷰·카드·게시글·챌린지 id를 가리키는 **다형 참조라 FK가 없다**. 대상이 지워지거나 비공개가 돼도 행은 남기고, 피드 쿼리가 대상 테이블과 `LEFT JOIN`해 보일 것만 고른다. 예외로 챌린지 참여를 취소하면 그 `CHALLENGE_JOIN` 행은 지운다(F-25) | users 1:N | F-04, F-05a, F-11, F-12, F-17, F-25 |
| notifications | 헤더 알림(V18). 받는 회원·종류(`VARCHAR(40)`, 새 종류에 마이그레이션 불필요)·일으킨 회원(없으면 NULL)·문장(서버가 만든 주어 없는 문장, 120자)·이동 경로·읽은 시각. 받는 사람이 활성 회원일 때만 넣고(`INSERT … SELECT`), 자기가 한 일은 넣지 않는다. 탈퇴하면 받은 알림은 서비스가 지우고, 일으킨 알림은 남아 마스킹 닉네임으로 보인다. 90일보다 오래된 행은 매일 03:30 정리 작업이 지운다 | users 1:N (받는 사람·일으킨 사람) | NT-1 |
| analyses | 분석 요청과 결과 개요(JSON: summary·techStack·layers·readingOrder·apis, F-06 5.3절), 상태·진행률·실패 사유(error_code·error_message, V3), 인덱스 수치(`indexed_files`·`dropped_files`, V12), 퀴즈 상태·재생성 수(`quiz_status`·`quiz_regenerations`, V14)·실패 이유(`quiz_fail_reason` LLM_UNAVAILABLE·NO_VALID_QUESTIONS·ALL_REJECTED, V76), 프로젝트·버전(`project_id` NOT NULL·`project_version_id` 수집 전·수집 실패면 NULL, V15), 증분 재분석 기준(`base_analysis_id`·`base_version_id`, 지워진 파일 `removed_files`·`removed_paths`, V20. 같은 프로젝트·수준·DONE·간이 모드 아닌 이전 분석), 접수 직후 상태 `QUEUED`(대기 순번, V45)·취소는 FAILED + `ANALYSIS_021`(WP-4), 분석 범위 `source_ref`·`source_subdir`·감지한 스택 `stack_summary`·지원 밖 파일 `unsupported_file_count`·`unsupported_extensions`(V50)·완료 시각 `completed_at`(V51, 예상 시간 중앙값), 요청 때 중점 `focus`·개념 추출 결과 `concept_status`(READY·EMPTY·FAILED·RUNNING)·다시 뽑기 수 `concept_reruns`(V57, WP-5), 공개 여부, 제목·메모, 삭제 시각(soft delete, V2). 삭제하면 서비스가 파일·흐름·개념 연결을 지우고 `deleted_at`을 채운다. 퀴즈·풀이는 남는다(통계·챌린지·일일 한도가 읽음) | users·projects 1:N, project_versions 0..1:N | F-05a, F-06, F-19, L-1a, P-1a |
| projects | 분석 묶음 단위(저장소·ZIP 프로젝트, V15). 저장소 프로젝트는 (회원, 정규화한 주소, 브랜치, 하위 폴더)마다 하나(V50부터 UNIQUE `(user_id, source_url, source_ref, source_subdir)`, 빈 값 = 기본 브랜치·전체, 이름은 `repo (dev) / backend`. 팀 프로젝트 연결은 빈 조합만, WP-4 AC23), ZIP은 `source_url` NULL이라 요청마다 새로 생기고 `projectId`를 보내면 그 프로젝트에 붙는다. 이름 100자(바꿀 수 있음, 분석 `title`과 별개). 새 커밋 배지 조회 결과(`latest_commit_*`·`latest_checked_at`)를 5분 캐시로 둔다(조회 실패도 저장). 목록·상세는 삭제하지 않은 분석이 있는 프로젝트만 보인다 | users 1:N | P-1a |
| project_versions | 프로젝트 버전. 번호는 프로젝트 안에서 최대 + 1(UNIQUE `(project_id, number)`), 저장소 분석은 FETCHING에서 기본 브랜치 최신 커밋으로 찾거나 만들고(UNIQUE `(project_id, commit_sha)`, 같은 커밋을 다른 수준으로 분석하면 같은 버전), 커밋 정보가 없는 버전(ZIP·커밋 조회 실패·V15 백필)은 `commit_sha` NULL로 여럿 있을 수 있다 | projects 1:N | P-1a |
| analysis_files | 저장소 인덱스 전체(코드·test·migration·doc, 최대 2,000개, 키 마스킹된 원문은 V37부터 `file_blobs`에 두고 `content_hash`로 참조). 그중 설명 대상으로 고른 최대 30개만 `selected = TRUE`(중요도 `importance`, V12)이고 설명·개념·퀴즈·흐름·구조와 기본 파일 목록은 이 행만 본다 (선별 밖 목록 `selected=false`·파일 상세는 F-28b부터 인덱스 전체). 한 줄 역할(role, V4)과 설명(summary). 원문 해시 `content_hash`(SHA-256, V20 STORED 생성 열 → V37 앱이 계산하는 일반 열·`file_blobs` FK)·기준과 비교한 `change_type`·기준 설명 복사 여부 `explanation_reused`(V20). 학습 필드 `why_this_way`(이 방식을 고른 이유·대가)·`common_misconception`(흔한 오해, 퀴즈 오답 소재로도 씀, V21. 둘 다 NULL 가능, 증분 재분석 때 설명과 함께 복사). 분석 뒤 주인이 파일을 넣고 뺄 수 있다(`selected` 갱신, 30개 상한·하나는 남김, WP-5 AC30·AC31). 분석 주인이 설명 없는 파일(선별 밖·설명 실패)을 요청해 설명받으면 `explain_status`(PENDING·DONE·FAILED, 파이프라인 설명은 NULL)·`explain_requested_at`(하루 한도 세기, V30). 설명을 저장한 시각 `explained_at`(진행 화면 "읽은 파일" 순서, V45). 전역 예외 처리기 후보 `error_advice`(저장할 때 주석을 지운 코드로 계산, 실패 흐름 입력·바깥 층 근거가 원문 LIKE 대신 이 열로 고른다, V65 #470) | analyses 1:N | F-05a, F-06, F-26a, P-1b, F-27b, F-28b |
| file_blobs | 파일 원문 공유 저장 (N8, V37). PK는 키를 가린 원문의 SHA-256 hex라 같은 원문은 여러 분석·버전이 한 행을 참조한다. 줄 수 `line_count`(V57 STORED 생성 열, 개념 위치 줄 판정, #433). 파일을 지울 때(분석 삭제·재실행·탈퇴) 어떤 `analysis_files`도 참조하지 않게 된 행을 같은 트랜잭션에서 지운다(결정 26 "원문은 분석이 있는 동안 유지") | analysis_files 1:N | WP-2 |
| analysis_flows | API 실행 흐름(endpoint `"{METHOD} {path}"`·시나리오 `scenario` NORMAL·FAILURE(V57, WP-5)가 분석 안에서 UNIQUE, 분석당 FAILED 아닌 흐름 6개, 주인이 DONE·FAILED 흐름을 지울 수 있음, 상태 PENDING·DONE·FAILED, 요약·단계 JSON 캐시·실패 코드, V5). FAILED 다시 시도 수 `retry_count`(최대 3, V36) | analyses 1:N | F-07, WP-2 |
| analysis_interviews, interview_questions | 분석 하나의 면접 예상 질문(V17). 생성 상태(PENDING·DONE·FAILED, NONE은 흐름·자소서 질문만 붙은 행이고 행이 없어도 NONE으로 본다)·실패 코드·DONE 다시 만들기 사용 수(분석당 2회)·마지막 생성 시각을 분석당 1행에 두고, 질문(5~12개, 번호·범주·질문·핵심 포인트·근거 `{fileId, path, startLine, endLine}`·관련 카드 id, 모두 JSON 열)은 별도 테이블이다(I-1b가 질문 id에 답을 붙인다). FAILED는 질문이 없고, 다시 만들기가 성공하면 질문을 통째로 바꾼다. **#460(V63)부터** 다시 만들기가 성공하면 이전 묶음을 지우지 않고 `archived_at`을 찍어 보관하고(`generation`으로 묶음 구분, 답·피드백이 남는다), 실패하면 이전 묶음을 그대로 둔다. 분석 삭제·재실행 때 서비스가 지우고(`AnalysisDeletedEvent`), 관련 카드는 조회 때 지금 숨김이 아닌 카드만 보인다. T-1b(V23): 범주에 "내가 안 만든 부분"(`NOT_MINE`, 담당 밖 파일만 근거, 최대 3개)을 더하고, 질문을 만들 때 쓴 담당 폴더(같은 주소 팀 프로젝트들의 내 담당 합집합)를 `owned_paths` JSON에 남긴다(담당 없이 만들었거나 DONE이 아니면 NULL) | analyses 1:0..1, analysis_interviews 1:N | I-1a, T-1b |
| interview_feedback_usages | 면접 답 피드백 하루 사용 기록 (V92). 요청(보냄·다시 시도)마다 답 하나에 1행이고 실패하면 지운다. 답이 지워져도 `answer_id`만 NULL이 되고 행이 남아 하루 한도가 되살아나지 않는다 (`cover_letter_usages`와 같은 방식) | users 1:N, interview_answers 1:0..1 | F-28a |
| analysis_pitches | 분석 하나의 프로젝트 소개 자료(V28, I-2). 생성 상태(PENDING·DONE·FAILED, 행이 없으면 NONE)·실패 코드·DONE 다시 만들기 사용 수(분석당 2회)·마지막 생성 시각과 내용 JSON(`shortScript` 30초 소개, `longScript` 2분 소개, `techChoices[]` 기술 이름·이 코드에서의 역할·대안·포기한 것·근거 `{fileId, path, startLine, endLine}`·관련 카드 id)을 분석당 1행에 둔다. 다시 만드는 동안(PENDING)은 이전 내용을 남기고 성공하면 바꾸며, 실패하면 이전 내용을 두고 DONE으로 돌아간다(까닭은 `error_code`). FAILED는 처음 만들기가 실패한 것이라 내용이 없다. 분석 삭제·재실행 때 서비스가 지운다(`AnalysisDeletedEvent`). 포트폴리오 Markdown 내보내기는 이 내용과 개요·버전·면접 질문으로 만든다  내가 고친 30초·2분 소개(V54, WP-9 I7)는 AI 원본과 따로 두어 다시 만들어도 남고, 포트폴리오는 고친 글을 쓴다 | analyses 1:0..1 | I-2 |
| analysis_share_links | 분석의 비밀 링크 (P11·R3). 토큰 원문은 만들 때 응답에만 주고 SHA-256 hex만 저장한다. 활성(취소 안 됐고 만료 전) 링크의 토큰을 `X-Share-Token` 헤더로 보내면 비공개 분석도 공개 분석의 남과 같은 범위(선별 파일만, 메모 없음)로 본다. 분석당 활성 5개, 기간 1·7·30일. 취소해도 행은 남기고(`revoked_at`), 분석 물리 삭제 시 CASCADE (V32) | analyses 1:N | WP-1 |
| analysis_level_runs | 분석의 원래 수준이 아닌 수준(입문·주니어·숙련) 설명을 만드는 백그라운드 작업 (F3, V33). 분석·수준마다 1행(UNIQUE `(analysis_id, level)`)이고 다시 요청하면 같은 행을 다시 쓴다. 지금 보는 파일(`focus_file_id`)을 먼저, 개요 → 파일 묶음 → 흐름 순서로 만들며 단위 수(`total_units`·`done_units`·`failed_units`)로 진행을 보인다. 주인만 요청·취소하고, 분석 하루 한도에 `requested_at`으로 세되 이번 요청에서 만든 것이 없으면(`made_units` 0, 실패·만들기 전 취소) 세지 않는다. 다시 요청할 때마다 `attempt`를 늘리고 작업은 자기 `attempt`일 때만 행을 써, 취소 직후 다시 요청해도 옛 작업이 끼어들지 않는다(V34). 서버가 재시작되면 진행 중 행을 FAILED로 | analyses 1:N, users 1:N | WP-6 |
| analysis_level_explanations | 수준별 설명 글 (V33). 대상(`target_type` OVERVIEW·FILE·FLOW, `target_id`)마다 한 행이고 `content` JSON에 그 수준 글(개요 요약·레이어 역할·읽는 순서 / 파일 역할·요약·왜·흔한 오해 / 흐름 요약·단계 제목·설명)을 둔다. 원래 수준 글은 기존 열(`analyses.overview`·`analysis_files`·`analysis_flows`)에 그대로 두고 여기에 복사하지 않는다. 흐름 단계의 개수·순서·파일은 원래 흐름을 따른다 | analyses 1:N | WP-6 |
| explanation_notes | 설명 문단 하나를 주인이 고친 글과 메모 (I3, V35). 문단 키는 `(level, target_type, target_id, field)`이고 흐름 단계는 `steps.{i}`(0부터). `edited_text`는 누구에게나 보이고("작성자 수정", AI 원문은 "원본 보기"), `memo`는 주인에게만 보인다. 고친 글·메모가 모두 비면 행을 지운다. 원래 수준 글도 같은 키로 고칠 수 있다 | analyses 1:N | WP-6 |
| explanation_reports | 설명 문단 "틀렸어요" 신고 (C5, V35). 회원·문단마다 1행이라 다시 신고하면 이유만 바뀐다(코드와 달라요·이해가 안 돼요·수준이 안 맞아요). 본 회원 자신의 신고만 응답에 `myReport`로 실린다. 관리자 수준 지표(F4)가 기간 안 신고를 수준·이유별로 센다 | analyses 1:N, users 1:N | WP-6 |
| cover_letter_checks | 자소서 검증·쓸 거리 찾기(V53, WP-9 L1~L7). 모드 CHECK(자소서 문장마다 코드 근거 라벨·면접 질문·빠진 강점)·MATERIAL(자소서 없이 소재·빈칸 질문·STAR 뼈대). 원문은 처리 중에만 두고 "원문 저장"을 끄면(기본) DONE·FAILED 저장 때 지운다. 결과 JSON에는 원문 문장 대신 AI가 요약한 주장만 둔다. 본인만 읽고, 분석을 지우면 서비스가 함께 지운다(분석은 soft delete) | users 1:N, analyses 1:N | WP-9 |
| news_items | 개발 뉴스(V90, FR-1f AC74). 3시간마다 Hacker News·기업 기술블로그 RSS에서 제목·원문 링크·발췌 200자·발행 시각만 쌓고(같은 링크 한 번, DS-12·DS-13) `NEWS_TAG`가 시드 개념 이름을 붙인다. 회원과 이어지지 않는 공용 표 |
| cover_letter_usages | 자소서 하루 한도(5회) 사용 기록(V55, WP-9 AC8). 원문·결과 없이 요청 시각만 둔다. 검증을 지워도 남아(`check_id` NULL) 확인·삭제를 되풀이해 한도를 넘기지 못한다. FAILED는 세지 않는다 | users 1:N, cover_letter_checks 1:0..1 | WP-9 |
| code_questions | 분석 코드에 한 질문과 답(V58, WP-11 K2). 답은 근거 출처(`citations` JSON, 프롬프트에 넣은 조각 안의 파일·줄 범위만)와 함께 저장하고 질문한 회원 본인만 본다. PENDING(답을 만드는 중)·DONE·FAILED(LLM 실패, 목록에 안 보임). 분석을 지우면 서비스가 함께 지우고(분석은 soft delete), 회원 탈퇴 때 남의 분석에 한 질문도 지운다. `file_id`는 FK 없음(출처의 `path`가 정본). `thread_id`(V59, WP-15)는 대화 id로 그 대화 첫 질문의 id이고(첫 질문은 자기 id, V59 전 질문은 1턴 대화), 대화 삭제가 이 값으로 행을 지운다. `room`·`context`(V89, FR-1c)는 서랍 묻기의 방과 맥락(고른 파일·줄·노드·흐름 단계·푸는 문항·카드)이고, 출처 `kind`는 코드(CODE) 외에 코드가 붙인 개념 카드·NCS·내 학습 기록(CARD·NCS·RECORD)이다 | analyses 1:N, users 1:N | WP-11, WP-15, FR-1c |
| flow_requests | 실행 흐름 회원 하루 한도(20회) 접수 기록(V61, #458). 흐름을 지워도 남아 "만들기 → 지우기" 반복도 센다. 지금 FAILED인 흐름의 기록은 세지 않는다. 흐름마다 한 행(`flow_id` 유일 키, V62)이고 다시 시도하면 `created_at`을 그때로 옮긴다 | users 1:N | WP-5 (#458) |
| code_question_usages | 코드 질문 하루 한도(20회) 사용 기록(V58, WP-11 AC25). 질문을 지워도 남아(`question_id` NULL) 분석 삭제로 횟수를 되돌리지 못한다. LLM 실패면 행을 지워 세지 않는다 | users 1:N, code_questions 1:0..1 | WP-11 |
| code_chunk_embeddings | 코드 조각 임베딩 벡터(V58, WP-11 AC23). 조각 원문 SHA-256과 모델이 키라 같은 내용이면 다른 분석·회원과 함께 쓴다. 원문은 두지 않는다(`file_blobs`에만) | - | WP-11 |
| interview_answers | 면접 질문에 쓴 내 답과 AI 피드백(V24, I-1b). 질문마다 여러 번 답할 수 있고(최신순으로 보인다), 질문마다 피드백을 만드는 중(PENDING) 답은 하나다. 피드백은 요청 시 비동기 생성이고 DONE이면 등급(GOOD·PARTIAL·WEAK, 짚은 포인트 수·개념 오류로 서버가 정함)과 `feedback` JSON(짚은·빠진 포인트 번호, 개념 오류 0~3개, 보완 방향, 복습 추가 결과)을 둔다. 개념 이름은 저장하지 않고 조회 때 지금 숨김이 아닌 카드만 채운다. 질문을 다시 만들거나 분석을 지우면 FK CASCADE로 함께 지워지고(이미 넣은 복습 계획은 남는다), F-28a 면접 피드백 하루 한도는 `user_id`·`requested_at`(보냄·다시 시도 때 지금 시각, V29)으로 FAILED가 아닌 답을 센다 . 꼬리 질문 답은 원래 답 id(`follow_up_of`, 깊이 1)와 꼬리 질문 글을 두고, 버전은 같은 질문·같은 원래 답 안의 순번으로 조회 때 센다. 타이머를 켜면 걸린 초(`elapsed_seconds`)를 둔다(V54, WP-9 K4·I6). FR-1e(V88)부터 음성 답이면 `source`=VOICE와 브라우저가 잰 전달력(`delivery`)을 두고, 피드백 뒤 답변 주장을 내 코드와 대조한 판정(`claims`)과 항목 점수(`rubric`)를 함께 저장한다(대조가 실패하면 NULL, 피드백은 DONE) | interview_questions 1:N, users 1:N, 자기 참조 | I-1b, WP-9 |
| concepts | 개념 카드 (상태 DRAFT/PUBLISHED/HIDDEN, 출처 SEED/AI/ADMIN — ADMIN은 관리자가 직접 만든 카드, V7). AI 초안은 분석의 EXTRACTING 단계가 `DRAFT·AI`로 만들고 예제 코드·출처는 비워 둔다(관리자 검수 F-13에서 채움). `name` UNIQUE라 같은 이름이면 기존 카드를 쓴다. 관리자는 DRAFT만 삭제할 수 있고(연결은 FK CASCADE), 시드 재적용(`R__seed_concepts.sql`)은 내용만 덮어쓰고 상태·`wish_count`·`avg_rating`은 유지한다. 카테고리는 12종(`java·spring·web·security·mybatis·vue·database·javascript·tooling·typescript·react·cs`, K-1. 컬럼은 VARCHAR(50) 그대로이고 애플리케이션이 검사). 수준별 한 줄 요약 `summary_beginner/junior/senior`(VARCHAR(300))와 수준별 본문 `body_beginner/junior/senior`(TEXT)는 모두 NULL 가능(V16): AI 초안은 요약 3개만, 시드·관리자는 둘 다 채울 수 있다. 상세 API는 언제나 3개 `levels`로 준다 | - | F-08~13, K-1 |
| analysis_concepts | (V69부터 `origin` PIPELINE·EXPANDED: 전체 파일에서 더 찾은 개념) 분석 ↔ 개념 연결과 코드 위치(파일 `file_id`, 줄 `line_hint` 예: L12-L30, 맥락 `context_note`). EXTRACTING 단계(F-08)가 채우고, PK `(analysis_id, concept_id)`라 한 분석에서 개념 하나는 위치 하나다. 분석당 최대 15개. 증분 재분석은 안 바뀐 파일의 기준 연결을 복사하고, 기준에 없던 개념은 `new_in_version` TRUE(V20) | analyses N:M concepts | F-08, F-10, P-1b |
| concept_reviews | 카드 리뷰(별점 1~5 CHECK, 내용). 회원당 카드 하나에 리뷰 1개(UNIQUE `(concept_id, user_id)`, V2). 쓰고 고치고 지울 때마다 같은 트랜잭션에서 카드 행을 잠그고 `concepts.avg_rating`을 다시 계산한다. 작성자 FK는 RESTRICT(V2)라 탈퇴해도 리뷰가 남는다 | concepts 1:N, users 1:N | F-11 |
| ncs_units | NCS(국가직무능력표준) 능력단위 = 바탕 오픈데이터(DS-10, 한국산업인력공단·공공데이터포털 15150267, 이용허락범위 제한 없음, V25). 개발 6종 세분류(응용SW·DB·보안·UI/UX엔지니어링, SW아키텍처, IT테스트)만, 구버전 제외(12-02 기준 91건). PK는 원본 코드(`2001020211_23v6`), 세분류 인덱스. 시드(`R__seed_ncs_units.sql`, 스냅샷 `data/ncs/ncs-units.json`에서 생성)와 관리자 동기화가 upsert만 하고 지우지 않는다(카드 연결 보존). 시드는 `synced_at`이 더 최근인 행(관리자 동기화)을 덮어쓰지 않는다 | - | K-2a |
| concept_ncs_units | 카드 ↔ 능력단위 PK `(concept_id, ncs_code)`, 역방향 인덱스. 개념 카드는 능력단위에 연결된 파생 학습 콘텐츠다. 시드 카드는 frontmatter `ncs:` 또는 카테고리 기본 연결(`resources/ncs/category-defaults.json`)로 시드가 다시 만들고, AI 초안 카드는 저장할 때 카테고리 기본 연결을 붙인다. 카드를 지우면 CASCADE, 능력단위 FK는 RESTRICT | concepts N:M ncs_units | K-2a |
| concept_wishes | 카드 찜 PK `(user_id, concept_id)`. 찜·해제 때 카드 행을 잠그고 `concepts.wish_count`를 행 수로 다시 센다(탈퇴 회원의 찜도 센다). 찜하면 내일 복습 계획(`WISH`)과 `WISH` 활동이 한 번 생긴다 | concepts N:M users | F-12 |
| concept_notes | 카드별 내 메모 PK `(user_id, concept_id)`(V40, WP-13a I8). 본인만 보고(공개 프로필·카드 상세·목록에 남의 메모가 나오지 않음), 앞뒤 공백을 뺀 1~2,000자. PUT이 없으면 만들고 있으면 바꾼다(`created_at`·`updated_at`은 서비스 Clock). 탈퇴하면 같은 트랜잭션에서 지운다(리뷰·찜과 달리 남기지 않음). 카드 목록 `scope=MINE`·`hasNote`가 읽는다 | concepts N:M users | WP-13a |
| quizzes, quiz_questions | (V69부터 문항 `origin` PIPELINE·EXPANDED: 전체 파일에서 더 찾은 문항) 분석별 퀴즈와 문항(선택지 4개 JSON 문자열 배열, 정답 위치 0부터, 해설, 관련 카드 `concept_id` NULL 가능). 분석 파이프라인 QUIZ 단계(F-14)가 분석당 1번 만들고(`analysis_id` UNIQUE, 재생성 없음) 문항 번호는 id 순서다. 생성이 실패하면 행이 없다 | analyses 1:1, concepts 1:N | F-14 |
| quiz_attempts, quiz_answers | 풀이 기록(`score` 맞힌 수, `total` 문항 수)과 문항별 답안(UNIQUE `(attempt_id, question_id)`). 같은 퀴즈를 다시 풀면 새 풀이로 쌓인다. 분석을 soft delete해도 남는다(통계·챌린지가 읽음). `partial`(V48)은 틀린 문항만 다시 푼 풀이로, 지난 풀이 요약·팀 이해도의 최근 풀이에서 뺀다 | users·quizzes 1:N | F-14, WP-7b |
| review_plans | 날짜별 복습 계획. 퀴즈 제출 때 틀린 공개 개념이 `reason=WRONG`(F-14), 찜할 때 `WISH`(F-12가 `ReviewPlanService.addWish` 호출), 카드 상세 "복습에 추가"로 `MANUAL`(F-15), 면접 답 피드백이 빠졌다·틀렸다고 짚은 관련 카드가 `INTERVIEW`(V24, I-1b, 오답과 같은 날짜 규칙), 복습 계획 "능력단위로 담기"로 고른 NCS 능력단위의 아직 학습하지 않은 카드가 `NCS`(V26, K-2b, 내 수준 먼저 최대 5장, 고른 날짜)로 들어간다. 찜 자동 추가는 내일 날짜, 모두 TODO로 시작하고 한 회원·카드의 TODO는 하나만 둔다. 완료하면 `status=DONE`·`done_at`, 완료 방법 `done_via`(V19, L-1c: `CHECK` 체크, `QUIZ` 정답으로 그 개념이 학습함이 되어 자동 완료. 그때 체크로 끝낸 그 개념의 계획도 `QUIZ`로 바뀐다). L-1c부터 오답은 내일부터 그 카드의 계획이 없는 날짜에 넣고 검수 중(DRAFT) 카드도 넣는다. 챌린지 "개념 복습"은 `QUIZ`와 퀴즈가 필요 없는 카드의 완료만 센다. 공개되지 않은 카드의 계획은 목록·API에서 빠진다(행은 둔다). UNIQUE `(user_id, concept_id, plan_date)`, 한 회원·카드의 TODO 하나는 V27 생성 열 `todo_concept_id`(TODO면 `concept_id`, 아니면 NULL)의 UNIQUE `(user_id, todo_concept_id)`로 DB가 강제한다 (#329, 다른 날짜로 동시에 넣거나 되돌려도 둘이 되지 않음) WP-7(V44)부터 4버튼 평가(`grade`)로 완료하면 그 단계(`step` 0~4, 간격 1·3·7·14·30일)로 다음 회차 TODO를 만들고 `source_plan_id`에 원래 계획을 둔다(되돌리기 때 지움). 퀴즈 정답 완료도 확신하면 `GOOD`, 아니면 `HARD`로 평가한다. 퀴즈 정답 완료는 하루 복습 수에 더하지 않으므로 `review_counted`(V64)가 FALSE다 | users·concepts 1:N | F-14, F-15, WP-7 |
| concept_prerequisites | 카드의 선수 개념 PK `(concept_id, prereq_id)` (V44, WP-7 G9). 시드 frontmatter `prereq:`를 `R__seed_prereqs.sql`이 채운다. 선수는 같은 시드 카드 이름만 쓰고 순환이 없어야 한다(`seed-build` 검사, UC-6에서 77 → 266개, UC-7 뒤 282개). 학습 순서(UC-8 L2 `GET /api/analyses/{id}/learning-path`, 카드 상세 `nextConcepts`)의 재료다 | concepts N:M concepts | WP-7, UC-6 |
| learning_days | 회원의 학습한 날 PK `(user_id, day)` (V44, WP-7 G8). KST 하루마다 확인 행동 수(퀴즈 답 `quiz_count`·복습 평가 `review_count`)와 카드 읽기 수(`read_count`)를 센다. 하루 목표(`users.daily_goal`)와 비교한다. 퀴즈 제출로 끝낸 복습은 `review_plans.review_counted`(V64)로 되돌릴 때 빼지 않는다 | users 1:N | WP-7 |
| learning_reads | 카드 읽기 기록 PK `(user_id, concept_id, day)` (V44, WP-7 AC22). 같은 날 같은 카드 읽기는 한 번만 `learning_days.read_count`에 센다 | users 1:N, concepts 1:N | WP-7 |
| user_questions | 내 문항 (V44, WP-7 I5). 회원이 카드에 직접 만든 객관식(`MCQ`)·OX 문항(질문 300자, 보기 JSON, 정답 위치, 해설 500자). 본인만 보고 오늘 복습 모드에서 푼다 | users 1:N, concepts 1:N | WP-7 |
| self_explanations | 내 말로 설명하기 (V44, WP-7 G10, V56 WP-7b AC32·AC33). 카드 개념을 내 글(30~1,000자)로 설명하면 LLM 피드백을 비동기로 만든다(PENDING·DONE·FAILED, 요청 때 회원 수준 `level`). 본인만 본다. 지우면 글·결과를 비우고 `deleted_at`만 남긴다(행을 지우면 하루 한도를 되풀이해 넘길 수 있어서, `cover_letter_usages`와 같은 이유). 멈춘 작업 감시는 `started_at`(V67)부터 잰다 V69(AX-1)부터 파일 단위도 쓴다: `concept_id`는 NULL 가능, `analysis_id`·`analysis_file_id`(CASCADE)·`cited_lines`(근거 줄 JSON)가 생기고 둘 중 하나(카드 또는 파일)만 채우는 규칙은 코드가 지킨다(MySQL은 CASCADE FK 열에 CHECK를 걸 수 없다). | users 1:N, concepts 1:N | WP-7b |
| recommendation_llm_calls | 추천 이유 LLM 호출 기록(V45, WP-4 AC3·AC4). 성공·실패·형식 오류를 모두 1행으로 남겨 회원별 하루 한도(`ai-limits.recommendation`, 사용량 종류 `RECOMMENDATION`)를 세고, 마지막 실패 시각으로 실패 유예(기본 10분)를 판단한다. `(user_id, created_at)` 인덱스 | users 1:N (CASCADE) | WP-4 |
| recommendation_reasons | 추천 이유 캐시. PK `(user_id, concept_id)`, 이유를 만들 때의 신호 키 `signal_key`(예: `w2c1k0l1`, V6)가 지금 신호와 다르면 다시 만든다. LLM이 실패해 규칙 문장을 준 카드는 저장하지 않는다 | users·concepts | F-16 |
| posts | 게시글 (게시판 `board_type` QNA/REVIEW/FREE, 제목·본문, 조회수, 분석·카드 첨부 각 0~1개). 제목 100자·본문 5000자는 애플리케이션 검증이다. 첨부 분석이 soft delete되면 `analysis_id`는 남고 첨부가 `viewable: false`로 보인다. 공개 분석이라도 **주인이 탈퇴했으면** 작성자 본인 외에는 `viewable: false`다(#92). 카드가 실제로 지워지면 FK `ON DELETE SET NULL`로 첨부가 사라진다. 작성자 FK는 RESTRICT(V2), 글을 지우면 댓글은 CASCADE | users 1:N, analyses·concepts 0..1:N | F-17 |
| comments | 댓글(500자는 애플리케이션 검증). 목록은 `idx_comments_post_created`로 작성순. 내용이 바뀔 때만 서비스가 `updated_at`을 앱 시각으로 넣어 "수정됨"을 판정한다. 작성자 FK는 RESTRICT(V2), 활동은 남기지 않는다. WP-13b J7(V42): 답글은 최상위 댓글 하나를 `parent_id`로 가리키고(1단계, 부모 CASCADE) 답 받은 회원을 `reply_to_user_id`(SET NULL)에 둔다. 답글이 남은 댓글을 지우면 `deleted_at`을 채운 자리표시로 남고 마지막 답글이 지워지면 함께 지운다. 글의 댓글 수는 자리표시를 세지 않는다 | posts 1:N, users 1:N, comments 1:N(답글) | F-18, WP-13b |
| community_reports | 커뮤니티 글·댓글 신고(V43, WP-13b A2). 회원·대상마다 한 행 `UNIQUE(user_id, target_type, target_id)`(다시 신고하면 사유만 바뀜). 댓글 신고도 `post_id`에 그 글을 넣어 글이 지워지면 CASCADE로 함께 지워지고, 댓글만 지워질 때(자리표시 포함)·관리자가 무시할 때는 서비스가 지운다. 관리자 대기열은 대상별로 묶어 최근 신고 순 | posts 1:N, users 1:N | WP-13b |
| quiz_question_reports | 퀴즈 문항 "문항이 틀렸어요" 신고(V68, UC-2 R1). 회원·문항마다 한 행 `UNIQUE(user_id, question_id)`(처리 전이면 다시 보내 사유·설명이 바뀌고, 처리 뒤면 409). 관리자가 문항 단위로 인정하면 열린 신고가 모두 `ACCEPTED`가 되고 문항에 `invalidated_at`·`hidden_at`이 찍혀 퀴즈·오답 노트·학습함·정답률·오답 복습 판정에서 빠진다(분석 주인도 다시 보이게 할 수 없음), 기각하면 `REJECTED` | quiz_questions 1:N, users 1:N | UC-2 |
| challenges | 학습 챌린지 (제목 100자, 설명, 대표 이미지 경로 `/uploads/challenges/{UUID}.{ext}`, 기간 `start_date`~`end_date` CHECK, 목표 유형 `REVIEW_COUNT`·`QUIZ_COUNT`·`ANALYSIS_COUNT`와 목표값 CHECK > 0, 등록 관리자 `created_by`). 시작한 챌린지는 목표 유형·값·시작일을 바꿀 수 없다. 삭제는 실제 삭제이고 참여 기록은 CASCADE로 함께 지워진다 | users(등록 관리자) 1:N | F-24 |
| challenge_participants | 챌린지 참여 PK `(challenge_id, user_id)`와 달성도. `progress`는 복습 완료·퀴즈 풀이·분석 완료가 생길 때 기간 안 활동을 다시 세어 `min(센 수, goal_value)`로 저장하고, 목표에 닿는 순간 `completed_at`을 채우고 `CHALLENGE_COMPLETE` 활동을 남긴다. **달성한 뒤에는 다시 세지 않는다**(되돌려도 고정). 조회 API는 저장값만 읽는다. 참여 취소는 달성 전·종료 전에만 되고 행을 지운다 | challenges N:M users | F-25 |
| teams | 팀 (이름 30자, 소개 200자, 팀장 `owner_id`, 초대 코드 `invite_code` CHAR(8) UNIQUE — I·O·0·1을 뺀 32자에서 생성, 재발급하면 이전 코드는 무효, V8). 초대 코드 만료 `invite_code_expires_at`(만들거나 다시 만든 뒤 7일, 지나면 가입 400 `TEAM_017`, V38). 팀장이 떠나거나 탈퇴하면 가장 먼저 가입한 팀원(같으면 회원 id 작은 쪽)에게 넘기고 혼자면 팀을 지운다 (WP-3) | users(팀장) 1:N | F-20a, WP-3 |
| team_members | 팀 멤버 PK `(team_id, user_id)`, 역할 `OWNER`·`MEMBER`(역할의 정본, 팀당 OWNER 1명. 팀장 넘기기·떠날 때 위임은 WP-3), 가입 시각. 팀당 10명·1인 5팀은 서비스가 `teams` 행 잠금 후 센다. 팀 삭제·회원 탈퇴 시 지워진다(FK CASCADE·탈퇴 정리, V8). 팀원에게 보이는 내 퀴즈 결과 수준 `share_level`(자세히·합계만·숨김, 기본 합계만. 합계만이면 팀 합계에만 들어가고 개인 값은 본인에게만, 숨김이면 합계에서도 빠진다, V31) | teams N:M users | F-20a, WP-1 |
| team_analyses | 팀 공유 분석 PK `(team_id, analysis_id)`, 공유 시각. 공유한 사람 = 분석 주인(`analyses.user_id`). 팀당 미삭제 10개(서비스가 `teams` 행 잠금 후 셈), 같은 분석을 여러 팀에 공유 가능. 공유받은 팀 멤버는 그 퀴즈만 풀 수 있고, `content_open`(WP-10 K5, V50, 기본 FALSE)을 켜면 지금 멤버가 공개 분석과 같은 범위(선별 파일만)로 분석을 읽는다(공유한 사람만 바꿈). soft delete된 분석은 지우지 않고 조회·권한에서 거른다. 팀 삭제·분석 삭제 시 CASCADE, 공유자가 팀을 떠나거나 탈퇴하면 서비스가 지운다 (V9) | teams N:M analyses | F-20b |
| team_projects | 팀 프로젝트(T-1a): 팀장이 등록한 저장소. 정규화 주소(`projects.source_url`과 같은 규칙, UNIQUE `(team_id, source_url)`), 이름(주소 마지막 조각), 등록한 팀장. 팀당 3개(서비스가 `teams` 행 잠금 후 셈). 팀원은 이 주소로 각자 분석하고, 화면은 멤버마다 `projects.source_url`이 같은 내 프로젝트의 가장 최근 DONE 분석(기준 분석)과 자기 최근 풀이로 레이어별 이해도를 계산한다(저장하지 않음). 팀 삭제 시 CASCADE (V22) | teams 1:N | T-1a |
| team_project_ownerships | 팀 프로젝트에서 멤버마다 담당 폴더 0~10개 PK `(team_project_id, user_id, position)`. 저장소 루트 기준 폴더 경로(앞뒤 공백·끝 `/` 정리, `..`·`\` 금지). 파일 경로가 같거나 `폴더/`로 시작하면 "내 담당", 아니면 "안 만든 부분". 팀을 떠나거나 회원 탈퇴하면 서비스가 지우고, 팀 프로젝트 삭제 시 CASCADE (V22) | team_projects·users N:M | T-1a |
| team_project_participants | 팀 프로젝트에 내 분석을 연결한 멤버 (opt-in) PK `(team_project_id, user_id)`. 연결한 멤버만 이 저장소의 최신 DONE 분석(비공개 포함)이 기준 분석이 되어 팀 이해도에 들어간다. 팀을 떠나거나 내보내지거나 탈퇴하면 서비스가 그 팀의 행을 지우고(다시 가입해도 꺼짐), 팀 프로젝트 삭제·회원 삭제 시 CASCADE (V31). `github_login`은 본인이 넣는 GitHub 아이디로 커밋 작성자와 짝짓는다 (V80) | team_projects·users N:M | WP-1, FR-1h |
| team_file_authors | 팀 프로젝트 핵심 파일(흐름 단계 파일, 최대 30개)의 만든 사람. GitHub 커밋 작성자로 채운 초안(`confirmed=0`, `fetched_at`)을 팀이 확인·수정해 저장하면 확정(`confirmed=1`). 초안은 `user_id` 없이 저장하고 읽을 때 지금 참여자의 GitHub 아이디와 짝짓는다(확정 행만 `user_id` 저장, 짝이 없으면 NULL). 커밋 작성자가 없던 파일은 `github_login`·`user_id`가 모두 NULL인 "받았음" 표시 행(`fetched_at`만)을 둔다. 팀 프로젝트 삭제·회원 삭제 시 CASCADE (V80) | team_projects 1:N, users 0..1:N | FR-1h |
| team_peer_questions | 팀원끼리 주고받는 코드 질문 (V49, WP-10 P13, LLM 없음). 보낸·받은 사람, 관련 팀 프로젝트·폴더(선택), 질문 500자, 답 2000자와 처음 답한 시각. 팀마다 답을 기다리는 내 질문은 10개(보낸 사람 행을 잠그고 셈). 팀 삭제는 CASCADE, 팀 프로젝트 삭제는 `project_id` NULL, 팀을 떠나거나 내보내지거나 탈퇴하면 서비스가 그 사람이 보내거나 받은 행을 지운다(회원은 soft delete라 FK CASCADE가 돌지 않음) | teams 1:N, users 1:N(보낸·받은), team_projects 1:N | WP-10 |
| team_challenges | 팀 기간 목표: 공유 분석 하나 + 기간(`start_date`~`end_date`, Asia/Seoul 날짜·양끝 포함·최대 30일) + 목표 정답률 `target_rate`(1~100), 만든 팀장 `created_by`. 달성은 저장하지 않고 조회 때 지금 멤버의 기간 안 최근 풀이로 계산한다. 분석마다 끝나지 않은 목표 1개·팀당 20개(서비스가 `teams` 행 잠금 후 셈). `(team_id, analysis_id)` → `team_analyses` 복합 FK CASCADE라 공유 해제·공유자 탈퇴·팀 삭제 때 함께 지워진다. soft delete된 분석의 목표는 조회·상한에서 거른다 (V10) | team_analyses 1:N | F-20c |
| file_digests | 파일 요약 캐시 (V69, AX-1 AC8·AC15). PK `(content_hash, prompt_version, model)`라 키 가린 원문이 같으면 분석·회원과 무관하게 재사용한다(재분석에서 바뀌지 않은 파일은 LLM 호출 0회). 종류 `kind`(CODE·TEST·MIGRATION·CONFIG), 역할·요약·태그·요약에 쓴 이름 `symbols`·근거 줄 `evidence`(코드에 실존하는 것만), 테스트 대상·스키마 변경 `extra`, 지어내기 검사를 못 넘으면 `grounded=0`("추정"). 분석 FK가 없다 | analysis_files 논리 N:1 | F-34 |
| analysis_full_runs | 전체 파일 해설 실행 작업 (V69, AX-1 AC3~AC6). 분석당 1행(PK `analysis_id`, CASCADE). 분석이 DONE이 된 뒤 별도로 돌고 `status`·지금 `phase`(DIGEST → MODULE → ROUTE → FLOWS → EXPAND → EMBED → EXPLAIN, FLOWS·EXPLAIN은 UX-8a)·단계별 `phases` JSON(done·total·failed)·사용 토큰·`attempts`(다시 채우기마다 +1)를 둔다. 멈춘 작업은 감시가 FAILED로 바꾼다 | analyses 1:0..1 | F-34 |
| analysis_modules | 모듈·층 요약 (V69, AX-1 AC13). 모듈은 코드가 폴더로 묶고 AI는 이름·한 줄만 쓴다. PK `(analysis_id, module_key)`, 층 묶음 요약은 `module_key = '#layer:<group>'` 행. 하위 파일 해시 `cache_key`로 요약을 재사용한다. `analysis_files.module_key`가 소속을 가리킨다 | analyses 1:N | F-34 |
| analysis_routes | 모든 API 요청 경로 (V69, AX-1 AC22). 코드가 정적으로 이은 엔드포인트별 단계(화면 호출 → 컨트롤러 → 서비스 → 매퍼)와 단계 문장·근거 줄을 `steps` JSON에 둔다. 기존 `analysis_flows`(사용자가 고른 6개)와 별개다 | analyses 1:N | F-34 |
| analysis_journey | 분석별 학습 길 투어 완료 PK `(user_id, analysis_id)`, `tour_done_at` (V73, UX-7 AC50). 회원·분석 FK CASCADE. 진행 계산(`GET /api/analyses/{id}/journey`)은 이 표와 읽은 파일·개념 읽기·퀴즈 풀이·면접 답을 모아 저장 없이 한다 | users·analyses N:M | UX-7 |
| analysis_journey_file | 분석 파일 읽음 표시 PK `(user_id, file_id)`, `analysis_id`, `read_at` (V73, UX-7 AC50·AC54). 해설 끝까지 보면 자동, 버튼으로 취소. 회원·분석·파일 FK CASCADE | users·analysis_files N:M | UX-7 |
| concept_tracks | 개념 카드 트랙 `track_key` PK, 이름·설명·`sort_order` (V74, UX-7 AC74). 정의 정본은 `data/seed/tracks.json`이고 `R__seed_tracks.sql`이 채운다(파일에 없는 트랙은 지움) | - | UX-7 |
| concept_track_items | 트랙 안 카드 순서 PK `(track_key, position)`, `concept_id` (V74). 같은 트랙의 선수 카드가 먼저 오게 `seed-build`가 검사한다. 트랙·카드 FK CASCADE, 공개(`PUBLISHED`) 카드만 화면에 나온다 | concept_tracks 1:N, concepts N:1 | UX-7 |
| analysis_flow_units | 흐름 단원 (V77, UX-8a AC1~AC5). 전체 실행 FLOWS 단계가 요청 경로 중 코드로 고른 3~5개를 분석마다 `no` 순서로 둔다: 메서드·경로·이름(`title`)·한 줄 설명·단계 `steps` JSON(ROUTE 결과를 복사한 파일·줄·문장 + `why`)·`grounded`·프롬프트 버전·모델. 분석 FK CASCADE, 분석 soft delete 때는 단계만 비운다. V78(FR-1d)부터 `source`(ROUTE·CUSTOM, 사용자가 지도에서 고른 파일 1~5개로 만든 선택 단원은 CUSTOM이고 번호 101부터, FLOWS를 다시 돌려도 남는다)·`status`(PENDING·DONE·FAILED, 선택 단원 생성 상태)·`created_by`(만든 회원, 하루 3개 한도, FK SET NULL) | analyses 1:N, users 0..1:N | UX-8·FR-1d |
| flow_unit_reads | 흐름 따라 읽음 PK `(user_id, flow_unit_id)`, `read_at` (V77, UX-8a AC12). 본인 기준이라 남의 공개 분석을 읽어도 주인 진행과 섞이지 않는다. 회원·흐름 FK CASCADE | users·analysis_flow_units N:M | UX-8 |
| user_career_goal | 취업 목표 PK `user_id`: 채용 직무 `job_role`(BACKEND·FRONTEND·FULLSTACK·DATA·UNDECIDED, `users.desired_job` NCS 직무로 매핑), 목표 회사(100자), 채용 공고 본문 `posting_text`(5,000자, 본인만 보며 로그·알림·공개 프로필에 나가지 않음) (V75, UX-7 AC81·AC82·AC92). 면접일은 `users.target_date`를 쓴다. 기존 회원은 V75가 `desired_job`에서 역매핑해 채운다(AC91). 탈퇴 시 서비스가 지우고 회원 FK CASCADE | users 1:0..1 | UX-7 |
| user_onboarding | 첫 안내 기록 PK `user_id`(users FK CASCADE): `welcome_done_at`(가입 직후 3질문을 마치거나 건너뛴 처음 시각, 있으면 다시 묻지 않는다), `has_project`(3질문 ② 내 프로젝트가 있나, 답 안 했으면 NULL), `coach_seen` JSON(본 말풍선 도움말 key 배열. 새로 본 key를 더해 가고 "도움말 다시 보기"는 빈 배열로 비운다), `updated_at` (V84, FR-1b AC18·AC19·AC21~AC23·AC26). 행이 없으면 아직 아무것도 안 한 회원이고, 탈퇴하면 지운다 |
| llm_usage_logs | LLM 호출 사용량(단계 `stage`: overview·file·flow·concept·quiz·recommend·interview(I-1a), AX-1부터 digest·module·route·concept_expand·file_self_explain, 공급자 `provider`(V13, 분석 상세의 간이 모드 판단), 모델, 입력·출력 토큰, 지연 시간, 성공 여부·오류). 분석이 지워져도 기록을 남기려고 `analysis_id`에는 FK를 걸지 않았고, 회원 FK는 `SET NULL`이다 | users 0..1:N | NF-07 |

## 마이그레이션 이력

| 버전 | 내용 | 기능 |
|---|---|---|
| V1 | 초기 스키마 (테이블 22개) | 전체 |
| V2 | 분석 soft delete(`deleted_at`), 복습 계획·리뷰 UNIQUE, 작성물 작성자 FK RESTRICT, 활동 `CHALLENGE_JOIN`·`CHALLENGE_COMPLETE` 분리 | F-11, F-17~19, F-25 |
| V3 | `analyses.error_code` | F-05a |
| V4 | `analysis_files.role` | F-06 |
| V5 | `analysis_flows` 상태·요약·실패 코드·`updated_at` | F-07 |
| V6 | `recommendation_reasons.signal_key` | F-16 |
| V7 | `concepts.source`에 `ADMIN` 추가 | F-13 |
| V8 | `teams`, `team_members` | F-20a |
| V9 | `team_analyses` | F-20b |
| V10 | `team_challenges` | F-20c |
| V11 | `analysis_flows.endpoint` collation `utf8mb4_0900_bin` (대소문자 구분) | F-07 (#26) |
| V12 | `analysis_files.selected`·`importance`, `analyses.indexed_files`·`dropped_files` (기존 행은 `selected = TRUE`) | F-26a |
| V13 | `llm_usage_logs.provider`, 인덱스 `idx_llm_usage_logs_analysis(analysis_id)` (V13 이전 행은 `provider` NULL) | F-27 |
| V14 | `analyses.quiz_status`·`quiz_regenerations` (기존 행: 퀴즈가 있으면 READY, 없고 DONE이면 FAILED, 나머지 NULL) | L-1a |
| V15 | `projects`, `project_versions`, `analyses.project_id`·`project_version_id`. 백필: 저장소 분석은 (회원, 주소)마다 프로젝트 하나, ZIP 분석은 분석마다 프로젝트 하나, 삭제하지 않은 분석마다 커밋 정보 없는 버전(요청 순 번호), 삭제한 분석은 프로젝트에만 붙음 | P-1a |
| V16 | `concepts.summary_beginner`·`summary_junior`·`summary_senior`(VARCHAR(300) NULL), `body_beginner`·`body_junior`·`body_senior`(TEXT NULL). 기존 카드는 모두 NULL | K-1 |
| V17 | `analysis_interviews`(UNIQUE `analysis_id`), `interview_questions`(UNIQUE `(interview_id, no)`) | I-1a |
| V18 | `notifications` (인덱스 `(recipient_id, created_at, id)`·`(recipient_id, read_at)`·`created_at`) | NT-1 |
| V19 | `review_plans.done_via` ENUM(`CHECK`·`QUIZ`) NULL (기존 DONE 행은 `CHECK`로 백필) | L-1c |
| V20 | `analysis_files.content_hash`(SHA-256 STORED 생성 열, 기존 행도 바로 채워짐)·`change_type`·`explanation_reused`, `analyses.base_analysis_id`·`base_version_id`(FK SET NULL)·`removed_files`·`removed_paths`, `analysis_concepts.new_in_version` (기존 행: 기준 없음 = NULL·FALSE) | P-1b |
| V21 | `analysis_files.why_this_way`·`common_misconception` TEXT NULL (기존 행은 NULL) | F-27b |
| V22 | `team_projects`(UNIQUE `(team_id, source_url)`), `team_project_ownerships`(PK `(team_project_id, user_id, position)`) | T-1a |
| V23 | `analysis_interviews.owned_paths` JSON NULL 추가 | T-1b |
| V24 | `interview_answers`(인덱스 `(question_id, id)`·`status`·`(user_id, created_at)`, 질문·회원 FK CASCADE), `review_plans.reason`에 `INTERVIEW` 추가 | I-1b |
| V25 | `ncs_units`(PK `code`, 인덱스 `sub_class`), `concept_ncs_units`(PK `(concept_id, ncs_code)`, 인덱스 `ncs_code`, 카드 FK CASCADE) | K-2a |
| V26 | `review_plans.reason`에 `NCS` 추가 | K-2b |
| V27 | `review_plans.todo_concept_id` 생성 열(STORED, TODO면 `concept_id`) + UNIQUE `uk_review_plans_one_todo (user_id, todo_concept_id)`. 이미 겹친 TODO는 가장 이른 날짜 하나만 남김 | #329 |
| V28 | `analysis_pitches`(UNIQUE `analysis_id`, 인덱스 `status`, 분석 FK CASCADE) | I-2 |
| V29 | `interview_answers.requested_at`(피드백 요청 시각, 기존 행은 `created_at`) + 인덱스 `(user_id, requested_at)` | F-28a |
| V30 | `analysis_files.explain_status`·`explain_requested_at`(요청 시 파일 설명) + 인덱스 `explain_requested_at` | F-28b |
| V31 | `team_members.share_level` ENUM(`DETAIL`·`SUMMARY`·`HIDDEN`, 기본·기존 행 `SUMMARY`), `team_project_participants`(PK `(team_project_id, user_id)`, 인덱스 `user_id`, 팀 프로젝트·회원 FK CASCADE, 기존 팀 프로젝트는 모두 꺼진 상태) | WP-1 |
| V32 | `analysis_share_links`(토큰 SHA-256 `token_hash` UK, 만료·취소 시각, 인덱스 `(analysis_id, created_at)`, 분석 FK CASCADE) | WP-1 |
| V33 | `analysis_level_runs`(UK `(analysis_id, level)`, 인덱스 `(requested_by, requested_at)`·`status`, 분석·회원 FK CASCADE), `analysis_level_explanations`(UK `(analysis_id, level, target_type, target_id)`, 분석 FK CASCADE) | WP-6 |
| V34 | `analysis_level_runs.attempt` INT(기본 0, 다시 요청마다 +1. 수준 전환 작업은 자기 attempt일 때만 행을 쓴다) | WP-6 |
| V35 | `explanation_notes`(UK `(analysis_id, level, target_type, target_id, field)`, 분석 FK CASCADE), `explanation_reports`(UK `(user_id, analysis_id, level, target_type, target_id, field)`, 인덱스 `created_at`, 회원·분석 FK CASCADE) | WP-6 |
| V36 | `analysis_flows`·`analysis_interviews`·`analysis_pitches`.`retry_count` INT(기본 0). FAILED 다시 시도마다 +1, 3회면 429 (A4·R24) | WP-2 |
| V37 | `file_blobs`(PK `hash` CHAR(64), `content` MEDIUMTEXT) 새로 만들고 기존 원문을 옮김(같은 해시는 한 행), `analysis_files.content_hash`를 생성 열에서 일반 열로 바꾸고 `content`를 지운 뒤 `file_blobs` FK(RESTRICT) | WP-2 |
| V38 | `signup_invites`(UK `code_hash`, 관리자 FK SET NULL)·`notification_mutes`(PK `(user_id, type)`, 회원 FK CASCADE) 새로 만듦, `users.signup_invite_id`(FK SET NULL)·`terms_version`·`terms_agreed_at`, `refresh_tokens.family_id`(기존 행 UUID, NOT NULL, 인덱스)·`rotated_at`, `teams.invite_code_expires_at`(기존 팀 적용 시각+7일, 기본값 `CURRENT_TIMESTAMP + 7일`) | WP-3 |
| V39 | `users.desired_job` VARCHAR(20) NULL (희망 직무 JobRole 코드 6종, 탈퇴 때 NULL. 직무 ↔ NCS 세분류·환승역 매핑은 테이블이 아니라 `ncs/job-roles.json`) | WP-8 |
| V40 | `concept_notes` 카드별 내 메모 PK `(user_id, concept_id)`, `content` VARCHAR(2000), 회원·카드 FK CASCADE | WP-13a |
| V42 | `comments`에 `parent_id`(FK comments CASCADE)·`reply_to_user_id`(FK users SET NULL)·`deleted_at`, `idx_comments_parent` | WP-13b |
| V43 | `community_reports` 글·댓글 신고, `UNIQUE(user_id, target_type, target_id)`, 회원·글 FK CASCADE | WP-13b |
| V44 | `review_plans.step` TINYINT(기본 0)·`grade` ENUM(`AGAIN`·`HARD`·`GOOD`·`EASY`) NULL·`source_plan_id`(자기 FK SET NULL), `quiz_answers.confident`, `quiz_questions.type` ENUM(`MCQ`·`OX`·`CODE_BLANK`)·`code`·`hidden_at`, `users.daily_goal`(기본 3)·`target_date`, `analysis_concepts.hidden_at`·`source` ENUM(`AI`·`MANUAL`), 새 테이블 `learning_days`(PK `(user_id, day)`)·`learning_reads`(PK `(user_id, concept_id, day)`)·`concept_prerequisites`(PK `(concept_id, prereq_id)`)·`user_questions`·`self_explanations`(모두 FK CASCADE). 간격 복습(1·3·7·14·30일)과 오늘 복습은 이번 PR, 나머지 열·테이블은 WP-7 나중 항목이 쓴다 | WP-7 |
| V45 | `analyses.status` 기본값 `QUEUED`(ENUM 맨 앞에 추가, 대기 순번), `analysis_files.explained_at` DATETIME NULL(설명 저장 시각, 진행 기록 순서), `recommendation_llm_calls`(회원 FK CASCADE, `succeeded`, `created_at`, 추천 이유 LLM 하루 한도·실패 유예) | WP-4 |
| V48 | `quiz_attempts.partial` BOOLEAN(기본 FALSE, 틀린 문항만 다시 푼 일부 풀이. 지난 풀이 요약·팀 이해도는 전체 풀이만 본다) | WP-7b |
| V49 | `team_analyses.content_open` BOOLEAN(기본 FALSE, 공유할 때 "내용도 공개"를 따로 켬), 새 테이블 `team_peer_questions`(질문 500자·답 2000자·`answered_at`, 팀·회원 FK CASCADE, 팀 프로젝트 FK SET NULL) | WP-10 |
| V50 | `analyses`·`projects`에 `source_ref`·`source_subdir`(ascii, 빈 값 기본), `analyses.stack_summary`·`unsupported_file_count`·`unsupported_extensions`(JSON), `projects` 유니크 키를 `(user_id, source_url, source_ref, source_subdir)`로 (ascii라 2,308바이트) | WP-4 |
| V51 | `analyses.completed_at` DATETIME NULL + 인덱스 (DONE이 될 때만 쓴다. 기존 DONE은 `updated_at`으로 채움, 예상 시간 AC21) | WP-4 |
| V52 | `analyses`·`projects`의 `source_ref`·`source_subdir` 정렬을 `ascii_bin`으로 (git처럼 브랜치·폴더 대소문자 구분, AC23. 유니크 키 `uk_projects_user_scope` 유지) | WP-4 |
| V53 | `cover_letter_checks`(인덱스 `(user_id, requested_at)`·`(analysis_id, user_id, created_at)`, 회원·분석 FK CASCADE), `llm_usage_logs.stage` VARCHAR(40) | WP-9 |
| V54 | `interview_answers`에 `follow_up_of`(자기 FK SET NULL)·`follow_up_question`·`elapsed_seconds`, `analysis_pitches`에 `edited_short_script`·`edited_long_script`·`edited_at` | WP-9 |
| V55 | `cover_letter_usages`(UK `check_id`·인덱스 `(user_id, requested_at)`, 회원 FK CASCADE·검증 FK SET NULL), 기존 검증으로 채움 (Codex 리뷰 P1) | WP-9 |
| V56 | `self_explanations`(V44)에 `level`(요청 때 회원 수준)·`error_code`·`deleted_at`, `text` NULL 허용(지우면 글·결과를 비우고 행은 하루 한도용으로 남김), 인덱스 `(concept_id, user_id, requested_at)`·`status` | WP-7b AC32·AC33 |
| V57 | `analysis_flows.scenario`(NORMAL 기본)·유일 키 `(analysis_id, endpoint, scenario)`, `analyses.focus`·`concept_status`·`concept_reruns`, `file_blobs.line_count` STORED 생성 열(#433) | WP-5 AC23·AC32·AC34·AC35 |
| V58 | `code_questions`(인덱스 `(analysis_id, user_id, created_at)`·`(user_id, created_at)`, 분석·회원 FK CASCADE)·`code_question_usages`(UK `question_id`, 질문 FK SET NULL)·`code_chunk_embeddings`(PK `(chunk_hash, model)`) | WP-11 K2 |
| V59 | `code_questions.thread_id`(NULL 허용, 인덱스 `(thread_id, created_at)`), 기존 행은 `thread_id = id` | WP-15 |
| V60 | 지운 분석(`deleted_at`)에 남은 수준별 설명·설명 메모 행 정리 (DELETE만, 스키마 변경 없음. 작업 행·신고는 남김) | F-05a (#457) |
| V61 | `flow_requests`(인덱스 `(user_id, created_at)`, 회원 FK CASCADE, `flow_id`·`analysis_id` FK 없음) | WP-5 (#458) |
| V62 | `flow_requests.flow_id` 유일 키 `uk_flow_requests_flow` (#458 리뷰) | WP-5 (#458) |
| V63 | `interview_questions.generation`·`archived_at`, 유일 키 `(interview_id, generation, no)`, `interview_answers.follow_up_key_points` (질문 묶음 보관·꼬리 답 포인트) | I-1a·I-1b (#460) |
| V64 | `review_plans.review_counted` BOOLEAN(기본 TRUE): 평가 완료가 `learning_days.review_count`에 들어갔는지. 퀴즈 제출로 끝낸 복습은 FALSE라 되돌려도 복습 수를 빼지 않는다 (`done_via = QUIZ`는 복습 화면 평가에도 붙어 이 판단에 못 쓴다) | WP-7 (#464) |
| V65 | `analysis_files.error_advice` (전역 예외 처리기 후보, 이미 있는 행은 예전 조건 `ControllerAdvice` 원문 포함으로 한 번 채움) | WP-5 (#470) |
| V66 | `analysis_flows`·`analysis_interviews`·`analysis_pitches`·`interview_answers`.`attempt`, `analysis_files.explain_attempt` INT(기본 0): 다시 시도·다시 만들기·다시 요청마다 +1, 작업은 시작 때 읽은 번호일 때만 결과·실패를 저장 (감시 FAILED 뒤 다시 시도한 새 시도를 옛 스레드가 덮지 않게) | WP-2 (#386) |
| V67 | `analysis_flows`·`analysis_interviews`·`interview_answers`·`analysis_pitches`·`cover_letter_checks`·`self_explanations`·`analysis_level_runs`.`started_at`, `analysis_files.explain_started_at`, `analyses.concept_started_at`·`quiz_started_at` (NULL 가능): 실행기에서 시작한 시각. 멈춘 작업 감시가 대기열 시간을 빼고 이 시각부터 잰다 | UC-1 |
| V68 | `quiz_questions.evidence` JSON(생성 때 원문에서 확인한 근거 `{path, quote}`)·`invalidated_at`(신고 인정 무효, `hidden_at`도 찍힘), 새 테이블 `quiz_question_reports`(UK `(user_id, question_id)`, 인덱스 `(question_id, status)`·`(status, updated_at)`, 회원·문항 FK CASCADE) | UC-2 |
| V69 | AX-1: `analyses.full_analysis`(기본 0), 새 테이블 `file_digests`·`analysis_full_runs`·`analysis_modules`·`analysis_routes`, `analysis_files.digest_hash`·`digest_prompt_version`·`digest_model`·`module_key`, `analysis_concepts.origin`·`quiz_questions.origin`(PIPELINE·EXPANDED), `self_explanations.concept_id` NULL 허용 + `analysis_id`·`analysis_file_id`(FK CASCADE)·`cited_lines`·인덱스 `(analysis_file_id, user_id, requested_at)` | F-34 (AX-1) |
| V70 | AX-1 PR 리뷰: `self_explanations`의 `analysis_id`·`analysis_file_id` FK를 CASCADE → SET NULL. 분석을 지우면 파일 단위 설명은 글·결과만 지우고(soft delete) 행은 하루 한도(AC39 "지운 것 포함")를 세려고 남긴다 | F-34 (AX-1) |
| V71 | AU-1(배포 점검 12-18, 테이블 수 그대로 66개): `analyses.quiz_regen_refunds`(실패해 돌려준 퀴즈 재생성 횟수, 기본 0)·`excluded_files` JSON(인덱스 상한으로 뺀 경로 `{total, paths[≤200]}`), `interview_questions.follow_ups` JSON(꼬리 질문 0~3개 `{question, intent, keyPoints}`)·`type`(DESIGN·TROUBLESHOOT·FUNDAMENTAL·IMPROVEMENT, NULL이면 category로), `interview_answers.follow_up_no`(꼬리 질문 번호 1~3, NULL이면 대표 질문). 그림은 V70판 그대로(열만 추가), 전체 열은 `Schema.sql`(V71) | AU-1 |
| V72 | `concepts.diagram`(Mermaid 부분 문법 그림)·`practice_note`(실무에서는)·`interview_note`(면접에서 이렇게 물어요) TEXT NULL | UX-7 |
| V73 | 새 테이블 `analysis_journey`·`analysis_journey_file` (학습 길 투어 완료·파일 읽음) | UX-7 |
| V74 | 새 테이블 `concept_tracks`·`concept_track_items` (개념 카드 트랙) | UX-7 |
| V75 | 새 테이블 `user_career_goal` (채용 직무·목표 회사·공고 본문), 기존 `users.desired_job`을 직무로 역매핑해 채움 | UX-7 |
| V76 | #559(배포 점검 12-20): `analyses.quiz_fail_reason`(퀴즈 생성이 문항 없이 끝난 이유 LLM_UNAVAILABLE·NO_VALID_QUESTIONS·ALL_REJECTED, 다시 만들기를 시작하면 NULL, 중단·감시 실패는 NULL). | F-14 (#559) |
| V77 | 새 테이블 `analysis_flow_units`(흐름 단원)·`flow_unit_reads`(따라 읽음), `quiz_questions.type`에 `PREDICT_NEXT` + `flow_unit_id`(CASCADE)·`step_order`, `interview_questions.flow_unit_id`(CASCADE)·`step_orders` JSON, `analysis_files.explain_source`(EXPLAIN 해설이면 FULL_RUN), `self_explanations.flow_unit_id`(SET NULL, V70과 같은 이유)·`passed`·인덱스 `(flow_unit_id, user_id, requested_at)`. 그림·`Schema.sql`은 제출 전 다시 만든다 | UX-8a |
| V78 | `analysis_flow_units`에 `source`(기본 ROUTE)·`status`(기본 DONE)·`created_by`(users FK SET NULL)와 인덱스 `(created_by, created_at)` (선택 단원). 그림·`Schema.sql`은 제출 전 다시 만든다 | FR-1d |
| V79 | 데이터만: 근거 있는 보이는 문항이 있는 퀴즈에서 근거 없는 AI 문항(분석 퀴즈 `evidence` NULL, 흐름 확인 `step_order` NULL, `PREDICT_NEXT` 제외)의 `quiz_questions.hidden_at`을 채운다 (AC44, 새 문항은 저장 때 같은 규칙). 스키마 변경 없음 | FR-1d |
| V84 | 새 테이블 `user_onboarding` (가입 직후 3질문·말풍선 도움말 기록). 그림·`Schema.sql`은 제출 전 다시 만든다 | FR-1b |
| V87 | `team_project_participants.github_login`, 새 테이블 `team_file_authors`(팀 프로젝트 핵심 파일의 만든 사람, GitHub 초안·팀 확정). "자세히 공유"는 새 칼럼 없이 `team_members.share_level = 'DETAIL'` | FR-1h |
| V88 | `interview_answers`에 `source`(TEXT·VOICE, 기본 TEXT)·`claims`·`rubric`·`delivery` JSON. 음성 원본 열은 없다(받아쓴 글만 `answer`에 남는다). 레인 배정 V82였으나 V84·V87이 먼저 머지돼 번호만 바꿈 | FR-1e |
| V89 | `code_questions.room`(물은 방)·`context` JSON(보던 파일·줄·흐름 단계·문항·개념), 둘 다 NULL 가능 | FR-1c |
| V90 | 새 테이블 `news_items`(개발 뉴스), `interview_questions.cover_letter_id`(`cover_letter_checks` FK CASCADE)·`cover_letter_sentence_no`, `cover_letter_checks.question_status`·`question_requested_at` (자소서 → 면접 질문) | FR-1f |
| V91 | `analysis_modules.module_key`·`analysis_files.module_key`를 `utf8mb4_0900_bin`으로: 폴더 이름의 대소문자만 다른 모듈을 둘 다 저장한다 (V11·V52와 같은 까닭) | F-34 (강사 리뷰 5) |
| V92 | 새 테이블 `interview_feedback_usages`(UK `answer_id`, 답 FK SET NULL, 회원 FK CASCADE): 분석을 지워도 면접 피드백 하루 한도가 되살아나지 않게 한다. 이미 있는 FAILED 아닌 답을 옮겨 채움 | F-28a (강사 리뷰 13) |
| V93 | 인덱스 `analyses(is_public, status, deleted_at, created_at)`·`posts(created_at)`: 공개 분석·게시판 전체 목록의 정렬을 받친다 | WP-1·F-18 (강사 리뷰 20) |
| V94 | `cover_letter_checks`·`self_explanations`·`analysis_interviews`의 상태 열을 VARCHAR(16) + 이름 있는 CHECK로 (다른 작업 상태 열과 같게) | 공통 (강사 리뷰 25) |
| R | `R__seed_concepts.sql` 시드 카드 (반복 적용, 내용만 덮어씀, DS-05) | F-09 |
| R | `R__seed_ncs_units.sql` NCS 능력단위 upsert(관리자 동기화가 더 최근이면 유지)와 시드 카드 연결 다시 만들기 (이름순으로 `R__seed_concepts.sql` 뒤, DS-10) | K-2a |
| R | `R__seed_tracks.sql` 개념 카드 트랙 다시 만들기 (`data/seed/tracks.json`에서 생성, 이름순으로 카드·선수 시드 뒤) | UX-7 |

## 정규화 메모

- 조회·집계 대상(파일, 개념 연결, 퀴즈 문항, 리뷰, 찜, 복습)은 테이블로 정규화하고, 화면에 통째로 보여 주는 분석 개요와 실행 흐름 단계는 JSON 컬럼으로 저장했다 (기획서 결정 로그 "결과 저장: 테이블과 JSON 혼합").
- `concepts.wish_count`, `concepts.avg_rating`은 목록 정렬 성능을 위한 의도적인 비정규화(반정규화) 컬럼이며, 찜·리뷰 변경 시 같은 트랜잭션에서 카드 행을 잠그고 원천 행으로 다시 계산한다 (증감이 아니라 재계산이라 어긋나지 않는다).
- 개인 챌린지 달성도는 `challenge_participants.progress`·`completed_at`에 **저장**한다. 원천은 review_plans·quiz_attempts·analyses이며 활동이 생길 때 다시 센다. 피드에 실제 달성 시각을 남기고, 달성 뒤에는 값을 고정하기 위해서다. 반대로 팀 기간 목표(`team_challenges`)는 멤버 구성이 바뀌면 결과도 바뀌어야 해서 저장하지 않고 조회 때 계산한다.
- 회원 탈퇴는 soft(`users.status`)라 `users` 행이 지워지지 않는다. 그래서 회원 FK의 CASCADE는 실제로 동작하지 않고, 탈퇴 때 지울 것(토큰·팔로우·팀 멤버십·팀 공유)은 서비스가 직접 지운다. 작성물 FK(posts·comments·concept_reviews)는 RESTRICT(V2)로 두어 혹시 회원 행을 지우려 해도 글이 함께 사라지지 않게 막았다.
- `activities.target_id`와 `llm_usage_logs.analysis_id`는 대상이 지워진 뒤에도 기록을 남기려고 일부러 FK를 걸지 않았다.
