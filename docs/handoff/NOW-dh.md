# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-12 15:17 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-429-data

## 현재 기능
**남은 follow-up ⑤ 데이터** (`feature/issue-429-data`, ④ 브랜치 56f60d6 위 — 머지 충돌 방지 사슬). Closes #429 #396. 다섯 묶음의 마지막.
앞 PR 모두 CI 초록·Codex ✅: #475 → #476 → #477 → #478(④ 견고성, 56f60d6) 순서로 사람이 머지.

## 진행 상태
- [x] #429 37cd93f: DS-01에 Hibernate ORM 7 User Guide(7.0부터 Apache-2.0, 12-12 LICENSE 확인) 등록, jpa 카드 2장 reference → User Guide `#associations`·`#pc`, R__seed 재생성, 09 표·변경 이력, WP-7 spec 한 줄. ③ 출처 판정은 실제 LLM이라 돌리지 않음(사람 요청 시 `seedSource`)
- [x] #396 d9ce5c5: `job-roles.json` 직무마다 `titleKeywords`, `JobPostingService.select(postings, today, keywords)`가 키워드 공고 먼저→마감일 순, `JobRoles` 필수 검사, 테스트 `JobPostingServiceTest#이슈396_*`·`JobRolesTest#이슈396_*`, WP-8 AC17·07·09·결정로그
- [x] reviewer 반드시 0·권장 6 반영 (키워드 직무 전용 말로, 회사명 DB 제외, 빈 키워드 테스트, Javadoc·WP-8:67·09 비고)
- [x] PR #479. Codex P2 1건(③ 코드 `FlowStepScope`: 만든 뒤 선별에 더한 파일 단계가 남에게 가려짐) → 경로로 찾아 보이게 고침, `FlowStepScopeApiTest#이슈468_Codex_*`, WP-1 AC3 문장
- [ ] push → Codex 재리뷰. #478은 CI 초록·Codex ✅ 56f60d6

## 바로 다음 할 일
1. `git push`(background) → `node scripts/codex-review.mjs <PR> --request --wait --status`
2. 다섯 묶음 끝나면 NOW·작업로그(`stamp.mjs --append-log`) 정리, /clear 권함

## 막힌 점
- 없음

## 주의
- 브랜치 오갈 때 FE node_modules를 그 브랜치 lock에 맞춘다(③ 이후 mermaid 없음)
- 테스트에서 concepts를 넣을 때 source 'SEED'는 쓰지 않는다(시드 검사 테스트와 DB 공유)
- PC 메모리: push 전체 검증 중 다른 큰 작업 금지(두 번 중단됨)
