# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 22:07 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/issue-291-licenses

## 현재 기능

**#291 참고 문서와 라이선스 화면(/licenses)** · 이슈 브랜치(spec 없음, 이슈 "제안"이 수용 기준) · 브랜치 `feature/issue-291-licenses` · 구현·문서 커밋 완료, **`/pr-review` 전** (PR 아직 없음)

## 진행

- ✅ 테스트 먼저(red→green): `LicensesView.spec.js`(DS-01 항목·링크·안내, `pickReferenceSources` 필드만·없으면 throw), `LandingFooter.spec.js`, `routes.spec.js` #291, `ConceptDetailView.spec.js` #291 출처 절 링크 `8924f89`
- ✅ 구현: `frontend/scripts/referenceSources.mjs`(Vite 가상 모듈 `virtual:reference-sources`, DS-01 표시 필드만 번들), `views/concept/LicensesView.vue`, route `licenses`(concept.js), 랜딩 푸터·카드 상세 출처 절 링크, `frontend/CLAUDE.md` 한 줄 `8924f89`
- ✅ 문서: 06 SC-28 행·절·흐름도·SC-01/SC-10 링크, 09 ⑥ 안내 위치 문단(⑥ 줄은 PR #289가 고치므로 건드리지 않음, merge-tree 충돌 없음) `92b63b8` (`Closes #291`)
- ✅ verify fe 통과, build 결과 LicensesView 청크에만 목록·eval 메타 없음

## 바로 다음 할 일

1. `/pr-review`: ui-verifier로 `/licenses`(비로그인·회원, 1280·375, 다크) 스크린샷 → `docs/산출물/screens/SC-28-licenses-{desktop,mobile}.png` → 06 SC-28 절에 표. PR 설명 `.harness/pr-issue-291.md`, 공통 파일(vite.config.js·concept.js·ConceptDetailView.vue·LicensesView.vue·테스트 2개) 이유 적고 @whans1996 멘션. 로드맵 줄 없음(이슈 PR)
2. PR #289 머지 뒤 09 DS-05·머리말 상태 줄 대조 → ST-1 때
3. #267: dh-home 확인 댓글 오면 닫기
4. 12/03 A→B K-3c 플래그 목록 받으면 SF-1(12/04~05, Sonnet/medium)

## 막힌 점 / 결정 필요
- `origin/feature/issue-241-fe-deps-check`(11/27)는 NOW·작업로그 커밋만 있고 구현 없음. #241(하네스) 이어 갈지 정리할지 사람이 정한다

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- PR #289(K-3c)가 DS-01을 21곳으로 늘린다. 머지되면 /licenses도 다시 빌드할 때 자동으로 늘어난다(테스트는 파일을 읽어 비교)
