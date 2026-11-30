# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 08:59 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/roadmap-sf1-handoff

## 현재 기능

**로드맵 정리: SF-1 당김·12/03 B→A 넘겨주기** · 브랜치 `feature/roadmap-sf1-handoff` (문서만, `Roadmap:` 줄 없음) · 다음 항목 F-26b (spec 전, 12/02~12/08)

## 진행
- ✅ P-1b PR #295 develop 머지 (12/01), 이 브랜치 첫 커밋으로 P-1b NOW 커밋(f3dad35)을 가져옴
- ✅ 넘겨주기 점검: 지난 9건 모두 제때 머지. 고친 것 → SF-1 12/02~12/03, 넘겨주기 12/03 B→A SF-1 → K-3d 추가, K-3d 의존에 SF-1, 빠진 11/30 A→B L-1c → U-1c 행 추가, K-3c spec·09 데이터셋의 옛 "12/03 넘겨주기"를 11/30으로 (로드맵·04 WBS·05 간트·기획서 7절·결정로그 12-01)
- 🔨 PR 올려 @JoonseobKim에게 알림 (SF-1 브랜치에서 spec 날짜·9절 "A 확인 필요"·로드맵 충돌 처리 요청)

## 바로 다음 할 일
1. 이 PR CI·Codex 확인 후 GitHub에서 머지
2. `git switch develop && git pull` → `/spec F-26b` — ① TS·React 구조 (F-21b 흡수). 흡수 이슈 #121·#156·#283 검토. 머지는 EV-1 뒤(11/27 끝남). Opus/high
3. **12/03 B→A SF-1 받기**: SF-1 PR 본문 "K-3d에 넘기는 것"과 SF-1 spec 부록 C(고친 카드 목록 = K-3d 재판정 대상, `✕` 카드, 작성 지침)를 읽고 K-3d spec(12/09 전)에 반영. SF-1 PR은 `data/seed/`를 B가 고치므로 리뷰
4. 병행 항목(12/02~12/08): E-2(12/08 A→B 넘겨주기), T-1, I-1b, I-2, K-2 — `node scripts/roadmap.mjs`
5. pre-push 시간 단축 논의 (사용자와 약속, 미착수. BE 전체 테스트 약 4분)

## 막힌 점 / 결정 필요
- 없음

## 주의
- develop에 V20(P-1b) 있음 → 새 마이그레이션은 `node scripts/next-migration.mjs`로 번호 확인 (V21부터)
- `ConceptLinkService.save`는 파이프라인이 3인자(`BaseLinks`) 오버로드를 부른다. 테스트에서 스텁할 때 3인자로
- B의 SF-1 브랜치에는 `12/05 SF-1` 넘겨주기 행이 있다 → B가 develop을 받을 때 develop의 `12/03` 행으로 맞춘다 (PR에서 요청)
