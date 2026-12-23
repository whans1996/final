# TR-1 판정 문구와 학습 기록 고치기

| 항목 | 값 |
|---|---|
| 상태 | DONE |
| 기능 ID | TR-1 |
| 우선순위 | P0 |
| 영역 오너 | A 김동환 (가입·대시보드 화면은 B 공통과 닿으므로 PR에서 @멘션) |
| 관련 필수 요구사항 | ⑬ |
| 의존 spec | FR-1, UX-7, AU-1 |
| 관련 이슈 | #559 (AC5), #618 (B 새 UI 구현과 조율: 새 요소 data-testid, 화면 변경 목록) |
| 승인 | 2026-12-22 사용자 (실행 계획 2절 일괄 승인: spec·출처 등록·구현·push·PR, 실제 AI 최대 6번·5달러) |

## 1. 목적

확인하지 못했거나 본인이 모른다고 한 것을 화면이 "증명됨", "추천", "학습함"처럼 좋은 말로 바꿔 보여 주는 곳을 고친다. 12-22 코드 점검에서 찾은 것 중 발표 전에 끝낼 수 있는 것만 다룬다.

## 2. 수용 기준 (Acceptance Criteria)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 준비도·개념 탭·면접 답 대조·체험 화면 | 보면 | 문구가 사실대로다: "코드로 증명됨" → "내 코드에 있음", "먼저 알면 좋은 개념" → "코드 위치를 확인하지 못한 개념", "코드와 다름" → "코드와 다를 수 있음", "결과 저장" → "가입하고 이어 하기" |
| AC2 | 랜딩에서 가입한 회원이 "프로젝트가 아직 없어요"를 고르고, 돌아갈 곳이 분석 요청(`/analyses/new`)이면 | 저장하면 | 체험(`/try`)으로 간다. 다른 곳에서 온 회원은 지금처럼 원래 자리로 간다 |
| AC3 | 퀴즈 문항이 없는 카드를 복습하고 | 마지막 평가가 "다시"면 | "학습함"이 아니다. 다음 복습에서 더 나은 평가를 하면 "학습함"이 된다 |
| AC4 | 공고에 카드가 없는 기술(Kafka·Kubernetes 등 사전에 있는 말)이 있으면 | 준비도를 보면 | 말없이 빠지지 않고 "아직 다루지 않는 기술"로 따로 보인다. 준비도 계산 방법은 바꾸지 않는다 |
| AC5 | 퀴즈 생성이 실패해 문항이 0개면 | 여정을 보면 | 퀴즈가 끝난 것으로 보이지 않고 "만들지 못했어요"와 다시 만들기가 보인다 |
| AC6 | 흐름 확인 문제를 틀리면 | 채점되면 | 그 흐름 단계의 파일에 연결된 카드가 복습에 들어간다. 연결된 카드가 없으면 지금처럼 넘어간다 |
| AC7 | 파일 설명의 백틱 이름이 코드에 없으면 | 설명을 보면 | "추정" 표시가 붙는다. 설명은 지우지 않고 프롬프트·AI 호출 수도 바꾸지 않는다 |

AC1~AC5는 PR 1, AC6·AC7은 PR 2에 넣는다.

## 3. 고칠 곳 (12-22 develop 기준)

| AC | 파일 |
|---|---|
| AC1 | `frontend/src/components/job/careerRoles.js:15`, `components/dashboard/CareerReadinessPanel.vue:112`, `components/analysis/AnalysisConceptsTab.vue:63`, `components/interview/AnswerMatch.vue:33`, `views/onboarding/TrialView.vue:210`. 테스트 `CareerReadinessPanel.spec.js:64·76·82`, `AnalysisConceptsTab.spec.js:455`, `AnswerMatch.spec.js:76`, `TrialView.spec.js:156`. 문서 01·06·07·08 산출물의 같은 문구 |
| AC2 | `frontend/src/views/onboarding/WelcomeView.vue:158` (`cameFrom ?? (hasProject ? '/analyses/new' : '/try')`), `views/landing/links.js:2`. 배포에 공개 샘플(`SAMPLE_ANALYSIS_IDS`)이 없으면 `/try`가 비므로 함께 확인 |
| AC3 | `backend/src/main/resources/mapper/learning/LearningMapper.xml:70-122`의 `free_ok`, `reviewplan/ReviewPlanService.java:764` |
| AC4 | `backend/.../job/career/PostingKeywords.java`(`ALIASES`, 공개 카드에 없는 이름을 건너뛰는 곳), `CareerReadinessService.java`. 응답 필드가 늘면 `openapi.json`·산출물 07 |
| AC5 | `backend/.../analysis/journey/JourneyService.java`, `frontend/src/components/analysis/room/JourneyRail.vue` |
| AC6 | `backend/.../analysis/flow/unit/FlowCheckBuilder.java:63`(개념을 null로 저장), `quiz/QuizService.java:255`(null이면 건너뜀) |
| AC7 | `backend/.../analysis/explain/FileExplainer.java:109-151`, 기존 검사기 `analysis/full/GroundingChecker.java`. 응답 필드·화면 표시 추가 |

## 4. 하지 않는 것

흐름 설명 통과 기준 변경(시연 결과가 달라짐), 프롬프트 변경, 메뉴 구조, AI 모델 교체.

## 5. 테스트

AC마다 실패하는 테스트를 먼저 쓴다. AC2는 브라우저로 가입부터 확인한다. 시연 여섯 장면은 이 문구를 찾아 쓰지 않지만 전부 다시 돌린다.

## 6. 결정 필요

없음. AC6에서 카드가 연결되지 않은 단계의 오답은 이번에 다루지 않는다.

구현하며 정한 것 (12-22):

- AC6: 문항 하나에 카드 하나만 넣는다 (공개 카드 → 단계 줄과 겹치는 카드 → id 순). 흐름 문항을 틀린 날 그 카드의 다른 문항을 맞혀도 내일 다시 확인한다 (#464 AC7과 같은 규칙).
- AC7: 설명을 읽을 때 계산하므로 이미 만든 분석에도 붙는다. 주인이 고친 글이면 고친 글로 본다. 요약(`summary`)만 본다: "왜 이렇게 썼나"·"흔한 오해"는 코드에 없는 것을 일부러 말하는 자리다. 분석이 읽지 않는 파일의 이름(`index.html` 등)은 있는지 알 수 없어 알리지 않는다.
