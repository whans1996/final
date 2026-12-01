# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-02 00:24 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/E-2-rubric-pairwise

## 현재 기능

**E-2 D·E 기준표(1~5점)·v1/v2 블라인드 쌍 비교·기준선 대비 판정** · 브랜치 `feature/E-2-rubric-pairwise` · spec `docs/specs/E-2-rubric-pairwise.md` APPROVED · `/pr-review` 진행 중 (PR 생성 직전) · 로드맵 12/02~12/08, 넘겨주기 A→B 12/08

## 진행
- ✅ 구현 AC1~AC11 green (prompteval), `verify all` 통과 (be·seed·fe)
- ✅ dev 실호출 3회(Gemini, 승인): 판정이 최상위 배열로 답해 빠지던 것 수정 → 3차 빠짐 0
- ✅ reviewer: 반드시 수정 1(`build.gradle` promptGrade가 `-Pbaseline` 안 넘김, 옵션 대조 테스트 추가) · 권장 8 반영 (기준선 stage 일치, `-Pjudge=none` 예상 호출 출력, 기준선 JSON 건너뛰기, 저장소 수 경고, 프롬프트 "코드 못 봄") · 무시 가능 1 → #312
- ✅ 결정로그 12-02 행, spec AC4·6절·체크리스트, prompt-evaluator·08 갱신 (18447f2)

## 바로 다음 할 일
1. `.harness/pr-E-2.md` 작성 (Roadmap: E-2, 공통 변경 @JoonseobKim: 로드맵 EV-1r·EV-2·WBS, `application.yml` 주석, `build.gradle` promptGrade 옵션, prompt-evaluator 에이전트) → `node scripts/roadmap.mjs --check-body .harness/pr-E-2.md` → 사용자 확인 → `gh pr create --base develop`
2. `gh pr checks` → `node scripts/codex-review.mjs <PR> --request --wait --status` (백그라운드) 루프

## 막힌 점 / 결정 필요
- 없음

## 주의
- 앱 코드·API·DB 변경 없음 (prompteval 테스트 소스 + `build.gradle` promptGrade 태스크 + yml 주석)
- E 기준표 점수가 세트 안에서 거의 같다(5/4/5) → 문항 변별력은 EV-1r 결과로 다시 본다 (PR 본문에 적기)
- 판정 실호출(Gemini, 유료 Tier 1)은 사람 승인 시 dev만. eval 금지
