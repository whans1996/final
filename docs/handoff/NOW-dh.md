# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-29 07:36 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/L-1b-wrong-notes

## 현재 기능

**L-1b 풀이 기록·오답 노트·선지 다시 섞기** `docs/specs/L-1b-wrong-notes.md` (**DONE**) · 브랜치 `feature/L-1b-wrong-notes` · **PR #263 머지 대기**

## 진행

- ✅ BE AC1~AC9, FE AC10~AC14. 에러 코드 `QUIZ_001`(결정로그 11-28)
- ✅ contract-checker 0건, 화면 점검 9화면 라이트·다크·375px, 산출물 01·02·06·07, #250 칸 체크
- ✅ reviewer 반드시 1(회차 상세 로딩 경합)+권장 2 반영 (f3743bc)
- ✅ PR #263: CI 초록, **Codex ✅ f3743bc** (재리뷰 1회, 지적 없음)
- ✅ 완료 표시: spec DONE, 로드맵·WBS·간트 L-1b 11/28~11/29, L-1c 11/30~12/05로 당김(의존 L-1b가 일찍 끝남)

## 바로 다음 할 일

1. 사람이 GitHub에서 PR #263 머지 (머지일이 11/29가 아니면 다음 /pickup이 로드맵 L-1b 끝·L-1c 시작을 바로잡는다)
2. `/clear` → `/pickup` → 다음 항목: K-3b(시드 ③출처 대조, GMS) · P-1b(증분 재분석) · L-1c(루프 닫기, `/spec L-1c`)
3. 8081 BE·5174 FE 임시 서버는 이 세션에서 끔. `.harness/vite-l1b.config.mjs`·`.harness/l1b-final.mjs`는 재점검용(gitignore)

## 막힌 점 / 결정 필요
- 유스케이스 PNG는 PlantUML jar가 없어 `.puml`만 고침 (I-1a·L-1b 모두 PNG 미반영)
- 사람: 노션 초대, F-05b liveTest + #226 실제 LLM 점검(12/08 전), #251 js PC `--move-env`

## 주의
- 공통 파일 @JoonseobKim 멘션은 PR #263 본문에 있음. 8080·5173 옛 서버는 건드리지 않음
