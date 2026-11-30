# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 22:21 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-291-licenses

## 현재 기능

**#291 참고 문서와 라이선스 화면(/licenses)** · 이슈 브랜치(spec 없음, 이슈 "제안"이 수용 기준) · 브랜치 `feature/issue-291-licenses` · **PR #292 머지 대기** (`Closes #291`, Roadmap 줄 없음) · CI ✅ · Codex ✅ 285e646 (지적 없음)

## 진행

- ✅ 구현 `8924f89`: `frontend/scripts/referenceSources.mjs`(Vite 가상 모듈 `virtual:reference-sources`, DS-01 표시 필드만 번들), `views/concept/LicensesView.vue`, route `licenses`(concept.js), 랜딩 푸터·카드 상세 출처 절 링크, `frontend/CLAUDE.md` 한 줄
- ✅ 문서 `92b63b8`·`036af2e`: 06 SC-28 행·절·흐름도·스크린샷 3장, 09 ⑥ 아래 안내 위치 문단(⑥ 줄은 PR #289가 고치므로 건드리지 않음, merge-tree 충돌 없음)
- ✅ /pr-review: verify all 통과, ui-verifier 문제 0, reviewer 반드시 0·권장 3+사소 1 반영 `bd535d0`(빈·비https 링크면 빌드 중단, 안내 문구 AI 초안 관리자 검토 반영, 출처 절 링크 단언 강화), CODEOWNERS `LicensesView.*` 공통 줄 `285e646`(pre-push codeowners 테스트)
- PR #289의 DS-01 21곳도 `pickReferenceSources` 통과 확인

## 바로 다음 할 일

1. 사람이 GitHub에서 PR #292 머지 (spec·로드맵 없음이라 완료 표시 커밋 불필요. #289가 먼저 머지되면 `git merge origin/develop` 후 push로 CI 재확인) → `/clear` → `/pickup`. 머지 뒤 #291이 닫혔는지 확인
2. PR #289 머지 뒤 09 DS-05·머리말 상태 줄 대조 → ST-1 때. #289가 먼저 머지되면 #292에 `git merge origin/develop` 후 push
3. #267: dh-home 확인 댓글 오면 닫기
4. 12/03 A→B K-3c 플래그 목록 받으면 SF-1(12/04~05, Sonnet/medium)

## 막힌 점 / 결정 필요
- `origin/feature/issue-241-fe-deps-check`(11/27)는 NOW·작업로그 커밋만 있고 구현 없음. #241(하네스) 이어 갈지 정리할지 사람이 정한다

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
