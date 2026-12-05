# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-05 22:11 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-3-account-notice

## 현재 기능

**WP-3 계정·고지** (#360, 로드맵 12/06~12/07, A→B 넘겨주기 12/07) · 브랜치 `feature/WP-3-account-notice` · spec **APPROVED** (12-05) · Opus/high · `/implement WP-3` (사람 지시: 머지 전까지)

## 진행
- ✅ BE·AC7·FE·문서·CODEOWNERS push 완료
- ✅ contract-checker 불일치 없음 / ui-verifier 5화면 통과 / reviewer 중간 4·낮음 8 반영 2f6a6fb (미push): 팀장 위임·탈퇴 동시성(TeamOwnerConcurrencyTest), 재발급 교착(PK 삭제), /terms 본문 정정, AC24 재시도 로그인 탭만. Ollama 배포 → #391
- ⏳ 산출물 스크린샷 재촬영 중 (`docs/산출물/screens/WP-3-*.png`, devtools 배지 가림)

## 바로 다음 할 일
1. 재촬영 끝나면 `frontend/wp3-shots.tmp.mjs`(에이전트 임시 파일) 삭제 → 스크린샷을 `06-화면설계서.md` SC-03·05·23·28·34 절 표에 넣고 커밋·push
2. `/pr-review`: PR 본문 `Roadmap: WP-3`, `Closes #360`, @JoonseobKim(공통 파일), 리뷰 반영·#391·고지 버전 유지 근거
3. handoff 이슈 (초안 scratchpad `handoff-wp3.md`, `__PR__` 치환, + WP-12a 공통 확인창 한 줄, `AUTH_PASSWORD_LIMIT`)
4. CI·Codex COMPLETE 뒤 완료 표시 커밋(로드맵 WP-3·넘겨주는 시점, 04 WBS·05 간트). 머지는 사람

## 막힌 점 / 결정 필요
- 없음

## 주의
- Python으로 파일을 쓸 때 `newline=''` 필수. 문자열에 `\t`·`\n`을 쓸 때 heredoc 이스케이프 주의
- 로컬 BE는 `.harness/logs/bootrun-wp3.log`로 재기동해 V38 적용됨
- 공통·B 파일을 고친다 → PR에서 @JoonseobKim 멘션. B WP-12a가 공통 확인창을 만든다 (팀 상세 window.confirm 교체 후보)
- 📥 EV-2 v2 점수(B→A) 프롬프트 개선 검토: EV-3(12/15~16)에서. GMS 키 12/09 만료
