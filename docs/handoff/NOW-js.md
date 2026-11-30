# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 15:29 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/DS-09-demo-data

## 현재 기능

**DS-09 데모 데이터** (시연용 소형 팀 저장소 + 데모 회원·활동) · spec `docs/specs/DS-09-demo-data.md` APPROVED (11-30) · 브랜치 `feature/DS-09-demo-data` · 로드맵 12/01~12/06 (12/04~05는 SF-1)

## 진행

- ✅ AC1~AC5·AC14(저장소 부분): `data/demo/team-repo/build.mjs` + `steps/`(v1 8커밋 `01-`~`08-`, v2 `v2-refresh-token`) + `build.test.mjs` 11개 통과 (`node --test "data/demo/team-repo/*.test.mjs"`)
- v1 42파일·44KB. 데모 앱 v1·v2 BE 컴파일, v2 bootRun 스모크(가입 201·중복 409·회전된 리프레시 재사용 401), FE vite build 확인
- 작성자(= 2.2 데모 계정): `민준_백엔드` minjun@example.com(인증·config, 팀 OWNER) · `서연_스터디` seoyeon@example.com(study) · `지호_프론트` jiho@example.com(frontend)
- 스모크에서 `/error` 미허용으로 모든 예외가 401이 되던 버그를 잡아 02·03·08 SecurityConfig에 `/error` 허용 추가

## 바로 다음 할 일

1. AC7: `backend/src/main/resources/application-demo.yml`(`spring.flyway.locations: classpath:db/migration,classpath:db/demo`) + `backend/src/test/java/com/vibenote/demo/DemoDataTest`(같은 컨테이너 별도 DB에 Flyway 직접 적용, `AC7_…` red 먼저)
2. AC8·AC9: `db/demo/R__seed_demo_data.sql` 회원 8명(위 3명 + `새싹개발자` BEGINNER + 커뮤니티 3 + 운영자 1, BEGINNER 3·JUNIOR 3·SENIOR 2), BCrypt 해시만. 이때 build.test.mjs에 "작성자 이메일이 SQL에 있다" 검사 추가 (AC4 연결)
3. AC10~AC12 찜·리뷰·피드·게시판·챌린지·팀 → AC13 → AC6 수동 분석 → AC15 README·09-데이터셋·datasets.json

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. DS-09에 eval 저장소 코드를 쓰지 않는다 (AC14)
- `application-demo.yml`·`db/demo`는 공통이라 구현 PR에서 A @멘션
- 공개 GitHub 저장소 생성·push는 사람이 한다
- 미머지 원격 브랜치 `feature/issue-241-fe-deps-check`(harness, NOW 문서 커밋 1개) 남아 있음
