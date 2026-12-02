# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 12:40 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1b-not-mine

## 현재 기능

**T-1b 면접 "내가 안 만든 부분"(`NOT_MINE`) 질문** · 브랜치 `feature/T-1b-not-mine` · spec `docs/specs/T-1b-interview-not-mine.md` APPROVED · 사용자 지시: 머지 전까지 진행

## 진행
- ✅ AC1 담당 폴더 찾기 (`TeamOwnershipReader`, V23 `owned_paths`) `0240ad8`
- ✅ AC2~AC7 BE: 프롬프트 입력·파서·생성기·저장·응답 `ownedPaths`·프롬프트 3개·fixture 10문항 `4cb05c8`
- ✅ AC8·AC9 FE: NOT_MINE 묶음·담당 칩·안내, 산출물(ERD·화면 설계서·요구사항·DS-06) `0e367ef`
- ✅ contract-checker 0건, 실제 앱(8081·5174) mock 종단 확인: 담당 있음 9문항(NOT_MINE 1, 근거 담당 밖)·없음 8문항
- 🟡 reviewer·ui-verifier 실행 중 → 지적 반영 → `/pr-review` (PR 생성·Codex)

## 바로 다음 할 일
1. reviewer 지적 반영, ui-verifier 스크린샷 4장(`docs/산출물/screens/SC-07-interview-not-mine-*`, `-no-ownership-desktop`)을 `06-화면설계서.md` SC-07 면접 준비 절에 표로 추가
2. `/pr-review` → PR 본문 `Roadmap: T-1b`, 완료 표시(로드맵·WBS·간트 T-1b 실제 날짜, spec DONE)
3. 정리: `frontend/.vite-8081.config.mjs`(임시, 커밋 안 함) 삭제, 8081·5174 서버 종료

## 막힌 점 / 결정 필요
- 없음

## 주의
- 12:23 `.claude/worktrees/k2a`(다른 세션 K-2a)에서 하네스 테스트가 실제 저장소를 건드림: `core.bare=true`(되돌림), `feature/K-2a-ncs-catalog`에 테스트 커밋 `94428c70 init`, 브랜치 `feature/x`. K-2a 복구는 사용자 확인 대기 (정상 커밋 `37dee914`)
- 8080·5173은 T-1a 때 띄운 옛 서버(종료 권한 거부). 점검은 8081·5174, 점검 데이터 `.harness/t1b-setup.mjs`
- #278 시간 기준 테스트가 pre-push에서 실패할 수 있다
