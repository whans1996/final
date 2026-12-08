# NOW — 김동환 현재 작업 스냅샷

> 김동환(A 영역: AI·분석·학습 루프) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
> 머리 줄은 `node scripts/stamp.mjs --now` 출력으로 쓴다. "바로 다음 할 일"은 다른 PC에서 맥락 없이 바로 시작할 수 있을 만큼 구체적으로 쓴다 (파일, 메서드, 테스트 이름).
> 상대 파일(`NOW-js.md`)은 읽기만 한다.
갱신: 2026-12-08 20:47 · 작업자: whans1996 · PC: dh-home · 브랜치: feature/WP-5-flow-request

## 현재 기능

**WP-5 코드 지도 PR③ 흐름·요청 조작** · 브랜치 `feature/WP-5-flow-request` · spec `docs/specs/WP-5-code-map.md` 2.3절 (AC23~AC36) · 이슈 #364·#433

## 진행
- ✅ BE AC23~AC35 + V57 + #433 → 4166ccc8 (push 완료, 전체 검증 통과·커버리지 95.8%)
- ✅ FE AC23~AC36 (서브에이전트 브랜치 `feature/WP-5-flow-request-fe` 7커밋) → 35378c1b로 merge, `verify.mjs fe` 통과
- ✅ contract-checker: BE↔FE 불일치 0 → spec 표기 3건·개념 다시 뽑기 409/429 재동기화·JSDoc 보완, 산출물 01·03·06·07·08·Schema.sql (80cb964a)
- ⏳ reviewer 반영 (미커밋): P2 단계 0개 FAILURE 흐름 수준 전환 원래 글(`AnalysisFlowsTab.shownFlows`), P3 개념 상태 같은 트랜잭션(`ConceptLinkService.save(…, failed)`)·지운 흐름 설명·메모(`LevelRunService.saveUnit`·`FlowService.delete`)·`flowExecutor`·`LlmMarkers`·유니코드 필터·focus 주인만·설명 중 파일 수(`AnalysisDetailView.failedFileCount`)·02 유스케이스·결정로그, P3-1 캐시는 #439. BE 관련 테스트 실행 중

## 바로 다음 할 일
1. BE 테스트 결과 확인(실패면 고침) → `git add`(점검 문서 빼고) → 커밋 `fix(WP-5): PR③ 리뷰 반영 …` (`Closes` 없음, #439 언급)
2. ui-verifier: BE `--spring.profiles.active=local,demo` + FE `npm run dev`, `/analyses/new`(중점)·흐름 탭(정상·실패 경로 카드·지우기·글로 복사)·코드 지도 노드 "여기서 시작"·파일 탭 "분석에서 빼기"·개요 "다시 뽑기", 1280·375px, 스크린샷 `docs/산출물/screens/WP-5-SC-07-*` → 06 표에 추가
3. push → `/pr-review` → PR(`Roadmap: WP-5`, `Closes #364`, `Closes #433`, @JoonseobKim: ErrorCode·V57·ConceptMapper.xml·FlowReplay·StructureNodePanel·StructureGraph(Loader)) → `node scripts/codex-review.mjs <PR> --request --wait`
4. 완료 표시 커밋: 로드맵·WBS(04)·간트(05) WP-5 끝, spec 상태 DONE

## 막힌 점 / 결정 필요
- 없음

## 주의
- node 스크립트로 Java 문자열을 쓰면 `\d`·`\n`이 한 단계 풀린다 → 백슬래시가 든 줄은 Edit 도구로
- `docs/점검/2026-12-07-학습설계-최종정리.md`는 커밋하지 않는다 (`git add docs` 금지, 파일을 골라 add)
- FE 서브에이전트 worktree `.claude/worktrees/agent-a5756335bf3ea512a`는 junction을 뗐음, 정리는 사람이
