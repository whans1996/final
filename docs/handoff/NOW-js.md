# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-15 11:49 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-now-sync

## 현재 기능

**ST-1 안정화 B 몫** · 브랜치 `feature/ST-1-b-now-sync` (NOW 정리용 docs 브랜치) · 로드맵 ST-1 (12/15~12/20) · Opus/medium · O-1b(A, 12/18~12/20) 대기

## 진행
- ✅ PR #509·#513 12-15 머지. 관리자 글 신고 대기열 로컬 점검 통과
- ✅ PR #514 B 화면 다듬기 12-15 11:43 머지: `CommentItem` 머리 줄 버튼 640px 미만 44px · `UserProfileView` 학습 통계 → `FactLine`(+항목 `attrs`, 공통) · `PersonRow` 팔로우 secondary/팔로잉 ghost · `PostDetailView` POST_404 링크 중복 제거 · 06 SC-15·SC-18·SC-38 문구·스크린샷
- ✅ #508·#511·#512(A) 공통 파일 멘션 확인: 받는 쪽 할 일 없음 (develop에 반영됨)
- B 영역 열린 이슈 없음. 지금 B 할 일 없음 (O-1b 배포 대기)

## 바로 다음 할 일
1. 이 브랜치 push → PR(`docs(ST-1): NOW — #514 머지 반영`, `Roadmap: ST-1`) → CI·Codex 뒤 머지
2. A의 O-1b 최종 배포(12/18~12/20)가 끝나면 배포 주소에서 B 화면 점검: 비회원·회원 × 1280·375, 콘솔 에러·실패 요청·가로 넘침 (12-15 로컬 30개 점검과 같은 목록)
3. 12/21 REL-1: 리허설 2회 · 보고서 · 발표 자료 · 제출 zip

## 막힌 점 / 결정 필요
- 없음

## 주의
- **최종 산출물(발표 자료·최종 스크린샷)은 A·B 작업과 FE 수정이 모두 끝난 뒤에** (12-15 사용자). 06 옛 SC-18 스크린샷(타일)도 그때
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지, **GMS 키는 시연 때만**. Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`. `.env`는 사람이 직접 편집. 로컬 BE `SAMPLE_ANALYSIS_IDS=11`, LLM mock
