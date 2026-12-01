# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 14:18 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-sc21-screens

## 현재 기능

**ST-1 (일부) SC-21 스크린샷** · 브랜치 `feature/ST-1-sc21-screens` (push 완료 `fd79686`, PR 생성 전 사용자 확인 대기) · 다음 B 항목 SF-2(12/10~12/11)는 K-3d 대기

## 진행

- ✅ 화면 설계서 SC-21 절에 CD-1b 스크린샷 8장 (목록·수정 라이트/다크 데스크톱 + 다크 모바일, 삭제 확인 라이트/다크). SC-20 CD-1b와 같은 형식: 데스크톱 1280x900 1배, 모바일 375x812 2배, 보이는 영역만, Vue DevTools 버튼 숨김
- ✅ 로컬 DB에 `[시연]` 챌린지 3개 등록 (예정 1개·이미지 2개), 수정·삭제는 `[시연] 12월 퀴즈 챌린지`(id 6)
- ✅ js-home ADMIN: 새로 가입한 계정을 `~/.vibenote/.env` `ADMIN_BOOTSTRAP_EMAIL`로 승격 (BE 재기동). `.harness/auth.json` 다시 만듦 (ui-check 통과)
- 촬영 스크립트: scratchpad `save-login.mjs`(창을 띄워 사람이 로그인 → 로그인 화면이 아니면 `/admin/challenges`로 가서 저장)·`shoot-sc21.mjs`(한 컨텍스트, 이동마다 storageState 저장)

## 바로 다음 할 일

1. 사용자 확인 뒤 `gh pr create --base develop --title "docs(ST-1): SC-21 관리자 챌린지 Tailwind 이전 스크린샷" --body-file .harness/pr-ST-1-sc21.md` → `gh pr checks` → `node scripts/codex-review.mjs <PR> --request --wait --status`(백그라운드). verifier(harness)·reviewer 통과, reviewer 권장 3건 반영(`fd79686`)
2. 남은 빈 기간(~12/09): ST-1 다른 스크린샷 미리 찍기 또는 B 산출물 03·06·09 정리. 12/08 E-2 → EV-2 준비, 12/10 K-3d → SF-2

## 막힌 점 / 결정 필요 — 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- refresh 쿠키는 1회용이다: Playwright로 찍을 때 앱 시작 직후(refresh 요청 중) 다른 주소로 이동하면 새 쿠키를 받기 전에 페이지를 떠나 세션이 무효가 된다 → 첫 이동은 `networkidle`까지 기다리고, 이동할 때마다 storageState를 저장
- 삭제 대화상자가 참여자 0명에도 "참여자 0명의 참여 기록도…"라고 표시함 (spec AC12 문구 그대로, 고칠지 미정)
- SF-2도 SF-1 부록 형식과 작업표(`.harness/sf1/` 방식, `build.mjs` 뒤 반드시 `fill.mjs`)를 쓴다
