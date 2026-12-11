# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-11 12:13 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-455-qa-test-date

## 현재 기능
**#455 묻기 탭 테스트 날짜 고정값** (`feature/issue-455-qa-test-date`, develop에서 땀): `CodeQaPanel.spec.js:15` `resetsAt`을 2099로 고침(커밋 0aed56d, 23건 통과). push(pre-push FE 전체 검증) 진행 중 → PR. 그 전: 보완 점검 G3 보고서 완료 `docs/점검/2026-12-11-보완점검-G3.md`(미커밋, WP-14 브랜치 작업 트리).

## 진행 상태
- [x] 보완 점검 4단계 스킬·5단계 유사 서비스·1단계 G3 (IMP-G3-01~20, D11~D17)
- [x] D16·D17 결정 → 이슈 #455(날짜 테스트)·#456(IMP-G3-01 마스킹)·#457(IMP-G3-02 삭제 정리)·#458(IMP-G3-03 흐름 한도) 등록
- [x] #455 고침 커밋 0aed56d
- [ ] #455 push·PR (`Closes #455`, Roadmap 줄 없음) → CI 초록·Codex COMPLETE → 머지
- [ ] WP-14 spec 작성·승인 (`docs/specs/WP-14-*.md` 없음)

## 바로 다음 할 일
1. #455: push가 끝났는지 `git status -sb`로 확인(안 됐으면 `git push -u origin feature/issue-455-qa-test-date`) → `gh pr create --base develop` 제목 `test(WP-11): 묻기 탭 사용량 픽스처 resetsAt 날짜 고정 해소`, 본문 `Closes #455` → `node scripts/codex-review.mjs <PR> --request --wait --status`
2. `git switch feature/WP-14-demo-mode` (NOW·작업로그 커밋 876f3b5d push 전) → 12/12 `/spec WP-14`: `docs/로드맵.md` WP-14 행, `docs/specs/V-3-e2e-coverage-injection.md`, `scripts/demo.mjs`·`scripts/lib/demo/scenes.mjs`, 기획서 7.8절. 범위 = `--demo`(headed·PageDown·영상)·장면 2 URL 분석·사전 분석 전환·마무리 + WP-5 AC14 코드 지도 단계 배지 E2E(IMP-G3-19, mock 흐름 fixture에 fileId)
3. G3 남은 결정 D12~D15 (보고서 8절) · 보완 점검 다음 묶음 G5

## 막힌 점
- 없음

## 주의
- `docs/점검/` 12-07·12-11 문서 6개(G3 포함) 커밋 안 함. 브랜치를 바꿔도 미추적이라 따라온다
- G3 화면 산출물 `.harness/research/g3/`(git 무시). 커버리지 패키지별 수치 못 냄(G12 후보)
- `.harness/auth.json` 만료 · CodeQL·Dependabot 꺼짐 → G11에서 결정 (D5)
