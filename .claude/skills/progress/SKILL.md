---
name: progress
description: 기능 spec 상태, 관통 필수 요구사항 13개와 명세서 구조(필수·추가·심화) 충족 현황, 마일스톤(W1~W5) 대비 진척, 제출 산출물 준비 현황을 점검해 docs/진행현황.md를 갱신한다. "진척 확인", "마일스톤 점검", "일요일 점검", "P1 해도 돼?", "제출 준비 어때", "/progress" 요청 시 사용.
---

# /progress — 진척 점검

`docs/진행현황.md`는 두 사람이 공유하는 상태표라서 **이 스킬만** 고친다 (11-19 결정). 로드맵·WBS·간트의 자기 항목 날짜는 기능 PR이 완료 표시 커밋에서 바로 고치므로(11-27, `docs/conventions.md` 7절), 이 스킬은 빠지거나 어긋난 것만 맞추고 로드맵과 다르면 로드맵을 따른다. 주 1회(일요일, 기본 담당 김동환) 또는 사람이 요청할 때 실행한다.

## 절차

0. **브랜치**: 기능 브랜치에서 하지 않는다. `git fetch && git switch -c feature/common-progress-MMDD origin/develop`(MMDD = 오늘). 판정은 develop 기준이다.

1. **수집**
   - **먼저 `node scripts/weekly.mjs`** (1~2분): spec 상태·체크 비율, follow-up 이슈 영역별 열림·닫힘·7일 넘음, 기간 안 머지 PR과 PR별 Codex 재리뷰·지적, 하네스 지표(가드 차단·토큰, PC별 표와 합계 #181)를 한 번에 낸다. 실행한 PC의 지표는 지표 이슈(라벨 `harness-metrics`)에 새로 올리고, 다른 PC는 그 PC가 /handoff 때 올린 값을 쓴다. "기간 안 기록 없는 PC" 경고가 나오면 그 PC는 합계에서 빠진 것이니 보고에 적는다. 아래 항목 중 이 출력에 있는 것은 다시 조회하지 않는다
   - `docs/기획서.md`: 기능 목록 표(F-01~F-25, 우선순위, 필수 요구사항 매핑), "명세서 구조 매핑", 4절 마일스톤, **2차 백로그**(6절 표·6.1절, 티어는 **7.4b 재정렬 표가 우선**), 점검 문서(`docs/점검/2026-11-26-2차점검.md`) 2절 일정표·3절 새 항목, 일정 판단 기준(12/08 중간 점검, 12/14 기능 동결)
   - `docs/specs/*.md`: 각 파일 헤더의 상태(DRAFT/APPROVED/DONE)와 구현 체크리스트 체크 비율
   - git·GitHub: `git branch -a`, `git log origin/develop --oneline`(없으면 `develop`), `gh pr list --state all --limit 1000 --json number,title,state,headRefName,mergedAt` (gh가 없거나 원격이 없으면 생략). 실적 날짜는 PR의 `mergedAt`을 쓴다
   - 두 사람의 NOW 파일(`docs/handoff/NOW-dh.md`·`NOW-js.md`)의 현재 기능
   - `docs/산출물/` 각 파일의 존재와 "작성 상태" 표시, `docs/api/openapi.json` 존재
   - follow-up 이슈: `gh issue list --label follow-up --state all --limit 1000 --json number,title,state,labels,assignees,createdAt,closedAt`. 영역(area:A·B·common)별 열림 수, 이번 주 닫힘 수, 7일 넘게 열린 것, area 라벨 없는 것
   - 오늘 날짜로 현재 주차(W1~W5, 버퍼)를 계산한다.
2. **판정**: 기능 상태는 다음 중 하나로 정한다.
   - ⬜ 미착수 (spec 없음) · 📝 spec 작성 · 🔨 구현 중 (APPROVED + 체크 일부) · 🔍 PR 열림 · ✅ 완료 (develop에 머지)
3. **`docs/진행현황.md` 덮어쓰기**

```
# 진행 현황 (YYYY-MM-DD, W? 기준)

## 요약
- P0: 완료 n/21 · 진행 중 n · 미착수 n
- 2차 백로그 (7.4b): T0 완료 n/m · T1 완료 n/m · T2 착수 n (A·B 따로)
- 이번 주 목표(W?) 대비: 정상 / 지연 (지연 기능 나열)
- 판단: (12/08 중간 점검·12/14 기능 동결 기준에 비춘 결론 한 줄)
- 제출 산출물: 완료 n/13 · 다음 마감: (항목, 날짜)
- follow-up 이슈: 열림 n (A n · B n · 공통 n) · 이번 주 닫힘 n · 7일 넘음 n

## 필수 요구사항 13개
| # | 요구사항 | 기능 | 상태 |

## 명세서 구조 (필수·추가·심화)
| 명세서 구분 | 기능 | 상태 |

## 2차 백로그 (기획서 6절·7.4b)
| 티어 | ID | 내용 | 영역 | 상태 | 브랜치/PR/spec |

## 기능별
| ID | 기능 | 우선순위 | 오너 (A 김동환 / B 김준섭) | 상태 | 브랜치/PR/spec |

## 제출 산출물 준비 현황
| 구분 | 산출물 | 파일 | 상태 | 마감 주차 |
|---|---|---|---|---|
| 설계 | 요구사항 정의서 | docs/산출물/01-요구사항정의서.md | | W1 |
| 설계 | Use-Case Diagram | docs/산출물/02-유스케이스.md | | W1 |
| 설계 | ER Diagram | docs/산출물/03-ERD.md | | W5 |
| 설계 | WBS | docs/산출물/04-WBS.md | | W1 |
| 설계 | Gantt Chart | docs/산출물/05-간트차트.md | | W1 |
| 설계 | 화면 설계서 | docs/산출물/06-화면설계서.md | | W5 |
| 구현 | Back-End 소스 | backend/ | | 버퍼 |
| 구현 | Front-End 소스 | frontend/ | | 버퍼 |
| 구현 | DB Schema.sql | docs/산출물/Schema.sql | | W5 |
| 구현 | 활용 데이터 셋 + 데이터 활용 계획서 | docs/산출물/09-데이터셋.md, data/datasets.json | | W1(계획)·W5(정리) |
| 결과 | 최종 보고서 | docs/산출물/10-최종보고서.md | | 버퍼 |
| 결과 | 발표 자료 | (PPT/PDF) | | 버퍼 |
| 결과 | 외부 API·생성형 AI 활용 | docs/산출물/08-외부API-생성형AI-활용.md | | W5 |

## follow-up 이슈
| 영역 | 열림 | 이번 주 닫힘 | 7일 넘음 (번호) |
|---|---|---|---|
| A 김동환 | | | |
| B 김준섭 | | | |
| 공통 | | | |
| 분류 필요 (area 라벨 없음) | | | |

## 하네스 지표 (weekly.mjs)
- Codex: PR당 재리뷰 평균 n회 · 지적 P1 n · P2 n (재리뷰 3회 넘은 PR: #n)
- 가드 차단 n회 (사유별) · 토큰: 세션 n개, 입력 환산 nM, 메인 평균 150k 넘은 세션 n개 (PC 4대 합계, 기록 없는 PC: …)

## 이번 주 남은 일 / 리스크
```

4. **기록·산출물 생성** (HP-5, 11-27 결정: CI는 최신 여부를 검사하지 않으므로 여기서 주 1회, 제출 전에 한 번 더 한다)
   - `node scripts/archive-worklog.mjs`: 지난 주 작업로그 항목을 `docs/기록/작업로그-W?.md`로 옮긴다. 경고(날짜 없는 헤더 등)가 나오면 보고에 적는다
   - `node scripts/export-api-doc.mjs`: `docs/api/openapi.json` → `docs/산출물/07-REST-API-명세.md`
   - `node scripts/export-schema.mjs`: Flyway V 파일 → `docs/산출물/Schema.sql` (Docker 필요, 1분 안팎). Docker가 꺼져 실패하면 건너뛰고 보고에 "Schema.sql 건너뜀(원인)"을 적는다
   - 바뀐 파일은 8단계의 같은 docs PR에 커밋한다
5. **WBS·간트 동기화**: `docs/산출물/04-WBS.md`의 상태·실적 열과 `05-간트차트.md`의 `done`/`active` 태그를 2단계 판정에 맞춘다. 계획 기간(기준선)은 고치지 않는다. 계획과 실제 날짜가 다른 완료 작업은 간트 `실적` 섹션에 막대를 추가한다.
   - 재계획(계획 날짜 변경)은 지연으로 마일스톤(M4 12/14 기능 동결, M3 12/24 발표)이 위험할 때만 **사용자에게 제안**하고, 승인받으면 두 문서를 고치고 `docs/결정로그.md`에 한 줄 추가한다.
6. **보고**: 요약 섹션만 채팅으로 보여 준다. 4단계에서 건너뛴 것이 있으면 함께 적는다. 사람(영역)별 진척도 한 줄씩 적는다. 지연이면 일정 판단 기준을 근거로 (12/08 중간 점검: T0가 기능 기준 80% 미만이면 W-1 → K-2 → F-27b → P-1b 순으로 T2로 내린다, 기획서 7.4b·점검 문서 2절. 12/14에 끝나지 않은 T0·T1 뒤 티어는 버린다) 무엇을 줄일지 제안한다. 산출물 마감이 지난 항목은 따로 강조한다. 7일 넘은 follow-up 이슈는 다음 주에 흡수할 기능(spec "관련 이슈")이나 기능 사이 처리, 닫기(wontfix) 중 하나를 사람별로 제안한다.
7. **노션 대시보드 (선택)**: Notion MCP를 쓸 수 있으면 `docs/notion.md`에 적힌 대시보드 페이지의 "진행 현황" 섹션(기준 날짜 callout, 요약 4줄, 상태별 기능 표)을 3단계 요약으로 바꾼다(`notion-update-page`의 `update_content`, 다른 섹션과 하위 DB는 건드리지 않는다). MCP가 없으면 건너뛰었다고 보고한다. 노션은 사람용 요약이고 정본은 `docs/진행현황.md`다.
8. 커밋: `docs: 진행현황 갱신 (W?)` (WBS·간트, 4단계 보관·07·Schema.sql 포함) → push → 사용자 확인 후 `gh pr create --base develop --title "docs: 진행현황 갱신 (W?)"`. docs만 바뀌므로 Codex 재리뷰 루프는 생략하고(자동 리뷰 지적이 달리면 읽고 판단) CI 초록이면 실행한 사람이 머지한다 (`docs/conventions.md` 7절 예외). 기능 브랜치에 섞지 않는다.
