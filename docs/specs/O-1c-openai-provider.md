# O-1c OpenAI 직접 호출 공급자

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #505) |
| 기능 ID | O-1c (로드맵 트랙 1 분석·프로젝트, 계획 12/15 → 12/14) |
| 우선순위 | T0 (시연 실호출 공급자) |
| 영역 오너 | A 김동환 (AI·분석·학습 루프) |
| 관련 필수 요구사항 | ⑫ 생성형 AI 활용 |
| 의존 spec | F-27 GMS 공급자, WP-15 Spring AI, WP-2 비용 가드, O-1a 시험 배포 |
| 관련 이슈 | 없음 |
| 승인 | 김동환 2026-12-14 (사용자 지시 "머지전까지 진행해", 결정 필요 3개는 AskUserQuestion으로 답함) |

## 1. 목적

GMS 키를 더 받을 수 없고 잔여(5,540)가 남은 실호출(UC-2·3 확인, O-1b 사전 분석, 리허설, 발표 ≈ 6,400)에 모자란다 (결정로그 12-14). GMS는 OpenAI 중계라, 같은 모델 `gpt-4.1-mini`를 OpenAI API로 직접 부르면 프롬프트·strict 스키마·EV-1~3 평가 결과를 그대로 쓸 수 있다. 서비스 공급자 `openai`를 더하고, OpenAI가 실패하면 남은 GMS 크레딧이 받도록 사슬을 만든다.

## 2. 수용 기준 (Acceptance Criteria)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | `llm.provider=openai`, `llm.openai.api-key`·`llm.gms.api-key`가 있으면 | 기동하면 | `LlmClient`는 `Guarded(Fallback(Logging(SpringAiGms[openai]), Logging(SpringAiGms[gms]), Logging(Ollama)))` 하나다. `llm.gms.client=rest`면 GMS 자리만 `Gms`(RestClient), OpenAI 자리는 `llm.openai.client`를 따른다 |
| AC2 | `provider=openai`인데 GMS 키가 비었으면 | 기동하면 | GMS를 빼고 `[OpenAI, Ollama]`로 기동한다 (GMS 키는 선택) |
| AC3 | `provider=openai`인데 `llm.openai.api-key`가 비었으면 | 기동하면 | 실패하고 메시지에 `OPENAI_API_KEY`와 `LLM_PROVIDER`만 적는다 (키 값 없음). 모델이 비었거나 `stage-models`에 없는 단계·빈 값이 있으면 GMS와 같은 규칙으로 실패한다 (키 이름은 `llm.openai.*`) |
| AC4 | OpenAI 자리의 호출이 | 성공·실패하면 | `llm_usage_logs.provider`에 `openai`로 남고, 예외 메시지 접두어는 `OpenAI`다 (`OpenAI 429` 등, 기존 `GMS`·`Gemini`와 같은 표기). GMS 자리는 그대로 `gms` |
| AC5 | 오늘 `provider=openai` 행이 있으면 | 하루 상한을 셀 때 | 유료 공급자로 센다 (`provider IN ('gms','gemini','openai')`, WP-2 AC20) |
| AC6 | `llm.openai` 기본값이 | 설정을 읽으면 | `base-url=https://api.openai.com/v1`, `model=gpt-4.1-mini`(환경변수 `OPENAI_MODEL`), `timeout=60s`, `client=spring-ai`. 키는 환경변수 `OPENAI_API_KEY`로만 받고 `toString()`은 키를 가린다 |
| AC7 | prod 프로필에서 `provider=openai`인데 `OPENAI_API_KEY`가 비었으면 | 기동하면 | `ProdProfileGuard`가 `llm.openai.api-key(OPENAI_API_KEY)가 비었습니다`로 막는다 |
| AC8 | OpenAI 자리가 429·5xx·타임아웃이면 | 호출하면 | 재시도 없이 GMS(있으면) → Ollama로 넘어간다 (F-27과 같은 규칙, 결정 3) |
| AC9 | 분석 요청 화면·약관의 외부 전송 문구가 | 보이면 | "외부 AI 모델(OpenAI)로 전송돼요. 장애 때는 교육용 AI 게이트웨이를 거쳐 같은 모델로 보낼 수 있어요" 뜻으로 실제 경로와 맞는다 (결정 2) |
| AC10 | 사람이 dev 저장소로 | `LLM_PROVIDER=openai`로 분석 1번을 돌리면 | 모든 단계가 스키마를 지키고 `llm_usage_logs.provider=openai`, 429가 없다 (머지 전후 사람 확인, 비용 약 $0.15) |

## 3. API 계약

없음 (설정·공급자만 바뀐다. `openapi.json` 변경 없음).

## 4. DB 변경

- Flyway: 없음. `llm_usage_logs.provider`는 `VARCHAR(20)`이라 `openai`가 들어간다 (V13 주석의 값 목록은 고치지 않는다, 커밋된 V 파일)
- 사용 테이블: `llm_usage_logs` (기록·하루 상한 집계)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | `/analyses/new` → `AnalysisRequestView.vue` 동의 문구 (A), 약관 `frontend/src/content/terms.js` (공통, @JoonseobKim 멘션) |
| 테스트 | `AnalysisRequestView.spec.js` 문구 단언 |
| 산출물 | 01 요구사항, 06 화면 설계서, 09 데이터셋의 "교육용 AI 게이트웨이를 거쳐" 문구 |

## 6. LLM

| 항목 | 내용 |
|---|---|
| 파이프라인 단계 | 전 단계 (분석·학습·면접·코드 Q&A 챗봇: `LlmChatModel`도 같은 사슬) |
| 프롬프트 파일 | 변경 없음 |
| 출력 JSON 스키마 | 변경 없음 (`llm-schemas/<stage>.json`을 `response_format.json_schema` strict로) |
| Mock fixture | 변경 없음. 기본·테스트는 `mock` |
| 캐시·재사용 | 변경 없음 |

구현: `LlmProperties`에 `openai`(같은 `Gms` 레코드 형태: apiKey·baseUrl·model·stageModels·timeout·client)를 더하고, `LlmConfig.gms(...)`를 공급자 이름·키 환경변수 이름을 받는 `openAiCompatible(...)`로 일반화한다. `SpringAiGmsLlmClient`·`GmsLlmClient`는 공급자 이름(로그·예외 접두어)을 생성자로 받는다.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `LlmConfigTest#AC1_O1c_…`, `#AC2_O1c_…` | 컨텍스트 러너 |
| AC3 | `LlmConfigTest#AC3_O1c_…` | 컨텍스트 러너 |
| AC4 | `SpringAiGmsLlmClientTest#AC4_O1c_…`, `GmsLlmClientTest#AC4_O1c_…`, `LlmConfigTest`(로그 공급자) | 단위 (가짜 서버) |
| AC5 | `GuardedLlmClientTest#AC5_O1c_…` | Mapper 통합 |
| AC6 | `LlmPropertiesTest#AC6_O1c_…` | 바인딩 |
| AC7 | `ProdProfileGuardTest#AC7_O1c_…` | 컨텍스트 러너 |
| AC8 | `FallbackLlmClientTest`(기존 규칙) + `LlmConfigTest` 사슬 순서 | 단위 |
| AC9 | `AnalysisRequestView.spec.js` | Vitest |
| AC10 | 사람 확인 (dev DS-02-01, `local` + `LLM_PROVIDER=openai`) | 수동 실호출 |

## 8. 범위 밖

- 429 재시도·`Retry-After` 대기 (결정 3, dev 확인에서 429가 나면 follow-up)
- 평가 러너(`prompteval`)·시드 출처 대조(`seedSource`)의 공급자 선택 (GMS 그대로, 실행 계획 없음)
- Gemini를 생성 폴백으로 넣기, Claude API
- 사용량 통계 화면의 공급자별 집계 변경 (없음)

## 9. 결정 필요

(12-14 AskUserQuestion으로 정함)
1. 사슬 순서: **OpenAI → GMS(키 있을 때) → Ollama**
2. 동의 문구: **OpenAI로 전송, 게이트웨이는 장애 때만**
3. 429: **재시도 없이 다음 공급자로**

## 10. 구현 체크리스트

- [x] 브랜치 `feature/O-1c-openai-provider`
- [x] AC별 실패 테스트 작성
- [x] BE 구현 (green)
- [x] FE 문구 (green)
- [x] `.env.example`·`deploy/compose.yml`·`deploy/README.md`·`backend/CLAUDE.md`·08·01·06·09 문서
- [x] reviewer 지적 사항 반영 (dc9cd4a6), Codex ✅ e915abf (P2 1건 → #506)
- [x] PR CI 초록
- [ ] AC10 사람 확인
- [x] 상태 DONE (PR #505, 머지 전 완료 표시. AC10은 머지 뒤 사람 확인)
