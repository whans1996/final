# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 12:58 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1b-not-mine

## 현재 기능

**T-1b 면접 "내가 안 만든 부분"(`NOT_MINE`) 질문** · 브랜치 `feature/T-1b-not-mine` · **PR #318 머지 대기** (Codex ✅ 198acf9 지적 없음, CI 확인) · spec DONE

## 진행
- ✅ AC1~AC9 (BE 담당 폴더 찾기·프롬프트·파서·`owned_paths` V23 / FE NOT_MINE 묶음·담당 칩·안내), contract-checker·ui-verifier 0건, reviewer 권장 4 반영
- ✅ 완료 표시: spec DONE (PR #318), 로드맵·WBS·간트 T-1b 12/02 (계획 12/03~12/05에서 당김, 결정로그 12-02). 의존 항목 없어 재조정 없음

## 바로 다음 할 일
1. CI 초록 확인 (`gh pr checks 318`) → 사용자가 GitHub에서 PR #318 머지 (머지 전 develop에 새 커밋이 있으면 `git merge origin/develop` → push → CI 재확인)
2. `/clear` → `/pickup` → 같은 트랙 다음 항목 `node scripts/roadmap.mjs --next --after T-1b` (I-1b 면접 답변 AI 피드백 또는 I-2, 12/02~12/08, Opus/high) `/spec`

## 막힌 점 / 결정 필요
- K-2a 작업 공간 오염 복구 여부 (사용자 확인 대기): `feature/K-2a-ncs-catalog`의 테스트 커밋 `94428c70 init`(정상 `37dee914`), 브랜치 `feature/x`, `.claude/worktrees/k2a` HEAD

## 주의
- 12:23 k2a 작업 공간에서 하네스 테스트가 실제 저장소 설정을 바꿈: `core.bare=true`·repo `user.name` 사라짐 → 둘 다 되돌림. 원인 조사는 #319
- 8080·5173은 T-1a 때 띄운 옛 서버(종료 권한 거부, 사람이 끈다). 점검 데이터 스크립트 `.harness/t1b-setup.mjs`(8081)
- #278 시간 기준 테스트가 pre-push에서 실패할 수 있다
