package com.vibenote.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 에러 코드 목록. 형식은 {@code <도메인>_<HTTP 상태 또는 3자리 번호>} (docs/conventions.md 3절).
 *
 * <p>새 코드는 spec의 "API 계약 &gt; 에러" 표에 먼저 적고 여기에 추가한다. message는 사용자에게 그대로 보여 줄 수 있는 한국어 문장이다.
 *
 * <p>두 사람이 병렬로 추가하므로 <b>자기 도메인 블록 안에만</b> 넣고, 모든 항목 끝에 쉼표를 단다({@code ;}는 맨 아래 단독 줄). 파일 끝에 이어 붙이면
 * 같은 줄에서 충돌한다 (docs/conventions.md 9절, F-00b).
 */
public enum ErrorCode {
    // ── COMMON (공통) ──
    COMMON_400(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    COMMON_404(HttpStatus.NOT_FOUND, "요청한 주소를 찾을 수 없습니다."),
    COMMON_405(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
    COMMON_413(HttpStatus.CONTENT_TOO_LARGE, "요청 크기가 허용 범위를 넘었습니다."),
    COMMON_415(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 요청 형식입니다."),
    /** {@code /api/auth/*} 같은 IP 요청 한도 초과 (WP-2 AC17). {seconds}는 필터가 Retry-After 값으로 채운다. */
    COMMON_429(HttpStatus.TOO_MANY_REQUESTS, "요청이 너무 많습니다. {seconds}초 뒤 다시 시도해 주세요."),
    COMMON_500(HttpStatus.INTERNAL_SERVER_ERROR, "서버에서 오류가 발생했습니다. 잠시 후 다시 시도해 주세요."),

    // ── AUTH (공통 F-02) ──
    AUTH_401(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    AUTH_403(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    /** 로그인 실패. 이메일 없음·비밀번호 불일치·탈퇴 회원을 구분하지 않는다 (F-02). */
    AUTH_001(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
    /** Refresh 토큰 없음·무효·만료·회전됨. FE는 재시도하지 않고 로그인 화면으로 보낸다 (F-02). */
    AUTH_002(HttpStatus.UNAUTHORIZED, "로그인이 만료되었습니다. 다시 로그인하세요."),

    // ── USER (공통 F-01·F-03) ──
    /** 이메일·닉네임 중복. details에 해당 필드를 담는다 (F-01). */
    USER_409(HttpStatus.CONFLICT, "이미 사용 중인 정보가 있습니다."),
    /** 없는 회원 또는 탈퇴 회원의 공개 프로필·통계 (F-03). */
    USER_404(HttpStatus.NOT_FOUND, "존재하지 않거나 탈퇴한 사용자입니다."),
    /** 탈퇴 시 비밀번호 재확인 실패. details.password에 사유를 담는다 (F-03). */
    USER_001(HttpStatus.BAD_REQUEST, "비밀번호가 올바르지 않습니다."),
    /** 자기 자신을 팔로우·언팔로우 (F-04 AC3). */
    USER_002(HttpStatus.BAD_REQUEST, "자기 자신은 팔로우할 수 없습니다."),
    /** demo 프로필의 데모 회원 탈퇴 (WP-2 AC14, R16). */
    USER_003(HttpStatus.FORBIDDEN, "시연 계정은 탈퇴할 수 없습니다."),
    /** 가입 초대 코드 없음·틀림·만료·취소·사용 수 소진. 구분하지 않는다. details.inviteCode (WP-3 AC2). */
    USER_004(HttpStatus.BAD_REQUEST, "초대 코드가 올바르지 않거나 만료되었습니다."),
    /** 데모 회원의 비밀번호 변경 (WP-3 AC17). */
    USER_005(HttpStatus.FORBIDDEN, "시연 계정은 비밀번호를 바꿀 수 없습니다."),

    // ── INVITE (A WP-3 가입 초대 코드) ──
    /** 관리자 초대 코드 취소: 없는 id (WP-3 AC6). */
    INVITE_404(HttpStatus.NOT_FOUND, "초대 코드를 찾을 수 없습니다."),

    // ── ANALYSIS (A F-05~07·F-19) ──
    /** 없는 분석, 다른 회원의 분석, soft delete된 분석. 존재 여부를 드러내지 않으려고 403 대신 404 (F-05a). */
    ANALYSIS_404(HttpStatus.NOT_FOUND, "분석을 찾을 수 없습니다."),
    /** 일일 분석 한도 초과. {limit}은 AnalysisService가 설정값(analysis.daily-limit)으로 바꾼다 (F-05a). */
    ANALYSIS_429(HttpStatus.TOO_MANY_REQUESTS, "오늘 분석 요청 횟수({limit}회)를 모두 사용했습니다. 내일 다시 시도해 주세요."),
    // 아래 4개는 응답이 아니라 파이프라인 FAILED 사유(analyses.error_code)다. 화면 문구는 analyses.error_message에 따로 저장한다
    // (F-05a 5.3절).
    /** 깨진 ZIP, 루트 밖·절대 경로 엔트리. */
    ANALYSIS_400(HttpStatus.BAD_REQUEST, "ZIP 파일을 읽을 수 없습니다. 손상되었거나 허용되지 않는 경로가 들어 있습니다."),
    /** URL로 받은 저장소 아카이브가 상한 초과. 업로드 multipart 초과는 COMMON_413이고, F-26a부터 파일 수·합계로는 실패하지 않는다. */
    ANALYSIS_413(HttpStatus.CONTENT_TOO_LARGE, "저장소 압축 파일이 너무 큽니다. 크기를 줄여서 다시 올려 주세요."),
    /** 지원 스택 코드(.java·.js·.mjs·.vue·.ts·.tsx·.jsx)가 없음. */
    ANALYSIS_415(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
            "분석할 수 있는 코드가 없습니다. Java·Spring·MyBatis·JavaScript·Vue 프로젝트만 지원합니다."),
    /** 예기치 못한 오류, 실행기 거절, 서버 재시작. */
    ANALYSIS_500(HttpStatus.INTERNAL_SERVER_ERROR, "분석 중 오류가 발생했습니다. 다시 요청해 주세요."),
    // 아래 3개도 FAILED 사유다. 저장소 URL 수집(FETCHING)에서만 쓴다 (F-05b 5.2절).
    /** 저장소가 없거나 비공개이거나 비어 있음 (404·401·403(한도 아님)·그 밖 4xx). */
    ANALYSIS_004(
            HttpStatus.NOT_FOUND, "저장소를 찾을 수 없습니다. 공개 저장소인지, 주소가 맞는지, 기본 브랜치에 코드가 있는지 확인해 주세요."),
    /** 5xx, 연결 실패, 시간 초과, ZIP이 아닌 본문, 허용되지 않은 리다이렉트. */
    ANALYSIS_502(HttpStatus.BAD_GATEWAY, "저장소에서 코드를 받지 못했습니다. 잠시 뒤 다시 요청하거나 ZIP으로 올려 주세요."),
    /** 저장소 서비스 요청 한도 초과 (429, 403 + x-ratelimit-remaining: 0). */
    ANALYSIS_503(
            HttpStatus.SERVICE_UNAVAILABLE, "저장소 서비스의 요청 한도를 넘었습니다. 잠시 뒤 다시 요청하거나 ZIP으로 올려 주세요."),
    /** 분석은 내 것이지만 fileId가 그 분석의 파일이 아님 (F-06 AC11). */
    ANALYSIS_001(HttpStatus.NOT_FOUND, "파일을 찾을 수 없습니다."),
    /** 실행 흐름을 요청한 API가 개요 apis에 없음 (F-07 AC8). */
    ANALYSIS_002(HttpStatus.BAD_REQUEST, "탐지된 API가 아닙니다. 개요의 API 목록에서 골라 주세요."),
    /** 요청 후 FAILED가 아닌 흐름이 분석당 상한(3개)을 넘음 (F-07 AC7). */
    ANALYSIS_003(HttpStatus.BAD_REQUEST, "분석 하나에 만들 수 있는 실행 흐름 수를 넘었습니다."),
    /** 분석이 DONE이 아닐 때 실행 흐름 요청 (F-07 AC9). */
    ANALYSIS_409(HttpStatus.CONFLICT, "분석이 끝난 뒤에 실행 흐름을 요청할 수 있습니다."),
    /** 진행 중(FETCHING~QUIZ)인 분석 삭제 (F-19 AC7). */
    ANALYSIS_005(HttpStatus.CONFLICT, "진행 중인 분석은 삭제할 수 없습니다. 분석이 끝난 뒤 다시 시도해 주세요."),
    /** DONE이 아닌 분석을 공개로 바꾸려 함 (F-19 AC5). */
    ANALYSIS_006(HttpStatus.CONFLICT, "완료된 분석만 공개할 수 있습니다."),
    /** 구조 그래프 동시 계산 상한이 차서 기다려도 자리가 나지 않음 (F-21a 5.3절 4). */
    ANALYSIS_007(HttpStatus.SERVICE_UNAVAILABLE, "구조 계산 요청이 많습니다. 잠시 뒤 다시 시도해 주세요."),
    /** ZIP 분석이거나 FAILED가 아닌 분석의 재실행 (L-1a AC3). */
    ANALYSIS_008(HttpStatus.CONFLICT, "실패한 저장소 주소 분석만 다시 실행할 수 있습니다. ZIP은 파일을 다시 올려 주세요."),
    /** DONE이 아닌 분석의 파일 설명 요청 (F-28b AC6). */
    ANALYSIS_009(HttpStatus.CONFLICT, "분석이 끝난 뒤에 파일 설명을 요청할 수 있습니다."),
    /** 이미 설명(summary)이 있는 파일의 설명 요청 (F-28b AC6). */
    ANALYSIS_010(HttpStatus.CONFLICT, "이미 설명이 있는 파일입니다."),
    /** 오늘 요청 시 파일 설명 횟수 소진 (F-28b AC7). {limit}은 그 회원의 한도로 바꿔 보낸다. */
    ANALYSIS_011(HttpStatus.TOO_MANY_REQUESTS, "오늘 파일 설명 횟수({limit}회)를 모두 썼습니다. 내일 다시 받을 수 있어요."),
    /** 분석의 활성(만료·취소 안 된) 비밀 링크가 이미 상한 (WP-1 AC16). {max}는 서비스가 채운다. */
    ANALYSIS_012(HttpStatus.CONFLICT, "비밀 링크는 분석당 {max}개까지 만들 수 있어요. 쓰지 않는 링크를 취소해 주세요."),
    /** 이 분석의 비밀 링크가 아님 (WP-1 AC17). */
    ANALYSIS_013(HttpStatus.NOT_FOUND, "공유 링크를 찾을 수 없습니다."),
    /** 수준 전환은 DONE 분석만 (WP-6 AC10). */
    ANALYSIS_014(HttpStatus.CONFLICT, "분석이 끝난 뒤에 다른 수준 설명을 요청할 수 있습니다."),
    /** 원래 수준이거나 진행 중인 수준, 또는 빠진 단위가 없는 DONE 수준 (WP-6 AC10, #465). */
    ANALYSIS_015(HttpStatus.CONFLICT, "이미 있거나 만드는 중인 수준입니다."),
    /** 같은 분석의 다른 수준이 진행 중 (WP-6 AC10). */
    ANALYSIS_016(HttpStatus.CONFLICT, "다른 수준 설명을 만드는 중입니다. 끝난 뒤 다시 요청해 주세요."),
    /** 취소할 PENDING·RUNNING 작업이 없음 (WP-6 AC10). */
    ANALYSIS_017(HttpStatus.CONFLICT, "취소할 수 있는 수준 설명 작업이 없습니다."),
    /** 그 수준에 없는 설명 문단 (만들지 않은 단위, 볼 수 없는 선정 밖 파일 포함, WP-6 AC19·AC23). */
    ANALYSIS_018(HttpStatus.NOT_FOUND, "설명 문단을 찾을 수 없습니다."),
    /** 실행 흐름 FAILED 다시 시도 횟수(analysis.flow.max-retries) 소진 (WP-2 AC23, R24). {limit}은 서비스가 채운다. */
    ANALYSIS_019(HttpStatus.TOO_MANY_REQUESTS, "이 실행 흐름의 다시 시도 횟수({limit}회)를 모두 썼습니다."),
    /** 이미 끝난(DONE·FAILED) 분석을 취소 (WP-4 AC9). */
    ANALYSIS_020(HttpStatus.CONFLICT, "진행 중인 분석만 취소할 수 있습니다."),
    /** 주인이 취소한 분석의 FAILED 사유 (WP-4 AC9). 상태 응답 errorCode로만 나온다 (잘못 던져도 200이 되지 않게 409). */
    ANALYSIS_021(HttpStatus.CONFLICT, "분석을 취소했습니다."),
    /** 저장소는 있는데 고른 브랜치가 없음 (WP-4 AC22). 분석이 FAILED가 될 때 errorCode로 남는다. */
    ANALYSIS_022(HttpStatus.NOT_FOUND, "브랜치를 찾을 수 없습니다. 이름을 확인해 주세요."),
    /**
     * 그 분석에 이미 연결된 카드(숨긴 연결 포함)를 직접 연결함 (WP-7 AC28. spec의 ANALYSIS_012는 비밀 링크가, 022는 WP-4 브랜치 없음이
     * 먼저 써서 번호만 바꿈).
     */
    ANALYSIS_023(HttpStatus.CONFLICT, "이미 연결된 카드입니다."),
    /** 끝나지 않은 분석에 카드를 직접 연결함 (WP-7 AC28. 파이프라인의 개념 저장과 겹치지 않게). */
    ANALYSIS_024(HttpStatus.CONFLICT, "분석이 끝난 뒤에 카드를 연결할 수 있습니다."),
    /** 분석 파일 넣기인데 선별이 이미 상한 (WP-5 AC31) */
    ANALYSIS_025(HttpStatus.CONFLICT, "분석 파일은 30개까지 고를 수 있어요. 다른 파일을 먼저 빼 주세요."),
    /** 분석 파일 빼기인데 하나 남음 (WP-5 AC31) */
    ANALYSIS_026(HttpStatus.CONFLICT, "분석 파일을 모두 뺄 수는 없어요."),
    /** PENDING 흐름 삭제 (WP-5 AC27) */
    ANALYSIS_027(HttpStatus.CONFLICT, "만드는 중인 실행 흐름은 지울 수 없습니다."),
    /** 그 분석의 흐름이 아님 (WP-5 AC27) */
    ANALYSIS_028(HttpStatus.NOT_FOUND, "실행 흐름을 찾을 수 없습니다."),
    /** 개념 다시 뽑기 횟수 소진 (WP-5 AC35, analysis.concept.max-reruns) */
    ANALYSIS_029(HttpStatus.TOO_MANY_REQUESTS, "이 분석의 개념 다시 뽑기 횟수({limit}회)를 모두 썼습니다."),
    /** 개념 상태가 READY·RUNNING·null이라 다시 뽑을 수 없음 (WP-5 AC35) */
    ANALYSIS_030(HttpStatus.CONFLICT, "지금은 개념을 다시 뽑을 수 없습니다."),
    // WP-11 코드 검색·내보내기·코드 질문 (AC13·AC15·AC26)
    ANALYSIS_031(HttpStatus.CONFLICT, "분석이 끝난 뒤에 쓸 수 있습니다."),

    /** 실행 흐름 회원 하루 한도 (#458, {@code ai-limits.flow}). 한 요청의 새 흐름·다시 시도를 합쳐 남은 횟수보다 많으면 전체를 거절한다. */
    ANALYSIS_032(HttpStatus.TOO_MANY_REQUESTS, "오늘 실행 흐름 생성 횟수({limit}회)를 모두 썼습니다."),
    /** 전체 파일 해설은 분석이 DONE이어야 시작·다시 채울 수 있음 (AX-1 3절 POST /full-run). */
    ANALYSIS_033(HttpStatus.CONFLICT, "분석이 끝난 뒤에 할 수 있습니다 (모든 파일 해설·파일 단위 내 말로 설명)."),
    /** 전체 파일 해설이 이미 PENDING·RUNNING (AX-1 3절 POST /full-run). */
    ANALYSIS_034(HttpStatus.CONFLICT, "전체 분석 작업이 이미 진행 중입니다."),
    /** 흐름 단원이 이미 다 만들어짐 (UX-8a AC10 POST /flow-units). */
    ANALYSIS_035(HttpStatus.CONFLICT, "흐름 단원을 이미 만들었습니다."),
    /** 요청 경로(ROUTE)가 아직 없어 흐름 단원을 만들 수 없음 (UX-8a AC10). */
    ANALYSIS_036(HttpStatus.CONFLICT, "요청 경로를 다 찾은 뒤에 흐름 단원을 만들 수 있습니다."),
    /** 없는·볼 수 없는 흐름 단원 (UX-8a 3.3절). */
    ANALYSIS_037(HttpStatus.NOT_FOUND, "흐름 단원을 찾을 수 없습니다."),
    /** 선택 단원 하루 한도(3개, KST, 실패 제외) 소진 (FR-1d AC47 POST /flow-units/custom). */
    ANALYSIS_038(HttpStatus.TOO_MANY_REQUESTS, "오늘 만들 수 있는 선택 단원(3개)을 모두 만들었습니다. 내일 다시 만들어 주세요."),
    /** 빠진 것 없이 끝난 전체 실행을 다시 채우려 함 (자체 점검). */
    ANALYSIS_039(HttpStatus.CONFLICT, "모든 파일 해설이 이미 끝났습니다. 다시 채울 것이 없습니다."),
    /** 분석 하나의 전체 실행 횟수를 다 씀 (자체 점검). */
    ANALYSIS_040(HttpStatus.TOO_MANY_REQUESTS, "이 분석에서 다시 채울 수 있는 횟수를 모두 썼습니다. 다시 분석해 주세요."),

    // ── PROJECT (A P-1a) ──
    /** 없는 프로젝트, 다른 회원의 프로젝트, 분석을 모두 삭제한 프로젝트(조회). 존재 여부를 드러내지 않는다 (P-1a AC5·AC7). */
    PROJECT_404(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다."),
    // WP-11 U16 프로젝트 삭제·합치기 (AC7)
    PROJECT_409(HttpStatus.CONFLICT, "진행 중인 분석이 있어 지우거나 합칠 수 없습니다."),

    // ── CONCEPT (A F-08 · B F-09~13) ──
    /** 없는 카드, 또는 PUBLISHED가 아닌 카드(DRAFT·HIDDEN)를 일반 사용자가 조회 (F-00b, NF-04). */
    CONCEPT_404(HttpStatus.NOT_FOUND, "개념 카드를 찾을 수 없습니다."),
    /** 수정·삭제할 내 리뷰가 그 카드에 없음 (F-11 AC10). */
    CONCEPT_001(HttpStatus.NOT_FOUND, "작성한 리뷰가 없습니다."),
    /** 한 카드에 두 번째 리뷰 (F-11 AC6, UNIQUE (concept_id, user_id)). */
    CONCEPT_409(HttpStatus.CONFLICT, "이미 이 카드에 리뷰를 남겼습니다."),
    /** 관리자 카드 생성·수정 시 같은 이름(trim 후)의 카드가 있음. details.name (F-13 AC6). */
    CONCEPT_002(HttpStatus.CONFLICT, "같은 이름의 개념 카드가 이미 있습니다."),
    /** PUBLISHED·HIDDEN 카드를 DRAFT로 되돌리거나 삭제 (F-13 AC8·AC10). 찜·리뷰 CASCADE 삭제를 막는다. */
    CONCEPT_003(HttpStatus.CONFLICT, "공개되었거나 숨긴 카드는 검수 대기로 되돌리거나 삭제할 수 없습니다."),
    /** 오늘(Asia/Seoul) 내 말로 설명하기 하루 한도 소진 (WP-7 AC33). {limit}은 AiUsageService가 채운다. */
    CONCEPT_004(HttpStatus.TOO_MANY_REQUESTS, "오늘 설명 피드백 횟수({limit}회)를 모두 썼습니다. 내일 다시 받을 수 있어요."),
    /** 카드마다 내 문항 상한 (WP-7 AC13). */
    CONCEPT_005(HttpStatus.CONFLICT, "카드마다 내 문항은 20개까지 만들 수 있어요."),
    /** 내 설명이 없음·남의 것·지운 것 (WP-7 AC32, WP-7b 구현 중 추가). */
    CONCEPT_006(HttpStatus.NOT_FOUND, "설명 기록을 찾을 수 없습니다."),
    /** 없는 트랙 key (UX-7 AC74). */
    CONCEPT_007(HttpStatus.NOT_FOUND, "트랙을 찾을 수 없습니다."),

    // ── NCS (A K-2a) ──
    /** 없는 능력단위 코드 (K-2a AC6). */
    NCS_404(HttpStatus.NOT_FOUND, "NCS 능력단위를 찾을 수 없습니다."),
    /** 관리자 동기화: 서버에 공공데이터 인증키(DATA_GO_KR_SERVICE_KEY)가 없음 (K-2a AC11). */
    NCS_001(HttpStatus.SERVICE_UNAVAILABLE, "서버에 공공데이터 인증키가 설정되지 않아 동기화할 수 없습니다."),
    /** 관리자 동기화: 공공데이터 API 오류·시간 초과·응답 형식 이상. DB는 바뀌지 않는다 (K-2a AC11). */
    NCS_002(HttpStatus.BAD_GATEWAY, "공공데이터 NCS 정보를 받지 못했습니다. 잠시 뒤 다시 시도해 주세요."),

    // ── QUIZ (A F-14) ──
    /** 없는 퀴즈, 남의·삭제된 분석의 퀴즈, 또는 내 분석이지만 퀴즈가 없음(생성 실패·QUIZ 전) (F-14 AC5·AC8). */
    QUIZ_404(HttpStatus.NOT_FOUND, "퀴즈를 찾을 수 없습니다."),
    /** 제출이 그 퀴즈의 문항마다 정확히 한 번씩 답하지 않음 (누락·중복·다른 퀴즈의 문항, F-14 AC8). */
    QUIZ_400(HttpStatus.BAD_REQUEST, "모든 문항에 한 번씩 답해 주세요."),
    /** 분석이 DONE이 아니거나 퀴즈가 이미 있거나 만드는 중(READY·GENERATING·NULL)인데 재생성 요청 (L-1a AC7). */
    QUIZ_409(HttpStatus.CONFLICT, "퀴즈를 다시 만들 수 없는 상태입니다. 화면을 새로 고쳐 주세요."),
    /** 분석당 재생성 횟수(quiz.max-regenerations) 소진 (L-1a AC7). {limit}은 서비스가 채운다. */
    QUIZ_429(HttpStatus.TOO_MANY_REQUESTS, "이 분석의 퀴즈 다시 만들기 횟수({limit}회)를 모두 썼습니다."),
    /** 퀴즈는 열 수 있지만 풀이가 남의 것이거나 다른 퀴즈의 것이거나 없음 (L-1b AC4). */
    QUIZ_001(HttpStatus.NOT_FOUND, "풀이 기록을 찾을 수 없습니다."),
    /** 그 문항에 처리할 열린 신고가 없음 (UC-2 AC10·AC11). */
    QUIZ_002(HttpStatus.NOT_FOUND, "처리할 신고가 없습니다."),
    /** 관리자가 이미 처리한 신고를 다시 보냄 (UC-2 AC8). */
    QUIZ_003(HttpStatus.CONFLICT, "이미 처리된 신고입니다."),
    /** 신고 인정으로 무효가 된 문항을 다시 보이게 함 (UC-2 AC12). */
    QUIZ_004(HttpStatus.CONFLICT, "신고가 인정되어 무효가 된 문항은 다시 보이게 할 수 없습니다."),

    // ── INTERVIEW (A I-1a) ──
    /** 분석이 DONE이 아니거나 면접 질문을 이미 만드는 중(PENDING) (I-1a AC5·AC7·AC8). */
    INTERVIEW_409(HttpStatus.CONFLICT, "지금은 면접 질문을 만들 수 없습니다. 분석이 끝났는지, 이미 만드는 중인지 확인해 주세요."),
    /** DONE 다시 만들기 횟수(interview.max-regenerations) 소진 (I-1a AC6). {limit}은 서비스가 채운다. */
    INTERVIEW_429(HttpStatus.TOO_MANY_REQUESTS, "이 분석의 면접 질문 다시 만들기 횟수({limit}회)를 모두 썼습니다."),
    /** 없는 질문·답, 다른 회원 분석의 질문·답, 삭제된 분석의 질문·답 (I-1b AC6·AC9). */
    INTERVIEW_404(HttpStatus.NOT_FOUND, "면접 질문이나 답을 찾을 수 없습니다."),
    /** 면접 질문이 DONE이 아니거나 그 질문에 피드백을 만드는 중인 답이 있음, 재시도할 답이 FAILED가 아님 (I-1b AC7·AC10). */
    INTERVIEW_001(HttpStatus.CONFLICT, "지금은 답을 보낼 수 없습니다. 피드백을 만드는 중이거나 질문을 다시 만드는 중인지 확인해 주세요."),
    /** 오늘(Asia/Seoul) 면접 답 피드백 하루 한도 소진 (F-28a AC3·AC4). {limit}은 AiUsageService가 그 회원의 한도로 채운다. */
    INTERVIEW_002(
            HttpStatus.TOO_MANY_REQUESTS, "오늘 면접 답 피드백 횟수({limit}회)를 모두 썼습니다. 내일 다시 받을 수 있어요."),
    /** 면접 질문 FAILED 다시 시도 횟수(interview.max-retries) 소진 (WP-2 AC23, R24). {limit}은 서비스가 채운다. */
    INTERVIEW_003(HttpStatus.TOO_MANY_REQUESTS, "이 분석의 면접 질문 다시 시도 횟수({limit}회)를 모두 썼습니다."),

    // ── SPEECH (A FR-1e 면접 음성 답 받아쓰기) ──
    /** 음성 파일이 없거나 비었음, webm·ogg·mp4·m4a가 아님, 녹음 길이가 0 이하·상한(speech.max-seconds) 초과 (FR-1e AC62). */
    SPEECH_400(
            HttpStatus.BAD_REQUEST, "음성 파일을 받아쓸 수 없습니다. webm·ogg·mp4·m4a 형식의 3분 이하 녹음인지 확인해 주세요."),
    /** 음성 파일이 상한(speech.max-size)보다 큼 (FR-1e AC62). multipart 상한에 먼저 걸리면 COMMON_413. */
    SPEECH_413(HttpStatus.CONTENT_TOO_LARGE, "음성 파일이 너무 큽니다. 3분 이하로 녹음해 주세요."),
    /** 오늘(Asia/Seoul) 받아쓰기 하루 한도 소진 (FR-1e AC62). {limit}은 AiUsageService가 채운다. */
    SPEECH_429(HttpStatus.TOO_MANY_REQUESTS, "오늘 음성 받아쓰기 횟수({limit}회)를 모두 썼습니다. 글로 답해 주세요."),
    /** 받아쓰기 공급자 실패·공급자 없음. 하루 한도를 차감하지 않는다 (FR-1e AC62). */
    SPEECH_502(HttpStatus.BAD_GATEWAY, "음성을 받아쓰지 못했습니다. 다시 녹음하거나 글로 답해 주세요."),
    /** 같은 회원의 받아쓰기가 아직 끝나지 않았는데 또 보냄. 기다리게 하지 않고 바로 거절한다 (FR-1e AC62, #594). */
    SPEECH_409(HttpStatus.CONFLICT, "앞서 보낸 음성을 받아쓰는 중입니다. 끝난 뒤 다시 보내 주세요."),

    // ── PITCH (A I-2) ──
    /** 분석이 DONE이 아니거나 소개 자료를 이미 만드는 중(PENDING) (I-2 AC5·AC7·AC8). */
    PITCH_409(HttpStatus.CONFLICT, "지금은 소개 자료를 만들 수 없습니다. 분석이 끝났는지, 이미 만드는 중인지 확인해 주세요."),
    /** DONE 다시 만들기 횟수(pitch.max-regenerations) 소진 (I-2 AC6). {limit}은 서비스가 채운다. */
    PITCH_429(HttpStatus.TOO_MANY_REQUESTS, "이 분석의 소개 자료 다시 만들기 횟수({limit}회)를 모두 썼습니다."),
    /** 소개 자료가 DONE이 아닐 때 포트폴리오 내보내기 (I-2 AC13). */
    PITCH_001(HttpStatus.CONFLICT, "소개 자료를 먼저 만들어 주세요."),
    /** 소개 자료 FAILED 다시 시도 횟수(pitch.max-retries) 소진 (WP-2 AC23, R24). {limit}은 서비스가 채운다. */
    PITCH_002(HttpStatus.TOO_MANY_REQUESTS, "이 분석의 소개 자료 다시 시도 횟수({limit}회)를 모두 썼습니다."),

    // ── 자소서 (WP-9) ──
    /** 없는 검증, 다른 회원의 검증 (관리자도 같다, R5) (WP-9 AC10). */
    COVER_LETTER_404(HttpStatus.NOT_FOUND, "자소서 확인 기록을 찾을 수 없습니다."),
    /** 분석이 DONE이 아니거나 이 분석에 처리 중인 내 검증이 있음, 복습 추가 대상이 DONE CHECK가 아님 (WP-9 AC7·AC28). */
    COVER_LETTER_409(HttpStatus.CONFLICT, "지금은 자소서를 확인할 수 없습니다. 분석이 끝났는지, 이미 확인하는 중인지 봐 주세요."),
    /** 오늘(Asia/Seoul) 자소서 확인 하루 한도 소진 (WP-9 AC8). {limit}은 AiUsageService가 채운다. */
    COVER_LETTER_429(
            HttpStatus.TOO_MANY_REQUESTS, "오늘 자소서 확인 횟수({limit}회)를 모두 사용했습니다. 내일 다시 시도해 주세요."),

    // ── CHANGES (A P-1b) ──
    /** 분석이 DONE이 아닐 때 이번 버전에서 바뀐 부분 조회 (P-1b AC9). */
    CHANGES_409(HttpStatus.CONFLICT, "분석이 끝난 뒤에 바뀐 부분을 볼 수 있습니다."),
    // WP-11 K3 고른 이전 버전과 비교 (AC16)
    CHANGES_400(HttpStatus.BAD_REQUEST, "비교할 수 없는 버전입니다."),

    // ── QA (A WP-11 K2 코드 Q&A) ──
    /** 오늘(Asia/Seoul) 코드 질문 하루 한도 소진 (WP-11 AC25). {limit}은 AiUsageService가 채운다. */
    QA_429(HttpStatus.TOO_MANY_REQUESTS, "오늘 코드 질문 횟수({limit}회)를 모두 썼습니다"),
    /** LLM 실패(시간 초과·형식 오류). 질문은 FAILED로 남고 한도에 세지 않는다 (WP-11 AC28). */
    QA_502(HttpStatus.BAD_GATEWAY, "답을 만들지 못했어요. 횟수는 차감되지 않았어요"),
    /** 같은 대화에 답을 기다리는 질문이 있음 (WP-15 AC12). 하루 한도를 쓰지 않는다. */
    QA_409(HttpStatus.CONFLICT, "앞 질문의 답을 기다리는 중이에요"),

    // ── REVIEW_PLAN (A F-15) ──
    /** 없는 계획, 다른 회원의 계획, PUBLISHED가 아닌 카드의 계획 (F-15 AC7). */
    REVIEW_PLAN_404(HttpStatus.NOT_FOUND, "복습 계획을 찾을 수 없습니다."),
    /** 그 카드의 TODO 계획이 이미 있음, 같은 날짜의 계획이 있음, DONE→TODO인데 다른 TODO가 있음 (F-15 AC5·AC6). */
    REVIEW_PLAN_409(HttpStatus.CONFLICT, "이미 복습 계획에 있는 카드입니다."),

    /** 이미 평가한 복습을 다시 평가, 평가로 끝내지 않은 계획을 되돌림, 다음 회차가 이미 평가됨 (WP-7 AC2·AC4). */
    REVIEW_PLAN_002(HttpStatus.CONFLICT, "이미 평가한 복습입니다. 화면을 새로 고쳐 주세요."),

    /** 날짜가 아직 오지 않은 복습을 평가 (WP-7 PR 리뷰: 미래 회차를 연달아 평가해 간격을 올리는 것을 막는다). */
    REVIEW_PLAN_003(HttpStatus.CONFLICT, "아직 복습할 날이 아닙니다. 그날 오늘 복습에서 평가해 주세요."),

    // ── POST (B F-17·F-18) ──
    /** 없는 글의 상세·수정·삭제 (F-17 AC4·AC11). */
    POST_404(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다."),
    /** 남의 글 수정·삭제 (F-17 AC11). 형식 검증(400)보다 먼저 판단한다. */
    POST_403(HttpStatus.FORBIDDEN, "본인이 쓴 글만 수정·삭제할 수 있습니다."),
    /** 남의 분석·DONE 아님·삭제됨·없는 id를 구분하지 않는다 (F-17 AC8). */
    POST_001(HttpStatus.BAD_REQUEST, "첨부할 수 없는 분석입니다."),
    /** PUBLISHED가 아니거나 없는 카드 (F-17 AC8). */
    POST_002(HttpStatus.BAD_REQUEST, "첨부할 수 없는 개념 카드입니다."),
    /** 없는 댓글이거나 경로의 글에 속하지 않는 댓글 (F-18 AC9). */
    POST_003(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."),
    /** 남의 댓글 수정·삭제 (F-18 AC9). 글 작성자여도 같고, 형식 검증(400)보다 먼저 판단한다. */
    POST_004(HttpStatus.FORBIDDEN, "본인이 쓴 댓글만 수정·삭제할 수 있습니다."),
    /** 내 글·댓글 신고 (WP-13b AC23). */
    POST_005(HttpStatus.BAD_REQUEST, "본인 글·댓글은 신고할 수 없습니다."),

    // ── TEAM (B F-20) ──
    /** 없는 팀, 내가 멤버가 아닌 팀. 남의 팀은 존재 여부를 드러내지 않는다 (F-20a AC4). */
    TEAM_404(HttpStatus.NOT_FOUND, "팀을 찾을 수 없습니다."),
    /** 팀원이 수정·삭제·재발급·내보내기 (F-20a AC7~AC9). 형식 검증(400)보다 먼저 판단한다. */
    TEAM_403(HttpStatus.FORBIDDEN, "팀장만 할 수 있습니다."),
    /** 없는 코드, 재발급·삭제로 무효가 된 코드 (F-20a AC5). */
    TEAM_001(HttpStatus.NOT_FOUND, "유효하지 않은 초대 코드입니다."),
    /** 이미 멤버인 팀에 가입 (F-20a AC5). */
    TEAM_409(HttpStatus.CONFLICT, "이미 가입한 팀입니다."),
    /** 10명인 팀에 가입 (F-20a AC6). */
    TEAM_002(HttpStatus.CONFLICT, "팀 인원이 가득 찼습니다. (최대 10명)"),
    /** 5개 팀에 속한 회원의 생성·가입 (F-20a AC6). TEAM_002보다 먼저 본다. */
    TEAM_003(HttpStatus.CONFLICT, "더 이상 팀에 속할 수 없습니다. (최대 5개)"),
    /** 내보내거나 팀장을 넘길 대상이 그 팀 멤버가 아님 (F-20a AC8, WP-3 AC12). */
    TEAM_005(HttpStatus.NOT_FOUND, "팀원을 찾을 수 없습니다."),
    /** 그 팀에 공유되지 않은 분석, soft delete된 공유 분석 (F-20b AC4·AC7). */
    TEAM_006(HttpStatus.NOT_FOUND, "팀에 공유된 분석을 찾을 수 없습니다."),
    /** 같은 팀에 같은 분석을 다시 공유 (F-20b AC2). */
    TEAM_007(HttpStatus.CONFLICT, "이미 팀에 공유한 분석입니다."),
    /** 공유 분석이 10개인 팀에 공유 (F-20b AC2). soft delete된 분석은 세지 않는다. */
    TEAM_008(HttpStatus.CONFLICT, "팀에 공유할 수 있는 분석은 최대 10개입니다."),
    /** DONE이 아니거나 퀴즈가 없는 내 분석을 공유 (F-20b AC2). */
    TEAM_009(HttpStatus.CONFLICT, "퀴즈가 있는 완료된 분석만 공유할 수 있습니다."),
    /** 공유한 사람도 팀장도 아닌 팀원이 공유 해제 (F-20b AC4). */
    TEAM_010(HttpStatus.FORBIDDEN, "공유한 사람이나 팀장만 해제할 수 있습니다."),
    /** 같은 분석에 종료일이 오늘 이후인 목표가 있는데 또 만듦 (F-20c AC3). */
    TEAM_011(HttpStatus.CONFLICT, "이 분석에는 이미 예정되거나 진행 중인 팀 목표가 있습니다."),
    /** 목표가 20개인 팀에 만듦 (F-20c AC3). soft delete된 분석의 목표는 세지 않는다. */
    TEAM_012(HttpStatus.CONFLICT, "팀 목표는 최대 20개입니다. 종료된 목표를 지워 주세요."),
    /** 없는 목표, 다른 팀의 목표, soft delete된 분석의 목표 (F-20c AC7). */
    TEAM_013(HttpStatus.NOT_FOUND, "팀 목표를 찾을 수 없습니다."),
    /** 같은 정규화 주소가 이미 팀 프로젝트로 등록됨 (T-1a AC2). */
    TEAM_014(HttpStatus.CONFLICT, "이미 팀에 등록한 저장소입니다."),
    /** 팀 프로젝트가 3개인 팀에 등록 (T-1a AC2). TEAM_014보다 뒤에 본다. */
    TEAM_015(HttpStatus.CONFLICT, "팀 프로젝트는 최대 3개까지 등록할 수 있습니다."),
    /** 없는 팀 프로젝트, 다른 팀의 팀 프로젝트 (T-1a AC4·AC6·AC8). */
    TEAM_016(HttpStatus.NOT_FOUND, "팀 프로젝트를 찾을 수 없습니다."),
    /** 만료된 팀 초대 코드로 가입 (WP-3 AC26, J6). */
    TEAM_017(HttpStatus.BAD_REQUEST, "만료된 초대 코드입니다. 팀장에게 새 코드를 받으세요."),
    /** 공유한 사람이 아닌 멤버(팀장 포함)가 내용 공개를 바꿈 (WP-10 AC18). */
    TEAM_018(HttpStatus.FORBIDDEN, "공유한 사람만 내용 공개를 바꿀 수 있습니다."),
    /** 그 팀에서 답을 기다리는 내 질문이 이미 10개 (WP-10 AC22). */
    TEAM_019(HttpStatus.CONFLICT, "답을 기다리는 질문은 최대 10개입니다."),
    /** 받은 사람이 아닌 멤버가 답함 (WP-10 AC23). */
    TEAM_020(HttpStatus.FORBIDDEN, "받은 사람만 답할 수 있습니다."),
    /** 없는 질문이거나 다른 팀의 질문 (WP-10 AC23·AC24). */
    TEAM_021(HttpStatus.NOT_FOUND, "질문을 찾을 수 없습니다."),
    /** 보낸 사람이 아닌 멤버가 지움 (WP-10 AC24). */
    TEAM_022(HttpStatus.FORBIDDEN, "보낸 사람만 지울 수 있습니다."),
    /** 공개 수준이 DETAIL이 아닌 남의 상세 현황 (WP-10 AC27). */
    TEAM_023(HttpStatus.FORBIDDEN, "이 팀원은 자세한 현황을 공개하지 않았어요."),
    /** 남의 개인 레이더 (FR-1h AC90). */
    TEAM_024(HttpStatus.FORBIDDEN, "레이더는 본인만 볼 수 있어요."),
    /** 내 분석 연결을 켜지 않은 팀 프로젝트에 GitHub 아이디 입력 (FR-1h AC98). */
    TEAM_025(HttpStatus.CONFLICT, "먼저 이 팀 프로젝트에 내 분석 연결을 켜 주세요."),
    /** GitHub 저장소가 아니거나 핵심 파일(흐름 단계 파일)이 없어 만든 사람을 불러올 수 없음 (FR-1h AC93·AC94). */
    TEAM_026(HttpStatus.CONFLICT, "만든 사람을 자동으로 불러올 수 없는 저장소예요. 직접 지정해 주세요."),
    /** GitHub 호출 한도(시간당, 토큰이 없으면 60회)를 넘기거나 GitHub 오류 (FR-1h AC94). */
    TEAM_027(HttpStatus.SERVICE_UNAVAILABLE, "GitHub에서 만든 사람을 불러오지 못했어요. 잠시 뒤 다시 하거나 직접 지정해 주세요."),

    // ── NOTIFICATION (B NT-1) ──
    /** 없는 알림이거나 남의 알림. 둘을 구분하지 않는다 (NT-1 AC5). */
    NOTIFICATION_404(HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다."),

    // ── LLM (A) ──
    /**
     * 비상 스위치(llm.disabled)나 서비스 전체 하루 토큰 예산(llm.budget.daily-tokens, AX-1)으로 AI 요청 접수 거절 (WP-2
     * AC21, A7).
     */
    LLM_001(HttpStatus.SERVICE_UNAVAILABLE, "AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요."),
    /** 개요 응답이 1회 재시도 후에도 스키마 위반. 파이프라인 FAILED 사유다 (F-06 AC5). */
    LLM_502(HttpStatus.BAD_GATEWAY, "AI 응답 형식이 올바르지 않아 설명을 만들지 못했습니다. 다시 요청해 주세요."),
    /** 설정된 LLM이 폴백까지 모두 응답하지 못함. 호출자는 파이프라인 단계를 FAILED로 표시한다 (F-00). */
    LLM_503(HttpStatus.SERVICE_UNAVAILABLE, "AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요."),

    // ── CHALLENGE (A F-24·F-25) ──
    /** 없는 챌린지의 조회·수정·삭제 (F-24 AC5·AC6·AC8). */
    CHALLENGE_404(HttpStatus.NOT_FOUND, "챌린지를 찾을 수 없습니다."),
    /** 시작한(진행 중·종료) 챌린지의 목표 유형·목표값·시작일 변경 (F-24 AC7). 참여자의 달성도 기준을 지킨다. */
    CHALLENGE_001(HttpStatus.CONFLICT, "이미 시작한 챌린지는 목표와 시작일을 바꿀 수 없습니다."),
    /** 종료된 챌린지의 참여·취소 (F-25 AC3·AC9). */
    CHALLENGE_002(HttpStatus.CONFLICT, "종료된 챌린지는 참여하거나 취소할 수 없습니다."),
    /** 달성한 챌린지의 참여 취소 (F-25 AC9). */
    CHALLENGE_003(HttpStatus.CONFLICT, "달성한 챌린지는 참여를 취소할 수 없습니다."),
    ;

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}
