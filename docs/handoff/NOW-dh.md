# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-24 01:09 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/REL-1-submit-check

## 현재 기능

**GitLab 제출 전 산출물 점검과 마무리 + 집 리허설 (REL-1, 12-24 발표·제출)** · 브랜치 `feature/REL-1-submit-check` (develop 3716146a에서 땀, 12-24 01시. 그 전 브랜치 `feature/REL-1-result-limit-slide`는 PR #635로 머지됨) · @dh-home

## 진행

- [x] 산출물 점검 (12-24 01시): 01~10·`Schema.sql`·발표 자료 모두 있음, 링크 82개·화면 설계서 그림 731개 깨진 것 없음, `export-api-doc.mjs`·`export-schema.mjs` 다시 돌려 변경 없음(API 264, 테이블 77, V94), 추적 파일에 `.env`·키 없음
- [x] 커밋 안 하고 두었던 발표 자료 변경을 커밋: 이어 읽는 대본 `왜이코드-발표-대본-연결판.md`(새 파일), 슬라이드 문구(11장 순서 말하기 → 복습, 13장 남은 것, 15장 옛 데이터, 16장 비율), 19장 답을 지금 규칙(V27)에 맞춤
- [x] PR·이슈 수를 12-24 01:00 기준으로: PR 331 → 342(김동환 218·김준섭 124), 이슈 263/290 → 267/291. 고친 곳 `10-최종보고서.md`(4·24·232·251행), `08-외부API-생성형AI-활용.md` 통계 표, `발표/src/slides.mjs` 13장, 연결판 대본, `docs/점검/2026-12-22-발표수치.md`. HTML·PDF(27쪽)·PPT(27장) 다시 만들고 PPT 글에서 342 확인
- [ ] PR 올리고 CI·Codex 확인 (머지는 사람)
- [ ] **커밋 안 된 `scripts/demo.mjs`·`scripts/present.mjs`·`scripts/test/demo-present.test.mjs`** ("왜이코드 발표 흐름" 세션이 수정을 끝냄, 점검만 할 때 Windows Node 24가 127로 죽는 문제). 어디에 커밋할지 사용자 답을 기다린다. 남아 있는 동안 pre-push가 산출물 PR의 push를 막는다

## 바로 다음 할 일

1. **집 리허설** (교육장 세션에서 넘어옴, 12-24): 이 PC의 `scripts\demo-setup.cmd`는 끝났다(계정·demo.args·아이콘 3개 등록) → 사람이 바탕화면 "시연 녹화" 한 번(면접 답은 마이크로 말하고 PageDown, `시연-예비영상.webm`이 생김, gitignore됨) → "발표"로 통 리허설(T = 시간)
2. 끝나면 터미널의 "⏱ 장면별 시간"을 보고 밀리는 장면이 있으면 `scripts/lib/demo/plan-loop.mjs` LOOP_PLAN 초, `시연-대본.md`, `docs/specs/UX-18-way-map-ui.md` 7절, 연결판 대본을 같이 고친다. 합계 240초 유지(`scripts/test/demo-loop.test.mjs`가 검사)
3. 산출물 PR이 머지되면 **develop → main PR**을 연다 (`main`은 11-17에 멈춰 develop보다 3,648 커밋 뒤, README는 "최종 소스는 main"). 머지는 사람
4. 사람 몫: `10-최종보고서.md` 14행 시연 영상 칸(`[사람]`)과 3행 🟡 상태·제출용 docx/pdf, `09-데이터셋.md` 3행 🟡. 이 PC에는 `gitlab` 원격이 없다(`origin`만): 원격 추가 뒤 직접 push (추적 파일 165MB, 히스토리 약 202MB, 가장 큰 파일 PPT 16.5MB, lab.ssafy.com 한도 미확인, 제출 zip 스크립트 없음)

## 막힌 점 · 주의

- 막힌 점 없음. 머지·재배포·GitLab push는 사람. 시연은 한 번 돌릴 때마다 실제 AI를 한 번 부르고(면접 채점), 시연 계정의 오늘 복습 카드는 넘기지 않으며, 팀원과 같은 시간에 돌리지 않는다
- PR 수는 잴 때마다 는다(문서에 "12-24 01:00 기준"). API는 264개, 분석 정확도 263개는 잰 때의 수, 테스트 수는 7,780. `docs/진행현황.md`는 12-19 갱신 그대로다. PDF·PPT 다시 뽑기: 임시 폴더에 `npm i pptxgenjs pdf-lib jszip` → `build.mjs` → `export.mjs <그 폴더>`
