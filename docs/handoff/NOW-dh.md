# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 13:23 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/O-1c-openai-provider

## 현재 기능

O-1c OpenAI 직접 호출 공급자 · `feature/O-1c-openai-provider` · spec APPROVED(`docs/specs/O-1c-openai-provider.md`) · 구현 중 (사용자 지시 "머지전까지 진행해")

## 진행

- [x] spec 작성·승인 (결정 3개: 사슬 OpenAI→GMS(키 있을 때)→Ollama, 문구 OpenAI 전송·장애 때 게이트웨이, 429는 재시도 없이 폴백)
- [x] BE: `LlmProperties.OpenAi`(+`compatible()`), `LlmConfig.openAiCompatible(Compatible…)`·`case "openai"`, 클라이언트 2종 공급자 이름 생성자, `LlmBudgetMapper` openai, `ProdProfileGuard` OPENAI_API_KEY, yml `llm.openai.*`
- [x] FE: 분석 요청 동의 문구·`terms.js` 4절, 약관 버전 2026-12-14(FE·yml·BE 테스트 5곳)
- [x] 문서: .env.example, deploy/compose.yml(기본 openai)·README, backend/CLAUDE.md, 01(O-1c 행)·06·08 1.1·09
- [ ] `node scripts/verify.mjs be` 전체 green 확인 → 커밋 → reviewer → PR(@JoonseobKim: terms.js·compose) → Codex 루프

## 바로 다음 할 일

BE 전체 검증 결과 확인 (실패면 `LlmConfigTest`·`LlmPropertiesTest`의 `AC*_O1c_*`부터). green이면 `feat(O-1c): …` 커밋, `/pr-review` 절차로 PR. 머지는 사람이 한다. 머지 뒤 AC10: dev 저장소 분석 1번(`LLM_PROVIDER=openai`, 사람 요청).

## 막힌 점

없음.

## 주의

- OpenAI 키는 사람이 `~/.vibenote/.env` `OPENAI_API_KEY`에 넣음(dh-home ✅). 키는 채팅으로 받지 않는다
