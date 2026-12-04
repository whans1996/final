# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 13:08 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/roadmap-o1-after-freeze

## 현재 기능

**일정 docs PR: O-1 배포를 ST-1 검증 뒤(12/18~12/20)로** · 브랜치 `feature/roadmap-o1-after-freeze` · 커밋 dc4d0f2 → push·PR 뒤 CI 초록이면 사람이 머지 · 그다음 #341

## 진행
- ✅ HP-6b PR #350 머지(12/04 13:01 KST, 완료 표시 날짜와 같아 재조정 없음). #314·#140·#181·#229 닫힘
- ✅ 사용자 결정(12-04): 기능 구현·검증을 먼저 끝내고 배포(O-1)는 검증 뒤 → 로드맵·WBS·간트·기획서 7.4b·7.6·결정로그 고침
- 🟡 #341 브랜치 `feature/issue-341-portfolio-md-escape` 만들어 둠(커밋 없음, develop 기준). `PortfolioMarkdown.java` 읽음

## 바로 다음 할 일
1. 이 docs PR push·생성 → CI 초록 → 사람이 머지
2. `git switch feature/issue-341-portfolio-md-escape` (develop 머지 받기) → #341: `PortfolioMarkdownTest`에 "소개 본문의 `## 제목`·`> `·`- `·`---` 줄이 절·인용·목록이 되지 않는다", "기술 이름·역할의 `[`·`]`·`<` 이스케이프" 테스트 먼저(red) → `PortfolioMarkdown.section`에서 각 줄 맨 앞 블록 표시를 `\`로, `oneLine` 쓰는 기술 이름·역할·포기한 것에 인라인 이스케이프 → green → /pr-review (`Closes #341`)
3. HP-6a 12/07~12/08 (#228은 12/07 dh-ssafy 사람 실측), 12/09~ AM-1·W-1·V-3, 12/12~ NT-2

## 막힌 점 / 결정 필요
- 없음

## 주의
- 이 docs PR 본문에 `Roadmap: O-1` 줄을 쓰지 않는다 (O-1이 ✅로 계산된다)
- 📥 EV-2 v2 점수(08 1.3절 4차)는 EV-3(12/15~12/16)에서 프롬프트 수정에 쓴다. 지금 할 일 없음
- `verify all`은 harness를 포함하지 않는다 → 하네스 PR은 `verify harness`도 따로
- 12/06 /progress, 12/07 교육장 #228, 12/08 중간 점검
