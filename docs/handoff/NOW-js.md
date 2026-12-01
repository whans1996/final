# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 13:49 · 작업자: JoonseobKim · PC: js-home · 브랜치: develop

## 현재 기능

**없음 — #243 관리자 챌린지 화면 Tailwind 이전 PR #299 머지(12/01 13:48)** · 다음 B 항목 SF-2(12/10~12/11)는 K-3d 대기 · 지금 `develop`

## 진행

- ✅ PR #299: 관리자 챌린지 view 2개 + A 컴포넌트 3개 → 토큰 클래스, `tailwindMigration.spec.js` 44개, 결정로그·로드맵·WBS·CD-1b spec 반영. CI ✅ · Codex ✅ `71889cf`
- ✅ #243 댓글: 진행 알림 + 담당자를 whans1996으로 옮길지 질문 (답 대기, 이슈는 열어 둠 — FOLLOW_SYSTEM은 AM-1 뒤 A)
- ⏭️ 화면 확인·SC-21 스크린샷 못함 (`.harness/auth.json` 로그인 만료) → ST-1 스크린샷 재촬영 때 SC-21(목록·수정·삭제 대화상자) 교체, 다크 1장 포함

## 바로 다음 할 일

1. `/clear` → `/pickup`. B의 12/02~12/09가 빈 기간: 사용자와 정한다 (후보: #267 상대 확인 답 오면 닫기, ST-1 스크린샷 미리 찍기 — `node <scratchpad>/save-login.mjs`로 ADMIN `.harness/auth.json` 다시 만든 뒤 ui-verifier)
2. 12/08 A→B E-2 넘겨받기 → EV-2 준비, 12/10 K-3d 넘겨받기 → SF-2 (`docs/specs/SF-1-seed-review-batch1.md` 9절 ③ 형식)

## 막힌 점 / 결정 필요 — 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- SF-2도 SF-1 부록 형식과 작업표(`.harness/sf1/` 방식, `build.mjs` 뒤 반드시 `fill.mjs`)를 쓴다
- 이 NOW 갱신은 develop 위 미커밋이다 → 다음 브랜치 첫 커밋에 넣는다
