# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-05 21:12 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/WP-12a-common-parts

## 현재 기능

**WP-12a 공통 부품·확인창·떠나기 경고** · spec `docs/specs/WP-12a-common-parts.md` **APPROVED** (12-05 김준섭) · 로드맵 12/05~12/07, B→A 넘겨주기 12/07 · Opus/high
(12-05 WP-12를 WP-12a/WP-12b로 나눔, 기획서 7.8절 37. UV-1은 PR #388 머지 완료. EV-3는 `feature/EV-3-v3-eval`에 AC1~AC3, AC4는 12/14 동결 뒤)

## 진행
- ✅ `/spec WP-12` 질문 4개 결정(모두 추천안): 둘로 나눔, U19 분석 탭은 WP-5·U20 퀴즈는 WP-7로, 랜딩 자동 투어는 WP-12b 필수, U7 문의는 커뮤니티 글쓰기
- ✅ spec 초안 AC1~AC24 (필수 22, 나중 2: AC23 칩·메뉴 선, AC24 N16)
- ✅ 승인 커밋 `docs(WP-12a): spec 승인`: spec, 로드맵(WP-12a/12b 행, WP-5·WP-7에 U19·U20, 12/07 B→A 넘겨주기), WBS·간트, 기획서 4절·7.8절 37, 결정로그, WP-1 spec R11 줄

## 바로 다음 할 일
1. A에게 U19 분석 탭→WP-5·U20 퀴즈→WP-7 넘김을 알린다 (#368 댓글에 적어 둠, 사람이 Mattermost로도)
2. 그 외 없음
3. `/clear` → `/implement WP-12a` (브랜치 `feature/WP-12a-common-parts`): AC21 `src/__tests__/uiBans.spec.js`(소스 검사)와 AC19 `BaseButton` 스피너 제거부터 red → green

## 막힌 점 / 결정 필요
- 없음

## 주의
- push: 이 맥에서 NOW가 바뀐 push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())") git push` (하네스 레인 테스트가 /var → /private/var 링크로 실패)
- verify all: BE `ProdProfileApiTest` AC2가 이 PC에서만 실패 (`~/.vibenote/.env`의 ADMIN_BOOTSTRAP_EMAIL). A 테스트의 환경 의존
- WP-12a PR 본문: `Roadmap: WP-12a`, `Closes #385`, 공통·A 파일(`AnalysisChangesTab`·`ChallengeJoinPanel`·`AdminChallengeListView`·`BaseTabs`) @whans1996 멘션
- EV-3: NOW·작업로그·PR·커밋에 eval 라벨 내용을 적지 않는다
