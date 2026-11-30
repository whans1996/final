# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 08:55 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-1-seed-review-batch1

## 현재 기능

**SF-1 시드 1차 플래그 확인·이해도 표본** · spec `docs/specs/SF-1-seed-review-batch1.md` APPROVED (11-30) · 브랜치 `feature/SF-1-seed-review-batch1` · 로드맵 **12/01~12/02로 당김** (결정로그 12-01, 넘겨주기 12/02 B→A → K-3d) · PR 아직 없음 · 추천 Sonnet/medium

## 진행

- ✅ ST-1 09 데이터셋 대조: PR #296 머지 (12/01 08:53 KST)
- ✅ develop 병합 (`610cbe3`, `docs/로드맵.md` 충돌 해결: K-3c 11/30 행 + SF-1 12/02 행)
- ✅ 일정 당김 커밋: 로드맵·WBS·간트·기획서 4절·spec 머리·결정로그 12-01 행 (K-3d A 행·K-3c spec은 안 건드림)

## 바로 다음 할 일

1. `/implement SF-1` (새 세션, Sonnet/medium): `node scripts/seed-check.mjs --be` → spec 부록 A 머리에 대상 장수 기록 (AC1)
2. `cd backend && ./gradlew seedSource -Pjudge=none` (GMS 불필요, 근거 발췌) → 작업표 `.harness/sf1/<category>__<slug>.md` 생성 (AC2)
3. ① 어긋남 27문장부터 카드별 확인 → 고칠 카드는 Markdown 직접 수정 + `node scripts/seed-build.mjs`로 SQL 재생성 (spec AC 순서대로)
4. PR 때 @whans1996 멘션: K-3 기간 A 영역 예외(SF-1 PR만 카드 Markdown 수정), 넘겨주기 12/02로 당김, K-3d 재판정 대상 확인 요청
5. #267: dh-home 확인 댓글 오면 닫기

## 막힌 점 / 결정 필요
- K-3d가 SF-1 고친 카드를 함께 재판정하는 것은 A 확인 필요 (spec 84행)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- `git stash list`에 `sf1-spec`이 남아 있다 (내용은 이 브랜치에 반영됨, 사람이 지워도 된다)
