# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-13 02:55 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가** · 브랜치 `feature/EV-3-v3-eval` · spec `docs/specs/EV-3-v3-eval.md` **APPROVED** · AC2·AC3·**AC4 끝남(12-13, 동결 전에 당김)**, AC1 GMS 부분 확인 · 로드맵 EV-3 12/15~12/16 · Opus/medium

## 진행
- ✅ AC2 Gemini 재채점 v1 8개·v2 9개 (12-03~12-04), 뺀 수 검사 통과
- ✅ AC3 가설 판정(08 1.3절 5차): H1 확인 · H2 확인 · H3 기각 · E 실패 없음 1·여럿 2·불일치 0
- ✅ AC4 (5a2f3b78): H1 `_levels/junior.md` "왜"를 실행·호출 순서·데이터 전달로 좁히고 설계 판단 금지 + `file/junior.md` `whyThisWay` 줄(사용자 선택, 결정로그 12-13) · H2 `file/senior.md` `explanation` 첫 문장 설계 의도 · E `quiz/*.md` 3개·`quiz_check/common.md`에 "이 코드에서도 맞는 다른 이유·효과" 한 줄 · `PromptTemplatesTest` EV3_AC4 3개 green. spec·로드맵·08·결정로그 반영
- 🟡 AC1: GMS 잔여 **30000**(12-13, js-home `~/.vibenote/.env`) · 만료 12-24 18:00 KST. Gemini 사용 동의(김동환) 아직
- 참고 AC6: 예상 12,180 × 1.2 ≈ 14,616 < 24,000 → 9개 모두 가능

## 바로 다음 할 일
1. 김동환에게 새 GMS 키를 저장소 밖으로 전달 + EV-3 채점용 Gemini 사용 동의(AC1 나머지)
2. AC5: **사람 승인 뒤** prompt-evaluator로 dev `DS-02-01` 하나 `-Pstage=all -Plevel=all` GMS 실행(약 35회) → 스키마 최종 100%·근거 유효율 90% 확인, `node scripts/verify.mjs be` 전체
3. AC6 저장소·크레딧 보고 → 승인 → AC7 v3 실행·채점(`-Pbaseline=<ev2-e3 폴더>`) → AC8 채택 → AC9 08·PR(@whans1996, 프롬프트는 A 영역이라 "공통 코드 변경"에 8개 파일 적기)
4. #451 O-1a: 초대 코드 받아 `https://waycode-app.duckdns.org` 가입, ST-1(12/15~)에서 B 화면 확인 → ST-1 PR에 `Closes #451`
5. ST-1 B 산출물: 03 ERD는 V55까지만 반영됨 → V56~V66 따라잡기, 06 재촬영, 09 EV-3 기록

## 막힌 점 / 결정 필요
- 없음. js-ssafy에서 EV-3를 하려면 그 PC `~/.vibenote/.env`에도 키 필요
- 레인 `final-v1`(detached, 변경 없음)은 가드가 `git worktree remove`를 막아 사용자가 `! git worktree remove ../final-v1`로 지우기로 함

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만(prompt-evaluator). Gradle 한 번에 하나. stash pop 금지
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
