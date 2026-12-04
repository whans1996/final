---
name: handoff
description: PC를 옮기거나 세션을 마칠 때 내 NOW 파일 갱신, 작업로그 기록, 커밋(테스트 통과 시 정식, 아니면 wip), push까지 한 번에 한다. "교대", "인수인계", "넘길게", "오늘 여기까지", "집에서 이어서", "토큰 떨어질 것 같아", "/handoff" 요청 시 사용.
---

# /handoff — 인수인계

다음 세션(내 다른 PC, 또는 드물게 상대)이 **이 대화를 전혀 보지 못한 채** 이어받는다고 가정하고 남긴다.
두 사람이 병렬로 일하므로 **내 NOW 파일**(`node scripts/stamp.mjs --file` → `docs/handoff/NOW-<dh|js>.md`, 동시 세션 레인이면 `NOW-<dh|js>.<레인>.md`, #372)만 고친다. 상대 NOW 파일과 내 다른 세션(메인·다른 레인)의 NOW는 건드리지 않는다. 레인 세션의 교대는 그 레인 브랜치만 커밋·push한다 (다른 PC는 `node scripts/lane.mjs new <ID>`로 같은 브랜치를 이어 간다).
토큰이 부족해 보이면 1~3단계만 최소로 하고 4단계는 `node scripts/handoff.mjs`로 대신한다.

## 절차

0. **사실 모으기**: `node scripts/stamp.mjs --draft` 한 번으로 내 마지막 작업로그 뒤의 커밋, 바뀐 영역, 검증 상태, PR·CI를 본다. git·gh를 따로 여러 번 부르지 않는다.
1. **내 NOW 파일 덮어쓰기** (기존 섹션 구조 유지, 30줄 이내)
   - 본문(`## 현재 기능`부터 끝까지, `갱신:` 줄 없이)을 `.harness/now-body.md`에 쓰고 `node scripts/stamp.mjs --write-now .harness/now-body.md`로 바꾼다. 머리말(제목·`>` 안내)은 그대로 두고 `갱신:` 줄은 지금 값으로 쓴다 (NOW 파일을 통째로 Write하다 머리말을 깨뜨린 #166). 본문을 고치지 않고 갱신 줄만 바꿀 때는 `--touch-now`. 시각·PC를 짐작해 쓰지 않는다 (다음 세션 hook이 이 값으로 PC 전환을 감지한다). PC가 미등록이면 사용자에게 `node scripts/setup.mjs --pc <id>`를 요청한다.
   - `## 현재 기능`: 기능 ID, 이름, spec 경로 (첫 줄은 상대 세션에 요약으로 보이므로 한 줄로 상태까지)
   - `## 진행`: AC별 ✅ / 🟡(상태 설명) / ⬜
   - `## 바로 다음 할 일`: 번호 목록. 파일 경로, 메서드, 테스트 이름까지. 첫 항목은 30분 안에 끝낼 수 있는 크기로.
   - `## 막힌 점 / 결정 필요`: 시도한 것과 결과 포함. 사람 결정이 필요한 것은 따로 표시.
   - `## 주의`: 새 마이그레이션(번호), 바뀐 환경변수, 새 의존성, 일부러 깨 둔 테스트, 상대에게 알려야 할 공통 코드 변경 등
2. **spec 체크리스트 갱신**: 현재 spec의 구현 체크리스트와 "결정 필요"를 실제 상태에 맞춘다.
3. **작업로그 추가**: 메모 3줄만 쓰고 나머지는 스크립트가 채운다. 작업로그 파일은 읽지도 고치지도 않는다.

```
node scripts/stamp.mjs --append-log --did "한 일 (무엇을, 왜)" --next "다음 할 일 핵심 한 줄" --blocked "막힌 점 (없으면 생략)" [--ai "AI 활용 사례"]
```

   - 머리 줄(시각·작업자·PC·브랜치)과 `커밋:` 줄(내 마지막 항목 뒤 이 브랜치 커밋)은 자동이다. `--did`에는 커밋 제목을 되풀이하지 말고 다음 세션이 알아야 할 맥락(왜 이렇게 했는지)을 쓴다.
   - 파일은 `merge=union`이라 로컬 병합에서는 상대 항목과 충돌하지 않는다. 단 GitHub PR 머지는 union을 쓰지 않으므로 develop을 합친 병합 커밋을 push해야 PR 충돌 표시가 풀린다 (#86).
   - `--ai`: 보고서에 쓸 만한 사례 한 줄 (예: "guard가 커밋된 V2 수정을 막아 새 V3로 처리", "reviewer가 Zip Slip 누락 발견").

   - `AI 활용` 줄은 기록할 만한 사례가 있을 때만 쓴다. 최종 산출물 "외부 API·생성형 AI 활용" 문서의 소재가 된다.
   - `AI 활용` 줄을 썼고 Notion MCP(`notion-create-pages`)를 쓸 수 있으면 `docs/notion.md`의 "AI 활용·트러블슈팅 사례" DB에 행을 하나 추가한다(제목 한 줄, 날짜, 분류, 기능, 브랜치·PR, 내용). 없으면 건너뛴다. 정본은 작업로그다.
   - 막힌 점 중 이번 기능 밖으로 미루는 후속 작업은 `gh issue create --label follow-up --label area:<A|B|common> --assignee @me`로 등록하고 NOW 파일에는 이슈 번호만 적는다. 영역 라벨은 내 영역이면 `node scripts/stamp.mjs --area` 출력(김동환 `area:A`, 김준섭 `area:B`), 하네스·공통 코드면 `area:common`이다. 누군가의 작업을 막는 이슈면 `--label blocker`도 단다. 본문은 `.github/ISSUE_TEMPLATE/follow-up.md` 형식.

4. **커밋과 push**
   - 보호 브랜치(main/develop)면 멈추고 사용자에게 알린다.
   - `node scripts/verify.mjs`(또는 verifier 에이전트)로 변경 영역 검증.
     - 통과: 남은 변경을 의미 단위 커밋 (`feat(F-xx): ...` 등).
     - 실패 또는 작업 중간: `wip(F-xx): <어디까지 했는지 한 줄>` 로 커밋. wip는 커밋 hook의 빠른 검사와 pre-push 전체 검증의 예외다.
   - `git add`는 경로를 지정한다. `.env`·키 파일이 섞이지 않았는지 `git status`로 확인.
   - `git push -u origin <브랜치>` (`origin` = GitHub. `gitlab` 원격은 제출 전용이라 push하지 않는다). wip가 아닌 tip은 pre-push 전체 검증이 돌므로 Bash `timeout` 600000으로 실행한다. 원격이 없거나 실패하면 그 사실을 보고한다 (커밋은 로컬에 남는다).
   - 이 브랜치에 열린 PR이 있으면 `gh pr view --json url,statusCheckRollup`으로 CI 상태를 확인해 NOW 파일 주의 섹션에 적는다.
   - push 뒤 `node scripts/weekly.mjs --record`로 이 PC의 가드·토큰 지표를 지표 이슈(라벨 `harness-metrics`)에 올린다 (#181: PC마다 따로 쌓여 주간 `/progress`가 4대를 합치려면 필요하다). 실패하면 보고에 한 줄 적고 넘어간다.
5. **보고**: 커밋 해시, push 여부, 다음 PC에서 할 첫 행동(`git switch <브랜치> && git pull` → `/pickup`)을 3줄로. 넷째 줄에 `node scripts/roadmap.mjs --next` 출력(➡️ 다음 로드맵 항목·추천 모델/effort)을 그대로 붙인다. 지금 브랜치 항목의 PR이 이미 머지됐으면 `--next --after <그 항목 ID>`로 같은 트랙의 다음 항목을 본다. NOW 파일 "바로 다음 할 일"이 그 항목과 다르면 이유를 NOW 파일에 적는다.

## 주의

- 일부러 깨 둔(red) 테스트가 있으면 NOW 파일 주의 섹션에 테스트 이름을 적는다.
- 이 스킬은 코드를 새로 작성하지 않는다. 남은 구현은 다음 할 일로 넘긴다.
- 보고 끝에 "다음 세션은 `/clear`(또는 새 터미널) 후 `/pickup`으로 시작"을 안내한다. 같은 대화를 이어 가면 지난 컨텍스트를 턴마다 다시 읽는다.
