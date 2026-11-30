# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-11-30 18:57 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/K-3c-seed-batch1

## 현재 기능

**K-3c 시드 1차: 판정 보완 + 145장 수준별 절 + 플래그 목록** · spec `docs/specs/K-3c-seed-batch1.md` APPROVED (11-30) · 브랜치 `feature/K-3c-seed-batch1` · 로드맵 K-3c 12/01~12/03 (넘겨주기 A→B 12/03 → SF-1)

## 진행
- ✅ 코드 AC1~AC4·AC8 경고·AC9·AC12 · AC5 · AC6 · AC7·AC8 145장 6칸 (d1d6ac8)
- ✅ AC10 1회차 136장: 9,507 크레딧, 플래그 84 = 열림 실패 9 + 판정 실패 29 + 판정 플래그 46 (796a6d3c)
- ✅ 나눠 판정 `seed-source-v3` (a5eb18e0): `SourceJudge.judge()` 30문장(`CHUNK`) 조각 판정·번호 되돌림·조각 실패 = 카드 실패, `chunkCount()` 예상 호출, judge.md 단락 번호 범위 줄, JS v3. BE·하네스 379 통과
- ✅ AC11 한 번 수정 41장 (서브에이전트 10개, frontmatter·example 무변경 확인, seed-check `--be` 오류 0). reference 교체 4장: cs/dns·javascript/equality-truthy·web/async-await-promise → MDN en-US, web/response-entity → `ResponseEntity` Javadoc
- ✅ reference 보완 5장 (사용자 선택 11-30): tx-event-listener → transaction/event.html, computed-watch → watchers, array-methods → MDN Indexed_collections, jwt → RFC 7519, paging → MySQL select.html(403, 49b60128^ 원고). 열림 실패 10장, 2회차 대상 135장. #280 댓글
- ✅ 2회차 v3 135장: 9,885 크레딧(잔여 7,340), 호출 290(예상 279). 플래그 84 → 51 = 열림 실패 10 + 판정 실패 5 + 어긋남 18 + 근거 없음만 18. 문장 근거 있음 5,085·어긋남 25(확실한 오판 11)·근거 없음 1,102·ADVICE 801

## 바로 다음 할 일
1. (사용자 결정) 판정 실패 중 GMS 호출 실패 1장 `security/authentication-authorization`만 재판정할지: `LLM_PROVIDER=gms ./gradlew seedSource -Pcard=security/authentication-authorization` (prompt-evaluator, 약 70 크레딧)
2. 플래그 목록 51장 정리 (12/03 B 넘겨주기, SF-1): `node scripts/seed-check.mjs` 보고서 + `.harness/k3c/ac11-notes.md`(오판 추정·주제 이탈). 어긋남 25 중 확실한 오판 11(react/list-key·custom-hook·pinia-store 등)과 확인 필요 9(spring/logging FATAL·use-context React 19 등) 구분
3. 산출물 09(데이터셋 DS-01 실측)·08(AI 활용: 나눠 판정·서브에이전트 수정) → `/pr-review` (PR 본문: 1회차 84 → 2회차 51, 크레딧 9,507 + 9,885, @JoonseobKim 멘션)
4. pre-push 시간 단축 논의 (사용자와 약속, 저장소 OneDrive 밖 이동 등. 같은 검증이 545초·232초로 부하 따라 차이)

## 막힌 점 / 결정 필요
- 판정 실패 1장 재판정 여부 (위 1)

## 주의
- 공통 파일 `SeedConceptsTest`·`R__seed_concepts.sql`·datasets.json·산출물 09 → PR에 적고 @JoonseobKim 멘션. GMS 키는 팀 공용 → PR에 사용량 적기
- `.harness/k3c/guide.md`·`fix/`는 dh-home에만 있음. v3로 올려 seed-check가 136장을 "판정 낡음" 경고(2회차 전까지 정상)
