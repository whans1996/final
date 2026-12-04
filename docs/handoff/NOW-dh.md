# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 13:23 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-341-portfolio-md-escape

## 현재 기능

**#341 I-2 포트폴리오 Markdown 이스케이프** · 브랜치 `feature/issue-341-portfolio-md-escape` · 커밋 538d14f + reviewer 반영 미커밋 (테스트 실행 중) · push·PR 전
별도: docs PR #351 (O-1 배포를 ST-1 검증 뒤 12/18~12/20으로) · CI ✅ · Codex COMPLETE(문서만) → 사람이 머지

## 진행
- ✅ 538d14f: `PortfolioMarkdown.inline()`(한 줄 글, 코드 조각 밖 `\ [ ] <`), `block()`·`escapeLineStart()`, `text()`를 요약·스택·기술 선택·레이어·면접 질문에 적용
- 🟡 reviewer 반영 (미커밋): 반드시 1 = 소개 본문은 `blockText()`로 코드 조각 없이 `\ [ ] < ` |` 모두 이스케이프(줄·빈 줄 넘는 백틱으로 HTML·링크 우회), 권장 1 = `BLOCK_START`를 블록이 되는 모양만(`#` 뒤 공백, `[-+*]` 뒤 공백, 가로줄, setext `=+`/`-+`, `~~~`), `ORDERED_LIST`는 뒤 공백 필요, 권장 2 = 본문 `|` 이스케이프로 `:--` 표 막음, 권장 3·4 = 테스트 추가·이름 `AC12_이슈341_*`, `cell(value)` 이름 정리
- verifier all은 538d14f 기준이라 무효 → push 때 pre-push 전체 검증으로 확인

## 바로 다음 할 일
1. `./gradlew test --tests "*PortfolioMarkdownTest" --tests "*PitchControllerTest"` green 확인 (실패 시 `build/test-results/test/TEST-com.vibenote.interview.PortfolioMarkdownTest.xml`에서 메시지 확인)
2. 커밋 `fix(I-2): 리뷰 반영 — 소개 본문은 코드 조각 없이 이스케이프, 블록 모양만 줄 맨 앞 이스케이프 (#341)` → `git merge origin/develop` (NOW-dh.md 충돌 시 이 파일 최신본)
3. `.harness/pr-issue-341.md` (`Closes #341`, Roadmap 줄 없음, AC12 테스트 표) → push(timeout 600000) → `gh pr create --base develop` → `node scripts/codex-review.mjs <PR> --request --wait --status` 백그라운드
4. HP-6a 12/07~12/08, 12/09~ AM-1·W-1·V-3, 12/12~ NT-2

## 막힌 점 / 결정 필요
- 없음

## 주의
- 📥 EV-2 v2 점수는 EV-3(12/15~12/16)에서 프롬프트 수정에 쓴다
- 12/06 /progress, 12/07 교육장 #228, 12/08 중간 점검
