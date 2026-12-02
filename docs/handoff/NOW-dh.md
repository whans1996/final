# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 22:36 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-2b-ncs-learning

## 현재 기능

**K-2b NCS 능력단위 기준 학습** · 브랜치 `feature/K-2b-ncs-learning` · spec `docs/specs/K-2b-ncs-learning.md` **APPROVED** (12-02) · 로드맵 K-2b 12/03~12/05 · Opus/high · 사용자: 머지 전까지 진행

## 진행
- ✅ BE AC1~AC9 `dafe293`, FE AC10~AC13 `0656798`, contract-checker 불일치 0, ui-verifier SC-04·SC-11 문제 0(스크린샷 커밋)
- ✅ reviewer: 반드시 수정 0, 권장 7 중 6 반영(탈퇴 회원 401, AC9 테스트, details 열 때 마운트, 날짜 비면 비활성·오늘 바뀌면 되돌림, spec AC6·8·13·7절, 결정로그) · 1건 #329 (다른 날짜 동시 담기 TODO 중복, 복습 계획 공통)
- ✅ PR 설명 `.harness/pr-K-2b.md` (스크린샷 칸 `SCREENSHOTS_PLACEHOLDER`)

## 바로 다음 할 일
1. push 뒤 `node scripts/pr-screens.mjs SC-04 SC-11` 출력으로 `.harness/pr-K-2b.md`의 placeholder 교체, 후속 작업에 #329
2. `gh pr create --base develop --title "feat(K-2b): NCS 능력단위 기준 학습 (학습 현황·팀 약점·복습 담기)" --body-file .harness/pr-K-2b.md`
3. `node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드 → COMPLETE면 완료 표시 커밋(spec DONE, 로드맵·WBS·간트 K-2b 끝 날짜). 머지는 사용자

## 막힌 점 / 결정 필요
- 없음

## 주의
- NcsUnitPicker.vue(B 파일) title prop → PR 본문 공통 코드 변경에 @JoonseobKim (초안에 적음)
- BE(8080 local)·FE(5173) 이 세션이 띄움. 로컬 DB에 V26, ui-verifier 점검 계정 uicheck-k2b@example.com(id 31)
- bash heredoc·node -e 안의 백틱·`$` 는 깨진다 → Edit 도구나 'EOF' heredoc 스크립트 파일로 쓴다
