# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 14:02 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/LP-1-landing

## 현재 기능

**LP-1 랜딩 SC-01** · 브랜치 `feature/LP-1-landing` · spec `docs/specs/LP-1-landing.md` **DONE (PR #281)** · **PR #281 머지 대기** (CI ✅ · Codex ✅ 3a492f8)

## 진행

- ✅ AC1~AC15 구현·테스트 · ui-verifier 2회 · 06 SC-01·스크린샷
- ✅ `/pr-review`: verifier all 통과 · contract-checker 불일치 0 · reviewer 반드시 수정 1건(AC15 계약 테스트 복구 `sampleContract.spec.js` 9e7fc1b) · 권장 5건 반영(5301143)
- ✅ PR #281 CI 초록 · Codex COMPLETE 3a492f8 (지적 없음)
- ✅ 완료 표시: spec DONE · 로드맵·04 WBS·05 간트 LP-1 11/30 · **U-1d 12/01~12/03, DS-09 12/06~12/09로 당김** (결정로그 11-30, 사용자 선택)

## 바로 다음 할 일

1. 사람이 GitHub에서 PR #281 머지 (상대 PR이 먼저 머지됐으면 `git merge origin/develop` → push → CI 초록 재확인)
2. `/clear` → `/pickup`: 머지 확인 → `git switch develop && git pull` → `node scripts/roadmap.mjs --next --after LP-1` → 다음 B 항목 **U-1d 랜딩 스크롤 연출 GSAP** (12/01~12/03, Opus/high) `feature/U-1d-landing-gsap` 브랜치 → `/spec U-1d`. 머지일이 11/30이 아니면 첫 커밋 `docs(LP-1): 머지일 반영·일정 재조정`
3. 12/03 A→B K-3c 플래그 목록 받으면 SF-1 (12/04~12/05)

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- A 파일(`QuizQuestion.vue`·`CodeViewer.vue`·`sample.json`)은 고치지 않는다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
