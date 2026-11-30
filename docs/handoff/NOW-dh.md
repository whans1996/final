# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 10:11 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/SD-1-landing-sample

## 현재 기능

**SD-1 랜딩용 샘플 분석 데이터 (B LP-1용)** · spec `docs/specs/SD-1-landing-sample.md` APPROVED (11-30) · 브랜치 `feature/SD-1-landing-sample` · 로드맵 SD-1 12/01 (B 넘겨주기 12/01)

## 진행

- ✅ AC1~AC9 구현·push (dd943e4), verify all 통과
- 🟡 `/pr-review`: reviewer 반드시 수정 2·권장 7 반영 중 (미커밋): sample.json 틀린 문장 지움(`.harness/landing/curate.mjs`로 초안에서 다시 생성 → prettier → check 통과), Mapper↔XML contextNote 사실 반영(사용자 선택), `EvalPipelineTest#SD1_AC1` 연결 정확 비교, NOTICE 라이선스 URL, 08·09·spec 문구
- ✅ PR 설명 `.harness/pr-SD-1.md` (Roadmap ✅ SD-1)

## 바로 다음 할 일

1. verifier 결과 확인(`EvalPipelineTest`, `scripts/test/landing-sample.test.mjs`) → `fix(SD-1): reviewer 지적 반영 …` 커밋 → push
2. 사용자 확인 → `gh pr create --base develop --title "feat(SD-1): 랜딩용 샘플 분석 데이터 (DS-02-04)" --body-file .harness/pr-SD-1.md`
3. `gh pr checks` → `node scripts/codex-review.mjs <번호> --request --wait --status` (백그라운드) → COMPLETE면 완료 표시 커밋(spec DONE·로드맵 끝 날짜)

## 막힌 점 / 결정 필요
- B 확인: spec 3절 모양·출처 표시 (PR에서 @JoonseobKim)

## 주의
- 다듬기 스크립트·내역은 이 PC의 `.harness/landing/`에만 있음 (내역은 PR 설명에 붙임)
- DS-02-04에는 컨트롤러 없음 → 흐름 NO_API
