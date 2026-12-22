# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-22 15:54 · 작업자: JoonseobKim · PC: js-ssafy · 브랜치: feature/UX-15-landing-mockup

## 현재 기능

**UX-15 랜딩 최종 시안** · 브랜치 `feature/UX-15-landing-mockup` · 시안·문서만 (앱 코드 변경 없음)

## 진행
- ✅ 최종 `docs/specs/landing-mockup-final.html`: 샘플 두 절 분리 + 캐릭터 없이 오른쪽 직선 길(숫자 세로) + 색 A 차분한 크림 + 레트로 통일
- ⏳ PR → CI·Codex → 사람이 머지
- PR #611(UX-14 시안 2 확정)은 아직 열려 있음 (작업로그 충돌)

## 바로 다음 할 일
1. 이 PR의 CI·Codex 확인 → 사람이 GitHub에서 머지
2. 랜딩 구현 (12/23 재배포 전, 사용자가 시작하라고 할 때). 시안 머리 주석이 기준
3. 팀원 작업이 끝나면 로드맵(UX-15·16)·WBS·간트·결정로그·작업로그 기록 (충돌을 피하려고 이 PR에서 뺐다. 결정로그 초안은 js-ssafy 메인 작업 폴더에 커밋 안 됨)
4. REL-1(발표 자료·제출 zip)

## 구현할 때 반드시 (사용자: 원래 이펙트·움직임·애니메이션 전부 그대로)
- 히어로 장면 전환·vn-scene-*, 이름 왜↔Why·발자국, 정거장·도구 애니메이션, 터널 벽, 마무리 입자 canvas
- 투어 자동 재생·스크롤 펴짐(`LandingView.vue` `unfold()`·`data-unfold`)은 샘플 화면으로 함께 옮긴다
- `LandingWayPath.vue`: 캐릭터·말풍선 제거, 직선, 진행 칠하기·현재 정거장 강조 유지, 1099px 이하 숨김
- 레트로: `--vn-ink`·`--vn-shadow-*` 토큰, 2px 테두리, Jua 제목. `.big` nowrap·`word-break: keep-all`, 7개 폭에서 줄바꿈 확인
- `scripts/lib/demo/scenes.mjs` 장면 1(A 영역) 함께 수정, `/samples`의 `/#sample` 링크 수정
