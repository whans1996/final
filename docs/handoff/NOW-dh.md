# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 12:45 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1b-not-mine

## 현재 기능

**T-1b 면접 "내가 안 만든 부분"(`NOT_MINE`) 질문** · 브랜치 `feature/T-1b-not-mine` · spec `docs/specs/T-1b-interview-not-mine.md` APPROVED · 사용자 지시: 머지 전까지 진행

## 진행
- ✅ AC1~AC9 구현·테스트 (`0240ad8` AC1, `4cb05c8` BE, `0e367ef` FE·산출물)
- ✅ contract-checker 0건, ui-verifier 0건(스크린샷 4장 `docs/산출물/screens/SC-07-interview-not-mine-*`·`-no-ownership-desktop`), reviewer 반드시 0·권장 4 모두 반영 `44c3ae6`
- 🟡 `/pr-review`: `node scripts/verify.mjs all` 실행 중, PR 설명 `.harness/pr-T-1b.md` 작성됨 (Roadmap: T-1b 검사 통과, 스크린샷 자리 `SCREENS_PLACEHOLDER`)

## 바로 다음 할 일
1. verify all 통과 확인 → `git push` → `node scripts/pr-screens.mjs SC-07`로 스크린샷 Markdown을 `.harness/pr-T-1b.md`의 `SCREENS_PLACEHOLDER` 자리에 → `gh pr create --base develop --title "feat(T-1b): 면접 '내가 안 만든 부분' 질문 (담당 폴더 → NOT_MINE)" --body-file .harness/pr-T-1b.md`
2. `node scripts/codex-review.mjs <PR> --request --wait --status`(백그라운드) → Codex 루프
3. COMPLETE + CI 초록 → 완료 표시 커밋: spec DONE, 로드맵·WBS·간트 T-1b 12/02~12/02(계획 12/03~12/05에서 당김) + 뒤 항목 재조정

## 막힌 점 / 결정 필요
- 없음

## 주의
- 12:23 `.claude/worktrees/k2a`(다른 세션 K-2a)에서 하네스 테스트가 실제 저장소를 건드림: `core.bare=true`·repo `user.name` 사라짐(둘 다 되돌림), `feature/K-2a-ncs-catalog`에 테스트 커밋 `94428c70 init`, 브랜치 `feature/x`. K-2a 복구는 사용자 확인 대기 (정상 커밋 `37dee914`)
- 8080·5173은 T-1a 때 띄운 옛 서버(종료 권한 거부). 점검 데이터 스크립트 `.harness/t1b-setup.mjs`(8081)
- #278 시간 기준 테스트가 pre-push에서 실패할 수 있다
