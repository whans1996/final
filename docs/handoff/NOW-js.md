# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 21:51 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-deliverables-b

## 현재 기능

**ST-1 일부: B 산출물(03·06·09) 미리 점검** · spec 없음(로드맵 ST-1 12/15~ 앞당김) · 브랜치 `feature/ST-1-deliverables-b` · **PR #290 머지 대기** (`Roadmap: ST-1 (일부)`, Codex ✅ 7128f0f 문서만, reviewer 지적 0, verify all 통과)

## 진행

- ✅ 03 ERD: 마이그레이션 V1~V19 테이블 31개·컬럼 대조(created_at·updated_at 생략 규칙 외 차이 0), V19 이력 행·빠진 컬럼 3개 추가 `38849e7`
- ✅ 06 화면 설계서: 라우트 전체와 화면 목록 대조, SC-18 팔로우 목록 라우트·API, 404·/dev/components 메모, 작성 상태 줄 `38849e7`
- ⏸️ 09 데이터셋: 11-30 DS-09까지 최신. DS-05 절은 A의 PR #289(K-3c)가 고치는 중이라 이번에 건드리지 않음

## 바로 다음 할 일

1. CI 초록 확인 → 사람이 GitHub에서 PR #290 머지 → `/clear` → `/pickup`
2. PR #289 머지 뒤 09 DS-05·머리말 상태 줄(🟡 계획 확정 11-17) 다시 대조 → ST-1 때
3. #267: PR #270 머지됨, dh-home 확인 댓글 오면 닫기
4. 12/03 A→B K-3c 플래그 목록 받으면 SF-1(12/04~05, Sonnet/medium)
5. 확인할 일: js-ssafy(Windows)에서 `node data/demo/team-repo/build.mjs --out <빈 폴더>` HEAD가 `360a76b`인지

## 막힌 점 / 결정 필요
- `origin/feature/issue-241-fe-deps-check`(11/27)는 NOW·작업로그 커밋만 있고 구현 없음. #241(하네스) 이어 갈지 정리할지 사람이 정한다

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**
- pre-push 전체 FE 테스트에서 `QuizView.spec.js` "AC6 … 색종이"(A 영역)가 부하 때 1회 실패한 적 있음 (flaky)
