# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 22:23 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-dataset-09

## 현재 기능

**ST-1 산출물 B — 09 데이터셋 대조 (앞당김)** · spec 없음 (로드맵 ST-1 12/15~12/20의 산출물 부분) · 브랜치 `feature/ST-1-dataset-09` · PR 아직 없음 (#289 머지 대기)

## 진행

- ✅ #291 참고 문서·라이선스 화면: PR #292 머지 (11/30 22:21 KST), #291 닫힘. 머지 뒤 생긴 NOW·작업로그 커밋 `36f121e`를 이 브랜치로 cherry-pick (`67ad8dd`)
- ✅ ST-1 03 ERD·06 화면 설계서: PR #290 머지 (11/30). 그 뒤 develop 변경은 #292뿐이고 #292가 06 SC-28·09 ⑥ 안내 문단을 이미 반영 → 03·06 다시 할 것 없음
- ⏸️ 09: PR #289(K-3c, `data/datasets.json`·`R__seed_concepts.sql` 변경)가 DS-05 절을 고치는 중이라 머지 뒤 대조

## 바로 다음 할 일

1. PR #289 머지 확인 (`gh pr view 289 --json state`) → `git merge origin/develop`
2. `docs/산출물/09-데이터셋.md` 대조: `data/datasets.json`의 DS-01~DS-09 id·split·라이선스·건수 ↔ 09 표·절, DS-05 절과 머리말 상태 줄 (eval 라벨 내용은 적지 않는다)
3. 고칠 것이 있으면 `docs(ST-1): 09 데이터셋을 datasets.json과 대조해 갱신` 커밋 → /pr-review (PR 본문 `Roadmap: ST-1 (일부)`)
4. #267: dh-home 확인 댓글 오면 닫기
5. 12/03 A→B K-3c 플래그 목록 받으면 SF-1(12/04~05, Sonnet/medium)

## 막힌 점 / 결정 필요
- 없음 (09는 #289 대기)

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
