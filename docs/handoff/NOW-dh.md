# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-16 03:10 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/NU-1h-rest-mobile

## 현재 기능

NU-1h 새 UI ⑧ 함께·계정·설정·관리자·모바일 · spec `docs/specs/NU-1-new-ui-question-path.md` AC-H1~H4 + AC-G · 브랜치 `feature/NU-1h-rest-mobile` · PR #527 · Opus/high
이전 NU-1d PR #524: CI 초록·Codex COMPLETE(b925c66), 머지는 사람. 병렬 레인 nu-1e·nu-1g 폴더·NOW는 건드리지 않는다

## 진행

- [x] AC-H1~H3 구현 + reviewer 반영 `3f9246a6`, 문서·스크린샷 96장 `02bd6fda` (가로 스크롤 0), demo `--ci` 6장면 통과
- [x] PR #527 열림. Codex P2 1건(설정 목차가 고정 헤더 뒤) + CI 하네스(새 `components/admin/` CODEOWNERS 주인 없음) → `4eeeef57`에서 고침 (목차 top-20, 절 scroll-mt-20, 테스트 `NU1h AC-H3 목차와 절 이동 위치는 … (Codex)`)
- [x] PR #527 CI 초록·Codex COMPLETE(4eeeef5), 완료 표시(spec·로드맵·WBS·간트 12/16)
- [x] AC-H4 390×844 모바일 5화면 가로 스크롤 없음 (develop 상태, NU-1e·f·g 머지 뒤 다시)

## 바로 다음 할 일

1. 사람이 PR #524·#527을 GitHub에서 머지 (둘 다 로드맵·WBS·간트 NU-1h 행을 고쳐 나중 것은 `git merge origin/develop` 때 충돌 → NU-1h 행은 #527 값(12/16~12/16 완료)으로)
2. NU-1e·f·g 머지 뒤 390×844 모바일 5화면(대시보드·파일 탭·오늘 복습·퀴즈·면접) 보드 모양 다시 확인 (ST-1 스크린샷 재촬영과 함께)

## 막힌 점 · 주의

- 결정 필요(사람): NU-1d 투어 자동 넘김 화면 밖 예외, NU-1c 로고 "2." 읽힘, NU-1h 보드 지정 포인터 연출·로그인 bare, 보드 문구(관리자 홈·신고 머리·설정·로그인 리드)
- BE는 `ADMIN_BOOTSTRAP_EMAIL=bear@example.com`·`local,demo`·DB vibenote_e2e로 실행 중 (끝나면 정리)
- 흔들리는 테스트 #519·LoginView "redirect 없으면 대시보드" 시간 초과: pre-push 거부되면 한 번 다시 push
