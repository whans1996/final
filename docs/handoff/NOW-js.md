# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 08:37 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-dataset-09

## 현재 기능

**ST-1 산출물 B — 09 데이터셋 대조 (앞당김)** · spec 없음 (로드맵 ST-1 12/15~12/20의 산출물 부분) · 브랜치 `feature/ST-1-dataset-09` · PR 아직 없음
**다음: SF-1 시드 1차 플래그 확인** · spec `docs/specs/SF-1-seed-review-batch1.md` APPROVED · 브랜치 `feature/SF-1-seed-review-batch1` · 로드맵 12/04~12/05 (K-3c #289가 11/30 머지 → 앞당길 수 있음)

## 진행

- ✅ K-3c PR #289 머지 확인 (11/30 22:59 KST) → develop 병합 (충돌 없음)
- ✅ 09 대조 커밋 `30467581`: DS-01 21곳·DS-02 10건·DS-05 145장(카테고리·난이도·reference 140)·DS-09 일치. 고친 것: DS-03·04 검증 결과 실측(개수만), DS-06 fixture 8종, DS-02·07 F-26a 상한, DS-08 F-22 T3, 4절 SD-1 완료일, 변경 이력 12-01, `datasets.json` DS-06·08 status

## 바로 다음 할 일

1. `/pr-review` (ST-1 브랜치): PR 본문 `Roadmap: ST-1 (일부)`, docs 전용
2. SF-1 시작일 결정 (12/04 그대로 또는 앞당김 → 로드맵 SF-1 행·12/05 B→A 넘겨주기 행 수정, A에게 알림)
3. `/implement SF-1` (Sonnet/medium): `git switch feature/SF-1-seed-review-batch1` → `git merge origin/develop` (충돌 `docs/로드맵.md` 넘겨주기 표: develop의 `11/30 K-3c` 행 + 내 `12/05 SF-1` 행 유지) → `node scripts/seed-check.mjs --be` → spec 부록 A 머리에 대상 장수 (AC1) → `cd backend && ./gradlew seedSource -Pjudge=none` → 작업표 `.harness/sf1/<category>__<slug>.md` (AC2) → ① 어긋남 27문장부터
4. #267: dh-home 확인 댓글 오면 닫기

## 막힌 점 / 결정 필요
- SF-1 앞당김 여부 (사용자)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다** (09 DS-03에는 계획 범위·키 패턴·스택 일치 여부만 적음, 개수·구성 세부는 적지 않음)
- NOW-js.md는 ST-1·SF-1 두 브랜치에서 모두 바뀐다. develop 머지 때 충돌하면 나중 PR 쪽 본문을 쓴다
- `git stash list`에 `sf1-spec`이 남아 있다 (내용은 SF-1 브랜치에 반영됨, 사람이 지워도 된다)
