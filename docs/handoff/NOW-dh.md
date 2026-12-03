# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-03 16:41 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/I-2-project-pitch

## 현재 기능

**I-2 소개 스크립트·기술 선택 이유·Markdown 내보내기** · 브랜치 `feature/I-2-project-pitch` · spec **DONE (PR #342)** · **CI 초록 + Codex ✅ ae5dfe3** → 사용자 머지 대기

## 진행
- ✅ AC1~AC17, contract-checker 0건, reviewer 반드시 0건(권장 4 + 무시 가능 2 반영 `f053d12`)
- ✅ Codex 1회차 P2 1건(blob 401 refresh 안 됨) → `ae5dfe3` 공통 `http.js` 인터셉터가 blob 오류 본문을 인증 분기 전에 해석, 2회차 COMPLETE
- ✅ 완료 표시: 로드맵·WBS·간트 I-2 12/02~12/03, **F-28을 12/09~12/14 → 12/04~12/09로 당김** (같은 트랙 다음, 의존 없음)
- 이슈로 넘김: #340 CORS 노출 헤더(O-1에서 확인), #341 포트폴리오 Markdown 본문 이스케이프

## 바로 다음 할 일
1. 사용자가 GitHub에서 PR #342 머지 (Merge commit, wip 없음). 그 전에 상대 PR이 develop에 먼저 머지되면 `git merge origin/develop` → push → CI 재확인 (V28 번호·openapi.json)
2. 머지 뒤 새 세션 `/pickup` → 다음 항목 **F-28 사용량·한도** (12/04~12/09, 트랙 2) `/spec F-28` (기획서 7절 "AI 한도 (F-28)" 행: 분석 5·면접 피드백 10·오답 해설 20, #113 단계별 진행 표시). `node scripts/branches.mjs F-28`로 중복 확인

## 막힌 점 / 결정 필요
- 없음

## 주의
- 로컬 BE(8080)·FE(5173)는 이 브랜치로 실행 중, 로컬 DB에 V27·V28 적용됨 → develop(V28 없음)으로 BE를 띄우면 Flyway 검증 실패 가능 (머지 뒤엔 해소)
- verify all 때 B 영역 `UserProfileView.spec.js` AC9가 부하 중 5초 타임아웃 1회 (단독 16/16, pre-push 통과)
