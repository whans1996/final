# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-08 13:31 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-431-selfexplain-delete-race

## 현재 기능

**#431 내 말로 설명하기 삭제 경쟁 — PR #435 Codex ✅ 1fbe132 · develop 합침 후 CI 대기** (`feature/issue-431-selfexplain-delete-race`, head 1fbe132) · 이슈 #431 · WP-7b(PR #430, 12/08 머지) 후속

## 진행
- ✅ e70ea1e: `SelfExplainPanel.vue` `canSend`에 `!deleting`, `remove()`가 지울 id 보관 → 끝났을 때 `current.id`가 같을 때만 비우고 폴링 중지
- ✅ 1fbe132 (reviewer 권장 2): 겹친 삭제 실패 오류도 같은 id일 때만, 늦은 삭제 뒤 폴링 유지 확인(가짜 타이머)
- ✅ 테스트 3개 red→green, `SelfExplainPanel.spec.js` 14/14 · `verify.mjs all` 통과(e70ea1e) · reviewer 반드시 0
- 🔀 PR #435 (Closes #431, @whans1996 멘션) · Codex ✅ 1fbe132 (지적 없음) · #434 머지로 develop 합침

## 바로 다음 할 일
1. PR #435 CI 모두 초록이면 사람이 GitHub에서 머지 (Codex ✅ 1fbe132, 이후 develop 합치기·문서만)
2. 다음 #416: `QuizMapper.xml` wrongNotes SELECT에 `q.type, q.code` → `WrongNoteItemResponse` 두 필드 → openapi.json 재생성 → `WrongNoteItem.vue`에 `CodeBlock` (BE 테스트 먼저), 브랜치 `feature/issue-416-…` (develop에서)
3. 그다음 #429: `data/seed/concepts/jpa/association-mapping.md`·`persistence-context.md` reference를 Jakarta Persistence 명세로 교체
4. EV-3는 12/15~ (`origin/feature/EV-3-v3-eval`에 AC2·AC3 커밋 있음, 새 GMS 키 필요)

## 막힌 점 / 결정 필요
- 없음

## 주의
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- 실제 LLM 호출 금지(mock만)
- 레인 `final-v1` detached
