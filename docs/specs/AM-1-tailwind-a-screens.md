# AM-1 A 화면 Tailwind 이전·다크 확인

| 항목 | 값 |
|---|---|
| 상태 | DONE (PR #355) <!-- DRAFT → APPROVED(사람 승인) → DONE(PR 머지) --> |
| 기능 ID | AM-1 (로드맵 트랙 1 분석·프로젝트, 계획 12/09~12/11 → 12-04 버퍼로 당김) |
| 우선순위 | T1 (F-29 "scoped CSS 전부 Tailwind 이전", 기획서 6절 5번 UI) |
| 영역 오너 | A 김동환. `src/__tests__/tailwindMigration.spec.js`는 공통 파일이라 PR에서 @JoonseobKim 멘션 |
| 관련 필수 요구사항 | ⑨ 화면 (분석 ②③·대시보드·복습 ⑦·챌린지·팀 화면) |
| 의존 spec | CD-1a·CD-1b(`tailwindMigration.spec.js`·이전 방식, DONE), F-29a(토큰·공통 컴포넌트, AC4 `system` 테마), F-29b(앱 셸), V-4(`useLatestRequest`, #250 DONE) |
| 관련 이슈 | #243 (`FOLLOW_SYSTEM` 다시 켜기, 9절 결정에 따라 흡수) |
| 승인 | 김동환, 2026-12-04 (9절 결정 1~3 모두 추천안) |

## 1. 목적

A 기능 PR(P-1a·T-1a·L-1b·I-1a·F-28 등)은 자기가 고친 화면만 Tailwind·토큰으로 옮겼다. 분석 상세의 개요·구조·실행 흐름·개념 탭과 관리 영역, 대시보드, 복습 계획, 챌린지, 팀 화면에는 아직 scoped CSS·별칭 변수·16진 색(`#fff` 글자, `#d1fae5` 배경 등)이 남아 있어 다크 테마에서 흰 상자·읽을 수 없는 글자가 보인다. AM-1은 **남은 A 파일 35개(scoped CSS 약 2,700줄)**를 CD-1a·CD-1b와 같은 방식으로 옮겨 라이트·다크 모두 바르게 보이게 한다.
이전으로 앱 전체(의도된 예외 4개 말고)에서 하드코딩 색이 없어지므로, 11-27 결정으로 꺼 둔 `FOLLOW_SYSTEM`(OS 다크 따르기)을 다시 켤 수 있다 (#243).
화면 동작은 바꾸지 않는다.

## 2. 수용 기준 (Acceptance Criteria)

> 테스트 이름에 AC 번호를 넣는다 (Vitest는 `it('AC1 …')`)

| ID | Given | When | Then |
|---|---|---|---|
| AC1 | 이전 대상 35개 파일 (5절 표) | `src/__tests__/tailwindMigration.spec.js`가 파일 원문을 읽으면 | 어느 파일에도 `<style` 블록, 별칭 변수(`--color-primary`·`--color-background`·`--space-`·`--radius`), 16진 색이 없다 |
| AC2 | 이미 옮긴 A 파일 45개 (5절 표, 9절 결정 2) | 같은 테스트가 읽으면 | AC1과 같다 (다시 scoped 스타일·하드코딩 색이 들어오지 않게 막는다). 대상 배열은 44 + 35 + 45 = **124개**이고, 개수 검사도 124로 바꾼다 |
| AC3 | 이전 전후 | 기존 FE 테스트(5절 "기존 테스트")를 돌리면 | 모두 통과한다. 화면 동작(분석 탭 전환·공개 설정·메모·삭제, 실행 흐름 펼침·흐름 재생 열기, 개념 링크, 추천 카드, 복습 추가·완료·삭제, 챌린지 참여·진행, 팀 생성·초대 코드·멤버·팀 목표, 늦은 응답 무시)은 바뀌지 않는다. 테스트가 클래스 이름으로 찾던 곳만 `data-*` 속성으로 바꾼다 |
| AC4 | 대시보드 SC-04 `/dashboard`, 복습 계획 SC-11 `/review-plans` | 라이트·다크 × 1280px·375px로 열면 | ui-verifier에서 콘솔 에러·빈 화면이 없고, 요약 카드·추천 카드·챌린지 진행·복습 항목·버튼이 토큰 색으로 보인다 (흰 배경 덩어리·검은 글자·흰 글자가 남지 않음). 375px에서 페이지 가로 스크롤이 없다 |
| AC5 | 분석 상세 SC-07 `/analyses/:id` 개요·구조·실행 흐름·개념 탭과 관리 영역, 분석 목록 SC-06의 상태 배지 | 같은 조건으로 열면 | AC4와 같다. 상태 배지(진행·완료·실패)·진행률 막대·분석 방법 배지가 다크에서도 구분된다. 구조 탭의 그래프 내부(`StructureGraph`, B)는 판정에서 뺀다 |
| AC6 | 챌린지 목록 SC-12 `/challenges`, 상세 SC-13 `/challenges/:id`, 프로필 SC-18의 참여 챌린지(`UserChallenges`) | 같은 조건으로 열면 | AC4와 같다. 진행률 막대·참여 패널·진행 안내가 토큰 색으로 보인다 |
| AC7 | 내 팀 SC-22 `/teams`, 팀 상세 SC-23 `/teams/:id`, 팀 이해도 SC-24 `/teams/:id/analyses/:analysisId` | 같은 조건으로 열면 | AC4와 같다. 초대 코드 상자·멤버 목록·팀 목표 폼·진행·이해도 표(375px에서는 표 상자 안에서만 가로 스크롤)가 토큰 색으로 보인다 |
| AC8 | 공통 컴포넌트로 바꿀 수 있는 요소 | 이전하면 | 버튼은 `BaseButton`, 상태·개수 표시는 `BaseBadge`, 카드형 상자는 `BaseCard`, 폼 칸은 `FormField`를 쓴다. 맞지 않는 곳(표 셀 안의 링크형 버튼, 진행률 막대 등)은 토큰 클래스로 두고 이유를 주석 한 줄로 적는다 |
| AC9 | 이전 범위 | PR diff를 보면 | B 파일(`graph`·`replay`·`reward`·`community`·`follow`·`notification`·`landing`)과 다른 공통 화면은 바뀌지 않는다 |
| AC10 (#243) | 저장된 테마가 `system`(또는 저장값 없음)이고 OS가 다크인 사용자 | 앱을 열면 | 첫 칠하기 전부터 다크로 보이고(`index.html` 인라인 스크립트가 `matchMedia('(prefers-color-scheme: dark)')`를 본다), `useTheme`의 `resolved`가 `dark`다. OS 설정을 바꾸면 바로 따라 바뀐다. 직접 고른 `light`·`dark`는 OS와 상관없이 그대로다 |
| AC11 (#243) | 헤더 테마 토글 | 누르면 | 라이트 → 다크 → OS(시스템) 3단계로 돈다 (F-29b AC10 원래 규칙, `nextTheme(theme, true)`). aria-label이 지금 값을 알린다 |

## 3. API 계약

새 API·변경 없음. `docs/api/openapi.json`은 바뀌지 않는다.

## 4. DB 변경

- Flyway: 없음
- 사용 테이블: 없음 (FE만)

## 5. 프론트엔드

| 항목 | 내용 |
|---|---|
| 화면/라우트 | SC-04 `/dashboard`, SC-06 `/analyses`(배지), SC-07 `/analyses/:id`(개요·구조·실행 흐름·개념·관리), SC-11 `/review-plans`, SC-12 `/challenges`, SC-13 `/challenges/:id`, SC-18 `/users/:id`(참여 챌린지), SC-22 `/teams`, SC-23 `/teams/:id`, SC-24 `/teams/:id/analyses/:analysisId` |
| 이전 대상 (35개) | views: `dashboard/DashboardView`, `reviewplan/ReviewPlanView`, `challenge/ChallengeListView`·`ChallengeDetailView`, `team/TeamListView`·`TeamUnderstandingView` / components `analysis/`: `AnalysisConceptsTab`·`AnalysisFlowCard`·`AnalysisFlowsTab`·`AnalysisManagePanel`·`AnalysisOverviewTab`·`AnalysisStatusBadge`·`AnalysisStructureTab`·`FilePath`·`MermaidDiagram`·`MethodBadge` / `challenge/`: `ChallengeCard`·`ChallengeJoinPanel`·`ChallengeProgressBar`·`ChallengeProgressNotice`·`MyChallengeList`·`UserChallenges` / `recommendation/`: `RecommendationCard`·`RecommendationList` / `reviewplan/`: `ReviewPlanAddButton`·`ReviewPlanItem` / `team/`: `InviteCodeBox`·`MemberUnderstandingTable`·`TeamAnalysisList`·`TeamCard`·`TeamChallengeForm`·`TeamChallengeList`·`TeamChallengeProgress`·`TeamForm`·`TeamMemberList` |
| 회귀 방지 대상 (이미 옮긴 A 45개, AC2) | views: `AnalysisDetailView`·`AnalysisListView`·`AnalysisRequestView`·`QuizView`·`WrongNoteView`, `interview/InterviewHomeView`·`ProjectInterviewView`, `project/ProjectDetailView`·`ProjectListView`, `team/TeamDetailView`·`TeamProjectView` / components: `analysis/` 7개(`AnalysisChangesTab`·`AnalysisFilesTab`·`AnalysisProgressSteps`·`AnalysisQuizTab`·`CodeViewer`·`FileExplainRequest`·`UnselectedFileList`), `dashboard/` 2개, `interview/` 11개, `project/` 2개, `quiz/` 3개, `reviewplan/NcsPlanAdder`, `team/` 6개(`ModuleUnderstandingBars`·`NcsUnderstandingBars`·`OwnershipPicker`·`TeamAnalysisPicker`·`TeamProjectList`·`TeamProjectMembersTable`), `usage/` 2개 |
| 규모 | scoped CSS 약 2,700줄 (35개 파일) |
| 옮기지 않는 것 | B 파일 중 의도된 scoped 스타일 4개: `graph/StructureGraph`(Vue Flow 덮기, `StructureGraph.style.spec.js`)·`replay/ShikiCode`(코드 하이라이트)·`reward/RewardBurst`·`RewardPop`(애니메이션). frontend/CLAUDE.md 예외 규칙 그대로 |
| 공통 컴포넌트 | `BaseButton`·`BaseBadge`·`BaseCard`·`BaseTabs`·`FormField`·`AsyncState`·`EmptyState` (AC8). 확인 창은 지금처럼 `window.confirm` |
| 테마 (#243) | `composables/useTheme.js` `FOLLOW_SYSTEM = true`, `index.html` 인라인 스크립트가 저장값이 `light`·`dark`가 아니면 `matchMedia`를 본다. `useTheme.spec.js` AC4·AC5 테스트 3개와 `ThemeToggle.spec.js` AC10을 OS를 따르는 쪽으로 되돌린다. 주석·`frontend/CLAUDE.md` 테마 줄·F-29a spec AC4 주석을 고친다 |
| store·API 함수 | 바뀌지 않음 |
| 기존 테스트 (AC3) | `components/analysis/__tests__` 12개, `challenge/__tests__` 5개, `recommendation/__tests__` 2개, `reviewplan/__tests__` 3개, `team/__tests__` 7개, `views/__tests__/DashboardView`·`ReviewPlanView`, `views/challenge/__tests__` 2개, `views/team/__tests__` 4개, `composables/__tests__/useTheme`, `components/shell/__tests__/ThemeToggle` |
| 산출물 | `docs/산출물/06-화면설계서.md` SC-04·07·11·12·13·22·23·24 스크린샷(라이트·다크 데스크톱, 다크 모바일)을 `screens/AM-1-*.png`로 넣고, 테마 설명(F-29a 절)에 "system은 OS 설정을 따른다"를 적는다 |

ui-verifier 데이터: 로컬 `mock` 프로필에 회원 2명·끝난 분석(mock)·팀(멤버 2명, 공유 분석, 팀 목표)·챌린지(참여)·복습 항목을 만들어 확인한다. 만든 데이터는 끝나고 지운다.

## 6. LLM (AI 기능만)

해당 없음.

## 7. 테스트 계획

| AC | 테스트 위치 | 종류 |
|---|---|---|
| AC1·AC2 | `src/__tests__/tailwindMigration.spec.js` (배열 124개, 개수 검사 124) | Vitest |
| AC3 | 5절 기존 테스트 전체 (`node scripts/verify.mjs fe`) | Vitest |
| AC4~AC7 | ui-verifier: 5절 화면 × 라이트·다크 × 1280·375 | ui-verifier |
| AC8·AC9 | reviewer (diff에서 B 파일 변경 없음, 공통 컴포넌트 사용) | 리뷰 |
| AC10 | `composables/__tests__/useTheme.spec.js` (system + OS 다크 → dark, OS 변경 따라감, 직접 고른 값 유지), 인라인 스크립트는 ui-verifier에서 OS 다크 에뮬레이션(`colorScheme: 'dark'`)으로 첫 화면 확인 | Vitest·ui-verifier |
| AC11 | `components/shell/__tests__/ThemeToggle.spec.js` (3단계 순환) | Vitest |

## 8. 범위 밖

- B 파일의 의도된 scoped 스타일 4개 (5절)
- `MermaidDiagram` 안쪽 SVG의 다크 테마(mermaid `theme` 설정): 지금 어느 화면에서도 쓰지 않는다(U-1b가 구조 탭을 Vue Flow로 바꿈). 다시 쓰는 F-21b(T2)에서 정한다. 이번에는 바깥 상자·원본 보기만 옮긴다
- `window.confirm`을 `ConfirmDialog`로 바꾸기
- 화면 배치·기능 변경

## 9. 결정 필요

12-04 사용자가 모두 추천안으로 정했다 (결정로그 12-04).

1. ~~#243 `FOLLOW_SYSTEM`을 이 PR에 묶을지~~ → **묶는다**: AC10·AC11, PR에 `Closes #243`, 이슈 담당 김준섭 → 김동환 (B 12-03 이슈 댓글 제안)
2. ~~이미 옮긴 A 파일 45개를 검사 배열에 넣을지~~ → **넣는다** (AC2, 배열 124개)
3. ~~일정~~ → AM-1을 12/09~12/11에서 **12/04~12/05로 당긴다**. W-1·V-3은 그대로 12/09

## 10. 구현 체크리스트

`/implement`가 진행하며 체크한다.

- [x] 브랜치 `feature/AM-1-tailwind-a-screens`
- [x] Flyway 마이그레이션 (없음)
- [x] AC별 실패 테스트 작성 (red 확인) — AC1·AC2 배열 124개(35개 실패 확인), AC10·AC11 7개 실패 확인
- [x] BE 구현 (없음)
- [x] FE 구현 (green) — 35개 파일 이전(영역 4묶음 병렬), AC3 FE 전체 1,825개 통과, #243 테마. 480·720·768px 기준은 이전 전 배치를 지키려고 `min-[..]:` 임의값으로 둔다(CD-1b와 같은 예외). 테스트는 클래스 선택자만 `data-*`로 (FormField 칸 에러는 `[data-field=x] [data-error]`)
- [x] Swagger 어노테이션 + `docs/api/openapi.json` 갱신 (없음)
- [x] contract-checker 통과 (API 변경 없음) — 생략
- [x] ui-verifier 통과 (데스크톱·모바일, 라이트·다크, OS 다크) — 14개 라우트 × 1280·375 × 라이트·다크 문제 0건, 375px `DELETE` 메서드 배지 줄바꿈 1건 수정. OS 다크 에뮬레이션: 인라인 스크립트만으로 첫 화면 다크, OS 변경 따라감, 저장 light 유지
- [x] reviewer 지적 사항 반영 — 반드시 수정 0, 권장 5건 모두 반영(인라인 스크립트 저장소 막힘 + OS 다크, useTheme 테스트 보강, 행 안 파괴 버튼 danger, BaseCard 대신 이유 주석 5곳, 반응형 예외 문서화) + 480px 경계 `min-[481px]`. B 파일 대비는 #354
- [x] 산출물 반영 (화면 설계서 SC-04·07(개요·실행 흐름·개념)·11·12·13·22·23·24 스크린샷 `screens/AM-1-*.png` 30장, vite preview 빌드본)
- [x] PR CI 초록 (Codex COMPLETE 0f0b5a7, 지적 없음)
- [x] 상태 DONE (PR 머지 후)
