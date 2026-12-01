# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 14:23 · 작업자: JoonseobKim · PC: js-home · 브랜치: develop

## 현재 기능

**없음 — ST-1 (일부) SC-21 스크린샷 PR #300 머지(12/01 14:22)** · 다음 B 항목 SF-2(12/10~12/11)는 K-3d 대기 · 지금 `develop`

## 진행

- ✅ PR #300: 화면 설계서 SC-21 절에 CD-1b 스크린샷 8장(목록·수정 라이트/다크 데스크톱 + 다크 모바일, 삭제 확인 라이트/다크), CD-1b spec #243 줄에 위치. CI ✅ · Codex ✅(문서만)
- ✅ js-home: 새 가입 계정을 ADMIN으로 승격(`ADMIN_BOOTSTRAP_EMAIL`), `.harness/auth.json` 유효(ui-check 통과). 로컬 DB에 `[시연]` 챌린지 3개(id 4~6)

## 바로 다음 할 일

1. `/clear` → `/pickup`. B 빈 기간(~12/09) 후보: ST-1 다른 화면 스크린샷 미리 찍기(`.harness/auth.json` 그대로 사용, `node scripts/ui-check.mjs <route> --storage .harness/auth.json`), B 산출물 03·06·09 정리, #267 상대 확인 답 오면 닫기
2. 12/08 A→B E-2 넘겨받기 → EV-2 준비, 12/10 K-3d 넘겨받기 → SF-2 (`docs/specs/SF-1-seed-review-batch1.md` 9절 ③ 형식)

## 막힌 점 / 결정 필요

- 사용자 결정 대기: SC-21 삭제 대화상자가 참여자 0명에도 "참여자 0명의 참여 기록도…" 표시(F-24 AC12 문구) → follow-up 이슈로 남길지

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- Playwright 촬영: refresh 쿠키는 1회용. 첫 이동은 `networkidle`까지 기다리고 이동마다 storageState 저장 (앱 시작 refresh 도중 이동하면 세션 무효)
- SF-2도 SF-1 부록 형식과 작업표(`.harness/sf1/` 방식, `build.mjs` 뒤 반드시 `fill.mjs`)를 쓴다
- 이 NOW 갱신은 develop 위 미커밋이다 → 다음 브랜치 첫 커밋에 넣는다
