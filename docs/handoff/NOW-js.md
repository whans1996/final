# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-03 19:50 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/SF-2-seed-review-batch2

## 현재 기능

**SF-2 시드 2차 플래그 확인·이해도 표본** · 브랜치 `feature/SF-2-seed-review-batch2` · spec `docs/specs/SF-2-seed-review-batch2.md` APPROVED · 로드맵 SF-2 12/10~12/11 (12/03 일찍 시작, 끝나면 로드맵 실제 날짜로)
## 진행
- ✅ AC1·AC2 부록 A 머리: 200장·플래그 28, 표본 50, 확인 대상 72장
- ✅ SF-1 이어 쓰기 (사용자 선택): A-1 ① 18문장 · A-2 gpt 4장 · 부록 B 표본 19장
- ✅ AC3 작업표 41장 `.harness/sf2/` (커밋 안 함, Sonnet 에이전트 8개). 순서표·먼저 볼 것 21곳·결정 필요는 `.harness/sf2/README.md`, 묶음 요약 `.harness/sf2/_summaries/`
- AI 제안: SF-1 ✕ 4장 모두 풀림(dns·filter-interceptor·composables △, n-plus-one ○). ② 183문장 중 못 찾음 7·틀린 듯 0
- 🔨 B 판정 1단계(SF-1 ✕ 4장): ✅ cs/dns (f5f85c0) · ✅ web/filter-interceptor (a656512) · ✅ mybatis/n-plus-one ○ (2a74ea3) · ✅ vue/composables △→○ (1a88005). **1단계 끝 (SF-1 ✕ 4장 모두 풀림)**. 2단계 ③ 직접 읽기: ✅ react/lifting-state-up 고침 (92ffd02, AI 추천안). ✅ cs/utf8-unicode 고침 (ef068f4). ✅ java/switch-expression-instanceof 고침 (172acda). **2단계 끝**. 3단계 ②: ✅ security/refresh-token (17af1c5). ✅ cs/uri-url (4e21e6e). ✅ tooling/eslint (099dbec). ✅ cs/process-thread (c766b03, AI 추천안, A `join()` 확인 대기 → 미확인). ✅ security/authorize-http-requests (d75523c, A 미확인). ✅ database/subquery (b1e3266, A 미확인). ✅ database 3장 (26667fa, A 미확인). **3단계 끝** (고친 카드 16 = seed-check 낡음 16). 4단계 표본: ✅ problem-detail·websocket (0250fe7). ✅ conditional-rendering·use-reducer·declaration-files (c2b20fc, tsc·seed-check 통과). ✅ lambda·transactional·text-block-var (ca44232). ✅ v-html-sanitize·lazy-route·association-collection (5a8652c). ✅ junit5·ts-functions·graphql-controller·vite-dev-proxy (c77fd7c). 10장 남음, charset-collation·map-set·template-literals·use-ref·lazy-suspense 판정 물어 둠. C-1 수는 `.harness/sf2/_c1.md`에 누적
## 바로 다음 할 일
1. B 판정 이어서 (4단계 표본 10장): database/charset-collation·javascript/map-set·javascript/template-literals(summary 문자열·senior 캐시 이유)·react/use-ref(senior 인과)·react/lazy-suspense → 마지막 5장(authentication-principal·es-modules·gradle-dependencies·request-binding ○·provide-inject ○) → `node scripts/seed-check.mjs --be`(xml·java 예제 바뀜) → C-1 표(`.harness/sf2/_c1.md`) → C-3·09 DS-05·DS-01 등록. seed-check는 예제 블록을 따로 컴파일하고 example은 60줄 권장
2. 판정대로 카드 고치기 → spec 부록 A-2·A-3·B·C-1·C-2 채우기
3. `node scripts/seed-build.mjs` → `node scripts/seed-build.mjs --check`·`node scripts/seed-check.mjs --be`·`SeedConceptsTest` (AC9), 낡음 수 대조 (AC10)
## 막힌 점 / 결정 필요
- DS-01 등록(사용자 추천안 (a)): PR 마무리 때 `data/datasets.json` DS-01에 Oracle Java 튜토리얼(docs.oracle.com/javase/tutorial, 링크만)·Spring for GraphQL(docs.spring.io/spring-graphql) 추가 + 09 산출물
- spring/graphql-controller reference(spring-graphql)가 DS-01 목록 밖, cs/process-thread reference(javase/tutorial)가 DS-01 경로와 다름 → DS-01 등록 또는 reference 교체(A) 정하기
## 주의
- `seedSource -Pjudge=none`을 MySQL 저장본 없이 돌리면 `data/seed/source-check.json` database 14장이 403으로 덮어써진다 → `git checkout data/seed/source-check.json`
- `.harness/sf2/`는 다른 PC에 없다 (커밋 안 함). 이 PC(js-home)에서 이어 간다
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출 금지. Gradle 한 번에 하나. stash pop 금지
- PR 본문 @whans1996 멘션(시드 원본 A 영역), `Roadmap: SF-2`
