# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 15:58 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/DS-09-demo-data

## 현재 기능

**DS-09 데모 데이터** (시연용 소형 팀 저장소 + 데모 회원·활동) · spec `docs/specs/DS-09-demo-data.md` APPROVED (11-30) · 브랜치 `feature/DS-09-demo-data` · 로드맵 12/01~12/06 (12/04~05는 SF-1)

## 진행

- ✅ AC1~AC5·AC14: `data/demo/team-repo/build.mjs` + `steps/` + `build.test.mjs` 12개 통과
- ✅ AC7~AC13: `application-demo.yml` + `db/demo/R__seed_demo_data.sql` + `DemoDataTest` 8개, BE 전체 통과
- ✅ AC6 수동(11-30, 8081 mock 서버): v1 ZIP DONE, 인덱스 38·`dropped_files` 0, 선별 30(FE 13·BE 17)에 `LoginView.vue`·`JwtTokenProvider`·`SecurityConfig` 있음. `JwtAuthenticationFilter`·`StudyMateApplication`은 빠짐 → F-26a 선별기가 `*Filter.java`를 OTHER로 봄 → #283(A, F-26b 흡수 제안), 저장소는 그대로 (결정로그 11-30, spec AC6 문구)
- ✅ AC15: `data/demo/README.md`(빌드 → GitHub v1 push → `local,demo`·O-1 → 계정 표 → v2 `git am`·push → ZIP 대체), 09-데이터셋 DS-09 절, `datasets.json` DS-09 행

## 바로 다음 할 일

1. `/clear` → 새 세션에서 `/pr-review` (Opus/high). PR 본문: AC6 결과(위 수치), `node --test "data/demo/team-repo/*.test.mjs"` 12개 결과, `Roadmap: DS-09`, 공통 파일(`application-demo.yml`·`db/demo`·CODEOWNERS 데모 줄) @whans1996 멘션, 관련 이슈 #283(닫지 않음)
2. 완료 표시 커밋 때 로드맵·WBS(04)·간트(05) DS-09 행을 머지일로

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. DS-09에 eval 저장소 코드를 쓰지 않는다 (AC14)
- 공개 GitHub 저장소 생성·push는 사람이 한다
- 8080에 11/29부터 떠 있는 BE(프로필·LLM 공급자 모름)는 건드리지 않았다
