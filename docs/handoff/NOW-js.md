# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-14 17:51 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-flow-check

## 현재 기능

**ST-1 B 흐름 점검·FE 수정** · 브랜치 `feature/ST-1-b-flow-check` (develop 8ef8c399에서) · spec 없음, 로드맵 ST-1 (12/15~12/20) · Opus/medium · `/pr-review` 진행 중

## 진행
- ✅ B 흐름 Playwright 점검(로컬 mock, qa1·qa2-1214@example.com, 1280·375): 콘솔 에러·4xx/5xx 없음
- ✅ 7262799a 카드 요약 백틱 → `components/concept/InlineMarkdown.js` (8곳), e32c42d6 팔로워 0명 POPULAR 이유 숨김(`PersonRow.vue`)·첨부 카드 검색 0.3초 자동(`AttachmentPicker.vue`)
- ✅ reviewer: 반드시 수정 없음. 권장 2건 반영(미커밋): `AttachmentPicker.vue` 주석(빈 칸 Enter·찾기는 10개 둘러보기 유지) + 테스트 `AttachmentPicker.spec.js` "ST-1 (U10) 빈 칸에서 찾기…", `ConceptCheckQuiz.spec.js`·`ConceptLevelTabs.spec.js` "ST-1 … 백틱" — 31개 통과
- ⏳ verifier `verify.mjs all` 실행 중. BE 개발 서버는 꺼 둠(Gradle 겹침 방지), FE dev 서버는 켜져 있음
- PR 설명 초안 `.harness/pr-ST-1-b-flow.md` (`Roadmap: ST-1 (일부)` 검사 통과, `SCREENS` 자리 채우기 남음)

## 바로 다음 할 일
1. verifier 통과 확인 → 권장 반영 커밋 `test(ST-1): 요약 백틱·빈 칸 찾기 테스트 보강 (리뷰 권장)`
2. BE `bootRun --args='--spring.profiles.active=local'` 다시 켜고 스크린샷: `docs/산출물/screens/SC-09-list-{desktop,mobile}.png` 교체, `ST-1-SC-15-attach-{desktop,mobile}.png` 새로 → 커밋·push → `node scripts/pr-screens.mjs SC-09-list ST-1-SC-15` 출력으로 PR 본문 `SCREENS` 교체
3. 사용자 확인 뒤 `gh pr create --base develop --title "fix(ST-1): 카드 요약 백틱·추천 이유·첨부 검색 (B 흐름 점검)" --body-file .harness/pr-ST-1-b-flow.md` → Codex 루프
4. 그다음 관리자 흐름(신고 대기열) 점검: 사람이 헤드 있는 창에서 로컬 관리자 로그인

## 막힌 점 / 결정 필요
- 없음. A에게 전할 것(PR 본문에 적음): 챌린지 상세 이미지 없는 자리 빈칸처럼 보임. 관리자 비밀번호 교체·노출 초대 코드 취소

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만. Gradle 한 번에 하나. stash pop 금지
- 커밋·push·`verify.mjs harness`는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
- `.env`는 사람이 직접 편집 (`~/.vibenote/.env`, `OPENAI_API_KEY`). 로컬 `LLM_PROVIDER`는 mock 유지
