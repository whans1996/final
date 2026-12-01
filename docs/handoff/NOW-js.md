# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 14:58 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-docs-sync

## 현재 기능

**ST-1 (일부) B 산출물 정리** · 브랜치 `feature/ST-1-b-docs-sync` · **PR #304** 열림 · Codex ✅ 48aa50a (문서만) · CI 하네스 job 확인 후 머지

## 진행

- ✅ 03 ERD: 작성 상태 V1~V20, 마이그레이션 이력에 V20(P-1b) 행, `Schema.sql`을 `export-schema.mjs`로 V20까지 재생성(테이블 31개)
- ✅ 06 작성 상태 줄에 Tailwind 이전 스크린샷(CD-1a·CD-1b·SC-21) 기록(B 화면 재촬영은 12/15 이후 ST-1에서 한 번에), 09 작성 상태 "남은 것"에서 SF-1 제거(이미 12-01 행에 반영됨)
- ✅ #303 follow-up(area:B): SC-21 삭제 확인이 참여자 0명에도 "0명의 참여 기록도…" 표시 → 기능 사이에 `feature/issue-303-...`로 처리

## 바로 다음 할 일

1. PR #304 CI 초록 확인 → GitHub에서 머지(본인) → `git switch develop && git pull`
2. 그다음 B 빈 기간(~12/09): #303 처리(`AdminChallengeListView.vue:220` 0명 분기 + `AdminChallengeListView.spec.js` 테스트 + F-24 spec AC12·06 SC-21), PR #301(상대 F-26b) 리뷰 요청 확인, #267 상대 답 오면 닫기
3. 12/08 A→B E-2 넘겨받기 → EV-2 준비, 12/10 K-3d 넘겨받기 → SF-2 (`docs/specs/SF-1-seed-review-batch1.md` 9절 ③ 형식)

## 막힌 점 / 결정 필요

- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- Playwright 촬영: refresh 쿠키는 1회용. 첫 이동은 `networkidle`까지 기다리고 이동마다 storageState 저장
- SF-2도 SF-1 부록 형식과 작업표(`.harness/sf1/` 방식, `build.mjs` 뒤 반드시 `fill.mjs`)를 쓴다
