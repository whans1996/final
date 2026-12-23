# REST API 명세 — 왜이코드

> **자동 생성 문서다. 손으로 고치지 않는다.** 다시 만들기: `node scripts/export-api-doc.mjs` (주간 `/progress`와 제출 전).
> **정본은 Swagger**다. 실행 중이면 http://localhost:8080/swagger-ui/index.html, 파일은 [`docs/api/openapi.json`](../api/openapi.json) (테스트 `OpenApiExportTest`가 생성, CI가 코드와 일치 여부 검사).
> WayCode API v1 · 엔드포인트 264개 · 스키마 454개

## 공통 규칙

- 응답·에러 형식, 에러 코드 체계, 페이지네이션, 인증 헤더: [`docs/conventions.md`](../conventions.md)
- 인증: `Authorization: Bearer <accessToken>` (Swagger의 Authorize 버튼에 Access 토큰 입력)
- 권한: **공개**는 토큰 없이, **로그인**은 Access 토큰, **ADMIN**은 관리자 계정 토큰이 필요하다. 에러 응답의 괄호 안이 에러 코드다

## 엔드포인트 목록

### 복습 계획

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/review-plans | 복습 계획 조회 | 로그인 |
| `POST` | /api/review-plans | 복습 계획 직접 추가 | 로그인 |
| `POST` | /api/review-plans/bulk | 복습 여러 장 담기 | 로그인 |
| `POST` | /api/review-plans/ncs-units/{code} | 능력단위로 복습 담기 | 로그인 |
| `GET` | /api/review-plans/today | 오늘 복습 | 로그인 |
| `PATCH` | /api/review-plans/{id} | 복습 완료·되돌림·날짜 바꾸기 | 로그인 |
| `DELETE` | /api/review-plans/{id} | 복습 계획 삭제 | 로그인 |
| `POST` | /api/review-plans/{id}/grade | 복습 평가 | 로그인 |
| `DELETE` | /api/review-plans/{id}/grade | 복습 평가 되돌리기 | 로그인 |
| `GET` | /api/review-plans/{id}/grade-preview | 복습 평가 미리보기 | 로그인 |

### 회원

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/jobs | 직무 목록 | 공개 |
| `GET` | /api/jobs/{code}/postings | 직무별 공채속보 | 로그인 |
| `GET` | /api/users/me | 내 프로필 조회 | 로그인 |
| `PATCH` | /api/users/me | 내 프로필 수정 | 로그인 |
| `DELETE` | /api/users/me | 회원 탈퇴 | 로그인 |
| `GET` | /api/users/me/career-goal | 내 취업 목표 | 로그인 |
| `PUT` | /api/users/me/career-goal | 내 취업 목표 저장 | 로그인 |
| `DELETE` | /api/users/me/career-goal | 채용 공고 지우기 | 로그인 |
| `GET` | /api/users/me/career-readiness | 목표 직무 준비도 | 로그인 |
| `GET` | /api/users/me/interview-readiness | 내 프로젝트별 설명 준비도 | 로그인 |
| `GET` | /api/users/me/job-map | 내 직무 역량 지도 | 로그인 |
| `GET` | /api/users/me/job-recommendations | 직무 추천 | 로그인 |
| `GET` | /api/users/me/learning-calendar | 내 학습 달력·연속 학습 | 로그인 |
| `GET` | /api/users/me/learning-heatmap | 최근 N주 학습 히트맵 | 로그인 |
| `GET` | /api/users/me/learning-summary | 내 학습 현황·이어서 학습 | 로그인 |
| `GET` | /api/users/me/ncs-progress | 내 능력단위별 학습 진척 | 로그인 |
| `GET` | /api/users/me/notification-settings | 내 알림 설정 | 로그인 |
| `PUT` | /api/users/me/notification-settings | 알림 종류 켜기·끄기 | 로그인 |
| `GET` | /api/users/me/onboarding | 내 첫 안내 기록 | 로그인 |
| `PUT` | /api/users/me/onboarding | 내 첫 안내 기록 바꾸기 | 로그인 |
| `GET` | /api/users/recommendations | 추천 회원 | 로그인 |
| `GET` | /api/users/search | 회원 검색 | 로그인 |
| `GET` | /api/users/{id} | 공개 프로필 조회 | 공개 |
| `GET` | /api/users/{id}/stats | 학습 통계 | 공개 |

### 커뮤니티

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/posts | 게시글 목록·검색 | 공개 |
| `POST` | /api/posts | 게시글 작성 | 로그인 |
| `GET` | /api/posts/{postId} | 게시글 상세 | 공개 |
| `PUT` | /api/posts/{postId} | 게시글 수정 | 로그인 |
| `DELETE` | /api/posts/{postId} | 게시글 삭제 | ADMIN |
| `GET` | /api/posts/{postId}/comments | 댓글 목록 | 공개 |
| `POST` | /api/posts/{postId}/comments | 댓글 작성 | 로그인 |
| `PUT` | /api/posts/{postId}/comments/{commentId} | 댓글 수정 | 로그인 |
| `DELETE` | /api/posts/{postId}/comments/{commentId} | 댓글 삭제 | ADMIN |
| `POST` | /api/posts/{postId}/comments/{commentId}/reports | 댓글 신고 | 로그인 |
| `POST` | /api/posts/{postId}/reports | 글 신고 | 로그인 |

### 알림

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/notifications | 내 알림 목록 | 로그인 |
| `PATCH` | /api/notifications/read-all | 모두 읽음 | 로그인 |
| `GET` | /api/notifications/unread-count | 안 읽은 알림 수 | 로그인 |
| `PATCH` | /api/notifications/{id}/read | 알림 읽음 | 로그인 |

### 분석

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/analyses | 내 분석 목록·검색 | 로그인 |
| `POST` | /api/analyses | 분석 요청 (ZIP·저장소 URL) | 로그인 |
| `GET` | /api/analyses/estimate | 분석 예상 소요 시간 | 로그인 |
| `GET` | /api/analyses/{id} | 분석 상세 | 공개 |
| `PATCH` | /api/analyses/{id} | 분석 제목·메모 수정 | 로그인 |
| `DELETE` | /api/analyses/{id} | 분석 삭제 | 로그인 |
| `POST` | /api/analyses/{id}/cancel | 분석 취소 | 로그인 |
| `GET` | /api/analyses/{id}/changes | 이번 버전에서 바뀐 부분 | 로그인 |
| `GET` | /api/analyses/{id}/changes/diff | 바뀐 파일 줄 차이 | 로그인 |
| `GET` | /api/analyses/{id}/concepts | 분석의 개념 카드 | 공개 |
| `POST` | /api/analyses/{id}/concepts | 카드 직접 연결 | 로그인 |
| `POST` | /api/analyses/{id}/concepts/extract | 개념 다시 뽑기 | 로그인 |
| `PATCH` | /api/analyses/{id}/concepts/{conceptId} | 개념 연결 숨기기·되살리기 | 로그인 |
| `GET` | /api/analyses/{id}/conversations | 내 코드 질문 대화 목록 | 로그인 |
| `GET` | /api/analyses/{id}/conversations/{conversationId} | 코드 질문 대화 하나 | 로그인 |
| `DELETE` | /api/analyses/{id}/conversations/{conversationId} | 코드 질문 대화 삭제 | 로그인 |
| `GET` | /api/analyses/{id}/cover-letters | 자소서 확인 기록 | 로그인 |
| `POST` | /api/analyses/{id}/cover-letters | 자소서 검증 요청 | 로그인 |
| `GET` | /api/analyses/{id}/excluded-files | 인덱스에서 뺀 파일 목록 | 로그인 |
| `PUT` | /api/analyses/{id}/explanation-notes | 설명 문단 고치기·메모 | 로그인 |
| `DELETE` | /api/analyses/{id}/explanation-notes | 설명 문단 고친 글·메모 지우기 | 로그인 |
| `POST` | /api/analyses/{id}/explanation-reports | 설명 문단 "틀렸어요" 신고 | 로그인 |
| `GET` | /api/analyses/{id}/explanations | 한 수준의 설명 | 공개 |
| `GET` | /api/analyses/{id}/export | 분석 Markdown 내보내기 | 로그인 |
| `GET` | /api/analyses/{id}/files | 분석 파일 목록 | 공개 |
| `GET` | /api/analyses/{id}/files/{fileId} | 분석 파일 하나 | 공개 |
| `PATCH` | /api/analyses/{id}/files/{fileId} | 분석 파일 넣기·빼기 | 로그인 |
| `GET` | /api/analyses/{id}/files/{fileId}/digest | 파일 간단 해설 | 공개 |
| `POST` | /api/analyses/{id}/files/{fileId}/explanation | 파일 설명 요청 (요청 시 설명) | 로그인 |
| `GET` | /api/analyses/{id}/files/{fileId}/self-explanations | 파일 단위 내 설명 목록 | 로그인 |
| `POST` | /api/analyses/{id}/files/{fileId}/self-explanations | 파일 단위 내 말로 설명 요청 | 로그인 |
| `GET` | /api/analyses/{id}/files/{fileId}/symbols | 파일 메서드 목록 | 공개 |
| `GET` | /api/analyses/{id}/flow-units | 흐름 단원 목록 | 공개 |
| `POST` | /api/analyses/{id}/flow-units | 흐름 단원 만들기 | 로그인 |
| `POST` | /api/analyses/{id}/flow-units/custom | 선택 단원 만들기 | 로그인 |
| `GET` | /api/analyses/{id}/flow-units/{unitId} | 흐름 단원 상세 | 공개 |
| `PUT` | /api/analyses/{id}/flow-units/{unitId}/read | 흐름 따라 읽음 표시 | 로그인 |
| `GET` | /api/analyses/{id}/flow-units/{unitId}/self-explanations | 흐름 내 말로 설명 목록 | 로그인 |
| `POST` | /api/analyses/{id}/flow-units/{unitId}/self-explanations | 흐름 내 말로 설명 요청 | 로그인 |
| `POST` | /api/analyses/{id}/flow-units/{unitId}/transcriptions | 흐름 내 말로 설명 받아쓰기 | 로그인 |
| `GET` | /api/analyses/{id}/flows | 실행 흐름 목록 | 공개 |
| `POST` | /api/analyses/{id}/flows | 실행 흐름 요청 | 로그인 |
| `DELETE` | /api/analyses/{id}/flows/{flowId} | 실행 흐름 삭제 | 로그인 |
| `GET` | /api/analyses/{id}/full-run | 모든 파일 해설 진행 | 공개 |
| `POST` | /api/analyses/{id}/full-run | 모든 파일 해설 켜기·빠진 것 다시 채우기 | 로그인 |
| `GET` | /api/analyses/{id}/interview | 면접 예상 질문 조회 | 로그인 |
| `POST` | /api/analyses/{id}/interview | 면접 예상 질문 요청 | 로그인 |
| `GET` | /api/analyses/{id}/interview/archives | 지난 면접 질문 묶음 조회 | 로그인 |
| `GET` | /api/analyses/{id}/job-focus | 분석의 직무별 강조 | 공개 |
| `GET` | /api/analyses/{id}/journey | 학습 길 진행 | 로그인 |
| `PUT` | /api/analyses/{id}/journey/files/{fileId} | 파일 읽음 표시 | 로그인 |
| `PUT` | /api/analyses/{id}/journey/tour | 지도 투어 완료 | 로그인 |
| `GET` | /api/analyses/{id}/learning-path | 분석의 학습 경로 | 공개 |
| `GET` | /api/analyses/{id}/levels | 분석의 수준별 설명 상태 | 공개 |
| `POST` | /api/analyses/{id}/levels/{level} | 다른 수준 설명 요청 (수준 전환) | 로그인 |
| `DELETE` | /api/analyses/{id}/levels/{level} | 수준 설명 작업 취소 | 로그인 |
| `GET` | /api/analyses/{id}/map | 분석 지도 (층 → 모듈 → 파일) | 공개 |
| `GET` | /api/analyses/{id}/pitch | 프로젝트 소개 자료 조회 | 로그인 |
| `POST` | /api/analyses/{id}/pitch | 프로젝트 소개 자료 요청 | 로그인 |
| `PUT` | /api/analyses/{id}/pitch/script | 소개 스크립트 고치기 | 로그인 |
| `DELETE` | /api/analyses/{id}/pitch/script | 고친 소개 스크립트 지우기 | 로그인 |
| `GET` | /api/analyses/{id}/portfolio | 포트폴리오 Markdown 내보내기 | 로그인 |
| `GET` | /api/analyses/{id}/portfolio.md | 포트폴리오 Markdown 내보내기 | 로그인 |
| `GET` | /api/analyses/{id}/practice-tasks | 실무 수준으로 고쳐 보기 과제 | 로그인 |
| `GET` | /api/analyses/{id}/questions | 내 코드 질문 목록 | 로그인 |
| `POST` | /api/analyses/{id}/questions | 코드 질문하기 | 로그인 |
| `POST` | /api/analyses/{id}/rerun | 실패한 저장소 분석 재실행 | 로그인 |
| `GET` | /api/analyses/{id}/routes | 모든 요청 경로 | 공개 |
| `GET` | /api/analyses/{id}/search | 분석 안 코드 검색 | 공개 |
| `GET` | /api/analyses/{id}/share-links | 비밀 링크 목록 | 로그인 |
| `POST` | /api/analyses/{id}/share-links | 비밀 링크 만들기 | 로그인 |
| `DELETE` | /api/analyses/{id}/share-links/{linkId} | 비밀 링크 취소 | 로그인 |
| `GET` | /api/analyses/{id}/status | 분석 진행 상태 | 로그인 |
| `GET` | /api/analyses/{id}/structure | 구조 그래프 | 공개 |
| `PATCH` | /api/analyses/{id}/visibility | 분석 공개 설정 | 로그인 |
| `GET` | /api/analyses/{id}/visibility/preview | 공개 전 미리보기 | 로그인 |
| `GET` | /api/cover-letters/{id} | 자소서 검증 결과 | 로그인 |
| `DELETE` | /api/cover-letters/{id} | 자소서 검증 지우기 | 로그인 |
| `POST` | /api/cover-letters/{id}/interview-questions | 자소서로 면접 질문 만들기 | 로그인 |
| `DELETE` | /api/cover-letters/{id}/original | 자소서 원문 지우기 | 로그인 |
| `POST` | /api/cover-letters/{id}/review | 자소서 카드를 면접 전 복습에 추가 | 로그인 |
| `GET` | /api/interview-answers/{answerId} | 면접 답·피드백 조회 | 로그인 |
| `POST` | /api/interview-answers/{answerId}/retry | 면접 답 피드백 다시 시도 | 로그인 |
| `POST` | /api/interview-questions/{questionId}/answers | 면접 답 보내기 | 로그인 |
| `POST` | /api/interview-questions/{questionId}/transcriptions | 면접 음성 답 받아쓰기 | 로그인 |
| `GET` | /api/projects | 내 프로젝트 목록 | 로그인 |
| `GET` | /api/projects/{id} | 프로젝트 상세 | 로그인 |
| `PATCH` | /api/projects/{id} | 프로젝트 이름 바꾸기 | 로그인 |
| `DELETE` | /api/projects/{id} | 프로젝트 삭제 | 로그인 |
| `GET` | /api/projects/{id}/latest-commit | 새 커밋 배지 | 로그인 |
| `POST` | /api/projects/{id}/merge | 프로젝트 합치기 | 로그인 |
| `GET` | /api/public-analyses | 공개 분석 목록 | 공개 |
| `GET` | /api/share-links/current | 비밀 링크 확인 | 공개 |
| `GET` | /api/users/me/ai-usage | 오늘 AI 사용량 | 로그인 |

### 공유 미리보기

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/og/analyses/{id} | 공개 분석 OG HTML | 공개 |
| `GET` | /api/og/site | 사이트 기본 OG HTML | 공개 |
| `GET` | /api/og/users/{id} | 프로필 OG HTML | 공개 |

### 피드

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/feed | 내 피드 | 로그인 |

### 팔로우

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/users/{id}/follow | 팔로우 상태 | 공개 |
| `POST` | /api/users/{id}/follow | 팔로우 | 로그인 |
| `DELETE` | /api/users/{id}/follow | 언팔로우 | 로그인 |
| `GET` | /api/users/{id}/followers | 팔로워 목록 | 공개 |
| `GET` | /api/users/{id}/followings | 팔로잉 목록 | 공개 |

### 개념 카드

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/concept-tracks | 개념 카드 트랙 목록 | 공개 |
| `GET` | /api/concept-tracks/{key} | 개념 카드 트랙 상세 | 공개 |
| `GET` | /api/concepts | 개념 카드 목록·검색 | 공개 |
| `GET` | /api/concepts/{conceptId}/check | 카드 확인 문항 | 공개 |
| `GET` | /api/concepts/{conceptId}/note | 내 카드 메모 | 로그인 |
| `PUT` | /api/concepts/{conceptId}/note | 내 카드 메모 저장 | 로그인 |
| `DELETE` | /api/concepts/{conceptId}/note | 내 카드 메모 삭제 | 로그인 |
| `GET` | /api/concepts/{conceptId}/reviews | 카드 리뷰 목록 | 공개 |
| `POST` | /api/concepts/{conceptId}/reviews | 리뷰 작성 | 로그인 |
| `GET` | /api/concepts/{conceptId}/reviews/me | 내 리뷰 조회 | 로그인 |
| `PUT` | /api/concepts/{conceptId}/reviews/me | 내 리뷰 수정 | 로그인 |
| `DELETE` | /api/concepts/{conceptId}/reviews/me | 내 리뷰 삭제 | 로그인 |
| `POST` | /api/concepts/{conceptId}/wish | 카드 찜 | 로그인 |
| `DELETE` | /api/concepts/{conceptId}/wish | 카드 찜 해제 | 로그인 |
| `GET` | /api/concepts/{id} | 개념 카드 상세 | 공개 |
| `GET` | /api/concepts/{id}/my-questions | 내 문항 목록 | 로그인 |
| `POST` | /api/concepts/{id}/my-questions | 내 문항 만들기 | 로그인 |
| `PUT` | /api/concepts/{id}/my-questions/{qid} | 내 문항 고치기 | 로그인 |
| `DELETE` | /api/concepts/{id}/my-questions/{qid} | 내 문항 지우기 | 로그인 |
| `GET` | /api/concepts/{id}/self-explanations | 그 카드의 내 설명 목록 | 로그인 |
| `POST` | /api/concepts/{id}/self-explanations | 내 말로 설명하기 요청 | 로그인 |
| `GET` | /api/ncs-units | NCS 능력단위 목록 | 공개 |
| `GET` | /api/ncs-units/{code} | NCS 능력단위 상세 | 공개 |
| `GET` | /api/self-explanations/{id} | 내 설명 보기 | 로그인 |
| `DELETE` | /api/self-explanations/{id} | 내 설명 지우기 | 로그인 |
| `GET` | /api/users/{userId}/wishes | 회원의 찜 목록 | 공개 |

### 인증

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `POST` | /api/auth/login | 로그인 | 공개 |
| `POST` | /api/auth/logout | 로그아웃 | 공개 |
| `POST` | /api/auth/logout-all | 모든 기기에서 로그아웃 | 로그인 |
| `POST` | /api/auth/password | 비밀번호 변경 | 로그인 |
| `POST` | /api/auth/refresh | 토큰 재발급 | 공개 |
| `POST` | /api/auth/signup | 회원가입 | 공개 |
| `GET` | /api/auth/signup-options | 가입 화면 설정 | 공개 |

### 뉴스

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/news | 개발 뉴스 목록 | 로그인 |

### 팀

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `POST` | /api/teams | 팀 만들기 | 로그인 |
| `POST` | /api/teams/join | 초대 코드로 가입 | 로그인 |
| `GET` | /api/teams/{id} | 팀 상세 | 로그인 |
| `PUT` | /api/teams/{id} | 팀 정보 수정 (팀장) | 로그인 |
| `DELETE` | /api/teams/{id} | 팀 삭제 (팀장) | 로그인 |
| `GET` | /api/teams/{id}/analyses | 팀 공유 분석 목록 | 로그인 |
| `POST` | /api/teams/{id}/analyses | 팀에 분석 공유 | 로그인 |
| `PUT` | /api/teams/{id}/analyses/{analysisId} | 팀 공유 분석 내용 공개 바꾸기 | 로그인 |
| `DELETE` | /api/teams/{id}/analyses/{analysisId} | 팀 분석 공유 해제 (공유한 사람·팀장) | 로그인 |
| `GET` | /api/teams/{id}/analyses/{analysisId}/understanding | 팀 이해도 (모듈별·멤버별) | 로그인 |
| `GET` | /api/teams/{id}/challenges | 팀 목표 목록 | 로그인 |
| `POST` | /api/teams/{id}/challenges | 팀 목표 만들기 (팀장) | 로그인 |
| `DELETE` | /api/teams/{id}/challenges/{challengeId} | 팀 목표 삭제 (팀장) | 로그인 |
| `POST` | /api/teams/{id}/invite-code | 초대 코드 재발급 (팀장) | 로그인 |
| `PUT` | /api/teams/{id}/me/share-detail | 자세히 공유 켜기·끄기 | 로그인 |
| `DELETE` | /api/teams/{id}/members/me | 팀 떠나기 | 로그인 |
| `PUT` | /api/teams/{id}/members/me/share-level | 내 팀 공개 수준 바꾸기 | 로그인 |
| `DELETE` | /api/teams/{id}/members/{userId} | 멤버 내보내기 (팀장) | 로그인 |
| `GET` | /api/teams/{id}/members/{userId}/status | 팀원 상세 현황 (서랍) | 로그인 |
| `PUT` | /api/teams/{id}/owner | 팀장 넘기기 (팀장) | 로그인 |
| `GET` | /api/teams/{id}/peer-questions | 받은·보낸 질문 | 로그인 |
| `POST` | /api/teams/{id}/peer-questions | 팀원에게 질문 보내기 | 로그인 |
| `DELETE` | /api/teams/{id}/peer-questions/{questionId} | 보낸 질문 지우기 | 로그인 |
| `PUT` | /api/teams/{id}/peer-questions/{questionId}/answer | 받은 질문에 답하기 | 로그인 |
| `GET` | /api/teams/{id}/projects | 팀 프로젝트 목록 | 로그인 |
| `POST` | /api/teams/{id}/projects | 팀 프로젝트 등록 (팀장) | 로그인 |
| `GET` | /api/teams/{id}/projects/{projectId} | 팀 프로젝트 상세·레이어별 이해도 | 로그인 |
| `DELETE` | /api/teams/{id}/projects/{projectId} | 팀 프로젝트 삭제 (팀장) | 로그인 |
| `GET` | /api/teams/{id}/projects/{projectId}/authors | 작성 × 이해 지도 | 로그인 |
| `PUT` | /api/teams/{id}/projects/{projectId}/authors | 만든 사람 확인·수정 저장 | 로그인 |
| `POST` | /api/teams/{id}/projects/{projectId}/authors/sync | 만든 사람 불러오기 (GitHub) | 로그인 |
| `GET` | /api/teams/{id}/projects/{projectId}/heatmap | 팀 프로젝트 모듈 × 영역 히트맵 | 로그인 |
| `PUT` | /api/teams/{id}/projects/{projectId}/me/github-login | 내 GitHub 아이디 저장 | 로그인 |
| `GET` | /api/teams/{id}/projects/{projectId}/me/radar | 내 레이더 (본인만) | 로그인 |
| `GET` | /api/teams/{id}/projects/{projectId}/members/{userId}/radar | 팀원 레이더 (본인 것만 허용) | 로그인 |
| `PUT` | /api/teams/{id}/projects/{projectId}/ownership | 내 담당 폴더 바꾸기 | 로그인 |
| `PUT` | /api/teams/{id}/projects/{projectId}/participation | 내 분석 연결 켜기 | 로그인 |
| `DELETE` | /api/teams/{id}/projects/{projectId}/participation | 내 분석 연결 끄기 | 로그인 |
| `GET` | /api/teams/{id}/status | 팀 현황 | 로그인 |
| `GET` | /api/users/me/teams | 내 팀 목록 | 로그인 |

### 관리자

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/admin/challenges | 관리자 챌린지 목록 | ADMIN |
| `POST` | /api/admin/challenges | 챌린지 등록 | ADMIN |
| `GET` | /api/admin/challenges/{id} | 관리자 챌린지 상세 | ADMIN |
| `PUT` | /api/admin/challenges/{id} | 챌린지 수정 | ADMIN |
| `DELETE` | /api/admin/challenges/{id} | 챌린지 삭제 | ADMIN |
| `GET` | /api/admin/community-reports | 커뮤니티 신고 대기열 | 로그인 |
| `DELETE` | /api/admin/community-reports | 커뮤니티 신고 무시 | 로그인 |
| `GET` | /api/admin/concepts | 관리자 카드 목록 | ADMIN |
| `POST` | /api/admin/concepts | 카드 생성 | ADMIN |
| `GET` | /api/admin/concepts/status-counts | 상태별 카드 수 | ADMIN |
| `GET` | /api/admin/concepts/{id} | 관리자 카드 상세 | ADMIN |
| `PUT` | /api/admin/concepts/{id} | 카드 수정·검수 | ADMIN |
| `DELETE` | /api/admin/concepts/{id} | 초안 삭제 | ADMIN |
| `GET` | /api/admin/explanation-reports/stats | 설명 신고·수준 지표 | 로그인 |
| `POST` | /api/admin/ncs-units/sync | NCS 능력단위 동기화 | ADMIN |
| `GET` | /api/admin/quiz-reports | 퀴즈 신고 목록 | 로그인 |
| `POST` | /api/admin/quiz-reports/{questionId}/accept | 퀴즈 신고 인정 | 로그인 |
| `POST` | /api/admin/quiz-reports/{questionId}/reject | 퀴즈 신고 기각 | 로그인 |
| `GET` | /api/admin/signup-invites | 가입 초대 코드 목록 | ADMIN |
| `POST` | /api/admin/signup-invites | 가입 초대 코드 만들기 | ADMIN |
| `DELETE` | /api/admin/signup-invites/{id} | 가입 초대 코드 취소 | ADMIN |

### 챌린지

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/challenges | 챌린지 목록 | 공개 |
| `GET` | /api/challenges/{id} | 챌린지 상세 | 공개 |
| `POST` | /api/challenges/{id}/participation | 챌린지 참여 | 로그인 |
| `DELETE` | /api/challenges/{id}/participation | 챌린지 참여 취소 | 로그인 |
| `GET` | /api/users/me/challenges | 내 챌린지 | 로그인 |
| `GET` | /api/users/{userId}/challenges | 회원의 참여 챌린지 | 공개 |

### 퀴즈

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/analyses/{id}/quiz | 분석의 퀴즈 조회 | 로그인 |
| `POST` | /api/analyses/{id}/quiz | 퀴즈 다시 만들기·문항 더 만들기 | 로그인 |
| `PATCH` | /api/analyses/{id}/quiz/questions/{questionId} | 퀴즈 문항 숨기기·다시 보이기 | 로그인 |
| `POST` | /api/quiz-questions/{questionId}/reports | 퀴즈 문항 "문항이 틀렸어요" 신고 | 로그인 |
| `GET` | /api/quizzes/{quizId}/attempts | 내 풀이 기록 목록 | 로그인 |
| `POST` | /api/quizzes/{quizId}/attempts | 퀴즈 풀이 제출·채점 | 로그인 |
| `GET` | /api/quizzes/{quizId}/attempts/{attemptId} | 내 풀이 상세 | 로그인 |
| `GET` | /api/users/me/wrong-notes | 내 오답 노트 | 로그인 |

### 샘플 체험

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/samples | 샘플 목록 | 공개 |
| `GET` | /api/samples/{analysisId}/quiz | 샘플 퀴즈 | 공개 |

### 추천

| 메서드 | URL | 요약 | 권한 |
|---|---|---|---|
| `GET` | /api/recommendations | 맞춤 추천 카드 조회 | 로그인 |

## 엔드포인트 상세

### 복습 계획

#### `GET` /api/review-plans

**복습 계획 조회** · 권한: 로그인

기간(from~to, 생략하면 오늘부터 7일) 안의 내 계획과, 기간과 상관없이 오늘 이전 날짜의 TODO(밀린 복습). 공개되지 않은 카드의 계획은 뺀다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `from` | query | 선택 | string | 기간 시작 (YYYY-MM-DD, to와 함께) | `2026-11-20` |
| `to` | query | 선택 | string | 기간 끝 (YYYY-MM-DD, from과 함께, from부터 30일 뒤까지) | `2026-11-26` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ReviewPlanListResponse](#reviewplanlistresponse) |
| 400 | 날짜 형식 오류, 한쪽만 줌, from > to, 31일 초과 (COMMON_400, details에 from·to) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `POST` /api/review-plans

**복습 계획 직접 추가** · 권한: 로그인

공개 카드를 planDate(생략하면 내일)의 TODO로 넣는다 (reason MANUAL). 한 카드의 TODO는 하나만 둔다.

**요청 본문** (`application/json`, 필수): [ReviewPlanCreateRequest](#reviewplancreaterequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 추가 성공 | [ReviewPlanItemResponse](#reviewplanitemresponse) |
| 400 | conceptId 없음·0 이하, planDate가 오늘 이전·오늘+365일 뒤 (COMMON_400, details에 필드) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드, 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |
| 409 | 그 카드의 TODO가 이미 있음, 같은 날짜의 계획이 있음 (REVIEW_PLAN_409) | [ErrorResponse](#errorresponse) |

#### `POST` /api/review-plans/bulk

**복습 여러 장 담기** · 권한: 로그인

고른 카드들을 내일부터 빈 날의 TODO(MANUAL)로 담는다. 이미 TODO가 있으면 그 날짜, 공개 카드가 아니면 NOT_PUBLISHED (WP-7 AC29).

**요청 본문** (`application/json`, 필수): [ReviewPlanBulkRequest](#reviewplanbulkrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 담기 결과 | [ReviewPlanBulkResponse](#reviewplanbulkresponse) |
| 400 | conceptIds 없음·빈 배열·50개 초과 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `POST` /api/review-plans/ncs-units/{code}

**능력단위로 복습 담기** · 권한: 로그인

NCS 능력단위에 연결된 공개 카드 중 학습함이 아니고 계획(그 카드의 TODO, 그 날짜의 계획)이 없는 카드를 내 수준 난이도 먼저, 그 안은 인기순으로 최대 5장 골라 그 날짜(생략하면 내일)의 TODO(reason NCS)로 넣는다. 건너뛴 수와 남은 수를 함께 준다. 다시 보내면 남은 카드를 이어서 담는다 (K-2b).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `code` | path | 필수 | string | - | - |

**요청 본문** (`application/json`, 선택): [NcsPlanAddRequest](#ncsplanaddrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 담기 완료 (담을 카드가 없으면 added가 빈 목록) | [NcsPlanAddResponse](#ncsplanaddresponse) |
| 400 | planDate가 오늘 이전이거나 오늘+365일 뒤 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료, 탈퇴한 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 능력단위 코드 (NCS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/review-plans/today

**오늘 복습** · 권한: 로그인

밀린 TODO와 오늘 TODO를 날짜·id 순으로. 카드는 내 수준 요약·본문, 평가별 다음 날짜를 함께 준다 (WP-7 AC9).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TodayReviewResponse](#todayreviewresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/review-plans/{id}

**복습 완료·되돌림·날짜 바꾸기** · 권한: 로그인

status: DONE이면 완료 시각을 지금으로, TODO면 완료 시각을 지운다. 이미 그 상태면 바꾸지 않는다. planDate: TODO 계획의 날짜만 바꾼다 (WP-7 AC7). 둘 중 하나만 보낸다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [ReviewPlanStatusRequest](#reviewplanstatusrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 변경 성공 | [ReviewPlanItemResponse](#reviewplanitemresponse) |
| 400 | status·planDate 둘 다 없음·둘 다 보냄, TODO·DONE이 아님, planDate가 오늘 이전·오늘+365일 뒤 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404) | [ErrorResponse](#errorresponse) |
| 409 | DONE→TODO인데 그 카드의 다른 TODO가 있음, 그 카드의 그날 계획이 이미 있음 (REVIEW_PLAN_409) / 완료한 계획의 날짜를 바꿈 (REVIEW_PLAN_002) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/review-plans/{id}

**복습 계획 삭제** · 권한: 로그인

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/review-plans/{id}/grade

**복습 평가** · 권한: 로그인

TODO 계획을 4버튼 평가로 완료하고 다음 회차 TODO를 만든다. 간격 1·3·7·14·30일, 다시=1일·어려움=유지·알았음=다음 단계·쉬움=두 단계, 목표일 이후면 그 전날로 (WP-7 AC1·AC2).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [ReviewGradeRequest](#reviewgraderequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 평가 성공 | [ReviewGradeResponse](#reviewgraderesponse) |
| 400 | grade 누락·목록 밖 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404) | [ErrorResponse](#errorresponse) |
| 409 | 이미 평가(완료)한 계획 (REVIEW_PLAN_002), 날짜가 아직 오지 않은 계획 (REVIEW_PLAN_003) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/review-plans/{id}/grade

**복습 평가 되돌리기** · 권한: 로그인

평가로 완료한 계획을 TODO로 돌리고 평가로 생긴 다음 회차 TODO를 지운다 (WP-7 AC4).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 되돌림 성공 (nextPlan은 null) | [ReviewGradeResponse](#reviewgraderesponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404) | [ErrorResponse](#errorresponse) |
| 409 | 평가로 끝낸 계획이 아니거나 다음 회차를 이미 평가함 (REVIEW_PLAN_002), 그 카드의 다른 TODO가 있음 (REVIEW_PLAN_409) | [ErrorResponse](#errorresponse) |

#### `GET` /api/review-plans/{id}/grade-preview

**복습 평가 미리보기** · 권한: 로그인

네 버튼(AGAIN·HARD·GOOD·EASY)의 다음 복습 날짜. 저장하지 않는다 (WP-7 AC3).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [GradePreviewResponse](#gradepreviewresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 계획, 다른 회원의 계획, 공개되지 않은 카드의 계획 (REVIEW_PLAN_404) | [ErrorResponse](#errorresponse) |

### 회원

#### `GET` /api/jobs

**직무 목록** · 권한: 공개

희망 직무로 고를 수 있는 6개 직무(NCS 세분류)를 고정 순서로 준다. 본선 능력단위 수, 환승역 수, 고용24 채용 검색 링크가 있다 (WP-8). 로그인하지 않아도 된다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [JobResponse](#jobresponse)[] |

#### `GET` /api/jobs/{code}/postings

**직무별 공채속보** · 권한: 로그인

고용24 공채속보(한국고용정보원, 공공누리 제4유형)에서 그 직무 직종의 마감 전 공고를 최대 5건 준다. 제목에 직무 키워드가 있는 공고를 먼저, 그 안에서 마감일 빠른 순 (#396). 받은 값을 고치지 않고 DB에 저장하지 않는다(직무별 메모리 캐시: 성공 1시간·실패 5분). 키가 없거나 조회가 실패하면 available=false와 검색 주소만 준다 (WP-8 H5).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `code` | path | 필수 | string | 직무 코드 | `DB` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 (실패해도 200, available=false) | [JobPostingsResponse](#jobpostingsresponse) |
| 400 | code가 6종 밖 (COMMON_400, details.code) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me

**내 프로필 조회** · 권한: 로그인

email·role을 포함한 내 정보를 준다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [MyProfileResponse](#myprofileresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/users/me

**내 프로필 수정** · 권한: 로그인

닉네임·소개·학습 수준·희망 직무(WP-8) 중 보낸 필드만 바꾼다. null·생략은 그대로, 소개·희망 직무를 빈 문자열로 보내면 지운다.

**요청 본문** (`application/json`, 필수): [UpdateProfileRequest](#updateprofilerequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 수정 성공. 수정된 내 프로필 | [MyProfileResponse](#myprofileresponse) |
| 400 | 검증 실패 (COMMON_400, details에 필드별 사유. 희망 직무가 6종 밖이면 details.desiredJob) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 409 | 다른 회원이 쓰는 닉네임 (USER_409, details.nickname) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/users/me

**회원 탈퇴** · 권한: 로그인

현재 비밀번호를 확인한 뒤 비활성화(WITHDRAWN)하고 이메일·닉네임·소개를 마스킹한다. 모든 기기의 Refresh 토큰과 팔로우 관계, 팀 멤버 정보(팀장인 팀은 삭제)를 지우고, 작성한 글·댓글·리뷰와 퀴즈 기록은 남긴다. 같은 이메일로 다시 가입할 수 있다.

**요청 본문** (`application/json`, 필수): [WithdrawRequest](#withdrawrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 탈퇴 성공 | - |
| 400 | 비밀번호 누락 (COMMON_400) 또는 불일치 (USER_001), details.password | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료·이미 탈퇴 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | demo 프로필의 시연 계정 (USER_003) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/career-goal

**내 취업 목표** · 권한: 로그인

희망 직무(채용 직무명)·뒤에서 매핑한 NCS 직무·목표 회사·채용 공고 본문·면접일(학습 목표의 면접일)을 준다. 정하지 않았으면 set=false다 (UX-7 AC81·AC82·AC84).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [CareerGoalResponse](#careergoalresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/users/me/career-goal

**내 취업 목표 저장** · 권한: 로그인

희망 직무·목표 회사(100자)·채용 공고 본문(5,000자)을 통째로 바꾼다. 회사·공고가 빈 값이면 지운다. 직무를 처음 정하거나 바꾸면 NCS 희망 직무도 매핑 값(백엔드·풀스택 → APP_SW, 프론트엔드 → UI_UX, 데이터 → DB, 아직 모름 → 지움)으로 바꾼다 (UX-7 AC81·AC82).

**요청 본문** (`application/json`, 필수): [CareerGoalRequest](#careergoalrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장 성공. 저장된 목표 | [CareerGoalResponse](#careergoalresponse) |
| 400 | 검증 실패 (COMMON_400, details.jobRole·company·postingText) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/users/me/career-goal

**채용 공고 지우기** · 권한: 로그인

목표 회사와 채용 공고 본문을 지운다. 희망 직무는 남는다. 목표가 없어도 200이다 (UX-7 AC82).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 지움. 남은 목표 | [CareerGoalResponse](#careergoalresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/career-readiness

**목표 직무 준비도** · 권한: 로그인

공고 본문에서 개념 카드 이름·별칭 사전으로 뽑은 키워드(AI 없음)와 직무 트랙 카드마다 내 상태(PROVEN 내 코드에 있음 · STUDIED 공부함 · TODO 아직)를 준다. 공고 본문 자체는 담지 않는다 (UX-7 AC83·AC86·AC87).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [CareerReadinessResponse](#careerreadinessresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/interview-readiness

**내 프로젝트별 설명 준비도** · 권한: 로그인

최근에 분석한 내 프로젝트 순으로, 프로젝트마다 가장 최근(미삭제) 분석의 지금 면접 질문 수·답한 질문 수·잘 답한(가장 최근 DONE 피드백이 GOOD) 질문 수를 준다. 질문을 만들지 않았으면 셋 다 0이다 (NU-3 AC17).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `limit` | query | 선택 | integer(int32) | 프로젝트 수 (1~10, 기본 3) (기본 `3`) | `3` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [InterviewReadinessResponse](#interviewreadinessresponse) |
| 400 | limit가 1~10 밖이거나 숫자가 아님 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/job-map

**내 직무 역량 지도** · 권한: 로그인

직무의 능력단위 전부(본선 = 그 NCS 세분류)와 환승역(다른 세분류에서 함께 쓰는 능력단위)마다 연결 공개 카드 수, 학습함·읽음 수, 오답 노트 문항 수, 진척, 상태를 준다. 만나지 않은 능력단위도 있다. job이 없으면 희망 직무로 보고, 둘 다 없으면 빈 지도다 (WP-8).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `job` | query | 선택 | string | 볼 직무 (APP_SW·DB·SECURITY·UI_UX·ARCHITECTURE·TEST). 없으면 희망 직무 | `DB` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [JobMapResponse](#jobmapresponse) |
| 400 | job이 6종 밖 (COMMON_400, details.job) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/job-recommendations

**직무 추천** · 권한: 로그인

6개 직무마다 학습함·읽음 카드 수와 내 완료 분석의 개념 수로 점수(학습함×2 + 읽음 + 내 코드 개념)를 내 높은 순으로 준다. 점수가 가장 높고 0보다 큰 직무 하나만 recommended다 (WP-8).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [JobRecommendationResponse](#jobrecommendationresponse)[] |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/learning-calendar

**내 학습 달력·연속 학습** · 권한: 로그인

그달의 가입일~오늘 하루마다 확인 수(퀴즈 답 + 복습 평가)와 상태(MET 목표 채움·FREEZE 쉬는 날·READ 미달이지만 카드를 읽음·NONE), 오늘 확인 수, 연속 학습, 이번 달 남은 쉬는 날, 기념(7일, FR-1g AC83)을 준다. 쉬는 날은 처음 목표를 채운 날 뒤의 지난 미달 날을 날짜순으로 달마다 2개까지 메운다 (WP-7 AC23·AC24).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `month` | query | 선택 | string | 달 yyyy-MM. 없으면 이번 달 | `2026-12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [LearningCalendarResponse](#learningcalendarresponse) |
| 400 | month 형식이 틀리거나 가입한 달 전·이번 달 뒤 (COMMON_400, details.month) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/learning-heatmap

**최근 N주 학습 히트맵** · 권한: 로그인

(weeks-1)주 전 월요일부터 오늘(KST)까지 퀴즈 답·복습 평가가 있는 날의 수를 날짜순으로 준다. 기록 없는 날은 빼고 보낸다. 대시보드 학습 히트맵이 쓴다 (AU-1 AC50).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `weeks` | query | 선택 | string | 주 수 1~26. 없으면 12 | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [LearningHeatmapResponse](#learningheatmapresponse) |
| 400 | weeks가 1~26 밖이거나 정수가 아님 (COMMON_400, details.weeks) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/learning-summary

**내 학습 현황·이어서 학습** · 권한: 로그인

학습함·읽음 공개 카드 수, 오답 노트 문항 수, 퀴즈 정답률과 아직 풀지 않은 내 분석 퀴즈(최신순 3개, 전체 수)를 준다. 학습함: 그 카드 문항이 지금 열 수 있는 퀴즈에 있으면 푼 문항의 마지막 답이 모두 정답, 없으면 복습 완료나 정답 기록. 읽음: 문항이 있는데 복습 체크만 함 (L-1c).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [LearningSummaryResponse](#learningsummaryresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/ncs-progress

**내 능력단위별 학습 진척** · 권한: 로그인

내가 만난(학습함·읽음·퀴즈 필요인 공개 카드가 있는) NCS 능력단위마다 연결 공개 카드 수, 학습함·읽음 수, 오답 노트 문항 수, 진척(학습함 ÷ 연결 카드, %)을 준다. 진척 낮은 순, 같으면 오답 많은 순, 같으면 코드 순 (K-2b).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [NcsProgressResponse](#ncsprogressresponse)[] |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/notification-settings

**내 알림 설정** · 권한: 로그인

모든 알림 종류와 받는지(기본 true)를 준다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [NotificationSettingsResponse](#notificationsettingsresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/users/me/notification-settings

**알림 종류 켜기·끄기** · 권한: 로그인

끄면 그 뒤로 그 종류 알림이 만들어지지 않는다. 이미 받은 알림은 그대로다. 바뀐 전체 목록을 준다.

**요청 본문** (`application/json`, 필수): [UpdateNotificationSettingRequest](#updatenotificationsettingrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 바뀜 | [NotificationSettingsResponse](#notificationsettingsresponse) |
| 400 | 모르는 종류·enabled 없음 (COMMON_400, details에 필드) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/onboarding

**내 첫 안내 기록** · 권한: 로그인

가입 직후 3질문을 마친 시각·내 프로젝트가 있나·본 말풍선 key를 준다. 아무것도 안 했으면 welcomeDoneAt·hasProject가 null, coachSeen이 빈 배열이다 (FR-1b AC19·AC21~AC23·AC26).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [UserOnboardingResponse](#useronboardingresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/users/me/onboarding

**내 첫 안내 기록 바꾸기** · 권한: 로그인

보낸 필드만 바꾼다. welcomeDone=true는 처음 시각을 지킨다(다시 묻지 않음, AC19). coachSeen은 새로 본 말풍선 key를 이미 본 것에 더하고, 빈 배열이면 "도움말 다시 보기"로 모두 지운다 (AC23).

**요청 본문** (`application/json`, 필수): [UserOnboardingRequest](#useronboardingrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장 성공. 저장된 기록 | [UserOnboardingResponse](#useronboardingresponse) |
| 400 | 검증 실패 (COMMON_400, details.coachSeen: key 형식·100개 넘음. 더한 뒤 100개를 넘어도) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/recommendations

**추천 회원** · 권한: 로그인

내 팔로잉이 팔로우한 사람(겹치는 수 많은 순)을 먼저, 모자라면 팔로워 많은 순(같으면 id 순) 회원으로 채워 최대 10명. 나·이미 팔로우한 사람·탈퇴 회원은 없고, 채우기에는 팔로워나 활동 기록이 있는 회원만 쓴다 (WP-13b AC18, #530).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PeopleRecommendationResponse](#peoplerecommendationresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/search

**회원 검색** · 권한: 로그인

닉네임에 q(앞뒤 공백 제거, 대소문자 무시, %·_는 글자 그대로)가 든 활동 회원을 닉네임 같음 → 앞 일치 → 포함 다음 id 순으로 준다. 나 자신·탈퇴 회원은 빠진다 (WP-13b AC17).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `q` | query | 선택 | string | 닉네임 검색어 (1~30자) | `스프링` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponsePersonResponse](#pageresponsepersonresponse) |
| 400 | q가 비었거나 30자 초과, 페이지 값 오류 (COMMON_400, details.q) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/{id}

**공개 프로필 조회** · 권한: 공개

로그인 없이 볼 수 있다. email·role은 주지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [UserProfileResponse](#userprofileresponse) |
| 404 | 없는 회원 또는 탈퇴 회원 (USER_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/{id}/stats

**학습 통계** · 권한: 공개

완료한 분석 수(삭제 제외. 본인이 아니면 공개 분석만, WP-1 AC21), 학습한 카드 수(퀴즈 정답 카드 ∪ 복습 완료 카드), 퀴즈 정답률(%, 풀이가 없으면 null). 로그인 없이 볼 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [UserStatsResponse](#userstatsresponse) |
| 404 | 없는 회원 또는 탈퇴 회원 (USER_404) | [ErrorResponse](#errorresponse) |

### 커뮤니티

#### `GET` /api/posts

**게시글 목록·검색** · 권한: 공개

게시판 구분 없이 또는 한 게시판의 글을 최신순(작성 시각 내림차순)으로 페이지 조회한다. keyword는 제목·본문 부분 일치. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `boardType` | query | 선택 | string: QNA · REVIEW · FREE | 게시판 (QNA: 코드 이해 Q&A, REVIEW: 학습 후기, FREE: 자유). 없으면 전체 | `QNA` |
| `keyword` | query | 선택 | string | 제목·본문 부분 일치 검색어 (trim 후 50자 이하, 대소문자 무시) (길이 0~50자) | `트랜잭션` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponsePostSummaryResponse](#pageresponsepostsummaryresponse) |
| 400 | 게시판·검색어·페이지 값 오류 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |

#### `POST` /api/posts

**게시글 작성** · 권한: 로그인

게시판·제목(앞뒤 공백 제외 1~100자)·본문(1~5000자)으로 글을 쓴다. 내 공개 DONE 분석이나 공개 개념 카드 중 하나를 첨부할 수 있다. 팔로워 피드용 POST 활동을 함께 남긴다.

**요청 본문** (`application/json`, 필수): [PostRequest](#postrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 작성 성공 | [PostIdResponse](#postidresponse) |
| 400 | 검증 실패 (COMMON_400, details에 필드별 사유. 첨부 둘 다는 details.conceptId) 또는 첨부할 수 없는 분석 (POST_001)·카드 (POST_002) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/posts/{postId}

**게시글 상세** · 권한: 공개

조회수를 1 올리고 글을 돌려준다(작성자 본인 조회는 세지 않는다. countView=false면 올리지 않는다). 비로그인도 쓸 수 있고, 유효한 토큰이 있으면 분석 첨부의 볼 수 있는지 판단(내 분석)에 쓴다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `42` |
| `countView` | query | 선택 | boolean | false면 조회수를 올리지 않고 지금 값을 돌려준다 (글 수정 화면이 글을 불러올 때, #209) (기본 `true`) | `true` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PostDetailResponse](#postdetailresponse) |
| 404 | 없는 글 (POST_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/posts/{postId}

**게시글 수정** · 권한: 로그인

내 글의 게시판·제목·본문·첨부를 보낸 값으로 통째로 바꾼다(첨부를 없애려면 둘 다 null). 조회수·작성 시각은 그대로다. 검증은 작성과 같고, 글 존재(404)·작성자(403)를 먼저 본다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `42` |

**요청 본문** (`application/json`, 필수): [PostRequest](#postrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 수정 성공 | [PostDetailResponse](#postdetailresponse) |
| 400 | 검증 실패 (COMMON_400) 또는 첨부할 수 없는 분석 (POST_001)·카드 (POST_002) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 남의 글 (POST_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 글 (POST_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/posts/{postId}

**게시글 삭제** · 권한: ADMIN

내 글과 그 댓글을 지운다. ADMIN은 남의 글도 지울 수 있다(수정은 못 한다). 글과 그 댓글의 신고도 함께 지워진다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `42` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 남의 글이고 ADMIN도 아님 (POST_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 글 (POST_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/posts/{postId}/comments

**댓글 목록** · 권한: 공개

한 글의 댓글 중 가장 최근 200개를 최상위 댓글 작성순으로, 각 최상위 바로 뒤에 그 답글을 작성순으로 늘어놓아 돌려준다(WP-13b AC11). 답글이 남은 지운 댓글은 deleted=true 자리표시로 온다. total은 자리표시를 뺀 댓글 수. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `42` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [CommentListResponse](#commentlistresponse) |
| 404 | 없는 글 (POST_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/posts/{postId}/comments

**댓글 작성** · 권한: 로그인

글에 댓글(앞뒤 공백 제외 1~500자)을 쓴다. 남의 글·자기 글 모두 쓸 수 있고, 피드 활동은 남기지 않는다. parentId를 주면 답글이다(1단계: 답글에 답하면 그 최상위 아래에 붙고 replyToNickname이 그 답글 작성자). 최상위 댓글은 글쓴이에게 COMMENT, 답글은 받은 댓글 작성자에게 REPLY 알림을 보낸다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `42` |

**요청 본문** (`application/json`, 필수): [CommentRequest](#commentrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 작성 성공 | [CommentResponse](#commentresponse) |
| 400 | 검증 실패 (COMMON_400, details.content) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 글 (POST_404) 또는 parentId가 없는 댓글·다른 글의 댓글·자리표시 (POST_003) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/posts/{postId}/comments/{commentId}

**댓글 수정** · 권한: 로그인

내 댓글의 내용을 바꾼다. 같은 내용이면 바꾸지 않는다(edited 유지). 글(404) → 댓글(404) → 작성자(403)를 본 뒤 내용을 검증한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `42` |
| `commentId` | path | 필수 | integer(int64) | 댓글 ID | `101` |

**요청 본문** (`application/json`, 필수): [CommentRequest](#commentrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 수정 성공 | [CommentResponse](#commentresponse) |
| 400 | 검증 실패 (COMMON_400, details.content) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 남의 댓글 (POST_004, 글 작성자여도) | [ErrorResponse](#errorresponse) |
| 404 | 없는 글 (POST_404) 또는 없는 댓글·그 글의 댓글이 아님 (POST_003) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/posts/{postId}/comments/{commentId}

**댓글 삭제** · 권한: ADMIN

내 댓글을 지운다. ADMIN은 남의 댓글도 지울 수 있다(수정은 못 한다). 답글이 남은 최상위 댓글은 자리표시(deleted=true)로 남고, 자리표시의 마지막 답글이 지워지면 자리표시도 지운다. 자리표시는 수정·삭제·답글이 POST_003이다. 그 댓글의 신고도 지워진다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `42` |
| `commentId` | path | 필수 | integer(int64) | 댓글 ID | `101` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 남의 댓글이고 ADMIN도 아님 (POST_004, 글 작성자여도) | [ErrorResponse](#errorresponse) |
| 404 | 없는 글 (POST_404) 또는 없는 댓글·그 글의 댓글이 아님 (POST_003) | [ErrorResponse](#errorresponse) |

#### `POST` /api/posts/{postId}/comments/{commentId}/reports

**댓글 신고** · 권한: 로그인

남의 댓글을 신고한다. 같은 회원이 다시 신고하면 사유만 바뀐다(멱등).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `12` |
| `commentId` | path | 필수 | integer(int64) | 댓글 ID | `140` |

**요청 본문** (`application/json`, 필수): [CommunityReportRequest](#communityreportrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 신고됨 | - |
| 400 | 사유 허용값 밖 (COMMON_400, details.reason) 또는 내 댓글 (POST_005) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 글 (POST_404) 또는 없는 댓글·자리표시 (POST_003) | [ErrorResponse](#errorresponse) |

#### `POST` /api/posts/{postId}/reports

**글 신고** · 권한: 로그인

남의 글을 신고한다. 같은 회원이 다시 신고하면 사유만 바뀐다(멱등).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `postId` | path | 필수 | integer(int64) | 글 ID | `12` |

**요청 본문** (`application/json`, 필수): [CommunityReportRequest](#communityreportrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 신고됨 | - |
| 400 | 사유 허용값 밖 (COMMON_400, details.reason) 또는 내 글 (POST_005) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 글 (POST_404) | [ErrorResponse](#errorresponse) |

### 알림

#### `GET` /api/notifications

**내 알림 목록** · 권한: 로그인

내가 받은 알림을 최신순(같으면 id 내림차순)으로 페이지 조회한다. actor는 일으킨 회원의 지금 닉네임이다. unread=true면 안 읽은 알림만, total도 안 읽은 수다 (WP-13b AC15).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |
| `unread` | query | 선택 | boolean | true면 안 읽은 알림만 (기본 `false`) | `false` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseNotificationResponse](#pageresponsenotificationresponse) |
| 400 | 페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/notifications/read-all

**모두 읽음** · 권한: 로그인

내 안 읽은 알림을 모두 읽음으로 바꾼다. 없어도 204다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 읽음 처리 | - |
| 401 | 로그인 필요, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/notifications/unread-count

**안 읽은 알림 수** · 권한: 로그인

헤더 종 배지에 쓰는 안 읽은 알림 수.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [UnreadCountResponse](#unreadcountresponse) |
| 401 | 로그인 필요, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/notifications/{id}/read

**알림 읽음** · 권한: 로그인

알림 하나를 읽음으로 바꾼다. 이미 읽었으면 그대로 204(멱등)다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 알림 ID | `41` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 읽음 처리 | - |
| 401 | 로그인 필요, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 남의 알림 (NOTIFICATION_404) | [ErrorResponse](#errorresponse) |

### 분석

#### `GET` /api/analyses

**내 분석 목록·검색** · 권한: 로그인

삭제하지 않은 내 분석을 요청 시각 최신순으로 준다. keyword는 제목·메모·프로젝트 이름 부분 일치(대소문자 무시), status는 DONE·RUNNING(QUEUED~QUIZ)·FAILED 묶음 (WP-11 U6).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `keyword` | query | 선택 | string | 제목·메모·프로젝트 이름 부분 일치 검색어 (trim 후 50자 이하, 대소문자 무시) (길이 0~50자) | `결제` |
| `status` | query | 선택 | string: DONE · RUNNING · FAILED | 상태 묶음. DONE 완료, FAILED 실패·취소, RUNNING 그 밖(QUEUED~QUIZ). 없으면 전체 | `DONE` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseAnalysisSummaryResponse](#pageresponseanalysissummaryresponse) |
| 400 | page·size 범위 밖, 검색어 50자 초과, 모르는 status (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses

**분석 요청 (ZIP·저장소 URL)** · 권한: 로그인

ZIP 파일(file) 또는 공개 GitHub·GitLab(gitlab.com) 저장소 주소(sourceUrl) 중 하나를 접수하고 바로 202를 준다. 저장소는 기본 브랜치 아카이브를 백그라운드 FETCHING 단계에서 받는다. 코드 수집·필터·선별은 백그라운드에서 진행되며 상태는 /api/analyses/{id}/status로 확인한다. 하루(Asia/Seoul) 5회까지(ZIP·URL 합산)이며 FAILED는 세지 않는다.

**요청 본문** (`multipart/form-data`, 선택): object

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `branch` | string | 선택 | 분석할 브랜치 (WP-4 AC22, 저장소 주소만). 영문·숫자·. _ / -, 100자 이하. 생략하면 기본 브랜치. 없는 브랜치면 분석이 FAILED ANALYSIS_022 (길이 ~100자) | `dev` |
| `consent` | string: true | 필수 | 외부 AI 모델(OpenAI) 전송 고지 동의. true여야 한다 | - |
| `file` | string(binary) | 선택 | 프로젝트 ZIP (.zip, 10MB 이하). sourceUrl과 둘 중 하나만 보낸다 | - |
| `focus` | string | 선택 | 중점 (WP-5 AC32, 선택, 200자 이하). 경로에 중점 낱말이 든 파일을 더 고르고 개요·파일 설명에 참고로 넣는다. 넘으면 COMMON_400 (길이 ~200자) | `로그인과 JWT 인증 흐름` |
| `fullAnalysis` | string: true · false | 선택 | 모든 파일 해설 (AX-1). 없거나 true면 분석이 끝난 뒤 모든 코드 파일을 비밀·설정값을 지우고 AI로 요약한다. false면 선별한 30개만 AI에 보낸다 | - |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 선택 | 분석 수준. 생략하면 내 프로필 수준 | - |
| `projectId` | string | 선택 | 붙일 내 프로젝트 ID (P-1a). 없으면 저장소는 같은 주소의 내 프로젝트(없으면 새로), ZIP은 새 프로젝트에 붙는다. 저장소 프로젝트에는 같은 주소만, ZIP 프로젝트에는 ZIP만 보낼 수 있다 | `12` |
| `sourceUrl` | string | 선택 | 공개 GitHub·GitLab(gitlab.com) 저장소 주소 (500자 이하, 브랜치·파일 경로 없이). file과 둘 중 하나만 보낸다 (길이 ~500자) | `https://github.com/octo/todo-app` |
| `subdir` | string | 선택 | 이 폴더 아래만 분석 (WP-4 AC22). 저장소 안 상대 경로, 조각은 영문·숫자·. _ -, 200자 이하. 앞뒤 /는 뗀다. 생략하면 전체 (길이 ~200자) | `backend` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 | [CreateAnalysisResponse](#createanalysisresponse) |
| 400 | 검증 실패 (COMMON_400, details.file·sourceUrl·consent·level·projectId·branch·subdir) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | projectId가 없거나 남의 프로젝트 (PROJECT_404) | [ErrorResponse](#errorresponse) |
| 413 | 업로드 10MB 초과 (COMMON_413) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 분석 요청 횟수를 다 씀 (ANALYSIS_429) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/estimate

**분석 예상 소요 시간** · 권한: 로그인

최근 DONE 분석 20개(전체 회원, 재실행 포함)의 소요 시간(완료 시각 − 접수 시각) 중앙값 (WP-4 AC21). 요청 화면이 "보통 약 n분 걸려요"로 보인다. 표본이 3개 미만이면 typicalSeconds가 null이다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AnalysisEstimateResponse](#analysisestimateresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}

**분석 상세** · 권한: 공개

내 분석 또는 공개·완료된 남의 분석의 정보와 개요(요약·기술 스택·레이어·읽는 순서·API 목록). 진행 중이거나 개요 생성에 실패했으면 overview가 null이다. 남의 분석이면 mine = false, memo = null. 비회원(토큰 없음)도 공개 분석을 본다 (WP-1 AC4). LLM을 부르지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AnalysisDetailResponse](#analysisdetailresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/analyses/{id}

**분석 제목·메모 수정** · 권한: 로그인

내 분석의 제목(100자)·메모(1000자)를 보낸 값으로 바꾼다 (누락·빈 문자열은 null). 진행 중이어도 되고 파이프라인에는 영향이 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [UpdateAnalysisRequest](#updateanalysisrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 수정됨 (바뀐 상세) | [AnalysisDetailResponse](#analysisdetailresponse) |
| 400 | 제목 100자·메모 1000자 초과 (COMMON_400, details.title·memo) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석(공개여도), 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/analyses/{id}

**분석 삭제** · 권한: 로그인

끝난(DONE·FAILED) 내 분석을 지운다. 파일·실행 흐름·개념 연결은 지우고 퀴즈 풀이 기록과 일일 한도 집계는 남긴다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제됨 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석(공개여도), 이미 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 진행 중(FETCHING~QUIZ)인 분석 (ANALYSIS_005) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/cancel

**분석 취소** · 권한: 로그인

진행 중(QUEUED~QUIZ)인 내 분석을 취소한다 (WP-4 AC9). FAILED·ANALYSIS_021이 되고 파이프라인은 다음 단계 경계나 저장 시점에서 멈춘다. EXPLAINING 전(진행률 40 미만)에 취소하면 하루 한도에 세지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 취소함. 상태 응답과 같은 모양 | [AnalysisStatusResponse](#analysisstatusresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 삭제된 분석, 다른 회원의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 이미 끝난(DONE·FAILED) 분석 (ANALYSIS_020) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/changes

**이번 버전에서 바뀐 부분** · 권한: 로그인

내 DONE 분석을 같은 프로젝트·같은 수준의 이전 분석(기준)과 비교한 결과. 새·바뀐 파일, 지워진 경로, 이어받은 설명 수, 이번 버전에서 새로 연결된 개념 카드를 준다. 기준이 없으면 base는 null이고 목록은 비어 있다. base로 bases 중 다른 이전 분석을 고르면 그 분석과 파일 해시로 비교한다(설명 수는 0, WP-11 AC16).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `base` | query | 선택 | integer(int64) | 비교할 이전 분석 ID (bases 중 하나). 없으면 분석할 때 정한 기준 | `31` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AnalysisChangesResponse](#analysischangesresponse) |
| 400 | base가 고를 수 있는 이전 분석이 아님 (CHANGES_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석(공개·팀 공유 포함), 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (CHANGES_409) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/changes/diff

**바뀐 파일 줄 차이** · 권한: 로그인

이 분석과 기준(base 또는 분석할 때 정한 기준) 분석의 같은 경로 파일을 줄 단위로 비교한다. 앞뒤 3줄 문맥, 한쪽이 2,000줄을 넘으면 앞 2,000줄만 비교한다 (WP-11 AC17).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `path` | query | 필수 | string | 파일 경로 | `src/main/java/com/shop/order/OrderService.java` |
| `base` | query | 선택 | integer(int64) | 비교할 이전 분석 ID. 없으면 분석할 때 정한 기준 | `31` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FileDiffResponse](#filediffresponse) |
| 400 | 기준이 없거나 고를 수 없는 base, path 없음 (CHANGES_400·COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·남의 분석·삭제된 분석, 어느 쪽에도 없는 경로 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (CHANGES_409) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/concepts

**분석의 개념 카드** · 권한: 공개

내 분석 또는 공개·완료된 남의 분석의 코드에 쓰인 공개 개념 카드와 위치(파일·줄·맥락). 검수 전 AI 초안은 수(pendingCount)만 준다. 추출 전이거나 연결이 없으면 빈 목록이다. LLM을 부르지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AnalysisConceptsResponse](#analysisconceptsresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/concepts

**카드 직접 연결** · 권한: 로그인

끝난 내 분석에 공개 카드를 직접 연결한다(source MANUAL, WP-7 AC28). 응답은 바뀐 개념 탭이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [ConceptLinkCreateRequest](#conceptlinkcreaterequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 연결 성공 | [AnalysisConceptsResponse](#analysisconceptsresponse) |
| 400 | conceptId 없음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 내 미삭제 분석이 아님 (ANALYSIS_404), 공개 카드가 아님 (CONCEPT_404), 이 분석의 파일이 아님 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |
| 409 | 이미 연결된 카드, 숨긴 연결 포함 (ANALYSIS_023), 끝나지 않은 분석 (ANALYSIS_024) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/concepts/extract

**개념 다시 뽑기** · 권한: 로그인

개념 추출이 실패(FAILED)했거나 연결이 0개(EMPTY)인 내 DONE 분석에서 개념 추출 단계만 다시 돌린다 (WP-5 AC35). 접수하면 202와 RUNNING이고 끝나면 상세의 conceptStatus가 READY·EMPTY·FAILED가 된다. 손으로 단 연결·숨긴 연결은 그대로 두고 AI 연결만 더한다. 분석당 2회.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (RUNNING, 남은 횟수) | [ConceptRerunResponse](#conceptrerunresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·삭제된 분석·남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (ANALYSIS_009), 개념 상태가 READY·RUNNING·없음 (ANALYSIS_030) | [ErrorResponse](#errorresponse) |
| 429 | 분석당 다시 뽑기 횟수 소진 (ANALYSIS_029) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/analyses/{id}/concepts/{conceptId}

**개념 연결 숨기기·되살리기** · 권한: 로그인

내 분석의 개념 연결을 숨기거나(hidden true) 되살린다. 숨긴 연결은 개념 탭·카드 상세 등장 위치·직무 강조·NCS 만남에서 빠지고 주인만 hiddenConcepts로 본다 (WP-7 AC28). 응답은 바뀐 개념 탭이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `conceptId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [ConceptLinkHideRequest](#conceptlinkhiderequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 변경 성공 | [AnalysisConceptsResponse](#analysisconceptsresponse) |
| 400 | hidden 없음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 내 미삭제 분석이 아님 (ANALYSIS_404), 그 분석에 없는 연결 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/conversations

**내 코드 질문 대화 목록** · 권한: 로그인

그 분석에서 내가 한 대화만 마지막 질문 최신순으로 준다. 제목은 첫 질문, turns는 답을 받은 턴 수. 답을 받은 턴이 없는 대화는 빠진다 (WP-15 AC13).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseCodeConversationSummary](#pageresponsecodeconversationsummary) |
| 401 | 비회원 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·지운 분석·볼 수 없는 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/conversations/{conversationId}

**코드 질문 대화 하나** · 권한: 로그인

내 대화의 답을 받은 턴을 오래된 순으로 준다 (최대 10개, WP-15 AC14).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `conversationId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [CodeQuestionResponse](#codequestionresponse)[] |
| 401 | 비회원 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 볼 수 없는 분석, 없는·남의 대화 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/analyses/{id}/conversations/{conversationId}

**코드 질문 대화 삭제** · 권한: 로그인

내 대화의 질문을 모두 지운다 (답을 못 만든 턴 포함). 오늘 쓴 질문 횟수는 돌아오지 않는다. 답을 기다리는 질문이 있으면 409 (WP-15 AC14).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `conversationId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 | - |
| 401 | 비회원 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 볼 수 없는 분석, 없는·남의 대화 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 그 대화에 답을 기다리는 질문이 있음 (QA_409) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/cover-letters

**자소서 확인 기록** · 권한: 로그인

그 분석의 내 자소서 확인 기록을 최근 요청 순으로 최대 20개 준다. 원문·주장 요약은 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [CoverLetterSummaryResponse](#coverlettersummaryresponse)[] |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/cover-letters

**자소서 검증 요청** · 권한: 로그인

내 DONE 분석의 코드로 자소서 문장마다 근거를 찾는다(CHECK) 또는 자소서 없이 쓸 거리를 찾는다(MATERIAL). 바로 202를 주고 백그라운드에서 처리하며 GET /api/cover-letters/{id}로 확인한다. 자소서를 고쳐 쓰거나 대신 쓰지 않는다. 원문은 saveOriginal이 true일 때만 남고, 아니면 처리가 끝날 때 지운다. 하루 5회(CHECK·MATERIAL 합, FAILED 제외).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [CoverLetterRequest](#coverletterrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (status PENDING) | [CoverLetterAcceptedResponse](#coverletteracceptedresponse) |
| 400 | text 50~3000자 밖·문장 40개 초과·MATERIAL에 text, consent가 true 아님, mode 값 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님, 이 분석에 처리 중인 내 검증이 있음 (COVER_LETTER_409) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 자소서 확인 횟수 소진 (COVER_LETTER_429) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/excluded-files

**인덱스에서 뺀 파일 목록** · 권한: 로그인

인덱스 상한(파일 2,000개·합계 30MB·단일 파일 크기)으로 뺀 파일 경로를 폴더별로 준다 (AU-1 AC16). 경로는 앞 200개까지 저장하고 total은 뺀 파일 전체 수다. 분석 주인만 (공유·공개 분석이어도 남은 404).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공. 뺀 파일이 없으면 total 0 | [ExcludedFilesResponse](#excludedfilesresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 삭제된 분석, 다른 회원의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/analyses/{id}/explanation-notes

**설명 문단 고치기·메모** · 권한: 로그인

주인이 한 수준의 문단 하나를 고치거나 메모를 단다. 고친 글은 누구에게나 "작성자 수정"으로 보이고 AI 원문은 aiText로 남는다. 메모는 주인에게만 보인다. text·memo가 null이면 그것을 지우고, 둘 다 null이면 행을 지운다. 원본 설명 행은 바뀌지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [ExplanationNoteRequest](#explanationnoterequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장한 문단 | [ExplanationParagraph](#explanationparagraph) |
| 400 | level·targetType·field 형식, text 1~2,000자·memo 1~500자가 아님 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 | [ErrorResponse](#errorresponse) |
| 404 | 주인이 아니거나 없는·삭제된 분석 (ANALYSIS_404), 그 수준에 없는 문단 (ANALYSIS_018) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/analyses/{id}/explanation-notes

**설명 문단 고친 글·메모 지우기** · 권한: 로그인

고친 글과 메모를 모두 지워 AI 원문으로 되돌린다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `level` | query | 필수 | string: BEGINNER · JUNIOR · SENIOR | 수준 | `SENIOR` |
| `targetType` | query | 필수 | string: OVERVIEW · FILE · FLOW | 문단 단위 종류 | `FILE` |
| `targetId` | query | 필수 | integer(int64) | OVERVIEW면 분석 ID, FILE이면 파일 ID, FLOW면 흐름 ID | `12` |
| `field` | query | 필수 | string | 문단 이름 | `summary` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 지움 | - |
| 400 | level·targetType·field 형식이 틀림 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 | [ErrorResponse](#errorresponse) |
| 404 | 주인이 아니거나 없는·삭제된 분석 (ANALYSIS_404), 그 수준에 없는 문단 (ANALYSIS_018) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/explanation-reports

**설명 문단 "틀렸어요" 신고** · 권한: 로그인

분석을 볼 수 있는 로그인 회원이 문단 하나를 신고한다. 같은 문단을 다시 신고하면 행은 하나이고 이유만 바뀐다. 관리자 수준 지표(F4)에 쓰인다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 로그인 회원이 링크로 본 비공개 분석도 신고할 수 있다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [ExplanationReportRequest](#explanationreportrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장한 신고 | [ExplanationReportResponse](#explanationreportresponse) |
| 400 | level·targetType·field·reason 형식이 틀림 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (비밀 링크만으로는 신고할 수 없음) | [ErrorResponse](#errorresponse) |
| 404 | 볼 수 없는 분석 (ANALYSIS_404), 그 수준에 없거나 볼 수 없는 문단 (ANALYSIS_018) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/explanations

**한 수준의 설명** · 권한: 공개

그 수준에서 만든 개요·파일·흐름 설명만 준다. level을 빼거나 원래 수준이면 분석 때 만든 설명을 같은 모양으로 준다. 작업이 없는 수준이면 status NONE과 빈 목록이다. 남·비회원·링크 열람자에게는 선별 파일만 준다. 개요의 techStack·apis는 수준과 무관하므로 분석 상세 응답 값을 쓴다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `level` | query | 선택 | string: BEGINNER · JUNIOR · SENIOR | 수준. 빼면 원래 수준 | `SENIOR` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ExplanationsResponse](#explanationsresponse) |
| 400 | level 값이 틀림 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/export

**분석 Markdown 내보내기** · 권한: 로그인

내 DONE 분석을 Markdown 파일로 준다. 제목·저장소·수준·만든 날, 개요, 선정 파일 설명, 실행 흐름 단계, 연결된 개념 카드 이름 순서 (WP-11 K3). level을 주면 화면에서 보던 그 수준 글(고친 글 포함)로, 그 수준에 없는 단위는 원래 글로 채운다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `level` | query | 선택 | string | 내보낼 설명 수준 (BEGINNER·JUNIOR·SENIOR). 없으면 원래 수준 | `JUNIOR` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | Markdown 파일 (Content-Disposition attachment, filename*=UTF-8) | string (`text/markdown`) |
| 400 | 모르는 level (COMMON_400 details.level) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석(공개여도), 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 끝나지 않음 (ANALYSIS_031) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/files

**분석 파일 목록** · 권한: 공개

내 분석 또는 공개·완료된 남의 분석에서 선별한 파일(최대 30개)을 선별 우선순위(id 오름차순)로 준다. selected=false면 분석 때 선별하지 않은(인덱스에만 있는) 파일을 경로 오름차순으로 준다 (F-28b). 선별 밖 목록은 주인에게만 주고 남·비회원은 빈 배열이다 (WP-1 AC3). 코드 내용은 단건 조회에서 받는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `selected` | query | 선택 | boolean | true(기본)면 선별 파일, false면 선별 밖 파일 (F-28b) (기본 `true`) | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 (파일 저장 전이면 빈 배열) | [AnalysisFileSummaryResponse](#analysisfilesummaryresponse)[] |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/files/{fileId}

**분석 파일 하나** · 권한: 공개

내 분석 또는 공개·완료된 남의 분석의 파일 역할·설명과 코드 내용. 선별 밖 파일은 주인만 열 수 있고 남·비회원은 ANALYSIS_001이다 (F-28b, WP-1 AC3. 공식 샘플의 대표 흐름이 지나는 파일은 열린다, UX-17 AC42). 키·비밀 설정값은 [REDACTED]로 가려져 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `fileId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AnalysisFileResponse](#analysisfileresponse) |
| 404 | 없는 분석·삭제된 분석·볼 수 없는 남의 분석 (ANALYSIS_404), 그 분석의 파일이 아님·남에게 선별 밖 파일 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/analyses/{id}/files/{fileId}

**분석 파일 넣기·빼기** · 권한: 로그인

DONE인 내 분석에서 파일을 분석에 넣거나 뺀다 (WP-5 AC30·AC31). 넣는 파일에 설명이 없으면 요청 시 파일 설명과 같이 설명을 요청하고(오늘 파일 설명 횟수 1회, explainStatus PENDING) 이미 있으면 선별만 바꾼다. 선별은 30개까지이고 모두 뺄 수는 없다. 빼도 설명·개념 연결·흐름은 지우지 않는다. 이미 그 상태면 바꾸지 않고 200이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `fileId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [UpdateFileSelectionRequest](#updatefileselectionrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 바뀐 파일 (파일 목록 항목과 같은 형식) | [AnalysisFileSummaryResponse](#analysisfilesummaryresponse) |
| 400 | selected 없음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·삭제된 분석·남의 분석(공개여도) (ANALYSIS_404), 그 분석의 파일이 아님 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (ANALYSIS_009), 넣기인데 이미 30개 (ANALYSIS_025), 빼기인데 하나 남음 (ANALYSIS_026) | [ErrorResponse](#errorresponse) |
| 429 | 넣기에 설명이 필요한데 오늘 파일 설명 횟수 소진 (ANALYSIS_011). 선별은 바뀌지 않는다 | [ErrorResponse](#errorresponse) |
| 503 | 넣기에 설명이 필요한데 비상 스위치·서비스 전체 하루 상한 (LLM_001). 선별은 바뀌지 않는다 | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/files/{fileId}/digest

**파일 간단 해설** · 권한: 공개

AI가 모든 파일에 쓴 역할·요약·태그·근거 줄 (AX-1 AC8). 근거는 실존하는 것만 주고, grounded=false면 이름 일부를 코드에서 찾지 못한 "추정"이다. 주인이 아니면 선별 파일만 본다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `fileId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FileDigestResponse](#filedigestresponse) |
| 404 | 볼 수 없는 분석 (ANALYSIS_404), 파일 없음·아직 해설 없음 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/files/{fileId}/explanation

**파일 설명 요청 (요청 시 설명)** · 권한: 로그인

내 DONE 분석에서 설명이 없는 파일(선별 밖 또는 분석 때 설명 실패) 하나를 AI로 설명한다 (F-28b). 202와 PENDING인 파일을 바로 주고, 설명은 백그라운드에서 만든다. 파일 단건 조회로 explainStatus가 DONE·FAILED가 될 때까지 확인한다. 이미 PENDING이면 다시 세지 않고 지금 상태를 준다. 하루(Asia/Seoul) 20회이며 FAILED는 세지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `fileId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (explainStatus PENDING) | [AnalysisFileResponse](#analysisfileresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·삭제된 분석·남의 분석(공개여도) (ANALYSIS_404), 그 분석의 파일이 아님 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (ANALYSIS_009), 이미 설명이 있는 파일 (ANALYSIS_010) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 파일 설명 횟수 소진 (ANALYSIS_011) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/files/{fileId}/self-explanations

**파일 단위 내 설명 목록** · 권한: 로그인

그 파일에 내가 쓴 설명을 지운 것 빼고 최근 순 5개. PENDING이면 화면이 2초마다 다시 부른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `fileId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FileSelfExplanationListResponse](#fileselfexplanationlistresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 남의 분석 (ANALYSIS_404), 분석에 없는 파일 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/files/{fileId}/self-explanations

**파일 단위 내 말로 설명 요청** · 권한: 로그인

파일이 하는 일을 내 말로 쓴 글(앞뒤 공백을 뺀 30~1000자)과 근거 줄(0~5개)을 받아 202로 접수하고, 실행기에서 LLM이 항목마다 판정(CORRECT·PARTIAL·MISSING·WRONG)·한 문장·근거 줄을 만든다. 근거 줄은 파일 안 범위만 남긴다. 하루 한도는 카드 단위와 합쳐 센다(FAILED 제외, 지운 것 포함).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `fileId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [FileSelfExplanationRequest](#fileselfexplanationrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수 (PENDING) | [FileSelfExplanationAcceptedResponse](#fileselfexplanationacceptedresponse) |
| 400 | 글 길이·근거 줄 개수·범위 오류 (COMMON_400, details.text·details.citedLines) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 남의 분석 (ANALYSIS_404), 분석에 없는 파일 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (ANALYSIS_033) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 설명 피드백 한도 소진 (CONCEPT_004) | [ErrorResponse](#errorresponse) |
| 503 | AI 기능 일시 중지·서비스 하루 상한 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/files/{fileId}/symbols

**파일 메서드 목록** · 권한: 공개

파일의 함수·메서드 선언과 줄 범위 (코드 지도 메서드 단계). Java는 메서드·생성자, JS·TS·Vue <script>는 함수 선언·화살표 함수·클래스 메서드, 그 밖은 빈 배열. 줄 순서로 최대 200개. 권한은 파일 하나 조회와 같다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `fileId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FileSymbolsResponse](#filesymbolsresponse) |
| 404 | 없는 분석·삭제된 분석·볼 수 없는 남의 분석 (ANALYSIS_404), 그 분석의 파일이 아님·남에게 선별 밖 파일 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/flow-units

**흐름 단원 목록** · 권한: 공개

분석에서 코드가 고른 핵심 요청 흐름 3~5개와 내 진행 (UX-8a AC9·AC13). ui=CLASSIC이면 화면 스위치가 꺼진 것이다. 전체 실행을 끈 분석은 status=OFF. 비주인은 단계 파일이 모두 선별 파일인 흐름만(공식 샘플의 대표 흐름은 모두), 비회원은 진행이 모두 false·0이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FlowUnitListResponse](#flowunitlistresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/flow-units

**흐름 단원 만들기** · 권한: 로그인

요청 경로(ROUTE)가 끝났는데 흐름이 없거나 일부만 만든 분석에서 흐름 단원 단계만 다시 돌린다 (UX-8a AC10). 202와 PENDING을 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 | [FlowUnitStartResponse](#flowunitstartresponse) |
| 404 | 없는 분석이거나 다른 회원의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (ANALYSIS_033), 전체 실행이 진행 중 (ANALYSIS_034), 흐름이 이미 DONE (ANALYSIS_035), 요청 경로가 아직 없음 (ANALYSIS_036) | [ErrorResponse](#errorresponse) |
| 429 | 분석 하나를 실행할 수 있는 횟수(10번)를 다 씀 (ANALYSIS_040) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·하루 토큰 예산 소진 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/flow-units/custom

**선택 단원 만들기** · 권한: 로그인

지도에서 고른 파일 1~5개(fileIds) 또는 모듈 경로(modulePath, 그 아래 파일 최대 5개)로 "내가 고른 코드" 단원을 만든다 (FR-1d AC46). 202와 unitId·PENDING을 주고 뒤에서 만든다. 다 만들면 source=CUSTOM 단원이 흐름 단원 목록에 붙고 ROUTE 단원과 같은 4단계(읽기 → 확인 3문항 → 내 말로 → 면접 질문)를 쓴다. 화면은 상세 GET을 2초마다 불러 status가 DONE·FAILED가 될 때까지 기다린다. 하루 3개(KST, 실패 제외)까지다 (AC47).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 선택): [FlowUnitCustomRequest](#flowunitcustomrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 | [FlowUnitCustomResponse](#flowunitcustomresponse) |
| 400 | 고른 파일이 0개·6개 이상, fileIds·modulePath 둘 다 없거나 둘 다 있음, 모듈 경로 아래 파일 없음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석이거나 다른 회원의 분석 (ANALYSIS_404), 그 분석의 파일이 아님 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아니거나 전체 실행(모든 파일 해설)을 끈 분석 (ANALYSIS_033) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 선택 단원 3개를 모두 만듦 (ANALYSIS_038) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·하루 토큰 예산 소진 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/flow-units/{unitId}

**흐름 단원 상세** · 권한: 공개

단계(파일·줄·문장·왜), 확인 문항(정답 없이, 내 마지막 결과), 면접 질문(내 마지막 등급), 내 마지막 내 말로 설명과 진행 (UX-8a AC11). 비주인은 문항·질문·설명이 available=false다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `unitId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FlowUnitDetailResponse](#flowunitdetailresponse) |
| 404 | 볼 수 없는 분석 (ANALYSIS_404), 없는·볼 수 없는 흐름 (ANALYSIS_037) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/analyses/{id}/flow-units/{unitId}/read

**흐름 따라 읽음 표시** · 권한: 로그인

본인 기준 따라 읽음을 남기거나(true) 지운다(false) (UX-8a AC12). 멱등이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `unitId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [FlowUnitReadRequest](#flowunitreadrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 표시함 | [FlowUnitReadResponse](#flowunitreadresponse) |
| 400 | read 없음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 볼 수 없는 분석 (ANALYSIS_404), 없는·볼 수 없는 흐름·만드는 중이거나 실패한 선택 단원 (ANALYSIS_037) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/flow-units/{unitId}/self-explanations

**흐름 내 말로 설명 목록** · 권한: 로그인

그 흐름의 내 설명, 지운 것 빼고 최근 순 5개 (UX-8a 3.7절). PENDING이면 화면이 2초마다 다시 부른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `unitId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FlowSelfExplanationListResponse](#flowselfexplanationlistresponse) |
| 404 | 없는 분석·다른 회원의 분석 (ANALYSIS_404), 없는 흐름 (ANALYSIS_037) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/flow-units/{unitId}/self-explanations

**흐름 내 말로 설명 요청** · 권한: 로그인

흐름을 내 말로 쓴 글(30~1,000자)을 흐름 단계 코드로 첨삭한다 (UX-8a AC15). 202 PENDING을 주고 뒤에서 처리한다. 통과 = WRONG 0·MISSING 1 이하·CORRECT 2 이상. 하루 한도는 카드·파일 단위와 합산이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `unitId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [FlowSelfExplanationRequest](#flowselfexplanationrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 | [FlowSelfExplanationAcceptedResponse](#flowselfexplanationacceptedresponse) |
| 400 | 글 길이 위반 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·다른 회원의 분석 (ANALYSIS_404), 없는 흐름 (ANALYSIS_037) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아니거나 전체 실행을 껐거나 확인 문항을 담을 퀴즈가 없음 (ANALYSIS_033) | [ErrorResponse](#errorresponse) |
| 429 | 내 말로 설명 하루 한도 (CONCEPT_004, 카드·파일·흐름 합산) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·하루 토큰 예산 소진 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/flow-units/{unitId}/transcriptions

**흐름 내 말로 설명 받아쓰기** · 권한: 로그인

내 분석의 흐름 단원 "내 말로" 단계에서 녹음한 설명을 글로 받아쓴다 (UX-17 AC32). 음성은 저장하지 않는다. 받아쓴 글을 고쳐 POST …/flow-units/{unitId}/self-explanations로 보낸다. 형식·길이·하루 한도는 면접 음성 답과 같고 횟수를 함께 센다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `unitId` | path | 필수 | integer(int64) | - | - |
| `durationSeconds` | query | 필수 | number(double) | 브라우저가 잰 녹음 길이(초, 0 초과 180 이하). 필수, 없으면 SPEECH_400. multipart 폼 필드로 보낸다(쿼리 문자열도 받는다) | `42.5` |

**요청 본문** (`multipart/form-data`, 선택): object

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `audio` | string(binary) | 선택 | 녹음 파일 (webm·ogg·mp4·m4a, 10MB·3분 이하) | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 받아쓰기 성공 | [TranscriptionResponse](#transcriptionresponse) |
| 400 | audio 파트가 없거나 비었음, webm·ogg·mp4·m4a가 아님, durationSeconds가 0 이하·180초 초과 (SPEECH_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·다른 회원의 분석 (ANALYSIS_404), 없거나 다 만들지 못한 흐름 (ANALYSIS_037) | [ErrorResponse](#errorresponse) |
| 409 | 앞서 보낸 받아쓰기가 진행 중 (SPEECH_409), 분석이 끝나지 않음 (ANALYSIS_033) | [ErrorResponse](#errorresponse) |
| 413 | 음성 파일이 10MB 초과 (SPEECH_413, multipart 상한에 먼저 걸리면 COMMON_413) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 받아쓰기 하루 한도를 모두 씀 (SPEECH_429). 업로드가 한꺼번에 몰리면 COMMON_429와 Retry-After (MultipartConcurrencyFilter) | [ErrorResponse](#errorresponse) |
| 502 | 받아쓰기 공급자 실패·공급자 없음. 하루 한도를 차감하지 않는다 (SPEECH_502) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 토큰 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/flows

**실행 흐름 목록** · 권한: 공개

내 분석 또는 공개·완료된 남의 분석의 흐름 전체(id 오름차순). DONE이 아니면 summary·steps는 null. 화면은 PENDING이 있으면 3초마다 다시 부른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 (흐름이 없으면 빈 배열) | [FlowResponse](#flowresponse)[] |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/flows

**실행 흐름 요청** · 권한: 로그인

개요 apis에서 고른 API(1~3개)의 실행 흐름 생성을 접수하고 바로 202와 이 분석의 흐름 전체를 준다. 생성은 백그라운드에서 진행되며 GET으로 확인한다. 흐름은 (API, 시나리오)마다 하나이고(WP-5 AC23, scenario 생략은 NORMAL), 이미 PENDING·DONE이면 다시 만들지 않고 FAILED면 다시 만든다. 분석당 FAILED가 아닌 흐름은 6개까지.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [CreateFlowsRequest](#createflowsrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (흐름 전체, 방금 요청한 것은 PENDING) | [FlowResponse](#flowresponse)[] |
| 400 | endpoints 0개·4개 이상·(API, 시나리오) 중복·빈 값 (COMMON_400), 개요에 없는 API (ANALYSIS_002), 6개 초과 (ANALYSIS_003) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 아직 DONE이 아님 (ANALYSIS_409) | [ErrorResponse](#errorresponse) |
| 429 | FAILED 흐름의 다시 시도 3회를 모두 씀 (ANALYSIS_019, WP-2) / 오늘 실행 흐름 하루 한도(새 흐름 + 다시 시도) 소진 (ANALYSIS_032, #458). 요청 전체를 거절한다 | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한이라 새 흐름·FAILED 흐름 다시 시도를 잠시 받지 않음 (LLM_001, WP-2b·#458). 요청 전체를 거절한다 | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/analyses/{id}/flows/{flowId}

**실행 흐름 삭제** · 권한: 로그인

내 분석의 DONE·FAILED 흐름 하나와 그 흐름의 다른 수준 설명(WP-6)을 지운다 (WP-5 AC27). 지우면 분석당 흐름 상한 칸이 빈다. 만드는 중(PENDING)인 흐름은 지울 수 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `flowId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제됨 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404), 그 분석의 흐름이 아님 (ANALYSIS_028) | [ErrorResponse](#errorresponse) |
| 409 | 만드는 중(PENDING)인 흐름 (ANALYSIS_027) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/full-run

**모든 파일 해설 진행** · 권한: 공개

분석이 끝난 뒤 뒤에서 모든 코드 파일을 요약하는 작업의 상태·단계별 진행을 준다 (AX-1 AC4). 끈 분석이면 status=OFF. 쓴 토큰 수는 주인에게만 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FullRunResponse](#fullrunresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/full-run

**모든 파일 해설 켜기·빠진 것 다시 채우기** · 권한: 로그인

주인이 끈 분석을 켜거나 PARTIAL·FAILED로 끝난 해설에서 아직 요약이 없는 것만 다시 채운다 (AX-1 AC5). 202와 PENDING 상태를 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 | [FullRunResponse](#fullrunresponse) |
| 404 | 없는 분석이거나 다른 회원의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (ANALYSIS_033), 이미 진행 중 (ANALYSIS_034), 빠진 것 없이 끝남 (ANALYSIS_039) | [ErrorResponse](#errorresponse) |
| 429 | 분석 하나를 실행할 수 있는 횟수(10번)를 다 씀 (ANALYSIS_040) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·하루 토큰 예산 소진 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/interview

**면접 예상 질문 조회** · 권한: 로그인

내 분석의 면접 질문. 요청한 적이 없으면 status NONE. DONE이면 지금 묶음, PENDING·FAILED면 이전 묶음이 남아 있을 때만 그 질문·답을 주고 없으면 questions는 null (#460). 관련 카드는 지금 숨김이 아닌 카드만 준다. 화면은 PENDING이면 3초마다 다시 부른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [InterviewResponse](#interviewresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/interview

**면접 예상 질문 요청** · 권한: 로그인

내 DONE 분석의 코드를 근거로 면접 예상 질문(5~12개) 생성을 접수하고 바로 202를 준다. 생성은 백그라운드에서 진행되며 GET으로 확인한다. 처음 만들기(NONE)·다시 시도(FAILED, 횟수 안 씀)·다시 만들기(DONE, 분석당 2회)를 상태로 고른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (status PENDING) | [InterviewResponse](#interviewresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님, 이미 만드는 중(PENDING), 피드백을 만드는 중인 답이 있음(I-1b) (INTERVIEW_409) | [ErrorResponse](#errorresponse) |
| 429 | DONE 다시 만들기 횟수를 모두 씀 (INTERVIEW_429), FAILED 다시 시도 3회를 모두 씀 (INTERVIEW_003, WP-2) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한이라 FAILED 다시 시도를 잠시 받지 않음 (LLM_001, WP-2b) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/interview/archives

**지난 면접 질문 묶음 조회** · 권한: 로그인

다시 만들기로 보관한 지난 질문 묶음과 그때 쓴 답·피드백 (#460, 읽기 전용). 최근 묶음 먼저. 보관한 묶음이 없거나 면접을 요청한 적이 없으면 빈 배열.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [InterviewArchivedSet](#interviewarchivedset)[] |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/job-focus

**분석의 직무별 강조** · 권한: 공개

분석 개념 카드(GET /concepts와 같은 범위) 중 카드의 NCS 능력단위가 직무 능력단위(세분류 + 환승역) 안인 개념, 그 파일, 능력단위를 준다. job이 없으면 보는 회원의 희망 직무로 보고, 비회원이거나 희망 직무가 없으면 빈 목록이다. 규칙 기반이며 LLM을 부르지 않는다 (WP-8). FR-1f: 보는 회원이 목표 공고를 넣었으면(hasPosting) 공고 요구 스킬마다 이 분석의 코드 근거(파일·줄)·내 이해도(설명 통과·학습함)를 주고, 빈칸이면 개념 카드와 흐름 단원을 추천한다(skills). 공고와 이해도는 보는 회원 것이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `job` | query | 선택 | string | 볼 직무. 없으면 희망 직무 | `DB` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [JobFocusResponse](#jobfocusresponse) |
| 400 | job이 6종 밖 (COMMON_400, details.job) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/journey

**학습 길 진행** · 권한: 로그인

읽기(지도 투어·읽는 순서 파일), 정리(이 분석 개념 카드 읽기), 풀기(퀴즈), 말하기(면접 질문 답, 분석 주인만)의 진행과 다음 할 일 하나. 남의 공개·공유 분석은 요청한 회원의 진행이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰. 비밀 링크로 연 남의 비공개 분석이면 함께 보내 그 회원의 진행으로 보고 남긴다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 진행 | [JourneyResponse](#journeyresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 볼 수 없는 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/analyses/{id}/journey/files/{fileId}

**파일 읽음 표시** · 권한: 로그인

read=true면 읽음, false면 취소. 여러 번 불러도 결과가 같다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰. 비밀 링크로 연 남의 비공개 분석이면 함께 보내 그 회원의 진행으로 보고 남긴다 | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `fileId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [JourneyFileRequest](#journeyfilerequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 바뀐 진행 | [JourneyResponse](#journeyresponse) |
| 400 | read 없음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 볼 수 없는 분석 (ANALYSIS_404), 볼 수 없는 파일 (ANALYSIS_001) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/analyses/{id}/journey/tour

**지도 투어 완료** · 권한: 로그인

코드 지도 따라 읽기를 끝냈다고 남긴다. 여러 번 불러도 처음 시각을 둔다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰. 비밀 링크로 연 남의 비공개 분석이면 함께 보내 그 회원의 진행으로 보고 남긴다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 바뀐 진행 | [JourneyResponse](#journeyresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 볼 수 없는 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/learning-path

**분석의 학습 경로** · 권한: 공개

개념 탭에 보이는 공개 카드와 그 공개 선수 개념(깊이 3, 10장까지, 보는 회원이 학습함인 선수는 뺌)을 선수 관계로 정렬한 학습 순서. 같은 단계는 난이도 → 선수 개념 먼저 → 이름 순이다. 상태는 보는 회원 기준이고 비회원은 모두 TODO. 개념 탭과 같은 범위로 볼 수 있다. LLM을 부르지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [LearningPathResponse](#learningpathresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/levels

**분석의 수준별 설명 상태** · 권한: 공개

수준 3개(BEGINNER → JUNIOR → SENIOR)의 상태. 원래 수준은 ORIGINAL, 작업이 없으면 NONE. canRequest는 주인이고 분석이 DONE이며 오늘 분석 한도가 남았을 때만 true다. 분석 상세를 볼 수 있는 누구나(비회원·비밀 링크 포함) 본다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [LevelsResponse](#levelsresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/levels/{level}

**다른 수준 설명 요청 (수준 전환)** · 권한: 로그인

내 DONE 분석의 개요·파일·흐름 설명을 다른 수준으로 백그라운드에서 만든다. 개요 → focusFileId 파일 → 나머지 파일 → 흐름 순으로 만들고 단위마다 바로 저장한다. 오늘 분석 한도를 1회 쓰고, 만든 단위가 0으로 끝나면(실패·취소) 한도에서 빠진다. FAILED·CANCELED 수준이나 끝난 뒤 단위가 늘어 빠진 단위가 있는 DONE 수준을 다시 요청하면 빠진 단위만 만든다 (#465).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `level` | path | 필수 | string: BEGINNER · JUNIOR · SENIOR | 만들 수준 | `SENIOR` |

**요청 본문** (`application/json`, 선택): [LevelRequest](#levelrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (status PENDING) | [LevelRunResponse](#levelrunresponse) |
| 400 | level 값이 틀림, focusFileId가 이 분석의 설명 있는 파일이 아님 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·삭제된 분석·남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (ANALYSIS_014), 원래 수준이거나 만드는 중이거나 빠진 단위가 없는 DONE (ANALYSIS_015), 다른 수준이 진행 중 (ANALYSIS_016) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 분석 한도를 다 씀 (ANALYSIS_429) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/analyses/{id}/levels/{level}

**수준 설명 작업 취소** · 권한: 로그인

PENDING·RUNNING 작업을 CANCELED로 바꾼다. 이미 만든 단위는 남고, 만든 단위가 0이면 한도에서 빠진다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `level` | path | 필수 | string: BEGINNER · JUNIOR · SENIOR | 취소할 수준 | `SENIOR` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 취소됨 | - |
| 400 | level 값이 틀림 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·삭제된 분석·남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 취소할 작업이 없음 (ANALYSIS_017) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/map

**분석 지도 (층 → 모듈 → 파일)** · 권한: 공개

파일을 층 묶음(화면·API 입구·서비스·데이터·설정·테스트·기타)과 폴더 모듈로 묶고 AI 한 줄 요약을 붙인다 (AX-1 AC18). 주인이 아니면 선별 파일과 그 파일이 속한 모듈·층만 준다 (AC21). 요약이 아직 없으면 null이다. 주인이고 비교할 이전 분석이 있으면 파일·모듈 변화(change·changed)·기준(base)·지워진 파일을 붙이고, changed=true면 바뀐 파일과 그 모듈·층만 준다 (AC32·AC33).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `changed` | query | 선택 | boolean | true면 기준 분석과 비교해 바뀐(추가·변경) 파일만 (기본 `false`) | - |
| `base` | query | 선택 | integer(int64) | 비교할 기준 분석 ID (예전 "바뀐 부분" 주소의 base, AC42). 주인만, 같은 프로젝트의 다른 DONE 분석이어야 하고 아니면 기본 기준을 쓴다 | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AnalysisMapResponse](#analysismapresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/pitch

**프로젝트 소개 자료 조회** · 권한: 로그인

내 분석의 소개 자료. 요청한 적이 없으면 status NONE. DONE이 아니면 content는 null. 관련 카드는 지금 숨김이 아닌 카드만 준다. 화면은 PENDING이면 3초마다 다시 부른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PitchResponse](#pitchresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/pitch

**프로젝트 소개 자료 요청** · 권한: 로그인

내 DONE 분석의 코드를 근거로 30초·2분 소개 스크립트와 기술 선택 이유(2~6개, 근거 코드 포함) 생성을 접수하고 바로 202를 준다. 생성은 백그라운드에서 진행되며 GET으로 확인한다. 처음 만들기(NONE)·다시 시도(FAILED, 횟수 안 씀)·다시 만들기(DONE, 분석당 2회)를 상태로 고른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (status PENDING) | [PitchResponse](#pitchresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님, 이미 만드는 중(PENDING) (PITCH_409) | [ErrorResponse](#errorresponse) |
| 429 | DONE 다시 만들기 횟수를 모두 씀 (PITCH_429), FAILED 다시 시도 3회를 모두 씀 (PITCH_002, WP-2) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한이라 FAILED 다시 시도를 잠시 받지 않음 (LLM_001, WP-2b) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/analyses/{id}/pitch/script

**소개 스크립트 고치기** · 권한: 로그인

내가 고친 30초·2분 소개를 저장한다. AI 원본(content)은 그대로 두고 editedScript로 따로 준다. 다시 만들어도 고친 글은 남는다. 포트폴리오 Markdown은 고친 글을 쓴다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [PitchScriptRequest](#pitchscriptrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장함 (소개 자료 조회와 같은 응답) | [PitchResponse](#pitchresponse) |
| 400 | shortScript 1~600자·longScript 1~3,000자 밖 (COMMON_400, details.shortScript·longScript) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 소개 자료가 DONE이 아님 (PITCH_001) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/analyses/{id}/pitch/script

**고친 소개 스크립트 지우기** · 권한: 로그인

고친 글을 지워 AI 원본으로 되돌린다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 지움 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 소개 자료가 DONE이 아님 (PITCH_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/portfolio

**포트폴리오 Markdown 내보내기** · 권한: 로그인

내 분석의 요약·30초·2분 소개·기술 선택 이유(GitHub 저장소면 커밋 고정 링크)·구조·면접 예상 질문(DONE일 때)을 Markdown 파일로 준다. 소개 자료가 DONE이 아니면 409. LLM을 부르지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | Markdown 파일 (Content-Disposition attachment, filename*=UTF-8) | string (`text/markdown`) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 소개 자료가 DONE이 아님 (PITCH_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/portfolio.md

**포트폴리오 Markdown 내보내기** · 권한: 로그인

내 DONE 분석을 포트폴리오 Markdown 파일로 준다: 프로젝트 요약, 기술 스택, 한 장 그림(개요 레이어 순서의 Mermaid flowchart), 증명된 역량(이 분석에 붙은 숨기지 않은 공개 개념), 내가 답한 면접 질문(지금 묶음, 질문마다 가장 최근 원래 답). 소개 자료가 없어도 되고 AI를 쓰지 않는다. 파일 이름은 Content-Disposition filename*(UTF-8).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | Markdown 첨부 | string (`text/markdown`) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 남의 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 끝나지 않음 (ANALYSIS_031) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/practice-tasks

**실무 수준으로 고쳐 보기 과제** · 권한: 로그인

선정 파일 원문을 규칙으로 훑어 고쳐 볼 곳을 최대 3개 준다(비밀값 하드코딩, MyBatis ${}, 빈 catch, 같은 클래스의 @Transactional 호출, 필드 주입 @Autowired, 확인 없는 테스트, System.out·printStackTrace, console.log, SELECT * 순). 규칙마다 하나가 원칙이고 2개가 안 되면 같은 규칙의 다른 곳으로 채운다. 테스트 파일은 확인 없는 테스트 규칙만 보고, 선정 밖 테스트 파일은 주인에게만 알린다. 비밀값은 돌려주지 않고 줄 번호만 준다. AI를 쓰지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 과제 (못 찾으면 빈 배열) | [PracticeTasksResponse](#practicetasksresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 볼 수 없는 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/questions

**내 코드 질문 목록** · 권한: 로그인

그 분석에 내가 한 질문만 최신순으로 준다 (답을 만든 것만, WP-11 AC29).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseCodeQuestionResponse](#pageresponsecodequestionresponse) |
| 401 | 비회원 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·지운 분석·볼 수 없는 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/questions

**코드 질문하기** · 권한: 로그인

DONE 분석의 코드에 대해 묻고 파일:줄 출처가 붙은 답을 받는다. 주인은 인덱스 전체(선정 밖 포함), 주인이 아닌 회원(공개 분석·비밀 링크)은 선정 파일만 근거로 쓴다. 근거가 없으면 found=false와 안내 문구. 하루 20회(LLM 실패 제외, WP-11 K2). conversationId를 주면 그 대화의 다음 턴으로 이어 묻고 직전 3턴을 기억한다 (WP-15, Spring AI ChatClient·RAG).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 선정 파일 안에서 묻는다 | - |
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [AskQuestionRequest](#askquestionrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 답 저장 | [CodeQuestionResponse](#codequestionresponse) |
| 400 | 질문 빈 값·500자 초과, 줄 범위 잘못, presetKey가 entry·storage·errors 밖, 대화에 답을 받은 턴이 10개 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 비회원 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·지운 분석·볼 수 없는 분석, 볼 수 없는 fileId, 없는·남의·다른 분석의 대화나 답을 받은 턴이 없는 대화 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 끝나지 않음 (ANALYSIS_031), 같은 대화에 답을 기다리는 질문 (QA_409) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 코드 질문 한도 소진 (QA_429) | [ErrorResponse](#errorresponse) |
| 502 | LLM 실패. 질문은 FAILED로 남고 한도에 세지 않는다 (QA_502) | [ErrorResponse](#errorresponse) |
| 503 | AI 기능 비상 정지·서비스 하루 상한 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/rerun

**실패한 저장소 분석 재실행** · 권한: 로그인

FAILED로 끝난 내 저장소 URL 분석을 같은 주소·수준·제목·메모로 새 분석으로 다시 접수하고 202를 준다. 실패한 분석은 삭제된다(F-19 삭제와 같음). 새 분석은 비공개이고 오늘 요청 1회로 센다. ZIP 분석은 원본을 보관하지 않아 다시 올려야 한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 새 분석 접수됨 | [CreateAnalysisResponse](#createanalysisresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석(공개·팀 공유여도), 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | ZIP 분석이거나 FAILED가 아닌 분석 (ANALYSIS_008) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 분석 요청 횟수를 다 씀 (ANALYSIS_429) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/routes

**모든 요청 경로** · 권한: 공개

찾은 API마다 코드로 이은 단계(FE 호출 → 컨트롤러 → 서비스 → 매퍼 → XML)와 AI가 쓴 단계 문장·근거 줄 (AX-1 AC24). 간선이 끊긴 곳에서 멈추고, grounded=false인 단계는 이름 일부를 코드에서 찾지 못한 "추정"이다. 주인이 아니면 단계 파일이 모두 선별 파일인 경로만 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11) | - |
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [RoutesResponse](#routesresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/search

**분석 안 코드 검색** · 권한: 공개

경로나 줄 내용에 검색어가 글자 그대로(대소문자 무시, 정규식 아님) 들어간 곳. 주인은 인덱스 전체(선정 밖 포함), 그 밖(공개 분석·비밀 링크)은 선정 파일만 찾는다. 파일마다 줄 5개·전체 50개까지 (WP-11 K3).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `q` | query | 선택 | string | 검색어 (trim 후 2~50자) | `transaction` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 검색 성공 | [CodeSearchResponse](#codesearchresponse) |
| 400 | 검색어가 2자 미만·50자 초과 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 볼 수 없는 분석, 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 끝나지 않음 (ANALYSIS_031) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/share-links

**비밀 링크 목록** · 권한: 로그인

내 분석의 비밀 링크를 만든 최신순으로 준다. 활성 링크는 모두, 만료·취소 링크는 최근 50개만 준다. 토큰·해시는 주지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 (없으면 빈 배열) | [ShareLinkResponse](#sharelinkresponse)[] |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 삭제된 분석, 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/share-links

**비밀 링크 만들기** · 권한: 로그인

내 DONE 분석(공개·비공개 무관)을 링크를 가진 사람만 보게 하는 비밀 링크를 만든다. 토큰 원문은 이 응답에서만 주고 서버는 SHA-256 해시만 저장한다. 링크를 가진 사람은 공개 분석의 남과 같은 범위(선별 파일만, 메모 없음)로 본다. 활성 링크는 분석당 5개까지.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [CreateShareLinkRequest](#createsharelinkrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 만듦 | [ShareLinkCreatedResponse](#sharelinkcreatedresponse) |
| 400 | expiresInDays가 1·7·30이 아님 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 삭제된 분석, 남의 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아님 (ANALYSIS_006), 활성 링크가 이미 5개 (ANALYSIS_012) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/analyses/{id}/share-links/{linkId}

**비밀 링크 취소** · 권한: 로그인

링크를 취소한다(REVOKED). 기록은 남는다. 이미 취소한 링크도 204다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `linkId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 취소함 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석·삭제된 분석·남의 분석 (ANALYSIS_404), 이 분석의 링크가 아님 (ANALYSIS_013) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/status

**분석 진행 상태** · 권한: 로그인

내 분석 또는 공개·완료된 남의 분석의 단계·진행률·실패 사유·저장소 주소. 진행 화면이 2초마다 폴링한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AnalysisStatusResponse](#analysisstatusresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/structure

**구조 그래프** · 권한: 공개

선별 파일 사이의 의존 관계(Java 타입 참조·MyBatis XML·JS import·FE→API 호출)를 코드에서 확정한 것만 간선으로 준다. 확정하지 못한 연결은 사유와 함께 unresolved에 담는다. 요청 때 계산하며 DB에 저장하지 않는다(DONE 분석은 서버 메모리에 캐시). 파일이 없으면 세 배열이 비고, 개요가 없으면 FE→API 판정을 건너뛴다. scope=all이면 주인에게 인덱스 파일 전체(선별 밖은 selected=false)를 주고 노드·간선 상한을 넘으면 자른다 (WP-5 AC15).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 (WP-1 P11). 활성 링크의 분석이면 비공개여도 공개 분석과 같은 범위로 본다 | - |
| `id` | path | 필수 | integer(int64) | - | - |
| `scope` | query | 선택 | string: selected · all | 범위 (WP-5 AC15). selected(기본)는 선별 파일만, all은 인덱스 파일 전체(주인만. 남의 분석은 선별 파일만) (기본 `selected`) | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AnalysisStructureResponse](#analysisstructureresponse) |
| 400 | scope가 selected·all이 아님 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 삭제된 분석, 볼 수 없는 남의 분석(비공개·미완료·주인 탈퇴) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 503 | 동시 계산 상한이 차서 기다려도 자리가 나지 않음 (ANALYSIS_007) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/analyses/{id}/visibility

**분석 공개 설정** · 권한: 로그인

공개하면 완료 때 기록된 피드 활동이 팔로워에게 보이고, 다른 회원이 읽기 전용으로 열람할 수 있다. 공개는 DONE일 때만 되고, 비공개는 상태와 관계없이 된다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [UpdateVisibilityRequest](#updatevisibilityrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 바뀜 | [VisibilityResponse](#visibilityresponse) |
| 400 | isPublic 누락·null (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석(공개여도), 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | DONE이 아닌 분석을 공개로 바꾸려 함 (ANALYSIS_006) | [ErrorResponse](#errorresponse) |

#### `GET` /api/analyses/{id}/visibility/preview

**공개 전 미리보기** · 권한: 로그인

내 DONE 분석을 공개하면 남·비회원에게 보일 선별 파일(경로·레이어·가린 값 수)과, 보이지 않는 선별 밖 파일 수를 준다 (WP-1 AC7). 공개 확인 창이 쓴다. LLM을 부르지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [VisibilityPreviewResponse](#visibilitypreviewresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 분석, 다른 회원의 분석(공개여도), 삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | DONE이 아닌 분석 (ANALYSIS_006) | [ErrorResponse](#errorresponse) |

#### `GET` /api/cover-letters/{id}

**자소서 검증 결과** · 권한: 로그인

문장별 라벨(CONFIRMED·PARTIAL·NOT_FOUND·NOT_CODE)·근거·관련 카드·과장 경고, 예상 면접 질문, 자소서에 없는 강점. MATERIAL이면 쓸 거리·빈칸 질문·STAR 뼈대. 원문을 저장하지 않았으면 문장 text는 null이고 claim만 있다. 화면은 PENDING이면 3초마다 다시 부른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [CoverLetterResponse](#coverletterresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 검증, 다른 회원의 검증 (관리자도 같다) (COVER_LETTER_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/cover-letters/{id}

**자소서 검증 지우기** · 권한: 로그인

검증 기록을 완전히 지운다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 지움 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 검증, 다른 회원의 검증 (COVER_LETTER_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/cover-letters/{id}/interview-questions

**자소서로 면접 질문 만들기** · 권한: 로그인

코드 근거 확인을 끝낸 내 자소서(CHECK·DONE)의 강조 문장(확인됨 → 일부 → 못 찾음 순, 코드와 무관한 문장 제외 최대 3개)에서 면접 질문 3개를 만들어 그 분석의 면접 목록에 붙인다. 바로 202를 주고 백그라운드에서 처리하며 GET /api/cover-letters/{id}의 questionStatus로 확인한다. 만든 질문은 GET /api/analyses/{id}/interview에 coverLetterId·coverLetterSentenceNo와 함께 나오고, 면접 질문 다시 만들기가 보관하지 않는다. 검증 하나에 한 번만 만든다 (FAILED면 다시 요청). 요청 본문은 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (questionStatus PENDING) | [CoverLetterQuestionsAcceptedResponse](#coverletterquestionsacceptedresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 검증, 다른 회원의 검증 (COVER_LETTER_404) | [ErrorResponse](#errorresponse) |
| 409 | DONE인 자소서 확인(CHECK)이 아님, 코드와 관련된 문장이 없음, 이미 만들었거나 만드는 중 (COVER_LETTER_409, 이유는 message) | [ErrorResponse](#errorresponse) |
| 503 | LLM 비상 스위치·서비스 하루 상한 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/cover-letters/{id}/original

**자소서 원문 지우기** · 권한: 로그인

저장한 원문만 지운다. 라벨·근거·주장 요약은 남는다. 원문이 이미 없어도 204.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 지움 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 검증, 다른 회원의 검증 (COVER_LETTER_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/cover-letters/{id}/review

**자소서 카드를 면접 전 복습에 추가** · 권한: 로그인

DONE CHECK 검증에서 코드로 확인된(CONFIRMED·PARTIAL) 문장의 카드와 자소서에 없는 강점의 카드를 내일부터 복습 계획(사유 INTERVIEW)에 넣는다. 숨긴 카드는 빼고, 이미 복습 중(TODO)인 카드는 건너뛴다. 요청 본문은 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 추가함 (카드가 없으면 added·skipped 0) | [CoverLetterReviewResponse](#coverletterreviewresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 검증, 다른 회원의 검증 (COVER_LETTER_404) | [ErrorResponse](#errorresponse) |
| 409 | DONE인 자소서 확인(CHECK)이 아님 (COVER_LETTER_409) | [ErrorResponse](#errorresponse) |

#### `GET` /api/interview-answers/{answerId}

**면접 답·피드백 조회** · 권한: 로그인

내 답 하나와 AI 피드백. DONE이 아니면 feedback은 null. 화면은 PENDING이면 3초마다 다시 부른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `answerId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [InterviewAnswerResponse](#interviewanswerresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 답, 다른 회원의 답, 삭제된 분석의 답 (INTERVIEW_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/interview-answers/{answerId}/retry

**면접 답 피드백 다시 시도** · 권한: 로그인

FAILED 답의 피드백을 같은 답으로 다시 만든다. 202를 바로 주고 GET으로 확인한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `answerId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (status PENDING) | [InterviewAnswerResponse](#interviewanswerresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 답, 다른 회원의 답, 삭제된 분석의 답 (INTERVIEW_404) | [ErrorResponse](#errorresponse) |
| 409 | FAILED가 아님, 질문을 다시 만드는 중, 그 질문에 피드백을 만드는 중인 다른 답이 있음 (INTERVIEW_001) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 면접 답 피드백 하루 한도를 모두 씀 (INTERVIEW_002, F-28a). 409보다 뒤에 판정 | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2) | [ErrorResponse](#errorresponse) |

#### `POST` /api/interview-questions/{questionId}/answers

**면접 답 보내기** · 권한: 로그인

내 분석의 면접 질문에 답을 보내고 바로 202를 준다. AI 피드백(짚은·빠진 포인트, 개념 오류, 보완 방향)은 백그라운드에서 만들며 GET /api/interview-answers/{id}로 확인한다. 빠지거나 틀린 개념은 복습 계획에 자동으로 넣는다(사유 INTERVIEW).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `questionId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [InterviewAnswerRequest](#interviewanswerrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (status PENDING) | [InterviewAnswerResponse](#interviewanswerresponse) |
| 400 | 답이 없거나 앞뒤 공백을 뗀 뒤 10자 미만·2,000자 초과 (details.answer), elapsedSeconds가 0~3600 밖 (details.elapsedSeconds), followUpOf가 꼬리 질문이 있는 이 질문의 내 원래 답이 아님 (details.followUpOf) (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 질문, 다른 회원 분석의 질문, 삭제된 분석의 질문 (INTERVIEW_404) | [ErrorResponse](#errorresponse) |
| 409 | 질문을 다시 만드는 중이거나 그 질문에 피드백을 만드는 중인 답이 있음 (INTERVIEW_001) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 면접 답 피드백 하루 한도를 모두 씀 (INTERVIEW_002, F-28a). 409보다 뒤에 판정 | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2) | [ErrorResponse](#errorresponse) |

#### `POST` /api/interview-questions/{questionId}/transcriptions

**면접 음성 답 받아쓰기** · 권한: 로그인

내 분석의 면접 질문에 녹음한 답을 글로 받아쓴다. 음성은 받아쓰기 공급자(OpenAI)에만 보내고 서버에 저장하지 않으며 응답 뒤 버린다. 받아쓴 글을 고쳐 POST /api/interview-questions/{questionId}/answers로 보내면 일반 답과 같은 피드백을 탄다. 기본 mock 프로필은 고정 글을 돌려준다. 하루 한도(ai-limits.speech)는 성공만 센다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `questionId` | path | 필수 | integer(int64) | - | - |
| `durationSeconds` | query | 필수 | number(double) | 브라우저가 잰 녹음 길이(초, 0 초과 180 이하). 필수, 없으면 SPEECH_400. multipart 폼 필드로 보낸다(쿼리 문자열도 받는다) | `42.5` |

**요청 본문** (`multipart/form-data`, 선택): object

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `audio` | string(binary) | 선택 | 녹음 파일 (webm·ogg·mp4·m4a, 10MB·3분 이하) | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 받아쓰기 성공 | [TranscriptionResponse](#transcriptionresponse) |
| 400 | audio 파트가 없거나 비었음, webm·ogg·mp4·m4a가 아님, durationSeconds가 0 이하·180초 초과 (SPEECH_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 질문, 다른 회원 분석의 질문, 삭제된 분석의 질문 (INTERVIEW_404) | [ErrorResponse](#errorresponse) |
| 409 | 같은 회원이 앞서 보낸 받아쓰기가 아직 진행 중 (SPEECH_409) | [ErrorResponse](#errorresponse) |
| 413 | 음성 파일이 10MB 초과 (SPEECH_413, multipart 상한에 먼저 걸리면 COMMON_413) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 받아쓰기 하루 한도를 모두 씀 (SPEECH_429). 업로드가 한꺼번에 몰리면 COMMON_429와 Retry-After (MultipartConcurrencyFilter) | [ErrorResponse](#errorresponse) |
| 502 | 받아쓰기 공급자 실패·공급자 없음. 하루 한도를 차감하지 않는다 (SPEECH_502) | [ErrorResponse](#errorresponse) |
| 503 | 비상 스위치·서비스 전체 하루 토큰 상한으로 AI 요청을 잠시 받지 않음 (LLM_001, WP-2) | [ErrorResponse](#errorresponse) |

#### `GET` /api/projects

**내 프로젝트 목록** · 권한: 로그인

삭제하지 않은 분석이 하나 이상 있는 내 프로젝트를 마지막 분석 요청 최신순으로 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseProjectSummaryResponse](#pageresponseprojectsummaryresponse) |
| 400 | page·size 범위 밖 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/projects/{id}

**프로젝트 상세** · 권한: 로그인

프로젝트 정보, 버전(번호 내림차순), 삭제하지 않은 분석(요청 최신순). 아직 버전이 없는 분석은 versionId가 null이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ProjectDetailResponse](#projectdetailresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 프로젝트, 남의 프로젝트, 분석을 모두 삭제한 프로젝트 (PROJECT_404) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/projects/{id}

**프로젝트 이름 바꾸기** · 권한: 로그인

분석의 제목은 바뀌지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [UpdateProjectRequest](#updateprojectrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 바뀜 | [UpdateProjectResponse](#updateprojectresponse) |
| 400 | 이름이 비었거나 100자 초과 (COMMON_400, details.name) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 프로젝트, 남의 프로젝트, 분석을 모두 삭제한 프로젝트 (PROJECT_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/projects/{id}

**프로젝트 삭제** · 권한: 로그인

프로젝트 안의 분석을 모두 분석 삭제(F-19)와 같이 지운다(soft delete + 파일·흐름·개념 연결·질문 삭제). 프로젝트는 목록·상세에서 사라진다. 진행 중인 분석이 하나라도 있으면 아무것도 지우지 않는다 (WP-11 U16).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 프로젝트, 남의 프로젝트, 분석을 모두 삭제한 프로젝트 (PROJECT_404) | [ErrorResponse](#errorresponse) |
| 409 | 진행 중인 분석이 있음 (PROJECT_409) | [ErrorResponse](#errorresponse) |

#### `GET` /api/projects/{id}/latest-commit

**새 커밋 배지** · 권한: 로그인

저장소 프로젝트의 브랜치(없으면 기본 브랜치, WP-4 AC23) 최신 커밋을 분석한 최신 커밋과 비교한다. 조회 결과(실패 포함)는 5분 동안 다시 쓰고 외부 요청을 하지 않는다. 조회 실패·비공개로 바뀜·분석한 커밋 없음은 UNKNOWN, ZIP 프로젝트는 NOT_SUPPORTED이며 모두 200이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [LatestCommitResponse](#latestcommitresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 프로젝트, 남의 프로젝트, 분석을 모두 삭제한 프로젝트 (PROJECT_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/projects/{id}/merge

**프로젝트 합치기** · 권한: 로그인

이 프로젝트의 분석·버전을 대상 프로젝트로 옮기고 이 프로젝트를 없앤다. 같은 커밋 버전은 하나로 합치고, 대상의 버전 번호는 만든 시각 순으로 1부터 다시 매긴다. 분석 제목은 그대로다 (WP-11 U16).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [MergeProjectRequest](#mergeprojectrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 합친 뒤 대상 프로젝트 상세 | [ProjectDetailResponse](#projectdetailresponse) |
| 400 | targetProjectId 없음·같은 프로젝트 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 원본·대상 중 하나가 없는 프로젝트, 남의 프로젝트, 분석을 모두 삭제한 프로젝트 (PROJECT_404) | [ErrorResponse](#errorresponse) |
| 409 | 원본·대상 중 하나에 진행 중인 분석이 있음 (PROJECT_409) | [ErrorResponse](#errorresponse) |

#### `GET` /api/public-analyses

**공개 분석 목록** · 권한: 공개

공개로 바꾼 완료(DONE) 분석을 최신순으로 페이지 조회한다. 삭제한 분석과 탈퇴한 회원의 분석, 비밀 링크로만 볼 수 있는 비공개 분석은 나오지 않는다. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `userId` | query | 선택 | integer(int64) | 이 회원의 공개 분석만. 탈퇴했거나 없는 회원이면 빈 목록 | `7` |
| `keyword` | query | 선택 | string | 제목·프로젝트 이름 부분 일치 (trim 후 50자 이하, 대소문자 무시) (길이 0~50자) | `블로그` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponsePublicAnalysisItemResponse](#pageresponsepublicanalysisitemresponse) |
| 400 | 검색어 50자 초과, 페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |

#### `GET` /api/share-links/current

**비밀 링크 확인** · 권한: 공개

X-Share-Token 헤더의 토큰이 가리키는 분석 id와 만료 시각. 비회원도 부른다. FE /shared 화면이 분석 화면으로 옮길 때 쓴다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `X-Share-Token` | header | 선택 | string | 비밀 링크 토큰 원문 | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 열린 링크 | [ShareLinkCurrentResponse](#sharelinkcurrentresponse) |
| 404 | 토큰 없음, 만료·취소된 링크, 볼 수 없는 분석(삭제·주인 탈퇴) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/ai-usage

**오늘 AI 사용량** · 권한: 로그인

오늘(Asia/Seoul) 기능별 하루 한도·쓴 횟수·남은 횟수를 준다. 실패한 요청은 세지 않고 삭제한 분석은 센다. 시연 계정(설정 ai-limits.exempt-user-ids)은 한도가 ai-limits.exempt-limit이다. 횟수는 다음 날 0시에 다시 채워진다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AiUsageResponse](#aiusageresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

### 공유 미리보기

#### `GET` /api/og/analyses/{id}

**공개 분석 OG HTML** · 권한: 공개

비회원이 볼 수 있는 공개 분석만 채운다. 그 밖(비공개·삭제·없음·진행 중)은 사이트 기본 메타

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | string | 분석 ID (숫자가 아니면 사이트 기본) | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 분석 제목·개요 요약 메타, 또는 사이트 기본 메타 | string (`text/html`) |

#### `GET` /api/og/site

**사이트 기본 OG HTML** · 권한: 공개

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 사이트 기본 메타 | string (`text/html`) |

#### `GET` /api/og/users/{id}

**프로필 OG HTML** · 권한: 공개

닉네임·소개만 쓴다. 탈퇴·없는 회원은 사이트 기본 메타

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | string | 회원 ID (숫자가 아니면 사이트 기본) | `3` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 닉네임·소개 메타, 또는 사이트 기본 메타 | string (`text/html`) |

### 피드

#### `GET` /api/feed

**내 피드** · 권한: 로그인

팔로우한 사람이 공개한 분석·남긴 리뷰·찜한 카드·쓴 글·챌린지 참여/달성을 활동 시각 최신순(같으면 활동 id 내림차순)으로 페이지 조회한다. 내 활동은 넣지 않는다. 대상을 지금 볼 수 없으면(비공개·삭제된 분석, 지운 리뷰·글·챌린지, 해제한 찜, 공개가 아닌 카드) 목록과 total에서 뺀다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseFeedItemResponse](#pageresponsefeeditemresponse) |
| 400 | 페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |

### 팔로우

#### `GET` /api/users/{id}/follow

**팔로우 상태** · 권한: 공개

회원의 팔로워·팔로잉 수와 로그인한 내가 팔로우 중인지 조회한다. 비로그인도 쓸 수 있고, 비로그인·내 프로필이면 following은 false다. 토큰이 깨졌거나 만료되면 비로그인과 같다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 회원 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [FollowStatusResponse](#followstatusresponse) |
| 404 | 없거나 탈퇴한 회원 (USER_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/users/{id}/follow

**팔로우** · 권한: 로그인

회원을 팔로우한다. 이미 팔로우 중이어도 200(멱등)이다. 수는 대상 회원 기준이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팔로우할 회원 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 팔로우 상태 | [FollowStatusResponse](#followstatusresponse) |
| 400 | 자기 자신 (USER_002) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 탈퇴한 회원 (USER_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/users/{id}/follow

**언팔로우** · 권한: 로그인

팔로우를 푼다. 팔로우하지 않은 회원이어도 200(멱등)이다. 수는 대상 회원 기준이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 언팔로우할 회원 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 팔로우 상태 | [FollowStatusResponse](#followstatusresponse) |
| 400 | 자기 자신 (USER_002) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 탈퇴한 회원 (USER_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/{id}/followers

**팔로워 목록** · 권한: 공개

회원을 팔로우하는 사람을 팔로우한 시각 최신순(같으면 회원 id 내림차순)으로 페이지 조회한다. 비로그인도 쓸 수 있다. 항목의 following은 로그인한 내가 그 회원을 팔로우 중인지다 (UX-17 AC38).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 회원 ID | `7` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseFollowUserResponse](#pageresponsefollowuserresponse) |
| 400 | 페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 탈퇴한 회원 (USER_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/{id}/followings

**팔로잉 목록** · 권한: 공개

회원이 팔로우하는 사람을 팔로우한 시각 최신순(같으면 회원 id 내림차순)으로 페이지 조회한다. 비로그인도 쓸 수 있다. 항목의 following은 로그인한 내가 그 회원을 팔로우 중인지다 (UX-17 AC38).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 회원 ID | `7` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseFollowUserResponse](#pageresponsefollowuserresponse) |
| 400 | 페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 탈퇴한 회원 (USER_404) | [ErrorResponse](#errorresponse) |

### 개념 카드

#### `GET` /api/concept-tracks

**개념 카드 트랙 목록** · 권한: 공개

트랙(주제별 읽는 순서가 정해진 카드 묶음)을 정해진 순서로 조회한다. 항목마다 공개 카드 수가 있고, 로그인하면 그중 한 번이라도 읽은 카드 수(readCount)를 함께 받는다. 비로그인은 readCount가 0이다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ConceptTrackSummaryResponse](#concepttracksummaryresponse)[] |

#### `GET` /api/concept-tracks/{key}

**개념 카드 트랙 상세** · 권한: 공개

트랙의 공개 카드를 읽는 순서대로 조회한다. 로그인하면 카드마다 읽음 여부와 아직 읽지 않은 첫 카드(nextConceptId)를 받는다. 비로그인은 모두 읽지 않음이고 nextConceptId는 첫 카드다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `key` | path | 필수 | string | 트랙 key | `web-basics` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ConceptTrackDetailResponse](#concepttrackdetailresponse) |
| 404 | 없는 트랙 key (CONCEPT_007) | [ErrorResponse](#errorresponse) |

#### `GET` /api/concepts

**개념 카드 목록·검색** · 권한: 공개

공개(PUBLISHED) 카드를 키워드(이름·요약 부분 일치)·카테고리·난이도로 거르고 인기순(찜 수→평점) 또는 최신순으로 페이지 조회한다. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `keyword` | query | 선택 | string | 이름·요약 부분 일치 검색어 (trim 후 50자 이하, 대소문자 무시) (길이 0~50자) | `jwt` |
| `category` | query | 선택 | string | 카테고리 (java, spring, web, security, mybatis, vue, database, javascript, tooling, typescript, react, cs). 없는 값이면 빈 목록 (길이 0~50자) | `security` |
| `difficulty` | query | 선택 | string: BEGINNER · JUNIOR · SENIOR | 난이도 | `JUNIOR` |
| `sort` | query | 선택 | string: POPULAR · LATEST · LEVEL_FIRST | 정렬 (POPULAR: 찜 수→평점, LATEST: 최신 등록, LEVEL_FIRST: 내 수준 난이도 카드 먼저 그 안은 인기순). 생략하면 로그인 회원은 LEVEL_FIRST, 비로그인은 POPULAR. 수준을 모르면 LEVEL_FIRST도 POPULAR로 정렬한다 | `LEVEL_FIRST` |
| `ncsUnit` | query | 선택 | string | NCS 능력단위 코드로 거르기 (K-2a). 없는 코드면 빈 목록 (길이 0~20자) | `2001020211_23v6` |
| `status` | query | 선택 | string: WRONG · PLANNED · LEARNED · READ · NONE | 내 학습 상태로 거르기 (WP-13a G4). NONE은 상태가 없는(처음) 카드. 비로그인이면 무시한다 | `WRONG` |
| `scope` | query | 선택 | string: ALL · MINE | 범위 (WP-13a I8). MINE은 찜했거나 메모가 있거나 학습 상태가 있는 내 카드만. 기본 ALL, 비로그인이면 무시한다 | `MINE` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseConceptSummaryResponse](#pageresponseconceptsummaryresponse) |
| 400 | 검색 조건·페이지 값 오류 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |

#### `GET` /api/concepts/{conceptId}/check

**카드 확인 문항** · 권한: 공개

카드 요약으로 만든 4지선다. 보기는 같은 분류 공개 카드 요약(모자라면 다른 분류)이고 각 보기 글의 카드 이름은 ○○로 가린다. 같은 날 같은 카드는 같은 문항이다. LLM을 부르지 않고 아무것도 저장하지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ConceptCheckResponse](#conceptcheckresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/concepts/{conceptId}/note

**내 카드 메모** · 권한: 로그인

이 카드에 남긴 내 메모. 없으면 content·updatedAt이 null이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ConceptNoteResponse](#conceptnoteresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/concepts/{conceptId}/note

**내 카드 메모 저장** · 권한: 로그인

없으면 만들고 있으면 바꾼다. 앞뒤 공백을 뺀 1~2,000자. 메모는 나만 본다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**요청 본문** (`application/json`, 필수): [ConceptNoteRequest](#conceptnoterequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장한 메모 | [ConceptNoteResponse](#conceptnoteresponse) |
| 400 | 내용이 비었거나 2,000자 초과 (COMMON_400, details.content) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/concepts/{conceptId}/note

**내 카드 메모 삭제** · 권한: 로그인

메모가 없어도 204다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제함 | - |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/concepts/{conceptId}/reviews

**카드 리뷰 목록** · 권한: 공개

공개 카드의 리뷰를 최신순(작성 시각 내림차순)으로 페이지 조회한다. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseConceptReviewResponse](#pageresponseconceptreviewresponse) |
| 400 | 페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/concepts/{conceptId}/reviews

**리뷰 작성** · 권한: 로그인

별점(1~5)과 내용(앞뒤 공백 제외 1~200자)으로 리뷰를 쓴다. 카드당 한 번만 쓸 수 있고, 카드 평균 별점을 다시 계산해 함께 돌려준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**요청 본문** (`application/json`, 필수): [ConceptReviewRequest](#conceptreviewrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 작성 성공 | [ConceptReviewSaveResponse](#conceptreviewsaveresponse) |
| 400 | 별점·내용 검증 실패 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |
| 409 | 이미 이 카드에 리뷰를 남김 (CONCEPT_409) | [ErrorResponse](#errorresponse) |

#### `GET` /api/concepts/{conceptId}/reviews/me

**내 리뷰 조회** · 권한: 로그인

이 카드에 내가 쓴 리뷰. 없으면 204(본문 없음).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 내 리뷰 | [ConceptReviewResponse](#conceptreviewresponse) |
| 204 | 이 카드에 쓴 리뷰가 없음 | - |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/concepts/{conceptId}/reviews/me

**내 리뷰 수정** · 권한: 로그인

내 리뷰의 별점·내용을 바꾼다. 작성 시각과 목록 순서는 그대로이고, 카드 평균 별점을 다시 계산해 돌려준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**요청 본문** (`application/json`, 필수): [ConceptReviewRequest](#conceptreviewrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 수정 성공 | [ConceptReviewSaveResponse](#conceptreviewsaveresponse) |
| 400 | 별점·내용 검증 실패 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는·비공개 카드 (CONCEPT_404) 또는 작성한 리뷰가 없음 (CONCEPT_001) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/concepts/{conceptId}/reviews/me

**내 리뷰 삭제** · 권한: 로그인

내 리뷰를 지우고 다시 계산한 카드 평균 별점·리뷰 수를 돌려준다 (반올림된 평균을 화면이 다시 계산할 수 없어 200).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 삭제 성공 | [ConceptRatingResponse](#conceptratingresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는·비공개 카드 (CONCEPT_404) 또는 작성한 리뷰가 없음 (CONCEPT_001) | [ErrorResponse](#errorresponse) |

#### `POST` /api/concepts/{conceptId}/wish

**카드 찜** · 권한: 로그인

공개 카드를 찜한다. 이미 찜했어도 200(멱등)이다. 새로 찜하면 내일 복습 계획(reason WISH)에 넣어 보고, 넣었으면 reviewPlanDate로 그 날짜를 돌려준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 찜 상태 | [ConceptWishResponse](#conceptwishresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/concepts/{conceptId}/wish

**카드 찜 해제** · 권한: 로그인

찜을 푼다. 찜하지 않은 카드여도 200(멱등)이고 바뀐 찜 수를 돌려준다. 복습 계획은 지우지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `conceptId` | path | 필수 | integer(int64) | 카드 ID | `57` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 찜 상태 | [ConceptWishResponse](#conceptwishresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/concepts/{id}

**개념 카드 상세** · 권한: 공개

공개(PUBLISHED) 카드의 본문·예제 코드·출처와 관련 카드(최대 4개)를 조회한다. 비로그인도 쓸 수 있고, 로그인하면 내 분석(삭제되지 않은 DONE)에서 이 개념이 등장한 위치(최신 10개)를 함께 받는다. 토큰이 깨졌거나 만료되면 비로그인과 같다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 카드 ID | `57` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ConceptDetailResponse](#conceptdetailresponse) |
| 404 | 없는 카드이거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/concepts/{id}/my-questions

**내 문항 목록** · 권한: 로그인

그 카드에 내가 만든 문항 (만든 순, 정답 포함).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [MyQuestionListResponse](#myquestionlistresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/concepts/{id}/my-questions

**내 문항 만들기** · 권한: 로그인

OX(선지 2)·MCQ(선지 4), 질문 5~300자, 카드마다 20개.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [MyQuestionRequest](#myquestionrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 만듦 | [MyQuestionItem](#myquestionitem) |
| 400 | 유형·선지 수·정답 위치·질문 길이 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |
| 409 | 그 카드의 내 문항이 20개 (CONCEPT_005) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/concepts/{id}/my-questions/{qid}

**내 문항 고치기** · 권한: 로그인

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `qid` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [MyQuestionRequest](#myquestionrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 고침 | [MyQuestionItem](#myquestionitem) |
| 400 | 유형·선지 수·정답 위치·질문 길이 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 내 문항이 아님, 남의 문항·다른 카드 (QUIZ_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/concepts/{id}/my-questions/{qid}

**내 문항 지우기** · 권한: 로그인

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `qid` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 지움 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 내 문항이 아님 (QUIZ_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/concepts/{id}/self-explanations

**그 카드의 내 설명 목록** · 권한: 로그인

지운 것 빼고 최근 요청 순 5개.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [SelfExplanationListResponse](#selfexplanationlistresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/concepts/{id}/self-explanations

**내 말로 설명하기 요청** · 권한: 로그인

카드 개념을 내 말로 쓴 글(앞뒤 공백을 뺀 30~1000자)을 받아 202로 접수하고, 실행기에서 LLM이 맞게 짚은 점·빠진 점·틀린 점과 복습 평가 제안을 만든다. 하루 20회(FAILED 제외, 지운 것 포함).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [SelfExplanationRequest](#selfexplanationrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수 (PENDING) | [SelfExplanationAcceptedResponse](#selfexplanationacceptedresponse) |
| 400 | 글이 30자 미만·1000자 초과 (COMMON_400, details.text) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 공개되지 않은 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |
| 429 | 오늘 설명 피드백 한도 소진 (CONCEPT_004) | [ErrorResponse](#errorresponse) |
| 503 | AI 기능 일시 중지·서비스 하루 상한 (LLM_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/ncs-units

**NCS 능력단위 목록** · 권한: 공개

공공데이터포털 NCS(한국산업인력공단)의 개발 6종 세분류 능력단위를 코드 순(세분류별로 모임)으로 조회한다. 항목마다 연결된 공개 카드 수가 있다. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `subClass` | query | 선택 | string | 세분류로 거르기 (없으면 전체) | `응용SW엔지니어링` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [NcsUnitSummaryResponse](#ncsunitsummaryresponse)[] |

#### `GET` /api/ncs-units/{code}

**NCS 능력단위 상세** · 권한: 공개

능력단위의 정의·수준·분류 4단계·출처와 연결된 공개 카드 수를 조회한다. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `code` | path | 필수 | string | NCS 능력단위 코드 | `2001020211_23v6` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [NcsUnitResponse](#ncsunitresponse) |
| 404 | 없는 능력단위 코드 (NCS_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/self-explanations/{id}

**내 설명 보기** · 권한: 로그인

본인 것만. 처리 중(PENDING)이면 화면이 2초마다 다시 부른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [SelfExplanationResponse](#selfexplanationresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없음·남의 것·지운 것 (CONCEPT_006) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/self-explanations/{id}

**내 설명 지우기** · 권한: 로그인

글과 결과를 지운다. 오늘 하루 한도에는 그대로 센다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 지움 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없음·남의 것·이미 지움 (CONCEPT_006) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/{userId}/wishes

**회원의 찜 목록** · 권한: 공개

회원이 찜한 공개(PUBLISHED) 카드를 찜한 시각 최신순으로 페이지 조회한다. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `userId` | path | 필수 | integer(int64) | 회원 ID | `3` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseConceptSummaryResponse](#pageresponseconceptsummaryresponse) |
| 400 | 페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 탈퇴한 회원 (USER_404) | [ErrorResponse](#errorresponse) |

### 인증

#### `POST` /api/auth/login

**로그인** · 권한: 공개

Access 토큰과 회원 정보를 본문으로, Refresh 토큰을 HttpOnly 쿠키 refresh_token(Path=/api/auth, 14일)으로 준다.

**요청 본문** (`application/json`, 필수): [LoginRequest](#loginrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 로그인 성공 | [LoginResponse](#loginresponse) |
| 400 | 이메일·비밀번호 누락 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 이메일 없음·비밀번호 불일치·탈퇴 회원 (AUTH_001) | [ErrorResponse](#errorresponse) |
| 429 | 같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, WP-2) | [ErrorResponse](#errorresponse) |

#### `POST` /api/auth/logout

**로그아웃** · 권한: 공개

이 기기의 Refresh 토큰을 폐기하고 쿠키를 지운다. 쿠키가 없어도 204.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `refresh_token` | cookie | 선택 | string | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 로그아웃 완료 | - |
| 429 | 같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, WP-2) | [ErrorResponse](#errorresponse) |

#### `POST` /api/auth/logout-all

**모든 기기에서 로그아웃** · 권한: 로그인

이 회원의 모든 Refresh 토큰을 폐기하고 이 브라우저의 쿠키를 지운다. 다른 기기는 Access 토큰이 끝나면 로그아웃된다 (WP-3 AC18).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 로그아웃 완료 | - |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `POST` /api/auth/password

**비밀번호 변경** · 권한: 로그인

현재 비밀번호를 확인하고 바꾼다. 이 회원의 모든 Refresh 토큰을 폐기하고 새로 로그인한 것처럼 Access 토큰과 refresh_token 쿠키를 다시 준다. 다른 기기는 Access 토큰이 끝나면(최대 30분) 로그아웃된다 (WP-3 AC17).

**요청 본문** (`application/json`, 필수): [ChangePasswordRequest](#changepasswordrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 변경 성공 | [LoginResponse](#loginresponse) |
| 400 | 현재 비밀번호 틀림 (USER_001, details.currentPassword), 새 비밀번호가 규칙에 안 맞거나 현재와 같음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료·탈퇴 회원 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 시연 계정 (USER_005) | [ErrorResponse](#errorresponse) |
| 429 | 같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, 10분에 5회) | [ErrorResponse](#errorresponse) |

#### `POST` /api/auth/refresh

**토큰 재발급** · 권한: 공개

refresh_token 쿠키로 새 Access 토큰을 받고, Refresh 토큰도 새로 바꾼다(회전). 앱 시작 시 세션 복원에도 쓴다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `refresh_token` | cookie | 선택 | string | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 재발급 성공 | [LoginResponse](#loginresponse) |
| 401 | 쿠키 없음·무효·만료·이미 사용·탈퇴 회원 (AUTH_002). 만료·탈퇴면 쿠키를 지우고, 없거나 이미 회전된 토큰이면 다른 탭이 받은 새 쿠키를 지키려고 그대로 둔다 | [ErrorResponse](#errorresponse) |
| 429 | 같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, WP-2) | [ErrorResponse](#errorresponse) |

#### `POST` /api/auth/signup

**회원가입** · 권한: 공개

이메일·비밀번호·닉네임·학습 수준과 고지 동의·만 14세 확인·고지 버전, 필요하면 초대 코드로 가입한다. 로그인은 따로 호출한다. 초대 코드는 이메일·닉네임 중복보다 먼저 본다 (WP-3).

**요청 본문** (`application/json`, 필수): [SignupRequest](#signuprequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 가입 성공 | [SignupResponse](#signupresponse) |
| 400 | 검증 실패·동의 안 함·고지 버전 다름 (COMMON_400, details에 필드별 사유), 초대 코드 없음·틀림·만료·취소·소진 (USER_004, details.inviteCode) | [ErrorResponse](#errorresponse) |
| 409 | 이메일 또는 닉네임 중복 (USER_409, details에 해당 필드) | [ErrorResponse](#errorresponse) |
| 429 | 같은 IP의 요청이 너무 많음 (COMMON_429, Retry-After 헤더, WP-2) | [ErrorResponse](#errorresponse) |

#### `GET` /api/auth/signup-options

**가입 화면 설정** · 권한: 공개

초대 코드가 필요한지와 지금 고지 버전을 준다 (WP-3 AC5). 가입 요청의 termsVersion으로 이 값을 보낸다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [SignupOptionsResponse](#signupoptionsresponse) |

### 뉴스

#### `GET` /api/news

**개발 뉴스 목록** · 권한: 로그인

3시간마다 모은 Hacker News·기업 기술블로그 글의 제목·원문 링크·발췌(200자)를 준다. 최신 100개 안에서 내 분석 개념과 겹치는 글(related=true)이 위, 그 안에서는 최신순. 글마다 연결된 공개 개념 카드가 있다 (FR-1f AC75). 본문은 저장하지 않고 원문으로 보낸다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `limit` | query | 선택 | integer(int32) | 가져올 글 수 (1~50, 기본 20) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 (모은 글이 없으면 빈 배열) | [NewsItemResponse](#newsitemresponse)[] |
| 400 | limit이 1~50 밖 (COMMON_400, details.limit) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

### 팀

#### `POST` /api/teams

**팀 만들기** · 권한: 로그인

팀을 만들고 팀장이 된다. 초대 코드 8자를 함께 돌려준다.

**요청 본문** (`application/json`, 필수): [TeamRequest](#teamrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 생성 성공 | [TeamCreatedResponse](#teamcreatedresponse) |
| 400 | 이름·소개 형식 오류 (COMMON_400, details.name·description) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 409 | 이미 5개 팀에 속함 (TEAM_003) | [ErrorResponse](#errorresponse) |

#### `POST` /api/teams/join

**초대 코드로 가입** · 권한: 로그인

코드는 앞뒤 공백을 빼고 대문자로 바꿔 비교한다. 팀당 10명, 1인당 5개 팀까지다. 코드는 만들거나 다시 만든 뒤 7일 동안 쓴다.

**요청 본문** (`application/json`, 필수): [JoinTeamRequest](#jointeamrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 가입 성공 | [JoinTeamResponse](#jointeamresponse) |
| 400 | 코드 없음·공백뿐 (COMMON_400, details.inviteCode), 만료된 코드 (TEAM_017) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 유효하지 않은 초대 코드 (TEAM_001) | [ErrorResponse](#errorresponse) |
| 409 | 이미 가입함 (TEAM_409), 팀 인원 가득 참 (TEAM_002), 이미 5개 팀에 속함 (TEAM_003) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}

**팀 상세** · 권한: 로그인

팀 정보와 멤버(팀장이 맨 앞, 나머지는 가입 순)를 준다. 초대 코드는 팀장에게만 값이 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamDetailResponse](#teamdetailresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}

**팀 정보 수정 (팀장)** · 권한: 로그인

이름·소개를 보낸 값으로 통째로 바꾼다. 검증은 팀장 확인 뒤에 한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**요청 본문** (`application/json`, 필수): [TeamRequest](#teamrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 수정 성공 | [TeamDetailResponse](#teamdetailresponse) |
| 400 | 이름·소개 형식 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀장이 아님 (TEAM_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/teams/{id}

**팀 삭제 (팀장)** · 권한: 로그인

팀과 모든 멤버 정보를 지운다. 초대 코드도 무효가 된다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀장이 아님 (TEAM_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/analyses

**팀 공유 분석 목록** · 권한: 로그인

삭제되지 않은 공유 분석을 공유 최신순으로 전부 준다 (최대 10개). solvedMemberCount는 지금 멤버 중 푼 사람 수, myLastAttempt는 내 최근 풀이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamAnalysisResponse](#teamanalysisresponse)[] |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/teams/{id}/analyses

**팀에 분석 공유** · 권한: 로그인

내 완료(DONE)·퀴즈 있는 분석을 팀에 공유한다. 팀원은 그 퀴즈만 풀 수 있다. 팀당 최대 10개. openContent를 켜면(WP-10 K5) 팀원이 설명·개념·선별 파일도 읽는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**요청 본문** (`application/json`, 필수): [ShareTeamAnalysisRequest](#shareteamanalysisrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 공유 성공 | [TeamAnalysisSharedResponse](#teamanalysissharedresponse) |
| 400 | analysisId 없음·1 미만 (COMMON_400, details.analysisId) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 없는·남의·삭제된 분석 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | DONE 아님·퀴즈 없음 (TEAM_009), 이미 공유 (TEAM_007), 공유 10개 (TEAM_008) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/analyses/{analysisId}

**팀 공유 분석 내용 공개 바꾸기** · 권한: 로그인

공유한 사람만 openContent를 켜고 끈다 (WP-10 K5). 켜면 비공개 분석이어도 지금 팀원이 공개 분석을 남이 볼 때와 같은 범위(선별 파일만)로 읽는다. 쓰기는 여전히 주인만.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `analysisId` | path | 필수 | integer(int64) | 분석 ID | `42` |

**요청 본문** (`application/json`, 필수): [UpdateTeamAnalysisRequest](#updateteamanalysisrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 변경 성공 | [TeamAnalysisContentResponse](#teamanalysiscontentresponse) |
| 400 | openContent 없음 (COMMON_400, details.openContent) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 공유한 사람이 아님, 팀장 포함 (TEAM_018) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 팀에 공유되지 않았거나 삭제된 분석 (TEAM_006) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/teams/{id}/analyses/{analysisId}

**팀 분석 공유 해제 (공유한 사람·팀장)** · 권한: 로그인

공유만 해제한다. 팀원의 풀이 기록은 남는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `analysisId` | path | 필수 | integer(int64) | 분석 ID | `42` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 해제 성공 | - |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 공유한 사람도 팀장도 아님 (TEAM_010) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 팀에 공유되지 않았거나 삭제된 분석 (TEAM_006) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/analyses/{analysisId}/understanding

**팀 이해도 (모듈별·멤버별)** · 권한: 로그인

지금 멤버마다 가장 최근 풀이로 레이어(모듈)별 정답률과 멤버 × 모듈 결과를 준다. 모듈 = 문항 개념이 연결된 파일의 레이어(없으면 other).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `analysisId` | path | 필수 | integer(int64) | 분석 ID | `42` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamUnderstandingResponse](#teamunderstandingresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 팀에 공유되지 않았거나 삭제된 분석 (TEAM_006) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/challenges

**팀 목표 목록** · 권한: 로그인

진행 중(종료일 ASC) → 예정(시작일 ASC) → 종료(종료일 DESC), 같으면 목표 id DESC. 달성은 지금 멤버마다 기간 안 가장 최근 풀이로 조회할 때 계산한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `analysisId` | query | 선택 | integer(int64) | 이 분석의 목표만 (선택) | `42` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamChallengeResponse](#teamchallengeresponse)[] |
| 400 | analysisId가 숫자가 아니거나 1 미만 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/teams/{id}/challenges

**팀 목표 만들기 (팀장)** · 권한: 로그인

공유 분석 하나에 기간(Asia/Seoul 날짜, 양끝 포함, 최대 30일)과 목표 정답률을 정한다. 분석마다 끝나지 않은 목표는 하나, 팀당 목표는 최대 20개.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**요청 본문** (`application/json`, 필수): [CreateTeamChallengeRequest](#createteamchallengerequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 만들기 성공 | [TeamChallengeResponse](#teamchallengeresponse) |
| 400 | analysisId·startDate·endDate·targetRate 오류, 시작일이 오늘 전이거나 오늘 + 365일 뒤, 종료일이 시작일 전, 30일 초과 (COMMON_400, 필드별 details) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀장이 아님 (TEAM_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 팀에 공유되지 않았거나 삭제된 분석 (TEAM_006) | [ErrorResponse](#errorresponse) |
| 409 | 끝나지 않은 목표가 이미 있음 (TEAM_011), 목표 20개 (TEAM_012) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/teams/{id}/challenges/{challengeId}

**팀 목표 삭제 (팀장)** · 권한: 로그인

상태와 상관없이 지운다. 풀이 기록은 남는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `challengeId` | path | 필수 | integer(int64) | 목표 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀장이 아님 (TEAM_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 없는·다른 팀의·삭제된 분석의 목표 (TEAM_013) | [ErrorResponse](#errorresponse) |

#### `POST` /api/teams/{id}/invite-code

**초대 코드 재발급 (팀장)** · 권한: 로그인

새 코드를 발급한다. 이전 코드로는 더 가입할 수 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 재발급 성공 | [InviteCodeResponse](#invitecoderesponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀장이 아님 (TEAM_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/me/share-detail

**자세히 공유 켜기·끄기** · 권한: 로그인

팀원별 비교에 내 값이 나오게 한다 (FR-1h AC91). 켜면 팀 공개 수준 DETAIL, 끄면 SUMMARY(숨김이면 그대로)이고 기본은 꺼짐이다. 팀원별 상태·팀 프로젝트 팀원 표·상세 현황 서랍이 모두 이 설정을 따른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**요청 본문** (`application/json`, 필수): [ShareDetailRequest](#sharedetailrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장 성공 | [ShareDetailResponse](#sharedetailresponse) |
| 400 | enabled 없음 (COMMON_400, details.enabled) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀·내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/teams/{id}/members/me

**팀 떠나기** · 권한: 로그인

내 멤버 행을 지운다. 팀장이면 가장 먼저 가입한 팀원(같으면 회원 ID 작은 쪽, 팀 상세 nextOwnerId)이 팀장이 되고, 혼자면 팀을 지운다 (WP-3 AC13).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 떠남 | - |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/members/me/share-level

**내 팀 공개 수준 바꾸기** · 권한: 로그인

팀원에게 보이는 내 퀴즈 결과 수준을 고른다 (WP-1 T1). DETAIL은 내 점수가 보이고, SUMMARY(기본)는 팀 합계에만 들어가고, HIDDEN은 합계에서도 빠진다. 닉네임·학습 수준·담당 폴더는 늘 보인다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**요청 본문** (`application/json`, 필수): [ShareLevelRequest](#sharelevelrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 바뀜 | [ShareLevelResponse](#sharelevelresponse) |
| 400 | shareLevel 없음·목록 밖 값 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/teams/{id}/members/{userId}

**멤버 내보내기 (팀장)** · 권한: 로그인

팀원의 멤버 행을 지운다. 그 회원은 같은 코드로 다시 가입할 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `userId` | path | 필수 | integer(int64) | 내보낼 회원 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 내보내기 성공 | - |
| 400 | 자기 자신 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀장이 아님 (TEAM_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 대상이 그 팀 멤버가 아님 (TEAM_005) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/members/{userId}/status

**팀원 상세 현황 (서랍)** · 권한: 로그인

이번 주를 포함한 최근 4주(KST 월요일 시작, 오래된 순) 주별 퀴즈 정답·문항 수와 그 기간 오답이 많은 개념 3개(같으면 conceptId 순). 남의 것은 공개 수준 DETAIL일 때만 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `userId` | path | 필수 | integer(int64) | 볼 팀원 ID | `5` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [MemberStatusResponse](#memberstatusresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 남의 공개 수준이 DETAIL이 아님 (TEAM_023) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 대상이 팀원이 아님 (TEAM_005) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/owner

**팀장 넘기기 (팀장)** · 권한: 로그인

고른 팀원이 팀장이 되고 나는 팀원이 된다 (WP-3 AC12).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**요청 본문** (`application/json`, 필수): [TransferOwnerRequest](#transferownerrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 넘김 | - |
| 400 | 자기 자신·userId 없음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀장이 아님 (TEAM_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 대상이 그 팀 멤버가 아님 (TEAM_005) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/peer-questions

**받은·보낸 질문** · 권한: 로그인

box=received면 받은 질문, sent면 보낸 질문을 보낸 시각 최신순으로 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `box` | query | 선택 | string: received · sent | received(받은 질문)·sent(보낸 질문) | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PeerQuestionResponse](#peerquestionresponse)[] |
| 400 | box가 received·sent가 아님 (COMMON_400, details.box) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/teams/{id}/peer-questions

**팀원에게 질문 보내기** · 권한: 로그인

팀원에게 내 코드에 대한 질문을 보낸다 (LLM 없음). 받은 사람에게 PEER_QUESTION 알림. 답을 기다리는 내 질문은 팀마다 최대 10개.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**요청 본문** (`application/json`, 필수): [CreatePeerQuestionRequest](#createpeerquestionrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 보냄 | [PeerQuestionCreatedResponse](#peerquestioncreatedresponse) |
| 400 | 질문 공백·500자 초과 (details.question), path 300자 초과 (details.path), 받는 사람 없음·나 (details.toUserId) (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 받는 사람이 팀원이 아님 (TEAM_005), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |
| 409 | 답을 기다리는 질문 10개 (TEAM_019) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/teams/{id}/peer-questions/{questionId}

**보낸 질문 지우기** · 권한: 로그인

보낸 사람만 지운다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `questionId` | path | 필수 | integer(int64) | 질문 ID | `31` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 보낸 사람이 아님 (TEAM_022) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 없는 질문이거나 다른 팀의 질문 (TEAM_021) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/peer-questions/{questionId}/answer

**받은 질문에 답하기** · 권한: 로그인

받은 사람만 답한다. 다시 보내면 고쳐 쓰고, 처음 답할 때만 보낸 사람에게 PEER_ANSWER 알림.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `questionId` | path | 필수 | integer(int64) | 질문 ID | `31` |

**요청 본문** (`application/json`, 필수): [AnswerPeerQuestionRequest](#answerpeerquestionrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장 성공 | [PeerQuestionResponse](#peerquestionresponse) |
| 400 | 답 공백·2000자 초과 (COMMON_400, details.answer) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 받은 사람이 아님 (TEAM_020) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 없는 질문이거나 다른 팀의 질문 (TEAM_021) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/projects

**팀 프로젝트 목록** · 권한: 로그인

등록 최신순으로 전부 준다 (최대 3개). analyzedMemberCount는 이 저장소의 완료 분석이 있는 지금 멤버 수다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamProjectSummaryResponse](#teamprojectsummaryresponse)[] |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/teams/{id}/projects

**팀 프로젝트 등록 (팀장)** · 권한: 로그인

팀이 함께 만드는 저장소를 등록한다 (팀당 최대 3개). 주소는 분석 요청과 같은 규칙으로 검사하고 정규화해 저장한다. 팀원은 이 주소로 각자 분석을 요청한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |

**요청 본문** (`application/json`, 필수): [CreateTeamProjectRequest](#createteamprojectrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 등록 성공 | [TeamProjectCreatedResponse](#teamprojectcreatedresponse) |
| 400 | sourceUrl 없음·형식 오류 (COMMON_400, details.sourceUrl) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀원이 요청 (TEAM_403, 형식 검증보다 먼저) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404) | [ErrorResponse](#errorresponse) |
| 409 | 이미 등록한 저장소 (TEAM_014), 팀 프로젝트 3개 (TEAM_015) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/projects/{projectId}

**팀 프로젝트 상세·레이어별 이해도** · 권한: 로그인

멤버마다 기준 분석(이 저장소의 가장 최근 DONE 분석)과 그 퀴즈에서 자기가 가장 최근에 푼 풀이로 레이어별 정답률을 모은다. 담당 폴더를 고른 멤버는 내 담당·안 만든 부분 정답을 나눠 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamProjectDetailResponse](#teamprojectdetailresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/teams/{id}/projects/{projectId}

**팀 프로젝트 삭제 (팀장)** · 권한: 로그인

팀 프로젝트와 팀원의 담당 폴더를 지운다. 각자의 분석과 풀이 기록은 남는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 팀원이 요청 (TEAM_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/projects/{projectId}/authors

**작성 × 이해 지도** · 권한: 로그인

핵심 파일(참여 팀원 기준 분석의 흐름 단계 파일, 최대 30개)의 만든 사람과 모듈마다 만든 사람 수·설명할 수 있는 사람 수, "만든 사람만 아는 모듈"·"발표 버스 팩터 1" 표시, 격차 모듈의 추천 흐름 단원 (FR-1h AC92~AC96).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamAuthorsResponse](#teamauthorsresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀·내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/projects/{projectId}/authors

**만든 사람 확인·수정 저장** · 권한: 로그인

보낸 파일의 만든 사람을 팀원 목록으로 통째로 바꾸고 확정한다 (FR-1h AC93). 빈 목록이면 그 파일의 지정을 지운다. 팀원 누구나 저장할 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**요청 본문** (`application/json`, 필수): [SaveAuthorsRequest](#saveauthorsrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장 뒤의 작성 × 이해 지도 | [TeamAuthorsResponse](#teamauthorsresponse) |
| 400 | 파일 0개·31개 이상, 경로 비었음·중복, 팀원 아닌 ID, 파일당 11명 이상 (COMMON_400, details.files) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀·내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `POST` /api/teams/{id}/projects/{projectId}/authors/sync

**만든 사람 불러오기 (GitHub)** · 권한: 로그인

핵심 파일마다 GitHub 커밋 작성자를 가져와 팀원 GitHub 아이디와 짝지은 초안을 채운다 (FR-1h AC92·AC94). 팀이 확정한 파일은 건드리지 않는다. 서버 전체 시간당 한도(GitHub 토큰이 있으면 2,000회, 없으면 60회)를 넘기면 부르지 않고 503이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 불러온 뒤의 작성 × 이해 지도 | [TeamAuthorsResponse](#teamauthorsresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀·내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |
| 409 | GitHub 저장소가 아니거나 흐름 단계 파일이 없음 (TEAM_026, 직접 지정) | [ErrorResponse](#errorresponse) |
| 503 | GitHub 호출 한도·오류 (TEAM_027, 직접 지정 안내) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/projects/{projectId}/heatmap

**팀 프로젝트 모듈 × 영역 히트맵** · 권한: 로그인

팀 화면 기본 보기 (FR-1h AC88·AC89). 참여를 켠 팀원의 기준 분석 퀴즈 최근 풀이와 흐름 단원 설명 판정을 모듈 × 영역(FE·BE·NETWORK·CS·DB) 칸에 더한 합계만 준다. 사람 이름·아이디·순위는 없다. 공개 수준 HIDDEN은 빠지고, 합계로 합계만 공개한 팀원 한 명의 값을 알아낼 수 있으면 칸을 비우고 hidden=true다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamHeatmapResponse](#teamheatmapresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀·내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/projects/{projectId}/me/github-login

**내 GitHub 아이디 저장** · 권한: 로그인

이 팀 프로젝트에서 커밋 작성자와 짝지을 내 GitHub 아이디 (FR-1h AC98). 내 분석 연결을 켠 팀 프로젝트에서만 저장한다. 비우면 지운다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**요청 본문** (`application/json`, 필수): [GithubLoginRequest](#githubloginrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장 성공 | [GithubLoginResponse](#githubloginresponse) |
| 400 | 형식 오류 (COMMON_400, details.githubLogin) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀·내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |
| 409 | 내 분석 연결을 켜지 않음 (TEAM_025) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/projects/{projectId}/me/radar

**내 레이더 (본인만)** · 권한: 로그인

나 vs 내 목표 직무 요구선 (FR-1h AC90). 이 팀 프로젝트에 연결한 내 기준 분석의 퀴즈·흐름 설명으로 영역마다 이해 비율을 계산한다. 공개 수준과 관계없이 본인에게만 준다. 요구선은 설정의 목표 직무(없으면 아직 모름)를 따른다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [MyRadarResponse](#myradarresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀·내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/projects/{projectId}/members/{userId}/radar

**팀원 레이더 (본인 것만 허용)** · 권한: 로그인

개인 레이더는 본인만 본다 (FR-1h AC90). userId가 내가 아니면 공개 수준과 관계없이 403 TEAM_024다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |
| `userId` | path | 필수 | integer(int64) | 회원 ID | `3` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 내 레이더 | [MyRadarResponse](#myradarresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 남의 레이더 (TEAM_024) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀·내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/projects/{projectId}/ownership

**내 담당 폴더 바꾸기** · 권한: 로그인

보낸 목록으로 내 담당 폴더를 통째로 바꾼다 (0~10개, 빈 배열이면 모두 지움). 앞뒤 공백·끝 /를 지우고 겹치는 것은 처음 순서대로 하나만 남긴다. 다른 팀원의 담당 폴더는 바꿀 수 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**요청 본문** (`application/json`, 필수): [UpdateOwnershipRequest](#updateownershiprequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 저장 성공 (정리한 결과) | [OwnershipResponse](#ownershipresponse) |
| 400 | paths 없음, 11개 이상, 형식 오류 (COMMON_400, details.paths) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/teams/{id}/projects/{projectId}/participation

**내 분석 연결 켜기** · 권한: 로그인

이 팀 프로젝트에 내 분석을 연결한다 (WP-1 V1, opt-in). 그때부터 이 저장소의 내 가장 최근 DONE 분석(비공개 포함)이 기준 분석이 되고, 그 수준·버전·퀴즈 결과가 내 팀 공개 수준대로 팀원에게 보인다. 이미 켜져 있어도 200이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 켜짐 | [TeamProjectParticipationResponse](#teamprojectparticipationresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/teams/{id}/projects/{projectId}/participation

**내 분석 연결 끄기** · 권한: 로그인

이 팀 프로젝트에서 내 기준 분석을 뗀다 (WP-1 V1). 이미 꺼져 있어도 204다. 담당 폴더는 그대로다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `projectId` | path | 필수 | integer(int64) | 팀 프로젝트 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 꺼짐 | - |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `GET` /api/teams/{id}/status

**팀 현황** · 권한: 로그인

기간(오늘을 포함한 7·30일, KST) 팀 요약, 멤버 행(팀장 → 가입 순, 점수 순 정렬 없음), 팀 프로젝트를 고르면 담당 지도를 준다. 개인 값은 본인과 공개 수준 DETAIL만 보이고, 팀 합계는 HIDDEN 멤버를 뺀다. 폴더를 이해한 멤버는 기준 분석 퀴즈 최근 풀이에서 그 폴더 아래 문항 정답률이 60% 이상인 멤버다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 팀 ID | `12` |
| `days` | query | 선택 | integer: 7 · 30 | 기간 일수 7·30 (기본 7) (기본 `7`) | - |
| `projectId` | query | 선택 | integer(int64) | 담당 지도를 볼 팀 프로젝트 ID (없으면 지도 없음) (범위 1~) | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [TeamStatusResponse](#teamstatusresponse) |
| 400 | days가 7·30이 아님 (details.days), projectId가 1 미만·숫자 아님 (details.projectId) (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 팀이거나 내가 멤버가 아닌 팀 (TEAM_404), 이 팀에 없는 팀 프로젝트 (TEAM_016) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/teams

**내 팀 목록** · 권한: 로그인

내가 속한 팀을 내가 가입한 시각 최신순(같으면 팀 id 내림차순)으로 전부 준다 (최대 5개).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [MyTeamResponse](#myteamresponse)[] |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |

### 관리자

#### `GET` /api/admin/challenges

**관리자 챌린지 목록** · 권한: ADMIN

상태(오늘 기준으로 계산)로 거르고 시작일 최신순(같으면 id 역순)으로 페이지 조회한다. 항목마다 참여자 수가 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `status` | query | 선택 | string: UPCOMING · ONGOING · ENDED | 상태 (없으면 전체). 오늘(Asia/Seoul)과 기간으로 계산한다 | `ONGOING` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseAdminChallengeSummaryResponse](#pageresponseadminchallengesummaryresponse) |
| 400 | 상태·페이지 값 오류 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |

#### `POST` /api/admin/challenges

**챌린지 등록** · 권한: ADMIN

기간·목표·대표 이미지(선택)로 챌린지를 만든다. 종료일은 오늘 이후, 기간은 90일 이하이고 시작일은 과거여도 된다. 이미지는 /uploads/challenges/{UUID}.{ext}로 공개된다.

**요청 본문** (`multipart/form-data`, 선택): [AdminChallengeRequest](#adminchallengerequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 등록 성공 | [AdminChallengeCreateResponse](#adminchallengecreateresponse) |
| 400 | 입력값·이미지 오류 (COMMON_400, details에 필드별 사유, 이미지는 details.image) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 413 | 요청 크기 한도 초과 (COMMON_413, 파일 10MB·요청 12MB) | [ErrorResponse](#errorresponse) |

#### `GET` /api/admin/challenges/{id}

**관리자 챌린지 상세** · 권한: ADMIN

설명·상태·참여자 수·등록·수정 시각을 포함한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 챌린지 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AdminChallengeResponse](#adminchallengeresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 챌린지 (CHALLENGE_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/admin/challenges/{id}

**챌린지 수정** · 권한: ADMIN

전체 교체한다. image가 없고 removeImage가 false면 기존 이미지를 유지한다. 시작한(진행 중·종료) 챌린지는 목표 유형·목표값·시작일을 바꿀 수 없다. 종료일 ≥ 오늘은 종료일이 바뀔 때만 검사한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 챌린지 ID | `7` |

**요청 본문** (`multipart/form-data`, 선택): [AdminChallengeRequest](#adminchallengerequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 수정 성공 | [AdminChallengeResponse](#adminchallengeresponse) |
| 400 | 입력값·이미지 오류, image와 removeImage=true를 함께 보냄 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 챌린지 (CHALLENGE_404) | [ErrorResponse](#errorresponse) |
| 409 | 시작한 챌린지의 목표 유형·목표값·시작일 변경 (CHALLENGE_001) | [ErrorResponse](#errorresponse) |
| 413 | 요청 크기 한도 초과 (COMMON_413, 파일 10MB·요청 12MB) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/admin/challenges/{id}

**챌린지 삭제** · 권한: ADMIN

언제든 실제로 지운다. 참여 기록도 함께 지워지고 대표 이미지 파일도 지운다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 챌린지 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 챌린지 (CHALLENGE_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/admin/community-reports

**커뮤니티 신고 대기열** · 권한: 로그인

신고된 글·댓글을 대상마다 한 행으로 묶어 최근 신고 시각 순으로 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseCommunityReportResponse](#pageresponsecommunityreportresponse) |
| 400 | 페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 관리자 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/admin/community-reports

**커뮤니티 신고 무시** · 권한: 로그인

그 대상의 신고를 모두 지워 대기열에서 뺀다. 없어도 204.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `targetType` | query | 필수 | string | 대상 종류 (POST \| COMMENT) | `POST` |
| `targetId` | query | 필수 | integer(int64) | 대상 ID | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 처리됨 | - |
| 400 | 대상 종류 허용값 밖 (COMMON_400, details.targetType) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 관리자 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |

#### `GET` /api/admin/concepts

**관리자 카드 목록** · 권한: ADMIN

상태와 상관없이 모든 카드를 상태·출처·키워드(이름·요약 부분 일치)로 거르고 수정일 최신순으로 페이지 조회한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `status` | query | 선택 | string: DRAFT · PUBLISHED · HIDDEN | 상태 (없으면 전체) | `DRAFT` |
| `source` | query | 선택 | string: SEED · AI · ADMIN | 출처 (없으면 전체) | `AI` |
| `keyword` | query | 선택 | string | 이름·요약 부분 일치 검색어 (trim 후 50자 이하, 대소문자 무시) (길이 0~50자) | `락` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseAdminConceptSummaryResponse](#pageresponseadminconceptsummaryresponse) |
| 400 | 조건·페이지 값 오류 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |

#### `POST` /api/admin/concepts

**카드 생성** · 권한: ADMIN

관리자가 카드를 직접 만든다 (출처 ADMIN). 상태는 DRAFT(초안)·PUBLISHED(바로 공개)만 받는다.

**요청 본문** (`application/json`, 필수): [AdminConceptRequest](#adminconceptrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 생성 성공 | [AdminConceptCreateResponse](#adminconceptcreateresponse) |
| 400 | 입력값 오류·HIDDEN으로 생성 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 409 | 같은 이름의 카드가 있음 (CONCEPT_002, details.name) | [ErrorResponse](#errorresponse) |

#### `GET` /api/admin/concepts/status-counts

**상태별 카드 수** · 권한: ADMIN

검수 대기·공개·숨김 카드 수. 카드가 없는 상태도 0으로 준다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AdminConceptStatusCountsResponse](#adminconceptstatuscountsresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |

#### `GET` /api/admin/concepts/{id}

**관리자 카드 상세** · 권한: ADMIN

상태와 상관없이 카드의 모든 내용과 연결된 분석 수·리뷰 수를 조회한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 카드 ID | `91` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [AdminConceptDetailResponse](#adminconceptdetailresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |

#### `PUT` /api/admin/concepts/{id}

**카드 수정·검수** · 권한: ADMIN

내용과 상태를 전체 교체한다. 초안 공개(DRAFT→PUBLISHED)·숨김·다시 공개에 쓴다. 출처·찜 수·평점은 바뀌지 않는다. 공개·숨김 카드는 DRAFT로 되돌릴 수 없고, 시드 카드의 이름은 바꿀 수 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 카드 ID | `91` |

**요청 본문** (`application/json`, 필수): [AdminConceptRequest](#adminconceptrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 수정 성공 | [AdminConceptDetailResponse](#adminconceptdetailresponse) |
| 400 | 입력값 오류·시드 카드 이름 변경 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |
| 409 | 같은 이름의 카드가 있음 (CONCEPT_002) / 공개·숨김 카드를 DRAFT로 (CONCEPT_003) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/admin/concepts/{id}

**초안 삭제** · 권한: ADMIN

검수 대기(DRAFT) 카드와 그 분석 연결을 지운다. 공개 이력이 있는 카드의 찜·리뷰가 사라지지 않게 공개·숨김 카드는 지울 수 없다 (숨김을 쓴다).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 카드 ID | `91` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 삭제 성공 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 카드 (CONCEPT_404) | [ErrorResponse](#errorresponse) |
| 409 | 공개·숨김 카드 (CONCEPT_003) | [ErrorResponse](#errorresponse) |

#### `GET` /api/admin/explanation-reports/stats

**설명 신고·수준 지표** · 권한: 로그인

수준별 설명 묶음 수(기간 안에 DONE이 된 원래 수준 분석 + DONE 수준 전환 작업), 이유별 "틀렸어요" 신고 수, 수준 안 맞음 비율, 수준 전환 방향(원래 수준 → 만든 수준)별 DONE 작업 수.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `days` | query | 선택 | integer(int32) | 기간 (1~90일, 기본 30) | `30` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ExplanationReportStatsResponse](#explanationreportstatsresponse) |
| 400 | days가 1~90이 아님 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 | [ErrorResponse](#errorresponse) |
| 403 | 관리자가 아님 | [ErrorResponse](#errorresponse) |

#### `POST` /api/admin/ncs-units/sync

**NCS 능력단위 동기화** · 권한: ADMIN

서버가 공공데이터포털 NCS 상세 API(한국산업인력공단)를 쪽마다 불러 개발 6종 세분류·구버전 제외로 거른 뒤 upsert한다. 스냅샷에 없던 능력단위도 들어가고 기존 능력단위는 지우지 않는다(카드 연결 보존). 받다가 실패하면 DB는 바뀌지 않는다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 동기화 성공 | [NcsSyncResponse](#ncssyncresponse) |
| 401 | 비로그인 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 502 | 공공데이터 API 오류·시간 초과·응답 형식 이상 (NCS_002) | [ErrorResponse](#errorresponse) |
| 503 | 서버에 공공데이터 인증키가 없음 (NCS_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/admin/quiz-reports

**퀴즈 신고 목록** · 권한: 로그인

그 상태의 신고가 있는 문항을 문항마다 한 행으로 묶어 최근 신고 순으로 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `status` | query | 선택 | string: OPEN · ACCEPTED · REJECTED | 신고 상태 (기본 `OPEN`) | - |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 100) (기본 `20`, 범위 1~100) | `20` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseAdminQuizReportResponse](#pageresponseadminquizreportresponse) |
| 400 | 상태·페이지 값 오류 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 관리자 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |

#### `POST` /api/admin/quiz-reports/{questionId}/accept

**퀴즈 신고 인정** · 권한: 로그인

그 문항의 열린 신고를 모두 인정하고 문항을 무효·숨김으로 한다. 퀴즈·오답 노트·정답률·오답 복습 판정에서 빠진다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `questionId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 처리됨 | - |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 관리자 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 열린 신고 없음 (QUIZ_002) | [ErrorResponse](#errorresponse) |

#### `POST` /api/admin/quiz-reports/{questionId}/reject

**퀴즈 신고 기각** · 권한: 로그인

그 문항의 열린 신고를 모두 기각한다. 문항은 그대로다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `questionId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 처리됨 | - |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | 관리자 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 열린 신고 없음 (QUIZ_002) | [ErrorResponse](#errorresponse) |

#### `GET` /api/admin/signup-invites

**가입 초대 코드 목록** · 권한: ADMIN

최근 만든 순. 원문 코드(code)는 null이다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [SignupInviteResponse](#signupinviteresponse)[] |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |

#### `POST` /api/admin/signup-invites

**가입 초대 코드 만들기** · 권한: ADMIN

원문 코드(XXXX-XXXX-XXXX)는 이 응답에서 한 번만 준다. 서버에는 해시만 남는다.

**요청 본문** (`application/json`, 필수): [SignupInviteRequest](#signupinviterequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 만듦 | [SignupInviteResponse](#signupinviteresponse) |
| 400 | 검증 실패 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/admin/signup-invites/{id}

**가입 초대 코드 취소** · 권한: ADMIN

그 뒤로 이 코드로 가입할 수 없다. 이미 취소했어도 204.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 초대 코드 ID | `3` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 204 | 취소함 | - |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 403 | ADMIN이 아님 (AUTH_403) | [ErrorResponse](#errorresponse) |
| 404 | 없는 초대 코드 (INVITE_404) | [ErrorResponse](#errorresponse) |

### 챌린지

#### `GET` /api/challenges

**챌린지 목록** · 권한: 공개

상태(오늘 기준, 기본 진행 중)로 거른다. 진행 중은 종료일 오름차순, 예정은 시작일 오름차순, 종료는 종료일 내림차순이고 모두 다음 기준 id 역순이다. 비로그인도 쓸 수 있고, 로그인했으면 항목마다 참여 여부(joined)를 채운다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `status` | query | 선택 | string: ONGOING · UPCOMING · ENDED | 상태 (없으면 ONGOING). 오늘(Asia/Seoul)과 기간으로 계산한다 (기본 `ONGOING`) | `ONGOING` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 50) (기본 `12`, 범위 1~50) | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseChallengeSummaryResponse](#pageresponsechallengesummaryresponse) |
| 400 | 상태·페이지 값 오류 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |

#### `GET` /api/challenges/{id}

**챌린지 상세** · 권한: 공개

설명·상태·참여자 수와, 로그인해 참여한 회원이면 내 달성도(participation)를 준다. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 챌린지 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [ChallengeDetailResponse](#challengedetailresponse) |
| 404 | 없는 챌린지 (CHALLENGE_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/challenges/{id}/participation

**챌린지 참여** · 권한: 로그인

예정·진행 중 챌린지에 참여한다. 이미 참여했어도 200(멱등)이다. 처음 참여하면 피드 활동을 남기고, 시작일부터의 활동을 바로 세어 목표에 닿았으면 달성 처리한다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 챌린지 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 참여 상태 | [ParticipationResponse](#participationresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 챌린지 (CHALLENGE_404) | [ErrorResponse](#errorresponse) |
| 409 | 종료된 챌린지 (CHALLENGE_002) | [ErrorResponse](#errorresponse) |

#### `DELETE` /api/challenges/{id}/participation

**챌린지 참여 취소** · 권한: 로그인

참여를 취소하고 피드의 참여 활동을 지운다. 참여하지 않았어도 200(멱등)이다. 달성했거나 종료된 챌린지는 취소할 수 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | 챌린지 ID | `7` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 참여 상태 (joined false) | [ParticipationResponse](#participationresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰, 탈퇴한 회원의 남은 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 챌린지 (CHALLENGE_404) | [ErrorResponse](#errorresponse) |
| 409 | 종료된 챌린지 (CHALLENGE_002), 달성한 챌린지 (CHALLENGE_003) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/challenges

**내 챌린지** · 권한: 로그인

내가 참여한 챌린지와 달성도를 참여 시각 최신순으로 페이지 조회한다. 상태가 없으면 전체다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `status` | query | 선택 | string: ONGOING · UPCOMING · ENDED | 상태 (없으면 전체). 오늘(Asia/Seoul)과 기간으로 계산한다 | `ONGOING` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 50) (기본 `12`, 범위 1~50) | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseMyChallengeResponse](#pageresponsemychallengeresponse) |
| 400 | 상태·페이지 값 오류 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요, 만료·깨진 토큰 (AUTH_401) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/{userId}/challenges

**회원의 참여 챌린지** · 권한: 공개

회원이 참여한 챌린지와 달성도를 참여 시각 최신순으로 페이지 조회한다. 상태가 없으면 전체다. 비로그인도 쓸 수 있다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `userId` | path | 필수 | integer(int64) | 회원 ID | `3` |
| `status` | query | 선택 | string: ONGOING · UPCOMING · ENDED | 상태 (없으면 전체). 오늘(Asia/Seoul)과 기간으로 계산한다 | `ONGOING` |
| `page` | query | 선택 | integer(int32) | 페이지 번호 (1부터) (기본 `1`, 범위 1~) | `1` |
| `size` | query | 선택 | integer(int32) | 페이지 크기 (최대 50) (기본 `12`, 범위 1~50) | `12` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [PageResponseMyChallengeResponse](#pageresponsemychallengeresponse) |
| 400 | 상태·페이지 값 오류 (COMMON_400, details에 필드별 사유) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 탈퇴한 회원 (USER_404) | [ErrorResponse](#errorresponse) |

### 퀴즈

#### `GET` /api/analyses/{id}/quiz

**분석의 퀴즈 조회** · 권한: 로그인

문항(정답·해설·개념 제외)과 요청자의 가장 최근 풀이 요약. 분석 주인과 그 분석을 공유받은 팀 멤버(F-20b)가 볼 수 있다. LLM을 부르지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [QuizResponse](#quizresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는·삭제된 분석, 내 분석도 내가 멤버인 팀에 공유된 분석도 아님 (ANALYSIS_404), 퀴즈가 없음 (QUIZ_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/analyses/{id}/quiz

**퀴즈 다시 만들기·문항 더 만들기** · 권한: 로그인

생성에 실패한(quizStatus = FAILED) 내 완료 분석의 퀴즈를 같은 입력으로 다시 만든다. 퀴즈가 READY면 지금 문항과 겹치지 않는 문항 count개(3~10, 기본 5)를 difficulty(EASY·NORMAL·HARD, 기본 NORMAL)로 덧붙인다 (지금 풀이·오답 기록은 그대로, 실패해도 READY, WP-7 AC20). 바로 202를 주고 생성은 백그라운드에서 하며, 결과는 /api/analyses/{id}/status의 quizStatus로 확인한다. 둘 다 분석당 3회까지이고 실패해도 횟수는 돌아오지 않는다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 선택): [QuizMoreRequest](#quizmorerequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 202 | 접수됨 (quizStatus = GENERATING) | [QuizRegenerationResponse](#quizregenerationresponse) |
| 400 | count가 3~10 밖이거나 difficulty가 목록 밖 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는·삭제된 분석, 남의 분석(팀 공유 멤버 포함) (ANALYSIS_404) | [ErrorResponse](#errorresponse) |
| 409 | 분석이 DONE이 아니거나 만드는 중이거나 퀴즈 상태가 맞지 않음, 덧붙이면 문항이 30개를 넘음 (QUIZ_409, details.count) | [ErrorResponse](#errorresponse) |
| 429 | 재생성 횟수를 다 씀 (QUIZ_429) | [ErrorResponse](#errorresponse) |

#### `PATCH` /api/analyses/{id}/quiz/questions/{questionId}

**퀴즈 문항 숨기기·다시 보이기** · 권한: 로그인

내 분석 퀴즈의 문항을 숨기거나 다시 보인다. 숨긴 문항은 모든 사람의 퀴즈 조회·채점·오답 노트·학습함 판정에서 빠지고 지난 풀이 기록에는 남는다. 응답은 바뀐 퀴즈다 (WP-7 AC19).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `id` | path | 필수 | integer(int64) | - | - |
| `questionId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [QuestionHiddenRequest](#questionhiddenrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 바뀐 퀴즈 | [QuizResponse](#quizresponse) |
| 400 | hidden 없음 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 내 분석이 아님 (ANALYSIS_404), 퀴즈나 그 퀴즈의 문항이 없음 (QUIZ_404) | [ErrorResponse](#errorresponse) |
| 409 | 보이는 문항이 하나뿐인데 숨기려 함 (QUIZ_409, details.hidden), 신고 인정으로 무효가 된 문항을 다시 보이게 함 (QUIZ_004, UC-2) | [ErrorResponse](#errorresponse) |

#### `POST` /api/quiz-questions/{questionId}/reports

**퀴즈 문항 "문항이 틀렸어요" 신고** · 권한: 로그인

볼 수 있는 문항(내 분석, 나에게 공유된 팀 분석)을 신고한다. 한 사람이 한 문항에 하나이고, 관리자 처리 전에 다시 보내면 사유·설명이 바뀐다(200). 관리자가 인정하면 문항이 무효가 되어 퀴즈·오답 노트·정답률에서 빠진다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `questionId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [QuizReportRequest](#quizreportrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 처리 전 신고를 고침 | [QuizReportResponse](#quizreportresponse) |
| 201 | 새 신고 | [QuizReportResponse](#quizreportresponse) |
| 400 | 사유가 목록 밖·설명 300자 초과 (COMMON_400) | [ErrorResponse](#errorresponse) |
| 401 | 로그인 필요 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없거나 볼 수 없는 문항 (QUIZ_404) | [ErrorResponse](#errorresponse) |
| 409 | 관리자가 이미 처리한 신고 (QUIZ_003) | [ErrorResponse](#errorresponse) |

#### `GET` /api/quizzes/{quizId}/attempts

**내 풀이 기록 목록** · 권한: 로그인

그 퀴즈의 요청자 풀이만 최신순(createdAt 내림차순, 같으면 id 내림차순)으로 최근 20개. 없으면 []. 분석 주인과 그 분석을 공유받은 팀 멤버가 자기 풀이를 볼 수 있다 (L-1b).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `quizId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [QuizAttemptSummaryResponse](#quizattemptsummaryresponse)[] |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 퀴즈, 삭제된 분석의 퀴즈, 내 분석도 내가 멤버인 팀에 공유된 분석도 아닌 퀴즈 (QUIZ_404) | [ErrorResponse](#errorresponse) |

#### `POST` /api/quizzes/{quizId}/attempts

**퀴즈 풀이 제출·채점** · 권한: 로그인

문항마다 한 번씩 답하면 채점해 저장하고, 틀린 문항의 공개 개념을 내일 복습 계획에 넣는다. 같은 퀴즈를 여러 번 풀 수 있다. 분석 주인과 그 분석을 공유받은 팀 멤버(F-20b)가 낼 수 있고, 풀이·복습 계획은 요청자의 것이다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `quizId` | path | 필수 | integer(int64) | - | - |

**요청 본문** (`application/json`, 필수): [QuizAttemptRequest](#quizattemptrequest)

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 201 | 채점 성공 | [QuizAttemptResponse](#quizattemptresponse) |
| 400 | answers 검증 실패 (COMMON_400), 문항마다 한 번씩 답하지 않음 (QUIZ_400) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 없는 퀴즈, 삭제된 분석의 퀴즈, 내 분석도 내가 멤버인 팀에 공유된 분석도 아닌 퀴즈 (QUIZ_404) | [ErrorResponse](#errorresponse) |

#### `GET` /api/quizzes/{quizId}/attempts/{attemptId}

**내 풀이 상세** · 권한: 로그인

지난 풀이 하나의 문항별 내 답·정답·해설·관련 공개 카드. 선택지·위치는 저장된 순서 기준이다 (L-1b).

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `quizId` | path | 필수 | integer(int64) | - | - |
| `attemptId` | path | 필수 | integer(int64) | - | - |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [QuizAttemptDetailResponse](#quizattemptdetailresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |
| 404 | 퀴즈가 없거나 열 수 없음 (QUIZ_404), 풀이가 남의 것·다른 퀴즈의 것이거나 없음 (QUIZ_001) | [ErrorResponse](#errorresponse) |

#### `GET` /api/users/me/wrong-notes

**내 오답 노트** · 권한: 로그인

지금 열 수 있는 분석(내 미삭제 분석·내가 멤버인 팀에 공유된 미삭제 분석)에서 내 마지막 답이 틀린 문항을 개념별로 묶는다. 최근에 답한 200개까지 담고 totalCount는 전체 수다 (L-1b).

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [WrongNoteResponse](#wrongnoteresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

### 샘플 체험

#### `GET` /api/samples

**샘플 목록** · 권한: 공개

설정 app.samples.analysis-ids(SAMPLE_ANALYSIS_IDS)의 분석 중 공개·완료·미삭제·주인 활동 중인 것을 설정 순서로 준다. 설정이 비었으면 빈 배열. 비회원·회원 모두 같다.

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [SampleResponse](#sampleresponse)[] |

#### `GET` /api/samples/{analysisId}/quiz

**샘플 퀴즈** · 권한: 공개

샘플 분석의 퀴즈를 정답·해설과 함께 준다 (화면에서 채점, 서버에 아무것도 저장하지 않음). 일반 공개 분석의 퀴즈는 이 API로 받을 수 없다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `analysisId` | path | 필수 | integer(int64) | - | - |
| `unitId` | query | 선택 | integer(int64) | 흐름 단원 ID. 주면 그 흐름의 확인 문항을 주고, 보여 줄 것이 없으면 분석 전체 문항을 준다 | `1` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 | [SampleQuizResponse](#samplequizresponse) |
| 404 | 샘플 목록에 없음, 비공개·미완료·삭제·주인 탈퇴, 퀴즈 READY 아님 (ANALYSIS_404) | [ErrorResponse](#errorresponse) |

### 추천

#### `GET` /api/recommendations

**맞춤 추천 카드 조회** · 권한: 로그인

규칙 점수(min(오답,3)×3 + 내 분석 등장 2 + 찜한 분야 1 + 수준 적합도) 순으로 size개. 복습을 끝낸 카드, 오늘까지 복습할 카드, 찜한 카드는 뺀다. 이유는 캐시가 없거나 근거가 바뀐 카드만 LLM으로 만들고, LLM이 실패하면 규칙 문장(RULE)을 준다.

**파라미터**

| 이름 | 위치 | 필수 | 타입 | 설명 | 예 |
|---|---|---|---|---|---|
| `size` | query | 선택 | integer(int32) | 추천 개수 (1~10) (기본 `5`, 범위 1~10) | `5` |

**응답**

| 상태 | 설명 | 스키마 |
|---|---|---|
| 200 | 조회 성공 (공개 카드가 없으면 빈 목록) | [RecommendationListResponse](#recommendationlistresponse) |
| 400 | size가 정수가 아님, 1 미만, 10 초과 (COMMON_400, details.size) | [ErrorResponse](#errorresponse) |
| 401 | 토큰 없음·만료 (AUTH_401) | [ErrorResponse](#errorresponse) |

## 스키마 부록

### AdminChallengeCreateResponse

챌린지 등록 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 새 챌린지 ID | `7` |

### AdminChallengeRequest

관리자 챌린지 등록·수정 요청 (multipart/form-data)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `description` | string · null 가능 | 선택 | 설명 (2,000자 이하, 비면 null) (길이 0~2000자) | `분석한 프로젝트의 퀴즈를 12월 안에 10번 풀어 보세요.` |
| `endDate` | string(date) | 필수 | 종료일 yyyy-MM-dd. 시작일 이후, 기간(양 끝 포함) 90일 이하. 등록할 때와 종료일을 바꿀 때는 오늘 이후 (길이 1~자) | `2026-12-31` |
| `goalType` | string: REVIEW_COUNT · QUIZ_COUNT · ANALYSIS_COUNT | 필수 | 목표 유형 (REVIEW_COUNT 개념 복습, QUIZ_COUNT 퀴즈, ANALYSIS_COUNT 분석). 시작한 챌린지는 바꿀 수 없음 (길이 1~자) | `QUIZ_COUNT` |
| `goalValue` | string | 필수 | 목표값 (1~1,000). 시작한 챌린지는 바꿀 수 없음 (길이 1~자, 범위 1~1000) | `10` |
| `image` | string(binary) · null 가능 | 선택 | 대표 이미지 (jpg·png·webp, 2MB 이하, 확장자·MIME·내용이 일치). 수정 때 생략하면 기존 이미지를 유지한다 | - |
| `removeImage` | string: true · false | 선택 | 수정 전용. true면 기존 이미지를 지운다 (image와 함께 보낼 수 없음) (기본 `false`) | - |
| `startDate` | string(date) | 필수 | 시작일 yyyy-MM-dd (과거 허용). 시작한 챌린지는 바꿀 수 없음 (길이 1~자) | `2026-12-01` |
| `title` | string | 필수 | 제목 (앞뒤 공백 제거 후 1~100자) (길이 0~100자) | `12월 퀴즈 챌린지` |

### AdminChallengeResponse

관리자 챌린지 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `createdAt` | string(date-time) | 필수 | 등록 시각 | `2026-11-24T08:50:00+09:00` |
| `description` | string · null 가능 | 필수 | 설명 (없으면 null) | `분석한 프로젝트의 퀴즈를 12월 안에 10번 풀어 보세요.` |
| `endDate` | string(date) | 필수 | 종료일 (포함) | `2026-12-31` |
| `goalType` | string: REVIEW_COUNT · QUIZ_COUNT · ANALYSIS_COUNT | 필수 | 목표 유형 (REVIEW_COUNT 개념 복습, QUIZ_COUNT 퀴즈, ANALYSIS_COUNT 분석) | `QUIZ_COUNT` |
| `goalValue` | integer(int32) | 필수 | 목표값 | `10` |
| `id` | integer(int64) | 필수 | 챌린지 ID | `7` |
| `imageUrl` | string · null 가능 | 필수 | 대표 이미지 공개 주소 (없으면 null) | `/uploads/challenges/3f2b9c1e-8a4d-4f7e-9b1a-2c5d6e7f8a90.png` |
| `participantCount` | integer(int64) | 필수 | 참여자 수 | `0` |
| `startDate` | string(date) | 필수 | 시작일 | `2026-12-01` |
| `status` | string: UPCOMING · ONGOING · ENDED | 필수 | 상태 (UPCOMING 예정, ONGOING 진행 중, ENDED 종료). 오늘(Asia/Seoul) 기준으로 계산 | `UPCOMING` |
| `title` | string | 필수 | 제목 | `12월 퀴즈 챌린지` |
| `updatedAt` | string(date-time) | 필수 | 수정 시각 | `2026-11-24T08:50:00+09:00` |

### AdminChallengeSummaryResponse

관리자 챌린지 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endDate` | string(date) | 필수 | 종료일 (포함) | `2026-12-31` |
| `goalType` | string: REVIEW_COUNT · QUIZ_COUNT · ANALYSIS_COUNT | 필수 | 목표 유형 (REVIEW_COUNT 개념 복습, QUIZ_COUNT 퀴즈, ANALYSIS_COUNT 분석) | `QUIZ_COUNT` |
| `goalValue` | integer(int32) | 필수 | 목표값 | `10` |
| `id` | integer(int64) | 필수 | 챌린지 ID | `7` |
| `imageUrl` | string · null 가능 | 필수 | 대표 이미지 공개 주소 (없으면 null) | `/uploads/challenges/3f2b9c1e-8a4d-4f7e-9b1a-2c5d6e7f8a90.png` |
| `participantCount` | integer(int64) | 필수 | 참여자 수 | `0` |
| `startDate` | string(date) | 필수 | 시작일 | `2026-12-01` |
| `status` | string: UPCOMING · ONGOING · ENDED | 필수 | 상태 (UPCOMING 예정, ONGOING 진행 중, ENDED 종료). 오늘(Asia/Seoul) 기준으로 계산 | `UPCOMING` |
| `title` | string | 필수 | 제목 | `12월 퀴즈 챌린지` |

### AdminConceptCreateResponse

카드 생성 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 새 카드 ID | `92` |

### AdminConceptDetailResponse

관리자 카드 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `avgRating` | number(double) | 필수 | 평균 별점 (0.0~5.0, 리뷰가 없으면 0.0) | `0` |
| `body` | string · null 가능 | 필수 | 본문 (Markdown 원문) | `## 핵심<br>- 엔티티에 버전 컬럼을 두고 UPDATE 조건에 넣는다.` |
| `category` | string | 필수 | 카테고리 (java, spring, web, security, mybatis, vue, database, javascript, tooling, typescript, react, cs) | `spring` |
| `createdAt` | string(date-time) | 필수 | 작성 시각 | `2026-11-20T14:20:00+09:00` |
| `difficulty` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 난이도 | `SENIOR` |
| `exampleCode` | string · null 가능 | 필수 | 예제 코드 | `UPDATE orders SET status = ?, version = version + 1 WHERE id = ? AND version = ?` |
| `id` | integer(int64) | 필수 | 카드 ID | `91` |
| `levels` | [ConceptLevelResponse](#conceptlevelresponse)[] | 필수 | 수준별 요약·본문. 언제나 3개이고 BEGINNER·JUNIOR·SENIOR 순 (K-1) (항목 3~3개) | - |
| `linkedAnalysisCount` | integer(int64) | 필수 | 이 카드가 연결된 분석 수 (삭제된 분석은 연결이 지워져 빠진다) | `2` |
| `name` | string | 필수 | 개념 이름 | `낙관적 락` |
| `referenceUrl` | string · null 가능 | 필수 | 공식 문서 출처 링크 | `https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html` |
| `reviewCount` | integer(int64) | 필수 | 리뷰 수 | `0` |
| `source` | string: SEED · AI · ADMIN | 필수 | 출처 (SEED 시드, AI 분석 초안, ADMIN 관리자 작성) | `AI` |
| `status` | string: DRAFT · PUBLISHED · HIDDEN | 필수 | 상태 (DRAFT 검수 대기, PUBLISHED 공개, HIDDEN 숨김) | `DRAFT` |
| `summary` | string | 필수 | 한 줄 요약 | `충돌이 드물다고 보고 저장 시점에 버전으로 충돌을 확인하는 동시성 제어 방식이다.` |
| `updatedAt` | string(date-time) | 필수 | 수정 시각 | `2026-11-20T14:20:00+09:00` |
| `wishCount` | integer(int32) | 필수 | 찜 수 | `0` |

### AdminConceptLevelRequest

관리자 카드 요청의 수준별 요약·본문

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `body` | string · null 가능 | 선택 | 그 수준의 본문 Markdown (10,000자 이하, 비면 null) (길이 0~10000자) | `## 핵심<br>- 빈은 타입으로 찾는다.` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 수준 (배열 안에서 서로 달라야 함) (길이 1~자) | `JUNIOR` |
| `summary` | string · null 가능 | 선택 | 그 수준의 한 줄 요약 (300자 이하, 비면 null) (길이 0~300자) | `생성자로 받은 빈을 컨테이너가 주입합니다.` |

### AdminConceptRequest

관리자 카드 생성·수정 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `body` | string · null 가능 | 선택 | 본문 Markdown (10,000자 이하, 비면 null) (길이 0~10000자) | `## 핵심<br>- 엔티티에 버전 컬럼을 두고 UPDATE 조건에 넣는다.` |
| `category` | string: java · spring · web · security · mybatis · vue · database · javascript · tooling · typescript · react · cs · html · css · jpa | 필수 | 카테고리 (길이 1~자) | `spring` |
| `difficulty` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 난이도 (길이 1~자) | `SENIOR` |
| `exampleCode` | string · null 가능 | 선택 | 예제 코드 (10,000자 이하, 비면 null) (길이 0~10000자) | `UPDATE orders SET status = ?, version = version + 1 WHERE id = ? AND version = ?` |
| `levels` | [AdminConceptLevelRequest](#adminconceptlevelrequest)[] · null 가능 | 선택 | 수준별 요약·본문 0~3개 (level은 서로 달라야 함). 있으면 6칸을 통째로 바꾸고 배열에 없는 수준은 비운다. 없거나 null이면 PUT은 기존 값을 유지하고 POST는 모두 비운다 (K-1) (항목 0~3개) | - |
| `name` | string | 필수 | 개념 이름 (1~100자, 시드 카드는 바꿀 수 없음) (길이 0~100자) | `낙관적 락` |
| `referenceUrl` | string · null 가능 | 선택 | 공식 문서 출처 링크 (http·https만, 500자 이하, 비면 null) (길이 0~500자) | `https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html` |
| `status` | string: DRAFT · PUBLISHED · HIDDEN | 필수 | 상태. 생성은 DRAFT·PUBLISHED만, 공개·숨김 카드는 DRAFT로 되돌릴 수 없음 (길이 1~자) | `PUBLISHED` |
| `summary` | string | 필수 | 한 줄 요약 (1~500자) (길이 0~500자) | `충돌이 드물다고 보고 저장 시점에 버전으로 충돌을 확인하는 동시성 제어 방식이다.` |

### AdminConceptStatusCountsResponse

상태별 카드 수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `DRAFT` | integer(int64) | 필수 | 검수 대기 | `3` |
| `HIDDEN` | integer(int64) | 필수 | 숨김 | `2` |
| `PUBLISHED` | integer(int64) | 필수 | 공개 | `85` |

### AdminConceptSummaryResponse

관리자 카드 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `avgRating` | number(double) | 필수 | 평균 별점 (0.0~5.0, 리뷰가 없으면 0.0) | `0` |
| `category` | string | 필수 | 카테고리 (java, spring, web, security, mybatis, vue, database, javascript, tooling, typescript, react, cs) | `spring` |
| `difficulty` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 난이도 | `SENIOR` |
| `id` | integer(int64) | 필수 | 카드 ID | `91` |
| `name` | string | 필수 | 개념 이름 | `낙관적 락` |
| `source` | string: SEED · AI · ADMIN | 필수 | 출처 (SEED 시드, AI 분석 초안, ADMIN 관리자 작성) | `AI` |
| `status` | string: DRAFT · PUBLISHED · HIDDEN | 필수 | 상태 (DRAFT 검수 대기, PUBLISHED 공개, HIDDEN 숨김) | `DRAFT` |
| `summary` | string | 필수 | 한 줄 요약 | `충돌이 드물다고 보고 저장 시점에 버전으로 충돌을 확인하는 동시성 제어 방식이다.` |
| `updatedAt` | string(date-time) | 필수 | 수정 시각 | `2026-11-20T14:20:00+09:00` |
| `wishCount` | integer(int32) | 필수 | 찜 수 | `0` |

### AdminQuizReportResponse

신고된 퀴즈 문항

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `87` |
| `answerIndex` | integer(int32) | 필수 | 정답 위치 (0부터) | `1` |
| `choices` | string[] | 필수 | 보기 | `["맞다","아니다"]` |
| `code` | string · null 가능 | 선택 | CODE_BLANK의 코드 | `null` |
| `comments` | string[] | 필수 | 최근 설명 (최대 3개, 최근 순) | `["ResponseEntity.ok()를 반환합니다."]` |
| `evidence` | (복합 스키마) | 선택 | 생성 때 확인한 근거 인용 (UC-2 전 문항은 null) | - |
| `explanation` | string · null 가능 | 선택 | 해설 | `status(201)로 201을 반환합니다.` |
| `lastReportedAt` | string(date-time) | 필수 | 최근 신고 시각 | `2026-12-15T10:21:00` |
| `question` | string | 필수 | 질문 | `200을 반환한다.` |
| `questionId` | integer(int64) | 필수 | 문항 ID | `412` |
| `reasons` | map<string, integer(int32)> | 필수 | 사유별 신고 수 | `{"WRONG_ANSWER":2}` |
| `reportCount` | integer(int32) | 필수 | 이 상태의 신고 수 | `2` |
| `status` | string: OPEN · ACCEPTED · REJECTED | 필수 | 신고 상태 | `OPEN` |
| `type` | string: MCQ · OX · CODE_BLANK · PREDICT_NEXT | 필수 | 문항 유형 | `OX` |

### AiUsageResponse

오늘(Asia/Seoul) AI 기능별 사용량과 남은 횟수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `aiAvailable` | boolean | 필수 | 지금 AI 요청을 받는지. 비상 스위치·서비스 전체 하루 상한이면 false이고 요청 버튼을 끈다 (WP-2 AC22) | `true` |
| `date` | string(date) | 필수 | 기준 날짜 (Asia/Seoul) | `2026-12-04` |
| `exempt` | boolean | 필수 | 한도 면제 계정(시연 계정, ai-limits.exempt-user-ids)인지. 화면은 사용량 절을 숨긴다 (AU-1 AC59) | `false` |
| `items` | [Item](#item)[] | 필수 | 종류별 사용량 (분석 → 면접 피드백 → 파일 설명 순) | - |
| `resetsAt` | string(date-time) | 필수 | 횟수가 다시 채워지는 시각 (다음 날 0시) | `2026-12-05T00:00:00+09:00` |

### AnalysisChangesResponse

이번 버전에서 바뀐 부분

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `base` | (복합 스키마) | 선택 | 비교한 기준 버전. 기준 분석이 없으면(첫 분석·다른 수준만 있음) null | - |
| `bases` | [BaseOption](#baseoption)[] | 필수 | 비교 기준으로 고를 수 있는 이전 분석: 같은 프로젝트에서 이 분석보다 먼저 요청한 내 DONE 분석, 최신순 (WP-11 AC16) | - |
| `files` | [ChangedFile](#changedfile)[] | 필수 | 새 파일·바뀐 파일. 선별 파일 먼저 중요도 내림차순, 그다음 경로 오름차순 | - |
| `newConcepts` | [NewConcept](#newconcept)[] | 필수 | 이번 버전에서 새로 연결된 개념 카드 (숨긴 카드 제외) | - |
| `removedPaths` | string[] | 필수 | 기준에만 있던(지워진) 경로. 경로 오름차순 최대 200개 | - |
| `removedPathsTruncated` | boolean | 필수 | 지워진 경로가 200개를 넘어 잘렸는지 | `false` |
| `summary` | [Summary](#summary) | 필수 | 개수 요약 | - |

### AnalysisConceptItem

분석 코드에 쓰인 개념 카드와 위치

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concept` | [ConceptSummaryResponse](#conceptsummaryresponse) | 필수 | 카드 요약 | - |
| `contextNote` | string · null 가능 | 선택 | 이 코드에서 개념이 쓰인 방식 (없으면 null) | `생성자로 TodoMapper를 받아 필드에 저장합니다.` |
| `endLine` | integer(int32) · null 가능 | 필수 | lineHint 끝 줄. startLine이 null이면 null | `15` |
| `fileId` | integer(int64) · null 가능 | 선택 | 개념이 쓰인 분석 파일 ID (없으면 null) | `102` |
| `filePath` | string · null 가능 | 선택 | 그 파일 경로 (없으면 null) | `src/main/java/com/example/todo/TodoService.java` |
| `grade` | string: CODE · AI | 필수 | 위치 근거 등급 (WP-5 AC3). 줄 범위가 파일 안이면 CODE, 그 밖은 AI | `CODE` |
| `lineHint` | string · null 가능 | 선택 | 줄 위치 L12 또는 L12-L30 (없으면 null) | `L8-L15` |
| `source` | string: AI · MANUAL | 필수 | 연결 출처 (AI 분석이 찾음, MANUAL 주인이 직접 연결, WP-7 AC28) | `AI` |
| `startLine` | integer(int32) · null 가능 | 필수 | lineHint 첫 줄 (WP-5 AC3). 줄 범위가 그 파일 안일 때만, 아니면 null | `8` |

### AnalysisConceptsResponse

분석에 연결된 개념 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `hiddenConcepts` | [HiddenConceptItem](#hiddenconceptitem)[] | 필수 | 주인이 숨긴 공개 카드 연결 (되살리기용, WP-7 AC28). 주인이 아니면 빈 배열 | - |
| `items` | [AnalysisConceptItem](#analysisconceptitem)[] | 필수 | 공개(PUBLISHED) 카드. 파일이 있는 것 먼저 파일 ID 순, 그다음 카드 ID 순 | - |
| `pendingCount` | integer(int32) | 필수 | 관리자 검수를 기다리는 새 개념(AI 초안) 수 | `1` |

### AnalysisDetailResponse

분석 상세 (개요 포함)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `baseVersionNumber` | integer(int32) · null 가능 | 선택 | 증분 재분석의 기준 버전 번호 (P-1b). 같은 프로젝트·수준의 이전 분석과 비교했으면 그 버전 번호, 아니면 null. 주인에게는 "바뀐 부분" 탭을 보이는 기준이다 | `1` |
| `canCompare` | boolean | 필수 | 같은 프로젝트에 이 분석보다 먼저 끝낸 내 분석이 있어 "바뀐 부분"에서 비교할 수 있는지 (WP-11 AC17). 수준·버전 번호와 관계없다. 주인이 아니면 false | `true` |
| `conceptRerunsLeft` | integer(int32) | 필수 | 남은 개념 다시 뽑기 횟수 (WP-5 AC35, 분석당 analysis.concept.max-reruns) | `2` |
| `conceptStatus` | string: READY · EMPTY · FAILED · RUNNING · null 가능 | 선택 | 개념 추출 결과 (WP-5 AC34): READY 연결 있음, EMPTY 연결 0개, FAILED 추출 실패, RUNNING 다시 뽑는 중. 추출 전이거나 이전 분석이면 null | `READY` |
| `createdAt` | string(date-time) | 필수 | 요청 시각 | `2026-11-24T14:20:00+09:00` |
| `deployConfigs` | [DeployConfig](#deployconfig)[] | 필수 | 실행·배포 구성 파일(Dockerfile·Docker Compose·GitHub Actions)에 적힌 사실 (AS-1 AC5). 주인이 아니거나 그런 파일이 없으면 빈 목록 | - |
| `droppedFileCount` | integer(int32) · null 가능 | 선택 | 상한(파일 수·합계·단일 크기)을 넘어 인덱스에서 뺀 파일 수 (F-28a). F-26a 이전 분석이면 null | `15` |
| `errorCode` | string · null 가능 | 선택 | 실패 사유 코드. FAILED가 아니면 null | `LLM_503` |
| `errorMessage` | string · null 가능 | 선택 | 실패 사유 문구. FAILED가 아니면 null | - |
| `explainedFileCount` | integer(int32) | 필수 | 설명이 만들어진 파일 수 | `14` |
| `fileCount` | integer(int32) | 필수 | 선별해 저장한 파일 수 | `14` |
| `focus` | string · null 가능 | 선택 | 요청 때 적은 중점 (WP-5 AC32). 없거나 주인이 아니면(mine = false) null (메모처럼 주인만 본다) | `로그인과 JWT 인증 흐름` |
| `id` | integer(int64) | 필수 | 분석 ID | `42` |
| `indexedFileCount` | integer(int32) · null 가능 | 선택 | 인덱스에 담은 파일 수 (커버리지, F-28a). F-26a 이전 분석이거나 인덱스를 만들기 전이면 null | `120` |
| `isPublic` | boolean | 필수 | 공개 여부 | `false` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 분석 수준 | `JUNIOR` |
| `liteMode` | boolean | 필수 | 간이 모드 여부. 성공한 LLM 호출 중 서버의 로컬 AI(Ollama)가 1건 이상이면 true. 처리 중이면 그 시점까지의 기록으로 계산한다 (F-27) | `false` |
| `maxFlows` | integer(int32) | 필수 | 분석당 FAILED가 아닌 실행 흐름 상한 (analysis.flow.max-per-analysis) | `6` |
| `memo` | string · null 가능 | 선택 | 메모. 주인이 아니면(mine = false) 항상 null | `JWT 필터 순서 다시 보기` |
| `mine` | boolean | 필수 | 요청한 회원의 분석인지 | `true` |
| `overview` | (복합 스키마) | 선택 | 프로젝트 개요. 개요 생성 전·실패 시 null | - |
| `owner` | [AnalysisOwnerResponse](#analysisownerresponse) | 필수 | 분석 주인 | - |
| `progress` | integer(int32) | 필수 | 진행률 (0~100) | `100` |
| `project` | (복합 스키마) | 선택 | 붙은 프로젝트 (P-1a). 주인이 아니면(mine = false) null (주인의 프로젝트 이름·id, #468) | - |
| `projectName` | string · null 가능 | 선택 | 프로젝트 이름 | `todo-app` |
| `quizFailReason` | string: LLM_UNAVAILABLE · NO_VALID_QUESTIONS · ALL_REJECTED · null 가능 | 선택 | 퀴즈 실패 이유 (#559). quizStatus가 FAILED일 때만 값이 있고, 이유를 모르면(중단 등) null. LLM_UNAVAILABLE AI 서비스 응답 없음, NO_VALID_QUESTIONS 근거를 확인할 수 있는 문항 없음, ALL_REJECTED 정답이 하나인지 점검에서 모두 빠짐 | `NO_VALID_QUESTIONS` |
| `quizRegenerationsLeft` | integer(int32) | 필수 | 퀴즈 다시 만들기 남은 횟수 (분석당 3회 − 사용, 최소 0, L-1a) (범위 0~) | `2` |
| `quizStatus` | string: GENERATING · READY · FAILED · null 가능 | 선택 | 퀴즈 상태. GENERATING 재생성 중, READY 퀴즈 있음, FAILED 생성 실패(다시 만들 수 있음). QUIZ 단계를 끝내기 전이면 null (L-1a) | `READY` |
| `sameCommitAnalysisId` | integer(int64) · null 가능 | 선택 | 같은 프로젝트·커밋·수준의 이전 DONE 분석 ID (WP-4 C6). 바뀐 파일이 없어 설명을 재사용했다는 안내용. 간이 모드로 끝난 분석은 세지 않는다. 수준이 다르거나 ZIP이거나 주인이 아니거나 없으면 null | `41` |
| `sourceRef` | string · null 가능 | 선택 | 분석한 브랜치 (WP-4 D2). 기본 브랜치면 null | `dev` |
| `sourceSubdir` | string · null 가능 | 선택 | 분석한 하위 폴더 (WP-4 D2). 전체면 null | `backend` |
| `sourceType` | string: URL · ZIP | 필수 | 입력 종류 | `ZIP` |
| `sourceUrl` | string · null 가능 | 선택 | 저장소 주소(정규화). ZIP 분석이면 null (F-05b AC12) | `https://github.com/octo/todo-app` |
| `stackDepths` | [StackDepth](#stackdepth)[] | 필수 | 스택마다 어디까지 읽었는지 (AS-1 AC1). 깊은 순. 찾은 API와 요청 흐름이 지나간 파일로 계산한다. 개요가 없으면 빈 목록 | - |
| `stackSummary` | string · null 가능 | 선택 | 감지한 스택 (WP-4 D3). 프롬프트 첫 줄에 쓴다. 선별 전·이전 분석이면 null | `Spring Boot·MyBatis 백엔드와 React·TypeScript 프런트` |
| `status` | string: QUEUED · FETCHING · FILTERING · SELECTING · EXPLAINING · EXTRACTING · QUIZ · DONE · FAILED | 필수 | 진행 상태 | `DONE` |
| `title` | string · null 가능 | 선택 | 제목 | `todo-app` |
| `unsupportedFiles` | [UnsupportedFilesResponse](#unsupportedfilesresponse) | 필수 | 읽지 않은 지원 밖 파일 (WP-4 C4). 다른 언어 코드·문서 등. 무시 폴더·생성물·비밀 파일·이미지는 세지 않는다. 없으면 count 0 | - |
| `version` | (복합 스키마) | 선택 | 붙은 버전 (P-1a). 저장소 분석이 아직 FETCHING이거나 받기 전에 실패했으면 null. 주인이 아니면(mine = false) null (커밋 sha·메시지, #468) | - |

### AnalysisEstimateResponse

분석 예상 소요 시간

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `sampleSize` | integer(int32) | 필수 | 중앙값을 낸 분석 수 (최대 20) | `20` |
| `typicalSeconds` | integer(int32) · null 가능 | 선택 | 보통 걸리는 시간(초, 완료 시각 − 접수 시각의 중앙값). 표본이 3개 미만이면 null | `210` |

### AnalysisFileResponse

분석 파일 (코드 포함)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `aiReadChars` | integer(int32) · null 가능 | 선택 | AI가 읽은 앞부분 글자 수 (WP-4 C3). truncated가 아니면 null | `6000` |
| `commonMisconception` | string · null 가능 | 선택 | 이 파일을 읽을 때 흔한 오해 한 가지 (F-27b). 근거가 없거나 V21 이전 분석이면 null | `@AuthenticationPrincipal이 붙은 매개변수가 항상 채워진다고 생각하기 쉽지만, 로그인하지 않은 요청이면 null이 들어옵니다.` |
| `content` | string | 필수 | 코드 내용 | `package com.example.todo;` |
| `explainStatus` | string: PENDING · DONE · FAILED · null 가능 | 선택 | 요청 시 설명 상태 (F-28b). 요청한 적 없거나 분석 파이프라인이 만든 설명이면 null | - |
| `explanationSource` | string: FULL_RUN · null 가능 | 선택 | 해설 출처 (UX-8a AC19). 전체 실행이 만든 선별 밖 파일 해설이면 FULL_RUN, 그 밖에는 null | - |
| `id` | integer(int64) | 필수 | 파일 ID | `101` |
| `layer` | string: controller · service · mapper · vue · js · config · domain · other · test · migration · deploy · doc | 필수 | 레이어 | `controller` |
| `path` | string | 필수 | 프로젝트 루트 기준 경로 | `src/main/java/com/example/todo/TodoController.java` |
| `role` | string · null 가능 | 선택 | 한 줄 역할. 설명을 만들지 못했으면 null | - |
| `selected` | boolean | 필수 | 분석 때 설명 대상으로 선별됨 (F-26a). false면 인덱스에만 있는 파일 (F-28b) | `true` |
| `summary` | string · null 가능 | 선택 | 파일 설명. 설명을 만들지 못했으면 null | - |
| `truncated` | boolean | 필수 | AI가 앞부분만 읽고 설명했는지 (WP-4 C3). 선별 파일의 원문이 파일당 프롬프트 상한(6,000자)보다 길면 true. 선별 밖 파일은 항상 false | `false` |
| `unverifiedNames` | string[] | 필수 | 설명(다른 수준 포함)의 백틱 이름 가운데 프로젝트 코드에서 찾지 못한 것 (TR-1 AC7). 화면은 "추정"을 붙인다. 없으면 빈 배열 | - |
| `whyThisWay` | string · null 가능 | 선택 | 왜 이렇게 썼나 (수준별 난이도, F-27b). 설명을 만들지 못했거나 근거가 없거나 V21 이전 분석이면 null | `쓰기와 읽기를 서로 다른 서비스로 나눠 조회 쪽은 화면에 맞는 형태를 MyBatis로 바로 만들고, 쓰기 쪽은 도메인 규칙에 집중하게 했습니다.` |

### AnalysisFileSummaryResponse

분석 파일 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `aiReadChars` | integer(int32) · null 가능 | 선택 | AI가 읽은 앞부분 글자 수 (WP-4 C3). truncated가 아니면 null | `6000` |
| `explainStatus` | string: PENDING · DONE · FAILED · null 가능 | 선택 | 요청 시 설명 상태 (F-28b). 요청한 적 없거나 분석 파이프라인이 만든 설명이면 null | - |
| `id` | integer(int64) | 필수 | 파일 ID | `101` |
| `layer` | string: controller · service · mapper · vue · js · config · domain · other · test · migration · deploy · doc | 필수 | 레이어 | `controller` |
| `path` | string | 필수 | 프로젝트 루트 기준 경로 | `src/main/java/com/example/todo/TodoController.java` |
| `role` | string · null 가능 | 선택 | 한 줄 역할. 설명을 만들지 못했으면 null | `할 일 목록·등록·완료 API를 제공하는 컨트롤러` |
| `selected` | boolean | 필수 | 분석 때 설명 대상으로 선별됨 (F-26a). false면 인덱스에만 있는 파일 (F-28b) | `true` |
| `summary` | string · null 가능 | 선택 | 파일 설명. 설명을 만들지 못했으면 null | `@RestController가 붙어 있어 메서드의 반환값이 JSON으로 응답됩니다.` |
| `truncated` | boolean | 필수 | AI가 앞부분만 읽고 설명했는지 (WP-4 C3). 선별 파일의 원문이 파일당 프롬프트 상한(6,000자)보다 길면 true. 선별 밖 파일은 항상 false | `false` |

### AnalysisMapResponse

분석 지도 (층 → 모듈 → 파일)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `base` | (복합 스키마) | 선택 | 비교한 기준 분석 (주인이고 이전 분석이 있을 때만, AC32) | - |
| `deletedFiles` | [DeletedFile](#deletedfile)[] | 필수 | 기준 분석에 있었지만 지금은 없는 파일 (doc 제외, AC33) | - |
| `fullRunStatus` | string: OFF · PENDING · RUNNING · DONE · PARTIAL · FAILED | 필수 | - | - |
| `layers` | [Layer](#layer)[] | 필수 | - | - |

### AnalysisOverview

프로젝트 개요 (AI 생성 + 규칙 기반 API 목록)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `apis` | [ApiEndpoint](#apiendpoint)[] | 필수 | 컨트롤러 매핑 어노테이션으로 탐지한 API (path → method 순, 관리자 API는 뒤, 최대 300개) | - |
| `layers` | [LayerRole](#layerrole)[] | 필수 | 레이어별 역할 | - |
| `metaphor` | (복합 스키마) | 선택 | 프로젝트를 관통하는 비유 (WP-6 F2). 입문 개요에만 있고 주니어·숙련·옛 분석·검증 실패면 null | - |
| `readingOrder` | [ReadingStep](#readingstep)[] | 필수 | 처음 읽을 파일 순서 (최대 5개) | - |
| `summary` | string | 필수 | 프로젝트 요약 (800자 이내) | `할 일을 등록하고 완료 표시하는 Todo 웹 서비스입니다.` |
| `techStack` | string[] | 필수 | 기술 스택 (최대 10개, 항목 40자 이내) | - |

### AnalysisOwnerResponse

분석 주인

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 회원 ID | `7` |
| `nickname` | string | 필수 | 닉네임 | `vibecoder` |

### AnalysisProjectRefResponse

분석이 붙은 프로젝트

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 프로젝트 ID | `12` |
| `name` | string | 필수 | 프로젝트 이름 | `todo-app` |

### AnalysisStatusResponse

분석 진행 상태

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `errorCode` | string: ANALYSIS_004 · ANALYSIS_400 · ANALYSIS_413 · ANALYSIS_415 · ANALYSIS_021 · ANALYSIS_022 · ANALYSIS_500 · ANALYSIS_502 · ANALYSIS_503 · LLM_502 · LLM_503 · null 가능 | 선택 | 실패 사유 코드. FAILED가 아니면 null. ANALYSIS_021은 주인이 취소함 (WP-4 AC9), ANALYSIS_022는 저장소는 있는데 고른 브랜치가 없음 (WP-4 AC22). ANALYSIS_413은 저장소 아카이브 크기 초과(URL 분석)에서만 나오고, 코드 파일 수·합계로는 실패하지 않는다 | `ANALYSIS_413` |
| `errorMessage` | string · null 가능 | 선택 | 사용자에게 보여 줄 실패 사유. FAILED가 아니면 null | `저장소 아카이브가 200MB를 넘습니다. ZIP으로 필요한 코드만 올려 주세요.` |
| `estimatedSecondsLeft` | integer(int32) · null 가능 | 선택 | 남은 예상 시간(초) = round(최근 DONE 20개 소요 시간 중앙값 × (100 − 진행률) / 100) (WP-4 AC21). 표본이 3개 미만이거나 대기 중·끝난 분석이면 null | `126` |
| `explainedFileCount` | integer(int32) | 필수 | 설명이 저장된 선별 파일 수 (상세의 explainedFileCount와 같다). 진행 화면의 "파일 설명 n/m" | `6` |
| `fullAnalysis` | boolean | 필수 | 모든 파일 해설을 켜고 요청했는지 (AX-1 AC1, AU-1 AC17 예상 시간 계산) | `true` |
| `indexedFileCount` | integer(int32) · null 가능 | 선택 | 인덱스에 담은 파일 수 (AU-1 AC17 예상 시간 계산). SELECTING 전이면 null | `1450` |
| `overviewReady` | boolean | 필수 | 개요가 저장되었는지. EXPLAINING 중 true가 되면 화면이 개요를 먼저 보여 준다 (F-28a, #113) | `true` |
| `progress` | integer(int32) | 필수 | 진행률 (0~100). FAILED면 실패 직전 값 | `15` |
| `queuePosition` | integer(int32) · null 가능 | 선택 | QUEUED일 때 대기 순번 (내 앞에서 기다리는 분석 수 + 1, 전체 회원 기준). 그 밖에는 null (WP-4 AC6) | `2` |
| `quizFailReason` | string: LLM_UNAVAILABLE · NO_VALID_QUESTIONS · ALL_REJECTED · null 가능 | 선택 | 퀴즈 실패 이유 (#559). quizStatus가 FAILED일 때만 값이 있고, 이유를 모르면(중단 등) null. LLM_UNAVAILABLE AI 서비스 응답 없음, NO_VALID_QUESTIONS 근거를 확인할 수 있는 문항 없음, ALL_REJECTED 정답이 하나인지 점검에서 모두 빠짐 | `NO_VALID_QUESTIONS` |
| `quizStatus` | string: GENERATING · READY · FAILED · null 가능 | 선택 | 퀴즈 상태. GENERATING 재생성 중, READY 퀴즈 있음, FAILED 생성 실패(다시 만들 수 있음). QUIZ 단계를 끝내기 전이면 null (L-1a) | `READY` |
| `recentFiles` | string[] | 필수 | 설명이 저장된 선별 파일 경로, 저장 순서로 최대 30개 (WP-4 AC7 진행 기록). 기준 분석에서 재사용한 설명 포함. EXPLAINING 전·대기 중·끝난 분석은 빈 배열 | - |
| `sameCommitAnalysisId` | integer(int64) · null 가능 | 선택 | 같은 프로젝트·커밋·수준의 이전 DONE 분석 ID (WP-4 AC20). 바뀐 파일이 없어 설명을 재사용했다는 안내용. 간이 모드로 끝난 분석은 세지 않고, 주인이 아니거나 없으면 null | `41` |
| `selectedFileCount` | integer(int32) | 필수 | 선별해 저장한 파일 수 (상세의 fileCount와 같다). SELECTING 전이면 0 | `30` |
| `sourceUrl` | string · null 가능 | 선택 | 저장소 주소(정규화). ZIP 분석이면 null. FAILED 화면의 "저장소 보기" 링크 (F-19 AC12) | `https://github.com/octo/todo-app` |
| `status` | string: QUEUED · FETCHING · FILTERING · SELECTING · EXPLAINING · EXTRACTING · QUIZ · DONE · FAILED | 필수 | 진행 상태 | `FILTERING` |
| `updatedAt` | string(date-time) | 필수 | 마지막 상태 변경 시각 | `2026-11-24T14:20:01+09:00` |

### AnalysisStructureResponse

파일 의존 그래프

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `edges` | [StructureEdge](#structureedge)[] | 필수 | 코드에서 확정한 연결 (from → to → type 순, 상한까지) | - |
| `edgesTruncated` | boolean | 필수 | 연결이 상한을 넘어 잘렸는가 | `false` |
| `nodes` | [StructureNode](#structurenode)[] | 필수 | 모든 선별 파일, scope=all이면 인덱스 파일 전체(상한까지) (fileId 오름차순) | - |
| `nodesTruncated` | boolean | 필수 | scope=all 노드가 상한을 넘어 잘렸는가 (WP-5 AC15). 선별 파일과 그와 이어진 파일을 먼저 남긴다 | `false` |
| `unresolved` | [UnresolvedLink](#unresolvedlink)[] | 필수 | 확인하지 못한 연결 (fileId → line 순, 상한까지) | - |
| `unresolvedTruncated` | boolean | 필수 | 확인하지 못한 연결이 상한을 넘어 잘렸는가 | `false` |

### AnalysisSummaryResponse

분석 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `createdAt` | string(date-time) | 필수 | 요청 시각 | `2026-11-24T14:20:00+09:00` |
| `hasQuiz` | boolean | 필수 | 퀴즈가 있는지 (팀 공유 선택 목록에서 퀴즈 없는 분석을 거른다, T-1a) | `true` |
| `id` | integer(int64) | 필수 | 분석 ID | `42` |
| `isPublic` | boolean | 필수 | 공개 여부 | `false` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 분석 수준 | `JUNIOR` |
| `memo` | string · null 가능 | 선택 | 메모 (F-19) | `JWT 필터 순서 다시 보기` |
| `progress` | integer(int32) | 필수 | 진행률 (0~100) | `25` |
| `projectId` | integer(int64) | 필수 | 붙은 프로젝트 ID (P-1a) | `12` |
| `projectName` | string · null 가능 | 선택 | 프로젝트 이름 (ZIP 파일명에서 .zip을 뺀 이름) | `todo-app` |
| `sourceType` | string: URL · ZIP | 필수 | 입력 종류 | `ZIP` |
| `status` | string: QUEUED · FETCHING · FILTERING · SELECTING · EXPLAINING · EXTRACTING · QUIZ · DONE · FAILED | 필수 | 진행 상태 | `SELECTING` |
| `title` | string · null 가능 | 선택 | 제목 (처음에는 프로젝트 이름) | `todo-app` |
| `versionNumber` | integer(int32) · null 가능 | 선택 | 붙은 버전 번호 (P-1a). 저장소 분석이 아직 FETCHING이거나 받기 전에 실패했으면 null | `2` |

### AnalysisVersionRefResponse

분석이 붙은 버전

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `commitMessage` | string · null 가능 | 선택 | 커밋 메시지 첫 줄 | `feat: JWT 로그인` |
| `commitSha` | string · null 가능 | 선택 | 커밋 SHA (40자) | `9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182` |
| `committedAt` | string(date-time) · null 가능 | 선택 | 커밋 시각 | `2026-11-28T14:02:11+09:00` |
| `id` | integer(int64) | 필수 | 버전 ID | `31` |
| `number` | integer(int32) | 필수 | 버전 번호 | `2` |

### AnswerPeerQuestionRequest

피어 질문 답 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answer` | string | 필수 | 답 (1~2000자) (길이 0~2000자) | `동시에 가입하면 10명을 넘을 수 있어서 팀 행을 잠갔어요.` |

### ApiEndpoint

탐지한 API

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileId` | integer(int64) | 필수 | 매핑이 있는 파일 ID | `101` |
| `fileSelected` | boolean · null 가능 | 선택 | 매핑이 있는 파일이 선별(설명 대상) 파일인지. false면 그 파일 상세는 열 수 없다. F-26b 전에 저장된 개요는 null(선별로 본다) | `true` |
| `method` | string | 필수 | HTTP 메서드 (method 없는 @RequestMapping은 ANY) | `GET` |
| `path` | string | 필수 | 경로 | `/api/todos/{id}` |

### AskQuestionRequest

코드 질문 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `context` | (복합 스키마) | 선택 | 서랍 맥락 (FR-1 0.2절, FR-1c AC28) | - |
| `conversationId` | integer(int64) · null 가능 | 선택 | 이어 물을 대화 ID (WP-15 AC8). 없으면 새 대화. 내 대화·이 분석·답을 받은 턴이 있어야 한다 | `77` |
| `endLine` | integer(int32) · null 가능 | 선택 | 붙인 줄 범위 끝 (포함, startLine 이상) | `60` |
| `fileId` | integer(int64) · null 가능 | 선택 | 질문에 붙인 파일 ID (AC27). 그 파일을 볼 수 있어야 한다 | `4120` |
| `presetKey` | string: entry · storage · errors · null 가능 | 선택 | 미리 정한 질문 버튼 (AC31) | - |
| `question` | string | 필수 | 질문 (앞뒤 공백을 지운 뒤 1~500자) | `주문 저장은 어디서 트랜잭션을 거나요?` |
| `room` | string: OVERVIEW · MAP · LEARN · TALK · null 가능 | 선택 | 질문을 보낸 방 (FR-1c AC28). 없으면 context.room, 둘 다 없으면 예전 질문처럼 다룬다 | - |
| `startLine` | integer(int32) · null 가능 | 선택 | 붙인 줄 범위 시작 (fileId가 있을 때만, 1부터) | `30` |

### Base

비교 기준 분석

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | - | `41` |
| `versionNumber` | integer(int32) · null 가능 | 선택 | 기준 분석의 버전 번호 | `2` |

### BaseOption

고를 수 있는 이전 분석

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `31` |
| `createdAt` | string(date-time) | 필수 | 요청 시각 | `2026-12-05T09:30:00+09:00` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 수준 | `JUNIOR` |
| `versionNumber` | integer(int32) · null 가능 | 선택 | 버전 번호 | `1` |

### Blank

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `materialNo` | integer(int32) | 선택 | - | - |
| `question` | string | 선택 | - | - |

### Card

추천 개념 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 카드 ID | `35` |
| `name` | string | 필수 | 카드 이름 | `스프링 부트 자동 구성` |

### CareerCardResponse

직무 트랙 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 선택 | 카드 id | `12` |
| `name` | string | 선택 | 카드 이름 | `의존성 주입 (DI)` |
| `status` | string: PROVEN · STUDIED · TODO | 선택 | 내 상태 | - |

### CareerGoalRequest

취업 목표 저장 요청. 보낸 값으로 통째로 바꾼다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `company` | string · null 가능 | 선택 | 목표 회사 (100자 이하, 선택) (길이 0~100자) | `왜이코드` |
| `jobRole` | string: BACKEND · FRONTEND · FULLSTACK · DATA · UNDECIDED | 필수 | 희망 직무 (채용 직무명) | `BACKEND` |
| `postingText` | string · null 가능 | 선택 | 채용 공고 본문 (5,000자 이하, 선택. 본인만 본다) (길이 0~5000자) | - |

### CareerGoalResponse

내 취업 목표. 정하지 않았으면 set=false이고 직무·회사·공고가 null

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `company` | string · null 가능 | 선택 | 목표 회사 | `왜이코드` |
| `interviewDate` | string(date) · null 가능 | 선택 | 면접일 (학습 목표의 면접일) | `2026-12-30` |
| `jobRole` | string: BACKEND · FRONTEND · FULLSTACK · DATA · UNDECIDED · null 가능 | 선택 | 희망 직무 (채용 직무명) | `BACKEND` |
| `jobRoleName` | string · null 가능 | 선택 | 희망 직무 이름 | `백엔드` |
| `ncsJob` | string · null 가능 | 선택 | 뒤에서 매핑한 NCS 직무 (WP-8 희망 직무 코드) | `APP_SW` |
| `postingText` | string · null 가능 | 선택 | 채용 공고 본문 (본인만) | - |
| `set` | boolean | 선택 | 목표를 정했는지 (첫 방문 시작 안내 AC84) | `true` |
| `updatedAt` | string(date-time) · null 가능 | 선택 | 마지막 저장 시각 | - |

### CareerKeywordResponse

공고 키워드 하나

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 선택 | 카드 id | `12` |
| `keyword` | string | 선택 | 공고에서 찾은 말 | `Spring` |
| `name` | string | 선택 | 카드 이름 | `IoC 컨테이너와 빈` |
| `status` | string: PROVEN · STUDIED · TODO | 선택 | 내 상태 | - |

### CareerReadinessResponse

목표 직무 준비도. 목표를 정하지 않았으면 set=false, 빈 트랙·빈 키워드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `company` | string · null 가능 | 선택 | 목표 회사 | `왜이코드` |
| `interviewDate` | string(date) · null 가능 | 선택 | 면접일 (학습 목표의 면접일, AC87 D-day) | - |
| `jobRole` | string: BACKEND · FRONTEND · FULLSTACK · DATA · UNDECIDED · null 가능 | 선택 | 희망 직무 (채용 직무명) | `BACKEND` |
| `jobRoleName` | string · null 가능 | 선택 | 희망 직무 이름 | `백엔드` |
| `posting` | [PostingMatchResponse](#postingmatchresponse) | 선택 | 공고 키워드 대조 | - |
| `set` | boolean | 선택 | 목표를 정했는지 | `true` |
| `tracks` | [CareerTrackResponse](#careertrackresponse)[] | 선택 | 직무 트랙 준비도 (직무마다 정한 순서) | - |

### CareerTrackResponse

직무 트랙 준비도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `cards` | [CareerCardResponse](#careercardresponse)[] | 선택 | 트랙 순서대로 카드 | - |
| `key` | string | 선택 | 트랙 키 | `spring-backend` |
| `name` | string | 선택 | 트랙 이름 | `Spring 백엔드 입문` |
| `proven` | integer(int32) | 선택 | 코드로 증명된 카드 수 | `3` |
| `studied` | integer(int32) | 선택 | 공부한 카드 수 (증명됨 제외) | `5` |
| `total` | integer(int32) | 선택 | 공개 카드 수 | `14` |

### ChallengeDetailResponse

챌린지 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `description` | string · null 가능 | 필수 | 설명 (없으면 null) | `분석한 프로젝트의 퀴즈를 기간 안에 10번 풀어 보세요.` |
| `endDate` | string(date) | 필수 | 종료일 (포함) | `2026-11-30` |
| `goalType` | string: REVIEW_COUNT · QUIZ_COUNT · ANALYSIS_COUNT | 필수 | 목표 유형 (REVIEW_COUNT 개념 복습, QUIZ_COUNT 퀴즈, ANALYSIS_COUNT 분석) | `QUIZ_COUNT` |
| `goalValue` | integer(int32) | 필수 | 목표값 | `10` |
| `id` | integer(int64) | 필수 | 챌린지 ID | `7` |
| `imageUrl` | string · null 가능 | 필수 | 대표 이미지 공개 주소 (없으면 null) | `/uploads/challenges/3f2b9c1e-8a4d-4f7e-9b1a-2c5d6e7f8a90.png` |
| `participantCount` | integer(int64) | 필수 | 참여자 수 | `2` |
| `participation` | (복합 스키마) | 필수 | 내 참여·달성도 (비로그인이거나 참여하지 않았으면 null) | - |
| `startDate` | string(date) | 필수 | 시작일 | `2026-11-20` |
| `status` | string: UPCOMING · ONGOING · ENDED | 필수 | 상태 (UPCOMING 예정, ONGOING 진행 중, ENDED 종료). 오늘(Asia/Seoul) 기준으로 계산 | `ONGOING` |
| `title` | string | 필수 | 제목 | `12월 퀴즈 챌린지` |

### ChallengeProgressResponse

내 챌린지 참여·달성도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `completedAt` | string(date-time) · null 가능 | 필수 | 달성 시각 (미달성이면 null) | `2026-11-24T10:15:00+09:00` |
| `goalValue` | integer(int32) | 필수 | 목표값 | `10` |
| `joinedAt` | string(date-time) | 필수 | 참여 시각 | `2026-11-22T21:05:00+09:00` |
| `progress` | integer(int32) | 필수 | 달성도 (기간 안 활동 수, 목표값을 넘지 않는다) | `3` |

### ChallengeSummaryResponse

챌린지 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endDate` | string(date) | 필수 | 종료일 (포함) | `2026-11-30` |
| `goalType` | string: REVIEW_COUNT · QUIZ_COUNT · ANALYSIS_COUNT | 필수 | 목표 유형 (REVIEW_COUNT 개념 복습, QUIZ_COUNT 퀴즈, ANALYSIS_COUNT 분석) | `QUIZ_COUNT` |
| `goalValue` | integer(int32) | 필수 | 목표값 | `10` |
| `id` | integer(int64) | 필수 | 챌린지 ID | `7` |
| `imageUrl` | string · null 가능 | 필수 | 대표 이미지 공개 주소 (없으면 null) | `/uploads/challenges/3f2b9c1e-8a4d-4f7e-9b1a-2c5d6e7f8a90.png` |
| `joined` | boolean | 필수 | 내가 참여했는지 (비로그인이면 false) | `true` |
| `participantCount` | integer(int64) | 필수 | 참여자 수 | `2` |
| `startDate` | string(date) | 필수 | 시작일 | `2026-11-20` |
| `status` | string: UPCOMING · ONGOING · ENDED | 필수 | 상태 (UPCOMING 예정, ONGOING 진행 중, ENDED 종료). 오늘(Asia/Seoul) 기준으로 계산 | `ONGOING` |
| `title` | string | 필수 | 제목 | `12월 퀴즈 챌린지` |

### ChangePasswordRequest

비밀번호 변경 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `currentPassword` | string | 필수 | 현재 비밀번호 (길이 1~자) | `vibe1234` |
| `newPassword` | string | 필수 | 새 비밀번호. 8~64자의 ASCII 영문·숫자·특수문자(공백 포함), 영문과 숫자를 각각 1자 이상. 현재와 달라야 한다 | `newVibe5678` |

### ChangedFile

새 파일·바뀐 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `change` | string: ADDED · MODIFIED | 필수 | ADDED 새 파일, MODIFIED 바뀐 파일 (UNCHANGED는 목록에 없다) | `ADDED` |
| `explanationReused` | boolean | 필수 | 기준 분석의 설명을 이어받음 (새·바뀐 파일은 늘 false) | `false` |
| `fileId` | integer(int64) | 필수 | 파일 ID | `9012` |
| `path` | string | 필수 | 경로 | `src/main/java/com/octo/todo/auth/JwtProvider.java` |
| `role` | string · null 가능 | 선택 | 한 줄 역할. 선별되지 않았거나 설명이 없으면 null | `JWT 발급·검증` |
| `selected` | boolean | 필수 | 설명 대상으로 선별됨 | `true` |

### Citation

답의 출처 (코드는 파일:줄 범위, 그 밖은 카드·NCS·내 기록)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) · null 가능 | 선택 | 개념 카드 ID (CARD만) | `15` |
| `endLine` | integer(int32) · null 가능 | 선택 | 끝 줄 (CODE만, 포함) | `55` |
| `fileId` | integer(int64) · null 가능 | 선택 | 파일 ID (CODE만) | `4120` |
| `kind` | string: CODE · CARD · NCS · RECORD | 필수 | 출처 종류 (FR-1c) | - |
| `path` | string · null 가능 | 선택 | 경로 (CODE만. 파일을 넣고 빼도 남는 정본) | `src/main/java/com/shop/order/OrderService.java` |
| `ref` | string · null 가능 | 선택 | 보여 줄 이름 (CARD 카드 이름·NCS 능력단위 이름·RECORD 기록 요약. CODE는 null) | `트랜잭션` |
| `startLine` | integer(int32) · null 가능 | 선택 | 시작 줄 (CODE만, 1부터) | `41` |

### CodeConversationSummary

코드 질문 대화 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conversationId` | integer(int64) | 필수 | 대화 ID (= 그 대화 첫 질문 ID) | `77` |
| `lastAskedAt` | string(date-time) | 필수 | 마지막 질문 시각 | `2026-12-11T14:05:40` |
| `title` | string | 필수 | 제목 (대화의 첫 질문) | `주문 저장은 어디서 트랜잭션을 거나요?` |
| `turns` | integer(int32) | 필수 | 답을 받은 턴 수 | `2` |

### CodeQuestionResponse

코드 질문과 답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answer` | string | 필수 | 답. 근거 문장 끝의 [k]는 citations의 k번째(1부터). found가 false면 안내 문구 | `OrderService.create에 붙은 @Transactional이 저장과 재고 차감을 한 트랜잭션으로 묶습니다 [1].` |
| `citations` | [Citation](#citation)[] | 필수 | 출처 (파일:줄 범위, 최대 5개) | - |
| `context` | (복합 스키마) | 선택 | 질문에 붙은 서랍 맥락 (FR-1c AC28). 예전 질문은 null | - |
| `conversationId` | integer(int64) | 필수 | 대화 ID (= 그 대화 첫 질문 ID). 이어 물을 때 요청의 conversationId로 보낸다 (WP-15) | `77` |
| `createdAt` | string(date-time) | 필수 | 질문한 시각 | `2026-12-10T14:03:11+09:00` |
| `found` | boolean | 필수 | 코드에서 근거를 찾았는지. false면 citations가 비어 있다 | `true` |
| `id` | integer(int64) | 필수 | 질문 ID | `77` |
| `presetKey` | string: entry · storage · errors · null 가능 | 선택 | 미리 정한 질문 버튼 | - |
| `question` | string | 필수 | 질문 | `주문 저장은 어디서 트랜잭션을 거나요?` |
| `room` | string: OVERVIEW · MAP · LEARN · TALK · null 가능 | 선택 | 질문을 보낸 방 (FR-1c AC28). 예전 질문은 null | - |

### CodeSearchResponse

분석 안 코드 검색 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `hits` | [Hit](#hit)[] | 필수 | 찾은 곳. 선정 파일 먼저 경로순, 파일마다 줄 5개·전체 50개까지 | - |
| `query` | string | 필수 | trim한 검색어 | `transaction` |
| `truncated` | boolean | 필수 | 50개를 넘어 잘렸는지 | `false` |

### CommentListResponse

댓글 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [CommentResponse](#commentresponse)[] | 필수 | 가장 최근 200개를 최상위 작성순, 각 최상위 바로 뒤에 그 답글 작성순으로 늘어놓은 평평한 목록 (자리표시 포함) | - |
| `total` | integer(int64) | 필수 | 그 글의 댓글 수 (자리표시 제외). items 중 자리표시가 아닌 수보다 크면 오래된 댓글은 빠진 것 | `2` |

### CommentRequest

댓글 작성·수정 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `content` | string | 필수 | 내용 (앞뒤 공백 제외 1~500자, 글자 그대로 저장) (길이 0~500자) | `같은 클래스 안에서 호출하면 프록시를 거치지 않아서 트랜잭션이 안 걸려요.` |
| `parentId` | integer(int64) · null 가능 | 선택 | 답할 댓글 ID (WP-13b J7, 작성에서만). 답글을 가리키면 그 답글의 부모 아래에 붙는다(1단계). 없으면 최상위 댓글 | `101` |

### CommentResponse

댓글

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `authorId` | integer(int64) · null 가능 | 필수 | 작성자 ID (탈퇴한 회원·자리표시면 null) | `9` |
| `authorNickname` | string · null 가능 | 필수 | 작성자 현재 닉네임 (탈퇴한 회원이면 "탈퇴한 사용자", 자리표시면 null) | `스프링러버` |
| `content` | string | 필수 | 내용 (글자 그대로. 화면은 HTML로 해석하지 않는다. 자리표시면 빈 문자열) | `같은 클래스 안에서 호출하면 프록시를 거치지 않아서 트랜잭션이 안 걸려요.<br>별도 빈으로 빼 보세요.` |
| `createdAt` | string(date-time) | 필수 | 작성 시각 | `2026-11-20T14:10:05+09:00` |
| `deleted` | boolean | 필수 | 답글이 남아 "삭제된 댓글입니다"로 보일 자리표시인지 | `false` |
| `edited` | boolean | 필수 | 수정한 적이 있는지 (updatedAt이 createdAt보다 뒤) | `false` |
| `id` | integer(int64) | 필수 | 댓글 ID | `101` |
| `parentId` | integer(int64) · null 가능 | 필수 | 최상위 댓글 ID (최상위 댓글이면 null). 답글은 한 단계만 있다 | `101` |
| `replyToNickname` | string · null 가능 | 필수 | 답을 받은 회원 닉네임 (최상위 댓글·탈퇴한 상대면 null) | `코딩새싹` |
| `updatedAt` | string(date-time) | 필수 | 마지막 수정 시각 (수정한 적 없으면 작성 시각) | `2026-11-20T14:10:05+09:00` |

### CommunityReportRequest

글·댓글 신고 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `reason` | string: SPAM · ABUSE · PRIVACY · OTHER | 필수 | 신고 사유 | `SPAM` |

### CommunityReportResponse

신고 대기열 항목 (대상별로 묶음)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `authorId` | integer(int64) · null 가능 | 필수 | 작성자 ID (탈퇴한 회원이면 null) | `44` |
| `authorNickname` | string · null 가능 | 필수 | 작성자 닉네임 (탈퇴한 회원이면 "탈퇴한 사용자") | `홍보봇` |
| `excerpt` | string · null 가능 | 필수 | 글이면 제목, 댓글이면 본문 앞 80자 | `광고 링크 ...` |
| `lastReportedAt` | string(date-time) | 필수 | 최근 신고 시각 | `2026-12-08T10:00:00+09:00` |
| `postId` | integer(int64) | 필수 | 대상이 속한 글 ID (글이면 targetId와 같다) | `12` |
| `reasons` | map<string, integer(int64)> | 필수 | 사유별 신고 수 (0인 사유는 빠진다) | `{"ABUSE":1,"SPAM":2}` |
| `reportCount` | integer(int64) | 필수 | 신고 수 | `3` |
| `targetId` | integer(int64) | 필수 | 대상 ID | `140` |
| `targetType` | string: POST · COMMENT | 필수 | 대상 종류 | `COMMENT` |

### ConceptAppearanceResponse

내 코드에서 이 개념이 등장한 위치

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `31` |
| `analysisTitle` | string | 필수 | 분석 제목 (없으면 프로젝트 이름, 둘 다 없으면 "제목 없는 분석") | `쇼핑몰 과제` |
| `contextNote` | string · null 가능 | 필수 | 이 코드에서 개념이 쓰인 맥락 | `로그인 성공 시 토큰을 만든다` |
| `endLine` | integer(int32) · null 가능 | 필수 | lineHint 끝 줄. startLine이 null이면 null | `40` |
| `fileId` | integer(int64) · null 가능 | 필수 | 등장한 파일 ID (파일을 특정하지 못했으면 null) | `412` |
| `filePath` | string · null 가능 | 필수 | 등장한 파일 경로 (fileId가 null이면 null) | `src/main/java/com/shop/security/JwtProvider.java` |
| `grade` | string: CODE · AI | 필수 | 위치 근거 등급 (WP-5 AC3). 줄 범위가 파일 안이면 CODE, 그 밖은 AI | `CODE` |
| `lineHint` | string · null 가능 | 필수 | 줄 위치 힌트 | `L24-L40` |
| `startLine` | integer(int32) · null 가능 | 필수 | lineHint 첫 줄 (WP-5 AC3). 줄 범위가 그 파일 안일 때만, 아니면 null | `24` |

### ConceptCheckChoiceResponse

확인 문항 보기

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 필수 | 이 보기 카드 ID. 묻는 카드의 ID와 같으면 정답 | `12` |
| `name` | string | 필수 | 이 보기 카드 이름 (가리지 않음. 화면은 답하기 전에 숨긴다) | `Base64 인코딩` |
| `text` | string | 필수 | 이 보기 카드의 요약. 이 카드와 묻는 카드의 이름을 ○○로 가린다 | `○○는 바이너리 데이터를 64개 문자로 바꾸는 방식이다.` |

### ConceptCheckResponse

카드 확인 문항

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `choices` | [ConceptCheckChoiceResponse](#conceptcheckchoiceresponse)[] | 필수 | 보기 1~4개 (정답 1개 포함). 같은 분류 공개 카드에서 고르고 모자라면 다른 분류로 채운다. 고르기·순서는 (카드, 오늘 날짜 KST)마다 같다 (항목 1~4개) | - |
| `conceptId` | integer(int64) | 필수 | 묻는 카드 ID | `12` |
| `question` | string | 필수 | 질문 | `다음 중 'Base64 인코딩'을 설명한 것은?` |

### ConceptDetailResponse

개념 카드 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `appearances` | [ConceptAppearanceResponse](#conceptappearanceresponse)[] | 필수 | 내 분석(삭제되지 않은 DONE)에서 등장한 위치, 최신순 최대 10개. 비로그인은 빈 배열 | - |
| `avgRating` | number(double) | 필수 | 평균 별점 (0.0~5.0, 소수 1자리. 리뷰가 없으면 0.0) | `4.5` |
| `body` | string · null 가능 | 필수 | 쉬운 설명 본문 (Markdown 원문, 렌더링은 FE) | `## 핵심<br>- 서버는 **서명**과 만료만 검증한다.` |
| `category` | string | 필수 | 카테고리 (java, spring, web, security, mybatis, vue, database, javascript, tooling, typescript, react, cs) | `security` |
| `diagram` | string · null 가능 | 필수 | 그림 (Mermaid 원문, UX-7 AC67). 없으면 null | `flowchart LR<br>  A[요청] --> B[필터] --> C[컨트롤러]` |
| `difficulty` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 난이도 | `SENIOR` |
| `exampleCode` | string · null 가능 | 필수 | 예제 코드 (언어 정보 없음) | `String token = Jwts.builder().subject(email).compact();` |
| `id` | integer(int64) | 필수 | 카드 ID | `57` |
| `interviewNote` | string · null 가능 | 필수 | 면접에서 이렇게 물어요 (Markdown, UX-7 AC73). 없으면 null | `- Q. 세션과 JWT의 차이는?` |
| `learningStatus` | string: WRONG · PLANNED · LEARNED · READ · null 가능 | 필수 | 내 학습 상태 (WP-13a G4, 카드 목록과 같은 규칙). 처음이거나 비로그인이면 null | `PLANNED` |
| `levels` | [ConceptLevelResponse](#conceptlevelresponse)[] | 필수 | 수준별 요약·본문. 언제나 3개이고 BEGINNER·JUNIOR·SENIOR 순. 화면은 viewerLevel의 body가 있으면 그것을, 없으면 공통 body + 그 수준 summary를 보인다 (K-1) (항목 3~3개) | - |
| `myLearning` | (복합 스키마) | 필수 | 내 학습 시각 (학습함이 된 때, 다음 복습 날짜, WP-7 AC8). 비로그인이면 null | - |
| `name` | string | 필수 | 개념 이름 | `JWT 기반 인증` |
| `ncsUnits` | [ConceptNcsUnitResponse](#conceptncsunitresponse)[] | 필수 | 이 카드가 연결된 NCS 능력단위 (코드 순, K-2a). 연결이 없으면 빈 배열. 출처는 한국산업인력공단 NCS, 공공데이터포털 | - |
| `nextConcepts` | [PrerequisiteItem](#prerequisiteitem)[] | 필수 | 다음 개념: 이 카드를 선수로 갖는 공개 카드, 이름순 5장 (UC-8 L4). 비로그인이면 learned는 모두 false | - |
| `practiceNote` | string · null 가능 | 필수 | 실무에서는 (Markdown, UX-7 AC73). 없으면 null | `- 토큰 만료는 짧게, 갱신은 HttpOnly 쿠키로 한다.` |
| `prerequisites` | [PrerequisiteItem](#prerequisiteitem)[] | 필수 | 선수 개념 (공개 카드, 이름순, WP-7 AC12). 비로그인이면 learned는 모두 false | - |
| `referenceUrl` | string · null 가능 | 필수 | 공식 문서 출처 링크 | `https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html` |
| `related` | [ConceptSummaryResponse](#conceptsummaryresponse)[] | 필수 | 관련 카드 최대 4개 (함께 등장한 횟수순, 모자라면 같은 카테고리 인기순) | - |
| `summary` | string | 필수 | 한 줄 요약 | `JWT는 사용자 정보와 만료 시간을 담고 서명한 토큰이다.` |
| `viewerLevel` | string: BEGINNER · JUNIOR · SENIOR · null 가능 | 필수 | 로그인 회원의 수준 (users.level). 비로그인·탈퇴 회원이면 null (깨진 토큰은 401, #376) (K-1) | `JUNIOR` |
| `wishCount` | integer(int32) | 필수 | 찜 수 | `12` |
| `wished` | boolean | 필수 | 내가 찜했는지 (F-12). 비로그인·탈퇴 회원이면 false (깨진 토큰은 401, #376) | `false` |

### ConceptLevelResponse

카드의 수준별 요약·본문

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `body` | string · null 가능 | 필수 | 그 수준의 본문 (Markdown 원문). 없으면 null이고 화면은 공통 body + 그 수준 summary를 보인다 | `## 핵심<br>- 빈은 타입으로 찾고, 같은 타입이 둘이면 @Qualifier로 고른다.` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 수준 | `JUNIOR` |
| `summary` | string · null 가능 | 필수 | 그 수준 독자에게 맞춘 한 줄 요약 (300자 이하). 없으면 null | `생성자 파라미터로 받은 빈을 컨테이너가 주입하고, @RequiredArgsConstructor가 그 생성자를 만들어 줍니다.` |

### ConceptLinkCreateRequest

분석에 카드 직접 연결

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 필수 | 공개 카드 ID | `31` |
| `fileId` | integer(int64) · null 가능 | 선택 | 그 개념이 쓰인 이 분석의 파일 ID (없으면 null) | `7` |

### ConceptLinkHideRequest

개념 연결 숨기기

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `hidden` | boolean | 필수 | true면 숨기고 false면 되살린다 | `true` |

### ConceptNcsUnitResponse

카드에 연결된 NCS 능력단위

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 필수 | NCS 능력단위 코드 | `2001020211_23v6` |
| `level` | integer(int32) | 필수 | NCS 수준 1~8 | `5` |
| `name` | string | 필수 | 능력단위 이름 | `서버프로그램 구현` |
| `subClass` | string | 필수 | 세분류 | `응용SW엔지니어링` |

### ConceptNoteRequest

카드 메모 저장 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `content` | string | 필수 | 메모 (앞뒤 공백을 뺀 뒤 1~2,000자, 나만 봄) (길이 0~2000자) | `Base64는 암호화가 아니다. JWT 가운데 부분도 디코딩하면 다 보인다.` |

### ConceptNoteResponse

카드 메모

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `content` | string · null 가능 | 필수 | 메모 내용. 없으면 null | `Base64는 암호화가 아니다. JWT 가운데 부분도 디코딩하면 다 보인다.` |
| `updatedAt` | string(date-time) · null 가능 | 필수 | 마지막으로 고친 시각 (Asia/Seoul). 없으면 null | `2026-12-07T14:03:00+09:00` |

### ConceptRatingResponse

카드 평점과 리뷰 수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `avgRating` | number(double) | 필수 | 평균 별점 (소수 1자리, 리뷰가 없으면 0.0) | `4.2` |
| `reviewCount` | integer(int64) | 필수 | 리뷰 수 | `12` |

### ConceptRef

관련 개념 카드 (지금 숨김이 아닌 카드만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 선택 | 카드 ID | `7` |
| `name` | string | 선택 | 카드 이름 | `트랜잭션` |

### ConceptRerunResponse

개념 다시 뽑기 접수 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptRerunsLeft` | integer(int32) | 필수 | 남은 다시 뽑기 횟수 | `1` |
| `conceptStatus` | string: READY · EMPTY · FAILED · RUNNING | 필수 | 개념 추출 상태 (접수 직후 RUNNING) | `RUNNING` |

### ConceptReviewRequest

리뷰 작성·수정 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `content` | string | 필수 | 리뷰 내용 (앞뒤 공백 제외 1~200자) (길이 0~200자) | `예제가 명확했어요` |
| `rating` | integer(int32) | 필수 | 별점 (정수 1~5) (범위 1~5) | `4` |

### ConceptReviewResponse

카드 리뷰

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `authorId` | integer(int64) · null 가능 | 필수 | 작성자 ID (탈퇴한 회원이면 null) | `7` |
| `authorNickname` | string | 필수 | 작성자 현재 닉네임 (탈퇴한 회원이면 "탈퇴한 사용자") | `코딩하는감자` |
| `content` | string | 필수 | 리뷰 내용 | `토큰 서명과 만료 검증 순서가 한눈에 들어왔어요` |
| `createdAt` | string(date-time) | 필수 | 작성 시각 | `2026-12-02T21:14:03+09:00` |
| `id` | integer(int64) | 필수 | 리뷰 ID | `301` |
| `rating` | integer(int32) | 필수 | 별점 (1~5) | `5` |

### ConceptReviewSaveResponse

리뷰 저장 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `avgRating` | number(double) | 필수 | 평균 별점 (소수 1자리) | `4.3` |
| `review` | [ConceptReviewResponse](#conceptreviewresponse) | 필수 | 저장된 리뷰 | - |
| `reviewCount` | integer(int64) | 필수 | 리뷰 수 | `13` |

### ConceptSummaryResponse

개념 카드 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `avgRating` | number(double) | 필수 | 평균 별점 (0.0~5.0, 소수 1자리. 리뷰가 없으면 0.0) | `4.5` |
| `category` | string | 필수 | 카테고리 (java, spring, web, security, mybatis, vue, database, javascript, tooling, typescript, react, cs) | `security` |
| `difficulty` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 난이도 | `JUNIOR` |
| `hasNote` | boolean · null 가능 | 필수 | 내 메모가 있는지 (WP-13a I8). 비회원이거나 카드 목록 밖 API면 null | `false` |
| `id` | integer(int64) | 필수 | 카드 ID | `12` |
| `learningStatus` | string: WRONG · PLANNED · LEARNED · READ · null 가능 | 필수 | 내 학습 상태 (WP-13a G4. WRONG 오답 있음 → PLANNED 복습 예정 → LEARNED 학습함 → READ 읽음 순으로 먼저 맞는 것). 처음이거나 비회원이면 null. 카드 목록 밖 API는 null | `PLANNED` |
| `name` | string | 필수 | 개념 이름 | `JWT 인증` |
| `summary` | string | 필수 | 한 줄 요약 | `서버가 서명한 토큰으로 요청한 사람을 확인하는 방식이다.` |
| `summaryBeginner` | string · null 가능 | 필수 | 입문 수준 한 줄 요약 (UX-7 AC16, 입문 회원 화면이 summary 대신 보인다). 없으면 null | `로그인한 사람에게 서버가 도장 찍어 준 출입증이에요.` |
| `wishCount` | integer(int32) | 필수 | 찜 수 | `12` |
| `wished` | boolean · null 가능 | 필수 | 내가 찜했는지 (WP-13a I8). 비회원이거나 카드 목록 밖 API면 null | `true` |

### ConceptTrackCardResponse

트랙 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `category` | string | 필수 | 카테고리 | `cs` |
| `difficulty` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 난이도 | `BEGINNER` |
| `id` | integer(int64) | 필수 | 카드 ID | `57` |
| `name` | string | 필수 | 카드 이름 | `DNS 이름 해석` |
| `read` | boolean | 필수 | 내가 한 번이라도 읽었는가 (비로그인은 false) | `false` |
| `summaryBeginner` | string | 필수 | 입문 수준 요약 (없으면 기본 요약) | `도메인 이름을 IP 주소로 바꾸는 과정이에요.` |

### ConceptTrackDetailResponse

개념 카드 트랙 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `cardCount` | integer(int64) | 필수 | 트랙의 공개 카드 수 | `10` |
| `cards` | [ConceptTrackCardResponse](#concepttrackcardresponse)[] | 필수 | 공개 카드 (읽는 순서) | - |
| `description` | string | 필수 | 트랙 설명 | `주소창에 주소를 넣으면 무슨 일이 일어나는지부터 차근차근 읽어요.` |
| `key` | string | 필수 | 트랙 key | `web-basics` |
| `name` | string | 필수 | 트랙 이름 | `웹 기본 (처음 시작)` |
| `nextConceptId` | integer(int64) · null 가능 | 필수 | 아직 읽지 않은 첫 카드 ID. 모두 읽었거나 카드가 없으면 null | `58` |
| `readCount` | integer(int64) | 필수 | 그중 내가 한 번이라도 읽은 카드 수 (비로그인은 0) | `3` |

### ConceptTrackSummaryResponse

개념 카드 트랙 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `cardCount` | integer(int64) | 필수 | 트랙의 공개 카드 수 | `10` |
| `description` | string | 필수 | 트랙 설명 | `주소창에 주소를 넣으면 무슨 일이 일어나는지부터 차근차근 읽어요.` |
| `key` | string | 필수 | 트랙 key (URL에 쓴다) | `web-basics` |
| `name` | string | 필수 | 트랙 이름 | `웹 기본 (처음 시작)` |
| `readCount` | integer(int64) | 필수 | 그중 내가 한 번이라도 읽은 카드 수 (비로그인은 0) | `3` |

### ConceptWishResponse

찜 여부와 찜 수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `reviewPlanDate` | string(date) · null 가능 | 필수 | 이번 찜으로 복습 계획이 새로 생겼으면 그 날짜(내일, Asia/Seoul). 이미 찜했거나 그 카드의 TODO·내일 계획이 있었거나 해제면 null | `2026-12-04` |
| `wishCount` | integer(int32) | 필수 | 요청 처리 후 카드의 찜 수 | `13` |
| `wished` | boolean | 필수 | 요청 후 내가 찜했는지 | `true` |

### ContinueQuizResponse

아직 풀지 않은 내 분석 퀴즈

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisCreatedAt` | string(date-time) | 필수 | 분석 요청 시각 | `2026-11-29T20:41:10+09:00` |
| `analysisId` | integer(int64) | 필수 | 분석 ID | `41` |
| `analysisTitle` | string | 필수 | 분석 제목 → 프로젝트 이름 → "제목 없는 분석" | `vibenote-backend 인증 흐름` |
| `questionCount` | integer(int32) | 필수 | 문항 수 | `6` |
| `quizId` | integer(int64) | 필수 | 퀴즈 ID | `19` |

### CorrectCountResponse

맞힌 수 / 문항 수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `correct` | integer(int32) | 필수 | 맞힌 문항 수 | `1` |
| `total` | integer(int32) | 필수 | 문항 수 | `2` |

### CoverLetterAcceptedResponse

자소서 검증 접수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 선택 | 검증 ID | `31` |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 (접수 직후 PENDING) | `PENDING` |

### CoverLetterQuestionsAcceptedResponse

자소서 면접 질문 만들기 접수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 검증 ID | `31` |
| `questionStatus` | string: PENDING · DONE · FAILED | 필수 | 질문 만들기 상태 (접수 직후 PENDING) | `PENDING` |

### CoverLetterRequest

자소서 검증 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `consent` | boolean | 선택 | 외부 LLM 전송 동의. true여야 보낼 수 있다 | `true` |
| `mode` | string: CHECK · MATERIAL | 선택 | CHECK(자소서를 넣음) 또는 MATERIAL(자소서 없이 쓸 거리 찾기) | `CHECK` |
| `saveOriginal` | boolean · null 가능 | 선택 | 원문 저장 (기본 false. 끄면 확인이 끝난 뒤 원문을 지운다) | `false` |
| `text` | string · null 가능 | 선택 | 자소서 (CHECK만, 공백을 지운 뒤 50~3000자, 문장 40개 이하). MATERIAL이면 보내지 않는다 | `저는 게시판 프로젝트에서 댓글 기능을 맡았습니다. MyBatis 동적 SQL로 검색 조건을 조합했습니다.` |

### CoverLetterResponse

자소서 검증 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 선택 | 분석 ID | `12` |
| `blanks` | [Blank](#blank)[] | 선택 | 소재별 빈칸 질문 (L7) | - |
| `completedAt` | string(date-time) · null 가능 | 선택 | 끝난 시각 | `2026-12-08T10:12:40+09:00` |
| `errorMessage` | string · null 가능 | 선택 | FAILED일 때 화면에 보일 문구 | `null` |
| `id` | integer(int64) | 선택 | 검증 ID | `31` |
| `jobMatch` | (복합 스키마) | 선택 | 희망 직무와 맞춰 보기 (L6). 희망 직무가 없거나 MATERIAL이면 null | - |
| `materials` | [MaterialView](#materialview)[] | 선택 | 쓸 거리 (L7 MATERIAL만) | - |
| `missingStrengths` | [StrengthView](#strengthview)[] | 선택 | 자소서에 없는 강점 0~3개 (L4) | - |
| `mode` | string: CHECK · MATERIAL | 선택 | 종류 | `CHECK` |
| `originalSaved` | boolean | 선택 | 원문을 저장했는지 | `false` |
| `originalText` | string · null 가능 | 선택 | 저장한 원문 (저장 안 했거나 지웠으면 null) | - |
| `ownedPaths` | string[] | 선택 | 판정에 쓴 담당 폴더 (개인 프로젝트·담당이 유효하지 않으면 빈 배열) | - |
| `questionStatus` | string: PENDING · DONE · FAILED · null 가능 | 선택 | 이 자소서로 면접 질문 만들기 상태 (FR-1f AC67). 만든 적 없으면 null, FAILED면 다시 요청할 수 있다. DONE이면 그 분석의 면접 목록에 coverLetterId가 이 검증인 질문이 있다 | `DONE` |
| `questions` | [Question](#question)[] | 선택 | 예상 면접 질문 3~5개 (L2) | - |
| `requestedAt` | string(date-time) | 선택 | 요청 시각 | `2026-12-08T10:12:00+09:00` |
| `sentences` | [SentenceView](#sentenceview)[] | 선택 | 문장별 판정 (CHECK DONE만, 그 밖에는 빈 배열) | - |
| `star` | [StarView](#starview)[] | 선택 | STAR 뼈대 (L7). action·result는 늘 null | - |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 | `DONE` |

### CoverLetterReviewResponse

면접 전 복습에 추가한 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `added` | integer(int32) | 선택 | 새로 복습에 넣은 카드 수 | `2` |
| `skipped` | integer(int32) | 선택 | 이미 복습 중이라 건너뛴 카드 수 | `1` |

### CoverLetterSummaryResponse

자소서 확인 기록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 선택 | 검증 ID | `31` |
| `labelCounts` | map<string, integer(int32)> | 선택 | 라벨별 문장 수 (CONFIRMED·PARTIAL·NOT_FOUND·NOT_CODE 키가 늘 있다) | `{"CONFIRMED":1,"NOT_CODE":1,"NOT_FOUND":0,"PARTIAL":1}` |
| `mode` | string: CHECK · MATERIAL | 선택 | 종류 | `CHECK` |
| `originalSaved` | boolean | 선택 | 원문을 저장했는지 | `false` |
| `requestedAt` | string(date-time) | 선택 | 요청 시각 (Asia/Seoul) | `2026-12-08T10:12:00+09:00` |
| `sentenceCount` | integer(int32) | 선택 | 나눈 문장 수 (MATERIAL은 0) | `3` |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 | `DONE` |

### CreateAnalysisResponse

분석 요청 접수 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `projectId` | integer(int64) | 필수 | 분석이 붙은 프로젝트 ID (P-1a) | `12` |
| `status` | string: QUEUED · FETCHING · FILTERING · SELECTING · EXPLAINING · EXTRACTING · QUIZ · DONE · FAILED | 필수 | 현재 상태 (접수 직후 QUEUED, WP-4 AC6) | `QUEUED` |

### CreateFlowsRequest

실행 흐름 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endpoints` | [FlowEndpoint](#flowendpoint)[] | 필수 | 흐름을 만들 API (개요 apis에서 1~3개, 중복 불가) (항목 1~3개) | - |

### CreatePeerQuestionRequest

피어 질문 보내기 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `path` | string · null 가능 | 선택 | 관련 폴더 (선택, 300자 이하) (길이 0~300자) | `backend/team` |
| `projectId` | integer(int64) · null 가능 | 선택 | 관련 팀 프로젝트 ID (선택) | `12` |
| `question` | string | 필수 | 질문 (1~500자) (길이 0~500자) | `TeamService.leave에서 왜 FOR UPDATE를 썼나요?` |
| `toUserId` | integer(int64) | 필수 | 받을 팀원 ID | `5` |

### CreateShareLinkRequest

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `expiresInDays` | integer(int32): 1 · 7 · 30 | 필수 | 링크가 열려 있는 기간(일). 1·7·30 중 하나 | `7` |

### CreateTeamChallengeRequest

팀 목표 만들기 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 팀에 공유된 분석 ID (범위 1~) | `42` |
| `endDate` | string(date) | 필수 | 종료일 (YYYY-MM-DD, 시작일과 같거나 그 뒤, 기간은 양끝 포함 최대 30일) | `2026-12-01` |
| `startDate` | string(date) | 필수 | 시작일 (YYYY-MM-DD, 오늘부터 오늘 + 365일까지) | `2026-11-25` |
| `targetRate` | integer(int32) | 필수 | 목표 정답률 (%) (범위 1~100) | `80` |

### CreateTeamProjectRequest

팀 프로젝트 등록 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `sourceUrl` | string | 필수 | 공개 GitHub·GitLab(gitlab.com) 저장소 주소 (500자 이하, 브랜치·파일 경로 없이) | `https://github.com/demo/study-mate` |

### DeletedFile

지워진 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `moduleKey` | string | 필수 | 기준 분석에서 속했던 모듈 키 | `backend/src/main/java/com/example/todo/web` |
| `path` | string | 필수 | - | `backend/src/main/java/com/example/todo/web/LegacyController.java` |

### DeployConfig

실행·배포 구성 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `facts` | [DeployFact](#deployfact)[] | 필수 | 파일에 적힌 사실 (줄 순서). 해석하지 못했으면 빈 목록 | - |
| `fileId` | integer(int64) | 필수 | 파일 ID | `101` |
| `kind` | string: DOCKERFILE · COMPOSE · WORKFLOW | 필수 | DOCKERFILE, COMPOSE(Docker Compose), WORKFLOW(GitHub Actions) | `DOCKERFILE` |
| `path` | string | 필수 | 파일 경로 | `Dockerfile` |

### DeployFact

실행·배포 구성의 사실 하나

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `label` | string | 필수 | 무엇인지 | `실행 이미지` |
| `line` | integer(int32) | 필수 | 적힌 줄 (1부터) | `6` |
| `value` | string | 필수 | 파일에 적힌 값 | `eclipse-temurin:21-jre` |

### EntityTable

JPA 엔티티 단계의 테이블

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `name` | string · null 가능 | 선택 | @Table에 적힌 이름. 코드에서 확인하지 못하면 null | `posts` |

### ErrorResponse

실패 응답 (docs/conventions.md 2절)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 선택 | 에러 코드 | `COMMON_400` |
| `details` | map<string, string> | 선택 | 검증 실패 시 필드별 사유. 없으면 null | `{"email":"이메일 형식이 아닙니다."}` |
| `message` | string | 선택 | 사용자에게 보여 줄 한국어 메시지 | `요청 값이 올바르지 않습니다.` |

### Evidence

코드 근거 자리

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endLine` | integer(int32) · null 가능 | 선택 | 끝 줄. startLine이 null이면 null | `30` |
| `fileId` | integer(int64) | 필수 | 파일 ID | `41` |
| `path` | string | 필수 | 파일 경로 | `src/main/java/com/example/TodoService.java` |
| `startLine` | integer(int32) · null 가능 | 선택 | 첫 줄. 줄 범위가 파일 안일 때만 | `12` |

### EvidenceResponse

근거 인용

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `path` | string | 필수 | 파일 경로 | `src/main/java/io/spring/api/ArticlesApi.java` |
| `quote` | string | 필수 | 원문 인용 | `return ResponseEntity.ok(` |

### ExcludedFilesResponse

인덱스 상한(개수·합계·단일 파일 크기)으로 뺀 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `groups` | [Group](#group)[] | 필수 | 폴더별 묶음 (경로 수 많은 순) | - |
| `shown` | integer(int32) | 필수 | 목록에 담은 경로 수 (최대 200. AU-1 전 분석은 0) | `200` |
| `total` | integer(int32) | 필수 | 뺀 파일 수 (분석 결과의 "N개 파일은 제외했어요"와 같다) | `487` |

### ExplainableFlowsResponse

설명할 수 있는 흐름

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `explained` | integer(int32) | 필수 | 내 말로 설명해 통과한 흐름 단원 수 (자동·선택 단원 모두, 같은 단원 한 번) | `2` |
| `goal` | integer(int32) | 필수 | 목표: 5개 전에는 5, 5개를 채우면 10, 그 뒤로는 다음 10의 배수 | `5` |

### ExplanationNoteRequest

설명 문단 고치기·메모. text·memo가 null이면 그것을 지우고 둘 다 null이면 행을 지운다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `field` | string | 필수 | 문단 이름: summary, whyThisWay, commonMisconception(FILE), steps.{i}(FLOW, 0부터) | `summary` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 수준 | `SENIOR` |
| `memo` | string · null 가능 | 선택 | 주인만 보는 메모 (1~500자). null이면 메모를 지운다 | - |
| `targetId` | integer(int64) | 필수 | OVERVIEW면 분석 ID, FILE이면 파일 ID, FLOW면 흐름 ID | `12` |
| `targetType` | string: OVERVIEW · FILE · FLOW | 필수 | 문단 단위 종류 | `FILE` |
| `text` | string · null 가능 | 선택 | 고친 글 (1~2,000자). null이면 고친 글을 지운다 | `고친 글` |

### ExplanationParagraph

설명 문단

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `aiText` | string · null 가능 | 선택 | 고쳤을 때만 AI 원문 ("원본 보기"). 고치지 않았으면 null | - |
| `edited` | boolean | 필수 | 주인이 고친 글이면 true ("작성자 수정", AC21) | `false` |
| `memo` | string · null 가능 | 선택 | 주인만 보는 메모. 주인이 아니거나 없으면 null (AC22) | - |
| `myReport` | string: CODE_MISMATCH · HARD_TO_UNDERSTAND · LEVEL_MISMATCH · null 가능 | 선택 | 내가 이 문단에 남긴 신고 이유. 비회원이거나 신고하지 않았으면 null (AC18) | - |
| `text` | string | 필수 | 보여 줄 글. 주인이 고쳤으면 고친 글 | `읽기·쓰기 서비스를 나눠 조회를 화면에 맞췄습니다.` |

### ExplanationReportRequest

설명 문단 신고

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `field` | string | 필수 | 문단 이름: summary, whyThisWay, commonMisconception(FILE), steps.{i}(FLOW, 0부터) | `steps.1` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 수준 | `SENIOR` |
| `reason` | string: CODE_MISMATCH · HARD_TO_UNDERSTAND · LEVEL_MISMATCH | 필수 | 이유: 코드와 달라요 · 이해가 안 돼요 · 수준이 안 맞아요 | `LEVEL_MISMATCH` |
| `targetId` | integer(int64) | 필수 | OVERVIEW면 분석 ID, FILE이면 파일 ID, FLOW면 흐름 ID | `3` |
| `targetType` | string: OVERVIEW · FILE · FLOW | 필수 | 문단 단위 종류 | `FLOW` |

### ExplanationReportResponse

저장한 신고

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `reason` | string: CODE_MISMATCH · HARD_TO_UNDERSTAND · LEVEL_MISMATCH | 필수 | 신고 이유 | `LEVEL_MISMATCH` |

### ExplanationReportStatsResponse

설명 신고·수준 지표

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `days` | integer(int32) | 필수 | 기간 (일) | `30` |
| `levels` | [LevelStats](#levelstats)[] | 필수 | 수준별 지표 (BEGINNER → JUNIOR → SENIOR) | - |
| `switches` | [SwitchStats](#switchstats)[] | 필수 | 수준 전환 방향별 DONE 작업 수 (많은 순) | - |

### ExplanationsResponse

한 수준의 개요·파일·흐름 설명

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `files` | [FileExplanationItem](#fileexplanationitem)[] | 필수 | 만든 파일 설명 (id 순). 남·비회원·링크 열람자에게는 선별 파일만 | - |
| `flows` | [FlowExplanationItem](#flowexplanationitem)[] | 필수 | 만든 흐름 설명 (id 순) | - |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 수준 | `SENIOR` |
| `overview` | (복합 스키마) | 선택 | 개요. 이 수준에서 아직 만들지 않았으면 null | - |
| `status` | string: ORIGINAL · NONE · PENDING · RUNNING · DONE · FAILED · CANCELED | 필수 | ORIGINAL(원래 수준), NONE(작업 없음), 그 밖은 수준 전환 작업 상태 | `RUNNING` |

### ExtensionCount

확장자별 지원 밖 파일 수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `count` | integer(int32) | 필수 | 개수 | `12` |
| `ext` | string | 필수 | 점 없는 소문자 확장자 | `py` |

### FeedActorResponse

활동한 회원

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 회원 ID | `7` |
| `nickname` | string | 필수 | 닉네임 | `java러버` |

### FeedItemResponse

피드 항목 (활동 하나)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `actor` | [FeedActorResponse](#feedactorresponse) | 필수 | - | - |
| `createdAt` | string(date-time) | 필수 | 활동 시각 | `2026-11-20T13:40:00+09:00` |
| `id` | integer(int64) | 필수 | 활동 ID | `91` |
| `target` | [FeedTargetResponse](#feedtargetresponse) | 필수 | - | - |
| `type` | string: ANALYSIS · REVIEW · WISH · POST · CHALLENGE_JOIN · CHALLENGE_COMPLETE | 필수 | 활동 종류 | `REVIEW` |

### FeedTargetResponse

활동 대상. id는 링크할 대상의 id (REVIEW·WISH는 카드, ANALYSIS는 분석, POST는 글, CHALLENGE_*는 챌린지)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 링크할 대상 ID. REVIEW는 리뷰 id가 아니라 카드 id | `12` |
| `rating` | integer(int32) · null 가능 | 필수 | REVIEW의 별점(1~5). 나머지 종류는 null | `5` |
| `title` | string | 필수 | 대상 이름. ANALYSIS는 분석 제목, 없으면 프로젝트명, 둘 다 없으면 "제목 없는 분석" | `JWT 기반 인증` |

### File

지도의 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `change` | string: ADDED · MODIFIED · null 가능 | 선택 | 기준 분석과 비교: ADDED(새 파일)·MODIFIED(내용 바뀜)·null(같거나 기준 없음) | - |
| `fileId` | integer(int64) | 필수 | - | `101` |
| `grounded` | boolean | 필수 | - | - |
| `kind` | string: CODE · TEST · MIGRATION · CONFIG | 필수 | - | - |
| `layer` | string | 필수 | - | `controller` |
| `name` | string | 필수 | - | `TodoController.java` |
| `path` | string | 필수 | - | - |
| `role` | string · null 가능 | 선택 | 역할 한 줄 | - |
| `selected` | boolean | 필수 | 선별 30개에 든 파일 | - |
| `summarySource` | string: EXPLANATION · DIGEST · null 가능 | 선택 | 역할이 어디서 왔나: EXPLANATION(선별 파일 설명)·DIGEST(간단 해설)·null(아직 없음) | - |
| `tags` | string[] | 필수 | - | - |

### FileAuthorResponse

만든 사람

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `commits` | integer(int32) | 필수 | 이 파일의 커밋 수 (직접 지정이면 GitHub에서 가져온 값이 없을 때 0) | `7` |
| `githubLogin` | string · null 가능 | 선택 | GitHub 아이디 | `minjun-dev` |
| `nickname` | string · null 가능 | 선택 | 팀원 닉네임 | `민준` |
| `userId` | integer(int64) · null 가능 | 선택 | 짝지은 팀원 (짝이 없으면 null) | `12` |

### FileAuthorsResponse

핵심 파일의 만든 사람

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `authors` | [FileAuthorResponse](#fileauthorresponse)[] | 필수 | 커밋 많은 순 | - |
| `confirmed` | boolean | 필수 | 팀이 확인·저장했는지 (false면 GitHub 초안이거나 아직 없음) | `false` |
| `module` | string | 필수 | 파일이 든 모듈 | `backend/src/main/java/com/demo/auth` |
| `path` | string | 필수 | - | `backend/src/main/java/com/demo/auth/AuthController.java` |

### FileDiffResponse

파일 줄 단위 차이

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `hunks` | [Hunk](#hunk)[] | 필수 | 바뀐 덩어리 (앞뒤 3줄 문맥) | - |
| `path` | string | 필수 | 경로 | `src/main/java/com/shop/order/OrderService.java` |
| `truncated` | boolean | 필수 | 한쪽이 2,000줄을 넘어 앞 2,000줄만 비교했는지 | `false` |

### FileDigestResponse

파일 간단 해설 (AI가 모든 파일에 쓴 짧은 요약)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `evidence` | [Evidence](#evidence)[] | 필수 | 근거 줄 범위 (실존하는 것만) | - |
| `fileId` | integer(int64) | 필수 | - | `203` |
| `grounded` | boolean | 필수 | false면 요약 속 이름 일부를 코드에서 찾지 못함 → 화면 "추정" | - |
| `kind` | string: CODE · TEST · MIGRATION · CONFIG | 필수 | - | `TEST` |
| `previous` | (복합 스키마) | 선택 | 기준 분석에서 내용이 달랐던 같은 경로 파일의 요약 (주인만, 없으면 null, AC32) | - |
| `role` | string · null 가능 | 선택 | 역할 한 줄 | `할 일 서비스의 생성·완료 규칙을 확인하는 테스트` |
| `schemaChange` | string[] · null 가능 | 선택 | 마이그레이션이 만들거나 바꾼 테이블·열 (MIGRATION만) | - |
| `summary` | string | 필수 | 요약 2~3문장 | - |
| `symbols` | string[] | 필수 | 요약에 쓴 이름 (코드에 있는 것만) | - |
| `tags` | string[] | 필수 | 정해진 목록의 태그 0~3개 | - |
| `targets` | string[] | 필수 | 테스트 대상 경로 (TEST만, 인덱스에 있는 것만) | - |
| `testedBy` | [TestedBy](#testedby)[] | 필수 | 이 파일을 대상으로 확인하는 테스트 (주인이 아니면 선별 파일만, AC26) | - |
| `verifies` | string · null 가능 | 선택 | 테스트가 검증하는 것 (TEST만) | - |

### FileExplanationItem

수준별 파일 설명

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `commonMisconception` | (복합 스키마) | 선택 | 흔한 오해 문단 | - |
| `fileId` | integer(int64) | 필수 | 파일 ID | `12` |
| `layer` | string · null 가능 | 선택 | 파일 layer | `service` |
| `path` | string | 필수 | 파일 경로 | `src/main/java/com/example/todo/TodoService.java` |
| `role` | string · null 가능 | 선택 | 파일 역할 한 줄 | `할 일 저장 규칙을 맡는 서비스` |
| `summary` | [ExplanationParagraph](#explanationparagraph) | 필수 | 설명 문단 | - |
| `whyThisWay` | (복합 스키마) | 선택 | 왜 이렇게 짰나 문단 | - |

### FileSelfExplanationAcceptedResponse

파일 단위 첨삭 접수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 선택 | 설명 ID | `9` |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 (접수 직후 PENDING) | `PENDING` |

### FileSelfExplanationItem

첨삭 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `comment` | string | 선택 | 판정 이유 한 문장 | - |
| `endLine` | integer(int32) · null 가능 | 선택 | 근거 끝 줄 | - |
| `quote` | string · null 가능 | 선택 | 내 글에서 가리키는 구절 (내 글에 그대로 있을 때만, MISSING이면 null) | - |
| `startLine` | integer(int32) · null 가능 | 선택 | 근거 시작 줄 (파일 안 범위일 때만) | - |
| `verdict` | string: CORRECT · PARTIAL · MISSING · WRONG | 선택 | CORRECT 맞음·PARTIAL 부분·MISSING 빠짐·WRONG 틀린 말 | - |

### FileSelfExplanationListResponse

그 파일의 내 설명 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [FileSelfExplanationResponse](#fileselfexplanationresponse)[] | 선택 | 최근 요청 순, 최대 5개 | - |

### FileSelfExplanationRequest

파일 단위 내 말로 설명 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `citedLines` | [LineRange](#linerange)[] · null 가능 | 선택 | 근거로 넣은 코드 줄 범위 (0~5개, 파일 줄 수 안) | - |
| `text` | string | 선택 | 파일이 하는 일을 내 말로 쓴 설명 (앞뒤 공백을 뺀 30~1000자) | `TodoController는 /api/todos 요청을 받아 서비스에 넘기고 결과를 JSON으로 돌려준다.` |

### FileSelfExplanationResponse

파일 단위 내 말로 설명 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `citedLines` | [LineRange](#linerange)[] | 선택 | 근거로 넣은 줄 | - |
| `errorCode` | string · null 가능 | 선택 | 실패 코드 (FAILED일 때만) | `LLM_502` |
| `fileId` | integer(int64) | 선택 | 파일 ID | `31` |
| `id` | integer(int64) | 선택 | 설명 ID | `9` |
| `requestedAt` | string(date-time) | 선택 | 요청 시각 | `2026-12-17T10:01:00+09:00` |
| `result` | (복합 스키마) | 선택 | 첨삭 결과 (DONE일 때만) | - |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 | `DONE` |
| `text` | string | 선택 | 내 글 | - |

### FileSelfExplanationResult

파일 단위 첨삭 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `feedback` | string | 선택 | 다음에 보충할 점 (200자 이하) | `메서드가 무엇을 돌려주는지까지 써 보세요.` |
| `items` | [FileSelfExplanationItem](#fileselfexplanationitem)[] | 선택 | 첨삭 항목 (1~8개) | - |

### FileSymbol

파일 안 함수·메서드 선언

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endLine` | integer(int32) | 필수 | 본문 끝 줄 (본문이 없으면 startLine) | `52` |
| `kind` | string: METHOD · CONSTRUCTOR · FUNCTION | 필수 | 종류 | `METHOD` |
| `name` | string | 필수 | 이름 | `create` |
| `startLine` | integer(int32) | 필수 | 선언 이름 줄 (1부터) | `40` |

### FileSymbolsResponse

파일의 함수·메서드 선언 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `symbols` | [FileSymbol](#filesymbol)[] | 필수 | 줄 순서, 최대 200개. 지원하지 않는 파일(XML·SQL 등)은 빈 배열 | - |

### FlowEndpoint

API 하나 (개요 apis의 method·path 그대로)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `method` | string | 필수 | HTTP 메서드 (개요 apis 값, ANY 포함) (길이 1~자) | `POST` |
| `path` | string | 필수 | 경로 (길이 1~자) | `/api/todos` |
| `scenario` | string: NORMAL · FAILURE · null 가능 | 선택 | 시나리오 (WP-5 AC23). NORMAL 정상 경로(기본), FAILURE 검증 실패·예외 경로. 같은 API의 둘은 따로 만들 수 있다 | `NORMAL` |

### FlowExplanationItem

수준별 실행 흐름 설명

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endpoint` | string | 필수 | API | `POST /api/todos` |
| `flowId` | integer(int64) | 필수 | 흐름 ID | `3` |
| `steps` | [FlowStepExplanation](#flowstepexplanation)[] | 필수 | 단계. 개수·순서·layer·path·symbol은 원래 흐름과 같다 (AC4) | - |
| `summary` | [ExplanationParagraph](#explanationparagraph) | 필수 | 흐름 요약 문단 | - |

### FlowResponse

실행 흐름

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `createdAt` | string(date-time) | 필수 | 요청 시각 | `2026-12-09T10:00:00+09:00` |
| `errorCode` | string: ANALYSIS_500 · LLM_502 · LLM_503 · null 가능 | 선택 | 실패 사유 코드. FAILED가 아니면 null | `LLM_503` |
| `errorMessage` | string · null 가능 | 선택 | 사용자에게 보여 줄 실패 사유. FAILED가 아니면 null | `AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.` |
| `id` | integer(int64) | 필수 | 흐름 ID | `7` |
| `method` | string | 필수 | HTTP 메서드 | `POST` |
| `path` | string | 필수 | 경로 | `/api/todos` |
| `scenario` | string: NORMAL · FAILURE | 필수 | 시나리오 (WP-5 AC23): NORMAL 정상 경로, FAILURE 검증 실패·예외 경로. FAILURE는 코드에서 그런 경로를 찾지 못하면 DONE이어도 steps가 빈 배열 | `NORMAL` |
| `status` | string: PENDING · DONE · FAILED | 필수 | 생성 상태 | `DONE` |
| `steps` | [FlowStep](#flowstep)[] · null 가능 | 선택 | 단계 (최대 12개). DONE이 아니면 null | - |
| `summary` | string · null 가능 | 선택 | 전체 흐름 요약 (500자 이내). DONE이 아니면 null | `새 할 일을 등록하면 컨트롤러가 입력을 검사하고, 서비스가 저장을 맡깁니다.` |
| `webLayer` | (복합 스키마) | 선택 | 웹 바깥 층 (W-1). 내 코드 단계 앞뒤의 브라우저·HTTP·프레임워크 단계 중 코드 근거가 있는 것만. DONE이 아니거나 계산하지 못하면 null | - |

### FlowSelfExplanationAcceptedResponse

흐름 내 말로 설명 접수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 선택 | 설명 ID | `931` |
| `status` | string | 선택 | 처리 상태 | `PENDING` |

### FlowSelfExplanationItem

흐름 첨삭 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `comment` | string | 선택 | 판정 이유 한 문장 | - |
| `endLine` | integer(int32) · null 가능 | 선택 | 근거 끝 줄 | - |
| `quote` | string · null 가능 | 선택 | 내 글에서 가리키는 구절 (내 글에 그대로 있을 때만, MISSING이면 null) | - |
| `startLine` | integer(int32) · null 가능 | 선택 | 근거 시작 줄 (그 단계 코드 범위 안일 때만) | - |
| `stepOrder` | integer(int32) · null 가능 | 선택 | 가리키는 단계 순서 (흐름에 있는 단계만) | `2` |
| `verdict` | string: CORRECT · PARTIAL · MISSING · WRONG | 선택 | CORRECT 맞음·PARTIAL 부분·MISSING 빠짐·WRONG 틀린 말 | - |

### FlowSelfExplanationListResponse

흐름 내 말로 설명 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [FlowSelfExplanationResponse](#flowselfexplanationresponse)[] | 선택 | 최근 순 | - |

### FlowSelfExplanationRequest

흐름 내 말로 설명 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `text` | string | 필수 | 내 설명 (30~1,000자) | `할 일 추가 요청은 화면의 addTodo가 보내고, 컨트롤러가 @Valid로 검사한 다음 서비스가 저장을 맡겨요.` |

### FlowSelfExplanationResponse

흐름 내 말로 설명 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `errorCode` | string · null 가능 | 선택 | 실패 코드 (FAILED일 때만) | `LLM_502` |
| `flowUnitId` | integer(int64) | 선택 | 흐름 ID | `42` |
| `id` | integer(int64) | 선택 | 설명 ID | `931` |
| `passed` | boolean · null 가능 | 선택 | 통과 = WRONG 0·MISSING 1 이하·CORRECT 2 이상 (DONE일 때만) | - |
| `requestedAt` | string(date-time) | 선택 | 요청 시각 | `2026-12-21T14:02:11+09:00` |
| `result` | (복합 스키마) | 선택 | 첨삭 결과 (DONE일 때만) | - |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 | `DONE` |
| `text` | string | 선택 | 내 글 | - |

### FlowSelfExplanationResult

흐름 단위 첨삭 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `feedback` | string | 선택 | 다음에 보충할 점 (200자 이하) | `응답으로 무엇을 돌려주는지까지 말해 보세요.` |
| `items` | [FlowSelfExplanationItem](#flowselfexplanationitem)[] | 선택 | 첨삭 항목 (1~8개) | - |

### FlowStep

실행 흐름 단계

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `description` | string | 필수 | 단계 설명 (600자 이내) | `@PostMapping이 붙은 create 메서드가 JSON 본문을 @RequestBody로 받습니다.` |
| `endLine` | integer(int32) · null 가능 | 선택 | symbol 선언 블록의 끝 줄 (최대 80줄 범위). startLine이 null이면 null | `52` |
| `fileId` | integer(int64) · null 가능 | 선택 | 파일 ID. 분석에 없는 경로면 null. 조회 때 주인에게는 선별 밖 파일에도 붙고, 남에게는 선별 밖 파일이면 null (#468) | `101` |
| `grade` | string: CODE · AI · null 가능 | 선택 | 근거 등급 (WP-5 AC2). 코드에서 symbol을 찾았고 1단계이거나 앞 단계 파일과 구조 간선으로 이어지면 CODE, 그 밖은 AI. 저장된 값에는 없고 조회 때 붙는다 | `CODE` |
| `layer` | string: controller · service · mapper · vue · js · config · domain · other · null 가능 | 선택 | 파일 layer. 분석에 없는 경로면 null | `controller` |
| `no` | integer(int32) | 필수 | 단계 번호 (1부터) | `1` |
| `path` | string · null 가능 | 선택 | 파일 경로. 저장된 값에는 늘 있고, 조회 때 남(주인이 아닌 사람·비회원)에게는 선별 밖 파일 단계면 null (#468) | `src/main/java/com/example/todo/TodoController.java` |
| `startLine` | integer(int32) · null 가능 | 선택 | symbol 선언 블록의 첫 줄 (1부터). symbol·fileId가 없거나 코드에서 찾지 못하면 null (WP-5) | `40` |
| `symbol` | string · null 가능 | 선택 | 클래스.메서드 (100자 이내) | `TodoController.create` |
| `title` | string | 필수 | 단계 이름 (60자 이내) | `요청 받기` |

### FlowStepExplanation

수준별 흐름 단계

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `description` | [ExplanationParagraph](#explanationparagraph) | 필수 | 단계 설명 문단 | - |
| `fileId` | integer(int64) · null 가능 | 선택 | 파일 ID. 분석에 없는 경로면 null. 주인에게는 선별 밖 파일에도 붙고, 남에게는 선별 밖 파일이면 null (#468) | `101` |
| `layer` | string · null 가능 | 선택 | 파일 layer | `controller` |
| `no` | integer(int32) | 필수 | 단계 번호 (1부터) | `1` |
| `path` | string · null 가능 | 선택 | 파일 경로. 남(주인이 아닌 사람·비회원)에게는 선별 밖 파일 단계면 null (#468) | `src/main/java/com/example/todo/TodoController.java` |
| `symbol` | string · null 가능 | 선택 | 클래스.메서드 | `TodoController.create` |
| `title` | string | 필수 | 단계 이름 | `요청 받기` |

### FlowUnit

추천 흐름 단원

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 흐름 단원 ID | `41` |
| `title` | string | 필수 | 흐름 이름 | `로그인` |

### FlowUnitCheckQuestion

확인 문항 (정답 없이)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `choices` | string[] | 선택 | 보기 4개 | - |
| `code` | string · null 가능 | 선택 | PREDICT_NEXT의 코드 (최대 15줄) | - |
| `id` | integer(int64) | 선택 | 문항 ID | `901` |
| `lastResult` | string: CORRECT · WRONG · null 가능 | 선택 | 내 마지막 결과 (안 풀었으면 null) | - |
| `question` | string | 선택 | 문항 | - |
| `stepOrder` | integer(int32) · null 가능 | 선택 | 틀리면 돌아갈 단계 순서 | `2` |
| `type` | string: MCQ · PREDICT_NEXT | 선택 | 유형 | - |

### FlowUnitChecks

확인 문항 (주인만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `available` | boolean | 선택 | false면 주인이 아니라 볼 수 없음 | - |
| `questions` | [FlowUnitCheckQuestion](#flowunitcheckquestion)[] | 선택 | 문항 (퀴즈가 없거나 비주인이면 빈 배열) | - |
| `quizId` | integer(int64) · null 가능 | 선택 | 문항이 든 퀴즈 ID (제출은 POST /api/quizzes/{quizId}/attempts) | `77` |

### FlowUnitCustomRequest

선택 단원 만들기 요청. fileIds(1~5개)와 modulePath 중 하나만 보낸다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileIds` | integer(int64)[] · null 가능 | 선택 | 고른 파일 ID 1~5개 (같은 ID는 하나로 센다) | `[101,102,103]` |
| `modulePath` | string · null 가능 | 선택 | 고른 모듈(폴더) 경로. 그 아래 파일을 선별·중요도 순으로 최대 5개 고른다. 파일 경로면 그 파일 하나 (길이 ~500자) | `backend/src/main/java/com/example/todo/service` |

### FlowUnitCustomResponse

선택 단원 만들기 접수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `status` | string: PENDING · DONE · FAILED | 선택 | 생성 상태. 접수 직후는 PENDING | `PENDING` |
| `unitId` | integer(int64) | 선택 | 만들 단원 ID (흐름 단원 상세 GET /api/analyses/{id}/flow-units/{unitId}) | `57` |

### FlowUnitDetailResponse

흐름 단원 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `checks` | [FlowUnitChecks](#flowunitchecks) | 선택 | 확인 문항 | - |
| `grounded` | boolean | 선택 | false면 "추정" | - |
| `id` | integer(int64) | 선택 | 흐름 ID | `42` |
| `interview` | [FlowUnitInterview](#flowunitinterview) | 선택 | 면접 질문 | - |
| `method` | string | 선택 | HTTP 메서드 | `POST` |
| `nextStage` | string: READ · CHECK · EXPLAIN · INTERVIEW · DONE | 선택 | 처음 안 끝난 단계 | - |
| `no` | integer(int32) | 선택 | 번호 | `2` |
| `oneLine` | string · null 가능 | 선택 | 한 줄 설명 | - |
| `path` | string | 선택 | 요청 경로 | `/api/todos` |
| `progress` | [FlowUnitProgress](#flowunitprogress) | 선택 | 내 진행 | - |
| `selfExplanation` | [FlowUnitSelfExplanation](#flowunitselfexplanation) | 선택 | 내 말로 설명 | - |
| `source` | string: ROUTE · CUSTOM | 선택 | 출처: ROUTE 코드가 고른 요청 경로 흐름, CUSTOM 내가 고른 코드 (FR-1d AC48) | - |
| `status` | string: PENDING · DONE · FAILED | 선택 | 생성 상태 (FR-1d AC46). 선택 단원은 PENDING이면 2초마다 다시 부르고, FAILED면 단계·문항 없이 끝난 것이다 | - |
| `steps` | [FlowUnitStep](#flowunitstep)[] | 선택 | 단계 (순서대로) | - |
| `title` | string | 선택 | 흐름 이름 | `할 일 추가` |

### FlowUnitInterview

흐름 면접 질문 (주인만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `available` | boolean | 선택 | false면 주인이 아니라 볼 수 없음 | - |
| `questions` | [FlowUnitInterviewQuestion](#flowunitinterviewquestion)[] | 선택 | 질문 (비주인이면 빈 배열) | - |

### FlowUnitInterviewQuestion

흐름 면접 질문

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 선택 | 면접 질문 ID (답은 POST /api/interview-questions/{qid}/answers) | `5120` |
| `lastGrade` | string: GOOD · PARTIAL · WEAK · null 가능 | 선택 | 내 마지막 원래 답 등급 (없으면 null) | - |
| `question` | string | 선택 | 질문 | - |
| `stepOrders` | integer(int32)[] | 선택 | 다루는 단계 순서 | - |

### FlowUnitItem

흐름 목록 행

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `grounded` | boolean | 선택 | false면 이름 일부를 코드에서 찾지 못한 "추정" | - |
| `id` | integer(int64) | 선택 | 흐름 ID | `41` |
| `method` | string | 선택 | HTTP 메서드 | `POST` |
| `nextStage` | string: READ · CHECK · EXPLAIN · INTERVIEW · DONE | 선택 | 처음 안 끝난 단계 | - |
| `no` | integer(int32) | 선택 | 번호 (1부터) | `1` |
| `oneLine` | string · null 가능 | 선택 | 한 줄 설명 (실패하면 null) | - |
| `path` | string | 선택 | 요청 경로 | `/api/auth/login` |
| `progress` | [FlowUnitProgress](#flowunitprogress) | 선택 | 내 진행 | - |
| `source` | string: ROUTE · CUSTOM | 선택 | 출처: ROUTE 코드가 고른 요청 경로 흐름, CUSTOM 내가 고른 코드로 만든 선택 단원 (FR-1d AC48). CUSTOM은 method가 CUSTOM이고 path가 고른 모듈 경로나 첫 파일 경로다 | - |
| `status` | string: PENDING · DONE | 선택 | 생성 상태 (FR-1d AC46). 선택 단원만 PENDING(만드는 중)일 수 있고 목록은 FAILED를 빼고 준다 | - |
| `stepCount` | integer(int32) | 선택 | 단계 수 | `5` |
| `title` | string | 선택 | 흐름 이름 (실패하면 METHOD 경로) | `로그인` |

### FlowUnitListResponse

흐름 단원 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `status` | string: OFF · PENDING · RUNNING · DONE · PARTIAL · NONE | 선택 | OFF 전체 실행 꺼짐, PENDING·RUNNING 만드는 중, DONE, PARTIAL 일부 실패, NONE 고를 흐름 없음 | - |
| `summary` | [FlowUnitSummary](#flowunitsummary) | 선택 | 흐름 수와 설명할 수 있는 흐름 수 | - |
| `ui` | string: FLOW_UNITS · CLASSIC | 선택 | 화면 스위치: FLOW_UNITS 흐름 화면, CLASSIC 지금(UX-7) 화면 | - |
| `units` | [FlowUnitItem](#flowunititem)[] | 선택 | 흐름 목록 (번호순) | - |

### FlowUnitProgress

흐름 단원 내 진행

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `checked` | boolean | 선택 | 확인 문항마다 내 마지막 답이 정답 (문항 0개면 true) | - |
| `explained` | boolean | 선택 | 통과한 내 말로 설명이 하나라도 있음 | - |
| `interviewAnswered` | integer(int32) | 선택 | 이 흐름 면접 질문에 낸 답(DONE) 수 | `1` |
| `read` | boolean | 선택 | 따라 읽음 표시가 있음 | - |

### FlowUnitReadRequest

따라 읽음 표시 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `read` | boolean | 필수 | true 읽음, false 지움 | `true` |

### FlowUnitReadResponse

따라 읽음 표시 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `read` | boolean | 선택 | 지금 읽음 상태 | `true` |

### FlowUnitSelfExplanation

내 말로 설명 요약 (주인만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `available` | boolean | 선택 | false면 주인이 아니라 쓸 수 없음 | - |
| `last` | (복합 스키마) | 선택 | 내 마지막 설명 (없으면 null) | - |

### FlowUnitSelfExplanationLast

내 마지막 흐름 설명

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 선택 | 설명 ID | `930` |
| `passed` | boolean · null 가능 | 선택 | 통과 여부 (DONE일 때만) | - |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 | - |

### FlowUnitStartResponse

흐름 단원 만들기 접수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `status` | string | 선택 | 접수 상태 | `PENDING` |

### FlowUnitStep

흐름 단원 단계

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endLine` | integer(int32) · null 가능 | 선택 | 근거 줄 끝 | `38` |
| `fileId` | integer(int64) | 필수 | 파일 ID | `101` |
| `grounded` | boolean | 필수 | 문장 속 이름을 코드에서 모두 찾았는가. false면 "추정" | `true` |
| `layer` | string | 필수 | 파일 layer (vue·js·controller·service·mapper, 엔티티는 domain). 서버에서 도는 JS·TS 함수는 server | `controller` |
| `order` | integer(int32) | 필수 | 순서 (1부터) | `2` |
| `path` | string | 필수 | 파일 경로 | `backend/src/main/java/com/example/todo/web/TodoController.java` |
| `sentence` | string · null 가능 | 선택 | 요청 경로 단계 문장 (AX-1 ROUTE) | ``TodoController.create()`가 본문을 @Valid로 검사하고 서비스로 넘겨요.` |
| `startLine` | integer(int32) · null 가능 | 선택 | 근거 줄 시작 (1부터) | `30` |
| `symbol` | string · null 가능 | 선택 | 단계 메서드·함수 이름 | `create` |
| `table` | (복합 스키마) | 선택 | JPA 엔티티 단계면 그 테이블 (AS-1 AC4). 다른 단계는 null | - |
| `why` | string · null 가능 | 선택 | 왜 이 단계가 필요한가 (80자 이내). 생성 실패면 null | `잘못된 입력을 업무 로직 전에 막아요.` |

### FlowUnitSummary

흐름 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `explained` | integer(int32) | 선택 | 통과한 내 말로 설명이 있는 흐름 수 | `2` |
| `total` | integer(int32) | 선택 | 흐름 수 (다 만든 것만, 선택 단원 포함) | `5` |

### FlowWebLayer

실행 흐름의 웹 바깥 층 (고정 템플릿, 코드 근거가 있는 단계만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `after` | [WebStep](#webstep)[] | 필수 | 내 코드 단계 뒤 단계 | - |
| `before` | [WebStep](#webstep)[] | 필수 | 내 코드 단계 앞 단계 | - |

### FollowStatusResponse

팔로우 여부와 대상 회원의 팔로워·팔로잉 수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `followerCount` | integer(int64) | 필수 | 대상 회원을 팔로우하는 사람 수 | `12` |
| `following` | boolean | 필수 | 로그인한 내가 대상 회원을 팔로우 중인지. 비로그인·내 프로필이면 false | `true` |
| `followingCount` | integer(int64) | 필수 | 대상 회원이 팔로우하는 사람 수 | `3` |

### FollowUserResponse

팔로워·팔로잉 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `followedAt` | string(date-time) | 필수 | 팔로우한 시각 (follows.created_at) | `2026-11-20T15:02:11+09:00` |
| `following` | boolean | 필수 | 로그인한 내가 이 회원을 팔로우 중인지 (비로그인이거나 나 자신이면 false) | `true` |
| `id` | integer(int64) | 필수 | 회원 ID | `7` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 학습 수준 | `JUNIOR` |
| `nickname` | string | 필수 | 닉네임 | `java러버` |

### FullRunResponse

모든 파일 해설 진행

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `errorCode` | string · null 가능 | 선택 | 멈춘 이유 (LLM_BUDGET 하루 예산 소진, STUCK 너무 오래 멈춤 등) | `LLM_BUDGET` |
| `phase` | string: DIGEST · MODULE · ROUTE · EXPAND · EMBED · null 가능 | 선택 | 지금 단계 | `DIGEST` |
| `phases` | [PhaseProgress](#phaseprogress)[] | 필수 | 단계별 진행 (OFF면 빈 배열) | - |
| `startedAt` | string(date-time) · null 가능 | 선택 | - | `2026-12-17T10:02:11` |
| `status` | string: OFF · PENDING · RUNNING · DONE · PARTIAL · FAILED | 필수 | - | `RUNNING` |
| `tokensUsed` | integer(int64) · null 가능 | 선택 | 쓴 토큰 (주인에게만) | `183420` |
| `updatedAt` | string(date-time) · null 가능 | 선택 | - | `2026-12-17T10:04:40` |

### GithubLoginRequest

내 GitHub 아이디

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `githubLogin` | string · null 가능 | 선택 | GitHub 아이디 (영문·숫자·하이픈 1~39자). 비우면 지운다 | `minjun-dev` |

### GithubLoginResponse

저장한 내 GitHub 아이디

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `githubLogin` | string · null 가능 | 선택 | - | `minjun-dev` |

### GradePreviewResponse

복습 평가 미리보기

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `dates` | map<string, string(date)> | 필수 | 평가별 다음 복습 날짜 (AGAIN·HARD·GOOD·EASY) | `{"AGAIN":"2026-12-08","EASY":"2027-01-06","GOOD":"2026-12-21","HARD":"2026-12-14"}` |
| `planId` | integer(int64) | 필수 | 계획 ID | `88` |
| `step` | integer(int32) | 필수 | 지금 간격 단계 0~4 | `2` |
| `targetDate` | string(date) · null 가능 | 필수 | 목표일(면접일). 다음 날짜가 넘으면 그 전날로 당긴다 | `2026-12-15` |

### Group

폴더 하나의 뺀 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `count` | integer(int32) | 필수 | 목록에 담은 이 폴더의 경로 수 | `120` |
| `folder` | string | 필수 | 폴더 (앞 3단계, 루트 파일은 빈 문자열) | `backend/src/test` |
| `paths` | string[] | 필수 | 경로 (읽는 순서) | `["backend/src/test/java/a/ATest.java"]` |

### HeatmapCellResponse

모듈 × 영역 히트맵 칸 (이름 없음)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `area` | string: FE · BE · NETWORK · CS · DB | 필수 | 영역 FE · BE · NETWORK(통신·네트워크) · CS · DB | `BE` |
| `module` | string | 필수 | 모듈 (분석이 정한 폴더 묶음, 없으면 파일의 상위 폴더) | `backend/src/main/java/com/demo/auth` |
| `total` | integer(int32) | 필수 | 전체 수 (푼 문항 + 끝난 흐름 설명) | `5` |
| `understood` | integer(int32) | 필수 | 이해한 수 (맞힌 문항 + 통과한 흐름 설명) | `3` |

### HiddenConceptItem

숨긴 개념 연결

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 필수 | 카드 ID | `31` |
| `name` | string | 필수 | 카드 이름 | `JWT` |

### HiddenQuestionResponse

숨긴 문항

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 문항 ID | `22` |
| `invalidated` | boolean | 필수 | 신고가 인정되어 무효가 된 문항이면 true (다시 보이게 할 수 없음, UC-2) | `false` |
| `question` | string | 필수 | 질문 | `JWT 서명은 무엇을 막나요?` |

### Hit

찾은 곳 하나

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileId` | integer(int64) | 필수 | 파일 ID | `4120` |
| `line` | integer(int32) · null 가능 | 선택 | 줄 번호 (1부터). 경로만 맞으면 null | `42` |
| `path` | string | 필수 | 경로 | `src/main/java/com/shop/order/OrderService.java` |
| `preview` | string · null 가능 | 선택 | 그 줄 내용 (200자까지). 경로만 맞으면 null | `@Transactional` |

### Hunk

바뀐 덩어리

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `lines` | [Line](#line)[] | 필수 | 줄들 | - |
| `newStart` | integer(int32) | 필수 | 이번 버전 시작 줄 | `40` |
| `oldStart` | integer(int32) | 필수 | 이전 버전 시작 줄 | `40` |

### InterviewAnswerClaim

답변 주장과 코드 대조 판정

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `evidence` | (복합 스키마) | 선택 | 근거 코드 위치. SUPPORTED가 아니면 null | - |
| `reason` | string | 필수 | 판정 이유 (300자 이내) | `create()가 제목이 비면 예외를 던져요.` |
| `text` | string | 필수 | 답변에서 뽑은 주장 | `TodoService가 저장 전에 제목을 검사합니다.` |
| `verdict` | string: SUPPORTED · NOT_FOUND · CONTRADICTED | 필수 | SUPPORTED 근거 있음 · NOT_FOUND 코드에서 못 찾음 · CONTRADICTED 코드와 다를 수 있음 | `SUPPORTED` |

### InterviewAnswerDelivery

음성 답의 전달력 (브라우저가 잰 값)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fillers` | integer(int32) · null 가능 | 선택 | 군말 수 (음·어·그·약간·이제, 0~500) | `2` |
| `longPauses` | integer(int32) · null 가능 | 선택 | 3초 이상 침묵 수 (0~100). 못 쟀으면 null | `1` |
| `syllablesPerMinute` | integer(int32) · null 가능 | 선택 | 말 속도 (음절/분, 0~1000). 못 쟀으면 null | `310` |

### InterviewAnswerRequest

면접 답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answer` | string | 필수 | 내 답. 앞뒤 공백을 뗀 뒤 10~2,000자 | `ArticleService가 @Transactional로 글 저장과 태그 연결을 한 번에 처리합니다.` |
| `delivery` | (복합 스키마) | 선택 | 음성 답의 전달력 (AC61). source=VOICE일 때만 보낸다 | - |
| `elapsedSeconds` | integer(int32) · null 가능 | 선택 | 답을 쓰는 데 걸린 초 (0~3600, 타이머를 켰을 때) | `95` |
| `followUpNo` | integer(int32) · null 가능 | 선택 | 저장한 꼬리 질문(질문의 followUps)에 답할 때 그 번호 1~3 (AU-1 AC45). followUpOf와 함께 쓰지 않는다 | `1` |
| `followUpOf` | integer(int64) · null 가능 | 선택 | 꼬리 질문에 답할 때 그 꼬리 질문을 낳은 내 답 ID (같은 질문의 DONE 답, 깊이 1) | `901` |
| `source` | string: TEXT · VOICE · null 가능 | 선택 | 답을 쓴 방법 (FR-1e AC60). 음성 답은 받아쓴 글을 고쳐 보낸 것. 빠지면 TEXT | `VOICE` |

### InterviewAnswerResponse

면접 답과 AI 피드백

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answer` | string | 필수 | 내 답 (앞뒤 공백을 뗀 값) | `ArticleService가 @Transactional로 글 저장과 태그 연결을 한 번에 처리합니다.` |
| `claims` | [InterviewAnswerClaim](#interviewanswerclaim)[] | 선택 | 주장별 코드 대조 (AC53~AC55, 0~5개). DONE이 아니거나 대조가 실패했으면 null | - |
| `createdAt` | string(date-time) | 필수 | 답을 보낸 시각 | `2026-12-03T10:12:00+09:00` |
| `delivery` | (복합 스키마) | 선택 | 음성 답의 전달력 (AC61). 글 답이면 null | - |
| `elapsedSeconds` | integer(int32) · null 가능 | 선택 | 답을 쓰는 데 걸린 초. 타이머를 끄고 보냈으면 null | `95` |
| `errorCode` | string: ANALYSIS_500 · LLM_502 · LLM_503 · null 가능 | 선택 | 실패 사유 코드. FAILED가 아니면 null | `LLM_503` |
| `errorMessage` | string · null 가능 | 선택 | 사용자에게 보여 줄 실패 사유. FAILED가 아니면 null | `피드백 생성이 중단되었습니다. 다시 시도해 주세요.` |
| `feedback` | (복합 스키마) | 선택 | AI 피드백. DONE이 아니면 null | - |
| `feedbackAt` | string(date-time) · null 가능 | 선택 | 피드백이 만들어진 시각. DONE이 아니면 null | `2026-12-03T10:12:18+09:00` |
| `followUpKeyPoints` | string[] · null 가능 | 선택 | 꼬리 답이면 채점한 꼬리 질문의 핵심 포인트 (#460, coveredPoints·missedPoints가 이 번호다). 비었으면 포인트 없이 등급만 매겼다. 원래 답과 #460 전에 만든 꼬리 답(원래 질문 포인트로 채점)은 null | `["체크 예외는 기본으로 롤백하지 않는다"]` |
| `followUpNo` | integer(int32) · null 가능 | 선택 | 저장한 꼬리 질문(질문의 followUps)에 한 답이면 그 번호 1~3 (AU-1 AC45). 아니면 null | `1` |
| `followUpOf` | integer(int64) · null 가능 | 선택 | 꼬리 질문 답이면 원래 답 ID | `900` |
| `followUpQuestion` | string · null 가능 | 선택 | 꼬리 질문 답이면 그 꼬리 질문 글 | `중간에 실패하면 어떻게 되나요?` |
| `id` | integer(int64) | 필수 | 답 ID | `901` |
| `questionId` | integer(int64) | 필수 | 질문 ID | `301` |
| `rubric` | (복합 스키마) | 선택 | 항목 점수 (AC56). DONE이 아니거나 대조가 실패했으면 null | - |
| `source` | string: TEXT · VOICE | 필수 | 답을 쓴 방법 (FR-1e AC60). 옛 답은 TEXT | `VOICE` |
| `status` | string: PENDING · DONE · FAILED | 필수 | 피드백 생성 상태 | `DONE` |
| `version` | integer(int32) | 필수 | 버전: 그 질문의 내 답 중 만든 순 번호(1부터). 꼬리 답은 같은 원래 답의 꼬리 답끼리 센다 | `2` |

### InterviewAnswerRubric

답변 항목 점수 (0~5)와 100점 환산 합계

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `consistency` | string: SAME · PARTIAL · DIFFERENT · null 가능 | 선택 | 자소서 문장과 답이 같은 이야기인지 (FR-1f AC68): SAME 같은 이야기·PARTIAL 일부·DIFFERENT 다름. 자소서 질문의 답이 아니거나 판단하지 못했으면 null | `PARTIAL` |
| `delivery` | integer(int32) · null 가능 | 선택 | 전달력 0~5. 글 답이면 null | `4` |
| `evidence` | number(double) · null 가능 | 선택 | 근거 일치 0~5 (소수 첫째 자리). 뽑은 주장이 없으면 null | `3.8` |
| `total` | integer(int32) | 필수 | 들어간 항목 합계를 100점으로 환산 (반올림). 40 미만이면 막힌 답 (AC64) | `60` |
| `tradeoff` | integer(int32) | 필수 | 트레이드오프 0~5 | `2` |
| `tradeoffTip` | string · null 가능 | 선택 | 트레이드오프 보탤 점 (200자 이내) | `컨트롤러에서 검사할 때와 비교해 보세요.` |
| `why` | integer(int32) | 필수 | 왜 그렇게 했는지 0~5 | `3` |
| `whyTip` | string · null 가능 | 선택 | 왜 보탤 점 (200자 이내) | `왜 서비스에서 검사했는지 한 문장 보태 보세요.` |

### InterviewArchivedSet

보관한 지난 질문 묶음 (#460)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `archivedAt` | string(date-time) | 필수 | 보관한 시각 (다음 묶음이 만들어진 때) | `2026-12-11T15:20:00+09:00` |
| `generation` | integer(int32) | 필수 | 묶음 번호 (면접마다 1부터, 클수록 최근) | `1` |
| `questions` | [InterviewQuestion](#interviewquestion)[] | 필수 | 그 묶음의 질문과 내 답 (no 오름차순, 읽기 전용) | - |

### InterviewConceptError

답의 개념 오류

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concept` | (복합 스키마) | 선택 | 관련 카드. 없거나 지금 숨김이면 null | - |
| `correction` | string | 필수 | 바로잡기 (300자 이내) | `@Transactional은 기본으로 RuntimeException일 때만 되돌립니다.` |
| `quote` | string · null 가능 | 선택 | 내 답에서 틀린 부분 (200자 이내). 답 원문에 그대로 있을 때만, 아니면 null (#460) | `중간에 실패하면 둘 다 되돌아갑니다` |

### InterviewConceptRef

관련 개념 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 카드 ID | `12` |
| `name` | string | 필수 | 카드 이름 | `계층형 아키텍처` |

### InterviewEvidence

근거 코드 위치

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endLine` | integer(int32) | 필수 | 끝 줄 | `48` |
| `fileId` | integer(int64) | 필수 | 파일 ID (analysis_files.id) | `1201` |
| `path` | string | 필수 | 파일 경로 | `src/main/java/io/spring/api/ArticlesApi.java` |
| `startLine` | integer(int32) | 필수 | 시작 줄 | `31` |

### InterviewFeedback

답 피드백

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `advice` | string | 필수 | 보완 방향 (600자 이내) | `ArticleMapper.xml이 SQL을 맡는다는 점을 더하면 레이어 책임까지 설명할 수 있습니다.` |
| `conceptErrors` | [InterviewConceptError](#interviewconcepterror)[] | 필수 | 개념 오류 (0~3개) | - |
| `conclusionFirst` | boolean · null 가능 | 선택 | 첫 문장이 결론인지 (AU-1 AC44). false면 "결론 먼저" 안내. 옛 피드백은 null | `false` |
| `coveredPoints` | integer(int32)[] | 필수 | 짚은 핵심 포인트 번호 (질문 keyPoints의 1부터 센 번호) | - |
| `elementTips` | (복합 스키마) | 선택 | 빠진 요소마다 한 줄 보충 예시 (AU-1 AC44). 옛 피드백은 null | - |
| `elements` | (복합 스키마) | 선택 | 답에 들어갈 3요소가 들어갔는지 (AU-1 AC44). 옛 피드백은 null | - |
| `followUp` | string · null 가능 | 선택 | 꼬리 질문: 답에서 이어지는 질문 하나 (200자 이내). 없으면 null | `태그 연결이 실패하면 글 저장은 어떻게 되나요?` |
| `followUpEvidence` | (복합 스키마) | 선택 | 꼬리 질문이 내 코드에서 나왔으면 그 근거 줄 (FR-1e AC57). 누르면 지도 방 그 줄. 아니면 null | - |
| `grade` | string: GOOD · PARTIAL · WEAK | 필수 | 등급: GOOD 모든 포인트·개념 오류 없음, PARTIAL 일부, WEAK 짚은 포인트 없음 | `PARTIAL` |
| `hint` | string · null 가능 | 선택 | 힌트: 핵심 포인트를 직접 말하지 않고 생각할 방향만 (150자 이내). 없으면 null | `글 저장과 태그 연결이 어떤 순서로 일어나는지 떠올려 보세요.` |
| `missedPoints` | integer(int32)[] | 필수 | 빠진 핵심 포인트 번호 | - |
| `review` | [InterviewReviewOutcome](#interviewreviewoutcome)[] | 필수 | 빠지거나 틀린 개념의 복습 추가 결과 (개념 id 오름차순) | - |

### InterviewFeedbackElementTips

빠진 요소의 한 줄 보충 예시 (들어간 요소는 null)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `alternative` | string · null 가능 | 선택 | 대안 비교 보충 | `컨트롤러에서 매퍼를 바로 부르는 방법도 검토했다고 말해 보세요.` |
| `evidence` | string · null 가능 | 선택 | 근거 보충 | - |
| `result` | string · null 가능 | 선택 | 결과·검증 보충 | - |

### InterviewFeedbackElements

답에 들어갈 3요소 (들어감 true)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `alternative` | boolean | 필수 | 대안 비교 | `false` |
| `evidence` | boolean | 필수 | 근거: 내 코드에서 무엇을 왜 | `true` |
| `result` | boolean | 필수 | 결과 또는 검증 | `true` |

### InterviewFollowUp

꼬리 질문

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `intent` | string: WHY · ALTERNATIVE · VERIFY · LIMIT · PRINCIPLE | 필수 | 파고드는 방향: 왜·대안·검증·한계·원리 | `ALTERNATIVE` |
| `keyPoints` | string[] | 필수 | 잘 답하려면 짚어야 할 포인트 (1~3개) | - |
| `question` | string | 필수 | 꼬리 질문 (200자 이내) | `동기로 처리했다면 어떤 문제가 생기나요?` |

### InterviewQuestion

면접 질문 하나

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answers` | [InterviewAnswerResponse](#interviewanswerresponse)[] | 필수 | 이 질문에 쓴 내 답과 AI 피드백 (최신순, I-1b) | - |
| `category` | string: STRUCTURE · TECH_CHOICE · FLOW · LIMITATION · NOT_MINE | 필수 | 범주: 구조·기술 선택 이유·핵심 흐름·한계와 개선·내가 안 만든 부분(NOT_MINE, T-1b) | `STRUCTURE` |
| `concepts` | [InterviewConceptRef](#interviewconceptref)[] | 필수 | 관련 개념 카드 (0~3개, 지금 숨김이 아닌 카드만) | - |
| `coverLetterId` | integer(int64) · null 가능 | 선택 | 자소서에서 만든 질문이면 그 자소서 검증 ID (FR-1f AC67). 아니면 null | `31` |
| `coverLetterSentenceNo` | integer(int32) · null 가능 | 선택 | 자소서 질문이 나온 문장 번호 (1부터, FR-1f AC69). 아니면 null | `2` |
| `evidence` | [InterviewEvidence](#interviewevidence)[] | 필수 | 근거 코드 (1~3개) | - |
| `flowUnitId` | integer(int64) · null 가능 | 선택 | 흐름 면접 질문이면 그 흐름 단원 ID (UX-8a AC18). 아니면 null | `42` |
| `followUps` | [InterviewFollowUp](#interviewfollowup)[] | 필수 | 꼬리 질문 (AU-1 AC41, 0개 또는 2~3개, 왜 → 대안 → 검증 → 한계·원리 순) | - |
| `id` | integer(int64) | 필수 | 질문 ID | `301` |
| `keyPoints` | string[] | 필수 | 답의 핵심 포인트 (1~5개, 항목 200자 이내) | - |
| `no` | integer(int32) | 필수 | 번호 (1부터) | `1` |
| `question` | string | 필수 | 질문 (300자 이내) | `글 작성 기능을 controller·service·mapper로 나눈 이유는 무엇인가요?` |
| `type` | string: DESIGN · TROUBLESHOOT · FUNDAMENTAL · IMPROVEMENT | 필수 | 유형 (AU-1 AC42): 설계 이유·문제 해결·기초 개념·개선. 옛 질문은 범주로 매핑한 값 | `DESIGN` |

### InterviewReadinessResponse

내 프로젝트별 설명(면접) 준비도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `projects` | [ProjectReadiness](#projectreadiness)[] | 필수 | 최근에 분석한 프로젝트 순, 최대 limit개 | - |

### InterviewResponse

면접 예상 질문

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `41` |
| `answeredQuestionCount` | integer(int32) | 필수 | 답이 1개 이상인 질문 수 (I-1b). questions가 null이면 0 | `2` |
| `archivedSetCount` | integer(int32) | 필수 | 보관한 지난 묶음 수 (#460). 다시 만들기가 성공하면 이전 묶음을 지우지 않고 보관한다. GET .../interview/archives로 본다 | `1` |
| `errorCode` | string: ANALYSIS_500 · LLM_502 · LLM_503 · null 가능 | 선택 | 실패 사유 코드. FAILED이거나, 다시 만들기가 실패해 이전 묶음으로 DONE에 돌아왔을 때(#473) 있다. 그 밖에는 null | `LLM_503` |
| `errorMessage` | string · null 가능 | 선택 | 사용자에게 보여 줄 실패 사유. errorCode가 없으면 null | `AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.` |
| `generatedAt` | string(date-time) · null 가능 | 선택 | 마지막으로 DONE이 된 시각. DONE이 아니면 null | `2026-11-30T14:05:00+09:00` |
| `ownedPaths` | string[] · null 가능 | 선택 | 이 질문을 만들 때 쓴 담당 폴더 (T-1b, 팀 프로젝트에서 고른 내 담당). 담당 없이 만들었거나 DONE이 아니면 null | `["frontend/src/views"]` |
| `questions` | [InterviewQuestion](#interviewquestion)[] · null 가능 | 선택 | 지금 묶음 질문 (no 오름차순, 5~12개). DONE이면 지금 묶음이고, PENDING(다시 만드는 중)·FAILED(다시 만들기 실패)여도 이전 묶음이 남아 있으면 그 질문·답을 준다 (#460). 묶음이 없으면 null. 답은 PENDING(다시 만드는 중)이 아니면 보낼 수 있다 (#473) | - |
| `regenerationsLeft` | integer(int32) | 필수 | 남은 다시 만들기 횟수 (DONE 기준, 최소 0). 다시 만들기가 인프라 실패(LLM_503·ANALYSIS_500)로 끝나면 쓴 횟수를 돌려준다 (#473) | `1` |
| `status` | string: NONE · PENDING · DONE · FAILED | 필수 | 생성 상태. NONE은 요청한 적 없음 | `DONE` |
| `teamProject` | boolean | 필수 | 팀 프로젝트 분석인지 (WP-9 T4: 내가 멤버인 팀이 같은 저장소 주소를 팀 프로젝트로 등록함). false면 화면이 담당 폴더 안내를 보이지 않는다 | `true` |

### InterviewReviewOutcome

개념 하나의 복습 추가 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `action` | string: ADDED · ALREADY_PLANNED · CARD_PENDING · NO_CARD | 필수 | ADDED 복습에 새로 넣음, ALREADY_PLANNED 이미 TODO가 있음, CARD_PENDING 검수 중 카드라 넣었고 공개되면 보임, NO_CARD 카드가 없거나 숨김이라 넣지 않음 | `ADDED` |
| `conceptId` | integer(int64) | 필수 | 카드 ID | `12` |
| `conceptName` | string · null 가능 | 선택 | 카드 이름. 지금 숨김이거나 지워졌으면 null | `계층형 아키텍처` |
| `planDate` | string(date) · null 가능 | 필수 | 복습 계획 날짜 (Asia/Seoul). NO_CARD면 null | `2026-12-04` |

### InviteCodeResponse

초대 코드 재발급 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `inviteCode` | string | 필수 | 새 초대 코드 8자 | `P4ZR8NWE` |
| `inviteCodeExpiresAt` | string(date-time) | 필수 | 새 코드 만료 시각 (다시 만든 뒤 7일, WP-3) | `2026-12-14T10:00:00+09:00` |

### Item

한 종류의 하루 사용량

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `kind` | string: ANALYSIS · INTERVIEW_FEEDBACK · FILE_EXPLANATION · SELF_EXPLANATION · RECOMMENDATION · COVER_LETTER · QA · FLOW · SPEECH | 필수 | 종류 | `ANALYSIS` |
| `limit` | integer(int32) | 필수 | 하루 한도 (시연 계정은 늘어난 값) | `5` |
| `remaining` | integer(int64) | 필수 | 남은 횟수. max(0, limit − used) (범위 0~) | `2` |
| `used` | integer(int64) | 필수 | 오늘 쓴 횟수 (실패한 요청 제외) | `3` |

### Job

직무

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 선택 | 코드 | `APP_SW` |
| `name` | string | 선택 | 이름 | `응용SW 개발자` |

### JobFocusConceptResponse

내 직무와 이어지는 개념

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 필수 | 카드 ID | `7` |
| `fileId` | integer(int64) · null 가능 | 선택 | 쓰인 파일 ID. 없으면 null | `41` |
| `filePath` | string · null 가능 | 선택 | 쓰인 파일 경로. 없으면 null | `src/main/resources/mapper/UserMapper.xml` |
| `lineHint` | string · null 가능 | 선택 | 줄 위치. 없으면 null | `L12-L30` |
| `name` | string | 필수 | 카드 이름 | `MyBatis 동적 SQL` |
| `units` | [JobUnitRefResponse](#jobunitrefresponse)[] | 필수 | 이 카드가 연결된 내 직무 능력단위 (코드 순) | - |

### JobFocusFileResponse

내 직무와 이어지는 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptCount` | integer(int32) | 필수 | 이 파일에서 내 직무에 걸린 개념 수 | `1` |
| `fileId` | integer(int64) | 필수 | 분석 파일 ID | `41` |
| `path` | string | 필수 | 파일 경로 | `src/main/resources/mapper/UserMapper.xml` |

### JobFocusResponse

분석의 직무별 강조

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concepts` | [JobFocusConceptResponse](#jobfocusconceptresponse)[] | 필수 | 개념 (파일 경로 → 개념 이름 순, 파일 없는 개념은 뒤) | - |
| `files` | [JobFocusFileResponse](#jobfocusfileresponse)[] | 필수 | 파일 (개념 수 내림차순 → 경로 순) | - |
| `hasPosting` | boolean | 필수 | 보는 회원이 목표 공고 본문을 넣었는지 (FR-1f AC70). 비회원은 false | `true` |
| `job` | (복합 스키마) | 선택 | 본 직무. job 파라미터도 희망 직무도 없으면 null | - |
| `skills` | [JobFocusSkillResponse](#jobfocusskillresponse)[] | 필수 | 공고 요구 스킬 대조 (공고에 처음 나온 순서, FR-1f AC70). 공고가 없거나 찾은 키워드가 없으면 빈 배열 | - |
| `units` | [JobFocusUnitResponse](#jobfocusunitresponse)[] | 필수 | 능력단위 (개념 수 내림차순 → 코드 순) | - |

### JobFocusSkillResponse

공고 요구 스킬 하나의 코드 근거·이해도·빈칸 추천

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `cards` | [Card](#card)[] | 필수 | 빈칸이면 볼 개념 카드 (빈칸이 아니면 빈 배열) | - |
| `conceptId` | integer(int64) | 필수 | 대표 카드 ID | `35` |
| `evidence` | [Evidence](#evidence)[] | 필수 | 이 분석 코드에서 그 개념이 쓰인 자리 (없으면 빈 배열) | - |
| `explained` | boolean | 필수 | 근거 파일을 지나는 흐름 단원을 내 말로 설명해 통과했는지 | `false` |
| `flowUnits` | [FlowUnit](#flowunit)[] | 필수 | 빈칸이면 배울 흐름 단원: 근거 파일을 지나고 아직 설명 통과하지 않은 단원, 번호순 최대 3개 (없으면 빈 배열) | - |
| `gap` | boolean | 필수 | 빈칸인지 = 코드 근거가 없거나 아직 이해하지 못함 | `true` |
| `keyword` | string | 필수 | 공고에서 찾은 말 | `Spring Boot` |
| `learned` | boolean | 필수 | 그 카드가 학습함(퀴즈 정답·복습 완료)인지 | `false` |
| `name` | string | 필수 | 대표 카드 이름 | `스프링 부트 자동 구성` |
| `understood` | boolean | 필수 | 이해했는지 = explained 또는 learned | `false` |

### JobFocusUnitResponse

내 직무와 이어지는 능력단위

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 필수 | NCS 능력단위 코드 | `2001020413_19v4` |
| `conceptCount` | integer(int32) | 필수 | 이 능력단위에 걸린 이 분석의 개념 수 | `1` |
| `name` | string | 필수 | 능력단위 이름 | `SQL활용` |

### JobMapResponse

직무 역량 지도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `job` | (복합 스키마) | 선택 | 본 직무. 희망 직무도 job 파라미터도 없으면 null | - |
| `next` | string · null 가능 | 선택 | 다음 역: 순서대로 첫 IN_PROGRESS 역, 없으면 첫 NOT_STARTED 역의 코드. 둘 다 없으면 null | `2001020413_19v4` |
| `stations` | [JobStationResponse](#jobstationresponse)[] | 필수 | 역 (NCS 수준 오름차순 → 본선 먼저 → 코드 순) | - |
| `summary` | (복합 스키마) | 선택 | 요약. job이 null이면 null | - |

### JobMapSummaryResponse

직무 역량 지도 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `done` | integer(int32) | 필수 | DONE 역 수 | `1` |
| `inProgress` | integer(int32) | 필수 | IN_PROGRESS 역 수 | `1` |
| `noCards` | integer(int32) | 필수 | NO_CARDS 역 수 | `5` |
| `notStarted` | integer(int32) | 필수 | NOT_STARTED 역 수 | `9` |
| `stationCount` | integer(int32) | 필수 | 역 수 (본선 + 환승역) | `16` |
| `withCards` | integer(int32) | 필수 | 연결 카드가 있는 역 수 | `11` |

### JobMatch

희망 직무와 맞춰 보기 (L6)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `job` | [Job](#job) | 선택 | 희망 직무 | - |
| `mentioned` | [Mentioned](#mentioned)[] | 선택 | 자소서에 나온 파일 | - |
| `notMentioned` | [NotMentioned](#notmentioned)[] | 선택 | 자소서에 안 나온 직무 관련 파일 (최대 5개) | - |

### JobPostingResponse

공채속보 한 건

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `company` | string · null 가능 | 선택 | 회사명. 없으면 null | `○○공사` |
| `endDate` | string(date) · null 가능 | 선택 | 마감일. 없거나 형식이 다르면 null | `2026-12-15` |
| `startDate` | string(date) · null 가능 | 선택 | 접수 시작일. 없거나 형식이 다르면 null | `2026-12-01` |
| `title` | string | 필수 | 공고 제목 | `2026년 하반기 신입사원 공개채용 (IT)` |
| `url` | string · null 가능 | 선택 | 채용사이트 주소. http(s)://가 아니면 null | `https://recruit.example.or.kr/notice/123` |

### JobPostingsResponse

직무별 공채속보

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `available` | boolean | 필수 | 공채를 받아 왔는지 | `true` |
| `fetchedAt` | string(date-time) | 필수 | 조회 시각 (캐시면 처음 받은 시각) | `2026-12-06T10:00:00+09:00` |
| `items` | [JobPostingResponse](#jobpostingresponse)[] | 필수 | 마감 전 공고 최대 5건. 제목에 직무 키워드가 있는 공고 먼저, 그 안에서 마감일 빠른 순 | - |
| `searchUrl` | string | 필수 | 그 직무의 고용24 채용정보 검색 주소 | `https://www.work24.go.kr/wk/a/b/1200/retriveDtlEmpSrchList.do?srcKeyword=%EB%B0%B1%EC%97%94%EB%93%9C%20%EA%B0%9C%EB%B0%9C%EC%9E%90` |
| `source` | string | 필수 | 출처 | `고용24 공채속보` |

### JobRecommendationResponse

직무 추천 (학습 기록·내 코드)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string: APP_SW · DB · SECURITY · UI_UX · ARCHITECTURE · TEST | 필수 | 직무 코드 | `DB` |
| `codeConceptCount` | integer(int64) | 필수 | 삭제하지 않은 내 완료 분석들에서 이 직무 능력단위에 걸린 서로 다른 공개 카드 수 | `1` |
| `learnedCount` | integer(int64) | 필수 | 이 직무 능력단위에 연결된 공개 카드 중 학습함인 서로 다른 카드 수 | `3` |
| `name` | string | 필수 | 직무 이름 | `DB 엔지니어` |
| `readCount` | integer(int64) | 필수 | 그중 읽음인 서로 다른 카드 수 | `1` |
| `recommended` | boolean | 필수 | 추천 (점수가 가장 높고 0보다 큰 직무 하나만 true) | `true` |
| `score` | integer(int64) | 필수 | 점수 = 학습함×2 + 읽음 + 내 코드 개념 | `8` |

### JobRefResponse

직무 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string: APP_SW · DB · SECURITY · UI_UX · ARCHITECTURE · TEST | 필수 | 직무 코드 | `DB` |
| `name` | string | 필수 | 직무 이름 | `DB 엔지니어` |
| `subClass` | string | 필수 | NCS 세분류 | `DB엔지니어링` |

### JobResponse

직무 (NCS 세분류)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string: APP_SW · DB · SECURITY · UI_UX · ARCHITECTURE · TEST | 필수 | 직무 코드 | `DB` |
| `description` | string | 필수 | 한 줄 설명 | `데이터 모델을 설계하고 SQL로 데이터를 다루며 성능과 품질을 관리해요.` |
| `jobSearch` | [JobSearchResponse](#jobsearchresponse) | 필수 | 채용 검색 링크 (H5) | - |
| `name` | string | 필수 | 직무 이름 | `DB 엔지니어` |
| `relatedCount` | integer(int32) | 필수 | 환승역(다른 세분류에서 함께 쓰는 능력단위) 수, 0~3 | `3` |
| `subClass` | string | 필수 | NCS 세분류 | `DB엔지니어링` |
| `unitCount` | integer(int32) | 필수 | 본선 능력단위 수 (그 세분류의 능력단위 수) | `13` |

### JobSearchResponse

채용 검색 링크

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `provider` | string | 필수 | 제공처 | `고용24` |
| `url` | string | 필수 | 그 직무 검색어를 넣은 고용24 채용정보 검색 주소 | `https://www.work24.go.kr/wk/a/b/1200/retriveDtlEmpSrchList.do?srcKeyword=%EB%8D%B0%EC%9D%B4%ED%84%B0%EB%B2%A0%EC%9D%B4%EC%8A%A4%20%EC%97%94%EC%A7%80%EB%8B%88%EC%96%B4` |

### JobStationResponse

직무 역량 지도의 역 (능력단위)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 필수 | NCS 능력단위 코드 | `2001020413_19v4` |
| `conceptCount` | integer(int64) | 필수 | 연결된 공개 카드 수 | `4` |
| `learnedCount` | integer(int64) | 필수 | 그중 학습함인 카드 수 | `2` |
| `level` | integer(int32) | 필수 | NCS 수준 1~8 | `3` |
| `name` | string | 필수 | 능력단위 이름 | `SQL활용` |
| `progress` | integer(int32) | 필수 | 진척(%, 정수) = 학습함 ÷ 연결 카드 | `50` |
| `readCount` | integer(int64) | 필수 | 그중 읽음인 카드 수 | `1` |
| `related` | boolean | 필수 | 환승역(다른 세분류에서 함께 쓰는 능력단위)인지 | `false` |
| `status` | string: NO_CARDS · DONE · IN_PROGRESS · NOT_STARTED | 필수 | NO_CARDS 연결 카드 없음, DONE 모두 학습함, IN_PROGRESS 만났고 남음, NOT_STARTED 카드는 있지만 만나지 않음 | `IN_PROGRESS` |
| `subClass` | string | 필수 | 세분류 | `DB엔지니어링` |
| `wrongNoteCount` | integer(int64) | 필수 | 오답 노트에 있는 이 능력단위 카드의 문항 수 | `2` |

### JobUnitRefResponse

능력단위

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 필수 | NCS 능력단위 코드 | `2001020413_19v4` |
| `name` | string | 필수 | 능력단위 이름 | `SQL활용` |

### JoinTeamRequest

초대 코드로 가입 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `inviteCode` | string | 필수 | 초대 코드 8자 (대소문자·앞뒤 공백 무시) (길이 1~자) | `K7M2QX9P` |

### JoinTeamResponse

초대 코드로 가입 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `teamId` | integer(int64) | 필수 | 가입한 팀 ID | `12` |

### JourneyFileRequest

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `read` | boolean | 필수 | true면 읽음, false면 읽음 취소 | `true` |

### JourneyResponse

분석 하나의 학습 길(읽기·정리·풀기·말하기) 진행

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `next` | [Next](#next) | 필수 | - | - |
| `organize` | [Organize](#organize) | 필수 | - | - |
| `read` | [Read](#read) | 필수 | - | - |
| `solve` | [Solve](#solve) | 필수 | - | - |
| `speak` | [Speak](#speak) | 필수 | - | - |

### LastAttemptResponse

내 가장 최근 풀이

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `attemptId` | integer(int64) | 필수 | 풀이 ID | `15` |
| `createdAt` | string(date-time) | 필수 | 제출 시각 | `2026-11-19T17:30:12+09:00` |
| `score` | integer(int32) | 필수 | 맞힌 문항 수 | `5` |
| `total` | integer(int32) | 필수 | 문항 수 | `6` |

### LatestCommit

프로젝트 브랜치(없으면 기본 브랜치) 최신 커밋

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `committedAt` | string(date-time) · null 가능 | 선택 | 커밋 시각 | `2026-11-29T09:12:40+09:00` |
| `message` | string · null 가능 | 선택 | 커밋 메시지 첫 줄 (200자까지) | `feat: 비밀번호 재설정` |
| `sha` | string | 필수 | 커밋 SHA (40자) | `a1b2c3d4e5f60718293a4b5c6d7e8f9012345678` |

### LatestCommitResponse

새 커밋 배지

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analyzedSha` | string · null 가능 | 선택 | 분석한 최신 커밋 SHA. 없거나 ZIP이면 null | `9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182` |
| `checkedAt` | string(date-time) · null 가능 | 선택 | 외부 조회 시각 (5분 동안 다시 쓴다). ZIP이면 null | `2026-11-29T10:00:00+09:00` |
| `latest` | (복합 스키마) | 선택 | 프로젝트 브랜치(없으면 기본 브랜치, WP-4 AC23) 최신 커밋. 조회하지 못했거나 ZIP이면 null | - |
| `status` | string: NEW_COMMIT · UP_TO_DATE · UNKNOWN · NOT_SUPPORTED | 필수 | NEW_COMMIT: 최신 커밋 ≠ 분석한 최신 커밋 · UP_TO_DATE: 같음 · UNKNOWN: 조회 실패·비공개로 바뀜·분석한 커밋 없음 · NOT_SUPPORTED: ZIP 프로젝트 | `NEW_COMMIT` |

### Layer

층 묶음

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileCount` | integer(int32) | 필수 | - | `4` |
| `grounded` | boolean | 필수 | - | - |
| `group` | string: SCREEN · API · SERVICE · DATA · CONFIG · TEST · OTHER | 필수 | - | `API` |
| `label` | string | 필수 | - | `API 입구` |
| `modules` | [Module](#module)[] | 필수 | - | - |
| `summary` | string · null 가능 | 선택 | 층 요약 2문장 (아직 없으면 null) | - |

### LayerRole

레이어 하나의 역할

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `layer` | string: controller · service · mapper · vue · js · config · domain · other | 필수 | 레이어 | `controller` |
| `role` | string | 필수 | 역할 (300자 이내) | `HTTP 요청을 받아 입력을 검사하고 Service를 부릅니다.` |

### LearningCalendarDay

달력 하루

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `count` | integer(int32) | 필수 | 확인 수 (퀴즈 답 + 복습 평가) | `3` |
| `date` | string(date) | 필수 | - | `2026-12-01` |
| `status` | string: MET · FREEZE · READ · NONE | 필수 | MET 목표 채움, FREEZE 쉬는 날, READ 미달이지만 카드를 읽음, NONE 기록 없음·미달 | - |

### LearningCalendarResponse

학습 달력 한 달과 연속 학습

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `dailyGoal` | integer(int32) | 필수 | 하루 목표량 | `3` |
| `days` | [LearningCalendarDay](#learningcalendarday)[] | 필수 | 그달의 가입일~오늘 날짜순 (다른 날은 없다) | - |
| `freezesLeft` | integer(int32) | 필수 | 이번 달 남은 쉬는 날 (달마다 2개) | `1` |
| `hasPrevious` | boolean | 필수 | 이전 달을 볼 수 있는지 (가입한 달보다 뒤인 달) | `true` |
| `milestone` | integer(int32) · null 가능 | 선택 | 오늘 연속 학습이 7일이 됐으면 7, 아니면 null (FR-1g AC83: 다른 마일스톤은 축하하지 않는다) | `7` |
| `month` | string | 필수 | 달 (yyyy-MM) | `2026-12` |
| `streak` | integer(int32) | 필수 | 연속 학습 일수. 오늘 미달이면 어제부터 센다. 쉬는 날은 잇기만 하고 세지 않는다 | `6` |
| `todayCount` | integer(int32) | 필수 | 오늘 확인 수 (퀴즈 답 + 복습 평가) | `2` |

### LearningHeatmapDay

히트맵 하루

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `date` | string(date) | 필수 | - | `2026-12-18` |
| `quiz` | integer(int32) | 필수 | 퀴즈 답 수 | `3` |
| `review` | integer(int32) | 필수 | 복습 평가 수 | `2` |

### LearningHeatmapResponse

최근 N주 날짜별 퀴즈 답·복습 평가 수 (대시보드 히트맵)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `days` | [LearningHeatmapDay](#learningheatmapday)[] | 필수 | 퀴즈·복습이 있는 날만 날짜순 | - |
| `from` | string(date) | 필수 | 첫날 = (weeks-1)주 전 월요일 (KST) | `2026-09-28` |
| `to` | string(date) | 필수 | 끝날 = 오늘 (KST) | `2026-12-18` |

### LearningPathResponse

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `learned` | integer(int32) | 필수 | 학습함 단계 수 | `3` |
| `nextConceptId` | integer(int64) · null 가능 | 선택 | 다음에 배울 카드 ID: 첫 LEARNED 아닌 단계 (모두 학습함이거나 비었으면 null) | `35` |
| `steps` | [LearningPathStep](#learningpathstep)[] | 필수 | 경로 순서대로의 단계. 개념이 없으면 빈 배열 | - |
| `total` | integer(int32) | 필수 | 단계 수 | `8` |

### LearningPathStep

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concept` | [ConceptSummaryResponse](#conceptsummaryresponse) | 필수 | 공개 카드 요약 | - |
| `endLine` | integer(int32) · null 가능 | 선택 | 줄 범위 끝 줄 | `30` |
| `fileId` | integer(int64) · null 가능 | 선택 | 내 코드 파일 ID (PREREQ이거나 파일이 없으면 null) | `812` |
| `filePath` | string · null 가능 | 선택 | 내 코드 파일 경로 (없으면 null) | `src/main/java/io/spring/application/ArticleQueryService.java` |
| `lineHint` | string · null 가능 | 선택 | 줄 힌트 (없으면 null) | `L12-L30` |
| `order` | integer(int32) | 필수 | 경로 순서 (1부터) | `2` |
| `origin` | string: CODE · PREREQ | 필수 | 내 코드에 쓰인 개념(CODE)인지, 그 선수 개념으로 더한 카드(PREREQ)인지 | `CODE` |
| `prerequisiteIds` | integer(int64)[] | 필수 | 이 경로 안에 있는 선수 카드 ID | - |
| `stage` | integer(int32) | 필수 | 단계: 경로 안 선수 개념 단계의 최댓값 + 1 (선수 없으면 1) | `2` |
| `startLine` | integer(int32) · null 가능 | 선택 | 줄 범위 첫 줄 (개념 탭과 같은 값) | `12` |
| `status` | string: LEARNED · READ · TODO | 필수 | 보는 회원의 학습 상태 (LEARNED 학습함, READ 읽음, TODO 아직). 비회원은 모두 TODO | `TODO` |

### LearningSummaryResponse

내 학습 현황과 아직 풀지 않은 퀴즈

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `continueQuizzes` | [ContinueQuizResponse](#continuequizresponse)[] | 필수 | 아직 풀지 않은 내 분석 퀴즈, 분석 최신순 최대 3개 | - |
| `continueTotal` | integer(int32) | 필수 | 아직 풀지 않은 내 분석 퀴즈 전체 수 | `1` |
| `dailyGoal` | integer(int32) | 필수 | 하루 목표량 (WP-7 G8) | `3` |
| `explainableFlows` | [ExplainableFlowsResponse](#explainableflowsresponse) | 필수 | 대시보드 주 지표 "설명할 수 있는 흐름 n/목표" (FR-1g AC78·AC79) | - |
| `freezesLeft` | integer(int32) | 필수 | 이번 달 남은 쉬는 날(프리즈), 달마다 2개 (FR-1g AC82, 학습 달력과 같은 값) | `1` |
| `learnedCount` | integer(int64) | 필수 | 학습함인 공개 카드 수 (프로필 learnedConceptCount와 같은 값) | `12` |
| `milestone` | integer(int32) · null 가능 | 선택 | 오늘 연속 학습이 7일이 됐으면 7 (WP-7 AC24, FR-1g AC83에서 7일만 남김) | `7` |
| `nextConcept` | (복합 스키마) | 필수 | 다음에 배울 개념 (UC-8 L3): 최근 완료 분석 5개 중 학습 경로에 다음 개념이 있는 첫 분석의 그 단계. 없으면 null | - |
| `nextReview` | (복합 스키마) | 필수 | 오늘 다음으로 잡힌 복습 (UX-7 AC19·AC20): 날짜와 그날 장 수. 잡힌 복습이 없으면 null | - |
| `onboarding` | [OnboardingResponse](#onboardingresponse) | 필수 | 처음 시작 단계 진행 (WP-7 AC26) | - |
| `plansBeforeTarget` | integer(int32) · null 가능 | 선택 | 면접일 전날까지 잡힌 복습 수 (WP-7 AC25). targetDate가 null이면 null | `5` |
| `quizAccuracy` | integer(int32) · null 가능 | 선택 | 퀴즈 정답률(%, 정수). 푼 퀴즈가 없으면 null | `75` |
| `quizAccuracy14d` | integer(int32) · null 가능 | 선택 | 최근 14일(오늘 포함) 퀴즈 정답률(%, 정수). 그 사이 푼 퀴즈가 없으면 null (FR-1g AC80) | `80` |
| `readCount` | integer(int64) | 필수 | 읽음인 공개 카드 수: 퀴즈 문항이 있는데 복습 체크만 한 카드 | `3` |
| `reviewRetention14d` | integer(int32) · null 가능 | 선택 | 최근 14일(오늘 포함) 복습 유지율(%, 정수): 4버튼으로 평가한 복습 중 "다시"가 아닌 비율. 평가가 없으면 null (FR-1g AC80) | `67` |
| `streak` | integer(int32) | 필수 | 연속 학습 일수 (WP-7 AC23) | `6` |
| `targetDate` | string(date) · null 가능 | 선택 | 면접일 (WP-7 AC25). 없거나 지났으면 null | `2026-12-15` |
| `todayCount` | integer(int32) | 필수 | 오늘 확인 수 (퀴즈 답 + 복습 평가, WP-7 AC22) | `2` |
| `todayReviewCount` | integer(int32) | 필수 | 오늘·밀린 복습 수 (GET /api/review-plans/today의 totalCount, WP-7 AC27) | `4` |
| `wrongNoteCount` | integer(int32) | 필수 | 오답 노트 문항 수 (GET /api/users/me/wrong-notes의 totalCount) | `4` |

### LevelRequest

수준 전환 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `focusFileId` | integer(int64) · null 가능 | 선택 | 먼저 만들 파일 ID (지금 보는 파일). 이 분석에서 원래 수준 설명이 있는 파일이어야 한다 | `12` |

### LevelRunResponse

수준 하나의 설명 상태

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `doneUnits` | integer(int32) | 필수 | 이 수준에서 만든 단위 수 (개요·파일·흐름 하나씩). DONE이면 지금 기준이라 끝난 뒤 생긴 단위가 있으면 totalUnits보다 작다 (#465) | `3` |
| `errorCode` | string · null 가능 | 선택 | FAILED일 때 오류 코드 | `LLM_502` |
| `failedUnits` | integer(int32) | 필수 | 이번 작업에서 실패한 단위 수 | `0` |
| `finishedAt` | string(date-time) · null 가능 | 선택 | 끝난 시각 | - |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 수준 | `SENIOR` |
| `requestedAt` | string(date-time) · null 가능 | 선택 | 요청 시각 | - |
| `status` | string: ORIGINAL · NONE · PENDING · RUNNING · DONE · FAILED · CANCELED | 필수 | ORIGINAL(분석을 요청할 때 고른 수준), NONE(작업 없음), 그 밖은 수준 전환 작업 상태 | `RUNNING` |
| `totalUnits` | integer(int32) | 필수 | 전체 단위 수 = 1(개요) + 원래 수준 설명이 있는 파일 수 + DONE 흐름 수. DONE이면 지금 기준 (#465) | `12` |

### LevelStats

한 수준의 지표

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `explanationSets` | integer(int64) | 필수 | 기간 안에 DONE이 된 원래 수준 분석 + DONE 수준 전환 작업 수 | `14` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 수준 | `BEGINNER` |
| `levelMismatchRate` | number(double) | 필수 | LEVEL_MISMATCH 신고가 하나라도 있는 묶음 / explanationSets (소수 셋째 자리, 묶음이 0이면 0, 1을 넘지 않음) | `0.143` |
| `reports` | [ReportCounts](#reportcounts) | 필수 | 이유별 신고 수 | - |

### LevelsResponse

분석의 수준별 설명 상태

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `canRequest` | boolean | 필수 | 다른 수준을 요청할 수 있는지: 주인이고 분석이 DONE이며 오늘 분석 한도가 남았을 때만 true | - |
| `levels` | [LevelRunResponse](#levelrunresponse)[] | 필수 | BEGINNER → JUNIOR → SENIOR 순 3개 | - |
| `originalLevel` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 분석을 요청할 때 고른 수준 | `JUNIOR` |

### Line

차이의 한 줄

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `text` | string | 필수 | 줄 내용 | `return saved;` |
| `type` | string: CONTEXT · ADDED · REMOVED | 필수 | CONTEXT 문맥, ADDED 더한 줄, REMOVED 뺀 줄 | `ADDED` |

### LineRange

코드 줄 범위 (1부터, 양 끝 포함)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endLine` | integer(int32) | 선택 | 끝 줄 | `14` |
| `startLine` | integer(int32) | 선택 | 시작 줄 | `12` |

### LoginRequest

로그인 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `email` | string | 필수 | 이메일 (길이 1~자) | `user@example.com` |
| `password` | string | 필수 | 비밀번호 (길이 1~자) | `vibe1234` |

### LoginResponse

로그인·토큰 재발급 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `accessToken` | string | 필수 | Access 토큰 (Authorization: Bearer) | `eyJhbGciOiJIUzI1NiJ9...` |
| `expiresIn` | integer(int64) | 필수 | Access 토큰 유효 시간(초) | `1800` |
| `user` | [LoginUser](#loginuser) | 필수 | 로그인한 회원 | - |

### LoginUser

로그인한 회원 정보

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 회원 ID | `1` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 학습 수준 | `BEGINNER` |
| `nickname` | string | 필수 | 닉네임 | `코딩초보` |
| `role` | string: USER · ADMIN | 필수 | 권한 | `USER` |

### MaterialView

쓸 거리 (L7)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concepts` | [ConceptRef](#conceptref)[] | 선택 | 관련 카드 | - |
| `detail` | string | 선택 | 설명 | - |
| `evidence` | [InterviewEvidence](#interviewevidence)[] | 선택 | 근거 코드 | - |
| `no` | integer(int32) | 선택 | 소재 번호 | `1` |
| `title` | string | 선택 | 제목 | `댓글 작성자 확인` |

### MemberModuleResponse

멤버의 모듈별 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `correct` | integer(int32) | 필수 | 맞힌 문항 수 | `1` |
| `layer` | string | 필수 | 레이어 | `controller` |
| `total` | integer(int32) | 필수 | 문항 수 | `2` |

### MemberStatusResponse

팀원 상세 현황

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `weakConcepts` | [WeakConceptResponse](#weakconceptresponse)[] | 필수 | 오답 많은 개념 최대 3개 (같으면 conceptId 순) | - |
| `weeks` | [MemberWeekResponse](#memberweekresponse)[] | 필수 | 최근 4주 (오래된 순, 이번 주 포함) | - |

### MemberUnderstandingResponse

멤버별 이해도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `lastAttempt` | (복합 스키마) | 선택 | 가장 최근 풀이 (안 풀었으면 null) | - |
| `modules` | [MemberModuleResponse](#membermoduleresponse)[] | 필수 | 레이어별 결과 (모듈 순서, 안 풀었으면 빈 배열) | - |
| `nickname` | string | 필수 | 닉네임 | `vibecoder` |
| `role` | string: OWNER · MEMBER | 필수 | 역할 | `OWNER` |
| `shareLevel` | string: DETAIL · SUMMARY · HIDDEN | 필수 | 이 멤버의 팀 공개 수준 (WP-1 T1). 본인이 아니고 DETAIL이 아니면 개인 값(분석·풀이·레이어)이 비어 있다 | `DETAIL` |
| `userId` | integer(int64) | 필수 | 회원 ID | `3` |

### MemberWeekResponse

주별 퀴즈 정답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `correct` | integer(int32) | 필수 | 맞힌 문항 수 | `3` |
| `from` | string(date) | 필수 | 주 시작(월요일) | `2026-11-16` |
| `to` | string(date) | 필수 | 주 끝(일요일) | `2026-11-22` |
| `total` | integer(int32) | 필수 | 푼 문항 수 | `5` |

### Mentioned

자소서에 나온 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `path` | string | 선택 | 파일 경로 | - |
| `sentenceNos` | integer(int32)[] | 선택 | 그 파일이 근거인 문장 번호 | - |

### MergeProjectRequest

프로젝트 합치기 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `targetProjectId` | integer(int64) | 필수 | 합쳐 넣을 내 프로젝트 id | `12` |

### Metaphor

프로젝트를 관통하는 비유 하나 (WP-6 F2)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `mappings` | [LayerRole](#layerrole)[] | 필수 | 레이어 → 비유 속 역할 (1~8개, 역할 60자 이내) | - |
| `theme` | string | 필수 | 비유 주제 (30자 이내) | `식당` |

### Module

모듈 (코드가 정한 폴더 묶음)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `changed` | string: ADDED · MODIFIED · null 가능 | 선택 | 모듈 변화: 파일이 모두 새것이면 ADDED, 하나라도 바뀌면 MODIFIED, 그대로면 null | - |
| `fileCount` | integer(int32) | 필수 | - | `2` |
| `files` | [File](#file)[] | 필수 | - | - |
| `grounded` | boolean | 필수 | - | - |
| `key` | string | 필수 | - | `backend/src/main/java/com/example/todo/web` |
| `name` | string · null 가능 | 선택 | AI가 붙인 이름 (아직 없으면 null) | `할 일 API` |
| `summary` | string · null 가능 | 선택 | 한 줄 요약 | - |

### ModuleAuthorshipResponse

모듈 작성 × 이해

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `askUserIds` | integer(int64)[] | 필수 | 나를 뺀 만든 팀원 ID ("만든 사람에게 질문" 받는 사람 후보) | - |
| `authorCount` | integer(int32) | 필수 | 만든 팀원 수 (짝지은 팀원 기준) | `1` |
| `busFactorOne` | boolean | 필수 | 설명할 수 있는 사람이 한 명뿐 (발표 버스 팩터 1) | `true` |
| `explainerCount` | integer(int32) · null 가능 | 선택 | 설명할 수 있는 팀원 수. 합계로 한 명의 값을 알아낼 수 있으면 null | `1` |
| `gap` | boolean | 필수 | 격차 카드를 보일 모듈 (만든 사람만 앎·버스 팩터 1·아무도 설명 못 함) | `true` |
| `module` | string | 필수 | - | `backend/src/main/java/com/demo/auth` |
| `onlyAuthorsKnow` | boolean · null 가능 | 선택 | 설명할 수 있는 사람이 모두 만든 사람 (만든 사람만 아는 모듈). 만든 사람 이름과 함께 보면 합계만 공개한 팀원 한 명의 이해 여부가 드러나는 경우 null | `true` |
| `suggestedFlowUnit` | (복합 스키마) | 선택 | 이 모듈을 지나는 내 흐름 단원 ("이 흐름 단원 배정") | - |

### ModuleUnderstandingResponse

모듈별 팀 이해도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `correctRate` | integer(int32) | 선택 | 푼 멤버들의 정답률(0~100 정수, 반올림). 아무도 풀지 않았으면 null | `75` |
| `layer` | string: controller · service · mapper · vue · js · config · domain · other | 필수 | 레이어 | `controller` |
| `questionCount` | integer(int32) | 필수 | 이 레이어의 문항 수 | `2` |

### MyChallengeResponse

참여한 챌린지 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `completedAt` | string(date-time) · null 가능 | 필수 | 달성 시각 (미달성이면 null) | `2026-11-24T10:15:00+09:00` |
| `endDate` | string(date) | 필수 | 종료일 (포함) | `2026-11-30` |
| `goalType` | string: REVIEW_COUNT · QUIZ_COUNT · ANALYSIS_COUNT | 필수 | 목표 유형 (REVIEW_COUNT 개념 복습, QUIZ_COUNT 퀴즈, ANALYSIS_COUNT 분석) | `QUIZ_COUNT` |
| `goalValue` | integer(int32) | 필수 | 목표값 | `10` |
| `id` | integer(int64) | 필수 | 챌린지 ID | `7` |
| `imageUrl` | string · null 가능 | 필수 | 대표 이미지 공개 주소 (없으면 null) | `/uploads/challenges/3f2b9c1e-8a4d-4f7e-9b1a-2c5d6e7f8a90.png` |
| `joinedAt` | string(date-time) | 필수 | 참여 시각 | `2026-11-22T21:05:00+09:00` |
| `progress` | integer(int32) | 필수 | 달성도 (기간 안 활동 수, 목표값을 넘지 않는다) | `3` |
| `startDate` | string(date) | 필수 | 시작일 | `2026-11-20` |
| `status` | string: UPCOMING · ONGOING · ENDED | 필수 | 상태 (UPCOMING 예정, ONGOING 진행 중, ENDED 종료). 오늘(Asia/Seoul) 기준으로 계산 | `ONGOING` |
| `title` | string | 필수 | 제목 | `12월 퀴즈 챌린지` |

### MyCodeResponse

이 개념이 내 코드에 나온 가장 최근 위치

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `31` |
| `analysisTitle` | string | 필수 | 분석 제목 (없으면 프로젝트 이름, 둘 다 없으면 "제목 없는 분석") | `studymate` |
| `endLine` | integer(int32) · null 가능 | 필수 | 끝 줄. startLine이 null이면 null | `40` |
| `fileId` | integer(int64) · null 가능 | 필수 | 등장한 파일 ID (파일을 특정하지 못했으면 null) | `412` |
| `filePath` | string · null 가능 | 필수 | 등장한 파일 경로 (fileId가 null이면 null) | `src/main/java/com/studymate/auth/JwtProvider.java` |
| `startLine` | integer(int32) · null 가능 | 필수 | 첫 줄 (1부터). 줄 범위가 그 파일 안일 때만, 아니면 null | `24` |

### MyLearningResponse

내 학습 시각 (학습함이 된 때, 다음 복습)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `learnedAt` | string(date-time) · null 가능 | 필수 | 학습함이 된 마지막 확인 시각. 퀴즈 필요 카드면 문항 마지막 답들 중 가장 늦은 풀이 시각, 아니면 가장 늦은 복습 완료·정답 시각. 학습함이 아니면 null (L-1c) | `2026-12-03T21:15:00+09:00` |
| `nextPlanDate` | string(date) · null 가능 | 필수 | 그 카드의 TODO 복습 날짜 (없으면 null) | `2026-12-21` |
| `nextPlanId` | integer(int64) · null 가능 | 필수 | 그 카드의 TODO 복습 계획 ID (날짜 바꾸기용, 없으면 null) | `88` |

### MyProfileResponse

내 프로필

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `bio` | string · null 가능 | 선택 | 소개. 없으면 null | `AI로 만든 Spring 프로젝트를 공부하고 있어요.` |
| `createdAt` | string(date-time) | 필수 | 가입 시각 | `2026-11-18T10:30:00+09:00` |
| `dailyGoal` | integer(int32) | 필수 | 하루 목표량 (WP-7 G8, 기본 3) | `3` |
| `desiredJob` | string: APP_SW · DB · SECURITY · UI_UX · ARCHITECTURE · TEST · null 가능 | 선택 | 희망 직무 (WP-8). 정하지 않았으면 null | `DB` |
| `email` | string | 필수 | 이메일 | `user@example.com` |
| `id` | integer(int64) | 필수 | 회원 ID | `1` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 학습 수준 | `BEGINNER` |
| `nickname` | string | 필수 | 닉네임 | `코딩초보` |
| `role` | string: USER · ADMIN | 필수 | 권한 | `USER` |
| `targetDate` | string(date) · null 가능 | 선택 | 면접일·목표일 (WP-7 P7). 없으면 null | `2026-12-15` |

### MyQuestionItem

내 문항

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answerIndex` | integer(int32) | 필수 | 정답 위치 (0부터) | `0` |
| `choices` | string[] | 필수 | 선지 (OX 2개, MCQ 4개) | - |
| `explanation` | string · null 가능 | 필수 | 해설 | - |
| `id` | integer(int64) | 필수 | 문항 ID | `4` |
| `question` | string | 필수 | 질문 | - |
| `type` | string | 필수 | 유형 (OX·MCQ) | `OX` |

### MyQuestionListResponse

내 문항 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [MyQuestionItem](#myquestionitem)[] | 필수 | 내 문항 (만든 순, 카드마다 20개까지) | - |

### MyQuestionRequest

내 문항

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answerIndex` | integer(int32) | 필수 | 정답 위치 (0부터) | `1` |
| `choices` | string[] | 필수 | 선지 (OX 2개, MCQ 4개) | - |
| `explanation` | string · null 가능 | 선택 | 해설 (500자까지) (길이 0~500자) | `서명으로 검증하므로 저장하지 않는다.` |
| `question` | string | 필수 | 질문 (5~300자) (길이 0~300자) | `JWT는 서버에 세션을 저장한다.` |
| `type` | string: OX · MCQ | 필수 | 유형 (OX 선지 2, MCQ 선지 4) | `OX` |

### MyRadarResponse

개인 레이더 (본인만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `axes` | [RadarAxisResponse](#radaraxisresponse)[] | 필수 | 영역 순서대로 축 5개 | - |
| `jobRole` | string | 필수 | 요구선을 정한 목표 직무 BACKEND · FRONTEND · FULLSTACK · DATA · UNDECIDED | `BACKEND` |
| `jobRoleLabel` | string | 필수 | 목표 직무 이름 | `백엔드` |
| `participating` | boolean | 필수 | 내 기준 분석이 이 팀 프로젝트에 연결되어 있는지 | `true` |

### MyTeamResponse

내 팀 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `description` | string · null 가능 | 선택 | 소개 | `F-05 분석 결과를 같이 공부합니다` |
| `id` | integer(int64) | 필수 | 팀 ID | `12` |
| `joinedAt` | string(date-time) | 필수 | 내가 가입한 시각 | `2026-11-24T10:00:00+09:00` |
| `memberCount` | integer(int32) | 필수 | 멤버 수 (팀장 포함) | `3` |
| `myRole` | string: OWNER · MEMBER | 필수 | 내 역할 | `OWNER` |
| `name` | string | 필수 | 팀 이름 | `스프링 스터디` |
| `ownerNickname` | string | 필수 | 팀장 닉네임 | `vibecoder` |

### NcsPlanAddRequest

능력단위로 복습 담기

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `planDate` | string(date) · null 가능 | 선택 | 복습할 날짜 (오늘 ~ 오늘+365일). 생략하면 내일 | `2026-12-05` |

### NcsPlanAddResponse

능력단위로 복습 담기 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `added` | [ReviewPlanItemResponse](#reviewplanitemresponse)[] | 필수 | 새로 담은 계획 (내 수준 난이도 먼저, 그 안은 인기순). 최대 5개 | - |
| `remaining` | integer(int32) | 필수 | 담을 수 있었지만 5장 상한으로 남은 카드 수. 다시 보내면 이어서 담는다 | `2` |
| `skippedLearned` | integer(int32) | 필수 | 학습함이라 건너뛴 연결 카드 수 | `1` |
| `skippedPlanned` | integer(int32) | 필수 | TODO가 이미 있거나 그 날짜에 계획이 있어 건너뛴 연결 카드 수 | `1` |

### NcsProgressResponse

능력단위별 내 학습 진척

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 필수 | NCS 능력단위 코드 | `2001020225_23v6` |
| `conceptCount` | integer(int64) | 필수 | 연결된 공개 카드 수 | `24` |
| `learnedCount` | integer(int64) | 필수 | 그중 학습함인 카드 수 | `2` |
| `level` | integer(int32) | 필수 | NCS 수준 1~8 | `3` |
| `name` | string | 필수 | 능력단위 이름 | `화면 구현` |
| `progress` | integer(int32) | 필수 | 진척(%, 정수) = 학습함 ÷ 연결 카드 | `8` |
| `readCount` | integer(int64) | 필수 | 그중 읽음인 카드 수 | `1` |
| `subClass` | string | 필수 | 세분류 | `응용SW엔지니어링` |
| `wrongNoteCount` | integer(int64) | 필수 | 오답 노트에 있는 이 능력단위 카드의 문항 수 | `3` |

### NcsSourceResponse

NCS 능력단위 출처

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `dataset` | string | 필수 | 데이터셋 | `국가기술자격시험_공통 NCS 정보 (공공데이터포털 15150267)` |
| `license` | string | 필수 | 이용 허락 범위 | `이용허락범위 제한 없음` |
| `provider` | string | 필수 | 제공 기관 | `한국산업인력공단` |
| `syncedAt` | string(date-time) | 필수 | 이 능력단위를 받은 시각 (스냅샷 또는 관리자 동기화) | `2026-12-02T16:50:07+09:00` |
| `url` | string | 필수 | 데이터셋 주소 | `https://www.data.go.kr/data/15150267/openapi.do` |

### NcsSyncResponse

NCS 능력단위 동기화 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `created` | integer(int32) | 필수 | 새로 넣은 수 | `0` |
| `fetched` | integer(int32) | 필수 | 받은 능력단위 수 (개발 6종 세분류·구버전 제외로 거른 뒤) | `91` |
| `unchanged` | integer(int32) | 필수 | 그대로인 수 | `89` |
| `updated` | integer(int32) | 필수 | 내용이 바뀐 수 | `2` |

### NcsUnitResponse

NCS 능력단위 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 필수 | NCS 능력단위 코드 | `2001020211_23v6` |
| `conceptCount` | integer(int64) | 필수 | 이 능력단위에 연결된 공개 카드 수 | `38` |
| `definition` | string | 필수 | 능력단위 정의 | `서버프로그램 구현이란 애플리케이션 설계를 기반으로 개발에 필요한 환경을 구성하고 … 구현하는 능력이다.` |
| `largeClass` | string | 필수 | 대분류 | `정보통신` |
| `level` | integer(int32) | 필수 | NCS 수준 1~8 | `5` |
| `middleClass` | string | 필수 | 중분류 | `정보기술` |
| `name` | string | 필수 | 능력단위 이름 | `서버프로그램 구현` |
| `smallClass` | string | 필수 | 소분류 | `정보기술개발` |
| `source` | [NcsSourceResponse](#ncssourceresponse) | 필수 | 출처 | - |
| `subClass` | string | 필수 | 세분류 | `응용SW엔지니어링` |

### NcsUnitSummaryResponse

NCS 능력단위 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 필수 | NCS 능력단위 코드 | `2001020211_23v6` |
| `codeCovered` | boolean | 필수 | 코드로 다루는 단위면 true. 관리·계획·면담·물리 보안처럼 코드 카드로 배우기 어려운 단위는 false (UC-6 C3) | `true` |
| `conceptCount` | integer(int64) | 필수 | 이 능력단위에 연결된 공개 카드 수 | `38` |
| `level` | integer(int32) | 필수 | NCS 수준 1~8 | `5` |
| `name` | string | 필수 | 능력단위 이름 | `서버프로그램 구현` |
| `subClass` | string | 필수 | 세분류 (개발 6종) | `응용SW엔지니어링` |

### NewConcept

이번 버전에서 새로 연결된 개념 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `category` | string | 필수 | 카테고리 | `security` |
| `conceptId` | integer(int64) | 필수 | 카드 ID | `41` |
| `contextNote` | string · null 가능 | 선택 | 그 코드에서 쓰인 방식 | `로그인 성공 시 토큰을 발급한다` |
| `fileId` | integer(int64) · null 가능 | 선택 | 개념이 쓰인 파일 ID | `9012` |
| `lineHint` | string · null 가능 | 선택 | 줄 범위 | `L12-L40` |
| `name` | string | 필수 | 카드 이름 | `JWT` |

### NewsConceptResponse

뉴스에 연결된 개념 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) · null 가능 | 선택 | 이 개념이 나온 내 최근 완료 분석 ID (그 분석 방에서 서랍 카드로 연다). 내 분석에 없으면 null | `12` |
| `id` | integer(int64) | 필수 | 카드 ID | `12` |
| `mine` | boolean | 필수 | 내 분석에 나온 개념인지 | `true` |
| `name` | string | 필수 | 개념 이름 | `JWT 인증` |

### NewsItemResponse

개발 뉴스 한 건 (제목·원문 링크·발췌만, 본문 없음)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concepts` | [NewsConceptResponse](#newsconceptresponse)[] | 필수 | 연결된 공개 개념 카드 (0~3개) | - |
| `excerpt` | string · null 가능 | 선택 | 피드 요약 앞 200자. 없으면 null | - |
| `id` | integer(int64) | 필수 | - | `31` |
| `publishedAt` | string(date-time) · null 가능 | 선택 | 원문 발행 시각. 피드에 없으면 null | `2026-12-21T09:00:00+09:00` |
| `related` | boolean | 필수 | 내 분석 개념과 겹치는 글인지 (겹치면 목록 위쪽) | `true` |
| `source` | string | 필수 | 출처 이름 (Hacker News·기업 기술블로그) | `우아한형제들 기술블로그` |
| `title` | string | 필수 | 제목 | `Spring Boot 4로 올린 이야기` |
| `url` | string | 필수 | 원문 주소 (새 창으로 연다) | `https://techblog.woowahan.com/12345/` |

### Next

지금 할 일 하나

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `kind` | string: TOUR · FILE · CONCEPT · QUIZ · QUIZ_FAILED · INTERVIEW · FLOW_UNIT · DONE | 선택 | 할 일 종류 | `FILE` |
| `name` | string · null 가능 | 선택 | 대상 이름 (파일 경로·카드 이름) | `src/api/study.js` |
| `stage` | string: READ · CHECK · EXPLAIN · INTERVIEW · null 가능 | 선택 | FLOW_UNIT의 처음 안 끝난 단계 | `CHECK` |
| `targetId` | integer(int64) · null 가능 | 선택 | 대상 id (FILE은 파일 id, CONCEPT은 카드 id) | `105` |
| `title` | string · null 가능 | 선택 | FLOW_UNIT의 흐름 이름 | `할 일 추가` |
| `unitId` | integer(int64) · null 가능 | 선택 | FLOW_UNIT의 흐름 ID (UX-8a AC20) | `42` |

### NextConceptResponse

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `analysisTitle` | string | 필수 | 분석 제목 (없으면 프로젝트 이름) | `realworld` |
| `concept` | [ConceptSummaryResponse](#conceptsummaryresponse) | 필수 | 공개 카드 요약 | - |
| `filePath` | string · null 가능 | 선택 | 내 코드 파일 경로 (없으면 null) | `src/main/java/a/ArticleService.java` |
| `lineHint` | string · null 가능 | 선택 | 줄 힌트 (없으면 null) | `L12-L30` |
| `origin` | string: CODE · PREREQ | 필수 | 내 코드 개념(CODE)인지 선수 개념(PREREQ)인지 | `CODE` |
| `stage` | integer(int32) | 필수 | 학습 경로의 단계 | `2` |

### NextReviewResponse

다음 복습

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `count` | integer(int32) | 필수 | 그날 장 수 | `3` |
| `date` | string(date) | 필수 | 복습 날짜 (서울) | `2026-12-22` |

### NotMentioned

자소서에 안 나온 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concepts` | [ConceptRef](#conceptref)[] | 선택 | 관련 카드 | - |
| `path` | string | 선택 | 파일 경로 | - |

### NotificationActorResponse

알림을 일으킨 회원

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 회원 ID | `7` |
| `nickname` | string | 필수 | 지금 닉네임 (탈퇴했으면 마스킹 값 #탈퇴{id}) | `java러버` |

### NotificationResponse

알림 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `actor` | (복합 스키마) | 필수 | 일으킨 회원. 없는 알림(챌린지 달성 등)은 null | - |
| `createdAt` | string(date-time) | 필수 | 알림 시각 | `2026-11-29T14:02:11+09:00` |
| `id` | integer(int64) | 필수 | 알림 ID | `41` |
| `link` | string | 필수 | 누르면 이동할 FE 경로 | `/community/12` |
| `message` | string | 필수 | 문장 (주어 없음. actor가 있으면 FE가 "{닉네임}님이 "를 앞에 붙인다) | `회원님의 글에 댓글을 남겼어요 · Spring 질문` |
| `read` | boolean | 필수 | 읽음 여부 | `false` |
| `type` | string: COMMENT · FOLLOW · CHALLENGE_COMPLETE · REPLY · PEER_QUESTION · PEER_ANSWER · ANALYSIS_DONE · ANALYSIS_FAILED · REVIEW_DUE · WEEKLY_SUMMARY · TEAM_ANALYSIS_SHARED · TEAM_CHALLENGE_CREATED · TEAM_MEMBER_JOINED · TEAM_MEMBER_REMOVED · TEAM_OWNER_CHANGED | 필수 | 알림 종류 (FE는 모르는 종류도 기본 아이콘으로 그린다) | `COMMENT` |

### NotificationSettingResponse

알림 종류별 설정

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `enabled` | boolean | 필수 | 받는지. 기본 true | `true` |
| `type` | string: COMMENT · FOLLOW · CHALLENGE_COMPLETE · REPLY · PEER_QUESTION · PEER_ANSWER · ANALYSIS_DONE · ANALYSIS_FAILED · REVIEW_DUE · WEEKLY_SUMMARY · TEAM_ANALYSIS_SHARED · TEAM_CHALLENGE_CREATED · TEAM_MEMBER_JOINED · TEAM_MEMBER_REMOVED · TEAM_OWNER_CHANGED | 필수 | 알림 종류 | `FOLLOW` |

### NotificationSettingsResponse

알림 종류별 설정 전체

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `settings` | [NotificationSettingResponse](#notificationsettingresponse)[] | 필수 | 모든 알림 종류 | - |

### OnboardingResponse

처음 시작 단계 진행

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analyzed` | boolean | 필수 | 끝난(DONE) 분석이 하나라도 있는지 (지운 것 포함, 실패·진행 중은 세지 않음) | `true` |
| `flowExplained` | boolean | 필수 | 흐름 단원을 하나라도 내 말로 설명해 통과했는지 (FR-1g AC84 첫 여정) | `false` |
| `flowRead` | boolean | 필수 | 흐름 단원을 하나라도 따라 읽었는지 (FR-1g AC84 첫 여정) | `false` |
| `quizzed` | boolean | 필수 | 퀴즈를 한 번이라도 풀었는지 | `false` |
| `reviewDone` | boolean | 필수 | 복습을 하나라도 끝냈는지 (FR-1g AC84 첫 여정 "오늘의 길 복습 하나") | `false` |
| `reviewed` | boolean | 필수 | 복습 계획이 한 번이라도 생겼는지 | `false` |

### Organize

정리: 이 분석의 개념 카드 읽기

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `checked` | integer(int32) | 선택 | 이 분석 개념 중 내가 읽은 카드 수 | `2` |
| `done` | boolean | 선택 | 단계를 마쳤는지 | `false` |
| `goal` | integer(int32) | 선택 | 목표 (최대 5, 연결된 개념이 적으면 그 수) | `5` |
| `linked` | integer(int32) | 선택 | 이 분석에 연결된 개념 수 | `9` |

### OverviewExplanation

수준별 개요

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `layers` | [LayerRole](#layerrole)[] | 필수 | 레이어별 역할 | - |
| `metaphor` | (복합 스키마) | 선택 | 프로젝트를 관통하는 비유 (WP-6 F2). 입문 개요에만 있고 없으면 null | - |
| `readingOrder` | [ReadingStep](#readingstep)[] | 필수 | 처음 읽을 파일 순서 | - |
| `summary` | [ExplanationParagraph](#explanationparagraph) | 필수 | 요약 문단 | - |

### OwnershipFolderResponse

담당 지도 폴더

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `missing` | boolean | 필수 | 기준 분석이 있는 담당자 모두의 기준 분석에 이 폴더 아래 파일이 없음 (기준 분석이 있는 담당자가 없으면 false) | `false` |
| `owners` | [TeamMemberRefResponse](#teammemberrefresponse)[] | 필수 | 이 폴더를 담당으로 고른 멤버 (팀장 → 가입 순) | - |
| `path` | string | 필수 | 폴더 경로 | `backend/team` |
| `understoodBy` | [TeamMemberRefResponse](#teammemberrefresponse)[] | 필수 | 이해한 멤버 가운데 이름이 보이는 멤버 (본인·DETAIL) | - |
| `understoodCount` | integer(int32) · null 가능 | 선택 | 이 폴더를 이해한 멤버 수: 참여를 켠 멤버의 기준 분석 퀴즈 최근 풀이에서 이 폴더 아래 문항 정답률이 60% 이상 (공개 수준 HIDDEN 제외). 보는 사람과 DETAIL 멤버를 뺀 SUMMARY 멤버가 한 명이라 그 멤버가 이해했는지 알 수 있으면 null (#454) | `2` |

### OwnershipMapResponse

담당 지도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `folders` | [OwnershipFolderResponse](#ownershipfolderresponse)[] | 필수 | 모든 멤버 담당 폴더의 합집합, 경로 순 | - |

### OwnershipResponse

저장한 담당 폴더

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `paths` | string[] | 필수 | 담당 폴더 (고른 순서) | - |

### PageResponseAdminChallengeSummaryResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [AdminChallengeSummaryResponse](#adminchallengesummaryresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseAdminConceptSummaryResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [AdminConceptSummaryResponse](#adminconceptsummaryresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseAdminQuizReportResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [AdminQuizReportResponse](#adminquizreportresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseAnalysisSummaryResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [AnalysisSummaryResponse](#analysissummaryresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseChallengeSummaryResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [ChallengeSummaryResponse](#challengesummaryresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseCodeConversationSummary

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [CodeConversationSummary](#codeconversationsummary)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseCodeQuestionResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [CodeQuestionResponse](#codequestionresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseCommunityReportResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [CommunityReportResponse](#communityreportresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseConceptReviewResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [ConceptReviewResponse](#conceptreviewresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseConceptSummaryResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [ConceptSummaryResponse](#conceptsummaryresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseFeedItemResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [FeedItemResponse](#feeditemresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseFollowUserResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [FollowUserResponse](#followuserresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseMyChallengeResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [MyChallengeResponse](#mychallengeresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseNotificationResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [NotificationResponse](#notificationresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponsePersonResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [PersonResponse](#personresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponsePostSummaryResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [PostSummaryResponse](#postsummaryresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponseProjectSummaryResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [ProjectSummaryResponse](#projectsummaryresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### PageResponsePublicAnalysisItemResponse

페이지 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [PublicAnalysisItemResponse](#publicanalysisitemresponse)[] | 선택 | 현재 페이지 항목 | - |
| `page` | integer(int32) | 선택 | 페이지 번호 (1부터) | `1` |
| `size` | integer(int32) | 선택 | 페이지 크기 | `20` |
| `total` | integer(int64) | 선택 | 전체 항목 수 | `134` |

### ParticipationResponse

챌린지 참여 상태

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `joined` | boolean | 필수 | 참여 여부 | `true` |
| `participantCount` | integer(int64) | 필수 | 참여자 수 | `3` |
| `participation` | (복합 스키마) | 필수 | 내 참여·달성도 (참여하지 않았으면 null) | - |

### PeerQuestionCreatedResponse

피어 질문 보내기 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `createdAt` | string(date-time) | 필수 | 보낸 시각 | `2026-12-08T10:00:00+09:00` |
| `id` | integer(int64) | 필수 | 질문 ID | `31` |

### PeerQuestionResponse

피어 질문

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answer` | string · null 가능 | 선택 | 답 (아직 없으면 null) | `동시에 가입하면 10명을 넘을 수 있어서 팀 행을 잠갔어요.` |
| `answeredAt` | string(date-time) · null 가능 | 선택 | 처음 답한 시각 (아직 없으면 null) | `2026-12-08T11:00:00+09:00` |
| `createdAt` | string(date-time) | 필수 | 보낸 시각 | `2026-12-08T10:00:00+09:00` |
| `from` | [TeamMemberRefResponse](#teammemberrefresponse) | 필수 | 보낸 사람 | - |
| `id` | integer(int64) | 필수 | 질문 ID | `31` |
| `path` | string · null 가능 | 선택 | 관련 폴더 | `backend/team` |
| `projectId` | integer(int64) · null 가능 | 선택 | 관련 팀 프로젝트 ID | `12` |
| `question` | string | 필수 | 질문 | `TeamService.leave에서 왜 FOR UPDATE를 썼나요?` |
| `to` | [TeamMemberRefResponse](#teammemberrefresponse) | 필수 | 받은 사람 | - |

### PeopleRecommendationResponse

추천 회원 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [RecommendedPersonResponse](#recommendedpersonresponse)[] | 필수 | 최대 10명 | - |

### PersonResponse

회원 검색 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `bio` | string · null 가능 | 필수 | 소개 | `백엔드 공부 중` |
| `followerCount` | integer(int64) | 필수 | 팔로워 수 | `4` |
| `following` | boolean | 필수 | 내가 팔로우 중인지 | `false` |
| `id` | integer(int64) | 필수 | 회원 ID | `12` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 학습 수준 | `JUNIOR` |
| `nickname` | string | 필수 | 닉네임 | `스프링러버` |

### PhaseProgress

전체 실행 단계별 진행

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `capped` | integer(int32) · null 가능 | 선택 | EXPLAIN만: 상한(파일 수·토큰)에 닿아 해설하지 못한 파일 수 (UX-8a AC19) | `12` |
| `done` | integer(int32) | 필수 | - | `148` |
| `failed` | integer(int32) | 필수 | 요약하지 못한 단위 수 | `0` |
| `phase` | string: DIGEST · MODULE · ROUTE · FLOWS · EXPAND · EMBED · EXPLAIN | 필수 | - | - |
| `status` | string: PENDING · RUNNING · DONE · PARTIAL · SKIPPED | 필수 | - | - |
| `total` | integer(int32) | 필수 | - | `212` |

### PitchContent

소개 스크립트와 기술 선택 이유

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `longScript` | string | 필수 | 2분 소개 (1,500자 이하) | `RealWorld는 Medium 같은 블로그 서비스의 백엔드입니다. …` |
| `shortScript` | string | 필수 | 30초 소개 (400자 이하) | `글을 쓰고 팔로우한 사람의 글을 모아 보는 블로그 서비스의 백엔드를 만들었습니다.` |
| `techChoices` | [PitchTechChoice](#pitchtechchoice)[] | 필수 | 기술 선택 이유 (저장 순서, 2~6개) | - |

### PitchEditedScript

내가 고친 소개 스크립트. AI 원본(content)과 따로 둔다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `editedAt` | string(date-time) | 필수 | 고친 시각 | `2026-12-08T11:02:00+09:00` |
| `longScript` | string | 필수 | 고친 2분 소개 | - |
| `shortScript` | string | 필수 | 고친 30초 소개 | - |

### PitchResponse

프로젝트 소개 자료 (30초·2분 소개, 기술 선택 이유)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `41` |
| `content` | (복합 스키마) | 선택 | 소개 자료. DONE이 아니면 null | - |
| `editedBeforeRegeneration` | boolean | 필수 | 고친 뒤에 AI 원본을 다시 만들었는지 (DONE이고 generatedAt > editedAt) | `false` |
| `editedScript` | (복합 스키마) | 선택 | 내가 고친 30초·2분 소개 (I7). 고친 적이 없거나 되돌렸으면 null | - |
| `errorCode` | string: ANALYSIS_500 · LLM_502 · LLM_503 · null 가능 | 선택 | 실패 사유 코드. FAILED가 아니면 null | `LLM_503` |
| `errorMessage` | string · null 가능 | 선택 | 사용자에게 보여 줄 실패 사유. FAILED가 아니면 null | `AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.` |
| `generatedAt` | string(date-time) · null 가능 | 선택 | 마지막으로 DONE이 된 시각. DONE이 아니면 null | `2026-12-04T15:20:00+09:00` |
| `regenerationsLeft` | integer(int32) | 필수 | 남은 다시 만들기 횟수 (DONE 기준, 최소 0) | `1` |
| `status` | string: NONE · PENDING · DONE · FAILED | 필수 | 생성 상태. NONE은 요청한 적 없음 | `DONE` |

### PitchScriptRequest

내가 고친 소개 스크립트

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `longScript` | string | 필수 | 2분 소개 (1~3,000자) | `할 일 앱은 Spring Boot로 만든 백엔드입니다. …` |
| `shortScript` | string | 필수 | 30초 소개 (1~600자) | `할 일 앱의 등록·조회 API를 만들었습니다.` |

### PitchTechChoice

기술 선택 이유 한 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `alternatives` | string[] | 필수 | 대안 (0~3개) | `["JPA(Hibernate)"]` |
| `concepts` | [InterviewConceptRef](#interviewconceptref)[] | 필수 | 관련 카드 (지금 숨김이 아닌 카드만, 0~2개) | - |
| `evidence` | [InterviewEvidence](#interviewevidence)[] | 필수 | 근거 코드 (1~3곳) | - |
| `name` | string | 필수 | 기술·방식 이름 | `MyBatis` |
| `role` | string | 필수 | 이 코드에서의 역할 | `ArticleReadService가 목록 조회 SQL을 XML로 직접 씁니다.` |
| `tradeoff` | string | 필수 | 포기한 것 | `SQL을 직접 관리해야 합니다.` |

### PostAnalysisAttachment

분석 첨부

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) · null 가능 | 필수 | 분석 ID (볼 수 없으면 null, WP-1 AC22) | `15` |
| `projectName` | string · null 가능 | 필수 | 프로젝트명 (볼 수 없으면 null) | `shop-backend` |
| `title` | string · null 가능 | 필수 | 분석 제목 (볼 수 없거나 제목이 없으면 null) | `쇼핑몰 과제` |
| `viewable` | boolean | 필수 | 요청한 사람이 볼 수 있는지 (삭제되지 않았고, 내 분석이거나 탈퇴하지 않은 회원의 공개 분석) | `true` |

### PostConceptAttachment

개념 카드 첨부

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `category` | string · null 가능 | 필수 | 카테고리 (볼 수 없으면 null) | `security` |
| `difficulty` | string: BEGINNER · JUNIOR · SENIOR · null 가능 | 필수 | 난이도 (볼 수 없으면 null) | `JUNIOR` |
| `id` | integer(int64) | 필수 | 카드 ID | `12` |
| `name` | string · null 가능 | 필수 | 카드 이름 (볼 수 없으면 null) | `JWT` |
| `summary` | string · null 가능 | 필수 | 한 줄 요약 (볼 수 없으면 null) | `서버가 서명한 토큰으로 로그인 상태를 전달하는 방식` |
| `viewable` | boolean | 필수 | 볼 수 있는지 (공개 카드인지) | `true` |

### PostDetailResponse

게시글 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysis` | (복합 스키마) | 필수 | 분석 첨부 | - |
| `authorId` | integer(int64) · null 가능 | 필수 | 작성자 ID (탈퇴한 회원이면 null) | `7` |
| `authorNickname` | string | 필수 | 작성자 현재 닉네임 (탈퇴한 회원이면 "탈퇴한 사용자") | `코딩초보` |
| `boardType` | string: QNA · REVIEW · FREE | 필수 | 게시판 (QNA: 코드 이해 Q&A, REVIEW: 학습 후기, FREE: 자유) | `QNA` |
| `commentCount` | integer(int64) | 필수 | 댓글 수 | `3` |
| `concept` | (복합 스키마) | 필수 | 개념 카드 첨부 | - |
| `content` | string | 필수 | 본문 (글자 그대로. 화면은 HTML로 해석하지 않는다) | `같은 클래스 안에서 메서드를 호출하면 트랜잭션이 안 걸린다는데<br>왜 그런지 모르겠어요.` |
| `createdAt` | string(date-time) | 필수 | 작성 시각 | `2026-11-20T14:02:11+09:00` |
| `id` | integer(int64) | 필수 | 글 ID | `42` |
| `title` | string | 필수 | 제목 | `@Transactional이 안 먹는 이유가 뭔가요?` |
| `updatedAt` | string(date-time) | 필수 | 마지막 수정 시각 (조회수는 바꾸지 않는다) | `2026-11-20T14:02:11+09:00` |
| `viewCount` | integer(int32) | 필수 | 조회수 (상세 조회는 이번 조회를 더한 값) | `43` |

### PostIdResponse

만든 글 ID

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 글 ID | `42` |

### PostRequest

게시글 작성·수정 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) · null 가능 | 선택 | 첨부할 내 분석 ID (공개·DONE이고 삭제되지 않은 내 분석, 비공개는 POST_001). conceptId와 함께 보낼 수 없다 | `15` |
| `boardType` | string: QNA · REVIEW · FREE | 필수 | 게시판 (QNA: 코드 이해 Q&A, REVIEW: 학습 후기, FREE: 자유) | `QNA` |
| `conceptId` | integer(int64) · null 가능 | 선택 | 첨부할 공개 개념 카드 ID. analysisId와 함께 보낼 수 없다 | `12` |
| `content` | string | 필수 | 본문 (앞뒤 공백 제외 1~5000자, 글자 그대로 저장) (길이 0~5000자) | `같은 클래스 안에서 메서드를 호출하면 트랜잭션이 안 걸린다는데<br>왜 그런지 모르겠어요.` |
| `title` | string | 필수 | 제목 (앞뒤 공백 제외 1~100자) (길이 0~100자) | `@Transactional이 안 먹는 이유가 뭔가요?` |

### PostSummaryResponse

게시글 요약 (목록 항목)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `attachmentType` | string: ANALYSIS · CONCEPT · null 가능 | 필수 | 첨부 종류 (볼 수 있는지와 상관없이 알린다). 첨부가 없으면 null | `ANALYSIS` |
| `authorId` | integer(int64) · null 가능 | 필수 | 작성자 ID (탈퇴한 회원이면 null) | `7` |
| `authorNickname` | string | 필수 | 작성자 현재 닉네임 (탈퇴한 회원이면 "탈퇴한 사용자") | `코딩초보` |
| `boardType` | string: QNA · REVIEW · FREE | 필수 | 게시판 (QNA: 코드 이해 Q&A, REVIEW: 학습 후기, FREE: 자유) | `QNA` |
| `commentCount` | integer(int64) | 필수 | 댓글 수 | `3` |
| `createdAt` | string(date-time) | 필수 | 작성 시각 | `2026-11-20T14:02:11+09:00` |
| `id` | integer(int64) | 필수 | 글 ID | `42` |
| `title` | string | 필수 | 제목 | `@Transactional이 안 먹는 이유가 뭔가요?` |
| `viewCount` | integer(int32) | 필수 | 조회수 | `42` |

### PostingMatchResponse

공고 키워드 대조

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `hasPosting` | boolean | 선택 | 공고 본문을 넣었는지 | `true` |
| `keywords` | [CareerKeywordResponse](#careerkeywordresponse)[] | 선택 | 공고에 처음 나온 순서 | - |
| `proven` | integer(int32) | 선택 | 코드로 증명된 키워드 수 | `2` |
| `ready` | integer(int32) | 선택 | 증명됨이거나 공부한 키워드 수 (m) | `5` |
| `total` | integer(int32) | 선택 | 찾은 키워드 수 (n) | `8` |
| `uncovered` | string[] | 선택 | 공고에 나왔지만 아직 개념 카드가 없어 준비도 계산에 넣지 않은 기술 (TR-1 AC4, 공고에 처음 나온 순서, 최대 10개) | `["Kafka","Kubernetes"]` |

### PracticeTasksResponse

실무 수준으로 고쳐 보기 과제 (규칙 기반, 최대 3개)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `tasks` | [Task](#task)[] | 필수 | 과제 (중요한 규칙 먼저, 규칙마다 하나가 원칙. 못 찾으면 빈 배열) | - |

### PrerequisiteItem

선수 개념

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 카드 ID | `12` |
| `learned` | boolean | 필수 | 내가 학습함인지 | `true` |
| `name` | string | 필수 | 이름 | `HTTP 헤더` |

### Previous

기준 분석의 이전 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | - | `41` |
| `summary` | string | 필수 | - | `TodoServiceTest는 생성 검증만 확인합니다.` |

### ProjectAnalysisResponse

프로젝트에 붙은 분석

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `createdAt` | string(date-time) | 필수 | 요청 시각 | `2026-11-28T17:30:00+09:00` |
| `id` | integer(int64) | 필수 | 분석 ID | `128` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 분석 수준 | `BEGINNER` |
| `quizStatus` | string: GENERATING · READY · FAILED · null 가능 | 선택 | 퀴즈 상태. QUIZ 단계 전이면 null | `READY` |
| `status` | string: QUEUED · FETCHING · FILTERING · SELECTING · EXPLAINING · EXTRACTING · QUIZ · DONE · FAILED | 필수 | 진행 상태 | `DONE` |
| `title` | string · null 가능 | 선택 | 분석 제목 | `todo-app` |
| `versionId` | integer(int64) · null 가능 | 선택 | 붙은 버전 ID. 아직 버전이 없는 FETCHING·FAILED 분석은 null | `31` |

### ProjectDetailResponse

프로젝트 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analyses` | [ProjectAnalysisResponse](#projectanalysisresponse)[] | 필수 | 삭제하지 않은 분석 (요청 최신순) | - |
| `createdAt` | string(date-time) | 필수 | 만든 시각 | `2026-11-27T10:00:00+09:00` |
| `id` | integer(int64) | 필수 | 프로젝트 ID | `12` |
| `name` | string | 필수 | 이름 | `todo-app` |
| `sourceRef` | string · null 가능 | 선택 | 분석할 브랜치 (WP-4 AC23). 기본 브랜치·ZIP이면 null | `dev` |
| `sourceSubdir` | string · null 가능 | 선택 | 분석할 하위 폴더 (WP-4 AC23). 전체·ZIP이면 null | `backend` |
| `sourceType` | string: URL · ZIP | 필수 | 입력 종류 | `URL` |
| `sourceUrl` | string · null 가능 | 선택 | 정규화한 저장소 주소. ZIP이면 null | `https://github.com/octo/todo-app` |
| `versions` | [ProjectVersionResponse](#projectversionresponse)[] | 필수 | 버전 (번호 내림차순). 삭제하지 않은 분석이 없는 버전은 빠져 번호가 빌 수 있다 | - |

### ProjectReadiness

프로젝트 하나의 설명 준비도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 그 프로젝트의 가장 최근 분석 ID (면접 질문 기준) | `31` |
| `analysisStatus` | string: QUEUED · FETCHING · FILTERING · SELECTING · EXPLAINING · EXTRACTING · QUIZ · DONE · FAILED | 필수 | 그 분석의 진행 상태 | `DONE` |
| `answeredCount` | integer(int32) | 필수 | 내 답이 하나라도 있는 질문 수 (꼬리 질문 답은 세지 않는다) | `3` |
| `goodCount` | integer(int32) | 필수 | 가장 최근 DONE 피드백 등급이 GOOD인 질문 수 (원래 질문의 답 기준, 꼬리 답 제외) | `1` |
| `projectId` | integer(int64) | 필수 | 프로젝트 ID | `5` |
| `projectName` | string | 필수 | 프로젝트 이름 | `studymate` |
| `questionCount` | integer(int32) | 필수 | 지금 면접 질문 수 (보관한 옛 묶음 제외). 질문을 만들지 않았으면 0 | `12` |

### ProjectSummaryResponse

프로젝트 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 프로젝트 ID | `12` |
| `lastAnalyzedAt` | string(date-time) | 필수 | 마지막 분석 요청 시각 | `2026-11-28T17:30:00+09:00` |
| `latestVersion` | (복합 스키마) | 선택 | 번호가 가장 큰 버전 (삭제하지 않은 분석이 붙은 것). 첫 분석이 아직 FETCHING이거나 실패했으면 null | - |
| `levels` | string: BEGINNER · JUNIOR · SENIOR[] | 필수 | 삭제하지 않은 분석의 수준 (중복 없이 BEGINNER → SENIOR 순) | - |
| `name` | string | 필수 | 이름 | `todo-app` |
| `sourceType` | string: URL · ZIP | 필수 | 입력 종류 | `URL` |
| `sourceUrl` | string · null 가능 | 선택 | 정규화한 저장소 주소. ZIP이면 null | `https://github.com/octo/todo-app` |
| `versionCount` | integer(int32) | 필수 | 삭제하지 않은 분석이 붙은 버전 수 | `2` |

### ProjectVersionResponse

프로젝트 버전

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `commitMessage` | string · null 가능 | 선택 | 커밋 메시지 첫 줄 (200자까지) | `feat: JWT 로그인` |
| `commitSha` | string · null 가능 | 선택 | 커밋 SHA (40자) | `9f2c4e1a7b3d5f60812c9e4a1b2c3d4e5f607182` |
| `committedAt` | string(date-time) · null 가능 | 선택 | 커밋 시각 | `2026-11-28T14:02:11+09:00` |
| `createdAt` | string(date-time) | 필수 | 버전이 생긴 시각 | `2026-11-28T17:30:05+09:00` |
| `id` | integer(int64) | 필수 | 버전 ID | `31` |
| `number` | integer(int32) | 필수 | 버전 번호 (프로젝트 안에서 1부터) | `2` |

### PublicAnalysisItemResponse

공개 분석 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptCount` | integer(int32) | 필수 | 개념 카드 수 | `9` |
| `createdAt` | string(date-time) | 필수 | 분석 요청 시각 (Asia/Seoul) | `2026-12-05T21:10:00+09:00` |
| `id` | integer(int64) | 필수 | 분석 ID | `41` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 설명 수준 | `JUNIOR` |
| `owner` | [PublicAnalysisOwnerResponse](#publicanalysisownerresponse) | 필수 | 주인 | - |
| `projectName` | string | 필수 | 프로젝트 이름 | `spring-boot-realworld` |
| `summary` | string · null 가능 | 필수 | 개요 요약 앞 140자 (넘으면 잘라 … 를 붙인다). 개요가 없으면 null | `RealWorld 명세를 따르는 블로그 플랫폼 백엔드로…` |
| `techStack` | string[] | 필수 | 개요 기술 스택 앞 3개. 없으면 빈 배열 (항목 ~3개) | - |
| `title` | string | 필수 | 제목 (비었으면 프로젝트 이름) | `RealWorld 블로그 백엔드` |

### PublicAnalysisOwnerResponse

공개 분석 주인

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 회원 ID | `7` |
| `nickname` | string | 필수 | 닉네임 | `vibecoder` |

### QaContext

서랍 맥락 (지금 방·고른 파일·줄·노드·흐름 단계·문항·개념)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) · null 가능 | 선택 | 서랍에 연 개념 카드 ID | `15` |
| `endLine` | integer(int32) · null 가능 | 선택 | 고른 줄 끝 (포함) | `60` |
| `fileId` | integer(int64) · null 가능 | 선택 | 지도에서 고른 파일 ID | `4120` |
| `flowUnitId` | integer(int64) · null 가능 | 선택 | 배우기 방 지금 흐름 단원 ID | `12` |
| `hint` | boolean · null 가능 | 선택 | 답 대신 힌트로 되묻기 (UX-18). true면 정답을 바로 말하지 않는다 | - |
| `nodeId` | string · null 가능 | 선택 | 지도 노드 (모듈·층·API) | `module:order` |
| `quizQuestionId` | integer(int64) · null 가능 | 선택 | 배우기 방에서 풀고 있는 문항 ID | `301` |
| `room` | string: OVERVIEW · MAP · LEARN · TALK · null 가능 | 선택 | 지금 방 | - |
| `startLine` | integer(int32) · null 가능 | 선택 | 고른 줄 시작 (1부터) | `42` |
| `stepOrder` | integer(int32) · null 가능 | 선택 | 흐름 단원의 지금 단계 order (1부터) | `2` |

### Question

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `intent` | string | 선택 | - | - |
| `question` | string | 선택 | - | - |
| `sentenceNo` | integer(int32) | 선택 | - | - |

### QuestionHiddenRequest

문항 숨김

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `hidden` | boolean | 필수 | true면 숨기고 false면 다시 보인다 | `true` |

### QuizAnswerRequest

문항 하나의 답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `confident` | boolean · null 가능 | 선택 | 확신해요 체크 (생략하면 false). 확신하고 틀리면 그 카드 복습을 '다시'(내일·단계 0)로, 확신하고 맞히면 '알았음'으로 평가한다 (WP-7 AC5) | `true` |
| `questionId` | integer(int64) | 필수 | 문항 ID | `21` |
| `selectedIndex` | integer(int32) | 필수 | 고른 선택지 위치 (0~3) (범위 0~3) | `0` |

### QuizAttemptDetailResponse

지난 풀이 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `attemptId` | integer(int64) | 필수 | 풀이 ID | `16` |
| `createdAt` | string(date-time) | 필수 | 제출 시각 | `2026-11-29T17:42:05+09:00` |
| `results` | [QuizResultItem](#quizresultitem)[] | 필수 | 문항별 결과 (no 순서) | - |
| `score` | integer(int32) | 필수 | 맞힌 문항 수 | `3` |
| `total` | integer(int32) | 필수 | 문항 수 | `6` |

### QuizAttemptRequest

풀이 제출

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answers` | [QuizAnswerRequest](#quizanswerrequest)[] | 필수 | 문항별 답 (문항마다 한 번씩) (항목 1~개) | - |
| `partial` | boolean · null 가능 | 선택 | 일부 문항만 다시 풀기 (WP-7 AC16). true면 보낸 문항만 채점하고 total은 그 수다. 생략하면 false | `true` |

### QuizAttemptResponse

풀이 채점 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `attemptId` | integer(int64) | 필수 | 풀이 ID | `16` |
| `createdAt` | string(date-time) | 필수 | 제출 시각 | `2026-11-19T17:42:05+09:00` |
| `results` | [QuizResultItem](#quizresultitem)[] | 필수 | 문항별 결과 (no 순서) | - |
| `reviewAdded` | [ReviewAddedItem](#reviewaddeditem)[] | 필수 | 틀린 문항의 공개 개념 중 새로 넣은 복습 계획 (conceptId 오름차순). 없으면 [] | - |
| `score` | integer(int32) | 필수 | 맞힌 문항 수 | `1` |
| `total` | integer(int32) | 필수 | 문항 수 | `2` |

### QuizAttemptSummaryResponse

내 풀이 한 회차 요약

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `attemptId` | integer(int64) | 필수 | 풀이 ID | `31` |
| `createdAt` | string(date-time) | 필수 | 제출 시각 | `2026-11-30T21:14:03+09:00` |
| `score` | integer(int32) | 필수 | 맞힌 문항 수 | `5` |
| `total` | integer(int32) | 필수 | 문항 수 | `6` |

### QuizEvidenceResponse

문항 근거 코드 위치

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endLine` | integer(int32) · null 가능 | 필수 | 인용의 끝 줄. startLine이 null이면 null | `31` |
| `fileId` | integer(int64) | 필수 | 그 분석에서 같은 경로의 파일 ID | `412` |
| `path` | string | 필수 | 근거 파일 경로 | `src/main/java/com/studymate/study/StudyService.java` |
| `quote` | string | 필수 | 근거 인용 (원문 1~5줄, 줄 앞 번호를 뗀 것) | `studyMapper.insert(study);` |
| `startLine` | integer(int32) · null 가능 | 필수 | 원문에서 인용을 찾은 첫 줄 (1부터). 원문에서 못 찾으면 null | `31` |

### QuizMoreRequest

문항 더 만들기 옵션

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `count` | integer(int32) · null 가능 | 선택 | 더 만들 문항 수 3~10 (기본 5) (범위 3~10) | `5` |
| `difficulty` | string: EASY · NORMAL · HARD · null 가능 | 선택 | 난이도 (기본 NORMAL) | `HARD` |

### QuizQuestionResponse

퀴즈 문항 (정답·해설 없음)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `choices` | string[] | 필수 | 선택지 (MCQ·CODE_BLANK 4개, OX 2개) | `["작성자인지 확인한다","slug를 바꾼다","토큰을 새로 발급한다","글을 지우고 다시 만든다"]` |
| `code` | string · null 가능 | 선택 | CODE_BLANK의 코드 조각 (빈칸 ____ 1개). 그 밖에는 null | - |
| `evidence` | (복합 스키마) | 필수 | 근거 코드 위치 (AU-1 AC33, 풀기 전 "이 코드 보기"). 근거가 없거나 경로가 분석에 없거나 분석을 열 수 없으면 null | - |
| `flowUnitId` | integer(int64) · null 가능 | 선택 | 흐름 확인 문항이면 그 흐름 ID (UX-8a). 그 밖에는 null | `42` |
| `id` | integer(int64) | 필수 | 문항 ID | `21` |
| `no` | integer(int32) | 필수 | 문항 번호 (1부터) | `1` |
| `origin` | string: PIPELINE · EXPANDED · FLOW | 필수 | PIPELINE(분석 퀴즈)·EXPANDED(전체 파일에서 더 찾은 문항, AX-1 AC29)·FLOW(흐름 확인 문항, UX-8a) | `PIPELINE` |
| `question` | string | 필수 | 질문 (줄바꿈 포함 가능) | `ArticleApi의 updateArticle()이 수정 전에 하는 일은 무엇인가요?` |
| `stepOrder` | integer(int32) · null 가능 | 선택 | 틀리면 돌아갈 흐름 단계 순서 (UX-8a). 그 밖에는 null | `2` |
| `type` | string: MCQ · OX · CODE_BLANK · PREDICT_NEXT | 필수 | 문항 유형 (WP-7 AC18). OX는 선지 2개, CODE_BLANK는 code의 빈칸 ____에 들어갈 것 | `MCQ` |

### QuizRegenerationResponse

퀴즈 재생성 접수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `mode` | string: APPEND · CREATE | 필수 | APPEND: READY 퀴즈에 문항 덧붙이기, CREATE: 실패한 퀴즈 새로 만들기 (WP-7 AC20) | `APPEND` |
| `quizRegenerationsLeft` | integer(int32) | 필수 | 이번 요청을 뺀 남은 재생성 횟수 (범위 0~) | `2` |
| `quizStatus` | string: GENERATING · READY · FAILED | 필수 | 퀴즈 상태 (접수 직후 항상 GENERATING) | `GENERATING` |

### QuizReportRequest

퀴즈 문항 신고

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `comment` | string · null 가능 | 선택 | 설명 (300자 이내) (길이 0~300자) | `ArticlesApi.createArticle은 ResponseEntity.ok()를 반환합니다.` |
| `reason` | string: WRONG_ANSWER · AMBIGUOUS · NOT_IN_CODE · OTHER | 필수 | 사유: 정답이 틀림 · 정답이 여럿 · 코드에 없는 내용 · 그 밖 | `WRONG_ANSWER` |

### QuizReportResponse

퀴즈 문항 신고

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `comment` | string · null 가능 | 선택 | 설명 | `ResponseEntity.ok()를 반환합니다.` |
| `questionId` | integer(int64) | 필수 | 문항 ID | `412` |
| `reason` | string: WRONG_ANSWER · AMBIGUOUS · NOT_IN_CODE · OTHER | 필수 | 사유 | `WRONG_ANSWER` |
| `reportedAt` | string(date-time) | 필수 | 신고(마지막으로 고친) 시각 | `2026-12-15T10:21:00` |
| `status` | string: OPEN · ACCEPTED · REJECTED | 필수 | 상태 (OPEN = 처리 전) | `OPEN` |

### QuizResponse

분석의 퀴즈

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `7` |
| `hiddenQuestions` | [HiddenQuestionResponse](#hiddenquestionresponse)[] | 필수 | 주인이 숨긴 문항 (주인에게만, 아니면 빈 배열, WP-7 AC19) | - |
| `lastAttempt` | (복합 스키마) | 선택 | 내 가장 최근 풀이. 풀이가 없으면 null | - |
| `owner` | boolean | 필수 | 요청자가 분석 주인인지 (문항 숨김·다시 보이기를 할 수 있다, WP-7 AC19) | `true` |
| `questions` | [QuizQuestionResponse](#quizquestionresponse)[] | 필수 | 문항 5~10개 (no 순서) | - |
| `quizId` | integer(int64) | 필수 | 퀴즈 ID | `3` |

### QuizResultItem

문항별 채점 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answerIndex` | integer(int32) | 필수 | 정답 위치 | `1` |
| `choices` | string[] | 필수 | 선택지 (MCQ·CODE_BLANK 4개, OX 2개) | - |
| `code` | string · null 가능 | 선택 | CODE_BLANK의 코드 조각 (빈칸 ____ 1개). 그 밖에는 null | - |
| `concept` | (복합 스키마) | 선택 | 관련 개념 카드. 없거나 공개되지 않은 카드면 null | - |
| `correct` | boolean | 필수 | 맞혔는지 | `false` |
| `evidence` | (복합 스키마) | 선택 | 문항 근거의 내 코드 위치 (NU-3 AC1). 근거가 없거나 경로가 분석 파일에 없으면 null, 인용을 원문에서 못 찾으면 줄만 null | - |
| `explanation` | string | 필수 | 해설 | `jwtService.getSubFromToken()으로 사용자 id를 꺼내 SecurityContextHolder에 넣습니다.` |
| `flowUnitId` | integer(int64) · null 가능 | 선택 | 흐름 확인 문항이면 그 흐름 ID (UX-8a). 그 밖에는 null | `42` |
| `no` | integer(int32) | 필수 | 문항 번호 | `2` |
| `question` | string | 필수 | 질문 | `JwtTokenFilter가 Authorization 헤더에서 토큰을 꺼낸 뒤 하는 일로 알맞은 것은?` |
| `questionId` | integer(int64) | 필수 | 문항 ID | `22` |
| `review` | (복합 스키마) | 선택 | 이 문항의 복습 처리 (L-1c). 제출 응답에서만 오고, 처리가 없거나 지난 풀이 상세면 null | - |
| `selectedIndex` | integer(int32) | 필수 | 내가 고른 위치 | `3` |
| `stepOrder` | integer(int32) · null 가능 | 선택 | 틀리면 돌아갈 흐름 단계 순서 (UX-8a). 그 밖에는 null | `2` |
| `type` | string: MCQ · OX · CODE_BLANK · PREDICT_NEXT | 필수 | 문항 유형 (WP-7 AC18). OX는 선지 2개, CODE_BLANK는 code의 빈칸 ____에 들어갈 것 | `MCQ` |

### RadarAxisResponse

레이더 축 (영역)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `area` | string: FE · BE · NETWORK · CS · DB | 필수 | 영역 | `BE` |
| `label` | string | 필수 | 영역 이름 | `백엔드` |
| `mine` | integer(int32) · null 가능 | 선택 | 내 이해 비율 0~100. 이 영역에 푼 문항·설명이 없으면 null | `60` |
| `required` | integer(int32) | 필수 | 내 목표 직무의 요구선 0~100 | `80` |
| `total` | integer(int32) | 필수 | 내 전체 수 | `5` |
| `understood` | integer(int32) | 필수 | 내 이해한 수 | `3` |

### Read

읽기: 지도 투어와 읽는 순서 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `done` | boolean | 선택 | 단계를 마쳤는지 | `false` |
| `goal` | integer(int32) | 선택 | 이 단계를 마친 것으로 보는 읽은 파일 수 (최대 3) | `3` |
| `readFileIds` | integer(int64)[] | 선택 | 읽음 표시한 파일 id (읽는 순서 밖 파일 포함) | `[101,105]` |
| `readFiles` | integer(int32) | 선택 | 읽는 순서 파일 중 읽은 수 | `2` |
| `totalFiles` | integer(int32) | 선택 | 읽는 순서 파일 수 | `6` |
| `tourDone` | boolean | 선택 | 코드 지도 따라 읽기를 끝냈는지 | `true` |

### ReadingStep

읽는 순서 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileId` | integer(int64) | 필수 | 파일 ID (analysis_files.id) | `101` |
| `path` | string | 필수 | 파일 경로 | `src/main/java/com/example/todo/TodoController.java` |
| `reason` | string | 필수 | 이 순서로 읽는 이유 (200자 이내) | `어떤 API가 있는지 먼저 봅니다.` |

### RecommendationItemResponse

추천 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concept` | [ConceptSummaryResponse](#conceptsummaryresponse) | 필수 | 카드 요약 | - |
| `reason` | string | 필수 | 추천 이유 한 줄 (100자 이하) | `퀴즈에서 2번 틀렸고 내 분석 코드에도 나온 JWT 인증이에요. 요청마다 사용자를 확인하는 흐름을 다시 보면 좋아요.` |
| `reasonSource` | string: AI · RULE | 필수 | 추천 이유 출처 | `AI` |
| `score` | integer(int32) | 필수 | 추천 점수 (min(오답,3)×3 + 내 코드 2 + 찜한 분야 1 + 수준 적합도) | `10` |
| `signals` | [RecommendationSignals](#recommendationsignals) | 필수 | 점수의 근거 신호 | - |

### RecommendationListResponse

맞춤 추천 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `aiPending` | boolean | 필수 | AI 이유를 아직 만드는 중인지 (WP-4 AC1·AC2). true면 RULE 이유로 먼저 답한 것이고, 화면은 20초 뒤 한 번만 다시 불러 이유를 바꾼다. 하루 한도·실패 유예·비상 스위치로 부르지 않았으면 false | `false` |
| `items` | [RecommendationItemResponse](#recommendationitemresponse)[] | 필수 | 추천 카드 (점수 → 찜 수 → 평점 → id 순, 최대 size개) | - |

### RecommendationSignals

추천 신호

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `inMyCode` | boolean | 필수 | 삭제되지 않은 내 분석에 이 카드가 나왔는지 | `true` |
| `levelFit` | integer(int32): -1 · 0 · 1 | 필수 | 회원 수준과 카드 난이도의 적합도 (같음 1, 한 단계 차이 0, 두 단계 차이 -1) | `1` |
| `wishedCategory` | boolean | 필수 | 내가 찜한 카드 중 같은 카테고리가 있는지 | `false` |
| `wrongCount` | integer(int32) | 필수 | 오답 노트에 있는(마지막 답이 틀린) 이 카드의 문항 수 (L-1c. 상한 없는 실제 개수, 점수에는 3까지만 넣는다) | `2` |

### RecommendationVia

추천 이유가 된 내 팔로잉

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 회원 ID | `12` |
| `nickname` | string | 필수 | 닉네임 | `스프링러버` |

### RecommendedPersonResponse

추천 회원

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `bio` | string · null 가능 | 필수 | 소개 | `왜이코드 운영` |
| `followerCount` | integer(int64) | 필수 | 팔로워 수 | `7` |
| `following` | boolean | 필수 | 내가 팔로우 중인지 (추천은 늘 false) | `false` |
| `id` | integer(int64) | 필수 | 회원 ID | `31` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 학습 수준 | `SENIOR` |
| `mutualCount` | integer(int64) | 필수 | 이 사람을 팔로우하는 내 팔로잉 수 (POPULAR면 0) | `2` |
| `nickname` | string | 필수 | 닉네임 | `자바고수` |
| `reason` | string: FOLLOWED_BY_FOLLOWING · POPULAR | 필수 | 추천 이유. FOLLOWED_BY_FOLLOWING = 내가 팔로우한 사람이 팔로우함, POPULAR = 팔로워가 많음 | `FOLLOWED_BY_FOLLOWING` |
| `via` | (복합 스키마) | 필수 | 이 사람을 팔로우하는 내 팔로잉 중 닉네임 순 첫 사람 (POPULAR면 null) | - |

### ReportCounts

이유별 신고 수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `CODE_MISMATCH` | integer(int64) | 필수 | 코드와 달라요 | `2` |
| `HARD_TO_UNDERSTAND` | integer(int64) | 필수 | 이해가 안 돼요 | `1` |
| `LEVEL_MISMATCH` | integer(int64) | 필수 | 수준이 안 맞아요 | `3` |

### Result

카드 하나의 담기 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `action` | string: ADDED · ALREADY_PLANNED · NOT_PUBLISHED | 필수 | ADDED 새로 담음, ALREADY_PLANNED 이미 복습에 있음, NOT_PUBLISHED 공개 카드가 아님 | `ADDED` |
| `conceptId` | integer(int64) | 필수 | 카드 ID | `31` |
| `planDate` | string(date) · null 가능 | 필수 | 담은 날짜 또는 이미 있던 TODO 날짜. NOT_PUBLISHED면 null | `2026-12-08` |

### ReviewAddedItem

새로 추가한 복습 계획

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 필수 | 개념 카드 ID | `57` |
| `planDate` | string(date) | 필수 | 복습 날짜 (제출 다음 날, Asia/Seoul) | `2026-11-20` |

### ReviewCardResponse

오늘 복습 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `body` | string · null 가능 | 필수 | 본문 Markdown (내 수준, 없으면 공통). 내 수준 본문이면 공통 본문 '## 주의' 중 빠진 항목을 '## 놓치기 쉬운 점'으로 붙인다 | - |
| `category` | string | 필수 | 카테고리 | `security` |
| `difficulty` | string | 필수 | 난이도 | `JUNIOR` |
| `exampleCode` | string · null 가능 | 필수 | 예제 코드 | - |
| `id` | integer(int64) | 필수 | 카드 ID | `57` |
| `name` | string | 필수 | 이름 | `JWT` |
| `summary` | string | 필수 | 요약 (내 수준, 없으면 공통) | - |

### ReviewGradeRequest

복습 평가 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `grade` | string: AGAIN · HARD · GOOD · EASY | 필수 | 평가 (AGAIN 다시 1일 · HARD 어려움 간격 유지 · GOOD 알았음 다음 단계 · EASY 쉬움 두 단계) | `GOOD` |

### ReviewGradeResponse

복습 평가 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `nextPlan` | (복합 스키마) | 필수 | 평가로 생긴 다음 회차 TODO. 되돌리기 응답이면 null | - |
| `plan` | [ReviewPlanItemResponse](#reviewplanitemresponse) | 필수 | 평가한(되돌린) 계획 | - |

### ReviewOutcome

이 문항의 복습 처리. 처리가 없으면(맞혔는데 완료할 TODO가 없음, 지난 풀이 상세) 필드 자체가 null

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `action` | string: ADDED · ALREADY_PLANNED · CARD_PENDING · NO_CARD · COMPLETED · RESET · RECHECK | 필수 | ADDED 복습에 새로 넣음, ALREADY_PLANNED 이미 TODO가 있음, CARD_PENDING 검수 중 카드라 넣었고 공개되면 보임, NO_CARD 카드가 없거나 숨김이라 넣지 않음, COMPLETED 정답으로 학습함이 되어 TODO를 완료함, RESET 확신하고 틀려 그 카드 TODO를 내일·단계 0으로 당김(WP-7), RECHECK 학습함이 됐지만 같은 날 그 개념을 틀린 적이 있어 TODO를 끝내지 않고 내일(빈 날)로 옮김(#464) | `ADDED` |
| `grade` | string: AGAIN · HARD · GOOD · EASY · null 가능 | 필수 | COMPLETED일 때 복습 평가 (확신하고 맞히면 GOOD, 아니면 HARD, WP-7 AC5). 아니면 null | `GOOD` |
| `nextPlanDate` | string(date) · null 가능 | 필수 | COMPLETED일 때 평가로 생긴 다음 복습 날짜 (WP-7 AC5). 아니면 null | `2026-11-23` |
| `planDate` | string(date) · null 가능 | 필수 | 관련 복습 계획 날짜 (Asia/Seoul). RECHECK면 옮긴 날짜. NO_CARD면 null | `2026-11-20` |

### ReviewPlanBulkRequest

복습 여러 장 담기

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptIds` | integer(int64)[] | 필수 | 담을 카드 ID (1~50개, 중복은 한 번만) (항목 1~50개) | - |

### ReviewPlanBulkResponse

복습 여러 장 담기 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `results` | [Result](#result)[] | 필수 | 카드별 결과 (요청 순서) | - |

### ReviewPlanCreateRequest

복습 계획 직접 추가

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 필수 | 카드 ID | `12` |
| `planDate` | string(date) · null 가능 | 선택 | 복습할 날짜 (오늘 ~ 오늘+365일). 생략하면 내일 | `2026-11-21` |

### ReviewPlanItemResponse

복습 계획 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concept` | [ConceptSummaryResponse](#conceptsummaryresponse) | 필수 | 카드 요약 | - |
| `doneAt` | string(date-time) · null 가능 | 필수 | 완료 시각 (DONE일 때만, 아니면 null) | `2026-11-20T10:00:00+09:00` |
| `doneVia` | string: CHECK · QUIZ · null 가능 | 필수 | 어떻게 완료했는지 (CHECK 체크, QUIZ 퀴즈로 학습함: 정답으로 자동 완료했거나 체크한 카드가 퀴즈로 학습함이 됨). TODO면 null (L-1c) | `CHECK` |
| `grade` | string: AGAIN · HARD · GOOD · EASY · null 가능 | 필수 | 복습 평가 (평가로 완료했을 때만, WP-7). 체크·퀴즈 완료 전 계획이면 null | `GOOD` |
| `id` | integer(int64) | 필수 | 계획 ID | `31` |
| `myLearning` | [MyLearningResponse](#mylearningresponse) | 필수 | 그 카드의 내 학습 시각 (학습함이 된 때, TODO 복습 날짜, WP-7 AC8) | - |
| `planDate` | string(date) | 필수 | 복습할 날짜 | `2026-11-21` |
| `quizRequired` | boolean | 필수 | 그 카드의 문항이 지금 열 수 있는 퀴즈에 있는지. true면 체크만으로는 "읽음"이고 퀴즈를 맞혀야 학습함이다 (L-1c) | `true` |
| `reason` | string: WRONG · WISH · MANUAL · INTERVIEW · NCS | 필수 | 추가된 이유 (WRONG 퀴즈 오답, WISH 찜, MANUAL 직접 추가, INTERVIEW 면접 피드백, NCS 능력단위로 담기) | `WRONG` |
| `status` | string: TODO · DONE | 필수 | 상태 (TODO 할 일, DONE 완료) | `TODO` |
| `step` | integer(int32) | 필수 | 간격 단계 0~4 (1·3·7·14·30일, WP-7) | `2` |

### ReviewPlanListResponse

복습 계획 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `from` | string(date) | 필수 | 기간 시작 (포함) | `2026-11-20` |
| `items` | [ReviewPlanItemResponse](#reviewplanitemresponse)[] | 필수 | 기간 안의 계획 (TODO·DONE, 날짜·id 오름차순) | - |
| `overdue` | [ReviewPlanItemResponse](#reviewplanitemresponse)[] | 필수 | 밀린 복습: 오늘 이전 날짜의 TODO (기간과 무관, 날짜·id 오름차순) | - |
| `to` | string(date) | 필수 | 기간 끝 (포함) | `2026-11-26` |
| `today` | string(date) | 필수 | 오늘 (서비스 시계, Asia/Seoul) | `2026-11-20` |

### ReviewPlanStatusRequest

복습 계획 상태 변경 또는 날짜 바꾸기 (status·planDate 중 하나만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `planDate` | string(date) · null 가능 | 선택 | TODO 계획의 새 날짜 (오늘 ~ 오늘+365일, WP-7 AC7). status와 함께 보내지 않는다 | `2026-12-10` |
| `status` | string: TODO · DONE · null 가능 | 선택 | 바꿀 상태 (TODO 되돌림, DONE 완료). planDate와 함께 보내지 않는다 | `DONE` |

### Route

엔드포인트 하나의 요청 경로

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `grounded` | boolean | 필수 | 모든 단계 문장 속 이름을 코드에서 찾았는가 | `true` |
| `method` | string | 필수 | - | `POST` |
| `path` | string | 필수 | - | `/api/todos` |
| `steps` | [RouteStep](#routestep)[] | 필수 | FE 호출 → 컨트롤러 → 서비스 → 매퍼 → XML 순 단계 (코드로 이은 것만) | - |

### RouteStep

요청 경로 단계

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endLine` | integer(int32) · null 가능 | 선택 | 근거 줄 끝 | `38` |
| `fileId` | integer(int64) | 필수 | 파일 ID | `101` |
| `grounded` | boolean | 필수 | 문장 속 이름을 코드에서 모두 찾았는가. false면 "추정" | `true` |
| `layer` | string | 필수 | 파일 layer (vue·js·controller·service·mapper, 엔티티는 domain). 서버에서 도는 JS·TS 함수는 server | `controller` |
| `order` | integer(int32) | 필수 | 순서 (1부터) | `1` |
| `path` | string | 필수 | 파일 경로 | `backend/src/main/java/com/example/todo/web/TodoController.java` |
| `sentence` | string · null 가능 | 선택 | AI가 쓴 단계 문장. 단계가 하나뿐이거나 아직 없으면 null | ``TodoController.create()`가 본문을 검증하고 서비스로 넘깁니다.` |
| `startLine` | integer(int32) · null 가능 | 선택 | 근거 줄 시작 (1부터) | `30` |
| `symbol` | string · null 가능 | 선택 | 단계 메서드·함수 이름 | `create` |
| `table` | (복합 스키마) | 선택 | JPA 엔티티 단계면 그 테이블 (AS-1 AC4). 다른 단계는 null | - |

### RoutesResponse

모든 요청 경로

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `routes` | [Route](#route)[] | 필수 | 엔드포인트별 경로 (없으면 빈 배열) | - |
| `status` | string: OFF · PENDING · RUNNING · DONE · PARTIAL · SKIPPED · FAILED | 필수 | 요청 경로 단계 상태. OFF는 모든 파일 해설을 끈 분석, SKIPPED는 찾은 API가 없거나 단계를 끔 | `DONE` |

### SampleQuizQuestion

샘플 퀴즈 문항

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answerIndex` | integer(int32) | 필수 | 정답 선택지 번호 (0부터) | `0` |
| `choices` | string[] | 필수 | 선택지 (OX 2개, 그 밖에는 4개) | - |
| `code` | string · null 가능 | 선택 | CODE_BLANK의 코드 조각 (빈칸 ____ 1개), PREDICT_NEXT의 지금 코드. 그 밖에는 null | - |
| `conceptId` | integer(int64) · null 가능 | 선택 | 연결된 개념 카드 ID. 카드가 지워졌으면 null | `31` |
| `explanation` | string · null 가능 | 선택 | 해설 | `MyBatis는 namespace + id로 매퍼 인터페이스 메서드와 연결합니다.` |
| `id` | integer(int64) | 필수 | 문항 ID | `301` |
| `question` | string | 필수 | 질문 | `CityMapper.xml의 <select id="findByState">는 어느 메서드와 연결되나요?` |
| `type` | string: MCQ · OX · CODE_BLANK · PREDICT_NEXT | 필수 | 문항 유형 (WP-7 AC18). OX는 선지 2개, CODE_BLANK는 code의 빈칸 ____에 들어갈 것 | `MCQ` |

### SampleQuizResponse

샘플 퀴즈 (정답 포함, 화면에서 채점)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `7` |
| `questions` | [SampleQuizQuestion](#samplequizquestion)[] | 필수 | 문항 (id 순, unitId를 주면 단계 순) | - |

### SampleResponse

샘플 체험 분석

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `7` |
| `conceptCount` | integer(int32) | 필수 | 연결된 개념 카드 수 | `9` |
| `fileCount` | integer(int32) | 필수 | 선별 파일 수 | `24` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 설명 수준 | `BEGINNER` |
| `projectName` | string | 필수 | 프로젝트 이름 | `spring-boot-starter` |
| `quizQuestionCount` | integer(int32) | 필수 | 퀴즈 문항 수 (퀴즈가 없으면 0) | `5` |
| `title` | string | 필수 | 분석 제목 | `spring-boot-starter (MyBatis 샘플)` |

### SaveAuthorsRequest

만든 사람 저장 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `files` | [SaveFileAuthorsRequest](#savefileauthorsrequest)[] | 필수 | 파일 1~30개 | - |

### SaveFileAuthorsRequest

파일 하나의 만든 사람

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `path` | string | 필수 | - | `backend/src/main/java/com/demo/auth/AuthController.java` |
| `userIds` | integer(int64)[] | 필수 | 만든 팀원 ID (0~10명). 비우면 이 파일의 지정을 지운다 | - |

### SelfExplanationAcceptedResponse

설명 피드백 접수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 선택 | 설명 ID | `9` |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 (접수 직후 PENDING) | `PENDING` |

### SelfExplanationListResponse

그 카드의 내 설명 목록

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [SelfExplanationResponse](#selfexplanationresponse)[] | 선택 | 최근 요청 순, 최대 5개 | - |

### SelfExplanationRequest

내 말로 설명하기 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `text` | string | 선택 | 카드 개념을 내 말로 쓴 설명 (앞뒤 공백을 뺀 30~1000자) | `JWT는 서버가 세션을 저장하지 않고 토큰의 서명으로 요청한 사람을 확인하는 방식이다.` |

### SelfExplanationResponse

내 말로 설명하기 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 선택 | 카드 ID | `57` |
| `errorCode` | string · null 가능 | 선택 | 실패 코드 (FAILED일 때만) | `LLM_502` |
| `id` | integer(int64) | 선택 | 설명 ID | `9` |
| `requestedAt` | string(date-time) | 선택 | 요청 시각 | `2026-12-07T10:01:00+09:00` |
| `result` | (복합 스키마) | 선택 | 결과 (DONE일 때만) | - |
| `status` | string: PENDING · DONE · FAILED | 선택 | 처리 상태 | `DONE` |
| `text` | string | 선택 | 내 글 | - |

### SelfExplanationResult

설명 피드백 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `covered` | string[] | 선택 | 내 글이 맞게 짚은 점 (0~5개) | `["서버가 상태를 저장하지 않는다"]` |
| `feedback` | string | 선택 | 한두 문장 피드백 (200자 이하) | `서명을 어떻게 확인하는지도 써 보세요.` |
| `incorrect` | string[] | 선택 | 틀린 설명 (0~5개) | `[]` |
| `missing` | string[] | 선택 | 빠진 핵심 (0~5개) | `["서명 검증"]` |
| `suggestedGrade` | string: AGAIN · HARD · GOOD · EASY | 선택 | 제안하는 복습 평가 (강조만 하고 누르지 않는다) | `HARD` |

### SentenceView

문장 하나의 판정

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `claim` | string | 선택 | AI가 줄인 주장 요약 (40자 이내) | `게시판 댓글 기능 담당` |
| `concepts` | [ConceptRef](#conceptref)[] | 선택 | 관련 카드 0~3개 | - |
| `evidence` | [InterviewEvidence](#interviewevidence)[] | 선택 | 근거 코드 0~3곳 | - |
| `label` | string: CONFIRMED · PARTIAL · NOT_FOUND · NOT_CODE | 선택 | 라벨 | `PARTIAL` |
| `no` | integer(int32) | 선택 | 문장 번호 (1부터) | `1` |
| `text` | string · null 가능 | 선택 | 나눈 문장 원문 (원문을 저장했을 때만) | - |
| `warning` | (복합 스키마) | 선택 | 과장 경고 (L3) | - |

### ShareDetailRequest

자세히 공유 설정

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `enabled` | boolean | 필수 | true면 팀원별 비교에 내 값이 보인다 (공개 수준 DETAIL). false면 합계만(SUMMARY, 숨김이면 그대로) | `true` |

### ShareDetailResponse

자세히 공유 설정 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `enabled` | boolean | 필수 | - | `true` |
| `shareLevel` | string: DETAIL · SUMMARY · HIDDEN | 필수 | 바뀐 팀 공개 수준 DETAIL · SUMMARY · HIDDEN | `DETAIL` |

### ShareLevelRequest

팀 공개 수준 변경 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `shareLevel` | string: DETAIL · SUMMARY · HIDDEN | 필수 | DETAIL(자세히: 내 점수가 팀원에게 보임) · SUMMARY(합계만: 팀 합계에만 들어감) · HIDDEN(숨김: 합계에서도 빠짐) | `SUMMARY` |

### ShareLevelResponse

내 팀 공개 수준

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `shareLevel` | string: DETAIL · SUMMARY · HIDDEN | 필수 | DETAIL · SUMMARY · HIDDEN | `SUMMARY` |

### ShareLinkCreatedResponse

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `expiresAt` | string(date-time) | 필수 | 만료 시각 | `2026-12-12T14:00:00+09:00` |
| `id` | integer(int64) | 필수 | 링크 id | `12` |
| `token` | string | 필수 | 토큰 원문 (43자 base64url). 이 응답에서만 주고 서버는 해시만 저장한다. 링크는 {origin}/shared#{token} | `q3Zx0hW9mY4c1tP8aLk2sV7nB5dR6fJ0uE3iO9wQxYz` |

### ShareLinkCurrentResponse

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 id | `42` |
| `expiresAt` | string(date-time) | 필수 | 링크 만료 시각 | `2026-12-12T14:00:00+09:00` |

### ShareLinkResponse

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `createdAt` | string(date-time) | 필수 | 만든 시각 | `2026-12-05T14:00:00+09:00` |
| `expiresAt` | string(date-time) | 필수 | 만료 시각 | `2026-12-12T14:00:00+09:00` |
| `id` | integer(int64) | 필수 | 링크 id | `12` |
| `status` | string: ACTIVE · EXPIRED · REVOKED | 필수 | ACTIVE(열림)·EXPIRED(만료)·REVOKED(취소) | `ACTIVE` |

### ShareTeamAnalysisRequest

팀에 분석 공유 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 공유할 내 분석 ID (DONE, 퀴즈 있음) (범위 1~) | `42` |
| `openContent` | boolean · null 가능 | 선택 | 설명·개념·선별 파일도 팀원이 읽게 하기 (기본 false). 켜면 비공개 분석이어도 지금 팀원이 공개 분석과 같은 범위로 읽는다 | `false` |

### SharedByResponse

공유한 사람

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `nickname` | string | 필수 | 닉네임 | `vibecoder` |
| `userId` | integer(int64) | 필수 | 회원 ID | `3` |

### SignupInviteRequest

가입 초대 코드 만들기 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `label` | string | 필수 | 이름표 1~50자 (어디에 나눠 준 코드인지) (길이 0~50자) | `12/24 발표 청중` |
| `maxUses` | integer(int32) | 필수 | 최대 사용 수 1~500 (범위 1~500) | `50` |
| `validDays` | integer(int32) | 필수 | 유효 일수 1~30. 오늘 + 이 일수 날짜의 23:59:59(서울)까지 쓸 수 있다 (범위 1~30) | `14` |

### SignupInviteResponse

가입 초대 코드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string · null 가능 | 선택 | 원문 코드. 만들 때 한 번만 주고 서버에는 해시만 남는다. 목록에서는 null | `K7QM-X4RT-9PWA` |
| `createdAt` | string(date-time) | 필수 | 만든 시각 | `2026-12-12T10:00:00+09:00` |
| `expiresAt` | string(date-time) | 필수 | 이 시각까지 쓸 수 있다 | `2026-12-26T23:59:59+09:00` |
| `id` | integer(int64) | 필수 | 초대 코드 ID | `3` |
| `label` | string | 필수 | 이름표 | `12/24 발표 청중` |
| `maxUses` | integer(int32) | 필수 | 최대 사용 수 | `50` |
| `revoked` | boolean | 필수 | 취소했는지 | `false` |
| `usedCount` | integer(int32) | 필수 | 가입에 쓴 수 | `0` |

### SignupOptionsResponse

가입 화면 설정

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `inviteRequired` | boolean | 필수 | 가입에 초대 코드가 필요한지 | `true` |
| `termsVersion` | string | 필수 | 지금 고지 버전. 가입 요청의 termsVersion으로 그대로 보낸다 | `2026-12-07` |

### SignupRequest

회원가입 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `ageOver14` | boolean | 필수 | 만 14세 이상 확인. true여야 한다 | `true` |
| `agreeTerms` | boolean | 필수 | 이용 안내·개인정보 처리 방침(/terms) 동의. true여야 한다 | `true` |
| `email` | string(email) | 필수 | 이메일 (앞뒤 공백 제거, 소문자로 저장) (길이 0~255자) | `user@example.com` |
| `inviteCode` | string · null 가능 | 선택 | 가입 초대 코드 (WP-3). 대소문자·-·공백은 무시한다. signup-options.inviteRequired가 false면 보내지 않아도 되고 보내도 무시한다 | `K7QM-X4RT-9PWA` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 학습 수준 | `BEGINNER` |
| `nickname` | string | 필수 | 닉네임. 2~20자의 한글·영문·숫자·_ | `코딩초보` |
| `password` | string | 필수 | 비밀번호. 8~64자의 ASCII 영문·숫자·특수문자(공백 포함), 영문과 숫자를 각각 1자 이상 | `vibe1234` |
| `termsVersion` | string | 필수 | 동의한 고지 버전 (signup-options.termsVersion). 서버 버전과 다르면 400 (길이 0~20자) | `2026-12-07` |

### SignupResponse

회원가입 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 가입한 회원 ID | `1` |

### Solve

풀기: 이 분석 퀴즈

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answered` | integer(int32) | 선택 | 한 번이라도 답한 문항 수 | `3` |
| `available` | boolean | 선택 | 이 화면에서 퀴즈를 풀 수 있는 사람인지 (분석 주인). 아니면 단계를 마친 것으로 본다 | `true` |
| `done` | boolean | 선택 | 단계를 마쳤는지 | `false` |
| `failed` | boolean | 선택 | 퀴즈 생성이 실패해 문항이 없는지 (TR-1 AC5, 주인만). 참이면 풀기를 끝난 것으로 보지 않는다 | `false` |
| `retryLeft` | integer(int32) | 선택 | 실패한 퀴즈를 다시 만들 수 있는 남은 횟수 (실패가 아니면 0) | `0` |
| `submitted` | boolean | 선택 | 전체 문항을 제출한 적이 있는지 | `false` |
| `total` | integer(int32) | 선택 | 숨기지 않은 문항 수 (퀴즈 없으면 0) | `8` |

### Speak

말하기: 면접 질문 답 (분석 주인만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `answered` | integer(int32) | 선택 | 답을 쓴 질문 수 | `1` |
| `available` | boolean | 선택 | 면접 질문을 쓸 수 있는 사람인지 (분석 주인) | `true` |
| `done` | boolean | 선택 | 단계를 마쳤는지 | `false` |
| `goal` | integer(int32) | 선택 | 목표 (최대 3) | `3` |
| `questions` | integer(int32) | 선택 | 지금 묶음의 면접 질문 수 (없으면 0) | `10` |

### StackDepth

스택별 읽은 깊이

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `depth` | string: FLOW · ROUTE · STRUCTURE · NOT_READ | 필수 | FLOW 요청 흐름이 이 파일들을 지나감, ROUTE API까지 찾음, STRUCTURE 파일 구조만 읽음, NOT_READ 지원하지 않아 읽지 않음 | `FLOW` |
| `files` | integer(int32) | 필수 | 파일 수 (설정·테스트 파일 제외) | `24` |
| `name` | string | 필수 | 언어·형식 이름 | `Java` |
| `reached` | integer(int32) | 필수 | 그 깊이까지 닿은 파일 수. STRUCTURE면 files와 같고 NOT_READ면 0 | `8` |

### StarView

STAR 뼈대. 행동·결과는 직접 쓴다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `action` | string · null 가능 | 선택 | 행동 (A). 늘 null | - |
| `materialNo` | integer(int32) | 선택 | 소재 번호 | `1` |
| `result` | string · null 가능 | 선택 | 결과 (R). 늘 null | - |
| `situation` | string | 선택 | 상황 (S) | - |
| `task` | string | 선택 | 과제 (T) | - |

### StrengthView

자소서에 없는 강점

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concepts` | [ConceptRef](#conceptref)[] | 선택 | 관련 카드 | - |
| `detail` | string | 선택 | 설명 | `작성자만 지울 수 있게 서비스에서 확인합니다.` |
| `evidence` | [InterviewEvidence](#interviewevidence)[] | 선택 | 근거 코드 | - |
| `title` | string | 선택 | 제목 | `댓글 삭제 권한 검사` |

### StructureEdge

파일 사이 연결 (코드에서 확정한 것만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `from` | integer(int64) | 필수 | 부르는 파일 ID | `101` |
| `grade` | string: CODE · AI | 필수 | 근거 등급 (WP-5 AC4). 구조 간선은 모두 코드에서 확정해 언제나 CODE | `CODE` |
| `line` | integer(int32) | 필수 | 근거가 처음 나온 from 파일의 줄 번호 (1부터) | `18` |
| `to` | integer(int64) | 필수 | 불리는 파일 ID | `102` |
| `type` | string: IMPORT · MYBATIS · HTTP | 필수 | 연결 종류 | `IMPORT` |

### StructureNode

분석 파일 (scope=all이면 선별 밖 파일도)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileId` | integer(int64) | 필수 | 파일 ID | `101` |
| `layer` | string: controller · service · mapper · vue · js · config · domain · other · test · migration · deploy · doc | 필수 | 레이어 (analysis_files.layer 소문자). test·migration·deploy·doc은 scope=all의 선별 밖 파일에서만 온다 (WP-5 AC15) | `controller` |
| `name` | string | 필수 | 파일 이름 | `TodoController.java` |
| `path` | string | 필수 | 저장소 기준 경로 | `src/main/java/com/example/todo/TodoController.java` |
| `role` | string · null 가능 | 선택 | 한 줄 역할 (F-06). 없으면 null | `할 일 API 요청을 받아 서비스로 넘깁니다` |
| `selected` | boolean | 필수 | 선별(설명 대상) 파일인가 (WP-5 AC15). scope=all에서만 false가 온다 | `true` |
| `summary` | string · null 가능 | 선택 | 파일 설명 요약 (F-06 summary, WP-5 AC4). 설명이 없으면 null | `할 일 목록·생성·삭제 API를 받습니다. 검증은 @Valid로 합니다.` |
| `tags` | string[] | 필수 | 층 태그 자리 (WP-5 AC4, 학습설계 10.1절). 지금은 언제나 빈 배열 | `[]` |

### SuggestedFlowUnitResponse

추천 흐름 단원

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | - | `41` |
| `flowUnitId` | integer(int64) | 필수 | - | `5` |
| `title` | string | 필수 | - | `로그인` |

### Summary

개수 요약 (파일 수는 인덱스 전체 기준, 설명 수는 선별 파일 기준)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `added` | integer(int32) | 필수 | 새 파일 수 | `3` |
| `modified` | integer(int32) | 필수 | 바뀐 파일 수 | `2` |
| `newExplanations` | integer(int32) | 필수 | 이번에 새로 만든 설명 수 | `5` |
| `removed` | integer(int32) | 필수 | 지워진 파일 수 | `1` |
| `reusedExplanations` | integer(int32) | 필수 | 기준 분석에서 이어받은 설명 수 | `25` |
| `unchanged` | integer(int32) | 필수 | 안 바뀐 파일 수 | `112` |

### SwitchStats

수준 전환 방향

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `count` | integer(int64) | 필수 | DONE 작업 수 | `4` |
| `from` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 원래 수준 | `JUNIOR` |
| `to` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 만든 수준 | `BEGINNER` |

### Task

과제 하나. 비밀값 규칙이면 값은 주지 않고 줄 번호만 준다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `endLine` | integer(int32) | 필수 | 근거 끝 줄 | `13` |
| `fileId` | integer(int64) | 필수 | 근거 파일 ID (analysis_files.id, 선정 파일) | `101` |
| `fixHint` | string | 필수 | 어떻게 고치는지 힌트 | `필드를 private final로 바꾸고 생성자 매개변수로 받아 보세요.` |
| `path` | string | 필수 | 근거 파일 경로 | `src/main/java/com/example/todo/TodoController.java` |
| `rule` | string: HARDCODED_SECRET · MYBATIS_RAW_PARAM · EMPTY_CATCH · TRANSACTIONAL_SELF_CALL · FIELD_INJECTION · TEST_WITHOUT_ASSERT · SYSTEM_OUT · CONSOLE_LOG · SELECT_STAR | 필수 | 규칙 | `FIELD_INJECTION` |
| `startLine` | integer(int32) | 필수 | 근거 시작 줄 (1부터) | `12` |
| `title` | string | 필수 | 과제 제목 | `필드 주입을 생성자 주입으로 바꿔 보기` |
| `why` | string | 필수 | 왜 고치는지 (입문자용 한 문장) | `필드에 @Autowired를 붙이면 테스트에서 가짜 객체를 넣기 어려워요.` |

### TeamAnalysisContentResponse

팀 공유 분석 내용 공개 변경 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `openContent` | boolean | 필수 | 바뀐 내용 공개 여부 | `false` |

### TeamAnalysisResponse

팀 공유 분석

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `canUnshare` | boolean | 필수 | 내가 공유한 사람이거나 팀장이면 true | `true` |
| `contentOpen` | boolean | 필수 | 팀원에게 내용(설명·개념·선별 파일)도 공개하는지 (WP-10 K5) | `false` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 설명 수준 | `JUNIOR` |
| `myLastAttempt` | (복합 스키마) | 선택 | 내 가장 최근 풀이 (안 풀었으면 null) | - |
| `projectName` | string | 필수 | 프로젝트 이름 | `spring-realworld` |
| `questionCount` | integer(int32) | 필수 | 퀴즈 문항 수 | `6` |
| `sharedAt` | string(date-time) | 필수 | 공유 시각 | `2026-11-25T14:20:00+09:00` |
| `sharedBy` | [SharedByResponse](#sharedbyresponse) | 필수 | 공유한 사람 | - |
| `solvedMemberCount` | integer(int32) | 필수 | 지금 멤버 중 한 번 이상 푼 사람 수 | `2` |
| `title` | string | 선택 | 분석 제목 (없으면 null) | `spring-realworld` |

### TeamAnalysisSharedResponse

팀 분석 공유 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `openContent` | boolean | 필수 | 팀원이 설명·개념·선별 파일도 읽는지 (WP-10 K5) | `false` |
| `sharedAt` | string(date-time) | 필수 | 공유 시각 | `2026-11-25T14:20:00+09:00` |

### TeamAuthorsMeResponse

나의 참여·GitHub 아이디

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `githubLogin` | string · null 가능 | 선택 | - | `minjun-dev` |
| `participating` | boolean | 필수 | - | `true` |

### TeamAuthorsResponse

작성 × 이해 지도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `canSync` | boolean | 필수 | GitHub에서 만든 사람을 불러올 수 있는 저장소인지 (아니면 직접 지정만) | `true` |
| `files` | [FileAuthorsResponse](#fileauthorsresponse)[] | 필수 | 핵심 파일(팀원 기준 분석의 흐름 단계 파일, 최대 30개)과 만든 사람 | - |
| `me` | [TeamAuthorsMeResponse](#teamauthorsmeresponse) | 필수 | - | - |
| `modules` | [ModuleAuthorshipResponse](#moduleauthorshipresponse)[] | 필수 | 모듈별 작성 × 이해, 격차 먼저 | - |
| `syncedAt` | string(date-time) · null 가능 | 선택 | 마지막으로 GitHub에서 불러온 시각 | - |

### TeamChallengeMemberResponse

팀 목표의 멤버별 진행

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `achieved` | boolean | 필수 | 달성 여부 (score × 100 ≥ 목표 정답률 × total) | `false` |
| `attempt` | (복합 스키마) | 선택 | 기간 안의 가장 최근 풀이 (없으면 null) | - |
| `nickname` | string | 필수 | 닉네임 | `vibecoder` |
| `role` | string: OWNER · MEMBER | 필수 | 역할 | `OWNER` |
| `userId` | integer(int64) | 필수 | 회원 ID | `3` |

### TeamChallengeResponse

팀 목표

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `achieved` | boolean | 필수 | 팀 달성 (지금 멤버 전원 달성) | `false` |
| `achievedMemberCount` | integer(int32) | 필수 | 달성한 멤버 수 | `1` |
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `challengeId` | integer(int64) | 필수 | 목표 ID | `7` |
| `createdAt` | string(date-time) | 필수 | 만든 시각 | `2026-11-24T10:00:00+09:00` |
| `endDate` | string(date) | 필수 | 종료일 (Asia/Seoul, 포함) | `2026-11-30` |
| `memberCount` | integer(int32) | 필수 | 지금 멤버 수 | `3` |
| `members` | [TeamChallengeMemberResponse](#teamchallengememberresponse)[] | 필수 | 멤버별 진행 (팀장 먼저, 가입 순) | - |
| `projectName` | string | 필수 | 프로젝트 이름 | `spring-realworld` |
| `solvedMemberCount` | integer(int32) | 필수 | 기간 안에 푼 멤버 수 | `2` |
| `startDate` | string(date) | 필수 | 시작일 (Asia/Seoul, 포함) | `2026-11-24` |
| `status` | string: UPCOMING · ONGOING · ENDED | 필수 | 상태 | `ONGOING` |
| `targetRate` | integer(int32) | 필수 | 목표 정답률 (%) | `80` |
| `title` | string | 선택 | 분석 제목 (없으면 null) | `spring-realworld` |

### TeamCreatedResponse

팀 만들기 응답

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 팀 ID | `12` |
| `inviteCode` | string | 필수 | 초대 코드 8자 | `K7M2QX9P` |
| `inviteCodeExpiresAt` | string(date-time) | 필수 | 초대 코드 만료 시각 (만든 뒤 7일, WP-3) | `2026-12-14T10:00:00+09:00` |

### TeamDetailResponse

팀 상세

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `createdAt` | string(date-time) | 필수 | 만든 시각 | `2026-11-24T10:00:00+09:00` |
| `description` | string · null 가능 | 선택 | 소개 | `F-05 분석 결과를 같이 공부합니다` |
| `id` | integer(int64) | 필수 | 팀 ID | `12` |
| `inviteCode` | string · null 가능 | 선택 | 초대 코드. 팀원에게는 null | `K7M2QX9P` |
| `inviteCodeExpiresAt` | string(date-time) · null 가능 | 선택 | 초대 코드 만료 시각 (WP-3 AC25). 지났으면 이 코드로 가입할 수 없다. 팀원에게는 null | `2026-12-14T10:00:00+09:00` |
| `maxMembers` | integer(int32) | 필수 | 팀 최대 인원 | `10` |
| `memberCount` | integer(int32) | 필수 | 멤버 수 (팀장 포함) | `3` |
| `members` | [TeamMemberResponse](#teammemberresponse)[] | 필수 | 멤버 (팀장이 맨 앞, 나머지는 가입 순) | - |
| `myRole` | string: OWNER · MEMBER | 필수 | 요청한 사람의 역할 | `OWNER` |
| `myShareLevel` | string: DETAIL · SUMMARY · HIDDEN | 필수 | 내 팀 공개 수준 (WP-1 T1). 기본 SUMMARY | `SUMMARY` |
| `name` | string | 필수 | 팀 이름 | `스프링 스터디` |
| `nextOwnerId` | integer(int64) · null 가능 | 선택 | 내가 떠나면 팀장이 될 회원 ID (WP-3 AC15). 혼자이거나 팀원에게는 null | `7` |

### TeamHeatmapResponse

팀 프로젝트 모듈 × 영역 히트맵

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `areas` | string: FE · BE · NETWORK · CS · DB[] | 필수 | 영역 순서 (열) | - |
| `cells` | [HeatmapCellResponse](#heatmapcellresponse)[] | 필수 | 칸 목록 (모듈 이름순 → 영역 순서). total이 0인 칸은 넣지 않는다 | - |
| `contributorCount` | integer(int32) | 필수 | 합계에 든 팀원 수 (공개 수준 HIDDEN 제외) | `3` |
| `hidden` | boolean | 필수 | 합계로 합계만 공개한 팀원 한 명의 값을 알아낼 수 있어 칸을 비웠는지 (#454와 같은 규칙) | `false` |

### TeamJobResponse

팀 프로젝트 직무 분포

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string: APP_SW · DB · SECURITY · UI_UX · ARCHITECTURE · TEST | 필수 | 직무 코드 | `DB` |
| `conceptCount` | integer(int32) | 필수 | 팀 합계 범위의 기준 분석들에서 이 직무 능력단위에 걸린 서로 다른 공개 카드 수 | `5` |
| `memberCount` | integer(int32) | 필수 | 희망 직무가 이 직무인 멤버 수 (숨김 멤버 제외, 합계만 공개 멤버 포함) | `2` |
| `name` | string | 필수 | 직무 이름 | `DB 엔지니어` |

### TeamMemberRefResponse

팀원 (회원 ID·닉네임)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `nickname` | string | 필수 | 닉네임 | `동환` |
| `userId` | integer(int64) | 필수 | 회원 ID | `3` |

### TeamMemberResponse

팀 멤버

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `joinedAt` | string(date-time) | 필수 | 가입 시각 | `2026-11-24T11:30:00+09:00` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 학습 수준 | `BEGINNER` |
| `nickname` | string | 필수 | 닉네임 | `learner` |
| `role` | string: OWNER · MEMBER | 필수 | 역할 | `MEMBER` |
| `userId` | integer(int64) | 필수 | 회원 ID | `7` |

### TeamMemberStatusResponse

팀 현황 멤버 행

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `interviewAnswerCount` | integer(int32) · null 가능 | 선택 | 기간 안 피드백을 받은 면접 답변 수. 비공개면 null | `2` |
| `lastStudyDate` | string(date) · null 가능 | 선택 | 마지막 학습일 (퀴즈·복습·읽기, 기간과 무관). 없거나 비공개면 null | `2026-12-07` |
| `me` | boolean | 필수 | 요청한 본인 행인지 | `true` |
| `mine` | (복합 스키마) | 선택 | 고른 팀 프로젝트에서 담당 폴더 안 문항 결과 (T-1a). 프로젝트·담당·풀이가 없거나 비공개면 null | - |
| `nickname` | string | 필수 | 닉네임 | `동환` |
| `notMine` | (복합 스키마) | 선택 | 담당 폴더 밖 문항 결과 (T-1a). 프로젝트·담당·풀이가 없거나 비공개면 null | - |
| `ownedPaths` | string[] | 필수 | 고른 팀 프로젝트의 담당 폴더 (늘 보임). 프로젝트를 고르지 않았거나 없으면 빈 배열 | - |
| `quizCount` | integer(int32) · null 가능 | 선택 | 기간 안 퀴즈 풀이 수. 비공개면 null | `3` |
| `reviewCount` | integer(int32) · null 가능 | 선택 | 기간 안 복습 수. 비공개면 null | `1` |
| `role` | string: OWNER · MEMBER | 필수 | 팀 역할 | `OWNER` |
| `shareLevel` | string: DETAIL · SUMMARY · HIDDEN | 필수 | 이 멤버의 팀 공개 수준 | `DETAIL` |
| `userId` | integer(int64) | 필수 | 회원 ID | `3` |

### TeamProjectAnalysisRefResponse

멤버의 기준 분석

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `createdAt` | string(date-time) | 필수 | 분석 요청 시각 | `2026-12-03T11:00:00+09:00` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 분석 수준 | `BEGINNER` |
| `versionNumber` | integer(int32) · null 가능 | 선택 | P-1a 버전 번호. 버전이 없으면 null | `2` |

### TeamProjectCreatedResponse

등록한 팀 프로젝트

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `createdAt` | string(date-time) | 필수 | 등록 시각 | `2026-12-03T10:00:00+09:00` |
| `id` | integer(int64) | 필수 | 팀 프로젝트 ID | `7` |
| `name` | string | 필수 | 이름 (주소의 마지막 조각) | `study-mate` |
| `sourceUrl` | string | 필수 | 정규화한 저장소 주소 | `https://github.com/demo/study-mate` |

### TeamProjectCreatorResponse

팀 프로젝트를 등록한 회원

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `nickname` | string | 필수 | 닉네임 | `백엔드담당` |
| `userId` | integer(int64) | 필수 | 회원 ID | `3` |

### TeamProjectDetailResponse

팀 프로젝트 상세·이해도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analyzedMemberCount` | integer(int32) | 필수 | 기준 분석이 있는 멤버 수 | `2` |
| `createdAt` | string(date-time) | 필수 | 등록 시각 | `2026-12-03T10:00:00+09:00` |
| `id` | integer(int64) | 필수 | 팀 프로젝트 ID | `7` |
| `jobs` | [TeamJobResponse](#teamjobresponse)[] | 필수 | 직무별 희망 멤버 수·코드 개념 수 (6개, 코드 개념 많은 순, 같으면 고정 순서. 숨김 멤버 제외, WP-8) | - |
| `me` | [TeamProjectMeResponse](#teamprojectmeresponse) | 필수 | 요청한 멤버 | - |
| `memberCount` | integer(int32) | 필수 | 지금 멤버 수 | `3` |
| `members` | [TeamProjectMemberResponse](#teamprojectmemberresponse)[] | 필수 | 멤버별 (팀장 먼저, 가입 순) | - |
| `modules` | [TeamProjectModuleResponse](#teamprojectmoduleresponse)[] | 필수 | 레이어별 이해도 (레이어 순서, 푼 문항이 있는 것만) | - |
| `name` | string | 필수 | 이름 | `study-mate` |
| `ncsUnits` | [TeamProjectNcsUnitResponse](#teamprojectncsunitresponse)[] | 필수 | NCS 능력단위별 이해도 (문항 → 개념 → 연결 능력단위, 정답률 낮은 순, 같으면 문항 많은 순·코드 순, K-2b) | - |
| `solvedMemberCount` | integer(int32) | 필수 | 기준 분석 퀴즈를 푼 멤버 수 | `2` |
| `sourceUrl` | string | 필수 | 정규화한 저장소 주소 | `https://github.com/demo/study-mate` |
| `totalsHidden` | boolean | 필수 | 팀 합계를 숨겼는지 (#454). 보는 사람과 DETAIL 멤버를 뺀 SUMMARY 멤버가 한 명이면 합계로 그 멤버 값을 역산할 수 있어 레이어(modules)·능력단위(ncsUnits) 합계를 빈 배열로 준다 | `false` |

### TeamProjectMeResponse

요청한 멤버

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) · null 가능 | 선택 | 내 기준 분석 ID. 없으면 null | `42` |
| `participating` | boolean | 필수 | 내 분석을 이 팀 프로젝트에 연결했는지 (WP-1 V1). 꺼져 있으면 기준 분석이 없다 | `true` |
| `userId` | integer(int64) | 필수 | 회원 ID | `3` |

### TeamProjectMemberResponse

팀 프로젝트 멤버별 이해도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysis` | (복합 스키마) | 선택 | 기준 분석 (이 저장소의 가장 최근 DONE 분석). 없으면 null | - |
| `desiredJob` | string: APP_SW · DB · SECURITY · UI_UX · ARCHITECTURE · TEST · null 가능 | 선택 | 희망 직무 (WP-8). 본인 행과 DETAIL 행만 값이 있고 남의 SUMMARY·HIDDEN 행과 정하지 않은 멤버는 null | `DB` |
| `hasQuiz` | boolean | 필수 | 기준 분석에 퀴즈가 있는지 | `true` |
| `lastAttempt` | (복합 스키마) | 선택 | 기준 분석 퀴즈에서 이 멤버의 가장 최근 풀이. 없으면 null | - |
| `mine` | (복합 스키마) | 선택 | 담당 폴더 안 파일 문항의 결과. 담당 폴더나 풀이가 없으면 null | - |
| `missingPaths` | string[] | 필수 | 담당 폴더 가운데 이 멤버의 기준 분석에 아래 파일이 하나도 없는 폴더 (WP-10 T7, 고른 순서). 기준 분석이 없으면 빈 배열 (모름). 담당 폴더처럼 늘 보인다 | - |
| `modules` | [MemberModuleResponse](#membermoduleresponse)[] | 필수 | 레이어별 맞힌 수 (레이어 순서). 풀이가 없으면 빈 배열 | - |
| `nickname` | string | 필수 | 닉네임 | `새싹개발자` |
| `notMine` | (복합 스키마) | 선택 | 담당 폴더 밖 파일 문항(내가 안 만든 부분)의 결과. 담당 폴더나 풀이가 없으면 null | - |
| `ownedPaths` | string[] | 필수 | 담당 폴더 (고른 순서). 없으면 빈 배열 | - |
| `role` | string: OWNER · MEMBER | 필수 | 팀 역할 | `OWNER` |
| `shareLevel` | string: DETAIL · SUMMARY · HIDDEN | 필수 | 이 멤버의 팀 공개 수준 (WP-1 T1). 본인이 아니고 DETAIL이 아니면 개인 값(분석·풀이·레이어)이 비어 있다 | `DETAIL` |
| `userId` | integer(int64) | 필수 | 회원 ID | `3` |

### TeamProjectModuleResponse

팀 프로젝트 레이어별 이해도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `correct` | integer(int32) | 필수 | 맞힌 문항 수 합 | `1` |
| `correctRate` | integer(int32) | 필수 | 정답률 (0~100, correct ÷ total × 100 반올림) | `33` |
| `layer` | string: controller · service · mapper · vue · js · config · domain · other | 필수 | 레이어 | `controller` |
| `total` | integer(int32) | 필수 | 문항 수 합 | `3` |

### TeamProjectNcsUnitResponse

팀 프로젝트 능력단위별 이해도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `code` | string | 필수 | NCS 능력단위 코드 | `2001020212_23v6` |
| `correct` | integer(int32) | 필수 | 맞힌 문항 수 합 | `1` |
| `correctRate` | integer(int32) | 필수 | 정답률(%, 반올림 정수) | `33` |
| `name` | string | 필수 | 능력단위 이름 | `인터페이스 구현` |
| `subClass` | string | 필수 | 세분류 | `응용SW엔지니어링` |
| `total` | integer(int32) | 필수 | 문항 수 합 | `3` |

### TeamProjectParticipationResponse

팀 프로젝트 참여 상태

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `participating` | boolean | 필수 | 내 분석을 이 팀 프로젝트에 연결했는지 | `true` |

### TeamProjectRefResponse

팀 프로젝트 (ID·이름)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 팀 프로젝트 ID | `12` |
| `name` | string | 필수 | 저장소 이름 | `vibenote` |

### TeamProjectSummaryResponse

팀 프로젝트 목록 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analyzedMemberCount` | integer(int32) | 필수 | 이 저장소의 완료(DONE) 분석이 있는 지금 멤버 수 | `2` |
| `createdAt` | string(date-time) | 필수 | 등록 시각 | `2026-12-03T10:00:00+09:00` |
| `createdBy` | [TeamProjectCreatorResponse](#teamprojectcreatorresponse) | 필수 | 등록한 회원 | - |
| `id` | integer(int64) | 필수 | 팀 프로젝트 ID | `7` |
| `memberCount` | integer(int32) | 필수 | 지금 멤버 수 | `4` |
| `name` | string | 필수 | 이름 | `study-mate` |
| `sourceUrl` | string | 필수 | 정규화한 저장소 주소 | `https://github.com/demo/study-mate` |

### TeamRequest

팀 만들기·수정 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `description` | string · null 가능 | 선택 | 소개 (앞뒤 공백 제외 200자 이하, 없거나 공백뿐이면 null) (길이 0~200자) | `F-05 분석 결과를 같이 공부합니다` |
| `name` | string | 필수 | 팀 이름 (앞뒤 공백 제외 1~30자, 중복 허용) (길이 0~30자) | `스프링 스터디` |

### TeamStatusResponse

팀 현황

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `days` | integer(int32) | 필수 | 기간 일수 (7·30) | `7` |
| `from` | string(date) | 필수 | 기간 시작일 (KST) | `2026-12-02` |
| `map` | (복합 스키마) | 선택 | 담당 지도. 프로젝트를 고르지 않았으면 null | - |
| `members` | [TeamMemberStatusResponse](#teammemberstatusresponse)[] | 필수 | 멤버 행 (팀장 → 가입 순, 점수 순 정렬 없음) | - |
| `projectId` | integer(int64) · null 가능 | 선택 | 고른 팀 프로젝트 ID. 고르지 않았으면 null | `12` |
| `projects` | [TeamProjectRefResponse](#teamprojectrefresponse)[] | 필수 | 팀 프로젝트 목록 (등록 최신순) | - |
| `summary` | [TeamStatusSummaryResponse](#teamstatussummaryresponse) | 필수 | - | - |
| `to` | string(date) | 필수 | 기간 끝일 = 오늘 (KST) | `2026-12-08` |
| `weekly` | [TeamWeekResponse](#teamweekresponse)[] · null 가능 | 선택 | 이번 주를 포함한 최근 4주(KST 월요일 시작, 오래된 순) 팀 퀴즈·복습 수. 숨김 멤버는 빼고, 요약 합계를 가리는 팀(summary.totalsHidden)이면 null (AU-1 AC50) | - |

### TeamStatusSummaryResponse

팀 현황 요약 (기간 안 합계, 숨김 멤버 제외)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `achievedChallengeCount` | integer(int32) | 필수 | 진행 중 팀 목표 가운데 지금 달성한 수 | `1` |
| `analysisCount` | integer(int32) · null 가능 | 선택 | 기간 안에 만든 삭제하지 않은 완료 분석 수. 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454) null | `1` |
| `countedMemberCount` | integer(int32) | 필수 | 합계에 들어간 멤버 수 (공개 수준 HIDDEN 제외) | `3` |
| `memberCount` | integer(int32) | 필수 | 지금 멤버 수 | `4` |
| `ongoingChallengeCount` | integer(int32) | 필수 | 진행 중 팀 목표 수 | `2` |
| `quizCount` | integer(int32) · null 가능 | 선택 | 기간 안 퀴즈 풀이 수 (learning_days). 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454) null | `9` |
| `reviewCount` | integer(int32) · null 가능 | 선택 | 기간 안 복습 수 (learning_days). 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454) null | `3` |
| `reviewDone` | integer(int32) · null 가능 | 선택 | 그 가운데 완료한 수. 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454) null | `3` |
| `reviewDoneRate` | integer(int32) · null 가능 | 선택 | 복습 완료율 % (반올림). 복습 계획이 없거나 합계를 숨기면(#454) null | `60` |
| `reviewDue` | integer(int32) · null 가능 | 선택 | 기간 안(오늘까지) 날짜의 복습 계획 수. 합계로 SUMMARY 멤버 한 명의 값을 알 수 있으면(#454) null | `5` |
| `totalsHidden` | boolean | 필수 | 합계를 숨겼는지 (#454). 보는 사람과 DETAIL 멤버를 뺀 SUMMARY 멤버가 한 명이면 합계에서 그 멤버 값을 역산할 수 있어 분석·퀴즈·복습 합계와 완료율을 null로 준다 | `false` |

### TeamUnderstandingResponse

팀 이해도

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `42` |
| `memberCount` | integer(int32) | 필수 | 지금 멤버 수 | `3` |
| `members` | [MemberUnderstandingResponse](#memberunderstandingresponse)[] | 필수 | 멤버별 결과 (팀장 먼저, 가입 순) | - |
| `modules` | [ModuleUnderstandingResponse](#moduleunderstandingresponse)[] | 필수 | 레이어별 이해도 (controller, service, mapper, vue, js, config, domain, other 순서, 문항이 있는 레이어만) | - |
| `projectName` | string | 필수 | 프로젝트 이름 (제목이 없을 때 대신 보여 준다) | `spring-realworld` |
| `questionCount` | integer(int32) | 필수 | 퀴즈 문항 수 | `4` |
| `sharedBy` | [SharedByResponse](#sharedbyresponse) | 필수 | 공유한 사람 | - |
| `solvedMemberCount` | integer(int32) | 필수 | 푼 멤버 수 | `2` |
| `title` | string | 선택 | 분석 제목 (없으면 null) | `spring-realworld` |
| `totalsHidden` | boolean | 필수 | 팀 합계를 숨겼는지 (#454). 보는 사람과 DETAIL 멤버를 뺀 SUMMARY 멤버가 한 명이면 합계로 그 멤버 값을 역산할 수 있어 모듈 정답률(correctRate)을 null로 준다 | `false` |

### TeamWeekResponse

팀 주간 추이 한 주 (KST 월요일 시작)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `quiz` | integer(int32) | 필수 | 퀴즈 답 수 | `12` |
| `review` | integer(int32) | 필수 | 복습 평가 수 | `8` |
| `weekStart` | string(date) | 필수 | - | `2026-11-30` |

### TestedBy

이 파일을 확인하는 테스트

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileId` | integer(int64) | 필수 | - | `203` |
| `path` | string | 필수 | - | `backend/src/test/java/com/example/todo/TodoServiceTest.java` |
| `verifies` | string · null 가능 | 선택 | 테스트가 검증하는 것 | `할 일 생성 검증과 완료 처리` |

### TodayReviewItem

오늘 복습 항목

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concept` | [ReviewCardResponse](#reviewcardresponse) | 필수 | 카드 (내 수준의 요약·본문) | - |
| `gradePreview` | map<string, string(date)> | 필수 | 평가별 다음 복습 날짜 (AC3과 같음) | - |
| `myCode` | (복합 스키마) | 선택 | 이 개념이 내 분석에 나온 가장 최근 위치 (NU-3 AC3, F-10 등장 위치와 같은 규칙). 내 분석에 나온 적이 없으면 null | - |
| `myQuestions` | [MyQuestionItem](#myquestionitem)[] | 필수 | 그 카드의 내 문항 (I5) | - |
| `overdue` | boolean | 필수 | 오늘 이전 날짜(밀린 복습)인지 | `true` |
| `plan` | [ReviewPlanItemResponse](#reviewplanitemresponse) | 필수 | 복습 계획 | - |
| `prerequisites` | [PrerequisiteItem](#prerequisiteitem)[] | 필수 | 선수 개념 (G9) | - |

### TodayReviewResponse

오늘 복습

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `items` | [TodayReviewItem](#todayreviewitem)[] | 필수 | 항목 | - |
| `today` | string(date) | 필수 | 오늘 (KST) | `2026-12-07` |
| `total` | integer(int32) | 필수 | 항목 수 | `5` |

### TranscriptionResponse

받아쓰기 결과 (FR-1e)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `durationSeconds` | number(double) · null 가능 | 선택 | 녹음 길이(초). 공급자 값 우선, 없으면 브라우저가 잰 값 | `42.5` |
| `sample` | boolean | 선택 | 녹음을 실제로 받아쓰지 않은 예시 글이면 true (연습용 mock 서버). 화면이 알린다 | `false` |
| `text` | string | 선택 | 받아쓴 글 | `TodoController가 요청을 받아 TodoService에 넘깁니다.` |

### TransferOwnerRequest

팀장 넘기기 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `userId` | integer(int64) | 필수 | 새 팀장이 될 팀원의 회원 ID | `7` |

### UnreadCountResponse

안 읽은 알림 수

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `count` | integer(int64) | 필수 | 안 읽은 알림 수 | `3` |

### UnresolvedLink

확인하지 못한 연결

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `detail` | string | 필수 | FQN·경로·요청 원문 등 근거 | `com.example.todo.TodoValidator` |
| `fileId` | integer(int64) | 필수 | 연결이 나온 파일 ID | `102` |
| `kind` | string: IMPORT · PARSE · HTTP_CALL | 필수 | 종류 | `IMPORT` |
| `line` | integer(int32) | 필수 | 줄 번호 (1부터) | `5` |
| `reason` | string: NOT_SELECTED · PARSE_ERROR · URL_UNKNOWN · BASE_URL_UNKNOWN · NO_MATCHING_API · AMBIGUOUS | 필수 | 사유 | `NOT_SELECTED` |

### UnsupportedFilesResponse

지원 밖 파일

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `count` | integer(int32) | 필수 | 전체 개수 | `15` |
| `extensions` | [ExtensionCount](#extensioncount)[] | 필수 | 확장자별 개수. 많은 순 최대 5개 | - |

### UpdateAnalysisRequest

분석 제목·메모 수정 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `memo` | string · null 가능 | 선택 | 메모 (1000자 이하). 비우면 null (길이 0~1000자) | `JWT 필터 순서 다시 보기` |
| `title` | string · null 가능 | 선택 | 제목 (100자 이하). 비우면 null (길이 0~100자) | `할 일 앱 백엔드` |

### UpdateFileSelectionRequest

분석 파일 넣기·빼기

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `selected` | boolean | 필수 | true면 분석에 넣고(설명이 없으면 설명을 요청), false면 분석에서 뺀다 | `true` |

### UpdateNotificationSettingRequest

알림 종류 켜기·끄기 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `enabled` | boolean | 필수 | 받을지 | `false` |
| `type` | string | 필수 | 알림 종류 (NotificationType) (길이 1~자) | `FOLLOW` |

### UpdateOwnershipRequest

내 담당 폴더

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `paths` | string[] | 필수 | 폴더 경로 0~10개 (저장소 루트 기준, 앞에 / 없이). 빈 배열이면 모두 지운다 | `["frontend/src/views"]` |

### UpdateProfileRequest

내 프로필 수정 요청. 보낸 필드만 바뀐다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `bio` | string · null 가능 | 선택 | 소개 (300자 이하). 빈 문자열이면 지운다 (길이 0~300자) | `AI로 만든 Spring 프로젝트를 공부하고 있어요.` |
| `dailyGoal` | integer(int32) · null 가능 | 선택 | 하루 목표량 (WP-7 G8). 확인 행동 1~20개 (범위 1~20) | `5` |
| `desiredJob` | string: APP_SW · DB · SECURITY · UI_UX · ARCHITECTURE · TEST ·  · null 가능 | 선택 | 희망 직무 (WP-8). 빈 문자열이면 지운다 | `DB` |
| `level` | string: BEGINNER · JUNIOR · SENIOR · null 가능 | 선택 | 학습 수준 | `JUNIOR` |
| `nickname` | string · null 가능 | 선택 | 닉네임. 2~20자의 한글·영문·숫자·_ | `주니어개발자` |
| `targetDate` | string · null 가능 | 선택 | 면접일·목표일 (WP-7 P7). yyyy-MM-dd, 오늘 이후. 빈 문자열이면 지운다 | `2026-12-15` |

### UpdateProjectRequest

프로젝트 이름 바꾸기 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `name` | string | 필수 | 새 이름 (앞뒤 공백을 뗀 1~100자) (길이 0~100자) | `할 일 앱` |

### UpdateProjectResponse

바뀐 프로젝트 이름

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 프로젝트 ID | `12` |
| `name` | string | 필수 | 바뀐 이름 | `할 일 앱` |

### UpdateTeamAnalysisRequest

팀 공유 분석 내용 공개 변경 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `openContent` | boolean | 필수 | 설명·개념·선별 파일도 팀원이 읽게 하기 | `true` |

### UpdateVisibilityRequest

분석 공개 설정 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `isPublic` | boolean | 필수 | 공개 여부 | `true` |

### UserOnboardingRequest

가입 직후 3질문·말풍선 기록 바꾸기 (FR-1b AC26). 보낸 필드만 바꾼다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `coachSeen` | string[] · null 가능 | 선택 | 새로 본 말풍선 key. 이미 본 것에 더한다 (겹치면 하나로, 다른 탭·PC가 남긴 것은 그대로). 영문 소문자·숫자·`-`·`.` 40자 이하, 더한 뒤 100개 이하. 빈 배열이면 모두 지운다 (AC23) (항목 0~100개) | - |
| `hasProject` | boolean · null 가능 | 선택 | 3질문 ② 내 프로젝트가 있나 | - |
| `welcomeDone` | boolean · null 가능 | 선택 | true면 3질문을 마친(또는 건너뛴) 것으로 남긴다. 처음 시각을 지키므로 다시 보내도 그대로다. false나 null이면 바꾸지 않는다 (마친 기록은 지우지 않는다) | - |

### UserOnboardingResponse

가입 직후 3질문·말풍선 도움말 기록 (FR-1b AC26). 아무것도 안 했으면 모두 비어 있다

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `coachSeen` | string[] | 선택 | 본 말풍선 key (AC21·AC22). 빈 배열이면 처음부터 다시 (AC23) | `["analyze-start","map"]` |
| `hasProject` | boolean · null 가능 | 선택 | 3질문 ② 내 프로젝트가 있나. 답하지 않았으면 null | - |
| `welcomeDoneAt` | string(date-time) · null 가능 | 선택 | 3질문을 마치거나 건너뛴 처음 시각. 있으면 다시 묻지 않는다 (AC19) | `2026-12-22T09:30:00` |

### UserProfileResponse

공개 프로필

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `bio` | string · null 가능 | 선택 | 소개. 없으면 null | `AI로 만든 Spring 프로젝트를 공부하고 있어요.` |
| `createdAt` | string(date-time) | 필수 | 가입 시각 | `2026-11-18T10:30:00+09:00` |
| `id` | integer(int64) | 필수 | 회원 ID | `1` |
| `level` | string: BEGINNER · JUNIOR · SENIOR | 필수 | 학습 수준 | `BEGINNER` |
| `nickname` | string | 필수 | 닉네임 | `코딩초보` |

### UserStatsResponse

학습 통계

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisCount` | integer(int64) | 필수 | 완료된 분석 수 (삭제한 분석 제외. 본인이 아니면 공개 분석만, WP-1 AC21) | `3` |
| `learnedConceptCount` | integer(int64) | 필수 | 학습한 공개 카드 수 (L-1c 학습함: 그 카드 문항이 열 수 있는 퀴즈에 있으면 마지막 답이 모두 정답, 없으면 복습 완료나 정답 기록) | `12` |
| `quizAccuracy` | integer(int32) · null 가능 | 선택 | 퀴즈 정답률(%, 정수). 푼 퀴즈가 없으면 null | `75` |

### VisibilityPreviewFileResponse

공개 전 미리보기의 파일 한 줄

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileId` | integer(int64) | 필수 | 파일 ID | `101` |
| `layer` | string · null 가능 | 선택 | 레이어 | `config` |
| `path` | string | 필수 | 저장소 안 경로 | `src/main/resources/application.yml` |
| `redactedCount` | integer(int32) | 필수 | 내용에서 가린 값([REDACTED]) 수 | `2` |

### VisibilityPreviewResponse

공개 전 미리보기

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `files` | [VisibilityPreviewFileResponse](#visibilitypreviewfileresponse)[] | 필수 | 남에게 보일 선별 파일 (선별 순서) | - |
| `hiddenFileCount` | integer(int32) | 필수 | 남에게 보이지 않는 선별 밖 파일 수 | `5` |
| `redactedCount` | integer(int32) | 필수 | 보일 파일들에서 가린 값([REDACTED])의 합 | `2` |

### VisibilityResponse

분석 공개 설정 결과

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 분석 ID | `42` |
| `isPublic` | boolean | 필수 | 공개 여부 | `true` |

### Warning

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `paths` | string[] | 선택 | - | - |
| `type` | string | 선택 | - | - |

### WeakConceptResponse

약한 개념

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `conceptId` | integer(int64) | 필수 | 개념 카드 ID | `101` |
| `name` | string | 필수 | 개념 이름 | `트랜잭션 격리 수준` |
| `wrong` | integer(int32) | 필수 | 최근 4주 오답 수 | `3` |

### WebConcept

웹 단계에 연결한 개념 카드

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `id` | integer(int64) | 필수 | 카드 ID | `158` |
| `name` | string | 필수 | 카드 이름 | `DispatcherServlet 요청 처리 흐름` |

### WebEvidence

웹 단계의 코드 근거 위치

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `fileId` | integer(int64) · null 가능 | 선택 | 파일 ID (선별 밖 파일 근거는 주인에게만 실린다, #468). 옛 응답과의 호환으로 null일 수 있다 | `131` |
| `line` | integer(int32) | 필수 | 근거가 처음 나온 줄 (1부터) | `42` |
| `path` | string | 필수 | 파일 경로 | `frontend/src/views/TodoList.vue` |

### WebStep

웹 바깥 층 단계 (코드 근거가 있을 때만)

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concepts` | [WebConcept](#webconcept)[] | 필수 | 연결한 개념 카드 (0~2개) | - |
| `evidence` | [WebEvidence](#webevidence)[] | 필수 | 코드 근거 (1~3개) | - |
| `key` | string: BROWSER_EVENT · FE_CALL · HTTP_REQUEST · FILTER · DISPATCHER · TX_COMMIT · TX_ROLLBACK · JSON_SERIALIZE · ERROR_HANDLER · HTTP_RESPONSE · SCREEN_UPDATE | 필수 | 단계 종류. 화면이 이 값으로 고정 템플릿 글을 고른다 | `DISPATCHER` |
| `moreEvidence` | integer(int32) | 필수 | evidence에 싣지 못한 근거 수 | `0` |

### WithdrawRequest

회원 탈퇴 요청

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `password` | string | 필수 | 현재 비밀번호 (길이 1~자) | `vibe1234` |

### WrongNoteGroupResponse

오답 노트의 개념 묶음

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `concept` | (복합 스키마) | 선택 | 관련 개념 카드. 개념이 없거나 공개되지 않은 문항 묶음이면 null | - |
| `items` | [WrongNoteItemResponse](#wrongnoteitemresponse)[] | 필수 | 문항 (lastAnsweredAt 내림차순 → questionId 오름차순) | - |

### WrongNoteItemResponse

마지막 답이 틀린 문항

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `analysisId` | integer(int64) | 필수 | 분석 ID | `7` |
| `analysisTitle` | string | 필수 | 분석 제목 (없으면 프로젝트 이름, 둘 다 없으면 "제목 없는 분석") | `JWT 기반 인증` |
| `answerIndex` | integer(int32) | 필수 | 정답 위치 | `1` |
| `choices` | string[] | 필수 | 선택지 4개 | - |
| `code` | string · null 가능 | 선택 | CODE_BLANK의 코드 조각 (빈칸 ____ 1개). 그 밖에는 null | - |
| `evidence` | (복합 스키마) | 선택 | 문항 근거의 내 코드 위치 (NU-3 AC2, 채점 결과와 같은 규칙). 근거가 없거나 경로가 분석 파일에 없으면 null, 인용을 원문에서 못 찾으면 줄만 null | - |
| `explanation` | string | 필수 | 해설 | `jwtService.getSubFromToken()으로 사용자 id를 꺼내 SecurityContextHolder에 넣습니다.` |
| `flowUnitId` | integer(int64) · null 가능 | 선택 | 흐름 확인 문항이면 그 흐름 ID (UX-8a). 그 밖에는 null | `42` |
| `lastAnsweredAt` | string(date-time) | 필수 | 마지막으로 답한 시각 | `2026-11-30T21:14:03+09:00` |
| `question` | string | 필수 | 질문 | `JwtTokenFilter가 Authorization 헤더에서 토큰을 꺼낸 뒤 하는 일로 알맞은 것은?` |
| `questionId` | integer(int64) | 필수 | 문항 ID | `22` |
| `quizId` | integer(int64) | 필수 | 퀴즈 ID | `3` |
| `selectedIndex` | integer(int32) | 필수 | 마지막으로 고른 위치 | `3` |
| `stepOrder` | integer(int32) · null 가능 | 선택 | 틀리면 돌아갈 흐름 단계 순서 (UX-8a). 그 밖에는 null | `2` |
| `type` | string: MCQ · OX · CODE_BLANK · PREDICT_NEXT | 필수 | 문항 유형 (WP-7 AC18, #416). OX는 선지 2개, CODE_BLANK는 code의 빈칸 ____에 들어갈 것 | `MCQ` |
| `wrongCount` | integer(int32) | 필수 | 내가 이 문항을 틀린 횟수 | `2` |

### WrongNoteResponse

오답 노트

| 이름 | 타입 | 필수 | 설명 | 예 |
|---|---|---|---|---|
| `groups` | [WrongNoteGroupResponse](#wrongnotegroupresponse)[] | 필수 | 개념별 묶음. 공개 개념 묶음은 문항 수 내림차순 → 가장 최근 lastAnsweredAt 내림차순 → 개념 id 오름차순, 개념이 없거나 공개되지 않은 문항 묶음(concept null)은 맨 뒤. 없으면 [] | - |
| `totalCount` | integer(int32) | 필수 | 마지막 답이 틀린 문항 전체 수 (groups에는 최근 200개까지만 담는다) | `3` |
