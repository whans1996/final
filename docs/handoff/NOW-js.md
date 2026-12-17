# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-17 09:32 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-screens-nu1

## 현재 기능

**ST-1 안정화 B 몫 · 06 최종 화면 재촬영·03 ERD 전체 그림** · 브랜치 `feature/ST-1-b-screens-nu1` · 로드맵 ST-1 (12/15~12/20) · Opus/medium

## 진행
- ✅ 12-16 NU-1 뒤 B 화면 동작 점검(로컬): 렌더 36·동작 15·모바일 4 모두 통과. 원래 있던 문제 1건(모바일 `scroll-padding-bottom` 없음 → 포커스 이동 때 하단 탭에 가림)은 A에게 NU-2에 넣어 달라고 전달(메시지 초안)
- ✅ 12-17 사용자 결정: **FE가 끝났다고 보고 ST-1 시작** (NU-2·AX-1이 뒤에 화면을 바꾸면 그 화면만 다시 찍는다)
- ✅ 06 최종 화면: 화면별 절 맨 위 `final-SC-xx-*-{desktop,mobile}.png` 52절 104장, SC-30·32·42 절 추가, 머리말 갱신 (커밋 3350f20e)
  - 촬영 환경: Docker MySQL `waycode-shots-mysql`(127.0.0.1:3307, DB `vibenote_shots`, 사용자 shots/shots-local) + BE `local,demo` + `--app.admin.bootstrap-email=challenge@example.com --app.samples.analysis-ids=1`. sprout가 studymate v1 ZIP 분석 1번(mock)·퀴즈 1회·팀 공유·공개·공유 링크
  - 스크립트는 세션 scratchpad(`shoot.mjs`)라 없어질 수 있다. Vue devtools 겹침(`#__vue-devtools-container__`, `#vue-inspector-container`)은 숨겨서 찍었다

- ✅ 03 ERD 전체 관계도 `docs/산출물/diagrams/erd.png` (사용자 결정: 스크립트 자동). 촬영용 DB(V68, 62표)에서 SchemaSpy `-norows -noimplied -vizjs` → compact SVG → Playwright 3590×5550 PNG. 다시 만드는 명령은 03 머리말 4줄째

## 바로 다음 할 일
1. PR 열기(`Roadmap: ST-1`, 사용자 확인 뒤) → CI·Codex 뒤 머지
2. NU-2·AX-1이 머지되면 바뀐 화면(SC-05·07·04·08·랜딩)만 같은 방식으로 다시 찍기, 03 ERD V69 반영(그림은 03 머리말 명령으로 다시 생성)
3. O-1b 새 배포(`/api/concepts?size=1` total 240) 뒤 배포 주소 B 화면 점검 → 12/21 REL-1

## 막힌 점 / 결정 필요
- 없음

## 주의
- 개발용 BE(8080)는 지금 demo DB로 떠 있다. 개발 DB로 돌리려면 BE를 끄고 `./gradlew bootRun --args='--spring.profiles.active=local'`. 촬영이 다 끝나면 `docker rm -f waycode-shots-mysql`
- 이 PC MySQL에는 `vibenote\_%` GRANT가 없다 (root 비밀번호 모름) → 새 DB가 필요하면 Docker MySQL을 쓴다
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지, **GMS 키는 시연 때만**. Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`. `.env`는 사람이 직접 편집. LLM mock
