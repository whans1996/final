# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-08 00:20 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-7b-seed-cards

## 현재 기능

**WP-7b 마지막 PR** (`feature/WP-7b-seed-cards`) — ✅ AC37 · ✅ 2.6 AC32·AC33 내 말로 설명하기 BE·FE → 다음 `/pr-review` · spec `docs/specs/WP-7-learning-loop.md` 2절 [나중]

## 진행
- ✅ AC37 (1cd65d3·24ad752): 카테고리 15종(html·css·jpa), 새 카드 20장 220장, 검수 에이전트 대조
- ✅ AC32·AC33 BE (57f9e9a): `concept/selfexplain/*`, V56(V44 표 ALTER: level·error_code·deleted_at), `SELF_EXPLAIN` 단계·schema·prompts 3·fixture, 하루 20회 `CONCEPT_004`·사용량 네 번째, `CONCEPT_006`, 재시작·감시 복구, openapi.json
- ✅ AC32·AC33 FE (b8db96c): `SelfExplainPanel`(usePolling 2초·지난 설명·지우기·429/400/FAILED), 카드 상세·오늘 복습(답 보기 전) 붙임, `GradeButtons` `suggested` 강조, 사용량 라벨. FE 880 green
- ✅ 문서: spec 9절 "2.6 묶음" 결정, 06 화면 설계서 SC-10·SC-40, 08 AI 활용 `self_explain` 행, ERD V56

## 바로 다음 할 일
1. `/pr-review` (verifier 전체·reviewer·contract-checker(새 API 4개)·ui-verifier(/concepts/:id 내 말로 설명하기, /review 제안 강조)) → 지적 반영
2. 완료 표시 커밋: spec 상태 줄에 WP-7b PR 번호 더하기·체크리스트, `docs/로드맵.md` WP-7b 끝 날짜(머지일)·WBS(04)·간트(05), 결정로그 한 줄(AC37 카테고리 15종·AC32 soft delete)
3. PR 본문 `Roadmap: WP-7b`·`Closes #412`·"공통 코드 변경"(프롬프트 concept 3종·시드 카드·analysis/usage·AnalysisRecovery·StuckJobWatchdog·LlmStage·ErrorCode) @whans1996 멘션

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- 실제 LLM 호출 금지(mock만). self_explain 프롬프트 실호출 평가는 사람이 요청할 때만
- 레인 `final-v1` detached
