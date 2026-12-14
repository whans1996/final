# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 10:55 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가** · 브랜치 `feature/EV-3-v3-eval` · spec `docs/specs/EV-3-v3-eval.md` APPROVED · AC1~AC9 끝남 · **PR #502 Codex ✅ 87a307e, 완료 표시 커밋 끝 → 사람 머지 대기** · 로드맵 EV-3 12/13~12/14 · Opus/medium

## 진행
- ✅ AC1~AC5 (AC4 5a2f3b78, AC5 채점기 O/X 76af1b55)
- ✅ AC7: GMS 9개 342회(일시 오류 난 5개 재실행) · Gemini 채점 12-14 05:51(뺀 수 0, none 1개 B 1/3 기록만)
- ✅ AC8 **부분 채택**(사용자 선택): 설명(H1·H2) v3, 퀴즈 수정만 되돌림 952a0452
- ✅ AC9 2d1d183f · reviewer 지적 반영 87a307e9 · verify all ✅(BE 95.9%)
- PR #502 (head 87a307e9) 12-14 · Codex ✅ 87a307e (지적 없음) · spec DONE (PR #502)

## 바로 다음 할 일
1. CI 초록 확인 + A(@whans1996) 프롬프트 확인(spec 영역 오너 칸) → 사람이 GitHub에서 머지
2. 머지 전에 상대 UC PR(#497~#501)이 먼저 머지됐으면 `git merge origin/develop` → push → CI 재확인. 머지일이 12-14가 아니면 다음 브랜치 첫 커밋에서 로드맵·WBS·간트 EV-3 끝 날짜 고침
3. #451 O-1a 가입·ST-1 B 화면 확인 → ST-1 PR `Closes #451` · ST-1 B 산출물(03 ERD V56~V66, 06, 09)

## 막힌 점 / 결정 필요
- 없음. GMS 크레딧 EV-3에서 약 23,000 사용 → 잔여 적음(PR 받는 쪽 절에 적음)

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나(`.harness/gradle.lock`은 만들지 말 것). stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
