# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 07:48 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1b-tailwind-rest

## 현재 기능

**CD-1b B 나머지 화면 Tailwind 이전·다크 확인** `docs/specs/CD-1b-tailwind-rest.md` (**APPROVED** 11-29) · 브랜치 `feature/CD-1b-tailwind-rest` · 로드맵 CD-1b 11/30~12/02 · PR 없음

## 진행

- ✅ CD-1a PR #265 머지 (11/29, 로드맵 날짜 그대로)
- ✅ spec 승인 (11-29): AC1 이전 검사 배열 39개(CD-1a 12 + B 24 + 공통 셸 3), AC2 기존 테스트, AC3~AC7 ui-verifier 화면별, AC8 공통 컴포넌트, AC9 A 파일·HomeView는 안 건드림, AC10·AC11 #205(A 합의 시)
- ✅ 로드맵·WBS CD-1b 행에 공통 셸 3개, 결정로그 11-29 "CD-1b spec 승인·범위"

## 바로 다음 할 일

1. `/clear` → `/implement CD-1b` (Opus/high). 첫 단계: `frontend/src/__tests__/tailwindMigration.spec.js` 배열에 27개 추가, 개수 39 → red 확인
2. #205 댓글에 A 답이 오면 spec 9절 정리 (동의: 9절 줄 삭제·이슈 담당자 B·AC10·11 유지, 거절: AC10·11 삭제). 답이 없으면 AC10·11은 마지막에 구현

## 막힌 점 / 결정 필요
- #205 흡수 합의 대기 (A, 11-28 제안 댓글에 답 없음). GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- K-2(A, 12/03~)가 ConceptListView·ConceptFilterBar를 고친다 (CD-1a로 이미 옮김)
- `origin/feature/issue-241-fe-deps-check`는 NOW 커밋 1개만 있는 남은 브랜치 (구현 없음)
- 로컬 DB에 ui 확인용 테스트 회원 `cd1a-ui@example.com`이 남아 있음
- A가 PR #263(L-1b) 리뷰를 요청함
