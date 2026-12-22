# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-22 22:47 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/UX-16-retro-ui

## 현재 기능

**UX-16 레트로 새 UI 구현** · 브랜치 `feature/UX-16-retro-ui` (**로컬에만**, push·PR·머지 금지) · spec `docs/specs/UX-16-retro-ui.md` · 조율 #618

## 진행
- ✅ 1차: 레트로 모양(`main.css` 맨 아래), 랜딩 샘플 두 절 → `/samples`, 랜딩 직선 길, 시연 장면 1
- ✅ 2차(12-22 사용자 지적, spec AC7~AC9): 멈춤 버튼 제거(계속 반복), 테마 버튼 맨 아래, 테두리·그림자·간격 통일, 관리자 표 테두리·로그인 패널 글자·가입 길잡이 겹침·다크 히어로 수정
- ✅ `verify.mjs fe` 통과, 시연 6장면 통과, 1440·375·다크 캡처 확인
- ❔ 하네스 테스트의 레인 관련 실패(`scripts/test/lanes*.test.mjs`)는 이번에 안 고친 파일 (develop에서도 그런지 미확인)

## 바로 다음 할 일
1. 사용자와 로컬 화면을 하나씩 보며 고치기 (`localhost:5173`, BE는 `--spring.profiles.active=local,demo`)
2. A 작업이 끝나면 둘이 확인 → `git merge origin/develop` → 시연 6장면 다시 → push·PR(`Closes #618`, `Roadmap: UX-16`, @whans1996: 장면 1·A 화면 간격 변경)
3. #618이 요청한 시연 장면 계획(번호·시간·누르는 순서)을 12/23 정오까지 정하기

## 막힌 점 / 결정 필요
- DM-1(PR #620, 머지됨)도 `scripts/lib/demo/scenes.mjs`를 고침(다른 줄, 자동 병합됨)
- js-ssafy에만 남은 것(커밋 안 함): `FR-1-ui-mockup-1.html` 점검 반영, 결정로그 7줄, `landing-mockup-1~3.html`
