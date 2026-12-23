---
name: git rebase와 merge 고르기
category: tooling
difficulty: JUNIOR
reference: https://git-scm.com/docs/git-rebase
ncs: 2001020233_23v5, 2001020234_23v2
prereq: Git 브랜치와 병합 (git merge)
---

## summary

`git rebase`는 내 커밋들을 새 기준점 위에 하나씩 다시 적용해 히스토리를 일직선으로 만든다. 다른 사람과 함께 쓰는 브랜치는 merge로 받고, rebase는 혼자 쓰는 브랜치를 정리할 때 쓰기를 권한다.

## body

## 핵심
- `git rebase <upstream>`은 upstream에 없는 내 커밋을 골라 upstream 끝 위에 순서대로 다시 적용한다.
- 다시 적용된 커밋은 내용이 같아도 새 커밋이다. 원래 커밋은 그 브랜치에 남지 않는다.
- `git rebase -i`는 커밋 목록을 편집기로 열어 `pick`·`reword`·`squash`·`fixup`·`drop`으로 정리하게 해 준다.
- 충돌이 나면 해당 커밋에서 멈춘다. 고친 뒤 `git add` → `git rebase --continue`, 건너뛰려면 `--skip`, 취소는 `--abort`.

## 주의
- 다른 사람이 이미 받아 간 브랜치는 rebase하지 말고 merge로 합치기를 권한다.
- rebase 중에는 ours와 theirs가 merge 때와 반대다. ours는 새 기준 위에 쌓인 쪽, theirs는 내 브랜치 커밋이다.
- 잘못 rebase했으면 `ORIG_HEAD`나 reflog(`브랜치@{1}`)로 이전 끝을 찾아 되돌린다.

## summary-beginner

rebase는 내가 쌓은 커밋들을 떼어 내서 최신 기준 위에 다시 하나씩 붙이는 명령이에요. 기록이 한 줄로 깔끔해지지만, 커밋이 새로 만들어져서 함께 쓰는 브랜치에는 조심해야 해요.

## summary-junior

`git rebase <upstream>`은 upstream에 없는 커밋을 cherry-pick처럼 upstream 끝에 차례로 다시 적용한다. `-i`로 커밋을 합치거나 고치고, 충돌 시 `--continue`·`--skip`·`--abort`로 진행한다.

## summary-senior

rebase는 커밋을 새로 만들어 일직선 히스토리를 얻는 대신 기존 커밋의 정체성을 버린다. 기본으로 병합 커밋도 버리므로, 줄기 구조를 지키려면 `--rebase-merges`로 병합 커밋을 다시 만들게 해야 한다.

## body-beginner

rebase는 블록을 옮겨 쌓는 일과 비슷해요. 내가 어제 쌓은 블록 세 개를 떼어 내고, 그사이 팀원이 올려 둔 최신 블록 위에 같은 순서로 다시 올려요. 결과만 보면 처음부터 최신 위에서 작업한 것처럼 한 줄로 보여요. 하지만 다시 올린 블록은 새 블록이라 이름(해시)이 바뀌어요. 그래서 이미 다른 사람이 가져간 블록을 이렇게 바꾸면 그 사람의 기록과 어긋나요. 그래서 처음에는 혼자 쓰는 브랜치를 PR 전에 정리할 때만 rebase를 써 보고, 함께 쓰는 브랜치는 merge로 받기를 권해요.

## 용어
- upstream: `git rebase <upstream>`에서 내 커밋을 옮겨 붙일 출발점이에요. 생략하면 브랜치에 설정된 upstream을 써요.
- 대화형 rebase(`-i`): 커밋 순서를 바꾸거나 여러 커밋을 하나로 합칠 때 쓰는 방식이에요. 목록의 `pick`을 `squash`·`fixup`·`edit` 같은 명령으로 바꿔요.
- `ORIG_HEAD`: rebase 시작 전 브랜치 끝을 가리키는 표시예요. 되돌릴 때 써요.

## body-junior

## 순서
1. Git은 현재 브랜치에서 upstream에 없는 커밋 목록을 만든다.
2. upstream 끝으로 이동한다(분리된 HEAD 상태).
3. 목록의 커밋을 하나씩 다시 적용한다. 충돌이 나면 그 커밋에서 멈춘다.
4. 끝나면 브랜치 이름을 새로 만든 마지막 커밋으로 옮긴다.

이 순서 때문에 충돌을 커밋마다 따로 풀게 된다. merge는 한 번에 풀지만 rebase는 커밋 수만큼 멈출 수 있다.

## 자주 쓰는 형태
- `git rebase -i HEAD~3`: 최근 세 커밋을 정리한다. 목록의 커밋 이름은 고치지 말고 앞의 명령만 바꾼다.
- `git commit --fixup <커밋>` 후 `git rebase -i --autosquash`: fixup 커밋을 대상 바로 뒤로 옮겨 합친다.
- `--autostash`: 커밋 안 한 변경을 잠시 치워 두고 rebase한 뒤 다시 적용한다.

## 주의
- 충돌 해결 중 ours·theirs가 merge와 반대다. ours 전략으로 rebase하면 내 브랜치의 패치가 모두 비워져 의미가 없다.
- 그만두는 방법이 둘이다. 시작 전으로 돌아가려면 `--abort`, 지금 상태를 그대로 두고 rebase만 끝내려면 `--quit`을 쓴다.
- 이미 push해 다른 사람이 받은 브랜치는 rebase하지 말고 merge로 받기를 권한다.

## body-senior

## 고르는 기준
- rebase는 기본으로 병합 커밋을 할 일 목록에서 빼고, 옮긴 커밋을 하나의 일직선 브랜치로 놓는다.
- 그래서 혼자 쓰는 브랜치를 PR 전에 다듬을 때 쓰고, 여러 사람이 받아 가는 브랜치는 merge로 합치기를 권한다.

## 실제로 생길 위험
- 내 브랜치가 딛고 선 공유 브랜치를 누군가 rebase해 force push하면, 내 브랜치는 사라진 옛 커밋을 끌고 다니게 된다. 다시 맞출 때는 옛 기준 위치를 reflog에서 찾아 `--onto`로 지정한다.
- 잘못된 rebase를 되돌릴 때는 reflog에서 rebase 전 위치를 찾아 그리로 reset한다. `ORIG_HEAD`는 다른 명령이 덮어쓸 수 있어 믿을 만한 복구 지점이 아니다.

## 다른 선택지
- `--rebase-merges`: 병합 커밋을 펴지 않고 다시 만들어 줄기 구조를 지킨다.
- `--onto`: 다른 기준으로 옮기거나 중간 커밋 범위를 빼낸다.
- `--keep-base`: 새 커밋을 만들 출발점을 upstream과 브랜치의 merge base로 둔다.

## example

```bash
# 혼자 쓰는 기능 브랜치를 PR 전에 최신 develop 위로 옮기기
git switch feature/quiz
git fetch origin
git rebase origin/develop

# 충돌이 나면 해당 커밋에서 멈춘다
git status
git add src/main/java/com/example/quiz/QuizService.java
git rebase --continue           # 이 커밋 건너뛰기: --skip, 전체 취소: --abort

# 최근 커밋 정리: 오타 수정 커밋을 대상 커밋에 합치기
git commit --fixup HEAD~1
git rebase -i --autosquash HEAD~3

# 잘못 rebase했을 때 이전 끝 찾기
git reflog show feature/quiz
git reset --hard feature/quiz@{1}

# 공유 브랜치(develop 등)는 rebase 대신 merge로 받는다
git switch feature/quiz
git merge origin/develop
```
