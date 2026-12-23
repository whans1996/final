-- 왜이코드 DB 스키마 (MySQL 8.4)
-- 자동 생성 파일이다. 손으로 고치지 않는다. 다시 만들기: node scripts/export-schema.mjs (Docker 필요, 주간 /progress와 제출 전)
-- 정본: backend/src/main/resources/db/migration/V*.sql (Flyway). 반영한 마지막 버전: V94
-- 시드 데이터(R__seed_concepts.sql)는 넣지 않는다. 데이터 셋은 docs/산출물/09-데이터셋.md

CREATE DATABASE IF NOT EXISTS vibenote DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE vibenote;

SET FOREIGN_KEY_CHECKS=0;

CREATE TABLE `activities` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `type` enum('ANALYSIS','REVIEW','WISH','POST','CHALLENGE_JOIN','CHALLENGE_COMPLETE') NOT NULL,
  `target_id` bigint NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_activities_user_created` (`user_id`,`created_at`),
  CONSTRAINT `fk_activities_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analyses` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `project_id` bigint NOT NULL,
  `project_version_id` bigint DEFAULT NULL COMMENT '저장소 분석은 FETCHING에서 정한다. 그 전·수집 실패면 NULL',
  `source_type` enum('URL','ZIP') NOT NULL,
  `source_url` varchar(500) DEFAULT NULL,
  `project_name` varchar(200) DEFAULT NULL,
  `title` varchar(100) DEFAULT NULL,
  `memo` varchar(1000) DEFAULT NULL,
  `level` enum('BEGINNER','JUNIOR','SENIOR') NOT NULL,
  `status` enum('QUEUED','FETCHING','FILTERING','SELECTING','EXPLAINING','EXTRACTING','QUIZ','DONE','FAILED') NOT NULL DEFAULT 'QUEUED' COMMENT 'WP-4 N4 QUEUED = 실행기 대기',
  `progress` tinyint unsigned NOT NULL DEFAULT '0',
  `error_code` varchar(30) DEFAULT NULL,
  `is_public` tinyint(1) NOT NULL DEFAULT '0',
  `overview` json DEFAULT NULL COMMENT '개요·레이어 구조·API 목록',
  `error_message` varchar(500) DEFAULT NULL,
  `deleted_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `indexed_files` int DEFAULT NULL COMMENT '인덱스에 담은 파일 수 (F-26a)',
  `dropped_files` int DEFAULT NULL COMMENT '상한으로 버린 파일 수 (F-26a)',
  `quiz_status` varchar(16) DEFAULT NULL COMMENT 'GENERATING·READY·FAILED, QUIZ 단계 전 NULL (L-1a)',
  `quiz_fail_reason` varchar(30) DEFAULT NULL,
  `quiz_regenerations` int NOT NULL DEFAULT '0' COMMENT '퀴즈 재생성 요청 수 (L-1a)',
  `base_analysis_id` bigint DEFAULT NULL COMMENT '비교·복사에 쓴 이전 분석 (P-1b)',
  `base_version_id` bigint DEFAULT NULL COMMENT '기준 분석의 버전',
  `removed_files` int DEFAULT NULL COMMENT '기준에만 있던 파일 수',
  `removed_paths` json DEFAULT NULL COMMENT '그 경로 오름차순 최대 200개 (문자열 배열)',
  `source_ref` varchar(100) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT '' COMMENT 'WP-4 D2 브랜치. 빈 값 = 기본 브랜치',
  `source_subdir` varchar(200) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT '' COMMENT 'WP-4 D2 하위 폴더. 빈 값 = 전체',
  `stack_summary` varchar(200) DEFAULT NULL COMMENT 'WP-4 D3 감지한 스택 (프롬프트 첫 줄)',
  `unsupported_file_count` int NOT NULL DEFAULT '0' COMMENT 'WP-4 C4 지원하지 않는 파일 수',
  `unsupported_extensions` varchar(300) DEFAULT NULL COMMENT 'WP-4 C4 개수 순 최대 5개, JSON [{"ext","count"}]',
  `completed_at` datetime DEFAULT NULL COMMENT 'WP-4 C7 DONE이 된 시각',
  `focus` varchar(200) DEFAULT NULL COMMENT '사용자가 적은 중점 (WP-5 I2)',
  `concept_status` varchar(20) DEFAULT NULL COMMENT 'READY | EMPTY | FAILED | RUNNING. F-26a 이전 분석은 NULL',
  `concept_reruns` tinyint NOT NULL DEFAULT '0' COMMENT '개념 다시 뽑기 횟수 (analysis.concept.max-reruns)',
  `concept_started_at` datetime DEFAULT NULL COMMENT '개념 다시 뽑기를 실행기에서 시작한 시각 (UC-1 S5)',
  `quiz_started_at` datetime DEFAULT NULL COMMENT '퀴즈 재생성을 실행기에서 시작한 시각 (UC-1 S5)',
  `full_analysis` tinyint(1) NOT NULL DEFAULT '0' COMMENT '모든 파일 해설 켬 (AX-1 AC1)',
  `quiz_regen_refunds` int NOT NULL DEFAULT '0' COMMENT '실패해 돌려준 퀴즈 재생성 횟수 (AU-1 AC5)',
  `excluded_files` json DEFAULT NULL COMMENT '인덱스 상한으로 뺀 경로 {total, paths[≤200]} (AU-1 AC16)',
  PRIMARY KEY (`id`),
  KEY `idx_analyses_user_created` (`user_id`,`created_at`),
  KEY `idx_analyses_project_created` (`project_id`,`created_at`),
  KEY `fk_analyses_project_version` (`project_version_id`),
  KEY `fk_analyses_base_analysis` (`base_analysis_id`),
  KEY `fk_analyses_base_version` (`base_version_id`),
  KEY `idx_analyses_completed` (`completed_at`),
  KEY `idx_analyses_public_created` (`is_public`,`status`,`deleted_at`,`created_at`),
  CONSTRAINT `fk_analyses_base_analysis` FOREIGN KEY (`base_analysis_id`) REFERENCES `analyses` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_analyses_base_version` FOREIGN KEY (`base_version_id`) REFERENCES `project_versions` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_analyses_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analyses_project_version` FOREIGN KEY (`project_version_id`) REFERENCES `project_versions` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analyses_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_concepts` (
  `analysis_id` bigint NOT NULL,
  `concept_id` bigint NOT NULL,
  `file_id` bigint DEFAULT NULL,
  `line_hint` varchar(50) DEFAULT NULL COMMENT '예: L12-L30',
  `context_note` varchar(500) DEFAULT NULL,
  `new_in_version` tinyint(1) DEFAULT NULL COMMENT '기준 분석에 없던 개념. 기준이 없으면 NULL (P-1b)',
  `hidden_at` datetime DEFAULT NULL COMMENT '분석 주인이 숨긴 시각 (WP-7 I4)',
  `source` enum('AI','MANUAL') NOT NULL DEFAULT 'AI' COMMENT '연결 출처 (WP-7 I4)',
  `origin` varchar(10) NOT NULL DEFAULT 'PIPELINE' COMMENT 'PIPELINE|EXPANDED (AX-1)',
  PRIMARY KEY (`analysis_id`,`concept_id`),
  KEY `idx_analysis_concepts_concept` (`concept_id`),
  KEY `fk_analysis_concepts_file` (`file_id`),
  CONSTRAINT `fk_analysis_concepts_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analysis_concepts_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analysis_concepts_file` FOREIGN KEY (`file_id`) REFERENCES `analysis_files` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_files` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `path` varchar(500) NOT NULL,
  `layer` varchar(30) NOT NULL COMMENT 'controller|service|mapper|vue 등',
  `selected` tinyint(1) NOT NULL DEFAULT '1' COMMENT '설명 대상으로 선별됨 (F-26a)',
  `importance` int DEFAULT NULL COMMENT '선별 점수. test·migration·doc은 NULL',
  `error_advice` tinyint(1) NOT NULL DEFAULT '0' COMMENT '전역 예외 처리기 후보 (#470, 저장할 때 계산)',
  `role` varchar(200) DEFAULT NULL,
  `content_hash` char(64) NOT NULL COMMENT '원문 file_blobs.hash (P-1b 비교, N8)',
  `summary` text,
  `why_this_way` text COMMENT '왜 이렇게 썼나 (F-27b, LLM)',
  `common_misconception` text COMMENT '흔한 오해 (F-27b, LLM, 퀴즈 오답 보기 소재)',
  `change_type` varchar(10) DEFAULT NULL COMMENT 'ADDED·MODIFIED·UNCHANGED. 기준 분석이 없으면 NULL',
  `explanation_reused` tinyint(1) NOT NULL DEFAULT '0' COMMENT '기준 분석의 설명을 복사함',
  `explain_status` varchar(10) DEFAULT NULL COMMENT '요청 시 설명 상태 PENDING·DONE·FAILED. 파이프라인 설명은 NULL (F-28b)',
  `explain_requested_at` datetime DEFAULT NULL COMMENT '요청 시 설명을 마지막으로 요청한 시각 (하루 한도 세기)',
  `explained_at` datetime DEFAULT NULL COMMENT 'WP-4 B5 설명 저장 시각 (진행 기록 순서). 재사용 복사도 기록',
  `explain_attempt` int NOT NULL DEFAULT '0',
  `explain_started_at` datetime DEFAULT NULL COMMENT '파일 설명을 실행기에서 시작한 시각 (UC-1)',
  `digest_hash` char(64) DEFAULT NULL COMMENT '쓰는 file_digests 키 (AX-1): content_hash',
  `digest_prompt_version` varchar(20) DEFAULT NULL COMMENT '쓰는 file_digests 키: prompt_version',
  `digest_model` varchar(60) DEFAULT NULL COMMENT '쓰는 file_digests 키: model',
  `module_key` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin DEFAULT NULL COMMENT 'analysis_modules.module_key (AX-1)',
  `explain_source` varchar(10) DEFAULT NULL COMMENT 'FULL_RUN: 전체 실행 EXPLAIN 해설 (UX-8a AC19). 그 밖에는 NULL',
  PRIMARY KEY (`id`),
  KEY `idx_analysis_files_analysis` (`analysis_id`),
  KEY `idx_analysis_files_selected` (`analysis_id`,`selected`),
  KEY `idx_analysis_files_explain_requested` (`explain_requested_at`),
  KEY `fk_analysis_files_blob` (`content_hash`),
  CONSTRAINT `fk_analysis_files_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analysis_files_blob` FOREIGN KEY (`content_hash`) REFERENCES `file_blobs` (`hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_flow_units` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `no` int NOT NULL COMMENT '흐름 순서 (1부터, 인증 경로 먼저 → 점수순, AC2)',
  `method` varchar(10) NOT NULL,
  `path` varchar(500) NOT NULL,
  `title` varchar(60) NOT NULL COMMENT '흐름 이름 (실패면 METHOD path, AC5)',
  `one_line` varchar(200) DEFAULT NULL,
  `steps` json NOT NULL COMMENT '[{order, layer, fileId, path, symbol, startLine, endLine, sentence, why, grounded}]',
  `grounded` tinyint(1) NOT NULL,
  `prompt_version` varchar(20) DEFAULT NULL,
  `model` varchar(60) DEFAULT NULL,
  `created_at` datetime NOT NULL,
  `source` varchar(8) NOT NULL DEFAULT 'ROUTE' COMMENT 'ROUTE: 코드가 고른 요청 경로 흐름, CUSTOM: 사용자가 고른 코드 (FR-1d AC46)',
  `status` varchar(10) NOT NULL DEFAULT 'DONE' COMMENT 'PENDING|DONE|FAILED (선택 단원 생성 상태, FR-1d AC46)',
  `created_by` bigint DEFAULT NULL COMMENT '선택 단원을 만든 회원 (하루 한도 AC47). ROUTE는 NULL',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_analysis_flow_units_no` (`analysis_id`,`no`),
  KEY `idx_analysis_flow_units_creator` (`created_by`,`created_at`),
  CONSTRAINT `fk_analysis_flow_units_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analysis_flow_units_creator` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_flows` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `endpoint` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL COMMENT '예: POST /api/orders',
  `scenario` varchar(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL | FAILURE',
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `summary` text,
  `steps` json DEFAULT NULL,
  `error_code` varchar(30) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL,
  `retry_count` int NOT NULL DEFAULT '0',
  `attempt` int NOT NULL DEFAULT '0',
  `started_at` datetime DEFAULT NULL COMMENT '실행기에서 시작한 시각 (UC-1)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_analysis_flows_endpoint_scenario` (`analysis_id`,`endpoint`,`scenario`),
  CONSTRAINT `fk_analysis_flows_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_full_runs` (
  `analysis_id` bigint NOT NULL,
  `status` varchar(12) NOT NULL COMMENT 'PENDING|RUNNING|DONE|PARTIAL|FAILED',
  `phase` varchar(10) DEFAULT NULL COMMENT '지금 단계 DIGEST|MODULE|ROUTE|EXPAND|EMBED',
  `phases` json DEFAULT NULL COMMENT '단계별 status·done·total·failed',
  `tokens_used` bigint NOT NULL DEFAULT '0',
  `error_code` varchar(40) DEFAULT NULL,
  `attempts` int NOT NULL DEFAULT '0' COMMENT '실행 번호. 다시 채우기 때 1 늘고 작업은 시작 때 읽은 번호로만 저장한다',
  `started_at` datetime DEFAULT NULL,
  `updated_at` datetime NOT NULL,
  PRIMARY KEY (`analysis_id`),
  KEY `idx_analysis_full_runs_status` (`status`,`updated_at`),
  CONSTRAINT `fk_analysis_full_runs_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_interviews` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `status` varchar(16) NOT NULL COMMENT 'NONE·PENDING·DONE·FAILED. NONE은 흐름·자소서 질문만 붙은 행 (행이 없는 것도 NONE으로 본다)',
  `error_code` varchar(30) DEFAULT NULL,
  `regenerations` int NOT NULL DEFAULT '0' COMMENT 'DONE 다시 만들기 사용 수',
  `generated_at` datetime DEFAULT NULL COMMENT '마지막으로 DONE이 된 시각',
  `owned_paths` json DEFAULT NULL COMMENT '질문을 만들 때 쓴 담당 폴더 배열 (T-1b). 담당 없이 만들었으면 NULL',
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  `retry_count` int NOT NULL DEFAULT '0',
  `attempt` int NOT NULL DEFAULT '0',
  `started_at` datetime DEFAULT NULL COMMENT '실행기에서 시작한 시각 (UC-1)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_analysis_interviews_analysis` (`analysis_id`),
  KEY `idx_analysis_interviews_status` (`status`),
  CONSTRAINT `fk_analysis_interviews_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `ck_analysis_interviews_status` CHECK ((`status` in (_utf8mb4'NONE',_utf8mb4'PENDING',_utf8mb4'DONE',_utf8mb4'FAILED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_journey` (
  `user_id` bigint NOT NULL,
  `analysis_id` bigint NOT NULL,
  `tour_done_at` datetime DEFAULT NULL COMMENT '코드 지도 따라 읽기를 끝낸 시각',
  PRIMARY KEY (`user_id`,`analysis_id`),
  KEY `idx_analysis_journey_analysis` (`analysis_id`),
  CONSTRAINT `fk_analysis_journey_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analysis_journey_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_journey_file` (
  `user_id` bigint NOT NULL,
  `analysis_id` bigint NOT NULL,
  `file_id` bigint NOT NULL,
  `read_at` datetime NOT NULL,
  PRIMARY KEY (`user_id`,`file_id`),
  KEY `idx_analysis_journey_file_analysis` (`user_id`,`analysis_id`),
  KEY `fk_analysis_journey_file_analysis` (`analysis_id`),
  KEY `fk_analysis_journey_file_file` (`file_id`),
  CONSTRAINT `fk_analysis_journey_file_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analysis_journey_file_file` FOREIGN KEY (`file_id`) REFERENCES `analysis_files` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analysis_journey_file_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_level_explanations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `level` enum('BEGINNER','JUNIOR','SENIOR') NOT NULL,
  `target_type` varchar(10) NOT NULL COMMENT 'OVERVIEW·FILE·FLOW',
  `target_id` bigint NOT NULL COMMENT 'OVERVIEW면 분석 id, FILE이면 analysis_files.id, FLOW면 analysis_flows.id',
  `content` json NOT NULL COMMENT 'OVERVIEW {summary, layers, readingOrder} · FILE {role, summary, whyThisWay, commonMisconception} · FLOW {summary, steps[{title, description}]}',
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_analysis_level_explanations` (`analysis_id`,`level`,`target_type`,`target_id`),
  CONSTRAINT `fk_analysis_level_explanations_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_level_runs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `level` enum('BEGINNER','JUNIOR','SENIOR') NOT NULL,
  `status` varchar(16) NOT NULL COMMENT 'PENDING·RUNNING·DONE·FAILED·CANCELED',
  `attempt` int NOT NULL DEFAULT '0' COMMENT '다시 요청(AC9)마다 +1. 작업은 시작 때 읽은 값과 같을 때만 쓴다',
  `focus_file_id` bigint DEFAULT NULL COMMENT '먼저 만들 파일 (지금 보는 파일)',
  `total_units` int NOT NULL DEFAULT '0',
  `done_units` int NOT NULL DEFAULT '0' COMMENT '이 수준에서 만든 단위 수 (다시 요청하면 이미 만든 수부터)',
  `made_units` int NOT NULL DEFAULT '0' COMMENT '이번 요청에서 만든 단위 수. 0이면 한도에서 빠진다 (AC7·AC8·AC12)',
  `failed_units` int NOT NULL DEFAULT '0',
  `error_code` varchar(30) DEFAULT NULL,
  `requested_by` bigint NOT NULL,
  `requested_at` datetime NOT NULL COMMENT '하루 분석 한도 세기 (AC12). 다시 요청하면 새로 쓴다',
  `finished_at` datetime DEFAULT NULL,
  `started_at` datetime DEFAULT NULL COMMENT 'RUNNING으로 바뀐 시각 (UC-1)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_analysis_level_runs` (`analysis_id`,`level`),
  KEY `idx_analysis_level_runs_user_requested` (`requested_by`,`requested_at`),
  KEY `idx_analysis_level_runs_status` (`status`),
  CONSTRAINT `fk_analysis_level_runs_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_analysis_level_runs_user` FOREIGN KEY (`requested_by`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_modules` (
  `analysis_id` bigint NOT NULL,
  `module_key` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
  `layer_group` varchar(10) NOT NULL COMMENT 'SCREEN|API|SERVICE|DATA|CONFIG|TEST|OTHER',
  `name` varchar(60) DEFAULT NULL,
  `summary` varchar(500) DEFAULT NULL,
  `file_count` int NOT NULL DEFAULT '0',
  `grounded` tinyint(1) NOT NULL DEFAULT '1',
  `cache_key` char(64) DEFAULT NULL COMMENT '하위 (path, content_hash) 정렬 해시 (AC15)',
  `prompt_version` varchar(20) DEFAULT NULL,
  `model` varchar(60) DEFAULT NULL,
  PRIMARY KEY (`analysis_id`,`module_key`),
  KEY `idx_analysis_modules_cache` (`cache_key`,`prompt_version`,`model`),
  CONSTRAINT `fk_analysis_modules_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_pitches` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `status` varchar(16) NOT NULL COMMENT 'PENDING·DONE·FAILED (I-2). 행이 없으면 NONE',
  `error_code` varchar(30) DEFAULT NULL,
  `regenerations` int NOT NULL DEFAULT '0' COMMENT 'DONE 다시 만들기 사용 수',
  `content` json DEFAULT NULL COMMENT '{shortScript, longScript, techChoices[{name, role, alternatives[], tradeoff, evidence[{fileId, path, startLine, endLine}], conceptIds[]}]} (DONE만)',
  `generated_at` datetime DEFAULT NULL COMMENT '마지막으로 DONE이 된 시각',
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  `retry_count` int NOT NULL DEFAULT '0',
  `edited_short_script` varchar(600) DEFAULT NULL COMMENT 'I7 내가 고친 30초 소개',
  `edited_long_script` varchar(3000) DEFAULT NULL COMMENT 'I7 내가 고친 2분 소개',
  `edited_at` datetime(6) DEFAULT NULL,
  `attempt` int NOT NULL DEFAULT '0',
  `started_at` datetime DEFAULT NULL COMMENT '실행기에서 시작한 시각 (UC-1)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_analysis_pitches_analysis` (`analysis_id`),
  KEY `idx_analysis_pitches_status` (`status`),
  CONSTRAINT `fk_analysis_pitches_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_routes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `method` varchar(10) NOT NULL,
  `path` varchar(500) NOT NULL,
  `steps` json NOT NULL,
  `grounded` tinyint(1) NOT NULL DEFAULT '1',
  `cache_key` char(64) DEFAULT NULL,
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_analysis_routes_analysis` (`analysis_id`),
  KEY `idx_analysis_routes_cache` (`cache_key`),
  CONSTRAINT `fk_analysis_routes_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `analysis_share_links` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `token_hash` char(64) NOT NULL COMMENT 'SHA-256 hex. 원문은 저장하지 않는다',
  `expires_at` datetime NOT NULL,
  `revoked_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_analysis_share_links_token` (`token_hash`),
  KEY `idx_analysis_share_links_analysis` (`analysis_id`,`created_at`),
  CONSTRAINT `fk_share_links_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='WP-1 P11 비밀 링크';

CREATE TABLE `challenge_participants` (
  `challenge_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `progress` int NOT NULL DEFAULT '0',
  `completed_at` datetime DEFAULT NULL,
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`challenge_id`,`user_id`),
  KEY `idx_challenge_participants_user` (`user_id`),
  CONSTRAINT `fk_challenge_participants_challenge` FOREIGN KEY (`challenge_id`) REFERENCES `challenges` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_challenge_participants_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `challenges` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(100) NOT NULL,
  `description` text,
  `image_url` varchar(500) DEFAULT NULL,
  `start_date` date NOT NULL,
  `end_date` date NOT NULL,
  `goal_type` enum('REVIEW_COUNT','QUIZ_COUNT','ANALYSIS_COUNT') NOT NULL,
  `goal_value` int NOT NULL,
  `created_by` bigint NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_challenges_period` (`start_date`,`end_date`),
  KEY `fk_challenges_created_by` (`created_by`),
  CONSTRAINT `fk_challenges_created_by` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`),
  CONSTRAINT `ck_challenges_goal` CHECK ((`goal_value` > 0)),
  CONSTRAINT `ck_challenges_period` CHECK ((`end_date` >= `start_date`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `code_chunk_embeddings` (
  `chunk_hash` char(64) NOT NULL COMMENT '조각 원문 SHA-256',
  `model` varchar(60) NOT NULL,
  `dims` smallint NOT NULL,
  `vector` mediumblob NOT NULL COMMENT 'float32 little-endian',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`chunk_hash`,`model`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `code_question_usages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `question_id` bigint DEFAULT NULL COMMENT '질문을 지우면 NULL (사용 횟수는 남김)',
  `requested_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cqu_question` (`question_id`),
  KEY `idx_cqu_user_requested` (`user_id`,`requested_at`),
  CONSTRAINT `fk_cqu_question` FOREIGN KEY (`question_id`) REFERENCES `code_questions` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_cqu_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `code_questions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `thread_id` bigint DEFAULT NULL COMMENT '대화 id = 그 대화 첫 질문 id (WP-15). 첫 질문은 자기 id',
  `question` varchar(500) NOT NULL,
  `preset_key` varchar(20) DEFAULT NULL COMMENT 'entry | storage | errors (AC31)',
  `file_id` bigint DEFAULT NULL COMMENT '질문에 붙인 파일 (AC27). FK 없음: 출처의 path가 정본',
  `start_line` int DEFAULT NULL,
  `end_line` int DEFAULT NULL,
  `room` varchar(16) DEFAULT NULL COMMENT 'OVERVIEW | MAP | LEARN | TALK (FR-1c)',
  `context` json DEFAULT NULL COMMENT '서랍 맥락 {room, fileId, startLine, endLine, nodeId, flowUnitId, stepOrder, quizQuestionId, conceptId}',
  `status` varchar(10) NOT NULL COMMENT 'PENDING | DONE | FAILED',
  `found` tinyint(1) NOT NULL DEFAULT '0',
  `answer` text,
  `citations` json DEFAULT NULL COMMENT '[{fileId,path,startLine,endLine}] 검증을 통과한 것만',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_code_questions_analysis_user` (`analysis_id`,`user_id`,`created_at`),
  KEY `idx_code_questions_user_created` (`user_id`,`created_at`),
  KEY `idx_code_questions_thread` (`thread_id`,`created_at`),
  CONSTRAINT `fk_code_questions_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_code_questions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `comments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `parent_id` bigint DEFAULT NULL,
  `reply_to_user_id` bigint DEFAULT NULL,
  `content` varchar(1000) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_comments_post_created` (`post_id`,`created_at`),
  KEY `fk_comments_user` (`user_id`),
  KEY `idx_comments_parent` (`parent_id`),
  KEY `fk_comments_reply_to` (`reply_to_user_id`),
  CONSTRAINT `fk_comments_parent` FOREIGN KEY (`parent_id`) REFERENCES `comments` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_comments_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_comments_reply_to` FOREIGN KEY (`reply_to_user_id`) REFERENCES `users` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_comments_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `community_reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `target_type` enum('POST','COMMENT') NOT NULL,
  `target_id` bigint NOT NULL,
  `post_id` bigint NOT NULL,
  `reason` varchar(20) NOT NULL,
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_community_reports_user_target` (`user_id`,`target_type`,`target_id`),
  KEY `idx_community_reports_target` (`target_type`,`target_id`),
  KEY `idx_community_reports_created` (`created_at`),
  KEY `fk_community_reports_post` (`post_id`),
  CONSTRAINT `fk_community_reports_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_community_reports_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `concept_ncs_units` (
  `concept_id` bigint NOT NULL,
  `ncs_code` varchar(20) NOT NULL,
  PRIMARY KEY (`concept_id`,`ncs_code`),
  KEY `idx_concept_ncs_units_code` (`ncs_code`),
  CONSTRAINT `fk_concept_ncs_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_concept_ncs_unit` FOREIGN KEY (`ncs_code`) REFERENCES `ncs_units` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `concept_notes` (
  `user_id` bigint NOT NULL,
  `concept_id` bigint NOT NULL,
  `content` varchar(2000) NOT NULL,
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  PRIMARY KEY (`user_id`,`concept_id`),
  KEY `idx_concept_notes_concept` (`concept_id`),
  CONSTRAINT `fk_concept_notes_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_concept_notes_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='카드별 내 메모 (WP-13a I8, 본인만 봄)';

CREATE TABLE `concept_prerequisites` (
  `concept_id` bigint NOT NULL,
  `prereq_id` bigint NOT NULL,
  PRIMARY KEY (`concept_id`,`prereq_id`),
  KEY `fk_concept_prereq_prereq` (`prereq_id`),
  CONSTRAINT `fk_concept_prereq_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_concept_prereq_prereq` FOREIGN KEY (`prereq_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `concept_reviews` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `concept_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `rating` tinyint NOT NULL,
  `content` varchar(1000) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_concept_reviews_concept_user` (`concept_id`,`user_id`),
  KEY `idx_concept_reviews_concept` (`concept_id`,`created_at`),
  KEY `idx_concept_reviews_user` (`user_id`),
  CONSTRAINT `fk_concept_reviews_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_concept_reviews_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `ck_concept_reviews_rating` CHECK ((`rating` between 1 and 5))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `concept_track_items` (
  `track_key` varchar(40) NOT NULL,
  `position` int NOT NULL COMMENT '트랙 안 읽는 순서 (1부터)',
  `concept_id` bigint NOT NULL,
  PRIMARY KEY (`track_key`,`position`),
  KEY `idx_concept_track_items_concept` (`concept_id`),
  CONSTRAINT `fk_concept_track_items_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_concept_track_items_track` FOREIGN KEY (`track_key`) REFERENCES `concept_tracks` (`track_key`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `concept_tracks` (
  `track_key` varchar(40) NOT NULL COMMENT 'URL에 쓰는 키 (소문자·숫자·하이픈)',
  `name` varchar(100) NOT NULL,
  `description` varchar(500) NOT NULL,
  `sort_order` int NOT NULL COMMENT '목록 순서 (tracks.json 배열 순서)',
  PRIMARY KEY (`track_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `concept_wishes` (
  `user_id` bigint NOT NULL,
  `concept_id` bigint NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`,`concept_id`),
  KEY `idx_concept_wishes_concept` (`concept_id`),
  CONSTRAINT `fk_concept_wishes_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_concept_wishes_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `concepts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `category` varchar(50) NOT NULL,
  `difficulty` enum('BEGINNER','JUNIOR','SENIOR') NOT NULL,
  `summary` varchar(500) NOT NULL,
  `summary_beginner` varchar(300) DEFAULT NULL COMMENT '수준별 한 줄 요약 (K-1)',
  `summary_junior` varchar(300) DEFAULT NULL,
  `summary_senior` varchar(300) DEFAULT NULL,
  `body` text,
  `body_beginner` text COMMENT '수준별 본문 (시드·관리자, K-1)',
  `body_junior` text,
  `body_senior` text,
  `example_code` text,
  `diagram` text COMMENT 'Mermaid 그림 원문 (UX-7 AC67)',
  `practice_note` text COMMENT '실무에서는 (UX-7 AC73)',
  `interview_note` text COMMENT '면접에서 이렇게 물어요 (UX-7 AC73)',
  `status` enum('DRAFT','PUBLISHED','HIDDEN') NOT NULL DEFAULT 'DRAFT',
  `source` enum('SEED','AI','ADMIN') NOT NULL COMMENT 'SEED 시드 파일, AI 분석 초안(F-08), ADMIN 관리자 작성(F-13)',
  `reference_url` varchar(500) DEFAULT NULL COMMENT '공식 문서 출처 링크',
  `wish_count` int NOT NULL DEFAULT '0' COMMENT '반정규화: 찜 변경 시 같은 트랜잭션에서 갱신',
  `avg_rating` decimal(2,1) NOT NULL DEFAULT '0.0' COMMENT '반정규화: 리뷰 변경 시 같은 트랜잭션에서 갱신',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_concepts_name` (`name`),
  KEY `idx_concepts_status_category` (`status`,`category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `cover_letter_checks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `analysis_id` bigint NOT NULL,
  `mode` enum('CHECK','MATERIAL') NOT NULL,
  `status` varchar(16) NOT NULL COMMENT 'PENDING·DONE·FAILED',
  `error_code` varchar(40) DEFAULT NULL,
  `save_original` tinyint(1) NOT NULL DEFAULT '0',
  `original_text` text COMMENT '처리 중에만 있음. save_original=FALSE면 DONE·FAILED 때 NULL',
  `sentence_count` int NOT NULL DEFAULT '0',
  `owned_paths` json DEFAULT NULL,
  `result` json DEFAULT NULL COMMENT '문장(no·claim·label·evidence·conceptIds·warning)·questions·missingStrengths 또는 materials·blanks·star. 원문 문장 없음',
  `requested_at` datetime(6) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `started_at` datetime(6) DEFAULT NULL COMMENT '실행기에서 시작한 시각 (UC-1)',
  `question_status` varchar(10) DEFAULT NULL COMMENT '자소서 면접 질문 만들기 상태 (FR-1f AC67). NULL = 만든 적 없음',
  `question_requested_at` datetime DEFAULT NULL COMMENT '자소서 면접 질문을 접수한 시각',
  PRIMARY KEY (`id`),
  KEY `idx_clc_user_requested` (`user_id`,`requested_at`),
  KEY `idx_clc_analysis_user` (`analysis_id`,`user_id`,`created_at`),
  CONSTRAINT `fk_clc_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_clc_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `ck_clc_question_status` CHECK ((`question_status` in (_utf8mb4'PENDING',_utf8mb4'DONE',_utf8mb4'FAILED'))),
  CONSTRAINT `ck_clc_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'DONE',_utf8mb4'FAILED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `cover_letter_usages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `check_id` bigint DEFAULT NULL COMMENT '검증을 지우면 NULL (사용 횟수는 남김)',
  `requested_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_clu_check` (`check_id`),
  KEY `idx_clu_user_requested` (`user_id`,`requested_at`),
  CONSTRAINT `fk_clu_check` FOREIGN KEY (`check_id`) REFERENCES `cover_letter_checks` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_clu_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `explanation_notes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `level` enum('BEGINNER','JUNIOR','SENIOR') NOT NULL,
  `target_type` varchar(10) NOT NULL,
  `target_id` bigint NOT NULL,
  `field` varchar(40) NOT NULL COMMENT 'summary·whyThisWay·commonMisconception·steps.{i}',
  `edited_text` text COMMENT '주인이 고친 글 (누구에게나 보임). NULL이면 AI 원문',
  `memo` varchar(500) DEFAULT NULL COMMENT '주인만 보는 메모',
  `updated_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_explanation_notes` (`analysis_id`,`level`,`target_type`,`target_id`,`field`),
  CONSTRAINT `fk_explanation_notes_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `explanation_reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `analysis_id` bigint NOT NULL,
  `level` enum('BEGINNER','JUNIOR','SENIOR') NOT NULL,
  `target_type` varchar(10) NOT NULL,
  `target_id` bigint NOT NULL,
  `field` varchar(40) NOT NULL,
  `reason` varchar(30) NOT NULL COMMENT 'CODE_MISMATCH·HARD_TO_UNDERSTAND·LEVEL_MISMATCH',
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_explanation_reports` (`user_id`,`analysis_id`,`level`,`target_type`,`target_id`,`field`),
  KEY `idx_explanation_reports_created` (`created_at`),
  KEY `fk_explanation_reports_analysis` (`analysis_id`),
  CONSTRAINT `fk_explanation_reports_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_explanation_reports_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `file_blobs` (
  `hash` char(64) NOT NULL COMMENT '원문(키 가림 뒤)의 SHA-256 hex',
  `content` mediumtext NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `line_count` int GENERATED ALWAYS AS (((char_length(`content`) - char_length(replace(`content`,char(10),_utf8mb4''))) + ((char_length(`content`) > 0) and (right(`content`,1) <> char(10))))) STORED COMMENT '원문 줄 수 (WP-5 #433)',
  PRIMARY KEY (`hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='파일 원문 공유 저장 (N8). 어떤 analysis_files도 참조하지 않으면 분석 삭제 때 지운다 (AC29)';

CREATE TABLE `file_digests` (
  `content_hash` char(64) NOT NULL COMMENT 'file_blobs.hash와 같은 값',
  `prompt_version` varchar(20) NOT NULL,
  `model` varchar(60) NOT NULL,
  `kind` varchar(12) NOT NULL COMMENT 'CODE|TEST|MIGRATION|CONFIG',
  `role` varchar(200) DEFAULT NULL,
  `summary` text,
  `tags` json DEFAULT NULL,
  `symbols` json DEFAULT NULL COMMENT '요약에 쓴 클래스·메서드 이름 (실존 검사를 통과한 것만)',
  `evidence` json DEFAULT NULL COMMENT '[{startLine,endLine,symbol}] 실존 근거만',
  `extra` json DEFAULT NULL COMMENT 'verifies·targets·schemaChange·layerGuess',
  `grounded` tinyint(1) NOT NULL DEFAULT '1' COMMENT '0이면 화면에 "추정" (AC10)',
  `input_tokens` int NOT NULL DEFAULT '0',
  `output_tokens` int NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`content_hash`,`prompt_version`,`model`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `flow_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `analysis_id` bigint NOT NULL,
  `flow_id` bigint NOT NULL COMMENT '흐름을 지워도 남는다 (FK 없음)',
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_flow_requests_flow` (`flow_id`),
  KEY `idx_flow_requests_user_created` (`user_id`,`created_at`),
  CONSTRAINT `fk_flow_requests_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `flow_unit_reads` (
  `user_id` bigint NOT NULL,
  `flow_unit_id` bigint NOT NULL,
  `read_at` datetime NOT NULL,
  PRIMARY KEY (`user_id`,`flow_unit_id`),
  KEY `idx_flow_unit_reads_unit` (`flow_unit_id`),
  CONSTRAINT `fk_flow_unit_reads_unit` FOREIGN KEY (`flow_unit_id`) REFERENCES `analysis_flow_units` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_flow_unit_reads_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `follows` (
  `follower_id` bigint NOT NULL,
  `following_id` bigint NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`follower_id`,`following_id`),
  KEY `idx_follows_following` (`following_id`),
  CONSTRAINT `fk_follows_follower` FOREIGN KEY (`follower_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_follows_following` FOREIGN KEY (`following_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `interview_answers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `question_id` bigint NOT NULL,
  `user_id` bigint NOT NULL COMMENT '분석 소유자 (F-28 면접 피드백 하루 한도가 센다)',
  `answer` varchar(2000) NOT NULL,
  `source` varchar(8) NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT·VOICE (AC60)',
  `status` varchar(16) NOT NULL COMMENT 'PENDING·DONE·FAILED',
  `error_code` varchar(30) DEFAULT NULL,
  `requested_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '피드백을 마지막으로 요청한 시각 (보냄·다시 시도, F-28a 하루 한도)',
  `grade` varchar(10) DEFAULT NULL COMMENT 'GOOD·PARTIAL·WEAK (DONE만)',
  `feedback` json DEFAULT NULL COMMENT '{coveredPoints, missedPoints, conceptErrors[{quote, correction, conceptId}], advice, review[{conceptId, action, planDate}]} (DONE만)',
  `claims` json DEFAULT NULL COMMENT '[{text, verdict SUPPORTED·NOT_FOUND·CONTRADICTED, fileId, startLine, endLine, reason}] 대조 결과 (AC53~AC55, DONE만)',
  `rubric` json DEFAULT NULL COMMENT '{evidence, why, tradeoff, delivery, total} 항목 점수 (AC56, DONE만)',
  `delivery` json DEFAULT NULL COMMENT '{syllablesPerMinute, longPauses, fillers} 브라우저가 잰 전달력 (AC61, VOICE만)',
  `feedback_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  `follow_up_of` bigint DEFAULT NULL COMMENT 'K4 꼬리 질문을 낳은 답 id',
  `follow_up_question` varchar(400) DEFAULT NULL COMMENT 'K4 그 답 피드백의 followUp 글',
  `follow_up_key_points` json DEFAULT NULL,
  `elapsed_seconds` int DEFAULT NULL COMMENT 'K4 답을 쓰는 데 걸린 초 (0~3600)',
  `attempt` int NOT NULL DEFAULT '0',
  `started_at` datetime DEFAULT NULL COMMENT '실행기에서 시작한 시각 (UC-1)',
  `follow_up_no` int DEFAULT NULL COMMENT '꼬리 질문 번호 1~3, NULL이면 대표 질문 (AU-1 AC45)',
  PRIMARY KEY (`id`),
  KEY `idx_interview_answers_question` (`question_id`,`id`),
  KEY `idx_interview_answers_status` (`status`),
  KEY `idx_interview_answers_user_created` (`user_id`,`created_at`),
  KEY `idx_interview_answers_user_requested` (`user_id`,`requested_at`),
  KEY `fk_ia_follow_up` (`follow_up_of`),
  CONSTRAINT `fk_ia_follow_up` FOREIGN KEY (`follow_up_of`) REFERENCES `interview_answers` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_interview_answers_question` FOREIGN KEY (`question_id`) REFERENCES `interview_questions` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_interview_answers_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `interview_feedback_usages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `answer_id` bigint DEFAULT NULL COMMENT '답을 지우면 NULL (사용 횟수는 남김)',
  `requested_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ifu_answer` (`answer_id`),
  KEY `idx_ifu_user_requested` (`user_id`,`requested_at`),
  CONSTRAINT `fk_ifu_answer` FOREIGN KEY (`answer_id`) REFERENCES `interview_answers` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_ifu_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `interview_questions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `interview_id` bigint NOT NULL,
  `generation` int NOT NULL DEFAULT '1',
  `no` int NOT NULL,
  `category` varchar(20) NOT NULL COMMENT 'STRUCTURE·TECH_CHOICE·FLOW·LIMITATION (T-1에서 NOT_MINE)',
  `question` varchar(300) NOT NULL,
  `key_points` json NOT NULL COMMENT '문자열 배열 (1~5개)',
  `evidence` json NOT NULL COMMENT '[{fileId, path, startLine, endLine}] (1~3개)',
  `concept_ids` json NOT NULL COMMENT '관련 카드 id 배열 (0~3개). 조회 때 숨김·삭제 카드를 뺀다',
  `archived_at` datetime DEFAULT NULL,
  `follow_ups` json DEFAULT NULL COMMENT '[{question, intent, keyPoints}] 0~3개 (AU-1 AC41)',
  `type` varchar(20) DEFAULT NULL COMMENT 'DESIGN·TROUBLESHOOT·FUNDAMENTAL·IMPROVEMENT (NULL이면 category 매핑, AU-1 AC42)',
  `flow_unit_id` bigint DEFAULT NULL COMMENT '흐름 면접 질문이면 그 흐름 (UX-8a AC17)',
  `step_orders` json DEFAULT NULL COMMENT '질문이 다루는 단계 순서 배열 (UX-8a AC17)',
  `cover_letter_id` bigint DEFAULT NULL COMMENT '자소서 질문이면 그 검증 기록 (FR-1f AC67)',
  `cover_letter_sentence_no` int DEFAULT NULL COMMENT '질문이 나온 자소서 문장 번호 (FR-1f AC68·AC69)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_interview_questions_generation_no` (`interview_id`,`generation`,`no`),
  KEY `fk_interview_questions_flow_unit` (`flow_unit_id`),
  KEY `fk_interview_questions_cover_letter` (`cover_letter_id`),
  CONSTRAINT `fk_interview_questions_cover_letter` FOREIGN KEY (`cover_letter_id`) REFERENCES `cover_letter_checks` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_interview_questions_flow_unit` FOREIGN KEY (`flow_unit_id`) REFERENCES `analysis_flow_units` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_interview_questions_interview` FOREIGN KEY (`interview_id`) REFERENCES `analysis_interviews` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `learning_days` (
  `user_id` bigint NOT NULL,
  `day` date NOT NULL,
  `quiz_count` int NOT NULL DEFAULT '0',
  `review_count` int NOT NULL DEFAULT '0',
  `read_count` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`user_id`,`day`),
  CONSTRAINT `fk_learning_days_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `learning_reads` (
  `user_id` bigint NOT NULL,
  `concept_id` bigint NOT NULL,
  `day` date NOT NULL,
  PRIMARY KEY (`user_id`,`concept_id`,`day`),
  KEY `fk_learning_reads_concept` (`concept_id`),
  CONSTRAINT `fk_learning_reads_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_learning_reads_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `llm_usage_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL,
  `analysis_id` bigint DEFAULT NULL,
  `stage` varchar(40) NOT NULL COMMENT 'LlmStage.key()',
  `provider` varchar(20) DEFAULT NULL COMMENT 'gms|ollama|gemini|mock. V13 이전 행은 NULL',
  `model` varchar(50) NOT NULL,
  `input_tokens` int NOT NULL DEFAULT '0',
  `output_tokens` int NOT NULL DEFAULT '0',
  `latency_ms` int NOT NULL DEFAULT '0',
  `success` tinyint(1) NOT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_llm_usage_logs_user_created` (`user_id`,`created_at`),
  KEY `idx_llm_usage_logs_created` (`created_at`),
  KEY `idx_llm_usage_logs_analysis` (`analysis_id`),
  CONSTRAINT `fk_llm_usage_logs_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `ncs_units` (
  `code` varchar(20) NOT NULL COMMENT 'NCS 능력단위 코드 (ncsClCd)',
  `name` varchar(100) NOT NULL,
  `level` tinyint NOT NULL COMMENT 'NCS 수준 1~8',
  `definition` varchar(1000) NOT NULL,
  `large_class` varchar(100) NOT NULL,
  `middle_class` varchar(100) NOT NULL,
  `small_class` varchar(100) NOT NULL,
  `sub_class` varchar(100) NOT NULL,
  `source_linked_on` date DEFAULT NULL COMMENT 'ncsLastLinkDt',
  `synced_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`code`),
  KEY `idx_ncs_units_sub_class` (`sub_class`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `news_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `source` varchar(30) NOT NULL COMMENT '출처 이름 (Hacker News, 우아한형제들 기술블로그 등, data/datasets.json DS-12·DS-13)',
  `url` varchar(500) NOT NULL COMMENT '원문 주소 (http·https만)',
  `title` varchar(300) NOT NULL,
  `excerpt` varchar(200) DEFAULT NULL COMMENT '피드 요약 앞 200자 (태그 제거). Hacker News는 NULL',
  `published_at` datetime DEFAULT NULL COMMENT '원문 발행 시각 (Asia/Seoul). 피드에 없으면 NULL',
  `concept_keys` json DEFAULT NULL COMMENT '시드 카드 이름 배열 (NEWS_TAG). NULL = 아직 안 붙임, [] = 맞는 카드 없음',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '수집 시각',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_news_items_url` (`url`),
  KEY `idx_news_items_published` (`published_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notification_mutes` (
  `user_id` bigint NOT NULL,
  `type` varchar(40) NOT NULL COMMENT 'NotificationType 이름',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`,`type`),
  CONSTRAINT `fk_notification_mutes_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='끈 알림 종류 (WP-3 I11)';

CREATE TABLE `notifications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `recipient_id` bigint NOT NULL,
  `type` varchar(40) NOT NULL,
  `actor_id` bigint DEFAULT NULL,
  `message` varchar(120) NOT NULL,
  `link` varchar(255) NOT NULL,
  `read_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_notifications_recipient_created` (`recipient_id`,`created_at`,`id`),
  KEY `idx_notifications_recipient_unread` (`recipient_id`,`read_at`),
  KEY `idx_notifications_created` (`created_at`),
  KEY `fk_notifications_actor` (`actor_id`),
  CONSTRAINT `fk_notifications_actor` FOREIGN KEY (`actor_id`) REFERENCES `users` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_notifications_recipient` FOREIGN KEY (`recipient_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `posts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `board_type` enum('QNA','REVIEW','FREE') NOT NULL,
  `title` varchar(200) NOT NULL,
  `content` text NOT NULL,
  `analysis_id` bigint DEFAULT NULL,
  `concept_id` bigint DEFAULT NULL,
  `view_count` int NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_posts_board_created` (`board_type`,`created_at`),
  KEY `idx_posts_user` (`user_id`),
  KEY `fk_posts_analysis` (`analysis_id`),
  KEY `fk_posts_concept` (`concept_id`),
  KEY `idx_posts_created` (`created_at`),
  CONSTRAINT `fk_posts_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_posts_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_posts_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `project_versions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `project_id` bigint NOT NULL,
  `number` int NOT NULL,
  `commit_sha` char(40) DEFAULT NULL,
  `commit_message` varchar(200) DEFAULT NULL COMMENT '커밋 메시지 첫 줄',
  `committed_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_project_versions_number` (`project_id`,`number`),
  UNIQUE KEY `uk_project_versions_commit` (`project_id`,`commit_sha`),
  CONSTRAINT `fk_project_versions_project` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `projects` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `source_type` enum('URL','ZIP') NOT NULL,
  `source_url` varchar(500) DEFAULT NULL COMMENT '정규화한 저장소 주소. ZIP은 NULL',
  `name` varchar(100) NOT NULL,
  `latest_commit_sha` char(40) DEFAULT NULL COMMENT '새 커밋 배지 조회 결과 (AC10 캐시). 조회 실패면 NULL',
  `latest_commit_message` varchar(200) DEFAULT NULL,
  `latest_committed_at` datetime DEFAULT NULL,
  `latest_checked_at` datetime DEFAULT NULL COMMENT '배지 외부 조회 시각. NULL이면 아직 조회하지 않음',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `source_ref` varchar(100) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT '' COMMENT 'WP-4 D2 브랜치. 빈 값 = 기본 브랜치',
  `source_subdir` varchar(200) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT '' COMMENT 'WP-4 D2 하위 폴더. 빈 값 = 전체',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_projects_user_scope` (`user_id`,`source_url`,`source_ref`,`source_subdir`),
  CONSTRAINT `fk_projects_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `quiz_answers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `attempt_id` bigint NOT NULL,
  `question_id` bigint NOT NULL,
  `selected_index` tinyint NOT NULL,
  `is_correct` tinyint(1) NOT NULL,
  `confident` tinyint(1) NOT NULL DEFAULT '0' COMMENT '답할 때 확신 체크 (WP-7 AC5)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_quiz_answers_attempt_question` (`attempt_id`,`question_id`),
  KEY `idx_quiz_answers_question` (`question_id`),
  CONSTRAINT `fk_quiz_answers_attempt` FOREIGN KEY (`attempt_id`) REFERENCES `quiz_attempts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_quiz_answers_question` FOREIGN KEY (`question_id`) REFERENCES `quiz_questions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `quiz_attempts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `quiz_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `score` int NOT NULL DEFAULT '0' COMMENT '맞힌 문항 수',
  `total` int NOT NULL DEFAULT '0' COMMENT '전체 문항 수',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `partial` tinyint(1) NOT NULL DEFAULT '0' COMMENT '일부 문항만 푼 풀이 (WP-7 AC16)',
  PRIMARY KEY (`id`),
  KEY `idx_quiz_attempts_user_created` (`user_id`,`created_at`),
  KEY `idx_quiz_attempts_quiz` (`quiz_id`),
  CONSTRAINT `fk_quiz_attempts_quiz` FOREIGN KEY (`quiz_id`) REFERENCES `quizzes` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_quiz_attempts_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `quiz_question_reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `question_id` bigint NOT NULL,
  `reason` varchar(20) NOT NULL COMMENT 'WRONG_ANSWER·AMBIGUOUS·NOT_IN_CODE·OTHER',
  `comment` varchar(300) DEFAULT NULL,
  `status` varchar(10) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN·ACCEPTED·REJECTED',
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  `resolved_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_quiz_question_reports` (`user_id`,`question_id`),
  KEY `idx_quiz_question_reports_question` (`question_id`,`status`),
  KEY `idx_quiz_question_reports_status` (`status`,`updated_at`),
  CONSTRAINT `fk_quiz_question_reports_question` FOREIGN KEY (`question_id`) REFERENCES `quiz_questions` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_quiz_question_reports_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `quiz_questions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `quiz_id` bigint NOT NULL,
  `concept_id` bigint DEFAULT NULL,
  `question` text NOT NULL,
  `choices` json NOT NULL COMMENT '선택지 문자열 배열',
  `answer_index` tinyint NOT NULL COMMENT '0부터',
  `explanation` text,
  `type` enum('MCQ','OX','CODE_BLANK','PREDICT_NEXT') NOT NULL DEFAULT 'MCQ' COMMENT '문항 유형 (WP-7 G11, UX-8 PREDICT_NEXT)',
  `code` text COMMENT 'CODE_BLANK의 코드 (빈칸 ____ 1개)',
  `hidden_at` datetime DEFAULT NULL COMMENT '분석 주인이 숨긴 시각 (WP-7 I5)',
  `evidence` json DEFAULT NULL COMMENT '근거 {path, quote} (UC-2 Q9)',
  `invalidated_at` datetime DEFAULT NULL COMMENT '신고 인정으로 무효 (UC-2 R1). 무효 문항은 hidden_at도 찍히고 주인이 다시 보이게 할 수 없다',
  `origin` varchar(10) NOT NULL DEFAULT 'PIPELINE' COMMENT 'PIPELINE|EXPANDED (AX-1)',
  `flow_unit_id` bigint DEFAULT NULL COMMENT '흐름 확인 문항이면 그 흐름 (UX-8a AC6)',
  `step_order` int DEFAULT NULL COMMENT '틀리면 돌아갈 단계 (UX-8a AC6)',
  PRIMARY KEY (`id`),
  KEY `idx_quiz_questions_quiz` (`quiz_id`),
  KEY `idx_quiz_questions_concept` (`concept_id`),
  KEY `fk_quiz_questions_flow_unit` (`flow_unit_id`),
  CONSTRAINT `fk_quiz_questions_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_quiz_questions_flow_unit` FOREIGN KEY (`flow_unit_id`) REFERENCES `analysis_flow_units` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_quiz_questions_quiz` FOREIGN KEY (`quiz_id`) REFERENCES `quizzes` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `quizzes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analysis_id` bigint NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_quizzes_analysis` (`analysis_id`),
  CONSTRAINT `fk_quizzes_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `recommendation_llm_calls` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `succeeded` tinyint(1) NOT NULL,
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_recommendation_llm_calls_user` (`user_id`,`created_at`),
  CONSTRAINT `fk_recommendation_llm_calls_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='WP-4 R18 추천 이유 LLM 호출 (하루 한도·실패 유예)';

CREATE TABLE `recommendation_reasons` (
  `user_id` bigint NOT NULL,
  `concept_id` bigint NOT NULL,
  `reason` varchar(300) NOT NULL,
  `signal_key` varchar(20) NOT NULL DEFAULT '' COMMENT '예: w2c1k0l1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`,`concept_id`),
  KEY `idx_recommendation_reasons_concept` (`concept_id`),
  CONSTRAINT `fk_recommendation_reasons_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_recommendation_reasons_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `refresh_tokens` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `token_hash` char(64) NOT NULL,
  `expires_at` datetime NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `family_id` char(36) NOT NULL COMMENT '로그인 한 번에서 이어진 토큰 묶음 (UUID)',
  `rotated_at` datetime DEFAULT NULL COMMENT '재발급으로 회전된 시각. NULL이면 아직 쓸 수 있다',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refresh_tokens_hash` (`token_hash`),
  KEY `idx_refresh_tokens_user` (`user_id`),
  KEY `idx_refresh_tokens_family` (`family_id`),
  CONSTRAINT `fk_refresh_tokens_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `review_plans` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `concept_id` bigint NOT NULL,
  `plan_date` date NOT NULL,
  `status` enum('TODO','DONE') NOT NULL DEFAULT 'TODO',
  `reason` enum('WRONG','WISH','MANUAL','INTERVIEW','NCS') NOT NULL,
  `done_at` datetime DEFAULT NULL,
  `done_via` enum('CHECK','QUIZ') DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `todo_concept_id` bigint GENERATED ALWAYS AS (if((`status` = _utf8mb4'TODO'),`concept_id`,NULL)) VIRTUAL COMMENT 'TODO일 때만 concept_id (회원·카드당 TODO 하나, #329)',
  `step` tinyint NOT NULL DEFAULT '0' COMMENT '간격 단계 0~4 (1·3·7·14·30일, WP-7 G2)',
  `grade` enum('AGAIN','HARD','GOOD','EASY') DEFAULT NULL COMMENT '복습 평가 (DONE일 때만, WP-7 P4)',
  `review_counted` tinyint(1) NOT NULL DEFAULT '1',
  `source_plan_id` bigint DEFAULT NULL COMMENT '이 TODO를 만든 평가의 계획 (WP-7 AC4 되돌리기)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_plans_user_concept_date` (`user_id`,`concept_id`,`plan_date`),
  UNIQUE KEY `uk_review_plans_one_todo` (`user_id`,`todo_concept_id`),
  KEY `idx_review_plans_user_date` (`user_id`,`plan_date`),
  KEY `idx_review_plans_concept` (`concept_id`),
  KEY `fk_review_plans_source` (`source_plan_id`),
  CONSTRAINT `fk_review_plans_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_review_plans_source` FOREIGN KEY (`source_plan_id`) REFERENCES `review_plans` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_review_plans_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `self_explanations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `concept_id` bigint DEFAULT NULL,
  `analysis_id` bigint DEFAULT NULL COMMENT '파일 대상일 때 (AX-1)',
  `analysis_file_id` bigint DEFAULT NULL COMMENT '파일 대상일 때 (AX-1)',
  `flow_unit_id` bigint DEFAULT NULL COMMENT '흐름 대상일 때 (UX-8a)',
  `level` varchar(10) NOT NULL DEFAULT 'JUNIOR' COMMENT '요청 때 회원 수준 (카드 본문·프롬프트 수준)',
  `text` text COMMENT '내 글 (30~1000자). 지우면 NULL',
  `cited_lines` json DEFAULT NULL COMMENT '[{startLine,endLine}] 근거 칩 (AX-1)',
  `status` varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING·DONE·FAILED',
  `passed` tinyint(1) DEFAULT NULL COMMENT '흐름 대상 DONE만: WRONG 0·MISSING 1 이하·CORRECT 2 이상 (코드가 계산, UX-8a AC15)',
  `error_code` varchar(40) DEFAULT NULL,
  `result` json DEFAULT NULL,
  `requested_at` datetime NOT NULL,
  `completed_at` datetime DEFAULT NULL,
  `deleted_at` datetime DEFAULT NULL,
  `started_at` datetime DEFAULT NULL COMMENT '실행기에서 시작한 시각 (UC-1)',
  PRIMARY KEY (`id`),
  KEY `idx_self_explanations_user_requested` (`user_id`,`requested_at`),
  KEY `idx_self_explanations_concept_user` (`concept_id`,`user_id`,`requested_at`),
  KEY `idx_self_explanations_status` (`status`),
  KEY `idx_self_explanations_file_user` (`analysis_file_id`,`user_id`,`requested_at`),
  KEY `fk_self_explanations_analysis` (`analysis_id`),
  KEY `idx_self_explanations_flow_user` (`flow_unit_id`,`user_id`,`requested_at`),
  CONSTRAINT `fk_self_explanations_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_self_explanations_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_self_explanations_file` FOREIGN KEY (`analysis_file_id`) REFERENCES `analysis_files` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_self_explanations_flow_unit` FOREIGN KEY (`flow_unit_id`) REFERENCES `analysis_flow_units` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_self_explanations_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `ck_self_explanations_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'DONE',_utf8mb4'FAILED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `signup_invites` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code_hash` char(64) NOT NULL COMMENT '정규화(대문자, - 공백 제거)한 원문의 SHA-256 hex',
  `label` varchar(50) NOT NULL COMMENT '운영자가 붙인 이름표 (예: 12/24 발표 청중)',
  `max_uses` int NOT NULL,
  `used_count` int NOT NULL DEFAULT '0',
  `expires_at` datetime NOT NULL,
  `revoked_at` datetime DEFAULT NULL,
  `created_by` bigint DEFAULT NULL COMMENT '만든 관리자. CLI(deploy/admin.sh)로 만들면 NULL',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_signup_invites_code_hash` (`code_hash`),
  KEY `fk_signup_invites_created_by` (`created_by`),
  CONSTRAINT `fk_signup_invites_created_by` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='가입 초대 코드 (WP-3, 7.8절 34)';

CREATE TABLE `team_analyses` (
  `team_id` bigint NOT NULL,
  `analysis_id` bigint NOT NULL,
  `shared_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `content_open` tinyint(1) NOT NULL DEFAULT '0' COMMENT 'WP-10 K5 팀원이 설명·개념·선별 파일을 읽을 수 있음. 기존 공유는 꺼짐',
  PRIMARY KEY (`team_id`,`analysis_id`),
  KEY `idx_team_analyses_analysis` (`analysis_id`),
  CONSTRAINT `fk_team_analyses_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_team_analyses_team` FOREIGN KEY (`team_id`) REFERENCES `teams` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `team_challenges` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `team_id` bigint NOT NULL,
  `analysis_id` bigint NOT NULL,
  `start_date` date NOT NULL,
  `end_date` date NOT NULL,
  `target_rate` int NOT NULL COMMENT '목표 정답률 1~100 (%)',
  `created_by` bigint NOT NULL COMMENT '만든 팀장',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_team_challenges_team_analysis` (`team_id`,`analysis_id`,`end_date`),
  KEY `fk_team_challenges_creator` (`created_by`),
  CONSTRAINT `fk_team_challenges_creator` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_team_challenges_share` FOREIGN KEY (`team_id`, `analysis_id`) REFERENCES `team_analyses` (`team_id`, `analysis_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `team_file_authors` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `team_project_id` bigint NOT NULL,
  `path` varchar(500) NOT NULL,
  `github_login` varchar(39) DEFAULT NULL COMMENT '커밋 작성자 GitHub 아이디 (직접 지정이면 그 팀원의 아이디 또는 NULL)',
  `user_id` bigint DEFAULT NULL COMMENT '짝지은 팀원 (짝이 없으면 NULL)',
  `commits` int NOT NULL DEFAULT '0',
  `fetched_at` datetime DEFAULT NULL COMMENT 'GitHub에서 가져온 시각 (직접 지정이면 NULL)',
  `confirmed` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_team_file_authors_project` (`team_project_id`,`path`),
  KEY `idx_team_file_authors_user` (`user_id`),
  CONSTRAINT `fk_tfa_project` FOREIGN KEY (`team_project_id`) REFERENCES `team_projects` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tfa_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='FR-1h AC92·AC93 팀 프로젝트 핵심 파일의 만든 사람';

CREATE TABLE `team_members` (
  `team_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `role` enum('OWNER','MEMBER') NOT NULL,
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `share_level` enum('DETAIL','SUMMARY','HIDDEN') NOT NULL DEFAULT 'SUMMARY' COMMENT 'WP-1 T1 팀원에게 보이는 내 퀴즈 결과 수준. 기본 합계만',
  PRIMARY KEY (`team_id`,`user_id`),
  KEY `idx_team_members_user` (`user_id`),
  CONSTRAINT `fk_team_members_team` FOREIGN KEY (`team_id`) REFERENCES `teams` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_team_members_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `team_peer_questions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `team_id` bigint NOT NULL,
  `from_user_id` bigint NOT NULL,
  `to_user_id` bigint NOT NULL,
  `project_id` bigint DEFAULT NULL COMMENT '팀 프로젝트 (선택)',
  `path` varchar(300) DEFAULT NULL COMMENT '폴더 (선택)',
  `question` varchar(500) NOT NULL,
  `answer` varchar(2000) DEFAULT NULL,
  `answered_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_tpq_team_to` (`team_id`,`to_user_id`,`created_at`),
  KEY `idx_tpq_team_from` (`team_id`,`from_user_id`,`created_at`),
  KEY `fk_tpq_from` (`from_user_id`),
  KEY `fk_tpq_to` (`to_user_id`),
  KEY `fk_tpq_project` (`project_id`),
  CONSTRAINT `fk_tpq_from` FOREIGN KEY (`from_user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tpq_project` FOREIGN KEY (`project_id`) REFERENCES `team_projects` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_tpq_team` FOREIGN KEY (`team_id`) REFERENCES `teams` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tpq_to` FOREIGN KEY (`to_user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `team_project_ownerships` (
  `team_project_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `position` int NOT NULL COMMENT '고른 순서 (응답 순서)',
  `path` varchar(300) NOT NULL,
  PRIMARY KEY (`team_project_id`,`user_id`,`position`),
  KEY `idx_team_project_ownerships_user` (`user_id`),
  CONSTRAINT `fk_tpo_project` FOREIGN KEY (`team_project_id`) REFERENCES `team_projects` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tpo_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `team_project_participants` (
  `team_project_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `joined_at` datetime NOT NULL,
  `github_login` varchar(39) DEFAULT NULL COMMENT 'FR-1h AC98 본인이 입력한 GitHub 아이디',
  PRIMARY KEY (`team_project_id`,`user_id`),
  KEY `idx_team_project_participants_user` (`user_id`),
  CONSTRAINT `fk_tpp_project` FOREIGN KEY (`team_project_id`) REFERENCES `team_projects` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_tpp_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='WP-1 V1 팀 프로젝트에 내 분석을 붙이기로 켠 멤버 (opt-in)';

CREATE TABLE `team_projects` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `team_id` bigint NOT NULL,
  `source_url` varchar(500) NOT NULL COMMENT '정규화한 저장소 주소 (projects.source_url과 같은 규칙)',
  `name` varchar(100) NOT NULL,
  `created_by` bigint NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_team_projects_url` (`team_id`,`source_url`),
  KEY `fk_team_projects_creator` (`created_by`),
  CONSTRAINT `fk_team_projects_creator` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_team_projects_team` FOREIGN KEY (`team_id`) REFERENCES `teams` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `teams` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(30) NOT NULL,
  `description` varchar(200) DEFAULT NULL,
  `owner_id` bigint NOT NULL,
  `invite_code` char(8) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `invite_code_expires_at` datetime NOT NULL DEFAULT ((now() + interval 7 day)) COMMENT '초대 코드 만료 시각 (만들거나 다시 만든 뒤 7일)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_teams_invite_code` (`invite_code`),
  KEY `fk_teams_owner` (`owner_id`),
  CONSTRAINT `fk_teams_owner` FOREIGN KEY (`owner_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user_career_goal` (
  `user_id` bigint NOT NULL,
  `job_role` varchar(20) NOT NULL COMMENT '채용 직무 (BACKEND·FRONTEND·FULLSTACK·DATA·UNDECIDED)',
  `company` varchar(100) DEFAULT NULL COMMENT '목표 회사 (선택)',
  `posting_text` text COMMENT '채용 공고 본문 (5,000자 이하, 본인만 본다)',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  CONSTRAINT `fk_user_career_goal_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user_onboarding` (
  `user_id` bigint NOT NULL,
  `welcome_done_at` datetime DEFAULT NULL COMMENT '3질문을 마치거나 건너뛴 시각 (AC19, 다시 묻지 않는다)',
  `has_project` tinyint(1) DEFAULT NULL COMMENT '3질문 ② 내 프로젝트가 있나 (모름이면 NULL)',
  `coach_seen` json DEFAULT NULL COMMENT '본 말풍선 key 배열 (AC21·AC22, "도움말 다시 보기"는 빈 배열로, AC23)',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  CONSTRAINT `fk_user_onboarding_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user_questions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `concept_id` bigint NOT NULL,
  `type` enum('MCQ','OX') NOT NULL,
  `question` varchar(300) NOT NULL,
  `choices` json NOT NULL,
  `answer_index` tinyint NOT NULL,
  `explanation` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_questions_user_concept` (`user_id`,`concept_id`),
  KEY `fk_user_questions_concept` (`concept_id`),
  CONSTRAINT `fk_user_questions_concept` FOREIGN KEY (`concept_id`) REFERENCES `concepts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_user_questions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(255) NOT NULL,
  `password_hash` varchar(100) NOT NULL,
  `nickname` varchar(30) NOT NULL,
  `bio` varchar(300) DEFAULT NULL,
  `level` enum('BEGINNER','JUNIOR','SENIOR') NOT NULL DEFAULT 'BEGINNER',
  `role` enum('USER','ADMIN') NOT NULL DEFAULT 'USER',
  `status` enum('ACTIVE','WITHDRAWN') NOT NULL DEFAULT 'ACTIVE',
  `withdrawn_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `signup_invite_id` bigint DEFAULT NULL COMMENT '가입 때 쓴 초대 코드 (WP-3 AC1)',
  `terms_version` varchar(20) DEFAULT NULL COMMENT '동의한 고지 버전 (app.terms.version)',
  `terms_agreed_at` datetime DEFAULT NULL COMMENT '고지·만 14세 이상 동의 시각',
  `desired_job` varchar(20) DEFAULT NULL COMMENT '희망 직무 JobRole 코드 (WP-8 H1, NCS 세분류)',
  `daily_goal` tinyint NOT NULL DEFAULT '3' COMMENT '하루 목표 확인 행동 수 1~20 (WP-7 G8)',
  `target_date` date DEFAULT NULL COMMENT '면접일(목표일), 다음 복습을 그 전날로 당김 (WP-7 P7)',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  UNIQUE KEY `uk_users_nickname` (`nickname`),
  KEY `fk_users_signup_invite` (`signup_invite_id`),
  CONSTRAINT `fk_users_signup_invite` FOREIGN KEY (`signup_invite_id`) REFERENCES `signup_invites` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS=1;
