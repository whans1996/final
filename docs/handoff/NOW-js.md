# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-13 02:36 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/common-progress-1213

## 현재 기능

**W4 주간 점검 `/progress` — PR #481 (docs) · CI 대기** (`feature/common-progress-1213`). 직전 #416 오답 노트 코드는 PR #437로 12/13 02:21 머지, 이슈 닫힘

## 진행
- ✅ weekly.mjs, 로드맵 판정으로 `docs/진행현황.md` 덮어쓰기: spec 93 DONE · T0 30/32(WP-14·O-1b) · T1 37/38(EV-3) · 동결 12/14 그대로
- ✅ WBS 실적(O-1a·WP-9·WP-11·PL-1·WP-4 깨진 행·ST-1 🟡)·간트(WP-10 done·ST-1 active), 작업로그 W3 보관, 07·Schema.sql(V66) 재생성
- ⏭ 노션 대시보드: B 계정 노션 연결로는 페이지 접근 불가(object_not_found) → 건너뜀

## 바로 다음 할 일
1. `gh pr checks 481` 초록 → 사람이 GitHub에서 머지 (docs 예외, Codex 루프 생략)
2. #451 O-1a 시험 배포: 김동환에게 초대 코드 받아 `https://waycode-app.duckdns.org` 가입(코드·비밀번호 저장소에 안 씀), ST-1(12/15~)에서 B 화면 확인 → ST-1 PR에 `Closes #451`
3. EV-3(12/15~12/16): 새 GMS 키 확인(재발급 기록 없음) → `git switch feature/EV-3-v3-eval && git merge origin/develop`(600커밋 넘게 뒤) → spec `docs/specs/EV-3-v3-eval.md` APPROVED 이어서
4. ST-1 B 산출물: 03 ERD 머리말("V1~V28 반영" → V66)·최종 이미지, 06 재촬영, 09 EV-3 기록

## 막힌 점 / 결정 필요
- 새 GMS 키 (사람)

## 주의
- 로컬 `feature/issue-416-wrongnote-code`에 push 안 된 NOW 커밋 1개(머지 뒤라 버려도 됨)
- 레인 `final-v1` detached·NOW 없음 → 필요 없으면 `node scripts/lane.mjs done final-v1 --abandon`
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- 실제 LLM 호출 금지(mock만)
