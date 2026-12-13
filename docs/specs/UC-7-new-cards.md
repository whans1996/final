# UC-7 새 시드 카드: 설계·테스트·DB·협업 개념 20장

| 항목 | 값 |
|---|---|
| 상태 | APPROVED <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | UC-7 (로드맵 트랙 6 사용자점검, 12/18~12/19) |
| 우선순위 | 동결 예외 (12-13 사용자 점검, 기획서 7.9절) |
| 영역 오너 | A 김동환 (시드 카드 원본. 생성본 `R__seed_*.sql`은 공통 → PR에서 김준섭 @멘션) |
| 관련 필수 요구사항 | 개념 카드(K-3 시드), NCS 연결(K-2a) |
| 의존 spec | K-3a 시드 카드 원본, K-3d 작성 지침, UC-6 카드 데이터(같은 생성본을 고치므로 UC-6 브랜치 위에서 작업) |
| 관련 이슈 | #490 (구현 PR `Closes #490`) |
| 승인 | 김동환 2026-12-13 ("가능한 이슈를 전부 처리해 머지 전까지 진행해" — 점검 문서 4절 UC-7 C2를 범위로 하고, 결정이 필요한 곳은 1.1절 기본값으로 진행) |

## 1. 목적

12-13 사용자 점검(`docs/점검/2026-12-13-사용자점검.md` 3절 카드)에서 AI로 만든 프로젝트를 설명할 때 자주 나오는 설계·테스트·DB·협업 개념의 카드가 없다는 것을 찾았다.
- 정규화·ERD·시퀀스 다이어그램·테스트 피라미드·경계값 같은 개념은 산출물(요구사항·설계서)과 면접에서 자주 묻는다.
- 이 개념들이 연결된 NCS 능력단위(요구사항 확인·화면 설계·테스트·DB 구현 등)는 카드가 0장이다.

### 1.1 정한 것 (12-13 기본값)
1. 카드 20장을 더한다. 각 카드는 9개 절(요약·본문·수준별 요약·수준별 본문·예제)을 모두 채운다.
2. `reference`는 DS-01에 등록된 공식 문서 도메인만 쓴다. 각 카드는 reference 페이지를 직접 읽고 그 내용에 근거해 쓴다.
3. 이슈 후보 중 CQRS·헥사고날(포트·어댑터)·ADR·품질 속성·디자인 토큰은 이번에 넣지 않는다. DS-01에 근거로 쓸 공식 문서가 없고, 이 때문에 새 출처를 등록하는 일은 동결 뒤라 하지 않는다. 레이어드 아키텍처는 기존 카드 "계층형 구조 (Controller·Service·Mapper)"로 대신한다.
4. 선수 개념(`prereq:`)은 기존 카드 이름만 쓴다. 기초 카드 5장은 선수 없이 둔다. 순환이 없어야 한다 (`seed-build` 검사).
5. eval 데이터(DS-03·DS-04)는 읽지도 쓰지도 않는다.

## 2. 수용 기준 (Acceptance Criteria)

| AC | 조건 | 기대 결과 |
|---|---|---|
| AC1 | 새 카드 20장 | 9개 절, 형식 검사(`seed-check` ①)에 오류가 없다 |
| AC2 | 예제 | java·sql·xml·yaml 예제가 `SeedExampleTest`(javac·MySQL·XML·YAML)를 통과한다 |
| AC3 | 출처 | `reference`가 DS-01 도메인이다 (`SeedConceptsTest`) |
| AC4 | NCS | 카드마다 NCS 코드가 하나 이상 있고, 모두 스냅샷에 있는 코드다. 카드 0장인 단위가 47 → 14개로 줄고 카드 연결은 393 → 443개 |
| AC5 | 선수 개념 | 선수는 모두 있는 카드 이름이고 순환이 없다 |
| AC6 | 생성본 | `seed-build.mjs --check`가 통과한다 (R__seed_concepts·R__seed_ncs_units·R__seed_prereqs) |

## 3. API 계약

없음.

## 4. DB 변경

없음 (반복 마이그레이션 R__ 생성본만 다시 만든다).

## 5. 프론트엔드

없음.

## 6. LLM

없음 (카드는 사람이 검수한 원본. ③ 출처 대조는 사람이 요청할 때만).

## 7. 카드 목록

| 카테고리 | 파일 | 이름 | 난이도 |
|---|---|---|---|
| cs | requirement-keywords | 요구사항 키워드 (MUST·SHOULD·MAY, RFC 2119) | BEGINNER |
| css | color-contrast | 색 대비와 접근성 점검 (WCAG) | JUNIOR |
| css | focus-visible | 상호작용 상태 스타일 (:hover·:focus-visible·:disabled) | BEGINNER |
| css | responsive-design | 반응형 디자인 (미디어 쿼리·모바일 우선) | BEGINNER |
| database | erd-relationships | ERD와 관계 (1:1·1:N·N:M) | BEGINNER |
| database | mysqldump | 데이터 덤프와 이관 (mysqldump) | JUNIOR |
| database | normalization | 정규화 (1NF·2NF·3NF)와 반정규화 | JUNIOR |
| html | wireframe | 와이어프레임과 화면 설계 | BEGINNER |
| java | parameterized-test | 매개변수 테스트로 경계값·동등 분할 (@ParameterizedTest) | JUNIOR |
| security | threat-model | 보안 목표와 위협 모델 (기밀성·무결성·가용성) | JUNIOR |
| spring | modular-monolith | 모듈러 모놀리스 (Spring Modulith 애플리케이션 모듈) | SENIOR |
| spring | resilience-retryable | 재시도와 동시성 제한 (@Retryable·@ConcurrencyLimit) | JUNIOR |
| spring | test-levels | 테스트 단계와 피라미드 (단위·통합·시스템·인수) | BEGINNER |
| tooling | codeowners | CODEOWNERS와 브랜치 보호 (변경 통제) | JUNIOR |
| tooling | docker-port-publishing | 포트 공개와 네트워크 분리 (Docker) | JUNIOR |
| tooling | git-hooks | Git 훅으로 규칙 강제 (pre-commit·commit-msg) | JUNIOR |
| tooling | issue-templates | 버그 리포트와 이슈 템플릿 (결함 관리) | BEGINNER |
| tooling | jacoco-coverage | 테스트 커버리지와 완료 기준 (JaCoCo) | JUNIOR |
| tooling | mermaid-class-diagram | 클래스 다이어그램과 도메인 모델 (Mermaid) | JUNIOR |
| tooling | mermaid-sequence-diagram | 시퀀스 다이어그램 (Mermaid) | JUNIOR |

## 8. 테스트 계획

- `node scripts/verify.mjs seed` (① 형식 + ② 예제 실행, `SeedExampleTest`).
- `SeedConceptsTest`·`NcsUnitSeedTest`·`ConceptPrerequisiteTest` (카드 수·출처·NCS·선수).
- `node scripts/seed-build.mjs --check`.

## 9. 범위 밖

- CQRS·헥사고날·ADR·품질 속성·디자인 토큰 카드 (1.1절 3).
- 학습 경로 화면 (UC-8).

## 10. 결정 필요

없음 (1.1절 기본값으로 진행).

## 11. 구현 체크리스트

- [x] 카드 20장 원본 추가, `seed-build`
- [x] 테스트 기대값(카드 수 등) 갱신
- [x] 검증 `verify.mjs seed`·관련 BE 테스트 (전체 `be`는 pre-push)
