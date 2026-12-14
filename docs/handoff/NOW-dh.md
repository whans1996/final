# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-14 23:30 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/ST-1-a-stabilize

## 현재 기능

ST-1 안정화 A 몫 (12/15~12/20, 공통) 시작 전 · 브랜치 `feature/ST-1-a-stabilize` (develop 219d2df에서) · UC-2 #508·UC-3 #511·UC-8 #512 12-14 머지, 이슈 #485·#486·#491 닫힘 · Opus/medium

## 진행

- [x] UC-2·UC-3·UC-8 머지 (12-14). UC-8 로드맵·WBS·간트 ✅ 12/14~12/14
- [ ] ST-1 A 몫: 시연 사전 분석(최종 프롬프트, OpenAI 키), 산출물 07·08, 스크린샷 재촬영, #251 .env 전환 마무리

## 바로 다음 할 일

1. `/pickup` → `node scripts/roadmap.mjs`로 ST-1 행과 B(김준섭) ST-1 브랜치(`feature/ST-1-b-flow-check`, PR #509) 상태를 보고 A 몫 순서를 정한다
2. 스크린샷 재촬영: UC-8 화면 SC-07 학습 경로(개념 탭 "학습 경로")·SC-04 대시보드 "다음에 배울 개념"·SC-10 카드 상세 선수 → 이 개념 → 다음·SC-08 퀴즈 결과 "학습 경로 다음" → `docs/산출물/screens/` + `06-화면설계서.md` UC-8 절에 `<img>` (BE `local` + FE dev 서버, 메모리 확인 뒤)
3. 산출물 07 재생성 `node scripts/export-api-doc.mjs`, 08 AI 활용에 UC-2·3·8 사례 반영

## 막힌 점

없음.

## 주의

- PR 열 때 본문 `Roadmap: ST-1 (일부)`. ST-1 끝 날짜는 마지막 ST-1 PR에서만 고친다
- 87cd859: UC-1 `FlowServiceTest#AC11_큐_거부면_FAILED` 불안정 고침(공유 mock `anyLong()` → 이 흐름 ID). 비슷한 `never()…anyLong()` 패턴이 다른 비동기 테스트에도 있으면 같은 문제
