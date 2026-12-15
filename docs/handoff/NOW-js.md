# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-15 14:41 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/ST-1-b-now-o1b-wait

## 현재 기능

**ST-1 안정화 B 몫 · O-1b 새 배포 대기** · 브랜치 `feature/ST-1-b-now-o1b-wait` (NOW만) · 로드맵 ST-1 (12/15~12/20) · Opus/medium · O-1b(A, 12/18~12/20) 뒤 배포 점검

## 진행
- ✅ PR #509·#513·#514·#515·#516 12-15 머지 (B 화면 다듬기, 관리자 신고 대기열 점검, NOW 정리, 03 ERD 머리말 V68·테이블 62개)
- ✅ 배포 주소 재확인(12-15 14:40): `/api/concepts?size=1` total 220 → 아직 `deploy-1211`, 12-14 #504에서 이미 점검한 빌드라 재점검 불필요
- B 영역 열린 이슈 없음, 열린 PR 없음. A는 ST-1 A 몫 시작 전, O-1b 12/18~12/20
- 지금 B가 할 일 없음 (대기)

## 바로 다음 할 일
1. 이 브랜치(NOW·작업로그만) PR → CI·Codex 뒤 머지. PR 본문 `Roadmap: ST-1`
2. O-1b 새 배포 확인: `curl -s 'https://waycode-app.duckdns.org/api/concepts?size=1' | grep -o '"total":[0-9]*'`가 240이면 새 배포. 그 뒤 B 화면 점검: `node scripts/ui-check.mjs <경로…> --base https://waycode-app.duckdns.org --mobile [--storage <쿠키>]`, #504 표의 화면 + 12-14 로컬 30개 목록. 로그인은 사람이 헤드 있는 창에서
3. 12/21 REL-1: 리허설 2회 · 보고서 · 발표 자료 · 제출 zip

## 막힌 점 / 결정 필요
- O-1b(A) 새 배포 대기. 사람 결정 필요한 것 없음

## 주의
- **최종 산출물(발표 자료·최종 스크린샷)은 A·B 작업과 FE 수정이 모두 끝난 뒤에** (12-15 사용자). 06 옛 SC-18 스크린샷(타일)도 그때
- `docs/진행현황.md`의 "V66·테이블 61개"는 주간 `/progress`가 맞춘다
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지, **GMS 키는 시연 때만**. Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`. `.env`는 사람이 직접 편집. 로컬 BE `SAMPLE_ANALYSIS_IDS=11`, LLM mock
