# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 16:13 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/DS-09-demo-data

## 현재 기능

**DS-09 데모 데이터** (시연용 소형 팀 저장소 + 데모 회원·활동) · spec `docs/specs/DS-09-demo-data.md` APPROVED (11-30) · 브랜치 `feature/DS-09-demo-data` · 로드맵 12/01~12/06 (12/04~05는 SF-1)

## 진행

- ✅ AC1~AC15 구현·검증 (verify all 통과, `build.test.mjs` 12개, `DemoDataTest` 8개, AC6 수동 → #283)
- 🔨 `/pr-review` 중 (11-30): reviewer 반드시 수정 0, 권장 7건 반영(커밋 전)
  - `build.mjs` 옆 임시 폴더 빌드 후 rename·`git am` 안내 통일, `build.test.mjs` AC14 DS-02 하위 eval·AC1 실패 시 폴더 없음 → 13개
  - `DemoDataTest` AC7을 둘로 나눔(공용 DB 검사 assumeTrue) → 9개. README 3·4절, SQL 주석, spec 4절, 09-데이터셋 개수
- PR 설명 `.harness/pr-DS-09.md` 작성 (`--check-body` ✅)

## 바로 다음 할 일

1. verifier `verify.mjs be --fix` 결과 확인 (DemoDataTest 9개·spotless) → `fix(DS-09): reviewer 권장 반영 …` 커밋
2. 사용자 확인 후 `git push -u origin feature/DS-09-demo-data` → `gh pr create --base develop --title "feat(DS-09): 시연용 소형 팀 저장소와 demo 프로필 데모 회원·활동 시드" --body-file .harness/pr-DS-09.md`
3. `gh pr checks`, Codex 루프(`codex-review.mjs <PR> --request --wait --status` 백그라운드) → COMPLETE 뒤 완료 표시(spec DONE, 로드맵·04·05 DS-09 행)

## 막힌 점 / 결정 필요
- 없음

## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. DS-09에 eval 저장소 코드를 쓰지 않는다 (AC14)
- 공개 GitHub 저장소 생성·push는 사람이 한다. Windows(js-ssafy)에서 v1 HEAD `360a76b` 재현 확인은 PR 본문 확인할 일
