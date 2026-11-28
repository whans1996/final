# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-29 07:21 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/CD-1a-card-level-view

## 현재 기능

**CD-1a 카드 화면 개편: 카드 상세 내 수준 설명 탭 + 카드 화면 Tailwind 이전** `docs/specs/CD-1a-card-level-view.md` (APPROVED 11-29, /pr-review 중) · 브랜치 `feature/CD-1a-card-level-view` · 로드맵 CD-1a 11/30~12/02

## 진행

- ✅ AC1~AC11 구현·검증 (1d159d1, 8a46fd0), contract-checker 0건, verify all 통과
- ✅ reviewer 반드시 수정 0. 권장 4건 모두 반영하기로(사용자): ① 상세 h2 `SECTION_TITLE` text-xl→text-lg, StarRating 별 버튼 text-xl→text-lg ② 헤더 `justify-items-start` 제거·글쓰기 버튼 mt-3 ③ `frontend/CLAUDE.md` BaseTabs `#trigger` 슬롯 문서화 — ①②③ 미커밋(verify fe 통과)
- 🔨 ④ 스크린샷 5장 재촬영(vite preview 빌드본, DevTools 없음) + 로그인 리뷰 폼 다크 확인(로컬 테스트 회원 cd1a-ui@example.com) — ui-verifier 진행 중

## 바로 다음 할 일

1. ui-verifier 결과 확인 → `docs/산출물/screens/CD-1a-*.png` 5장 덮어쓴 것 직접 열어 확인 → `fix(CD-1a): 제목·별 크기와 헤더 버튼 폭 되돌리기, BaseTabs 슬롯 문서 (reviewer)` 커밋 + 스크린샷 `docs(CD-1a): ...` 커밋 → push
2. `node scripts/pr-screens.mjs CD-1a` 출력으로 `.harness/pr-CD-1a.md` 작성(Roadmap: CD-1a, 공통 코드 변경 @whans1996), `node scripts/roadmap.mjs --check-body .harness/pr-CD-1a.md` → 사용자 확인 후 `gh pr create --base develop`
3. Codex 루프 (`node scripts/codex-review.mjs <PR> --request --wait --status` background)
4. 띄운 서버(BE bootRun, FE vite preview :5173) 끄기

## 막힌 점 / 결정 필요
- 없음. #205 카드 숨김 확인 흡수는 CD-1b spec 때 A와 합의. GMS 키 만료 12/09 18:00

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다.**
- K-2(A, 12/03~)가 ConceptListView·ConceptFilterBar를 고치므로 CD-1a는 12/02까지 머지
- PR "공통 코드 변경": BaseTabs `#trigger` 슬롯, concept 컴포넌트·화면 전체, tailwindMigration.spec.js, CODEOWNERS, 로드맵(A 영역 파일) (@whans1996)
