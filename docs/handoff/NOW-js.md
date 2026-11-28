# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 06:37 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/NT-1-header-notifications

## 현재 기능

**NT-1 헤더 알림 기반 + 소셜 이벤트** `docs/specs/NT-1-header-notifications.md` (DONE 표시, 머지 대기) · 브랜치 `feature/NT-1-header-notifications` · **PR #264** · 로드맵 NT-1 11/28~11/29

## 진행

- ✅ 구현 AC1~16·contract 0건·ui-verifier·산출물. /pr-review verify all 통과, reviewer 반드시 수정 0 (권장 반영 5ddec33: NotificationType 공통 지정)
- ✅ Codex P2 2건 수정: 341143d(unread-count 늦은 응답 무효화, `stores/notifications.js`), 032cab4(모두 읽음 중 목록 다시 부르기, `NotificationBell.vue`) → **Codex ✅ 032cab4** (재리뷰 3회)
- ✅ 10단계 완료 표시 편집: spec DONE·체크리스트, 로드맵 NT-1 끝 11/29·넘겨주기 11/29·**CD-1 11/30~12/05로 당김**, 04-WBS·05-간트 같은 행, 결정로그 새 행
- ✅ CI 7개 초록 (head 032cab4). 완료 표시 커밋 push → 머지 대기

## 바로 다음 할 일

1. (완료) 완료 표시 커밋·PR 본문 갱신. 문서만 바뀌어 Codex는 032cab4 기준 COMPLETE 유지
2. `gh pr checks 264` 초록 확인
3. 사람이 GitHub에서 머지. 상대 PR(#263 L-1b)이 먼저 머지되면 `git merge origin/develop` 후 push로 CI 재확인 (V18·openapi.json)
4. 다음 항목 CD-1(11/30~, 카드 상세 내 수준 본문·요약, K-1 API 사용) `/spec CD-1`

## 막힌 점 / 결정 필요
- 없음. GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- 11/29 넘겨주기: A NT-2는 `NotificationType` 상수(A 블록) + `NotificationService.notify(...)` 한 줄 (spec 3절, PR #264 본문)
