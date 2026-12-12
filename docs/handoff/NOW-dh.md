# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-12 16:01 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-429-data

## 현재 기능
**남은 follow-up 다섯 묶음 끝** (12-11 사용자 지시 "남의 것까지 다 처리"). 모두 PR로 올라가 사람 머지만 남음.

## 진행 상태
- [x] ① #475 · ② #476 · ③ #477 · ④ #478(#473·#386·#376) · ⑤ #479(#429·#396) — 모두 Codex ✅
- [x] #479 Codex P2(③ 코드 `FlowStepScope`, 만든 뒤 선별에 더한 파일 단계가 남에게 가려짐)는 #479에서 고침 e7a1aa5 → Codex ✅. #477 단독으로는 그 수정이 없으니 사슬 끝까지 머지해야 함
- [x] #396 키워드 실측(12-12, 사람이 고용24 키 넣음, 로컬 BE `local,demo`로 여섯 직무 조회·원문 미보관): 응용SW·보안 5/5, UI/UX에 디자이너·디자인 추가 → Codex ✅ 845d6eb
- [x] #429 Gemini 출처 대조(사람 요청): 연관관계 34/0/17(어긋남 0). 영속성 컨텍스트는 reference를 `#pc-managed-state`로 좁힘, 재판정은 Gemini 형식 오류로 실패 → 나중에 GMS로 `./gradlew seedSource -Pcard=jpa/persistence-context`

## 바로 다음 할 일
1. 사람: GitHub에서 **#475 → #476 → #477 → #478 → #479** 순서로 머지 (사슬이라 이 순서면 충돌 없음, 각 PR 본문 "머지 순서" 절)
2. 머지 뒤 `gh issue list --label follow-up`로 Closes 이슈(#473 #386 #376 #429 #396 등)가 닫혔는지 확인, 안 닫혔으면 `gh issue close <n> --comment "PR #<번호>로 해결"`
3. 다음 로드맵 항목 WP-14 시연 자동화(`feature/WP-14-demo-mode`, develop 합친 뒤 이어 감) — 새 세션에서 /pickup

## 막힌 점
- 없음

## 주의
- 브랜치 오갈 때 FE node_modules를 그 브랜치 lock에 맞춘다(③ 이후 mermaid 없음)
- 테스트에서 concepts를 넣을 때 source 'SEED'는 쓰지 않는다(시드 검사 테스트와 DB 공유)
- PC 메모리: push 전체 검증 중 다른 큰 작업 금지
- 로컬 DB는 demo 마이그레이션이 들어 있어 BE는 `--spring.profiles.active=local,demo`로 띄운다(local만이면 Flyway 검증 실패)
