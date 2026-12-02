# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 11:57 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1a-team-project

## 현재 기능

**T-1a 팀 프로젝트** · 브랜치 `feature/T-1a-team-project` · **PR #317 머지 대기** (Codex ✅ 7667795, CI Backend 검증 대기) · spec DONE · Closes #201 #203

## 진행
- ✅ BE AC1~AC11 · FE AC12~AC19 · 리뷰 반영 · 스크린샷 · contract-checker·reviewer·ui-verifier 통과
- ✅ Codex: 1차 실패 → 재요청 → P2 1건(TeamAnalysisPicker 더 보기 종료) 수정 → COMPLETE 7667795
- ✅ 완료 표시: spec DONE (PR #317), 로드맵·WBS·간트 T-1a 12/02, **T-1b 12/06~12/08 → 12/03~12/05로 당김** (결정로그 12-02)

## 바로 다음 할 일
1. CI 초록 확인 (`gh pr checks 317`) → 사용자가 GitHub에서 PR #317 머지 (머지 전 develop에 새 커밋이 있으면 `git merge origin/develop` → push → CI 재확인). 머지되면 #201·#203은 close-issues가 닫는다
2. `/clear` → `/pickup` → `/spec T-1b` (12/03~12/05, Opus/high): `InterviewCategory`에 `NOT_MINE`, `prompts/interview/{beginner,junior,senior}.md`에 담당 폴더 전달(`team_project_ownerships`, 분석 project의 source_url = team_projects.source_url), 근거 파일이 담당 안이면 버림, mock fixture

## 막힌 점 / 결정 필요
- 없음

## 주의
- #278 시간 기준 테스트가 pre-push에서 다시 실패 (StructureWorkloadTest 2개 새로 추가 기록). 로컬 서버를 띄운 채 push하지 않는다
- 로컬 DB에 화면 점검용 회원·팀(id 3)·팀 프로젝트(id 3)가 있다 (local 프로필 DB만)
