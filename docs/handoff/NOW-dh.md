# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-18 17:24 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/ST-1-deliverables

## 현재 기능

**ST-1 산출물 마무리** (A + B 몫 03·06·09, 사용자 12-18 지시) · 브랜치 `feature/ST-1-deliverables` · PR #542 · 로드맵 ST-1 (12/15~12/20) · Opus/medium
함께 진행 중: **O-1b 최종 배포** · 브랜치 `feature/O-1b-final-deploy` (PR① #534 머지, 사람 배포 → PR② 기록 대기)

## 진행

- [x] 07·Schema.sql 재생성 변경 없음, 08·03(erd.png V70)·09·datasets.json·로드맵·WBS·결정로그, reviewer 9건 반영, Codex ✅ 6b07337
- [x] 06 최종 화면 53절 106장 재촬영 (#541·#543 머지 뒤, 면접 탭 → 묻기 탭, 표로 보기 추가) 7426f258
- [ ] PR #542 CI·Codex 재확인 → 사람 머지
- [ ] O-1b 사람: 새 태그(AX-1 포함) → VM → OpenAI 전환(AC5) → 사전 분석(AC6~AC9) → PR②

## 바로 다음 할 일

1. PR #542: `node scripts/codex-review.mjs 542 --request --wait`, CI 초록 확인 → 사람이 GitHub에서 머지
2. 레인 issue-537의 분석 요청 동의 문구 PR이 머지되면 SC-05만 다시 찍기 (`final-SC-05-analysis-new-{desktop,mobile}.png`, 방법은 세션 공유 노트 `ST-1-deliverables-1218.md`)
3. O-1b 사람(12/18~19): `deploy/README.md` 9절 ① 태그(develop 6530a54f 이후) → VM pull·`IMAGE_TAG`·up → ② `.env` OpenAI 전환 확인 → ③ 사전 분석·④ 자소서 → ⑤ 청중 코드·`DEMO_PASSWORD` → ⑥ 백업 → `preflight.sh` → ⑦ 시연 PC 복구
4. O-1b 결과가 모이면 `feature/O-1b-final-deploy`에서 `git merge origin/develop` 뒤 PR② `docs(O-1b): 최종 배포 기록` (spec DONE, 로드맵·WBS·간트 실제 날짜, `Roadmap: O-1b`)

## 막힌 점 · 주의

- #251(.env 루트 읽기 제거)은 4대 PC 이전 확인이 필요해 넣지 않음
- 실제 LLM 호출·VM 작업·`.env`·GitLab push는 사람이 한다
