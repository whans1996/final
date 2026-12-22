# K-4 개념 카드 확장

| 항목 | 값 |
|---|---|
| 상태 | APPROVED |
| 기능 ID | K-4 |
| 우선순위 | P1 |
| 영역 오너 | A 김동환 (시드 카드) |
| 관련 필수 요구사항 | ⑬, 콘텐츠 데이터 |
| 의존 spec | K-3d, SF-1(부록 C 작성 지침), UX-7 |
| 관련 이슈 | 없음 |
| 승인 | 2026-12-22 사용자 (실행 계획 2절 일괄 승인: spec·출처 등록·구현·push·PR, 실제 AI 최대 6번·5달러) |

## 1. 목적

AI로 프로젝트를 만든 지망생·주니어가 자기 코드를 근거를 들어 설명하려면, 코드에 나오는 개념과 그 바탕(CS·DB·보안·배포·AI)을 카드로 이어 배울 수 있어야 한다. 지금 280장 중 210장에는 그림·실무·면접 칸이 없고, 주력인 MyBatis 15장과 JPA 5장은 모두 비어 있다.

## 2. 범위

| 묶음 | 장수 | 조건 |
|---|---|---|
| 보강: `data/seed/concepts/mybatis/` 15장, `jpa/` 5장 | 20 | 가장 먼저 |
| 1차 새 카드 ([목록](K-4-cards.md)) | 최대 77 | 등록된 출처 29장 → 신규 출처 48장 순서 |
| 추가 보강: spring(`component-scan`·`configuration-bean`·`bean-lifecycle`·`transaction-propagation`·`cacheable`), web(`rest-controller`·`rest-controller-advice`·`bean-validation`·`request-binding`), security(`csrf`·`password-encoder`·`xss`), vue(`computed-watch`·`composables`·`navigation-guards`) | 15 | 1차 뒤 시간이 남으면 |
| 2차 새 카드 | 91 | PR 세 개가 끝난 뒤 |
| 3차 163장, 4차 83장 | 246 | **일찍 끝날 때만** (사용자 12-22) |

## 3. 수용 기준 (Acceptance Criteria)

| ID | 내용 |
|---|---|
| AC1 | 보강 20장에 `## diagram`·`## practice`·`## interview`가 있다. 형식은 `data/seed/concepts/spring/aop.md`를 따른다. 기존 요약·본문·예제는 고치지 않는다 |
| AC2 | 새 카드마다 공통 요약·본문, 수준별 요약 3·본문 3, 예제, 그림, 실무, 면접이 모두 있다. 기존 카드와 가까운 주제는 범위를 나누고 `prereq`로 잇는다 |
| AC3 | 쓴 에이전트와 다른 에이전트가 문장별로 공식 문서와 대조한다. 근거를 못 찾은 문장은 지우고, 핵심이 확인되지 않은 카드는 넣지 않는다 |
| AC4 | **새 분류를 열지 않는다.** 분류를 열면 프롬프트 3종·concept 스키마·NCS 연결·FE까지 함께 바뀌어 하룻밤에 품질을 확인할 수 없다. `ai` → `tooling`(단 프롬프트 인젝션은 `security`), `design`·`testing` → `cs`, `devops` → `tooling`, `data` → `database`, `mobile`은 4차까지 가면 그때 정한다. 표에 없는 분류는 가장 가까운 기존 분류에 넣고 기록한다 |
| AC5 | (PR 1로 당김, 12-22) 카드 목록 고르기: 공개 카드 중 탐지한 스택 분류를 먼저 넣고 남은 자리를 공통 분류로 채운다. 상한은 필요한 만큼 올리고 파일 본문 예산은 줄이지 않는다. 고치기 전에 목록에 들어가던 카드가 빠지지 않는 회귀 테스트를 둔다. AI 호출 수는 늘지 않는다 |
| AC6 | 근거가 면접 자료·표준 문서뿐인 주제에 "공고에서 요구한다", "자주 나온다"고 쓰지 않는다 (SF-1 부록 C). 모델명·요금·제품 버전은 본문에 넣지 않는다 |
| AC7 | 평가(eval) 데이터를 쓰지 않는다 (절대 규칙 11). 면접 자료의 질문 문장을 옮기지 않는다 |
| AC8 | `R__seed_concepts.sql`은 마지막에 한 번 만들고, 카드가 늘기 전과 후의 서버 시작 시간을 적는다 |

## 4. 출처 등록 기준

- 새 출처는 카드를 쓰기 전에 `data/datasets.json` DS-01과 `docs/산출물/09-데이터셋.md`에 라이선스·사용 범위를 등록한다. 조사 결과는 [K-4-sources.md](K-4-sources.md)에 있다.
- 이용 조건이 확인된 곳만 등록한다. 링크만 되는 곳은 직접 쓴 설명과 링크만 넣는다. 조건이 불분명하면 허용되는 공식 문서로 바꾸고, 바꿀 곳이 없으면 그 카드를 뺀다.
- **자동 접속을 금지한 곳(AWS·Redis·MongoDB·Elastic·Apple·Grafana)은 자동으로 열지 않는다.** 우회하지 않는다. 대체 문서가 없으면 카드를 뺀다. 1차에서는 BE15·BE28·DB30·DB36이 해당한다.
- `dev.mysql.com`은 자동 요청을 막는다. 1차의 DB1·DB2·DB4·DB7·DB8은 사람이 저장한 사본이 있을 때만 쓴다.
- OpenStax 컴퓨터과학 책은 생성형 AI 입력을 금지하므로 쓰지 않는다.

## 5. 왜 상한을 고쳐야 하나 (AC5)

`ConceptPrompts.java:80-111`은 공개 카드를 번호 순으로 넣고 9,000자(`application.yml:248`)에서 자른다. 12-22에 카드 번호를 세 자리로 놓고 재 보니 Spring·JPA·MyBatis·Vue를 모두 쓰는 프로젝트의 목록은 약 9,260자로 이미 넘는다. 새 카드는 번호가 뒤라 가장 먼저 빠진다. `ConceptCatalogFilter.ALWAYS`(web·security·tooling·cs·database)는 늘 들어가므로 이 분류가 늘수록 무관한 카드가 섞인다.

## 6. DB·API·화면

Flyway 새 버전과 API 변경은 없다. 카드 목록·상세 화면을 1440·375에서 확인한다.

## 7. 결정 필요

없음. 승인 범위와 시작 확인은 [실행 계획](K-4-overnight-plan.md) 2절.

## 부록 A. 1차 결과와 교차 대조 (12-22, AC1~AC4)

작성 에이전트 10개가 쓰고(공통 지침 `.harness/k4/BRIEF.md`), **작성하지 않은 다른 에이전트**가 카드 문장마다 reference·등록 출처를 열어 근거 있음·어긋남·근거 없음을 판정했다(`.harness/k4/VERIFY-BRIEF.md`). 어긋남은 문서에 맞게 고치고 근거 없음은 지웠다. 그룹별 기록은 `.harness/k4/verify-<그룹>.md`(git 밖).

| 그룹 | 대상 | 통과 | 뺌 | 고친 문장 | 지운 문장 |
|---|---|---|---|---|---|
| mybatis-boost | 보강 15 | 15 | 0 | 7 | 6 |
| jpa-db | 보강 5 + 새 6 | 11 | 0 (작성 때 DB36 뺌) | 11 | 11 |
| net-web | 새 10 | 10 | 0 | 1 | 2 |
| os | 새 8 | 8 | 0 (작성 때 CS11 뺌) | 10 | 약 45 |
| design | 새 7 | 7 | 0 | 0 | 약 12 |
| java-spring | 새 6 | 6 | 0 | 7 | 6 |
| frontend | 새 10 | 10 | 0 | 2 | 0 |
| ai-basics | 새 8 | 8 | 0 | 약 14 | 약 28 |
| ai-tools | 새 10 | 10 | 0 | 8 | 5 |
| security | 새 5 | 5 | 0 | 10 | 5 |
| **합계** | **보강 20 + 새 70** | **90** | **0** | **약 70** | **약 120** |

- 계획에서 뺀 카드: DB2·DB7(MySQL 고유, 사본 없음), BE15·DB30·BE28(AWS 수동 출처), CS11(Dive into Systems에 교체 알고리즘·스레싱 없음), DB36(Spring Data Redis 문서에 자료구조 의미 없음)
- 이름을 바꾼 카드: "React 렌더와 커밋 단계"(문서에 가상 DOM 없음), "가상 메모리와 페이지 폴트"(요구 페이징 용어 없음), "B-tree 인덱스", "캐시 무효화와 정합성"(전략 이름 없음), 렌더링 패턴에서 ISR 뺌
- 자주 나온 오류: 문서 밖 성능·운영 조언(TLB 비용, OFFSET·커서, size 상한), 오류 메시지 문구, 문서에 없는 비교·장단점, 버전마다 바뀐 동작(MCP 알림 구독, G1 evacuation failure ≠ Full GC, 자기 주입 vs `AopContext`)
- AC5 (PR 1로 당김): 카드 70장이 늘자 Java 프로젝트 목록이 9,787자, 모든 스택이면 13,278자가 되어 9,000자 상한에서 뒤 번호(새) 카드가 빠졌다(`MainFixturesTest`가 잡음). 탐지한 스택 분류를 먼저, 공통 분류를 뒤에 넣고 상한 15,000자·합계 33,000자로 올렸다(파일 본문 예산 18,000자 그대로). AI 호출 수는 같다. 테스트 `ConceptPromptsTest` K4_AC5 2개. 공고의 Kafka는 카드가 생겨 "아직 다루지 않는 기술"에서 카드 연결로 옮겼다
- 형식 검사: 350장 오류 0 (`seed-check`). 예제 실행 검사는 `verify.mjs seed` 결과를 PR 본문에 적는다
- 예제 실행 검사 `verify.mjs seed`(SeedExampleTest, Spring AI·kafka-clients 예제 포함) 통과 205.7초
- 기동 시간(`DbSessionTimeZoneTest`, 빈 MySQL에서 마이그레이션 85개): 시드 4개(카드·NCS·선수·트랙) 적용 0.40초 → **0.44초**, 전체 마이그레이션 4.60초 → **4.67초**, 컨텍스트 17.6초 → **17.35초**(오차 범위). 288장 → 350장(+70)에 기동 영향 없음
