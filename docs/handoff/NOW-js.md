# NOW — 김준섭 현재 작업 스냅샷

> 김준섭(B 영역: 카드·소셜) 전용. 덮어쓰는 파일이다. 작업 단위(AC 통과, 파일 묶음 완성, 방향 결정, 막힘)가 끝날 때마다 갱신한다. 30줄 이내.
갱신: 2026-12-13 02:44 · 작업자: JoonseobKim · PC: js-home · 브랜치: feature/EV-3-v3-eval

## 현재 기능

**EV-3 v3 재평가** · 브랜치 `feature/EV-3-v3-eval` · spec `docs/specs/EV-3-v3-eval.md` **APPROVED** · AC2·AC3 끝남, AC1 GMS 부분 확인(12-13), AC4는 12/14 동결 뒤 · 로드맵 EV-3 12/15~12/16 · Opus/medium. 직전 W4 `/progress` PR #481은 12/13 02:43 머지

## 진행
- ✅ AC2 Gemini 재채점 v1 8개·v2 9개 (12-03~12-04), 뺀 수 검사 통과
- ✅ AC3 가설 판정(08 1.3절 "5차 … EV-3 v3 (진행 중)"): H1 확인 · H2 확인 · H3 기각 · E 실패 없음 1·여럿 2·불일치 0
- 🟡 AC1: 새 GMS 키를 js-home `~/.vibenote/.env`에 넣음(12-13). key-info 잔여 **30000**(사용 0) · 만료 12-24 18:00 KST. Gemini 사용 동의(김동환)는 아직
- 참고 AC6: 예상 = 12,180 × 1.2 ≈ 14,616 < 30000 × 0.8 = 24,000 → 9개 모두 실행 가능(최종 판단은 AC6 때 다시)
- 12-13 develop 합침(#481까지). 충돌은 이 NOW 하나

## 바로 다음 할 일
1. 김동환에게 새 GMS 키를 저장소 밖으로 전달(O-1a VM GMS 전환) + EV-3 채점용 Gemini 사용 동의 받기(AC1 나머지)
2. 로드맵 EV-3 행·spec 위험 ②의 "새 GMS 키 필요" 문구를 "12/13 받음(30000, 12/24 만료)"으로 고침 (같은 브랜치 docs 커밋)
3. AC4(12/14 동결 뒤): `backend/src/main/resources/prompts/_levels/junior.md` "왜"를 실행·호출 순서·데이터 전달 이유로 좁힘(H1), `prompts/file/senior.md` `explanation` 첫 문장에 설계 의도(H2), `prompts/quiz/*.md`·`quiz_check`에 "정답 여럿" 겨냥 문장(E). senior 기준표는 고치지 않음(H3 기각) → AC5 dev 시험(사람 승인 뒤)
4. #451 O-1a: 초대 코드 받아 `https://waycode-app.duckdns.org` 가입, ST-1(12/15~)에서 B 화면 확인 → ST-1 PR에 `Closes #451`
5. ST-1 B 산출물: 03 ERD 머리말(V66)·최종 이미지, 06 재촬영, 09 EV-3 기록

## 막힌 점 / 결정 필요
- 없음. js-ssafy에서 EV-3를 하려면 그 PC `~/.vibenote/.env`에도 키 필요

## 주의
- **NOW·작업로그·PR·커밋 메시지에 eval 라벨 내용을 적지 않는다**. 과금 LLM 호출은 사용자 승인 뒤에만(prompt-evaluator). Gradle 한 번에 하나. stash pop 금지
- 레인 `final-v1` detached·NOW 없음 → 필요 없으면 `node scripts/lane.mjs done final-v1 --abandon`
- 커밋·push는 `TMPDIR=$(node -p "require('fs').realpathSync(require('os').tmpdir())")`를 붙인다
