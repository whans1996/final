---
name: 풀 리퀘스트와 코드 리뷰
category: tooling
difficulty: BEGINNER
reference: https://docs.github.com/en/pull-requests/collaborating-with-pull-requests/proposing-changes-to-your-work-with-pull-requests/about-pull-requests
ncs: 2001020233_23v5, 2001020214_23v6, 2001020229_23v6
prereq: Git 브랜치와 병합 (git merge)
---

## summary

풀 리퀘스트(PR)는 한 브랜치의 변경을 다른 브랜치에 합치자고 제안하는 GitHub 기능이다. 합치기 전에 변경 내용·커밋·자동 검사 결과를 한곳에서 보며 토론하고 리뷰해, 문제를 일찍 잡고 코드 품질을 지킨다.

## body

## 핵심
- 흐름: 작업 브랜치(head)에서 커밋하고 push → 합칠 대상 브랜치(base)를 골라 PR 생성 → 리뷰·수정 → 병합.
- PR 화면은 탭으로 나뉜다. Conversation(설명·타임라인·댓글·리뷰), Commits(브랜치 변화), Checks(자동 테스트·빌드), Files changed(리뷰어가 보는 diff), Findings(코드 스캐닝 같은 자동 리뷰 결과)다.
- 병합 상태(merge status)는 PR 머리 부분과 병합 상자에 막는 요인·빠진 승인 같은 조건을 보여 준다.
- draft PR은 병합할 수 없고 코드 오너에게 리뷰 요청이 자동으로 가지 않는다. ready for review로 바꾸면 코드 오너에게 리뷰가 요청된다.

## 주의
- 완성 전 작업을 공유할 때는 일반 PR 대신 draft PR로 열면 정식 리뷰 요청 없이 진행 상황을 보여 줄 수 있다.
- PR을 연 뒤 base 브랜치가 바뀌면, 같은 두 브랜치라도 PR 화면과 compare 화면의 diff가 다르게 보일 수 있다. PR 화면은 그 PR이 들여온 변경에 집중한다.
- fork는 원본(upstream) 저장소와 Git 데이터를 공유하므로, fork에 올린 내용은 upstream과 다른 fork에서도 접근할 수 있다.

## summary-beginner

풀 리퀘스트는 "제가 고친 내용을 팀 코드에 합쳐도 될까요?" 하고 올리는 검토 요청서예요. 팀원이 변경 내용을 읽고 댓글로 의견을 준 뒤, 괜찮으면 합쳐요.

## summary-junior

head 브랜치를 push한 뒤 base 브랜치를 골라 PR을 연다. Files changed 탭의 diff로 리뷰하고 Checks 탭에서 CI를 확인하며, 병합 상태의 조건이 모두 풀리면 병합한다.

## summary-senior

PR은 병합 전에 변경·토론·자동 검사·승인을 한 단위로 묶어 기준 브랜치를 보호하는 장치다. 리뷰를 기다리는 시간이 생기는 대신, 문제를 base 브랜치에 들어가기 전에 잡는다.

## body-beginner

풀 리퀘스트는 회사에서 결재 서류를 올리는 것과 비슷해요. 내 브랜치에서 고친 내용을 서류로 올리면, 팀원이 내용을 읽고 "여기는 이렇게 바꾸면 좋겠어요" 같은 의견을 달아 줘요. 고칠 점을 반영하고 승인을 받으면 팀의 기준 브랜치에 합쳐요. PR 화면에는 바뀐 줄을 보여 주는 탭, 커밋 목록 탭, 자동 테스트 결과 탭이 있어서 리뷰어가 필요한 정보를 한곳에서 볼 수 있어요. 아직 다 만들지 않았다면 draft(초안)로 열어서 "진행 중이에요"라고 보여 줄 수도 있어요.

## 용어
- 브랜치: 원래 코드와 떨어져서 작업하는 갈래예요.
- base 브랜치: 내 변경을 합쳐 넣을 대상 브랜치예요 (예: `develop`).
- head 브랜치: 내 변경이 들어 있는 작업 브랜치예요.
- 병합(merge): 한 브랜치의 변경을 다른 브랜치에 합치는 일이에요.
- 리뷰: 다른 사람이 변경을 읽고 의견이나 승인을 남기는 일이에요.
- diff: 바뀌기 전과 후를 줄 단위로 비교해 보여 주는 화면이에요.

## 언제 보나요
팀 프로젝트에서 내 브랜치 작업을 `develop`이나 `main`에 합치고 싶을 때 처음 만들게 돼요.

## body-junior

## 순서
1. `feature/login` 같은 topic 브랜치를 만들어 커밋하고 원격에 push한다.
2. base(`develop`)와 head(`feature/login`)를 골라 PR을 연다. 완성 전이면 draft로 연다.
3. GitHub는 PR을 열 때 head 브랜치와, 가능하면 시뮬레이션한 병합 결과를 가리키는 임시 Git 참조를 만든다. CI 같은 연동 도구는 base 브랜치를 바꾸지 않고 이 참조로 PR을 평가한다.
4. 리뷰어는 Files changed 탭에서 diff를 읽고 댓글·리뷰를 남긴다. 작성자는 같은 브랜치에 커밋을 더 push해 반영한다.
5. 병합 상태에 막는 요인과 빠진 승인이 없으면 병합한다.

## 왜 이 순서인가
변경을 base에 넣기 전에 검사와 토론을 끝내려는 순서다. 임시 병합 참조 덕분에 "합치면 어떻게 되는가"를 base를 건드리지 않고 미리 확인할 수 있다.

## 주의
- draft PR은 병합할 수 없다. 리뷰를 받을 준비가 되면 ready for review로 바꾸고, 반대로 언제든 다시 draft로 돌릴 수 있다.
- 오래 열어 둔 PR은 base가 앞서 나가 diff가 compare 화면과 달라 보일 수 있다. 리뷰는 PR 화면 기준으로 본다.

## body-senior

## 설계 의도
PR은 변경 설명·커밋 이력·자동 검사·diff·자동 리뷰 결과를 한 화면에 모아, 작성자와 리뷰어가 병합 시점을 함께 정하게 한다. 병합 조건(승인·검사)은 병합 상태로 드러나므로 규칙을 사람의 기억이 아니라 화면에서 확인한다. 대가는 리뷰 대기 시간과, 오래 열린 PR일수록 base와 멀어지는 비용이다.

## 다른 선택지
- fork and pull 모델: 읽기 권한만 있어도 upstream을 fork해 PR을 보낼 수 있다. 사전 조율 없이 기여할 수 있어 오픈 소스에서 널리 쓰인다.
- shared repository 모델: 협업자가 한 저장소에 push 권한을 갖고 topic 브랜치를 만들어 PR로 합친다. 작은 팀과 비공개 프로젝트에서 더 일반적이다.
- 진행 중 공유는 draft PR로, 정식 리뷰 요청은 ready for review 전환으로 단계를 나눌 수 있다.

## 위험
- fork는 upstream과 Git 데이터를 공유하므로, fork에 올린 비밀값은 upstream과 다른 fork에서도 보일 수 있다.
- CI가 시뮬레이션한 병합 참조를 기준으로 돌면 head 브랜치 단독 결과와 다를 수 있다. CI 결과가 로컬과 다르면 이 참조를 먼저 의심해 본다.

## diagram
sequenceDiagram
  participant D as 작성자
  participant G as GitHub
  participant R as 리뷰어
  participant CI as 자동 검사
  D->>G: 브랜치 push 후 PR 생성
  G->>CI: 테스트·린트 실행
  R->>G: 코드 리뷰와 의견
  G-->>D: 수정 요청
  D->>G: 추가 커밋
  CI-->>G: 통과
  R->>G: 승인
  D->>G: 병합

## practice
- PR은 작게 만들고 설명에 무엇을, 왜 바꿨는지와 확인 방법을 적는다.
- 올리기 전에 내가 먼저 변경 내용을 훑어 불필요한 파일이나 디버그 코드를 지운다.
- 리뷰 의견에는 고친 뒤 답하거나 이유를 적어 근거를 남긴다.
- CI가 통과하고 승인을 받은 뒤에만 병합한다.

## interview
- **Q. PR은 왜 쓰나요?**
  - 병합 전에 변경을 보여 주고 리뷰와 자동 검사를 거쳐 품질을 확인하는 협업 절차다.
- **Q. 좋은 PR의 조건은요?**
  - 변경 범위가 작고 목적이 분명하며 테스트와 설명이 함께 있어 리뷰어가 빨리 이해할 수 있다.
- **Q. 리뷰 의견에 동의하지 않으면요?**
  - 근거를 들어 논의하고, 합의가 안 되면 팀 기준이나 담당자의 결정을 따른다.

## example

```bash
# 1) develop에서 작업 브랜치(head)를 만든다
git switch develop
git pull
git switch -c feature/login

# 2) 커밋하고 원격에 push
git add src/login
git commit -m "feat(auth): 로그인 폼 추가"
git push -u origin feature/login

# 3) base=develop, head=feature/login으로 draft PR 열기 (GitHub CLI)
gh pr create --base develop --head feature/login --draft \
  --title "feat(auth): 로그인 폼" --body "진행 중: 검증 메시지 남음"

# 4) 준비되면 ready for review로 바꿔 코드 오너에게 리뷰 요청
gh pr ready

# 5) 리뷰 반영은 같은 브랜치에 커밋을 더 push하면 PR에 붙는다
git commit -am "fix(auth): 리뷰 반영"
git push

# 6) CI(Checks 탭) 결과 확인
gh pr checks
```
