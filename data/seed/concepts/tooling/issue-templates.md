---
name: 버그 리포트와 이슈 템플릿 (결함 관리)
category: tooling
difficulty: BEGINNER
reference: https://docs.github.com/en/communities/using-templates-to-encourage-useful-issues-and-pull-requests/configuring-issue-templates-for-your-repository
ncs: 2001040319_21v5, 2001040320_21v5
prereq: 풀 리퀘스트와 코드 리뷰
---

## summary

결함 보고에는 재현 절차, 기대 결과, 실제 결과, 환경, 심각도가 있어야 고치는 사람이 다시 묻지 않는다. GitHub 이슈 템플릿과 이슈 폼은 이 항목을 빈칸 양식으로 만들어 빠짐없이 받게 하고, 라벨과 PR 연결로 결함이 닫힐 때까지 추적한다.

## body

## 핵심
- 결함 보고의 기본 항목: 재현 절차(번호 순서), 기대 결과, 실제 결과(에러 메시지·화면), 환경(브라우저·OS·버전·커밋), 심각도(영향 크기)와 우선순위(고칠 순서).
- 템플릿 파일은 저장소의 `.github/ISSUE_TEMPLATE/` 폴더에 둔다. 마크다운 템플릿은 본문 초안을 채워 주고, YAML 이슈 폼은 입력란이 있는 웹 양식을 만든다.
- 이슈 폼은 최상위에 `name`·`description`·`body`가 필수이고 `title`·`labels`·`assignees` 등은 선택이다. `body`에는 `markdown`(안내 글), `input`(한 줄), `textarea`(여러 줄), `dropdown`(선택), `checkboxes`(확인) 요소를 넣고, 필수 칸은 `validations`에 `required: true`를 둔다.
- 같은 폴더의 `config.yml`에서 `blank_issues_enabled: false`로 빈 이슈를 막고 `contact_links`로 질문 창구를 따로 안내한다.
- 템플릿은 기본 브랜치에 머지되어야 이슈 작성 화면에 나타난다.

## 주의
- 이슈 폼은 문서에 공개 미리보기 기능으로 표시되어 있어 문법이 바뀔 수 있다. 파일을 만들 때 공식 문법 페이지를 확인하기를 권한다.
- 폼의 `name`이 너무 짧으면 템플릿 목록에 나타나지 않는다. 세 글자보다 길게 쓴다.

## summary-beginner

버그 리포트는 고장 신고서예요. "어떻게 하면 생기는지, 원래 어땠어야 하는지, 실제로 어땠는지"를 적어야 고치는 사람이 바로 따라 해 볼 수 있어요. GitHub 이슈 템플릿은 이 칸을 미리 만들어 둔 신고 양식이에요.

## summary-junior

`.github/ISSUE_TEMPLATE/`에 YAML 이슈 폼을 두면 `textarea`·`input`·`dropdown`·`checkboxes`로 재현 절차·기대/실제 결과·환경·심각도를 받고 `validations.required`로 빈칸을 막는다. `labels`로 분류 라벨을 자동으로 붙이고, 고친 PR 본문에 `Closes #번호`를 적어 결함을 닫는다.

## summary-senior

이슈 폼은 보고 품질을 작성자의 성실함 대신 양식으로 보장한다. 필수 칸이 많으면 보고 자체가 줄어드므로, 재현과 판단에 꼭 필요한 칸만 필수로 두고 분류 라벨로 처리 흐름(접수→분류→수정→확인)을 드러내는 편이 좋다.

## body-beginner

자전거 수리점에 "자전거가 이상해요"라고만 말하면 수리공은 어디부터 봐야 할지 몰라요. "언덕에서 3단으로 바꾸면 체인이 빠져요. 원래는 그대로 걸려 있어야 해요"라고 말하면 바로 같은 상황을 만들어 보고 고칠 수 있죠. 버그 리포트도 같아요.

왜이코드에서 "분석이 안 돼요" 대신 "로그인 → 분석 요청 화면 → ZIP 올리기 → 시작을 누르면 오류 화면이 떠요. 원래는 진행 상황이 보여야 해요. 크롬, 오늘 배포본이에요"처럼 적으면 돼요. 이슈 템플릿은 이 칸들을 양식으로 만들어서 쓰는 사람이 빠뜨리지 않게 도와줘요.

## 용어
- 결함(버그): 프로그램이 기대와 다르게 동작하는 문제예요.
- 이슈: GitHub에서 할 일이나 문제를 적어 두는 게시글이에요.
- 재현 절차: 버그를 다시 일으키는 순서예요.
- 기대 결과·실제 결과: 원래 나와야 했던 것과 실제로 나온 것이에요.
- 심각도: 버그가 얼마나 큰 피해를 주는지예요. 우선순위는 얼마나 먼저 고칠지예요.
- 라벨: 이슈에 붙이는 색깔 꼬리표예요. `bug`처럼 종류를 표시해요.
- YAML: 들여쓰기로 구조를 나타내는 설정 파일 형식이에요.

## 언제 보게 되나요
- GitHub에서 "New issue"를 누르면 "버그 리포트" 같은 양식을 고르는 화면이 나올 때 봐요.
- 저장소에 `.github/ISSUE_TEMPLATE` 폴더가 보이면 이 팀이 이슈 양식을 정해 둔 거예요.

좋은 버그 리포트 하나가 고치는 시간을 크게 줄여 줘요. 내가 받는 사람이라면 무엇이 궁금할지 생각하며 칸을 채워 보세요.

## body-junior

## 핵심
- 이슈 폼 파일은 `.github/ISSUE_TEMPLATE/이름.yml`이다. 목록은 파일 이름 순으로 보이고 YAML 폼이 마크다운 템플릿보다 앞에 나온다. 순서를 정하려면 `1-bug.yml`처럼 번호를 붙인다.
- `title`에 `"[Bug]: "` 같은 접두어를 주면 제목 형식이 맞춰지고, `labels`에 `bug`·`triage`를 주면 새 이슈에 분류 대기 라벨이 자동으로 붙는다.
- `body` 요소마다 `id`를 주고 `attributes`에 `label`·`description`·`placeholder`를 적는다. `dropdown`은 `options`와 `default`(0부터 세는 기본 선택 번호)를 받는다. 로그를 받을 `textarea`에는 `render: shell`처럼 형식을 주면 응답이 코드 블록으로 보인다. `markdown` 요소는 안내 글만 보여 주고 입력을 받지 않는다.
- `config.yml`의 `blank_issues_enabled: false`는 읽기·분류 권한 사용자에게서 빈 이슈 선택지를 숨긴다. 쓰기 이상 권한자에게는 "Maintainers only"로 계속 보인다.

## 순서
1. 결함을 처리하는 흐름을 라벨로 정한다 (예: `triage` → `bug` + 심각도 → 담당자 지정 → 수정 PR).
2. 그 흐름에 필요한 정보를 폼 필드로 만든다. 재현 절차·기대/실제 결과는 필수로 둔다.
3. `config.yml`로 빈 이슈를 막고 질문은 다른 창구로 보낸다.
4. 수정 PR 본문에 `Closes #번호`를 적어 머지와 함께 이슈가 닫히게 한다.
라벨 흐름을 먼저 정해야 폼이 그 흐름에 필요한 칸만 묻게 되고, 마지막에 PR로 닫아야 "어떤 변경이 이 결함을 고쳤는지"가 이슈에 남는다.

## 주의
- 템플릿을 기능 브랜치에만 두면 이슈 화면에 나타나지 않는다. 기본 브랜치에 머지해야 적용된다.
- `Closes #번호`는 보통 PR이 기본 브랜치로 머지될 때 이슈를 닫는다. 기본 브랜치가 아닌 곳(예: develop)으로 머지하는 흐름이면 자동으로 닫히지 않을 수 있어 따로 처리한다.
- 공개 저장소라면 환경 칸에 토큰·비밀번호·개인정보를 붙이지 말라는 안내를 `markdown` 요소에 적어 두기를 권한다.

## body-senior

## 설계 의도
- 이슈 폼은 결함 정보의 형식을 입력 시점에 고정한다. 자유 서술을 나중에 다시 묻는 비용을 줄이고, 같은 칸 이름 덕분에 이슈를 비교·검색하기 쉬워진다.
- 라벨 자동 부착(`triage`)은 "아직 아무도 보지 않은 결함"을 목록으로 만들어, 분류 누락을 사람 기억 대신 필터로 찾게 한다.

## 다른 선택지
- 마크다운 템플릿 vs 이슈 폼: 마크다운은 자유롭게 고칠 수 있어 내부 팀에 가볍고, 폼은 필수 칸 강제가 필요할 때(외부 사용자, 결함 접수가 많은 저장소) 고른다.
- 심각도를 라벨로 둘지 폼의 드롭다운으로 둘지: 보고자의 판단을 받으려면 드롭다운, 팀이 분류하며 확정하려면 라벨로 둔다. 둘 다 두면 보고자 값과 확정 값을 구분할 수 있다.

## 위험
- 필수 칸을 늘리면 사소한 결함은 아예 보고되지 않는다. 재현과 판단에 꼭 필요한 칸만 필수로 둔다.
- 폼 응답은 이슈 본문의 일반 텍스트로 저장된다. 나중에 필드를 바꾸면 예전 이슈와 형식이 달라져, 본문을 파싱하는 자동화가 있으면 함께 고쳐야 한다.

## example

```yaml
# .github/ISSUE_TEMPLATE/1-bug.yml
name: 버그 리포트
description: 재현할 수 있는 결함을 알려 주세요.
title: "[Bug]: "
labels: ["bug", "triage"]
body:
  - type: markdown
    attributes:
      value: 결함 하나에 이슈 하나를 써 주세요. 토큰·비밀번호는 붙이지 마세요.
  - type: textarea
    id: steps
    attributes:
      label: 재현 절차
      placeholder: |
        1. 로그인하고 분석 요청 화면에서 ZIP을 올린다
        2. 시작을 누른다
    validations:
      required: true
  - type: textarea
    id: expected
    attributes:
      label: 기대 결과
    validations:
      required: true
  - type: textarea
    id: actual
    attributes:
      label: 실제 결과 (에러 메시지·화면)
    validations:
      required: true
  - type: input
    id: environment
    attributes:
      label: 환경
      placeholder: 크롬 131, Windows 11, 커밋 abc1234
  - type: dropdown
    id: severity
    attributes:
      label: 심각도
      options:
        - 높음 (주요 기능을 쓸 수 없음)
        - 보통 (우회 방법이 있음)
        - 낮음 (표시·문구 문제)
      default: 1
    validations:
      required: true
  - type: checkboxes
    id: checks
    attributes:
      label: 확인
      options:
        - label: 같은 결함이 이미 열려 있는지 검색했습니다
          required: true
```

```yaml
# .github/ISSUE_TEMPLATE/config.yml
blank_issues_enabled: false
contact_links:
  - name: 사용법 질문
    url: https://example.com/help
    about: 결함이 아닌 질문은 여기에 남겨 주세요.
```
