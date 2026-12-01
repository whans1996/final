# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 00:37 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/E-2-rubric-pairwise

## 현재 기능

**E-2 D·E 기준표(1~5점)·v1/v2 블라인드 쌍 비교·기준선 대비 판정** · 브랜치 `feature/E-2-rubric-pairwise` · **PR #313 머지 대기** (CI ✅, Codex ✅ 92f166a) · spec DONE · 로드맵 E-2 12/01~12/02, 넘겨주기 A→B 12/02

## 진행
- ✅ 구현 AC1~AC11 green, `verify all` 통과, dev 실호출 3회(Gemini, 승인) 빠짐 0
- ✅ reviewer 반드시 수정 1·권장 8 반영, 무시 가능 1 → #312
- ✅ PR #313 생성 (@JoonseobKim 멘션: 로드맵 EV-1r·EV-2·WBS, build.gradle promptGrade 옵션, yml 주석, prompt-evaluator)
- ✅ CI 초록, Codex COMPLETE (head 92f166a, 재리뷰 1회: 첫 리뷰 실패 → 재요청)
- ✅ 완료 표시: spec DONE, 로드맵·WBS·간트 E-2 12/01~12/02, 넘겨주기 12/08 → 12/02, 결정로그 12-02 행 (docs만이라 Codex 재리뷰 없음)

## 바로 다음 할 일
1. 사용자가 GitHub에서 PR #313 머지 (머지 전 develop에 새 커밋이 있으면 `git merge origin/develop` → push → CI 확인)
2. 머지 뒤 `/clear` → `/pickup`: develop으로 switch·pull → `node scripts/roadmap.mjs --next --after E-2`로 다음 항목 (T-1·I-1b·I-2·K-2 중, 12/02~12/08)
3. 김준섭에게: E-2 머지 알림, EV-1r을 12/09 전에 당겨도 됨 (DS-03-02 재실행 여부와 함께)

## 막힌 점 / 결정 필요
- 없음

## 주의
- E 기준표 점수가 세트 안에서 거의 같다(5/4/5) → 문항 변별력은 EV-1r 결과로 다시 본다
- 판정 실호출(Gemini, 유료 Tier 1)은 사람 승인 시 dev만. eval 금지
- #312 (LevelJudge 실패 콘솔에 eval 경로) EV-1r 전에 처리하면 좋다
