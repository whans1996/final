---
name: GitHub Actions CI 워크플로
category: tooling
difficulty: JUNIOR
reference: https://docs.github.com/en/actions/get-started/understand-github-actions
ncs: 2001020233_23v5, 2001020214_23v6, 2001020206_23v6, 2001040310_21v5
prereq: 풀 리퀘스트와 코드 리뷰, package-lock.json과 npm ci
---

## summary

GitHub Actions는 빌드·테스트·배포를 자동화하는 CI/CD 플랫폼이다. `.github/workflows`의 YAML 파일로 워크플로를 정의해, push나 pull request 같은 이벤트가 일어날 때마다 러너에서 잡과 스텝을 실행한다.

## body

## 핵심
- 워크플로(workflow): 하나 이상의 잡을 실행하는 자동화 과정이다. 저장소의 `.github/workflows` 디렉터리에 YAML 파일로 두고, 저장소 하나에 여러 개를 둘 수 있다.
- 이벤트(event): 워크플로 실행을 일으키는 저장소 활동이다. pull request 생성, 이슈 열기, 커밋 push 외에 일정·REST API 호출·수동 실행으로도 시작할 수 있다.
- 잡(job): 같은 러너에서 실행되는 스텝 묶음이다. 잡끼리는 기본으로 의존이 없어 병렬로 돌고, 의존을 걸면 앞 잡이 끝난 뒤 실행된다.
- 스텝(step): 직접 쓴 셸 스크립트이거나 액션이다. 기본으로 순서대로 실행되고, 같은 러너를 쓰므로 앞 스텝의 결과를 뒤 스텝이 쓸 수 있다.
- 액션(action)은 저장소 체크아웃·툴체인 설정처럼 자주 하는 일을 묶은 재사용 단위이고, 러너(runner)는 워크플로를 실행하는 서버다.

## 주의
- 워크플로 실행마다 새로 준비된 가상 머신에서 돌므로, 저장소 코드를 쓰려면 먼저 체크아웃 액션으로 받아 와야 한다.
- 다른 잡의 결과가 필요한 잡에는 `needs`로 의존을 적는다. 적지 않으면 병렬로 시작되어 순서가 보장되지 않는다.
- 러너 하나는 한 번에 잡 하나만 실행한다. 여러 운영체제나 언어 버전에서 같은 잡을 돌리려면 matrix를 쓴다.

## summary-beginner

GitHub Actions는 코드를 올릴 때마다 대신 빌드하고 테스트해 주는 로봇 도우미예요. 무엇을 언제 할지는 저장소의 `.github/workflows` 폴더에 YAML 파일로 적어 둬요.

## summary-junior

`.github/workflows/*.yml`에 `on`으로 트리거 이벤트(`push`·`pull_request`)를, `jobs`에 잡을 적는다. 잡마다 `runs-on`으로 러너를 고르고 `steps`에서 `uses`(액션)나 `run`(셸 명령)을 순서대로 실행한다.

## summary-senior

잡을 실행 단위로 나눠 기본은 병렬로 돌리고 필요한 곳에만 의존을 거는 구조다. 실행마다 새 가상 머신을 쓰므로 결과가 이전 실행에 덜 흔들리는 대신, 잡 사이에 상태를 넘기려면 따로 설계해야 한다.

## body-beginner

GitHub Actions는 공장의 자동 검사 라인과 비슷해요. 부품(코드)이 들어올 때마다 정해진 순서대로 조립(빌드)하고 검사(테스트)해서 불량이 있으면 알려 줘요. 무엇을 어떤 순서로 할지는 `.github/workflows` 폴더의 YAML 파일에 적어요. 그러면 누군가 pull request를 열거나 코드를 push할 때마다 GitHub가 준비한 컴퓨터에서 그 일을 자동으로 해 줘요. 팀 프로젝트에서는 리뷰어가 코드를 읽기 전에 빌드와 테스트가 통과했는지 먼저 확인할 수 있어서 좋아요.

## 용어
- CI(지속적 통합): 코드를 합칠 때마다 자동으로 빌드·테스트하는 방식이에요.
- 워크플로: 자동으로 실행할 작업 전체를 적은 YAML 파일 하나예요.
- 이벤트: push, pull request 열기처럼 워크플로를 시작하게 하는 일이에요.
- 잡과 스텝: 잡은 한 컴퓨터에서 하는 일 묶음이고, 스텝은 그 안의 한 단계예요.
- 러너: 워크플로를 실제로 실행하는 컴퓨터(서버)예요.

## 언제 보나요
저장소에 `.github/workflows/gradle.yml` 같은 파일이 있거나, pull request 화면에 초록 체크·빨간 X 표시가 보이면 GitHub Actions가 돌고 있는 거예요.

## body-junior

## 순서
1. 저장소에서 이벤트가 일어나면 그 이벤트를 `on`에 적은 워크플로가 실행된다. CI라면 보통 `push`와 `pull_request`를 함께 건다.
2. `jobs` 아래 잡들이 시작된다. 의존이 없는 잡은 병렬로 돌고, `needs: build`처럼 의존을 건 잡은 `build`가 끝나기를 기다린다.
3. 잡은 자기 러너(가상 머신이나 컨테이너)에서 `steps`를 위에서부터 차례로 실행한다.

## 왜 이 순서인가
스텝들은 같은 러너에서 돌아 파일 시스템을 공유하므로, 체크아웃 → 툴체인 설정 → 빌드 → 테스트 순서로 두면 앞 단계가 만든 결과를 뒤 단계가 그대로 쓴다. 반대로 잡은 서로 다른 러너에서 돌기 때문에 순서가 필요할 때만 `needs`를 건다. 여러 아키텍처 빌드 잡을 병렬로 돌리고, 그 빌드들에 의존하는 패키징 잡을 마지막에 두는 식이다.

## 주의
- `actions/checkout` 스텝을 빼면 러너에는 저장소 코드가 없다. 실행마다 새 가상 머신이기 때문이다.
- 액션은 `uses: 소유자/이름@버전`으로 쓴다. 직접 셸 명령을 쓰려면 `run`을 쓴다.
- 러너 운영체제는 `runs-on`으로 고른다. GitHub는 Ubuntu Linux·Windows·macOS 러너를 제공하고, 직접 운영하는 self-hosted 러너도 쓸 수 있다.

## body-senior

## 설계 의도
워크플로를 이벤트 → 잡 → 스텝으로 나눠, 병렬로 돌 수 있는 단위(잡)와 순서가 묶인 단위(스텝)를 구분했다. 잡은 기본으로 의존이 없어 병렬로 돌고, 스텝은 같은 러너에서 순서대로 돌며 데이터를 공유한다. 워크플로 실행마다 새로 준비된 가상 머신을 쓰므로 이전 실행이 남긴 상태에 영향을 받지 않는다. 대가는 잡 사이에 결과를 넘기거나 같은 준비 작업을 반복하는 비용이다.

## 다른 선택지
- 운영체제·언어 버전 조합마다 같은 잡을 돌릴 때는 잡을 복사하지 않고 matrix를 쓴다.
- 여러 저장소에서 같은 절차를 쓰면 액션으로 묶거나 다른 워크플로를 참조하는(재사용 워크플로) 방식으로 중복을 줄인다.
- 특정 운영체제나 하드웨어가 필요하면 self-hosted 러너를, 더 큰 사양이 필요하면 GitHub의 larger runners를 고른다.

## 위험
- 러너 하나는 한 번에 잡 하나만 실행하므로, 잡을 잘게 나눌수록 러너 대기와 반복 준비 시간이 늘 수 있다.
- 워크플로는 이슈 생성 같은 CI 밖 이벤트로도 실행될 수 있으니, `on`에 건 이벤트가 의도한 것인지 확인하는 편이 좋다.

## diagram
flowchart LR
  E[push 또는 PR] --> W[워크플로 파일 실행]
  W --> J[job: 가상 서버 준비]
  J --> S1[코드 가져오기]
  S1 --> S2[의존성 설치]
  S2 --> S3[테스트·빌드]
  S3 -->|실패| X[PR에 빨간 표시]
  S3 -->|통과| OK[PR에 초록 표시]

## practice
- 워크플로를 .github/workflows 폴더에 YAML로 두고 PR마다 테스트와 린트를 돌린다.
- 의존성 캐시를 켜서 매번 설치하는 시간을 줄인다.
- 비밀 값은 저장소 Secrets에 넣고 코드나 로그에 찍지 않는다.
- CI가 실패하면 로그의 첫 실패 단계부터 읽고 같은 명령을 로컬에서 재현한다.

## interview
- **Q. CI를 왜 쓰나요?**
  - 변경이 올라올 때마다 자동으로 빌드·테스트해서 문제를 병합 전에 빨리 찾기 위해서다.
- **Q. 워크플로, job, step은 어떻게 구분해요?**
  - 워크플로가 전체 자동화이고, 그 안에 job들이 있으며, job은 순서대로 실행되는 step으로 이뤄진다.
- **Q. CI에서 비밀 값은 어떻게 다루나요?**
  - Secrets로 등록해 환경 변수로만 주입하고 저장소에는 넣지 않는다.

## example

```yaml
# .github/workflows/ci.yml
name: CI

# 이벤트: develop으로 오는 PR과 develop·main push마다 실행
on:
  pull_request:
    branches: [develop]
  push:
    branches: [develop, main]

jobs:
  # 잡 1: 백엔드 빌드·테스트
  backend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4 # 액션: 저장소 코드 받기
      - uses: actions/setup-java@v4 # 액션: JDK 설치
        with:
          distribution: temurin
          java-version: "21"
      - name: Build and test # 셸 명령 스텝
        working-directory: backend
        run: ./gradlew build

  # 잡 2: 프론트엔드 (backend와 의존이 없어 병렬로 실행)
  frontend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: "24"
      - working-directory: frontend
        run: |
          npm ci
          npm run lint
          npm run build

  # 잡 3: 두 잡이 모두 성공한 뒤에만 실행
  report:
    needs: [backend, frontend]
    runs-on: ubuntu-latest
    steps:
      - run: echo "backend와 frontend 검사 통과"
```
