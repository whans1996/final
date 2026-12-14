# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 12:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1c-openai-provider

## 현재 기능

O-1c OpenAI 직접 호출 공급자 · `feature/O-1c-openai-provider` · spec 작성 전 (12-14 결정, 결정로그 12-14 마지막 행)

## 진행

- [x] UC 묶음 6개(#495~#501) 12/14 머지 확인, 이슈 7개 닫힘
- [x] 첫 커밋: UC-1·4·5·6·7 끝 12/14, O-1c 새 행(12/15), UC-2 12/15~16·UC-3 12/16~17 당김, O-1b 의존 + O-1c·UC-2·UC-3 (로드맵·WBS·간트·기획서 7.8 24·7.9 5·결정로그·이슈 #485·#486)
- [ ] `/spec O-1c` → 승인 → `/implement O-1c`

## 바로 다음 할 일

`/spec O-1c`: `LlmConfig.providerClient()`에 `case "openai"` (기존 `SpringAiGmsLlmClient`를 base-url `https://api.openai.com/v1`·`OPENAI_API_KEY`로, `UsageLoggingLlmClient` 공급자 이름 `openai`), 사슬 `[OpenAI → GMS(키 있을 때) → Ollama]`, `application.yml` `llm.openai.*`, `.env.example`, `LlmConfigTest`, 08 문서 공급자 구성, 분석 요청 동의 문구(UC-5 N1~N3) 전송처 확인. 끝나고 dev 저장소 분석 1번 실호출(사람 요청, ~$0.15, 429 확인).

## 막힌 점

없음. GMS 잔여 5,540(key-info 만료 표시 12-09, 실제 12/24로 알려짐) → 비상용.

## 주의

- OpenAI 키는 사람이 `~/.vibenote/.env`의 `OPENAI_API_KEY`에 넣음(dh-home ✅, 호출 확인 `gpt-4.1-mini-2025-04-14`). 키는 채팅으로 받지 않는다
- `ANTHROPIC_API_KEY=`(Max 구독 토큰, API 키 아님) 줄은 사람에게 지우라고 안내함
- 하네스 이슈 #480·#500은 12/15 레인 후보 (사람 승인 뒤 `lane.mjs new`)
