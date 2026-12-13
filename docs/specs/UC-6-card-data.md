# UC-6 카드 데이터: NCS 연결 보강·코드 밖 단위 표시·같은 이름 단위 구분·선수 개념

| 항목 | 값 |
|---|---|
| 상태 | APPROVED <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | UC-6 (로드맵 트랙 6 사용자점검, 12/15~12/16) |
| 우선순위 | 동결 예외 (12-13 사용자 점검, 기획서 7.9절) |
| 영역 오너 | A 김동환 (시드 카드 원본·생성본. `concept/ncs`·`NcsUnitPicker.vue`는 공통 → PR에서 김준섭 @멘션) |
| 관련 필수 요구사항 | 개념 카드·NCS 연결(K-2a·K-2b), 학습 순서(WP-7 AC12 선수 개념) |
| 의존 spec | K-2a NCS 능력단위, K-3a 시드 카드 원본, WP-7 AC12 선수 개념 |
| 관련 이슈 | #489 (구현 PR `Closes #489`) |
| 승인 | 김동환 2026-12-13 ("가능한 이슈를 전부 처리해 머지 전까지 진행해" — 점검 문서 4절 UC-6 항목을 범위로 하고, 결정이 필요한 곳은 1.1절 기본값으로 진행) |

## 1. 목적

12-13 사용자 점검(`docs/점검/2026-12-13-사용자점검.md` 3절 카드·NCS)에서 다음 문제를 찾았다.
- 능력단위 91개 중 55개에 연결된 공개 카드가 없다. "능력단위로 찾기"에 0 칩이 40개 넘게 보인다.
- 코드로 다룰 수 없는 단위(요구사항 면담·보안 계획·물리적 보안 등)와 카드가 아직 없는 단위가 구분되지 않는다.
- "SW아키텍처 설계"라는 이름의 단위가 둘이다.
- 159장 중 선수 개념(`prereq:`)이 있는 카드가 적어 학습 순서를 만들 수 없다 (UC-8 L2가 이것을 쓴다).

이번 묶음은 카드 원본(`data/seed/concepts`)과 NCS 표시 데이터만 고친다. 새 카드는 UC-7, 학습 경로 화면은 UC-8이 맡는다.

### 1.1 정한 것 (12-13 기본값)
1. **C1**: 기존 카드에 단위 정의와 맞는 NCS 코드만 더한다 (36장, 38개).
   - 카드에 `ncs:` 줄이 없으면 카테고리 기본값을 복사한 뒤 더한다.
   - 이렇게 쓴 카드는 카테고리 기본값이 바뀌어도 따라가지 않는다 (그 카드의 연결이 고정된다).
   - `security/refresh-token.md`의 `2001020610_25v6`(보안인증 관리, 인증 제품 평가·인증 취득 업무)는 카드 내용과 맞지 않아 뺀다.
2. **C3**: 코드로 다루지 않는 단위 23개(관리·계획·면담·물리 보안 등)는 `backend/src/main/resources/ncs/non-code-units.json`(코드·이름·이유)에 둔다.
   - 능력단위 목록 API는 각 단위에 `codeCovered`(코드로 다루는 단위면 true)를 내려 준다.
   - 칩에는 "코드 밖" 글자를 붙인다. 흐리게·접기(C4)는 UC-9에서 한다.
3. **C5**: 같은 세분류에 이름이 같은 단위가 있으면 칩 이름 뒤에 "· N수준"을 붙인다.
   - 정의가 같은 2001020105_15v3(6수준)·2001020112_19v5(7수준)는 둘 다 스냅샷에 있으므로 지우지 않는다.
   - 이번에 더하는 연결은 새 판(19v5)만 쓴다.
4. **L1**: 126장에 선수 개념 1~3개를 채운다. 33장은 기초 카드라 비운다.
   - 선수는 같은 저장소 카드 이름만 쓰고, 순환이 없어야 한다 (`seed-build` 검사).
   - `html/form-label-input.md`의 선수 "이벤트 처리와 수식어 (@submit.prevent)"는 방향이 거꾸로라(HTML 폼이 Vue 이벤트보다 기초) 뺀다.

## 2. 수용 기준 (Acceptance Criteria)

| AC | 조건 | 기대 결과 |
|---|---|---|
| AC1 | C1 카드 원본을 고치고 `node scripts/seed-build.mjs` | 생성본(`R__seed_concepts.sql`·`R__seed_ncs.sql`)이 원본과 같고(`--check`), 카드 NCS 연결이 356 → 393개가 되며 카드 0장 단위가 55 → 47개로 준다 (보안인증 관리는 refresh-token에서 빼 0장이 되지만 코드 밖 단위다) |
| AC2 | `security/refresh-token.md` | NCS 코드에 `2001020610_25v6`이 없다 |
| AC3 | L1 선수 개념 | 선수 연결이 77 → 266개이다. 모든 이름이 실제 카드이고 순환이 없다 (`seed-build`·`ConceptPrerequisiteTest`) |
| AC4 | `GET /api/ncs-units` | 각 항목에 `codeCovered`가 있고, `non-code-units.json`의 23개는 false, 나머지는 true다 |
| AC5 | `non-code-units.json` | 모든 코드가 NCS 스냅샷(`data/ncs/ncs-units.json`)에 있다 (테스트) |
| AC6 | FE 능력단위 칩 (`NcsUnitPicker`) | `codeCovered`가 false면 이름 뒤에 "코드 밖"을 보이고 title이 "코드로 다루지 않는 단위"를 알린다 |
| AC7 | 같은 세분류에 같은 이름 단위가 둘 | 두 칩 모두 "· 6수준"·"· 7수준"처럼 수준이 붙고, 이름이 겹치지 않는 칩에는 붙지 않는다 |
| AC8 | 이번에 더한 NCS 연결 | 옛 판 `2001020105_15v3`에 새로 연결한 카드가 없다 |
| AC9 | 시드 검사 | `node scripts/verify.mjs seed`(형식 + 예제 실행)가 통과한다 |

## 3. API 계약

`GET /api/ncs-units` (K-2a) 응답 항목 `NcsUnitSummaryResponse`에 필드 하나를 더한다.

| 필드 | 타입 | 설명 |
|---|---|---|
| `codeCovered` | boolean (필수) | 코드로 다루는 단위면 true. 관리·계획·면담·물리 보안처럼 코드 카드로 배우기 어려운 단위는 false (UC-6 C3) |

기존 필드는 그대로다. 상세 `GET /api/ncs-units/{code}`는 바꾸지 않는다.

## 4. DB 변경

없음. 시드 생성본 `R__seed_concepts.sql`·`R__seed_ncs.sql`·`R__seed_prereqs.sql`(반복 마이그레이션)만 다시 만든다.

## 5. 프론트엔드

- `components/concept/NcsUnitPicker.vue`(공통):
  - `codeCovered === false` 칩에 `<span>코드 밖</span>`을 붙이고, title을 "NCS 수준 N · 코드로 다루지 않는 단위"로 한다.
  - 같은 세분류에 같은 이름이 둘 이상이면 이름 뒤에 "· N수준"을 붙인다.
  - 라벨 계산은 `utils/ncsUnitLabel.js`(순수 함수)에 둔다.
- 복습 계획 "능력단위로 담기"(`NcsPlanAdder`)도 같은 Picker를 쓰므로 함께 바뀐다.

## 6. LLM

없음.

## 7. 테스트 계획

- BE `NcsUnitControllerTest`: 목록 항목의 `codeCovered` (AC4). 리소스 코드가 모두 스냅샷에 있다 (AC5).
- FE `utils/__tests__/ncsUnitLabel.spec.js`, `NcsUnitPicker.spec.js`: AC6·AC7.
- 시드: `seed-build --check`, `verify.mjs seed`, `SeedConceptsTest`·`ConceptPrerequisiteTest` (AC1~AC3·AC9). 연결 수 집계는 PR 본문에 적는다.

## 8. 범위 밖

- 새 카드 작성(UC-7), 0장 칩 흐리게·접기(C4, UC-9), 학습 경로 화면(UC-8).
- 옛 판 단위(15v3) 삭제·숨김: 스냅샷 동기화(K-2a)가 다시 넣으므로 하지 않는다.

## 9. 결정 필요

없음 (1.1절 기본값으로 진행).

## 10. 구현 체크리스트

- [ ] C1·L1 카드 원본 적용, refresh-token·form-label-input 정리, seed-build
- [ ] C3 `non-code-units.json`·`NcsUnitService`·DTO `codeCovered`·openapi.json
- [ ] C5·C3 FE 라벨 (`ncsUnitLabel.js`·`NcsUnitPicker.vue`)
- [ ] 검증: `verify.mjs be`·`fe`·`seed`
