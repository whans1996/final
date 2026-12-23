# 왜이코드 (WayCode)

> **AI가 만든 내 프로젝트, 면접에서 설명할 수 있게** — AI로 개인·팀 프로젝트를 만드는 개발자 지망생과 주니어가, AI가 쓴 코드를 **내 수준에 맞는 설명·개념 카드·퀴즈**로 진짜 내 지식으로 만들고, **(팀이라면 팀원과 함께) 내 프로젝트를 근거를 들어 설명할 수 있게** 되는 코드 이해 학습 플랫폼

| | |
|---|---|
| 팀 | **WayCode** · SSAFY 서울 15반 · 김동환(팀장), 김준섭(팀원) |
| 과정 | SSAFY Final Project (Java Track, 자율 주제) · 2026-11-17 ~ 2026-12-24 |
| 서비스 주소 | https://waycode-app.duckdns.org (가입 없이 [체험하기](https://waycode-app.duckdns.org/try)) |

[서비스 소개](#서비스-소개) · [아키텍처](#아키텍처) · [실행 방법](#실행-방법) · [산출물](#산출물) · [팀원별 느낀점](#팀원별-느낀점)

![왜이코드 첫 화면](docs/산출물/screens/ux-18/UX-18-landing-desktop.png)

## 서비스 소개

| 문제 | 왜이코드의 해결 |
|---|---|
| AI가 만든 코드가 동작해도 구조·흐름·설계 의도를 모른다 | 저장소 URL이나 ZIP을 올리면 **수준(입문·주니어·숙련)에 맞춘** 개요, 파일별 설명, API 실행 흐름을 보여 준다 |
| 설명을 들어도 일회성으로 끝난다 | 코드에서 추출한 **개념 카드**가 쌓이고, 내 코드로 만든 **퀴즈·복습 계획·맞춤 추천·학습 챌린지**로 이어진다 |
| 혼자 이해하기 어렵다 | **커뮤니티**(Q&A·학습 후기·자유)에 분석·카드를 첨부해 질문하고, **팔로우·피드**로 함께 공부한다 |

프로젝트 하나를 분석하면 네 개의 방을 차례로 지나며 "모르는 코드"를 "설명할 수 있는 코드"로 바꾼다.

| 1. 한눈에: 무엇을 만든 프로젝트인가 | 2. 지도: 파일이 어떻게 이어지는가 |
|---|---|
| ![한눈에 화면](docs/산출물/screens/ux-18/UX-18-glance-desktop.png) | ![지도 화면](docs/산출물/screens/ux-18/UX-18-map-desktop.png) |
| **3. 배우기: 요청 하나를 화면부터 DB까지 따라 읽기** | **4. 말하기: 내 답을 내 코드와 대조하기** |
| ![배우기 화면](docs/산출물/screens/ux-18/UX-18-learn-desktop.png) | ![말하기 화면](docs/산출물/screens/final-SC-31-project-interview-desktop.png) |

전체 화면은 [화면 설계서](docs/산출물/06-화면설계서.md)에 있다. 그림은 개발 PC에서 가짜 AI 응답으로 찍어 이름에 "(mock)"이 보인다.

## 아키텍처

```mermaid
flowchart LR
  User([사용자]) -->|HTTPS| Caddy

  subgraph VM["GCP VM · Docker Compose"]
    Caddy["Caddy<br/>HTTPS · 화면 파일 제공"]
    subgraph BE["Spring Boot 4"]
      API["REST API<br/>Spring Security + JWT"] --> Service[Service]
      Service --> Mapper["MyBatis Mapper"]
      Service --> Pipe["분석 파이프라인<br/>비동기 작업"]
      Pipe --> LLM[LlmClient]
      Service --> LLM
      Pipe --> Mapper
    end
    DB[("MySQL 8")]
    Caddy -->|/api| API
    Mapper --> DB
  end

  Pipe -->|저장소 ZIP 받기| Git["GitHub · GitLab"]
  LLM -->|기본| OpenAI[OpenAI API]
  LLM -. 실패하면 .-> GMS[SSAFY GMS]
  Service -->|코드 질문 임베딩| Gemini[Gemini API]
```

| 부분 | 하는 일 |
|---|---|
| 화면 (Vue 3) | 빌드한 파일을 Caddy가 제공한다. 서버와는 REST API로만 주고받고, 오래 걸리는 분석은 진행 상태를 주기적으로 조회한다 |
| 서버 (Spring Boot 4) | 기능별 패키지(`analysis`·`quiz`·`reviewplan`·`interview`·`concept`·`team` 등) 안에 Controller → Service → Mapper로 나눴다 |
| 분석 파이프라인 | 코드 받기 → 거르기(비밀값·빌드 결과 제거) → 주요 파일 고르기 → 수준별 설명 → 개념 뽑기 → 퀴즈 순서로 돌고, 단계마다 상태를 DB에 남긴다 |
| AI 호출 (`LlmClient`) | 공급자를 바꿔 끼울 수 있게 한 곳으로 모았다. 답은 JSON 스키마로 받고, AI가 댄 `파일:줄` 근거는 서버가 코드와 다시 맞춰 본다 |
| 데이터 (MySQL 8) | 구조 변경은 Flyway 파일로만 한다. 전체 구조는 [ERD](docs/산출물/03-ERD.md) |

```
backend/    Spring Boot 서버 (com.vibenote, 처음 이름 VibeNote가 패키지 이름에 남아 있다)
frontend/   Vue 3 화면
data/       개념 카드 원고, 시연 데이터, 데이터셋 목록
deploy/     배포용 Docker Compose · Caddy · 백업/복구 스크립트
docs/       산출물, 기획서, 기능별 명세(specs), 결정 기록
scripts/    검증 · 시연 자동 실행 · 문서 생성 도구
```

## 기술 스택

| 구분 | 기술 |
|---|---|
| Back-End | Java 21, Spring Boot 4, Spring Security + JWT, MyBatis, MySQL 8, Flyway, Swagger(springdoc-openapi), JavaParser(구조 분석) |
| Front-End | Vue 3, Vite, Pinia, Vue Router, Axios, Tailwind CSS v4, Reka UI, Lucide, Vue Flow(구조 그래프) |
| AI | Spring AI 2.0.3(코드 챗봇 `ChatClient`·RAG), OpenAI API (기본 `gpt-4.1-mini`, 여러 파일을 엮는 단계와 면접 피드백은 `gpt-4.1`) → SSAFY GMS (폴백, 키 있을 때) → Ollama (간이 모드 폴백), Gemini (코드 Q&A 임베딩·평가 비교용), Mock (개발·테스트) |
| 테스트·품질 | JUnit 5, MockMvc, Testcontainers(MySQL), Vitest, Playwright, GitHub Actions |
| 협업·개발 도구 | GitHub(개발), lab.ssafy.com GitLab(제출), Claude Code 하네스 |

## 산출물

| 구분 | 산출물 | 위치 |
|---|---|---|
| 설계 문서 | 요구사항 정의서 | [docs/산출물/01-요구사항정의서.md](docs/산출물/01-요구사항정의서.md) |
| | Use-Case Diagram | [docs/산출물/02-유스케이스.md](docs/산출물/02-유스케이스.md) |
| | ER Diagram | [docs/산출물/03-ERD.md](docs/산출물/03-ERD.md) |
| | WBS | [docs/산출물/04-WBS.md](docs/산출물/04-WBS.md) |
| | Gantt Chart | [docs/산출물/05-간트차트.md](docs/산출물/05-간트차트.md) |
| | 화면 설계서 | [docs/산출물/06-화면설계서.md](docs/산출물/06-화면설계서.md) |
| 구현 결과물 | Back-End (Spring Boot) 소스 | [backend/](backend/) |
| | Front-End (Vue.js) 소스 | [frontend/](frontend/) |
| | DB Schema.sql | [docs/산출물/Schema.sql](docs/산출물/Schema.sql) (Flyway V 파일에서 생성, `node scripts/export-schema.mjs`) |
| | 활용 데이터 셋 | [docs/산출물/09-데이터셋.md](docs/산출물/09-데이터셋.md) |
| | REST API 명세 (Swagger) | [docs/산출물/07-REST-API-명세.md](docs/산출물/07-REST-API-명세.md) (openapi.json에서 생성, `node scripts/export-api-doc.mjs`) |
| 결과 정리 자료 | 최종 보고서 | [docs/산출물/10-최종보고서.md](docs/산출물/10-최종보고서.md) |
| | 발표 자료 (PPT/PDF/HTML) | [발표 화면 (HTML)](docs/산출물/발표/왜이코드-발표.html) · [PPT](docs/산출물/발표/왜이코드-발표.pptx) · [PDF](docs/산출물/발표/왜이코드-발표.pdf) · [대본](docs/산출물/발표/왜이코드-발표-대본.md) · [이어 읽는 대본](docs/산출물/발표/왜이코드-발표-대본-연결판.md) · [시연 대본](docs/산출물/발표/시연-대본.md) (HTML은 내려받아 브라우저로 연다: →·클릭·화면 단추로 넘기고 F 전체 화면, Q 질의응답, 1~4 예비, H 조작 안내. PPT는 장마다 발표자 메모가 있고 글을 고칠 수 있으며, 예비 4장과 가운데 Q&A는 숨김. 글 원본은 [`발표/src/slides.mjs`](docs/산출물/발표/src/slides.mjs)) |
| | 외부 API 및 생성형 AI 활용 | [docs/산출물/08-외부API-생성형AI-활용.md](docs/산출물/08-외부API-생성형AI-활용.md) |

기획 전체(기능 명세, 아키텍처, 일정, 역할 분담)는 [docs/기획서.md](docs/기획서.md)에, 결정 기록은 [docs/결정로그.md](docs/결정로그.md)에 있다.

## 실행 방법

### 소스 받기
최종 소스는 `main`에 있다. 개발하는 동안에는 `develop`에 모았다가 제출할 때 `main`에 합쳤다.

```bash
git clone https://github.com/whans1996/final.git
cd final
```

### 사전 준비
- JDK 17+(`JAVA_HOME`, 컴파일용 JDK 21은 첫 빌드 때 Gradle이 자동으로 받음), Node 24.15 이상, MySQL 8. BE 테스트까지 돌리려면 Docker Desktop(WSL2, Testcontainers). 설치 절차: [docs/환경설정.md](docs/환경설정.md) 1~3절
- 로컬 DB `vibenote`와 `vibenote` 계정 만들기: [docs/환경설정.md](docs/환경설정.md) 3절의 SQL
- 환경 파일은 저장소 밖에 둔다 (Git Bash·macOS 터미널, 이미 있으면 덮어쓰지 않는다): `mkdir -p ~/.vibenote && cp -n .env.example ~/.vibenote/.env` 뒤 `DB_PASSWORD`에 위 계정의 비밀번호를 넣는다
- **팀원만**: PC마다 한 번 `node scripts/setup.mjs --pc <PC id>` (PC 등록, git hook 연결, 환경 점검. PC id는 [docs/환경설정.md](docs/환경설정.md) 0절). 실행만 해 볼 때는 건너뛴다

### Back-End
```bash
cd backend
./gradlew bootRun --args='--spring.profiles.active=local'   # LLM은 mock 모드
```
- Spring Boot 4.1 · Java 21 · Gradle 9.9 (wrapper). 시작할 때 Flyway가 스키마를 자동 적용한다.
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- 테스트: `./gradlew test` (Docker Desktop 실행 필요, Testcontainers MySQL 8.4)

### Front-End
```bash
cd frontend
npm install
npm run dev   # http://localhost:5173 (/api는 8080으로 프록시)
```
- 테스트·린트: `npm run test:unit -- --run`, `npm run lint:check`

## 개발 방식: Claude Code 하네스

2인이 PC 4대에서 AI 코딩 도구로 **영역별 병렬 개발**(같은 사람의 PC 사이에서는 교대)을 하기 위해, AI가 같은 규칙으로 일하고 스스로 검증하며 실수가 기계적으로 차단되도록 개발 환경을 설계했다.

| 층 | 구성 |
|---|---|
| 컨텍스트 | [CLAUDE.md](CLAUDE.md), [docs/conventions.md](docs/conventions.md), 기능별 spec, 사람별 현재 상태 `docs/handoff/NOW-dh.md`·`NOW-js.md`, 결정 기록 `docs/결정로그.md` |
| 워크플로 | `/pickup` → `/spec` → `/implement`(TDD) → `/pr-review` → `/handoff` |
| 가드레일 | Claude Code hooks(셸 토큰 파서 가드) + git hook (보호 브랜치, 비밀 정보, 마이그레이션, 커밋 규칙, 커밋 빠른 검사·pre-push 전체 검증) |
| 피드백 | 검증 스크립트, 화면 점검, Testcontainers, GitHub Actions CI, Swagger 계약 검사 |
| 서브에이전트 | verifier, reviewer, contract-checker, ui-verifier, prompt-evaluator |

자세한 내용과 사례: [외부 API 및 생성형 AI 활용 3절](docs/산출물/08-외부API-생성형AI-활용.md)

## 팀원별 느낀점

### 김동환 (팀장) · AI 분석, 학습 흐름, 팀 기능, 개발 환경

**어려웠던 것: AI를 제대로 활용하는 일**

> 가장 어려웠던 것은 AI 활용이었습니다. AI에게 코드를 맡기면 결과는 금방 나왔지만, 그 결과가 맞는지 판단하고 우리가 원하는 방향으로 이끄는 일은 전혀 다른 문제였습니다. 무엇을 만들지 분명하게 정해 주지 않으면 AI도 분명한 답을 주지 못했습니다. 그래서 기능마다 "무엇이 되면 완성인가"를 먼저 글로 적고, 그 기준으로 결과를 확인하며 만들었습니다. 서비스 안의 AI도 마찬가지였습니다. 한 지표를 좋게 고치면 다른 지표가 나빠지기도 해서, 느낌이 아니라 수치로 비교하며 고쳐야 했습니다.

**배운 것: 아이디어가 서비스가 되기까지의 전체 흐름**

> 그 과정을 지나며 관심이 "어떻게 구현할까"에서 "무엇을, 왜 만들까"로 옮겨 갔습니다. 코드를 쓰는 일의 많은 부분을 AI가 도와주는 지금, 결과를 가르는 것은 아이디어를 얼마나 깊이 떠올리고 그것을 어떻게 서비스로 이어 가느냐라고 생각하게 되었습니다. 문제를 정하고, 기획으로 다듬고, 구현하고, 실제로 써 볼 수 있게 배포하기까지의 흐름을 처음부터 끝까지 겪으며 하나의 서비스를 전체로 이해하는 눈을 얻었습니다. 이번 프로젝트에서 얻은 가장 큰 배움입니다.

**아쉬운 것: 기획을 먼저 공부하고 시작했다면**

> 그래서 아쉬움도 기획에 남습니다. 우리는 만드는 도중에 기획을 세 번 고쳤습니다. 고칠 때마다 서비스는 나아졌지만, 기획을 전반적으로 공부하고 시작했다면 누구의 어떤 문제를 풀지 처음부터 더 단단하게 세울 수 있었을 것입니다. 다음 프로젝트는 코드보다 기획을 먼저 공부하고, 충분히 고민한 뒤에 출발하고 싶습니다.
>
> "왜 이 코드인가"를 묻는 서비스를 만들면서, 저 역시 "왜 이 서비스인가"를 묻는 사람이 되었습니다.

### 김준섭 (팀원) · 개념 카드, 커뮤니티, 디자인 공통, AI 평가

> AI로 만든 코드를 내 지식으로 만들자는 서비스를 만들었는데, 정작 우리도 개발 내내 AI를 많이 썼습니다. 그래서 이 문제를 직접 겪으면서 만든 셈이었습니다. 코드는 빠르게 나왔지만, 그게 맞는지 확인하고 왜 그렇게 동작하는지 설명하는 일은 결국 제 몫이었습니다.
>
> 가장 크게 배운 것은 테스트가 통과한다고 맞는 코드는 아니라는 점입니다. 막으려던 코드를 빼도 통과하는 테스트가 있었고, 늦게 도착한 응답이 읽음 처리를 되돌리는 문제처럼 리뷰에서야 드러난 버그도 있었습니다. 그 뒤로는 테스트가 정말 실패할 수 있는지 먼저 확인하게 됐습니다.
>
> 개념 카드와 평가를 맡으면서는 AI의 답을 원문과 대조하는 일이 꼭 필요하다고 느꼈습니다. AI가 쓴 설명은 자연스러워 보여도 사실과 다른 부분이 있었고, 반대로 AI 판정기가 틀렸다고 한 문장이 원문을 확인하니 맞는 경우도 있었습니다. AI에게 검사를 맡겨도 그 검사를 다시 확인해야 했습니다.
>
> 둘이서 영역을 나눠 동시에 개발한 것도 좋은 경험이었습니다. 지금 하던 일, 넘겨줄 일, 결정한 이유를 파일로 남겨 두니 PC를 옮기거나 작업이 끊겨도 이어갈 수 있었습니다. 기록은 코드만큼 중요했습니다.
>
> 아쉬운 점은 외부 사용자에게 학습 효과를 검증받지 못한 것입니다. 기회가 있다면 실제 주니어 개발자들이 써 보고 자기 프로젝트를 더 잘 설명하게 되는지 확인해 보고 싶습니다.

## 라이선스

학습 프로젝트이며 이 저장소의 코드에는 라이선스를 부여하지 않았습니다 (모든 권리 보유). 사용한 오픈소스와 글꼴은 앱의 `/licenses` 화면과 [NOTICE](NOTICE)에 있습니다.
