# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-15 11:05 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-ui-polish

## 현재 기능

**ST-1 B 화면 다듬기** · 브랜치 `feature/ST-1-b-ui-polish` (develop c35e773c에서, push 전) · spec 없음, 로드맵 ST-1 (12/15~12/20) · Opus/medium · `/pr-review` 진행 중

## 진행
- ✅ PR #509·#513 12-15 머지. 관리자 글 신고 대기열 로컬 점검 통과 (cc5e983a 기록)
- ✅ B 화면 30개 재점검(비회원·회원 × 1280·375): 콘솔 에러·실패 요청·가로 넘침·깨진 이미지 0건
- ✅ 9b797e65 고침 4건 (verify fe 통과): `CommentItem` 머리 줄 글자 버튼 640px 미만 44px(`min-h-11 min-w-11 sm:min-h-0 sm:min-w-0`) · `UserProfileView` 학습 통계 타일 3개 → `FactLine`(+`FactLine` 항목 `attrs`, 공통) · `PersonRow` 팔로우 secondary/팔로잉 ghost · `PostDetailView` POST_404 "목록으로" 중복 제거
- ✅ a189ebe2 06 SC-15·SC-18·SC-38 문구와 `ST-1-SC-15-comments-*`·`ST-1-SC-18-profile-*`·`ST-1-SC-38-people-*` 스크린샷
- PR 본문 `.harness/pr-ST-1-b-ui-polish.md` 작성 (스크린샷 자리 `SCREENS`는 push 뒤 `node scripts/pr-screens.mjs ST-1-SC-15-comments ST-1-SC-18-profile ST-1-SC-38-people`로 채움). reviewer 에이전트 결과 대기

## 바로 다음 할 일
1. reviewer "반드시 수정" 반영 → 체크리스트 칸 갱신
2. push → `SCREENS` 채우기 → 사용자 확인 뒤 `gh pr create --base develop --title "fix(ST-1): B 화면 다듬기 — 댓글 버튼 터치·프로필 통계 한 줄·행 팔로우 버튼·지운 글 링크" --body-file .harness/pr-ST-1-b-ui-polish.md` → `node scripts/codex-review.mjs <PR> --request --wait --status`
3. O-1b 뒤 배포 주소 B 화면 확인 → 12/21 REL-1

## 막힌 점 / 결정 필요
- 없음. 공통 `FactLine.vue`·`UserProfileView.vue` 변경은 PR 본문에서 @whans1996 멘션

## 주의
- **최종 산출물(발표 자료·최종 스크린샷)은 A·B 작업과 FE 수정이 모두 끝난 뒤에** (12-15 사용자). 06 옛 SC-18 스크린샷(타일)도 그때
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지, **GMS 키는 시연 때만**. Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`. `.env`는 사람이 직접 편집. 로컬 BE `SAMPLE_ANALYSIS_IDS=11`, LLM mock
