# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-23 05:17 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-16-retro-ui

## 현재 기능

**UX-16 새 UI 구현: 12-23 시안 그대로 다시 만들기** · 브랜치 `feature/UX-16-retro-ui` (**로컬에만**, push·PR·머지는 팀원과 상의 뒤) · 조율 #618
- 시안: https://claude.ai/artifact/QxeMVkNnwb73sT8wNZFKs8#page-dcb81aee8d83
- 바꾸기 전 상태 저장: 로컬 브랜치 `keep/UX-16-before-mockup-rebuild`

## 진행
- ✅ 전 화면 이식·용어 표·사용자 화면 점검·팀원 시안 수정·#618 A 항목·시연 장면 계획(#618 댓글)
- ✅ 옛 분석 화면·테스트 삭제, 빠졌던 기능을 "관리" 화면·접힌 칸으로 다시 연결, 375px 점검 반영
- ✅ **다크 모드는 빼고 밝게만** (12-23 사용자 결정. spec AC2·AC8, 결정로그, 보존 목록 B15 반영)
- ✅ lint·build·화면 테스트 4210개, 시연 `--ci` 6장면, 자동 시연 4:00 (mock). 하네스 실패 4개는 안 바꾼 레인 테스트
- ⚠️ 화면 테스트 상당수가 앱에서 더는 열리지 않는 옛 화면을 검사한다. 새 `design/screens/` 테스트는 거의 없다
- ⬜ 확인 못 한 것: 배포 사이트·실제 LLM, `verify.mjs fe`

## 바로 다음 할 일
1. 팀원과 상의: 다크 모드를 뺀 것 확인받기(#618 "다크 확인"), 팀 지도 겹쳐 보기(`TeamMapOverlay`)를 되살릴지
2. 상의 뒤 `git merge origin/develop` → PR (`Roadmap: UX-16`, @whans1996. 공통·A 파일: `scripts/lib/demo/`·`scripts/test/demo-human.test.mjs`·CODEOWNERS, 새 "관리" 주소 `router/routes/manage.js`)
3. PR #625(AS-1)가 머지되면 실행·배포 구성, DB 표 항목을 새 화면에 옮김
4. 화면 설계서 재촬영, 로드맵·WBS·간트, spec·결정로그 갱신

## 막힌 점 / 결정 필요
- 위 1번
