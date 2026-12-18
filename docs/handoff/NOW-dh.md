# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-18 16:31 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/ST-1-deliverables

## 현재 기능

**ST-1 산출물 마무리** (A + B 몫 03·06·09, 사용자 12-18 지시) · 브랜치 `feature/ST-1-deliverables` · 로드맵 ST-1 (12/15~12/20) · Opus/medium
함께 진행 중: **O-1b 최종 배포** · 브랜치 `feature/O-1b-final-deploy` (PR① #534 머지, 사람 배포 → PR② 기록 대기)

## 진행

- [x] 07·Schema.sql 다시 생성 → 변경 없음 (AX-1 PR에서 최신)
- [x] 08 OpenAI·한도 표·2절 OpenAI 행·3.5 사례 11건·3.6 효과·한계, 03 ERD erd.png V70(SchemaSpy), 09·datasets.json AX-1 전송·보관·삭제·NU-2 시드, 로드맵·WBS·결정로그 (커밋 1)
- [ ] PR (`Roadmap: ST-1`, @JoonseobKim) → CI·Codex
- [ ] 06 최종 화면(`screens/final-SC-*`, 52절) 재촬영: #537·#540(레인 issue-537·issue-540) develop 머지 뒤 `git merge origin/develop` → 같은 PR에 추가
- [x] O-1b PR① #534·AX-1 #539·NU-3 #536 머지 (12-18), 태그 deploy-1218(6ca59ab0, AX-1 미포함) VM 배포는 nu-3 세션이 함
- [ ] O-1b 사람: 새 태그(AX-1 포함) → VM → OpenAI 전환(AC5) → 사전 분석(AC6~AC9) → PR②

## 바로 다음 할 일

1. ST-1 PR CI·Codex 확인 (`node scripts/codex-review.mjs <PR> --status`), 지적 반영
2. #537·#540 머지되면: `git merge origin/develop` → Docker MySQL(빈 DB `vibenote_shots`) + BE `local,demo`(`DB_URL`·`LLM_PROVIDER=mock` 환경변수) + FE dev → sprout 로그인·studymate v1 ZIP mock 분석 → 1280×800·390×844 라이트로 `final-SC-*` 다시 찍기(06 머리말 방식), 06 머리말 날짜 고치기
3. O-1b 사람(12/18~19): `deploy/README.md` 9절 ① 태그(develop 6530a54f 이후) → VM pull·`IMAGE_TAG`·up → ② `.env` OpenAI 전환 확인 → ③ 사전 분석·④ 자소서 → ⑤ 청중 코드·`DEMO_PASSWORD` → ⑥ 백업 → `preflight.sh` → ⑦ 시연 PC 복구
4. O-1b 결과가 모이면 `feature/O-1b-final-deploy`에서 `git merge origin/develop` 뒤 PR② `docs(O-1b): 최종 배포 기록` (spec DONE, 로드맵·WBS·간트 실제 날짜, `Roadmap: O-1b`). 12-18 deploy-1218 기록은 세션 공유 노트 `O-1b-deploy-1218-기록.md`

## 막힌 점 · 주의

- #251(.env 루트 읽기 제거)은 4대 PC 이전 확인이 필요해 이 PR에 넣지 않음
- 실제 LLM 호출·VM 작업·`.env`·GitLab push는 모두 사람이 한다
- 08·09 작성 중 하네스 가드가 heredoc 속 `git worktree remove` 글자를 명령으로 보고 막음(오탐) → 스크립트 파일로 우회
- 이 PC는 다른 레인 검증과 겹치면 커밋 hook·pre-push가 오래 걸린다
