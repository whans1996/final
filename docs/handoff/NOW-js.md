# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 11:26 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가 spec** · 브랜치 `feature/EV-3-v3-eval` (develop에서 새로) · spec `docs/specs/EV-3-v3-eval.md` **APPROVED** (12-03) · 진행 AC2 · 로드맵 EV-3 12/15~12/16 · Opus/medium. 대기 중: SF-2 (`feature/SF-2-seed-review-batch2`, K-3d 머지 뒤 12/10~)

## 진행
- ✅ SF-2 AC7 수정·push (7ab8c18). K-3d는 아직 PR 없음
- ✅ EV-3 spec 초안 AC1~AC9 (12-03 사용자 선택: 프롬프트 B 작성·A 리뷰 / 채택 = 목표 개선 + 새 ❌ 없음, 아니면 v2 유지 / 크레딧 부족 시 저장소 줄임). 로드맵 EV-3 행·WBS EV-3 행·결정로그 12-03 행 (승인 커밋)

## 바로 다음 할 일
1. (끝남) spec 승인 커밋·push
2. AC2 재채점 승인 대기: 폴더 `.harness/prompt-eval/ev1r-e3-20261203`(8)·`ev2-e3-20261203`(9) 준비, `-Pjudge=none` 예상 v1 751 + v2 1,649 = 약 2,400회. 김동환 Gemini 키 동의·사용자 승인 뒤 `cd backend && ./gradlew promptGrade --console=plain -Preport=../.harness/prompt-eval/ev1r-e3-20261203 -Plabels=../data/raw/eval/labels -Pjudge=gemini -Pseed=42` → 뺀 수 검사(prompt-evaluator EV-1r 4단계) → v2는 `-Preport=…ev2-e3-20261203 -Pbaseline=…ev1r-e3-20261203`
3. K-3d 머지 뒤 SF-2 브랜치로 `/implement SF-2`

## ST-1 B 준비 (12/15~12/20, 지금은 할 것 없음)
- 03 ERD: 동결 뒤 마지막 V 번호까지 그림·이력, `node scripts/export-schema.mjs`(Docker)로 Schema.sql (지금 V26까지 최신)
- 06 화면: 동결 뒤 재촬영. 스크린샷이 K-2a/K-2b(12-02)보다 오래된 SC-04·09·10·11·20 우선, A AM-1 화면은 A
- 09 데이터셋: DS-05에 K-3d·SF-2 결과, EV-3 실행 이력, `datasets.json` 대조

## 막힌 점 / 결정 필요
- 없음 (EV-3 새 GMS 키는 12/15 확인)

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- Gemini(김동환 선불)·GMS 실호출은 사용자 승인 뒤에만. 프롬프트 수정 PR은 @whans1996 멘션
