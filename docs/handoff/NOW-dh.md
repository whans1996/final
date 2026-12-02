# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 11:12 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/T-1a-team-project

## 현재 기능

**T-1a 팀 프로젝트** · 브랜치 `feature/T-1a-team-project` · spec `docs/specs/T-1a-team-project.md` APPROVED (12-02) · 로드맵 T-1a 12/02~12/05 · #201·#203 흡수

## 진행
- ✅ BE AC1~AC11 `e8bb537` · FE AC12~AC19 `b5c70a6` · 리뷰 반영 `49d7608` · SC-23·SC-29 스크린샷 `f0d7b80`
- ✅ contract-checker 불일치 없음, reviewer 반드시 1·권장 7 반영, ui-verifier 실질 문제 0 (SC-23·SC-29·없는 프로젝트, 375px, 다크)
- 🟡 push 중 (pre-push 전체 검증) → PR 생성 전

## 바로 다음 할 일
1. push 끝나면 `node scripts/pr-screens.mjs SC-23 SC-29` 출력 → `.harness/pr-T-1a.md` `## 스크린샷`에 붙이기 → `gh pr create --base develop --title "feat(T-1a): 팀 프로젝트·담당 폴더·레이어별 이해도 (#201·#203)" --body-file .harness/pr-T-1a.md`
2. `gh pr checks` · `node scripts/codex-review.mjs <PR> --wait --status` (백그라운드) → FINDINGS면 /pr-review 8단계
3. CI 초록 + Codex COMPLETE → 10단계 완료 표시 커밋 `docs(T-1a): 완료 표시 (spec DONE)` (spec DONE, 로드맵·WBS·간트 T-1a 끝 = 머지일, T-1b 06~08 당길지 검토) → 사용자 GitHub 머지

## 막힌 점 / 결정 필요
- 없음

## 주의
- 공통 파일 V22·ErrorCode → PR 본문에 @JoonseobKim 멘션 (작성됨)
- 로컬 DB에 화면 점검용 회원·팀(id 3)·팀 프로젝트(id 3)를 만들었다 (local 프로필 DB만)
