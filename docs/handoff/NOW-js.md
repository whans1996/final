# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-11-30 15:45 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/DS-09-demo-data

## 현재 기능

**DS-09 데모 데이터** (시연용 소형 팀 저장소 + 데모 회원·활동) · spec `docs/specs/DS-09-demo-data.md` APPROVED (11-30) · 브랜치 `feature/DS-09-demo-data` · 로드맵 12/01~12/06 (12/04~05는 SF-1)

## 진행

- ✅ AC1~AC5·AC14(저장소): `data/demo/team-repo/build.mjs` + `steps/` + `build.test.mjs` 12개 통과 (AC4 작성자 ↔ 데모 SQL 연결 검사 추가)
- ✅ AC7~AC13: `application-demo.yml`(Flyway `db/migration,db/demo`) + `db/demo/R__seed_demo_data.sql` + `DemoDataTest` 8개 통과, BE 전체 통과
  - 회원 8명(새싹개발자 B·민준_백엔드 S·서연_스터디 J·지호_프론트 J·코딩하는곰 B·뷰린이 B·스프링러버 J·챌린지매니저 S), 공개 비밀번호 `VibeDemo2026!`(SQL엔 BCrypt만)
  - 찜 20·리뷰 12(카드 7장), 글 9(게시판별 3)·댓글 18, 챌린지 2(11월 QUIZ 끝남, 12/01~12/31 REVIEW)·참여 7(progress 0), 팀 스터디메이트(초대 코드 STUDYM8T)
  - 이름 → id는 NOT NULL 임시 테이블로 풀어 없는 카드·회원 이름이면 실패(게시글 첨부는 CHECK)
  - 테스트 DB는 같은 컨테이너의 `vibenote_demo` (`spring.datasource.hikari.jdbc-url`로 가리킴)

## 바로 다음 할 일

1. AC6 수동: `node data/demo/team-repo/build.mjs --out <빈 폴더>` → v1 트리 ZIP → mock 프로필 로컬 서버 `POST /api/analyses` ZIP 업로드 → DONE·`dropped_files` 0·선별 파일에 JWT 필터·로그인 Vue 있는지 기록 (PR 본문용)
2. AC15: `data/demo/README.md`(빌드 → 공개 GitHub v1 push → `local,demo` 기동·O-1 Compose → 계정 표·공개 비밀번호 → v2 `git am`·push → ZIP v2 대체), `docs/산출물/09-데이터셋.md` DS-09 절, `data/datasets.json` DS-09 행(규모·형식·수집 일자 11-30)
3. `/pr-review` (A @멘션: 공통 파일 `application-demo.yml`·`db/demo`)

## 막힌 점 / 결정 필요
- 없음
## 주의

- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. DS-09에 eval 저장소 코드를 쓰지 않는다 (AC14)
- 공통 파일(`application-demo.yml`·`db/demo`·CODEOWNERS 데모 줄)이라 PR에서 A @멘션. T-1이 팀 스키마를 바꾸면 `DemoDataTest`가 알린다
- 공개 GitHub 저장소 생성·push는 사람이 한다
