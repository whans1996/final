# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-04 14:08 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/issue-341-portfolio-md-escape

## 현재 기능

**#341 I-2 포트폴리오 Markdown 이스케이프** · 브랜치 `feature/issue-341-portfolio-md-escape` · **PR #352** · Codex ✅ 15155fb (지적 없음) · CI Backend 진행 중 → 초록이면 사람이 머지
- docs PR #351 (O-1 배포를 ST-1 검증 뒤 12/18~12/20으로) 머지됨 12/04

## 진행
- ✅ 538d14f 이스케이프 구현, f6c0cc2 reviewer 반영(반드시 1: 소개 본문 `blockText()`로 코드 조각 없이 `\ [ ] < ` |` 모두 이스케이프 / 권장 1~4: `BLOCK_START` 블록 모양만, `:--` 표, 백틱 경계 테스트, 이름 `AC12_이슈341_*`)
- ✅ develop 합침(15155fb, NOW 충돌은 이 브랜치 본으로), pre-push 전체 검증 통과 (첫 push는 Docker 엔진 꺼짐으로 거부 → 사람이 켬)

## 바로 다음 할 일
1. Codex 판정: COMPLETE면 CI 초록 확인(`gh pr checks 352`) → 사람이 GitHub에서 머지 (`Closes #341`은 close-issues가 닫음). FINDINGS면 실패 테스트부터 `PortfolioMarkdownTest`에 추가해 `fix(I-2): ... (Codex 리뷰)` → push → 재요청
2. 로드맵 밖 이슈 작업이라 완료 표시(spec DONE·로드맵)는 없음
3. 머지 뒤 develop에서 HP-6a (12/07~12/08, #131·#278·#302·#241·#228, #228은 12/07 dh-ssafy 사람 실측). `StructureWorkloadTest#AC1_메서드와_매개변수가_많은_Java_파일도_이름_해석은_선계산으로_한다`가 Gradle 동시 실행 부하에서 10초 시간 초과로 실패한 적 있음 → #278에 사례로 추가

## 막힌 점 / 결정 필요
- 없음

## 주의
- push·BE 테스트 전에 Docker Desktop 엔진 확인 (`docker info`) — 꺼져 있으면 BE 테스트 953개가 실패해 push 거부
- 📥 EV-2 v2 점수는 EV-3(12/15~12/16)에서 프롬프트 수정에 쓴다
- 12/06 /progress, 12/07 교육장 #228, 12/08 중간 점검
