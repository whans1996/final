# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-01 01:40 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/P-1b-incremental-reanalysis

## 현재 기능

**P-1b 증분 재분석·이번 버전에서 바뀐 부분** · spec `docs/specs/P-1b-incremental-reanalysis.md` **DONE · PR #295 머지됨 (12/01)** · 다음 항목 F-26b (spec 전, 브랜치 없음)

## 진행
- ✅ P-1b AC1~AC12 전부, verify all·contract-checker·ui-verifier 통과, Codex ✅ 5e191420 (재리뷰 2회, P1 2건 반영)
- ✅ PR #295 develop 머지 (12-01 01:40 KST), #260 닫힘
- ✅ 완료 표시: 로드맵·WBS·간트 P-1b 12/01, A 항목 6개(F-26b·E-2·T-1·I-1b·I-2·K-2) 시작 12/02로 당김 (결정로그 12-01)
- ✅ 후속 이슈: #294 (추출 실패 분석을 기준으로 고름), #293 (원문 해시 공유 저장), #259 (openapi nullable)

## 바로 다음 할 일
1. `git switch develop && git pull` → `/pickup` (develop에 P-1b 들어갔는지 확인)
2. `/spec F-26b` — ① TS·React 구조 (F-21b 흡수). 흡수 이슈 #121(구조 그래프에서 넘긴 드문 경우)·#156(readingOrder가 미선별 경로를 고름)·#283(JWT 필터를 OTHER로 봄, 선별 관련이면 함께) 검토. 선별을 바꾸므로 머지는 EV-1 뒤(EV-1은 11/27 끝남). 로드맵 12/02~12/08, Opus/high
3. 병행 가능 항목(12/02~12/08): E-2(12/08 A→B 넘겨주기), T-1, I-1b, I-2, K-2 — `node scripts/roadmap.mjs`로 순서 확인
4. pre-push 시간 단축 논의 (사용자와 약속, 미착수. BE 전체 테스트가 약 4분)

## 막힌 점 / 결정 필요
- 없음

## 주의
- develop에 V20(P-1b) 들어감 → 새 마이그레이션은 `node scripts/next-migration.mjs`로 번호 확인 (V21부터)
- `ConceptLinkService.save`는 파이프라인이 3인자(`BaseLinks`) 오버로드를 부른다. 테스트에서 스텁할 때 3인자로
- 이 NOW 갱신 커밋은 머지된 `feature/P-1b-incremental-reanalysis`에 있다 → 다음 브랜치 첫 커밋에서 develop으로 가져간다
