---
name: lane
description: 같은 사람이 worktree 레인 여러 개에서 Claude 세션을 동시에 돌린다 (#372). 레인 목록·동시에 띄울 만한 로드맵 항목 제안·사람 승인 뒤 레인 만들기와 새 세션 띄우기·끝난 레인 정리. "세션 여러 개", "동시에 작업", "레인", "worktree 띄워", "병렬 세션", "/lane" 요청 시 사용.
---

# /lane — 동시 세션 레인

레인은 `.claude/worktrees/<레인>`에 있는 worktree 하나다. 레인마다 브랜치, NOW 파일(`docs/handoff/NOW-<key>.<레인>.md`), dev 서버 포트(`.harness/lane.json`: BE 8080+n · FE 5173+n)를 따로 쓴다. 메인 작업 트리 세션은 지금처럼 `NOW-<key>.md`를 쓴다.
상한은 메인을 포함해 `MAX_SESSIONS`(지금 8, `scripts/lib/lanes.mjs`)다. 12-07 중간 점검에서 2개로 두었다가(기획서 7.8절 39) 12-15에 NU-1d~h 화면 이전을 병렬로 끝내려고 3개로 늘렸고(7.8절 43), 12-20에 UX-8a·b·c 레인 셋을 동시에 띄우려고 8개로 늘렸다(7.8절 44). 세는 것은 실행 중인 세션이 아니라 이 PC의 작업 트리 수다. 바꾸려면 이 값을 바꾸는 하네스 커밋과 결정로그 행이 필요하다.

hook은 세션 cwd의 작업 트리로 넘겨 돈다(`.claude/hooks/run.mjs`). 그래서 레인 세션의 가드·체크포인트·상태 표시줄(`🧵 wp-4 :8081/:5174 2/2`)은 그 레인 기준이다.

## 절차

1. **보기**: `node scripts/lane.mjs list` (세션·브랜치·포트·각 NOW의 현재 기능)와 `node scripts/lane.mjs suggest` (의존이 끝났고 2일 안에 시작하는 내 미완료 항목).
2. **고르기**: 후보 중 **지금 세션들과 파일이 겹치지 않는 것**만 권한다. 판단 근거는 같은 도메인 패키지·같은 화면·같은 마이그레이션 영역이다. 겹치면 이유를 말하고 권하지 않는다.
   - 겹쳐도 되는 것: 작업로그·결정로그(`merge=union`), 로드맵·WBS 행(나중 PR이 `git merge origin/develop`으로 푼다), openapi.json(BE 테스트로 다시 생성), 마이그레이션 번호(`node scripts/next-migration.mjs`, 나중 PR이 `git mv`로 번호만 바꾼다).
3. **승인 받기**: AskUserQuestion으로 묻는다. 예: "WP-4 레인을 만들어 새 터미널에서 세션을 띄울까요?" 선택지는 **띄우기 (추천)**, **레인만 만들기**(세션은 사람이 직접 연다), **안 함**이다. 질문에는 항목, 브랜치(새로 만들지 이어 갈지), 포트, 겹칠 수 있는 파일을 적는다. **승인 없이 `lane.mjs new·open·done·prune`을 실행하지 않는다.** 이 명령들은 허용 목록에 없으므로 실행할 때 권한 프롬프트가 한 번 더 뜬다.
4. **만들기**: `node scripts/lane.mjs new <ID> [--slug <영문-slug>] [--open]`
   - 브랜치는 이렇게 정한다. 그 ID의 로컬·원격 브랜치가 있으면 그것을 이어 간다. 없으면 `origin/develop`에서 `feature/<ID>-<slug>`를 만든다. slug는 spec 파일 이름에서 가져오고, spec이 없으면 `--slug`로 준다.
   - 레인을 만들면서 다음을 한다. `frontend/node_modules`를 메인 작업 트리에 junction으로 잇는다. 포트를 배정한다. 레인 NOW를 만든다. 새로 만든 브랜치는 upstream을 풀어 두므로 첫 push는 `git push -u origin <브랜치>`로 한다.
   - `--open`을 주면 새 터미널(Windows Terminal, 없으면 cmd)에서 그 폴더의 `claude "/pickup"`을 띄운다. 모델과 effort는 그 세션에서 고른다 (CLAUDE.md "세션 운영" 표).
   - 지금 세션을 레인으로 옮기는 방법도 있다(EnterWorktree). 다만 그러면 이 세션의 메인 작업 흐름이 끊기므로, 사람이 원할 때만 한다.
5. **레인 세션에서**: `/pickup`부터 시작하고 흐름(`/spec` → `/implement` → `/pr-review`)은 같다. 차이는 다음과 같다.
   - NOW는 `node scripts/stamp.mjs --file`이 알려 주는 레인 NOW에 쓴다. 메인 NOW·다른 레인 NOW와 다른 작업 트리 아래 파일은 가드가 막는다 (절대 경로 포함).
   - dev 서버를 띄울 때 BE는 `bootRun`, FE는 `npm run dev`를 쓰면 레인 포트로 뜬다. `ui-check.mjs`도 레인 FE 포트를 기본으로 쓴다. 포트는 `node scripts/lane.mjs ports`로 확인한다.
   - 레인 BE는 로컬 DB `vibenote_<레인>`을 쓴다 (`.harness/lane.json` `db`, 처음 띄울 때 생성). PC마다 한 번 MySQL root로 `GRANT ALL PRIVILEGES ON \`vibenote\_%\`.* TO 'vibenote'@'localhost';`가 필요하다. 권한이 없어 bootRun이 실패하면 사람에게 이 SQL 실행을 부탁한다. 레인 DB에는 회원이 없으니 화면 점검 전에 그 레인 화면에서 가입한다.
   - **레인에서 `npm install`·`npm ci`를 하지 않는다.** `frontend/node_modules`는 메인 작업 트리로 이은 junction이라 메인 것이 바뀐다. 의존성을 바꾸는 항목은 메인 작업 트리 세션에서 한다.
   - 메인 작업 트리에서 `git switch`하지 않는다. 그러면 다른 세션의 브랜치가 바뀐다.
   - **다른 작업 트리 폴더로 `cd`하지 않는다.** hook은 세션 cwd의 작업 트리를 이 세션으로 보므로, 메인 세션이 레인 폴더로 `cd`하면 그 뒤 체크포인트·NOW·가드가 레인 기준으로 돈다 (반대도 같다). 작업 트리를 옮기려면 새 세션을 띄우거나 EnterWorktree를 쓴다.
6. **끝내기**: 레인 PR이 머지되면 그 레인에서 다음 항목으로 이어 갈 수 있다(`git switch -c feature/<다음 ID>-slug origin/develop`. 레인 NOW의 현재 기능을 바꾼다). 이어 가지 않을 때는 **다른 세션에서** 레인을 정리한다.
   - `node scripts/lane.mjs done <레인>`: 미커밋 변경과 push 안 한 커밋이 없는지 보고, 머지 여부를 확인한 뒤 junction을 떼고 worktree를 지운다. 브랜치는 남는다. 머지 전에 그만두는 레인은 `--abandon`을 붙인다. 맨 `git worktree remove`는 가드가 막는다.
   - 머지되어 끝난 레인의 NOW 파일은 다음 feature 브랜치에서 `node scripts/lane.mjs prune`으로 `git rm`한다. 그 브랜치에 develop 밖 커밋이 남아 있으면 지우지 않는다.

## 주의

- 레인은 이 PC에만 있다. 다른 PC에서 이어 갈 때는 그 PC에서 `lane.mjs new <ID>`를 실행하면 원격 브랜치를 이어 간다. 레인 NOW는 브랜치에 커밋되므로 함께 따라온다.
- 같은 브랜치를 두 작업 트리에서 열 수 없다 (git이 막는다).
- 동시 세션은 토큰을 세션 수만큼 쓴다. 그래서 상한을 넘겨 띄우지 않는다. 승인·리뷰·머지는 사람이 보므로, 세션이 늘수록 사람이 병목이 된다 (기획서 7.8절 18 근거).
