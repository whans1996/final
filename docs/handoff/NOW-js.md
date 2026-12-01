# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-01 17:27 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-288-flaky-fe-tests

## 현재 기능

**A 이슈 3개 B 처리 (A 동의)** · #205(PR #308) · #259(PR #309) · #288(PR #310) · 기능 사이 이슈 처리 (B 빈 기간 ~12/09)

## 진행

- ✅ #205 `feature/issue-205-withdraw-hide-confirm`: SC-19 탈퇴 안내에 소유 팀 삭제 문구, SC-20 DRAFT·PUBLISHED "숨김" confirm. F-03 AC10·F-13 AC14·06·로드맵/WBS AM-1·CD-1b·결정로그(세 이슈 한 행) → PR #308
- ✅ #259 `feature/issue-259-openapi-nullable-ref`: `OpenApiConfig.nullableRefs()`가 nullable `$ref`를 `anyOf [$ref, null]`로, DTO 12개 `nullable = true`, `OpenApiNullableRefTest` → PR #309
- ✅ #288 `feature/issue-288-flaky-fe-tests`: ReviewPlanView U-1c 가짜 타이머, App.spec reduced-motion mock·대시보드 청크 beforeAll·waitFor → PR #310
- 세 이슈 담당자 B로 변경함

## 바로 다음 할 일

1. PR #308·#309·#310 CI·Codex 루프 (`node scripts/codex-review.mjs <PR> --status`) → COMPLETE면 GitHub에서 머지. 결정로그 행은 #308에만 있다
2. #309와 F-27b(A)가 openapi.json에서 충돌하면 BE `OpenApiExportTest`로 다시 생성
3. #267 상대 답 오면 닫기. 12/08 A→B E-2 넘겨받기 → EV-2 준비, 12/10 K-3d 넘겨받기 → SF-2

## 막힌 점 / 결정 필요

- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- 07 REST API 명세는 `anyOf`를 "(복합 스키마)"로 표기한다 (#309 머지 뒤 export 때 보임)
