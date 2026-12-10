# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-10 22:26 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-15-spring-ai-chat

## 현재 기능
**WP-15 Spring AI·RAG 챗봇** — 완료 표시, 사람 머지 대기 (PR #452, `docs/specs/WP-15-spring-ai-chat.md` DONE, 이슈 #447)

## 진행 상태
- [x] AC1~AC16 구현·테스트, contract-checker 불일치 0, reviewer 반드시 1·권장 5 반영
- [x] Codex ✅ 2616b6f (재리뷰 4회, 1~3회차 P2 7건 고침, 4회차 P2 1건 → #453)
- [x] CI 초록 (E2E 첫 실패는 Maven Central 429 일시 장애)
- [x] 완료 표시: spec DONE, 로드맵·WBS·간트 WP-15 12/10, WP-14를 12/14 → 12/11로 당김
- [ ] 사람이 GitHub에서 PR #452 머지 (머지 전 develop 새 커밋이 있으면 `git merge origin/develop` → push → CI)
- [x] ui-verifier 통과·SC-07 스크린샷 (`SC-07-qa-chat-*.png`, BE는 local,demo로 다시 띄움)

## 바로 다음 할 일
1. 머지 뒤 다음 항목 WP-14 시연 자동화(12/11): `/spec WP-14` (`scripts/demo.mjs --demo` headed·PageDown·영상, 장면 2 URL 분석·사전 분석 전환·마무리 장면)
2. follow-up #453 (묻기 탭 전송 응답 중복 붙이기, `CodeQaPanel.vue` `send()`에서 `turns`에 같은 id면 붙이지 않기)

## 막힌 점
- 없음

## 주의
- `.harness/auth.json` 로그인 상태 만료(ui-verifier 중 refresh 회전) → 다음 화면 점검 전 다시 만들기. 데모 계정 상태는 `.harness/auth-wp15.json`
- bootJar +90.6MB (`openai-java-core` 74.9MB) — 배포 이미지 커짐, PR 본문에 적음
- 공통 파일 변경 → PR 본문 @JoonseobKim 멘션함
