# NOW — 김동환 동시 세션 레인 `ux-18`

> 레인 `ux-18`(worktree `.claude/worktrees/ux-18`) 세션 전용. 같은 사람의 메인 작업 트리 세션은 `docs/handoff/NOW-dh.md`, 다른 레인은 `NOW-<key>.<레인>.md`를 쓴다 (#372). 덮어쓰는 파일이다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs`가 쓴다. 이 레인 브랜치가 develop에 머지되면 다음 브랜치에서 `node scripts/lane.mjs prune`으로 지운다. 상대 파일은 읽기만 한다.
갱신: 2026-12-24 00:14 · 작업자: whans1996 · PC: dh-ssafy · 브랜치: feature/UX-18-demo-fix

## 현재 기능
UX-18 배포 뒤 점검 (`docs/specs/UX-18-way-map-ui.md` 7절, 브랜치 `feature/UX-18-demo-fix`). 새 UI 본체는 PR #633으로 머지됨

## 진행
- ✅ `deploy-1223d`로 재배포, `preflight.sh` 경고 0개. 서버 `.env`의 IMAGE_TAG도 고침. 배포 직전 백업 `db-20261223-144331.sql.gz`, 되돌릴 태그 `deploy-1223c`
- ✅ 배포 사이트에서 로그인 전·뒤 화면과 시연 장면을 실제 데이터로 확인. 면접 채점(실제 AI) 15.7초
- 🔨 시연 대본 고침: 채점 25초까지 기다림, 확인 문제 정답 고르기 `--picks 2,1,1`, 길 완성 2초 기다림
- ✅ 시연 계정 "내 말로" 통과(네 단계 모두 끝남). 말할 대본 `docs/산출물/발표/시연-대본.md`

## 바로 다음 할 일

1. PR #634 (Codex COMPLETE) 사람이 머지. 서버 재배포는 필요 없다
2. (선택) 폰 크기 그림 중 로그인 화면은 아직 mock이다. 12-24에 PC 17장면·폰 7장면은 실제 AI 결과로 바꿨다
3. 발표 PC에서 머지된 develop으로 `scripts/demo-setup.cmd` (분석 8, 정답 2,1,1) → "시연 녹화"
4. 마이크 면접 답: 12-24 배포 사이트에서 확인(받아쓰기·채점 12.5초·길 완성). 발표 PC 마이크로 한 번 더

## 막힌 점

- 없음
## 주의

- 12-24 복습에 카드 한 장(의존성 주입)을 넣어 두었다. 시연 전에 "완료"로 넘기면 장면 8이 비어 보인다
- 발표 자료는 `docs/산출물/발표/src/`에서 고치고 `build.mjs`(HTML)·`export.mjs`(PDF·PPT)
