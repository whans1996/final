# AS-1 분석 깊이 표시와 범위 넓히기

| 항목 | 값 |
|---|---|
| 상태 | APPROVED |
| 기능 ID | AS-1 |
| 우선순위 | P1 |
| 영역 오너 | A 김동환 |
| 관련 필수 요구사항 | ⑬ |
| 의존 spec | F-26b, UX-8, AX-1 |
| 관련 이슈 | #618 (B 새 UI 구현과 조율: 새 요소 data-testid) |
| 승인 | 2026-12-22 사용자 (실행 계획 2절 일괄 승인: spec·출처 등록·구현·push·PR, 실제 AI 최대 6번·5달러) |

## 1. 목적

어떤 스택을 어디까지 읽는지 사용자에게 밝히고, 학습자의 웹 프로젝트에 이미 있는 것(JPA, Docker, 자주 하는 실수)을 끝까지 읽는다. 풀지 못한 연결은 추측해서 잇지 않는다.

## 2. 수용 기준 (Acceptance Criteria)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 분석이 끝나고 | 개요를 보면 | 스택마다 "흐름까지 / 라우트까지 / 구조만 / 읽지 않음" 중 어디까지 읽었는지 보인다 |
| AC2 | 흐름이 하나도 없는 저장소에서 | 개요를 보면 | "흐름 만들기"만 권하지 않고, 이유와 함께 지도 방 파일 탭의 "직접 고르기"로 안내한다 |
| AC3 | 점검 규칙에 | 세 가지를 더하면 | MyBatis `${}` 사용, 같은 클래스 안에서 `@Transactional` 메서드 자기 호출, 검증(assert·verify·expect)이 없는 테스트를 줄 번호와 함께 찾는다. 규칙마다 걸려야 하는 예와 걸리면 안 되는 예를 시험한다 |
| AC4 (추가) | Service가 `JpaRepository` 상속 메서드(`save`, `findById` 등)를 부르면 | 흐름을 만들면 | Repository를 지나 엔티티·테이블까지 이어진다. 테이블 이름을 정할 수 없으면 "코드에서 확인하지 못함"으로 둔다 |
| AC5 (추가) | `Dockerfile`, `compose*.yml`, `.github/workflows/*.yml`이 있으면 | 분석하면 | 읽는 파일에 들어가고 개요에 실행·배포 구성이 보인다. 이 파일들이 상위 30개 코드 파일을 밀어내지 않는다 |
| AC6 (추가) | Next.js App Router의 `route.ts`가 다른 파일의 함수를 부르면 | 흐름을 만들면 | 라우트 파일에서 멈추지 않고 확인된 함수까지 이어진다 |

AC1~AC3은 PR 2, AC4~AC6은 PR 3에 넣는다.

## 3. 고칠 곳

- AC1: `backend/.../analysis/stack/StackDetector.java`, `frontend/src/components/analysis/AnalysisOverviewTab.vue`
- AC2: `frontend/src/views/analysis/rooms/OverviewRoom.vue:134`(`flowNone`), `backend/.../analysis/flow/unit/FlowUnitPicker.java:57`
- AC3: `backend/.../analysis/practice/PracticeRules.java`(지금 6종), `PracticeRulesTest.java`
- AC4~AC6: 정적 경로는 `backend/.../analysis/full`, 라우트 찾기는 `analysis/explain/ApiDetector.java`·`JsApiRoutes.java`, 파일 고르기는 `analysis/pipeline/FileSelector.java`·`ZipArchiveReader.java`·`ImportanceRanker.java`

## 4. 하지 않는 것

Python·FastAPI, NestJS, Kotlin, LLM 호출 코드 분석, 권한 확인 누락 규칙(잘못 짚을 위험이 큼), 읽지 못하는 언어를 AI에 그대로 넘기기, 올라온 프로젝트를 서버에서 빌드하기.

## 5. 테스트

- 기존 MyBatis 표본의 흐름 결과가 바뀌지 않는 회귀 테스트를 먼저 둔다.
- JPA·Next.js는 직접 만든 작은 예제를 쓴다. 평가용(eval) 저장소는 쓰지 않는다.

## 6. 구현하며 정한 것 (12-22, AC1~AC3)

- AC1: 깊이는 스택 이름이 아니라 이 분석의 결과로 정한다. 요청 흐름이 파일 두 개 이상을 지났으면 그 파일들은 "흐름까지", API를 찾았으면 "라우트까지". 줄마다 그 깊이까지 닿은 파일 수를 함께 보인다. 읽지 않은 언어는 파일이 적어 많은 순 5개에 들지 못해도 저장하고 보인다 (읽지 않은 파일 안내는 그대로 5개, WP-4 AC19. 이 변경 전 분석은 저장된 5개까지만 안다).
- AC3: 헷갈리면 잡지 않는다 (가져온 도우미, 트랜잭션 템플릿에 넘긴 람다 안(일반 실행기에 넘긴 람다는 잡는다), 매퍼가 아닌 XML, 이 파일에서 아무도 부르지 않는 SQL 조각). JS는 다른 파일에서 가져온 것을 하나만 쓰면 시험 대상으로 보고 잡고, 둘 이상 쓰거나 테스트 도우미 파일에서 가져왔으면 확인하는 도우미일 수 있어 잡지 않는다. 끝난 뒤 도는 훅(`afterEach`·`@AfterEach` 등)이 확인하면 그 범위의 테스트는 잡지 않는다. 올린 코드로 계산을 붙잡지 못하게 파일 20만 자·요청 500만 자·3초를 넘으면 그 규칙만 건너뛴다.

### AC4~AC6 (12-23)

- AC4: Repository는 인터페이스이고 `org.springframework.data` 상속이 코드에서 확인될 때만 인정하고, 엔티티는 `@Entity`가 있어야 한다. 테이블 이름은 `@Table(name = "…")`에 적힌 것만 보이고, 없으면 이름 규칙으로 짐작하지 않고 "코드에서 확인하지 못했어요"라고 쓴다. 직접 만든 쿼리(`@Query` 등)와 default 메서드는 상속 메서드로 보지 않는다. 엔티티 단계는 순서도와 작은 지도에서 데이터 줄에 둔다.
- AC5: 새 파일 층 `deploy`(실행·배포)는 색인에만 담고 설명할 30개를 고를 때 뺀다. 숨은 폴더 가운데 `.github/workflows`만 읽는다. 개요의 "실행·배포 구성"은 AI 없이 파일에 적힌 사실(이미지, 여는 포트, 시작 명령, 서비스, 시작 조건, 작업)과 줄 번호다. 선별 밖 파일의 내용이라 주인에게만 보인다. 저장하기 전에 따옴표 없는 `ENV`·`ARG`, 명령 옵션(`--token x`, `mysql -px`)의 비밀 값을 가린다(`ShellSecretRedactor`). 이 변경 전 분석에는 이 절이 없다.
- AC6: 라우트 파일이 가져온 함수가 저장소 안에서 하나로 확인될 때만 잇고, 최대 4단계까지 따라간다. 층 이름은 `server`(서버 함수)다.
- 독립 리뷰(12-23) 뒤 정한 것
  - 비밀값: 이미지·서비스 이름과 같은 비밀번호(`POSTGRES_PASSWORD: postgres`)는 그 값의 자리만 가린다. 본문 전체를 가리면 구성을 읽을 수 없다.
  - 구성 파일은 AI에 보내지 않는다: 전체 파일 요약·지도에서 `deploy` 층을 빼고, 질문에 쓰일 때는 Dockerfile도 설정 파일처럼 값을 지운다(이미지·포트·명령 이름만 남는다).
  - 쓰는 요청(POST 등)은 먼저 조회한 리포지토리보다 저장·삭제하는 리포지토리로 잇는다. Next.js는 연결·로그인 확인 같은 준비 함수 뒤에 다른 함수가 있으면 그쪽으로 잇는다.
  - 공개 분석을 남이 볼 때 끝의 엔티티·서버 함수가 선별 밖이면 그 단계만 뺀다. 앞 단계까지 숨기지 않는다.
  - `<<`·`extends`를 쓰는 Compose 서비스는 내용을 합치지 않고 "다른 설정을 이어받음"이라고 쓴다.
- #622: 값을 정하기만 한 이름(`const expected = 3`, `{ expected: 3 }`)은 확인으로 세지 않는다. 그 값을 쓰는 자리는 비교일 수 있어 잡지 않는다.
- #623: `NOT_SUPPORTED`·`NEVER` 메서드는 트랜잭션 밖으로 본다. 메서드 설정이 클래스 설정을 덮는다. 트랜잭션 없이 돌기를 바란 메서드를 트랜잭션 밖에서 부른 것은 잡지 않는다.

## 7. 결정 필요

없음. PR 3은 발표 배포에 넣는다 (12-23 사용자 결정, `docs/결정로그.md`).
