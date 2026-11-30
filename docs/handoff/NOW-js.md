# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 22:37 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-1-seed-review-batch1

## 현재 기능

**SF-1 시드 1차 플래그 확인·이해도 표본** · spec `docs/specs/SF-1-seed-review-batch1.md` **APPROVED (11-30)** · 브랜치 `feature/SF-1-seed-review-batch1` · 로드맵 SF-1 12/04~12/05 (의존 K-3c PR #289, 넘겨주기 12/03 A→B · 12/05 B→A → K-3d) · PR 아직 없음
**병행: ST-1 09 데이터셋 대조** · 브랜치 `feature/ST-1-dataset-09` (NOW·작업로그 커밋 2개만, PR 없음) · #289 머지 대기

## 진행

- ✅ SF-1 spec 승인 커밋 (결정로그 11-30 행, 로드맵 12/05 B→A 넘겨주기 행, 기획서 4절 B 수정 예외)
- ⏸️ **작업 중단 (11-30 사용자 결정)**: SF-1·09 대조 모두 K-3c(PR #289) 머지까지 멈춘다. 머지 전 작업표 선행(worktree)은 하지 않기로 함

## 바로 다음 할 일

1. PR #289 머지 확인 (`gh pr view 289 --json state`). 머지 전이면 ST-1·SF-1 모두 대기
2. 머지되면 `git switch feature/ST-1-dataset-09` → `git merge origin/develop` → `docs/산출물/09-데이터셋.md`를 `data/datasets.json` DS-01~DS-09와 대조 (DS-05 절·머리말 상태 줄)
3. 12/04 `/implement SF-1` (Sonnet/medium): `git switch feature/SF-1-seed-review-batch1` → `git merge origin/develop` → `node scripts/seed-check.mjs --be` → spec 부록 A 머리에 대상 장수 (AC1) → `cd backend && ./gradlew seedSource -Pjudge=none` → 작업표 `.harness/sf1/<category>__<slug>.md` (AC2) → ① 어긋남 27문장부터
4. #267: dh-home 확인 댓글 오면 닫기

## 막힌 점 / 결정 필요
- K-3c(PR #289) 머지 대기. K-3d 재판정 건은 A 확인 필요

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- NOW-js.md는 ST-1·SF-1 두 브랜치에서 모두 바뀐다. develop 머지 때 충돌하면 나중 PR 쪽 본문을 쓴다
- `git stash list`에 `sf1-spec`이 남아 있다 (가드가 drop을 막음. 내용은 이 브랜치에 모두 반영됨, 사람이 지워도 된다)
