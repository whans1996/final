# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-22 18:39 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-4-card-expansion

## 현재 기능

**K-4·TR-1·AS-1 발표 전 밤샘 묶음 (PR 1 push 재시도) + DM-1 자동 시연** · 브랜치 `feature/K-4-card-expansion` · @dh-home · 원칙 기획서 7.14

## 진행

- [x] PR 1 커밋: TR-1 AC1~AC5 21ad3f10, UI 보존 목록 cfbc848f, 카드 350장 fd4761c5, **K-4 AC5 카드 목록 상한 60186494**(PR 2에서 당김: 새 카드가 9,000자 상한에서 빠지던 것, 15,000/33,000자·스택 먼저)
- [x] 첫 push 전 검증 실패 원인 고침: MainFixturesTest(목록 상한), CareerReadinessApiTest(Kafka 카드 생김 → 별칭, 테스트 Terraform)
- [x] DM-1 spec APPROVED, 로드맵·결정로그·기획서 7.14 결정 11, #618 댓글 2개 (장면 구성은 김준섭)
- [ ] push → PR 1 생성 → DM-1 구현 → QA-1 → PR 2 → DOC-1 → PS-1

## 바로 다음 할 일

1. `git push -u origin feature/K-4-card-expansion` (pre-push 전체 BE 9분). 실패면 `.harness/logs/verify-*.log` 최신에서 FAILED 찾기
2. `gh pr create --base develop` 본문 scratchpad/pr1-body.md (AC5 줄 추가, 검증 줄 채움), #618에 보존 목록 3파일 링크
3. `git switch -c feature/DM-1-auto-demo origin/develop` → scratchpad/dm1 초안: human.mjs·plan.mjs → scripts/lib/demo/, demo-launch.cmd → scripts/(CRLF), demo-human.test.mjs → scripts/test/, `node scratchpad/dm1/apply.cjs` → `node --test scripts/test/demo*.test.mjs`
4. QA-1: BE local,demo + FE, `demo.mjs --ci`, `--demo --auto --human` 1회 녹화(--record)

## 막힌 점 · 주의

- `scratchpad/doc1` worktree 삭제는 가드가 막음 → 사용자에게 PowerShell 명령 안내함
- 머지·재배포·GitLab push는 사람. DM-1은 앱 코드 안 바꿈. 시연 장면 계획은 김준섭(12/23 정오)
