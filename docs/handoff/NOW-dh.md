# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 21:00 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/UC-8-learning-path

## 현재 기능

UC-8 학습 경로 (#491) `feature/UC-8-learning-path` PR 생성·Codex 루프 · UC-2 #508·UC-3 #511은 완료 표시 끝, 머지 대기 · 12-14 사용자 "uc-2, uc-3를 머지전까지 진행해" + "uc-8도 진행해" (머지는 사람) · Opus/high

## 진행

- [x] UC-2 PR #508: CI 초록, Codex ✅, 완료 표시. **머지는 사람이**
- [x] UC-3 PR #511: Codex ✅ 0c7a6a3, CI 초록, 완료 표시 b26cb1a. **#508 다음에 사람이 머지**. 후속 #510
- [x] UC-8: L2~L6·C6 구현, 문서(spec·결정로그·01·03·06·07), verify all 통과, reviewer 권장 8건 반영 3bfb6bc, contract 불일치 0
- [ ] UC-8 push → PR(`.harness/pr-UC-8.md`) → Codex 루프 → 완료 표시

## 바로 다음 할 일

PR이 없으면 `gh pr create --base develop --title "feat(UC-8): 학습 경로 — 분석별 개념 순서, 다음 개념, 카드 흐름, 직무 역 카드" --body-file .harness/pr-UC-8.md`. 그 뒤 `node scripts/codex-review.mjs <PR> --request --wait --status`(background). Codex COMPLETE·CI 초록이면 완료 표시: #508·#511이 develop에 머지됐으면 `git merge origin/develop` 후 spec DONE·로드맵·WBS·간트 UC-8 행(끝 = 머지 예정일). 아직이면 UC-8 행 수정은 그 PR들과 겹치므로 머지 뒤로 미루고 spec DONE만.

## 막힌 점

없음.

## 주의

- 머지 순서 #508 → #511 → UC-8. UC-8은 develop에서 갈라져 UC-2·3과 코드 겹침 없음(로드맵·WBS·간트 행만). 공통 파일 → PR에 @JoonseobKim. LLM 호출 없음
- FE 스크린샷은 ST-1 재촬영 때 (PR 본문에 적음). 메모리 부족 시 `cd backend && ./gradlew --stop`
